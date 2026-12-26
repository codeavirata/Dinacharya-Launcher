package app.dinacharya.wallpaper;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What every screen of a circle has: a head with the way back, one column, a line for what went wrong, and the talk with the server. */
abstract class CircleScreen extends LangActivity {
    static final String EXTRA_ID = "circle";
    /** The circles that were read while the app runs, so that a page behind another one has them at once. */
    static final Map<String, CircleClient.Open> SEEN = new HashMap<>();

    protected String id = "";
    protected Kit.Frame frame;
    protected TextView sub, note;
    protected LinearLayout box;
    protected CircleClient.Open open;
    protected boolean front;

    protected void frame(Bundle b, String title, String under, View... ends) {
        CrashLog.install(this);
        frame = Kit.frame(this, title, this::back, ends);
        LinearLayout words = Kit.column(this);
        int at = frame.bar.indexOfChild(frame.title);
        android.view.ViewGroup.LayoutParams lp = frame.title.getLayoutParams();
        frame.bar.removeView(frame.title);
        frame.title.setTextSize(22);
        frame.title.setMaxLines(2);
        frame.title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.addView(frame.title, Ui.wide(this, 0));
        sub = CircleKit.quiet(this, under);
        words.addView(sub, Ui.wide(this, 0));
        frame.bar.addView(words, at, lp);
        CircleKit.asTyped(frame.title);
        box = Kit.column(this);
        box.setClipChildren(false);
        frame.body.addView(box, Ui.wide(this, 0));
        note = Ui.label(this, "", 15, Ui.MUTED, false);
        note.setPaddingRelative(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        frame.body.addView(note, Ui.wide(this, 12));
        Insets.pad(frame.root);
        setContentView(frame.root);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        }
    }

    protected void under(String line) {
        sub.setText(line);
        sub.setVisibility(line == null || line.isEmpty() ? View.GONE : View.VISIBLE);
    }

    protected void back() {
        finish();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        back();
    }

    @Override
    protected void onResume() {
        super.onResume();
        front = true;
    }

    @Override
    protected void onPause() {
        front = false;
        super.onPause();
    }

    /** A page behind this one. */
    protected void go(String page, String... more) {
        Intent i = new Intent(this, CircleMoreActivity.class).putExtra(EXTRA_ID, id).putExtra(CircleMoreActivity.EXTRA_PAGE, page);
        for (int k = 0; k + 1 < more.length; k += 2) i.putExtra(more[k], more[k + 1]);
        startActivity(i);
    }

    protected void person(CircleClient.Person p) {
        if (!p.me) go("person", "person", p.id, "name", p.name);
    }

    // ------------------------------------------------------------------ the server

    private Object[] with(Object... fields) {
        Object[] all = new Object[fields.length + 2];
        all[0] = "circle";
        all[1] = id;
        System.arraycopy(fields, 0, all, 2, fields.length);
        return all;
    }

    /** Asks for something and gives the answer to {@code then} when it is a good one; otherwise says what went wrong. */
    protected void ask(java.util.function.Consumer<CircleClient.Answer> then, String path, Object... fields) {
        Object[] all = with(fields);
        CircleStore.ask(this, api -> api.call(path, all), r -> {
            if (r.ok) {
                note.setText("");
                then.accept(r);
            } else failed(r);
        });
    }

    protected void failed(CircleClient.Answer r) {
        if (r.gone || r.signedOut) {
            CircleKit.failed(this, r);
            SEEN.remove(id);
            finish();
        } else note.setText(r.error);
    }

    /** Sends a change; then the list of circles is read again too, because Home and the Circle tab show it. */
    protected void change(Runnable after, String path, Object... fields) {
        change(after, null, path, fields);
    }

    /** Reads the circle again. */
    protected void read(Runnable then) {
        ask(r -> {
            open = new CircleClient.Open(r);
            SEEN.put(id, open);
            then.run();
        }, "open");
    }

