package app.dinacharya.wallpaper;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** One circle: the ranking of the week, its members, and what this person shares in it. */
public class CircleActivity extends LangActivity {
    static final String EXTRA_ID = "circle";
    private static final int RANKING = 0, MEMBERS = 1, SHARE = 2;

    private String id = "";
    private Kit.Frame frame;
    private Kit.Tabs tabs;
    private TextView sub, note;
    private LinearLayout box;
    private CircleClient.Answer data;
    private int page = RANKING;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        String asked = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_ID);
        id = asked == null ? "" : asked;
        if (b != null) page = b.getInt("page", RANKING);
        String name = "";
        for (CircleClient.Circle c : CircleStore.circles(this)) if (c.id.equals(id)) name = c.name;
        frame = Kit.frame(this, name, this::back);
        CircleKit.asTyped(frame.title);
        frame.title.setMaxLines(2);
        sub = Ui.label(this, "", 14, Ui.MUTED, false);
        frame.body.addView(sub, Ui.wide(this, 0));
        tabs = new Kit.Tabs(this, new String[]{"Ranking", "Members"});
        tabs.pick(page == MEMBERS ? MEMBERS : RANKING, false);
        tabs.setListener(at -> {
            page = at;
            frame.scroll.scrollTo(0, 0);
            show();
        });
        frame.body.addView(tabs, Ui.wide(this, 10));
        box = Kit.column(this);
        frame.body.addView(box, Ui.wide(this, 0));
        note = Ui.label(this, "One moment…", 15, Ui.MUTED, false);
        frame.body.addView(note, Ui.wide(this, 16));
        Insets.pad(frame.root);
        setContentView(frame.root);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", page);
    }

    private void back() {
        if (page == SHARE) {
            page = MEMBERS;
            show();
        } else finish();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        back();
    }

    private void load() {
        CircleStore.ask(this, api -> api.call("open", "circle", id), r -> {
            if (r.ok) {
                data = r;
                note.setText("");
                show();
            } else if (r.gone || r.signedOut) {
                CircleKit.failed(this, r);
                finish();
            } else {
                note.setText(r.error);
            }
        });
    }

    /** Sends a change, then reads the circle again. */
    private void change(String path, Object... fields) {
        change(null, path, fields);
    }

    private void change(Runnable after, String path, Object... fields) {
        Object[] all = new Object[fields.length + 2];
        all[0] = "circle";
        all[1] = id;
        System.arraycopy(fields, 0, all, 2, fields.length);
        CircleStore.ask(this, api -> {
            CircleClient.Answer r = api.call(path, all);
            if (r.ok) CircleStore.sync(getApplicationContext());   // numbers that may be seen now go at once, and the list on Home and in the tab follows
            return r;
        }, r -> {
            if (!r.ok) {
                CircleKit.failed(this, r);
                load();
            } else if (after != null) after.run();
            else load();
        });
    }

    private void show() {
        if (data == null) return;
        box.removeAllViews();
        boolean share = page == SHARE;
        frame.title.setText(share ? Lang.tr("What I share") : data.str("name"));
        tabs.setVisibility(share ? View.GONE : View.VISIBLE);
        sub.setText(share ? "You can change this at any time" : "This week \u00B7 ends Sunday night");
        List<CircleClient.Person> people = CircleClient.people(data, "people");
        if (page == RANKING) ranking(people);
        else if (page == MEMBERS) members(people);
        else share();
    }

    // ------------------------------------------------------------------ the ranking

    private void ranking(List<CircleClient.Person> people) {
        LinearLayout list = Kit.card(this);
        CircleClient.Person me = null, ahead = null;
        int climb = 4;   // the most improved of the week gets a word, from five points on
        for (CircleClient.Person p : people) climb = Math.max(climb, p.up);
        for (CircleClient.Person p : people) {
            if (p.me) me = p;
        }
        for (CircleClient.Person p : people) if (me != null && me.rank > 0 && p.rank > 0 && p.score > me.score) ahead = p;
        boolean first = true;
        for (CircleClient.Person p : people) {
            String name = p.me ? Lang.tr("You") : p.name;
            View row = person(p, p.rank > 0 ? p.rank + " \u00B7 " + name : name, line(p, climb), p.score >= 0 ? String.valueOf(p.score) : "");
            if (!first && !p.me) list.addView(Ui.rule(this), new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1))));
            list.addView(row, wide(p, 0));
            first = false;
        }
        box.addView(list, Ui.wide(this, 14));
        if (people.size() == 1) box.addView(CircleKit.words(this, "Only you are here so far", "Send the code to your friends. You find it under Members."), Ui.wide(this, 12));
        else if (ahead != null) {
            int gap = ahead.score - me.score;
            LinearLayout c = Kit.card(this);
            c.addView(Ui.label(this, "Your best climb", 17, Ui.INK, true), Ui.wide(this, 0));
            c.addView(CircleKit.own(this, Lang.tr(gap == 1 ? "1 point behind the next place." : gap + " points behind the next place.") + " " + Lang.tr("Keep your next slots to catch up."), 15, Ui.MUTED, false), Ui.wide(this, 4));
            box.addView(c, Ui.wide(this, 12));
        } else if (me != null && me.rank == 1) box.addView(CircleKit.words(this, "You lead this week", "Keep your next slots to stay ahead."), Ui.wide(this, 12));
        box.addView(Kit.link(this, "How the ranking works", v -> new DBuilder(this).setTitle("How the ranking works")
                .setMessage("Your place is the average of your daily scores since Monday, or since the day you joined. A day that sent no score counts as 0. A day off, and a day you paused sharing, do not count.\n\n"
                        + "Each score comes from that person's own phone, so a circle works best with people you trust.")
                .setPositiveButton("Got it", null).show()), Ui.wrap(this, 8));
    }

    /** "Plan 94% · Focus 90%", or how far someone has climbed, or why there is no score. */
    private String line(CircleClient.Person p, int climb) {
        if (p.score < 0) return Lang.tr(!p.shares ? "Does not share the score" : p.paused ? "Sharing is paused for today" : "No score yet this week");
        if (p.up == climb && climb >= 5) return Lang.tr("Up " + p.up + " from last week");
        List<String> parts = new ArrayList<>();
        if (p.plan >= 0) parts.add(Lang.tr("Plan " + p.plan + "%"));
        if (p.focus >= 0) parts.add(Lang.tr("Focus " + p.focus + "%"));
        return String.join(" \u00B7 ", parts);
    }

    /** My own row reaches a little past the others, so the marks stay in one line. */
    private LinearLayout.LayoutParams wide(CircleClient.Person p, float top) {
        LinearLayout.LayoutParams lp = Ui.wide(this, top);
        if (p.me) {
            lp.setMarginStart(Ui.dp(this, -10));
            lp.setMarginEnd(Ui.dp(this, -10));
        }
        return lp;
    }

    private LinearLayout person(CircleClient.Person p, String title, String under, String end) {
        LinearLayout row = Kit.line(this);
        row.setMinimumHeight(Ui.dp(this, 64));
        int side = Ui.dp(this, p.me ? 10 : 0);
        row.setPadding(side, Ui.dp(this, 8), side, Ui.dp(this, 8));
        if (p.me) row.setBackground(Ui.box(this, Ui.TONAL, 0, 16));
        row.addView(CircleKit.mark(this, p));
        LinearLayout words = Kit.column(this);
        words.addView(CircleKit.own(this, title, 17, Ui.INK, true), Ui.wide(this, 0));
        if (!under.isEmpty()) words.addView(CircleKit.own(this, under, 14, Ui.MUTED, false), Ui.wide(this, 1));
        row.addView(words, CircleKit.after(this, 12));
        if (!end.isEmpty()) row.addView(CircleKit.own(this, end, 18, Ui.INK, true), Kit.start(this, -2, -2, 10));
        return row;
    }

    // ------------------------------------------------------------------ the members

    private void members(List<CircleClient.Person> people) {
        final boolean owner = data.yes("owner");
        final String code = data.str("code");
        LinearLayout invite = Kit.card(this);
        invite.addView(Ui.label(this, "Code of this circle", 15, Ui.MUTED, true), Ui.wide(this, 0));
        TextView big = Ui.display(this, code, 32, Ui.INK);
        big.setLetterSpacing(0.12f);
        big.setTextIsSelectable(true);
        CircleKit.asTyped(big);
        invite.addView(big, Ui.wide(this, 4));
        invite.addView(Ui.label(this, "Anyone with this code can join, so send it only to people you know.", 14, Ui.MUTED, false), Ui.wide(this, 4));
        invite.addView(Kit.answer(this, true, Glyph.SHARE, "Share", v -> send(code)), Ui.wide(this, 14));
        box.addView(invite, Ui.wide(this, 14));

        LinearLayout list = Kit.card(this);
        list.addView(CircleKit.own(this, Lang.tr(CircleClient.members(people.size())) + " \u00B7 " + Lang.tr("room for " + data.num("size")), 14, Ui.MUTED, true), Ui.wide(this, 0));
        for (CircleClient.Person p : people) {
            String study = p.study < 0 ? "" : Lang.tr((p.study / 60) + "h " + (p.study % 60) + "m of study this week");
            LinearLayout row = person(p, p.me ? Lang.tr("You") : p.name, p.owner ? Lang.tr("Owner") + (study.isEmpty() ? "" : " \u00B7 " + study) : study, "");
            if (!p.me) {
                row.addView(Kit.action(this, Glyph.MORE, "More", v -> about(p, owner)));
                row.setOnClickListener(v -> about(p, owner));
            }
            list.addView(row, wide(p, 2));
        }
        box.addView(list, Ui.wide(this, 12));

        LinearLayout more = Kit.column(this);
        row(more, Glyph.SHIELD, "What I share", "Your daily score and study hours", () -> {
            page = SHARE;
            frame.scroll.scrollTo(0, 0);
            show();
        });
        if (owner) {
            row(more, Glyph.EDIT, "Change the name of the circle", null, () -> CircleKit.type(this, "Name of the circle", null, "Name of the circle", data.str("name"), 40, false, "Save", n -> change("rename", "name", n)));
            row(more, Glyph.LOCK, "Make a new code", "The old code stops working", () -> CircleKit.sure(this, "Make a new code?", "The old code and its links stop working. Everyone who has joined stays.", "Make a new code", () -> change("newcode")));
        }
        row(more, Glyph.MAIL, "Report this circle", null, () -> report(null));
        Kit.dressRows(more);
        box.addView(more, Ui.wide(this, 12));
    }

    private void row(LinearLayout list, int glyph, String title, String under, Runnable act) {
        LinearLayout r = Kit.row(this, Kit.badge(this, glyph, list.getChildCount()), title, under, Kit.chevron(this));
        r.setOnClickListener(v -> act.run());
        list.addView(r, Ui.wide(this, 0));
    }

    private void send(String code) {
        String text = Lang.tr("Join my circle in Dinacharya Minimalist Launcher with the code " + code) + ": " + InviteClient.BASE + "/c/" + code;
        try {
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), Lang.tr("Share")));
        } catch (RuntimeException e) {
            CrashLog.note(this, "circle share", e);
        }
    }

    /** What can be done about another person. */
    private void about(CircleClient.Person p, boolean owner) {
        List<String> names = new ArrayList<>();
        List<Runnable> acts = new ArrayList<>();
        if (owner) {
            names.add("Remove from the circle");
            acts.add(() -> CircleKit.sure(this, "Remove this person?", "They cannot join this circle again, even with a new code.", "Remove", () -> change("remove", "person", p.id)));
        }
        names.add("Block");
        acts.add(() -> CircleKit.sure(this, "Block this person?", "You will not see each other in any circle. They are not told.", "Block", () -> change("block", "person", p.id)));
        names.add("Report");
        acts.add(() -> report(p));
        new DBuilder(this).setItems(names.toArray(new String[0]), (d, w) -> acts.get(w).run()).setNegativeButton("Cancel", null).show();
    }

    private void report(CircleClient.Person p) {
        final String[] why = {"name", "rude", "fake", "other"};
        new DBuilder(this).setTitle("What is wrong?")
                .setItems(new String[]{"The name is not acceptable", "Rude or unkind", "Pretends to be someone else", "Something else"},
                        (d, w) -> change(() -> Lang.toast(this, "Thank you. Your report was sent.", android.widget.Toast.LENGTH_LONG).show(),
                                "report", "person", p == null ? null : p.id, "why", why[w]))
                .setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ what I share

    private void share() {
        final boolean score = data.yes("shareScore"), hours = data.yes("shareHours"), paused = data.yes("paused");
        LinearLayout card = Kit.card(this);
        toggle(card, "Daily score", "Everyone in the circle sees it, with plan and focus", score, on -> change("share", "score", on, "hours", hours, "paused", paused));
        card.addView(Ui.rule(this), new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1))));
        toggle(card, "Study hours", "Everyone in the circle sees them", hours, on -> change("share", "score", score, "hours", on, "paused", paused));
        box.addView(card, Ui.wide(this, 14));
        box.addView(CircleKit.words(this, "Never shared", "Your apps, messages, location, email or phone number."), Ui.wide(this, 12));
        if (paused) box.addView(Kit.answer(this, false, -1, "Share again today", v -> change("share", "score", score, "hours", hours, "paused", false)), Ui.wide(this, 14));
        else box.addView(Kit.answer(this, false, -1, "Pause sharing for today", v -> change("share", "score", score, "hours", hours, "paused", true)), Ui.wide(this, 14));
        TextView leave = Ui.label(this, "Leave the circle", 16, Ui.RED, true);
        leave.setGravity(android.view.Gravity.CENTER);
        leave.setMinHeight(Ui.dp(this, 56));
        leave.setBackground(Ui.pressable(this, Ui.SURFACE, 0, 28, Ui.RIPPLE));
        leave.setOnClickListener(v -> CircleKit.sure(this, "Leave this circle?", "Its people stop seeing your name and numbers at once. You can join again with the code.", "Leave", () -> change(this::finish, "leave")));
        box.addView(leave, Ui.wide(this, 12));
    }

    private void toggle(LinearLayout into, String title, String under, boolean on, java.util.function.Consumer<Boolean> then) {
        LinearLayout row = Kit.line(this);
        row.setMinimumHeight(Ui.dp(this, 68));
        LinearLayout words = Kit.column(this);
        words.addView(Ui.label(this, title, 17, Ui.INK, true), Ui.wide(this, 0));
        words.addView(Ui.label(this, under, 14, Ui.MUTED, false), Ui.wide(this, 1));
        row.addView(words, Kit.grow());
        Switch s = Ui.toggle(this, "", on, (v, now) -> then.accept(now));
        s.setContentDescription(Lang.tr(title));
        row.addView(s, Kit.start(this, -2, -2, 12));
        into.addView(row, Ui.wide(this, 0));
    }
}
