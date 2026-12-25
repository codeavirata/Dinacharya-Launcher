package app.dinacharya.wallpaper;

import android.content.Intent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** The Circle tab: what a circle is and the sign-in, then the circles this person is in, and the ways to make or join one. */
final class CirclePage extends Page {
    private LinearLayout box;
    private TextView note;
    private boolean busy;
    /** When the server was last asked, on the phone's running clock; 0 for never. */
    private long asked;
    /** The code of a link that was opened before signing in: offered right after it. */
    private String waiting = "";

    CirclePage(MainActivity host) {
        super(host);
    }

    @Override
    String hint() {
        return "A circle is a small group of people you know. It ranks the week by everyone's daily score, and each Monday starts fresh. Nobody can find a circle without its code.";
    }

    @Override
    void build(LinearLayout body) {
        body.addView(Kit.head(a, Glyph.PEOPLE, "Circle", "Study with people you know", helpAction("Circle")).view, Ui.wide(a, 0));
        box = Kit.column(a);
        body.addView(box, Ui.wide(a, 0));
        note = Ui.label(a, "", 14, Ui.MUTED, false);
        body.addView(note, Ui.wide(a, 12));
    }

    @Override
    void refresh() {
        if (!built() || busy) return;
        if (!CircleStore.signedIn(a)) {
            if (box.getChildCount() == 0 || box.getTag() != null) welcome();   // what is being typed is not wiped by a refresh
            return;
        }
        show();
        long now = android.os.SystemClock.elapsedRealtime();
        if (asked > 0 && now - asked < 60000L) return;   // the page is made again often; the server is asked at most once a minute
        reload();
    }

    /** Nothing here depends on Pro or on ads until a button is tapped, so their news changes nothing. */
    @Override
    void monetizationChanged() {
    }

    @Override
    long maxAgeMs() {
        return 60000L;
    }

    private void welcome() {
        box.removeAllViews();
        box.setTag(null);
        note.setText("");
        LinearLayout c = Kit.heroCard(a, Glyph.PEOPLE, null, "See who used the week best", "Everyone is ranked by their daily score, and each Monday starts fresh.");
        box.addView(c, Ui.wide(a, 14));
        box.addView(CircleKit.words(a, "You choose what others see", "Your name, your daily score and your study hours. You can switch each one off."), Ui.wide(a, 12));
        box.addView(CircleKit.words(a, "Never shared", "Your apps, messages, location, email or phone number."), Ui.wide(a, 12));
        LinearLayout in = Kit.card(a);
        in.addView(Ui.label(a, "Your name in circles", 15, Ui.INK, true), Ui.wide(a, 0));
        final EditText name = CircleKit.field(a, "Name", new AccountStore(a).firstName(), 24, false);
        in.addView(name, Ui.wide(a, 10));
        in.addView(Kit.answer(a, true, -1, "Continue with Google", v -> signIn(name.getText().toString().trim())), Ui.wide(a, 14));
        in.addView(Ui.label(a, "By continuing you agree to the terms and the privacy policy.", 13, Ui.MUTED, false), Ui.wide(a, 12));
        LinearLayout links = Kit.line(a);
        links.addView(Kit.link(a, "Terms", v -> CircleKit.web(a, "terms.html")));
        links.addView(Kit.link(a, "Privacy policy", v -> CircleKit.web(a, "privacy.html")));
        in.addView(links, Ui.wide(a, 0));
        box.addView(in, Ui.wide(a, 12));
    }

    private void signIn(final String name) {
        if (busy) return;
        if (name.isEmpty()) {
            note.setText("Type your name first.");
            return;
        }
        busy = true;
        note.setText("One moment…");
        a.signInToCircle(new PickerAuth.Callback() {
            @Override
            public void token(String accessToken) {
                CircleStore.ask(a, api -> api.call("signin", "token", accessToken, "name", name), r -> {
                    busy = false;
                    if (!r.ok) {
                        note.setText(r.error);
                        return;
                    }
                    note.setText("");
                    asked = 0;
                    CircleStore.signedInAs(a, r.str("session"), r.str("name"));
                    refresh();
                    if (!waiting.isEmpty()) offer(waiting);
                });
            }

            @Override
            public void failed(String message, boolean useCodeInstead) {
                busy = false;
                note.setText(message);
            }
        });
    }