    /** The same with what to do when it did not work: a switch that was moved has to go back. */
    protected void change(Runnable after, Runnable failed, String path, Object... fields) {
        Object[] all = with(fields);
        // what can be known already is shown at once, and taken back if the server says no
        final CircleClient.Open was = open;
        final Map<String, Object> guess = was == null ? new HashMap<>() : guess(path, fields), old = new HashMap<>();
        for (Map.Entry<String, Object> g : guess.entrySet()) old.put(g.getKey(), was.data.data.put(g.getKey(), g.getValue()));
        if (guess.isEmpty()) note.setText("One moment\u2026");
        else redraw();
        CircleStore.ask(this, api -> api.call(path, all), r -> {
            note.setText("");
            if (!r.ok) {
                if (!guess.isEmpty()) {
                    was.data.data.putAll(old);
                    redraw();
                }
                CircleKit.failed(this, r);
                if (failed != null) failed.run();
                return;
            }
            if (path.equals("leave") || path.equals("disband")) CircleStore.drop(this, id);
            if (after != null) after.run();
            CircleStore.syncSoon(this);
        });
    }

    private static Map<String, Object> guess(String path, Object[] f) {
        Map<String, Object> sent = new HashMap<>(), g = new HashMap<>();
        for (int i = 0; i + 1 < f.length; i += 2) sent.put((String) f[i], f[i + 1]);
        if (path.equals("rename")) g.put("name", String.valueOf(sent.get("name")).trim());
        else if (path.equals("goal")) g.put("goal", ((Integer) sent.get("hours")) * 60);
        else if (path.equals("hall")) for (String k : new String[]{"goal", "idle", "open", "exam", "about"}) {
            if (sent.containsKey(k)) g.put(k.equals("goal") ? "dayGoal" : k, sent.get(k));
        }
        else if (path.equals("rules")) for (String k : new String[]{"ask", "invite", "size"}) {
            if (sent.containsKey(k)) g.put(k, sent.get(k));
        }
        // a number read from the server is a Double (MiniJson), so a guessed one has to be too
        for (Map.Entry<String, Object> e : g.entrySet()) if (e.getValue() instanceof Number) e.setValue(((Number) e.getValue()).doubleValue());
        return g;
    }

    /** Draws the page from what is known, without asking the server. */
    protected void redraw() {
    }

    /** A mission of today that is ticked or taken back: shown at once. */
    protected void tick(Map<String, Object> m, boolean on) {
        final Object was = m.put("mine", on);
        final int n = CircleClient.num(m, "n");
        m.put("n", (double) Math.max(0, n + (on ? 1 : -1)));
        redraw();
        Object[] all = with("id", CircleClient.str(m, "id"), "on", on);
        CircleStore.ask(this, api -> api.call("missiondone", all), r -> {
            if (r.ok) {
                reread();
                return;
            }
            m.put("mine", was);
            m.put("n", (double) n);
            redraw();
            failed(r);
        });
    }

    /** Draws the page again with what the server says now. */
    protected void reread() {
    }