    /** Reads the circles again, and sends today's numbers with it. */
    private void reload() {
        asked = android.os.SystemClock.elapsedRealtime();
        CircleStore.ask(a, api -> CircleStore.sync(a.getApplicationContext()), r -> {
            if (r.signedOut) {
                refresh();
                note.setText(r.error);
            } else {
                show();
                note.setText(r.ok ? "" : r.error);
            }
        });
    }

    private void show() {
        List<CircleClient.Circle> mine = CircleStore.circles(a);
        box.removeAllViews();
        box.setTag("in");
        for (CircleClient.Circle c : mine) {
            LinearLayout card = Kit.card(a);
            card.addView(CircleKit.own(a, c.name, 20, Ui.INK, true), Ui.wide(a, 0));
            boolean live = c.studying > 0 && CircleStore.fresh(a);
            card.addView(CircleKit.own(a, Lang.tr(CircleClient.members(c.members)) + (live ? " \u00B7 " + Lang.tr(c.studying + " studying now") : ""), 14, Ui.MUTED, false), Ui.wide(a, 1));
            if (c.score >= 0) card.addView(CircleKit.bar(a, c.score), withTop(CircleKit.bar(a, 0).getLayoutParams().height, 10));
            card.addView(Ui.label(a, status(c), 14, Ui.MUTED, false), Ui.wide(a, 8));
            card.setBackground(Ui.pressable(a, Ui.SURFACE, 0, Kit.cardR(), Ui.RIPPLE));
            card.setOnClickListener(v -> open(c.id));
            box.addView(card, Ui.wide(a, 14));
        }
        if (mine.isEmpty() && CircleStore.known(a)) {
            box.addView(CircleKit.words(a, "You are not in a circle yet", "Make one and send its code to your friends, or type the code a friend sent you."), Ui.wide(a, 14));
        }
        box.addView(Kit.answer(a, true, -1, "Create a circle", v -> create()), Ui.wide(a, 14));
        box.addView(Kit.answer(a, false, -1, "Join with a code", v -> join()), Ui.wide(a, 12));
        LinearLayout list = Kit.column(a);
        LinearLayout row = Kit.row(a, Kit.badge(a, Glyph.PERSON, 0), "Your Circle account", CircleStore.name(a), Kit.chevron(a));
        CircleKit.asTyped(((LinearLayout) row.getChildAt(1)).getChildAt(1));
        row.setOnClickListener(v -> account());
        list.addView(row, Ui.wide(a, 0));
        Kit.dressRows(list);
        box.addView(list, Ui.wide(a, 18));
    }

    private LinearLayout.LayoutParams withTop(int height, float top) {
        return Ui.lp(a, -1, height, top);
    }

    static String status(CircleClient.Circle c) {
        if (c.paused) return "Sharing is paused for today";
        if (!c.shareScore) return "You do not share your score here";
        return c.rank > 0 ? CircleClient.place(c.rank) : "No score yet this week";
    }

    private void open(String id) {
        a.startActivity(new Intent(a, CircleActivity.class).putExtra(CircleActivity.EXTRA_ID, id));
    }

    // ------------------------------------------------------------------ making and joining

    private void create() {
        CircleKit.type(a, "Create a circle", null, "Name of the circle", "", 40, false, "Create", name -> {
            if (name.isEmpty()) {
                a.toastText("Type a name for the circle.");
                return;
            }
            CircleStore.ask(a, api -> api.call("create", "name", name, "pro", CircleKit.pro(a)), r -> {
                if (r.ok) {
                    reload();
                    open(r.str("circle"));
                } else problem(r);
            });
        });
    }

    private void join() {
        CircleKit.type(a, "Join with a code", null, "Code", "", 60, true, "Continue", typed -> {
            String code = CircleClient.code(typed);
            if (code.isEmpty()) a.toastText("A code has 8 letters and numbers");
            else offer(code);
        });
    }

    /** Shows whose circle a code opens and what its people will see, before anything is joined. */
    void offer(final String code) {
        if (code.isEmpty()) return;
        waiting = code;
        if (!CircleStore.signedIn(a)) {
            a.toastText("Sign in first. Then you can join.");
            return;
        }
        waiting = "";
        CircleStore.ask(a, api -> api.call("look", "code", code), r -> {
            if (!r.ok) {
                problem(r);
                return;
            }
            if (r.yes("already")) {
                open(r.str("circle"));
                return;
            }
            LinearLayout in = CircleKit.sheet(a);
            in.addView(CircleKit.own(a, r.str("name"), 22, Ui.INK, true), Ui.wide(a, 0));
            in.addView(CircleKit.own(a, Lang.tr("Owner") + ": " + r.str("owner") + " \u00B7 " + Lang.tr(CircleClient.members(r.num("members"))), 15, Ui.MUTED, false), Ui.wide(a, 2));
            in.addView(Ui.label(a, "People in it will see your name, your daily score with plan and focus, and your study hours. You can change this at any time.", 15, Ui.INK, false), Ui.wide(a, 12));
            new DBuilder(a).setTitle("Join this circle?").setView(in).setNegativeButton("Cancel", null)
                    .setPositiveButton("Join", (d, w) -> CircleStore.ask(a, api -> api.call("join", "code", code, "pro", CircleKit.pro(a)), j -> {
                        if (j.ok) {
                            reload();
                            open(j.str("circle"));
                        } else problem(j);
                    })).show();
        });
    }

    private void problem(CircleClient.Answer r) {
        CircleKit.failed(a, r);
        if (r.signedOut) refresh();
    }

    // ------------------------------------------------------------------ the account

    private void account() {
        final List<String> names = new ArrayList<>();
        final List<Runnable> acts = new ArrayList<>();
        names.add("Change your name");
        acts.add(() -> CircleKit.type(a, "Your name in circles", null, "Name", CircleStore.name(a), 24, false, "Save", name -> CircleStore.ask(a, api -> api.call("name", "name", name), r -> {
            if (r.ok) {
                CircleStore.setName(a, r.str("name"));
                show();
            } else problem(r);
        })));
        names.add("Blocked people");
        acts.add(this::blocked);
        names.add("Sign out of Circle");
        acts.add(() -> CircleKit.sure(a, "Sign out of Circle?", "You stay in your circles, but this phone sends nothing until you sign in again.", "Sign out", () -> CircleStore.ask(a, api -> api.call("signout"), r -> {
            CircleStore.forget(a);   // also when the server is away: the session is gone from this phone
            refresh();
        })));
        names.add("Delete my Circle account");
        acts.add(() -> CircleKit.sure(a, "Delete your Circle account?", "You leave every circle, and your name and all your numbers are deleted from the server. This cannot be undone. Your routine on this phone stays.",
                "Delete", () -> CircleStore.ask(a, api -> api.call("delete"), r -> {
                    if (r.ok) {
                        CircleStore.forget(a);
                        refresh();
                        a.toastText("Your Circle account is deleted");
                    } else problem(r);
                })));
        new DBuilder(a).setTitle("Your Circle account").setItems(names.toArray(new String[0]), (d, w) -> acts.get(w).run()).show();
    }

    private void blocked() {
        CircleStore.ask(a, api -> api.call("state"), r -> {
            if (!r.ok) {
                problem(r);
                return;
            }
            final List<CircleClient.Person> who = CircleClient.people(r, "blocked");
            if (who.isEmpty()) {
                a.toastText("You have not blocked anyone");
                return;
            }
            LinearLayout in = CircleKit.sheet(a);
            in.addView(Ui.label(a, "You and a blocked person do not see each other in any circle. Tap a name to unblock.", 15, Ui.MUTED, false), Ui.wide(a, 0));
            final android.app.AlertDialog[] dlg = new android.app.AlertDialog[1];
            for (CircleClient.Person p : who) {
                LinearLayout row = Kit.line(a);
                row.setMinimumHeight(a.dp(56));
                row.addView(CircleKit.mark(a, p));
                row.addView(CircleKit.own(a, p.name, 17, Ui.INK, true), CircleKit.after(a, 14));
                row.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
                row.setOnClickListener((View v) -> {
                    if (dlg[0] != null) dlg[0].dismiss();
                    CircleStore.ask(a, api -> api.call("block", "person", p.id, "on", false), x -> {
                        if (x.ok) reload();
                        else problem(x);
                    });
                });
                in.addView(row, Ui.wide(a, 6));
            }
            dlg[0] = new DBuilder(a).setTitle("Blocked people").setView(in).setPositiveButton("Close", null).show();
        });
    }
}