    /** This group is gone for me: back to the list of groups. */
    protected void away(String said) {
        SEEN.remove(id);
        if (said != null) say(said);
        startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_OPEN, "circle").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }

    // ------------------------------------------------------------------ what the owner and the mentors do with a group

    protected int everyone() {
        return open.people.size() + open.mentors.size();
    }

    protected void goalDialog() {
        CircleKit.ask(this, "Goal for this group", "Hours of study each week, everyone together. 0 takes the goal away.", "Hours", open.data.num("goal") > 0 ? String.valueOf(open.data.num("goal") / 60) : "", 4, false, "Save", s -> {
            try {
                change(this::reread, "goal", "hours", Integer.parseInt(s.trim()));
                return null;
            } catch (NumberFormatException e) {
                return "Type a number.";
            }
        });
    }

    /** Minutes of study each person of the group wants to reach each day. */
    protected void dayGoal() {
        final int[] m = {0, 120, 180, 240, 300, 360, 420, 480, 540, 600, 720};
        String[] names = new String[m.length];
        int now = open.data.num("dayGoal"), at = -1;
        for (int i = 0; i < m.length; i++) {
            names[i] = Lang.tr(m[i] == 0 ? "No daily goal" : HallKit.hours(m[i]));
            if (m[i] == now) at = i;
        }
        DBuilder b = new DBuilder(this);
        b.setMenu(names, at, (d, i) -> change(this::reread, "hall", "goal", m[i]));
        b.setTitle("Daily goal for everyone").setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ one person, on a sheet over the page

    /** Tap on a person: how long today, the days of the week, a wake-up, a cheer, a challenge, a room. The whole page of the person is behind the three dots. */
    protected void member(final CircleClient.Person p) {
        LinearLayout in = Kit.column(this);
        in.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 16));
        final android.app.AlertDialog[] dl = new android.app.AlertDialog[1];
        LinearLayout h = Kit.line(this);
        h.addView(new HallKit.Lamp(this, HallKit.state(p), 64), new LinearLayout.LayoutParams(-2, -2));
        LinearLayout w = Kit.column(this);
        w.addView(CircleKit.own(this, p.name, 22, Ui.INK, true), plain());
        String line;
        if ("study".equals(p.live)) line = Lang.tr("Studying for " + CircleRules.span(Math.max(1, p.secs / 60)));
        else if ("break".equals(p.live)) line = Lang.tr("On a break");
        else line = p.off > 0 ? Lang.tr("Lamp off since " + CircleLive.clock(this, System.currentTimeMillis() - p.off * 1000L)) : p.day > 0 ? "" : Lang.tr(p.day < 0 ? "Does not share the study time" : "Lamp not lit yet");
        w.addView(CircleKit.own(this, (p.day > 0 ? Lang.tr(CircleRules.span(p.day / 60) + " today") : "") + (p.day > 0 && !line.isEmpty() ? "\n" : "") + line, 14, Ui.MUTED, false), Ui.wide(this, 2));
        h.addView(w, CircleKit.after(this, 16));
        View more = Kit.action(this, Glyph.MORE, "More", v -> {
            dl[0].dismiss();
            personMenu(p, this::reread);
        });
        ((Glyph) more).setColor(Ui.INK);
        h.addView(more);
        in.addView(h, plain());
        final LinearLayout rest = Kit.column(this);
        in.addView(rest, plain());
        rest.addView(Ui.label(this, "One moment\u2026", 14, Ui.MUTED, false), Ui.wide(this, 20));
        dl[0] = new DBuilder(this).setView(in).show();
        Object[] f = {"circle", id, "person", p.id};
        CircleStore.ask(this, api -> api.call("person", f), r -> {
            if (!dl[0].isShowing()) return;
            rest.removeAllViews();
            if (!r.ok) rest.addView(Ui.label(this, r.error, 14, Ui.MUTED, false), Ui.wide(this, 20));
            else sheet(rest, p, r, dl[0]);
        });
    }

    @SuppressWarnings("unchecked")
    private void sheet(LinearLayout into, CircleClient.Person p, CircleClient.Answer r, android.app.AlertDialog d) {
        int[] secs = CircleClient.ints(r.data, "d"), min = new int[7];
        String[] says = new String[7];
        int top = 1, today = java.time.LocalDate.ofEpochDay(StudyStore.today()).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < 7; i++) {
            min[i] = i < secs.length ? Math.max(0, secs[i]) / 60 : 0;
            top = Math.max(top, min[i]);
            says[i] = HallKit.brief(min[i]);
        }
        if (p.day >= 0) {
            CircleDraw.Columns c = new CircleDraw.Columns(this, min, top, today, 0, CircleKit.days(), 118);
            c.says = says;
            c.setContentDescription(Lang.tr("This week"));
            into.addView(c, Ui.wide(this, 18));
        }
        Map<String, Object> wake = r.data.get("wake") instanceof Map ? (Map<String, Object>) r.data.get("wake") : new HashMap<>();
        boolean quiet = CircleClient.yes(wake, "quiet"), study = "study".equals(p.live);
        int wait = CircleClient.num(wake, "wait");
        View b = Kit.answer(this, true, Glyph.BELL, Lang.tr("Wake up " + p.name), v -> {
            v.setEnabled(false);
            CircleStore.ask(this, api -> api.call("wake", "circle", id, "person", p.id), q -> {
                d.dismiss();
                say(q.ok ? "Sent. It is seen the next time the phone is used, or within about an hour." : q.error);
            });
        });
        boolean may = !quiet && !study && wait == 0;
        b.setEnabled(may);
        if (!may) b.setAlpha(0.4f);
        into.addView(b, Ui.wide(this, 20));
        TextView u = CircleKit.own(this, Lang.tr(study ? "This lamp is lit. Nobody is woken up during study time." : quiet ? "Does not want to be woken up" : wait > 0 ? "Woken up already. Again in " + CircleRules.span(Math.max(1, wait / 60)) : "Once in 3 hours, and never during study time"), 13, Ui.MUTED, false);
        u.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        into.addView(u, Ui.wide(this, 8));
        final String[] kinds = {"well", "keep", "rest"};
        final List<String> sent = CircleClient.texts(r.data, "sent");
        List<View> chips = new java.util.ArrayList<>();
        for (final String k : kinds) {
            final TextView[] t = new TextView[1];
            t[0] = CircleKit.typed(this, Lang.tr(CircleRules.said(k)), sent.contains(k), v -> {
                if (sent.contains(k)) {
                    say("Already sent today");
                    return;
                }
                sent.add(k);
                int up = Ui.dp(this, 2), side = t[0].getPaddingLeft();
                t[0].setBackground(new android.graphics.drawable.InsetDrawable(Ui.box(this, Ui.TONAL, 0, 22), 0, up, 0, up));
                t[0].setPadding(side, up, side, up);
                ask(q -> say("Sent"), "word", "person", p.id, "kind", k);
            });
            chips.add(t[0]);
        }
        into.addView(CircleKit.flow(this, chips, 40), Ui.wide(this, 14));
        LinearLayout l = Kit.column(this);
        into.addView(Ui.rule(this), Ui.lp(this, -1, Math.max(1, Ui.dp(this, 1)), 14));
        into.addView(l, Ui.wide(this, 4));
        if (!p.mentor && open != null && !open.mentor && p.day >= 0 && open.data.yes("shareHours")) row(l, Glyph.CLOCK, "Challenge: more hours this week", () -> {
            d.dismiss();
            CircleKit.sure(this, "Who studies more hours this week?", "Both see the hours of the other. It begins when the other accepts, and ends on Sunday.", "Ask", () -> change(() -> say("Sent. It begins when the other accepts."), "challenge", "kind", "duel", "person", p.id));
        });
        row(l, Glyph.LAMP, "Study together in a room", () -> {
            d.dismiss();
            ask(q -> {
                say("It is asked. Open a room so that you can meet.");
                go("rooms");
            }, "word", "person", p.id, "kind", "together");
        });
    }

    private void row(LinearLayout into, int glyph, String label, Runnable then) {
        LinearLayout r = Kit.line(this);
        r.setMinimumHeight(Ui.dp(this, 52));
        r.addView(new Glyph(this, glyph, Ui.INK), new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        r.addView(Ui.label(this, label, 15, Ui.INK, false), CircleKit.after(this, 14));
        r.addView(Kit.chevron(this), new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
        r.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
        r.setContentDescription(Lang.tr(label));
        r.setOnClickListener(v -> then.run());
        into.addView(r, plain());
    }

    protected void dateDialog() {
        if (open.data.str("dateName").isEmpty()) {
            newDate();
            return;
        }
        new DBuilder(this).setTitle(open.data.str("dateName")).setItems(new String[]{"Change", "Take it away"}, (d, i) -> {
            if (i == 0) newDate();
            else change(this::reread, "date", "name", "");
        }).setNegativeButton("Cancel", null).show();
    }

    private void newDate() {
        CircleKit.type(this, "A date to work for", "Everyone sees how many days are left.", "Mock test, exam\u2026", open.data.str("dateName"), 40, false, "Continue", name -> {
            java.time.LocalDate n = java.time.LocalDate.parse(CircleStore.today(this));
            android.app.DatePickerDialog d = new android.app.DatePickerDialog(this, (p, y, m, day) -> change(this::reread, "date", "name", name, "on", java.time.LocalDate.of(y, m + 1, day).toString()), n.getYear(), n.getMonthValue() - 1, n.getDayOfMonth());
            d.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            d.show();
        });
    }

    protected void addMentor() {
        final List<CircleClient.Person> who = new java.util.ArrayList<>(open.people);
        who.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        choosePerson("Who helps you as a mentor?", who, p -> change(this::reread, "mentorset", "person", p.id));
    }

    /** One person out of a list with their faces. */
    protected void choosePerson(String title, List<CircleClient.Person> who, java.util.function.Consumer<CircleClient.Person> then) {
        LinearLayout in = CircleKit.sheet(this);
        final android.app.AlertDialog[] d = new android.app.AlertDialog[1];
        for (CircleClient.Person p : who) CircleKit.tap(this, in, CircleKit.face(this, p, 40), p.me ? Lang.tr("You") : p.name, p.mentor ? Lang.tr("Mentor") : null, null, () -> {
            d[0].dismiss();
            then.accept(p);
        });
        d[0] = new DBuilder(this).setTitle(title).setView(in).setNegativeButton("Cancel", null).show();
    }

    protected void teamsDialog() {
        final int[] sizes = {5, 8, 10, 15, 20, 25};
        final List<Integer> fit = new java.util.ArrayList<>();
        for (int s : sizes) {
            int n = Math.round(open.people.size() / (float) s);
            if (n >= 2 && n <= 15) fit.add(s);
        }
        List<String> names = new java.util.ArrayList<>();
        for (int s : fit) names.add(Lang.tr(Math.round(open.people.size() / (float) s) + " teams of about " + s));
        if (!maps(open.data, "teams").isEmpty()) names.add(Lang.tr("No teams"));
        if (names.isEmpty()) {
            say("There are too few people for teams.");
            return;
        }
        new DBuilder(this).setTitle("Mix everyone into equal teams").setItems(names.toArray(new String[0]), (d, w) -> {
            if (w < fit.size()) change(this::reread, "teams", "size", fit.get(w));
            else change(this::reread, "teams", "off", true);
        }).setNegativeButton("Cancel", null).show();
    }

    protected void rename() {
        CircleKit.type(this, "Name of the group", null, "Name of the group", open.data.str("name"), 40, false, "Save", n -> change(this::reread, "rename", "name", n));
    }

    /** The owner gives the group to someone else and stays in it. */
    protected void handOver() {
        final List<CircleClient.Person> who = new java.util.ArrayList<>();
        for (List<CircleClient.Person> l : java.util.Arrays.asList(open.mentors, open.people)) for (CircleClient.Person p : l) if (!p.me) who.add(p);
        if (who.isEmpty()) {
            say("Only you are here so far");
            return;
        }
        who.sort((a, b) -> a.mentor != b.mentor ? a.mentor ? -1 : 1 : a.name.compareToIgnoreCase(b.name));
        choosePerson("Who becomes the owner?", who, p -> makeOwner(p, this::reread));
    }

    protected void makeOwner(CircleClient.Person p, Runnable then) {
        CircleKit.sure(this, Lang.tr("New owner") + ": " + p.name, "The new owner can rename the group, remove people and delete the group. You stay in it, and only the new owner can give it back.", "Hand over", () -> change(() -> {
            say("Done. The group has a new owner.");
            then.run();
        }, "handover", "person", p.id));
    }

    protected void leave() {
        String line = !open.owner ? "Its people stop seeing your name and numbers at once. You can join again with the code."
                : everyone() == 1 ? "You are the only one in it, so the group is deleted." : "You are the owner. A mentor, or whoever has been here longest, becomes the owner. To choose someone yourself, hand the group over first.";
        CircleKit.sureRed(this, "Leave this group?", line, "Leave", () -> change(() -> away(null), "leave"));
    }

    /** Nobody deletes a group by a slip: its name has to be typed. */
    protected void deleteGroup() {
        final String name = open.data.str("name");
        CircleKit.red(this, CircleKit.ask(this, "Delete this group?", Lang.tr("The group, its ranking, rooms, tasks and notices are deleted for all its members. This cannot be undone. To delete it, type its name:") + " " + name, "Name of the group", "", 40, false, "Delete the group", s -> {
            if (!s.replaceAll("\\s+", " ").equalsIgnoreCase(name)) return "The name is not the same.";
            change(() -> away("The group is deleted"), "disband", "name", name);
            return null;
        }));
    }

    protected void removePerson(CircleClient.Person p, Runnable then) {
        CircleKit.sureRed(this, Lang.tr("Remove from the group") + ": " + p.name, "They leave at once and cannot join again with the code. You can let them back in under Removed people.", "Remove", () -> change(() -> {
            say("Removed from the group");
            then.run();
        }, "remove", "person", p.id));
    }

    /** What can be done about another person, wherever the person is shown. */
    protected void personMenu(CircleClient.Person p, Runnable then) {
        List<String> names = new java.util.ArrayList<>();
        List<Runnable> acts = new java.util.ArrayList<>();
        if (!(this instanceof CircleMoreActivity)) {
            names.add("See everything");
            acts.add(() -> person(p));
        }
        names.add(p.star ? "Not a friend any more" : "Mark as a friend");
        acts.add(() -> ask(r -> {
            p.star = !p.star;
            then.run();
        }, "star", "person", p.id, "on", !p.star));
        List<Map<String, Object>> teams = maps(open.data, "teams");
        if (open.boss && !p.mentor && !teams.isEmpty()) {
            names.add("Move to another team");
            acts.add(() -> {
                String[] t = new String[teams.size()];
                for (int i = 0; i < t.length; i++) t[i] = CircleClient.str(teams.get(i), "name");
                new DBuilder(this).setTitle("Which team?").setItems(t, (d, w) -> change(then, "teams", "person", p.id, "team", CircleClient.str(teams.get(w), "id"))).setNegativeButton("Cancel", null).show();
            });
        }
        if (open.owner) {
            names.add(p.mentor ? "Not a mentor any more" : "Make a mentor");
            acts.add(() -> change(then, "mentorset", "person", p.id, "on", !p.mentor));
            names.add("Make the owner");
            acts.add(() -> makeOwner(p, then));
            names.add("Remove from the group");
            acts.add(() -> removePerson(p, then));
        }
        names.add("Block");
        acts.add(() -> CircleKit.sureRed(this, "Block this person?", "You will not see each other in any group. They are not told.", "Block", () -> change(then, "block", "person", p.id)));
        names.add("Report");
        acts.add(() -> CircleMoreActivity.report(this, p));
        new DBuilder(this).setTitle(p.name).setItems(names.toArray(new String[0]), (d, w) -> acts.get(w).run()).setNegativeButton("Cancel", null).show();
    }

    protected void invite() {
        final String code = open.data.str("code");
        LinearLayout in = CircleKit.sheet(this);
        TextView t = Ui.display(this, code.length() == 8 ? code.substring(0, 4) + " " + code.substring(4) : code, 34, Ui.TEAL_DARK);
        t.setLetterSpacing(0.08f);
        t.setTextIsSelectable(true);
        CircleKit.asTyped(t);
        t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        t.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 18));
        t.setBackground(Ui.box(this, CircleDraw.pale(), 0, 16));
        in.addView(t, plain());
        String until = open.data.str("until");
        in.addView(CircleKit.own(this, until.isEmpty() ? Lang.tr("Anyone with this code can join, so send it only to people you know.") : Lang.tr("Works until") + " " + CircleKit.date(until, "d MMMM"), 14, Ui.MUTED, false), Ui.wide(this, 12));
        new DBuilder(this).setTitle("Code of this group").setView(in).setPositiveButton("Share", (d, w) -> CircleActivity.send(this, code)).setNegativeButton("Close", null).show();
    }

    protected void say(String text) {
        Lang.toast(this, text, android.widget.Toast.LENGTH_LONG).show();
    }

    // ------------------------------------------------------------------ studying

    /** Showing it is a choice of its own in each circle; asked the first time, never assumed. {@code without} runs after "Not now" (null: nothing does). */
    protected void allowed(Runnable then, Runnable without) {
        if (open != null && open.data.yes("shareLive")) {
            askNotifications();
            then.run();
            return;
        }
        new DBuilder(this).setTitle("Show when you study?")
                .setMessage("Your lamp is lit while you study: people in this group see it, for how long, and when your day began. They do not see what you study. You can switch this off under What I share.")
                .setNegativeButton("Not now", without == null ? null : (d, w) -> without.run())
                .setPositiveButton("Show it", (d, w) -> change(() -> {
                    askNotifications();
                    if (open != null) open.data.data.put("shareLive", true);
                    then.run();
                }, "share", "score", open == null || open.data.yes("shareScore"), "hours", open == null || open.data.yes("shareHours"), "paused", open != null && open.data.yes("paused"), "live", true)).show();
    }

    /** The running clock with its buttons, and the bell of a room, are notifications. */
    protected void askNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 7);
        }
    }

    /** "Start studying": the one timer of the app. In a study room, or when a slot started live study by itself, the page of the room. */
    protected void study() {
        if (StudyStore.running(this)) StudyActivity.open(this, StudyActivity.TIMER);
        else if (CircleLive.now(this) != CircleLive.NONE) go("timer");
        else {
            Runnable timer = () -> StudyActivity.open(this, StudyActivity.TIMER);
            allowed(timer, timer);
        }
    }

    // ------------------------------------------------------------------ rooms

    static LiveTimer timer(Map<String, Object> room, long now) {
        return new LiveTimer(now + CircleClient.num(room, "startIn") * 1000L, CircleClient.num(room, "study"), CircleClient.num(room, "rest"), CircleClient.num(room, "rounds"));
    }

    /** Goes into a room that is open, or says that one is coming to it. */
    protected void enter(Map<String, Object> room, Runnable after) {
        final String rid = CircleClient.str(room, "id"), name = CircleClient.str(room, "name");
        final long now = System.currentTimeMillis();
        final LiveTimer t = timer(room, now);
        if (CircleClient.yes(room, "open")) {
            allowed(() -> change(() -> {
                CircleLive.together(this, id, rid, t);
                CircleLive.tell(this);
                go("timer");
            }, "roomgo", "room", rid), null);   // people in a room see each other: without the yes nobody goes in
            return;
        }
        final boolean on = !CircleClient.yes(room, "me");
        askNotifications();
        change(() -> {
            CircleLive.remind(this, id, rid, name, on ? t.start : 0);
            say(on ? "You will be reminded when it begins" : "You are not coming any more");
            after.run();
        }, "roomgo", "room", rid, "on", on);
    }

    /** "Every day, 5:00 to 7:00 AM", "Sunday, 10:00 AM" or "Today, 7:00 PM". */
    protected String when(Map<String, Object> room) {
        long now = System.currentTimeMillis();
        LiveTimer t = timer(room, now);
        int every = CircleClient.num(room, "every");
        java.time.ZonedDateTime at = java.time.Instant.ofEpochMilli(t.start).atZone(Store.zone());
        String day = every == 1 ? Lang.tr("Every day") : every == 7 ? Lang.tr("Every week") + ", " + at.format(java.time.format.DateTimeFormatter.ofPattern("EEEE", Lang.locale()))
                : at.toLocalDate().equals(java.time.LocalDate.now(Store.zone())) ? Lang.tr("Today") : at.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMM", Lang.locale()));
        return day + ", " + CircleLive.clock(this, t.start) + " \u2013 " + CircleLive.clock(this, t.end());
    }

    protected static String people(int n) {
        return Lang.tr(n == 0 ? "nobody yet" : n == 1 ? "1 person is going" : n + " people are going");
    }

    /** How long someone has studied, or why they do not: the line under a face. */
    protected String line(CircleClient.Person p, long gone) {
        if ("study".equals(p.live)) return Lang.tr(CircleRules.span(Math.max(1, (p.secs + gone) / 60)));
        if ("break".equals(p.live)) return Lang.tr("On a break");
        if (p.me) {
            String next = next();
            if (!next.isEmpty()) return next;
        }
        return p.today > 0 ? Lang.tr(CircleRules.span(p.today)) + " " + Lang.tr("today") : Lang.tr("Not yet today");
    }

    /** "Next at 2:00": my own next study slot. */
    private String next() {
        try {
            if (!Modes.schedules(this)) return "";
            Routine base = Store.load(this);
            Plan.DayPlan d = Plan.resolve(base, Store.overrides(this, base), System.currentTimeMillis(), Store.zone());
            for (int i = d.cur + 1; i > 0 && i < d.sc.slots.size(); i++) {
                Routine.Block b = d.sc.slots.get(i).block;
                int t = b.kind == Routine.TASK && !b.skipped ? Looks.type(b.kind, b.sub) : -1;
                if (t == Looks.STUDY || t == Looks.AFFAIRS) return Lang.tr("Next at") + " " + CircleLive.clock(this, d.slotStartMs(i));
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "circle next", e);
        }
        return "";
    }

    protected static List<Map<String, Object>> maps(CircleClient.Answer a, String key) {
        return CircleClient.maps(a.data, key);
    }

    protected LinearLayout.LayoutParams plain() {
        return Ui.wide(this, 0);
    }
}
