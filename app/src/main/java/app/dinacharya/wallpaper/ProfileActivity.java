package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * The one sign-in of the app, and the profile. One tap on "Continue with Google" gives the backup its place in Google Drive and, with Pro, opens the
 * study groups. The first time the person sets the profile up; after that this is the page of their account. Nothing in the app needs it but those two.
 */
public final class ProfileActivity extends CircleScreen {
    private static final String BEGIN = "begin", AGAIN = "again", PAGE = "page";
    private static final int REQ = 82;
    private static final int SIGN = 0, SET = 1, ME = 2, SEE = 3;

    private int page;
    /** The page was opened to sign in for something else (a group, the backup), and closes when that is done. */
    private boolean passing;
    private boolean busy;
    private PickerAuth.Callback google;
    // what is being set up
    private EditText name;
    private String typed = "", face = "", exam = "";
    private int tint;
    private boolean hours, live, allExams;
    private LinearLayout preview, faces;

    /** The page of the account, or the sign-in when there is none yet. */
    static void open(Activity a) {
        a.startActivity(new Intent(a, ProfileActivity.class));
    }

    /** Goes to Google at once; {@code again} also when somebody is signed in already (the permission has ended, or Drive was not allowed). */
    static void signIn(Activity a, boolean again) {
        a.startActivity(new Intent(a, ProfileActivity.class).putExtra(BEGIN, true).putExtra(AGAIN, again));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        frame(b, "", "");
        note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        passing = getIntent() != null && getIntent().getBooleanExtra(BEGIN, false);
        load();
        if (b != null) {
            page = b.getInt(PAGE);
            typed = b.getString("typed", typed);
            face = b.getString("face", face);
            exam = b.getString("exam", exam);
            tint = b.getInt("tint", tint);
            hours = b.getBoolean("hours", hours);
            live = b.getBoolean("live", live);
            draw();
            return;
        }
        String at = getIntent() == null ? null : getIntent().getStringExtra(PAGE);
        page = in() ? ProfileStore.made(this) ? ME : SET : SIGN;
        if ("see".equals(at)) page = SEE;
        draw();
        if (passing) begin(getIntent().getBooleanExtra(AGAIN, false));
    }

    private boolean in() {
        return new AccountStore(this).signedIn() || CircleStore.signedIn(this);
    }

    private void load() {
        typed = ProfileStore.name(this);
        face = ProfileStore.face(this);
        tint = ProfileStore.tint(this);
        exam = ProfileStore.exam(this);
        hours = ProfileStore.hours(this);
        live = ProfileStore.live(this);
    }

    @Override
    protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        o.putInt(PAGE, page);
        o.putString("typed", name == null ? typed : name.getText().toString());
        o.putString("face", face);
        o.putString("exam", exam);
        o.putInt("tint", tint);
        o.putBoolean("hours", hours);
        o.putBoolean("live", live);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (page == ME && !busy) draw();   // the backup may have been switched on meanwhile
    }

    @Override
    protected void back() {
        if ((page == SET && ProfileStore.made(this) || page == SEE) && !busy) {
            load();
            to(ME);
        } else finish();
    }

    private void to(int p) {
        page = p;
        note.setText("");
        frame.scroll.scrollTo(0, 0);
        draw();
    }

    private void draw() {
        box.removeAllViews();
        frame.foot.removeAllViews();
        frame.foot.setVisibility(View.GONE);
        name = null;
        under("");
        if (page == SIGN) welcome();
        else if (page == SET) setUp();
        else if (page == SEE) see();
        else account();
    }

    private void main(String label, View.OnClickListener click) {
        frame.foot.setVisibility(View.VISIBLE);
        frame.foot.addView(CircleKit.answer(this, true, -1, label, click), Ui.wide(this, 0));
    }

    // ------------------------------------------------------------------ signing in

    private void welcome() {
        frame.title.setText(Lang.tr("Sign in"));
        LinearLayout c = CircleKit.empty(this, box, Glyph.PEOPLE, Looks.STUDY, "One account for everything", "Your backup in Google Drive, and your study groups, on any phone.", 8);
        c.addView(CircleKit.answer(this, true, -1, "Continue with Google", v -> begin(false)), Ui.wide(this, 22));
        LinearLayout l = CircleKit.list(this, box, 12);
        CircleKit.item(this, l, CircleKit.icon(this, Glyph.CLOUD, Looks.STUDY), Lang.tr("Google Drive"), Lang.tr("Google asks for this too. The app sees only its own hidden folder, never your files."), null);
        CircleKit.item(this, l, CircleKit.icon(this, Glyph.EYE_OFF, Looks.STUDY), Lang.tr("Private"), Lang.tr("Others never see your email, apps, messages or location."), null);
        links();
        if (new AccountStore(this).deviceAuth().configured()) box.addView(Kit.link(this, "Other ways to sign in", v -> backup("backup")), Ui.wide(this, 2));
    }

    private void links() {
        LinearLayout r = Kit.line(this);
        r.setGravity(Gravity.CENTER);
        r.addView(Kit.link(this, "Terms", v -> CircleKit.web(this, "terms.html")));
        r.addView(Kit.link(this, "Privacy policy", v -> CircleKit.web(this, "privacy.html")));
        box.addView(r, Ui.wide(this, 6));
    }

    private void backup(String what) {
        startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_OPEN, what).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }

    private void busy(boolean on) {
        busy = on;
        note.setText(on ? "One moment\u2026" : "");
        frame.body.setAlpha(on ? 0.6f : 1f);
    }

    /** First who it is and the place for the backup; then, with Pro, the groups with a key of their own that cannot open the Drive. */
    private void begin(boolean again) {
        if (busy) return;
        if (!again && new AccountStore(this).signedIn()) {
            groups();
            return;
        }
        ask(true);
    }

    /** Google's own page. The first token can be an old one that the phone kept and Google refuses: then it is forgotten and asked for once more. */
    private void ask(final boolean once) {
        busy(true);
        google(PickerAuth.request(), new PickerAuth.Callback() {
            @Override
            public void token(String token) {
                account(token, PickerAuth.driveGiven, once);
            }

            @Override
            public void failed(String message, boolean useCodeInstead) {
                wrong(message);
            }
        });
    }

    private void google(com.google.android.gms.auth.api.identity.AuthorizationRequest what, PickerAuth.Callback cb) {
        google = cb;
        PickerAuth.begin(this, what, REQ, new PickerAuth.Callback() {
            @Override
            public void token(String token) {
                google = null;
                cb.token(token);
            }

            @Override
            public void failed(String message, boolean useCodeInstead) {
                google = null;
                cb.failed(message, useCodeInstead);
            }
        });
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != REQ) return;
        PickerAuth.Callback cb = google;
        google = null;
        if (cb == null) {   // the page was made again while Google's was open: the button is there for another try
            busy(false);
            return;
        }
        PickerAuth.answer(this, result, data, cb);
    }

    private void wrong(String message) {
        busy(false);
        if (isFinishing()) return;
        new DBuilder(this).setTitle("Could not sign in").setMessage(message).setPositiveButton("Close", null).setNeutralButton("Other ways to sign in", (d, w) -> backup("backup")).show();
    }

    /** Reads the name of the account and looks for a backup. A backup of another phone is never replaced before the person has decided about it. */
    private void account(final String token, final boolean drive, final boolean once) {
        final Context app = getApplicationContext();
        new Thread(() -> {
            String err = null;
            final CloudDrive d = new CloudDrive(new Http.Url(), fresh -> {
                if (fresh) throw new Tokens.CloudException("Google did not accept the sign-in. Please sign in again.", 401, true);
                return token;
            });
            try {
                CloudDrive.Profile me = d.me();
                AccountStore s = new AccountStore(app);
                boolean other = !s.email().isEmpty() && !s.email().equals(me.email);
                s.signedInAs(AccountStore.PICKER, me.email, me.name, me.sub);
                s.setDrive(drive);
                if (other) s.setFound("");
                if (drive) try {
                    CloudDrive.FileInfo f = CloudBackup.find(d);
                    if (f != null && s.lastOk() <= 0) {
                        s.setHold(true);
                        s.setFound(BackupPage.day(f));
                    }
                    s.setRestoreAsked();
                } catch (java.io.IOException | RuntimeException e) {
                    CrashLog.note(app, "look for a backup", e);   // nothing is backed up by itself until this has been answered
                }
            } catch (java.io.IOException | RuntimeException e) {
                CrashLog.note(app, "sign-in " + d.refusal, e);
                if (e instanceof Tokens.CloudException && ((Tokens.CloudException) e).code == 401) {
                    PickerAuth.forget(app, token);
                    if (once) {
                        runOnUiThread(() -> {
                            if (!isFinishing() && !isDestroyed()) ask(false);
                        });
                        return;
                    }
                }
                err = e.getMessage() == null ? "Sign-in failed." : Lang.tr(e.getMessage()) + (d.refusal.isEmpty() ? "" : "\n\nGoogle: " + d.refusal);
            }
            final String error = err;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (error != null) {
                    wrong(error);
                    return;
                }
                DriveJob.schedule(this);
                busy(false);
                groups();
            });
        }, "sign-in").start();
    }

    /** The study groups, for those who have them. */
    private void groups() {
        if (!CircleStore.pro(this) || CircleStore.signedIn(this)) {
            done();
            return;
        }
        load();
        if (typed.isEmpty()) {   // Google told no name: it is asked for first, and saving signs in
            to(SET);
            return;
        }
        enter(typed, this::done);
    }

    private void enter(final String as, final Runnable then) {
        enter(as, then, true);
    }

    private void enter(final String as, final Runnable then, final boolean once) {
        busy(true);
        google(PickerAuth.whoOnly(this), new PickerAuth.Callback() {
            @Override
            public void token(String token) {
                CircleStore.ask(ProfileActivity.this, api -> api.call("signin", "token", token, "name", as), r -> {
                    busy(false);
                    if (!r.ok) {
                        final boolean old = java.util.Arrays.asList("google", "expired", "person").contains(r.str("why"));   // a token the phone kept too long
                        if (old) new Thread(() -> {
                            PickerAuth.forget(getApplicationContext(), token);
                            if (once) runOnUiThread(() -> {
                                if (!isFinishing() && !isDestroyed()) enter(as, then, false);
                            });
                        }, "forget token").start();
                        if (old && once) busy(true);
                        else note.setText(r.error);
                        return;
                    }
                    CircleStore.signedInAs(ProfileActivity.this, r.str("session"), r.str("name"));
                    boolean here = ProfileStore.made(ProfileActivity.this), there = CircleClient.yes(CircleStore.profile(r), "made");
                    ProfileStore.take(ProfileActivity.this, CircleStore.profile(r), r.str("name"));
                    load();
                    if (here && !there) send(then);   // it was set up before there was Pro
                    else then.run();
                    CircleStore.syncSoon(ProfileActivity.this);
                });
            }

            @Override
            public void failed(String message, boolean useCodeInstead) {
                wrong(message);
            }
        });
    }

    private void done() {
        load();
        if (!ProfileStore.made(this)) to(SET);
        else if (passing && new AccountStore(this).found().isEmpty()) {
            setResult(RESULT_OK);
            finish();
        } else to(ME);
    }

    // ------------------------------------------------------------------ setting the profile up

    private void setUp() {
        final boolean first = !ProfileStore.made(this);
        frame.title.setText(Lang.tr(first ? "Set up your profile" : "Edit profile"));
        preview = Kit.column(this);
        preview.setGravity(Gravity.CENTER_HORIZONTAL);
        box.addView(preview, Ui.wide(this, 4));
        faces = Kit.column(this);
        box.addView(faces, Ui.wide(this, 0));
        looks();

        CircleKit.section(this, box, "Your name in groups", null, 18);
        name = CircleKit.field(this, "Name", typed, 24, false);
        name.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                typed = s.toString().trim();
                note.setText("");
                head();
            }
        });
        box.addView(name, Ui.wide(this, 6));

        CircleKit.section(this, box, "Preparing for", null, 18);
        final LinearLayout e = Kit.column(this);
        box.addView(e, Ui.wide(this, 4));
        exams(e);

        if (first) {
            LinearLayout l = CircleKit.list(this, box, 18);
            CircleKit.toggle(this, l, "Show my study hours", "Only to people in my groups", hours, on -> hours = on);
            CircleKit.toggle(this, l, "Show when I am studying", "My lamp is lit for the group", live, on -> live = on);
        }
        main(first ? "Save and continue" : "Save", v -> save());
    }

    private void exams(final LinearLayout into) {
        into.removeAllViews();
        String[] all = HallKit.examNames();
        int at = HallKit.exam(exam), most = allExams || at >= 5 ? all.length : 5;
        String[] some = java.util.Arrays.copyOf(all, most == all.length ? most : most + 1);
        if (most < all.length) some[most] = Lang.tr("More");
        into.addView(CircleKit.wrappedTyped(this, some, i -> i < most && !exam.isEmpty() && HallKit.EXAMS[i].equals(exam), i -> {
            if (i == most) allExams = true;
            else exam = HallKit.EXAMS[i].equals(exam) ? "" : HallKit.EXAMS[i];
            exams(into);
        }), Ui.wide(this, 0));
    }

    private void head() {
        preview.removeAllViews();
        CircleClient.Person p = new CircleClient.Person();
        p.me = true;
        p.name = typed;
        p.face = face;
        p.tint = tint;
        preview.addView(new CircleDraw.Face(this, p, 84), new LinearLayout.LayoutParams(-2, -2));
    }

    /** The symbols and the colours. Male, female and other come first; the letter of the name and the small pictures are as good. */
    private void looks() {
        head();
        faces.removeAllViews();
        int[] order = {1, 2, 3, 0, 4, 5, 6, 7, 8, 9, 10, 11};
        for (int from = 0; from < order.length; from += 4) {
            LinearLayout r = Kit.line(this);
            for (int i = from; i < from + 4; i++) r.addView(choice(order[i]), Kit.grow());
            faces.addView(r, Ui.wide(this, from == 0 ? 10 : 2));
        }
        LinearLayout r = Kit.line(this);
        r.setGravity(Gravity.CENTER);
        for (int i = 0; i < ProfileStore.TINTS; i++) {
            final int k = i;
            CircleClient.Person p = new CircleClient.Person();
            p.tint = i;
            View dot = new View(this);
            android.graphics.drawable.GradientDrawable g = Ui.box(this, CircleKit.ground(p), 0, 16);
            boolean on = tint == i;
            if (on) g.setStroke(Ui.dp(this, 2), Ui.TEAL_DARK);
            else g.setStroke(Math.max(1, Ui.dp(this, 1)), CircleKit.edge());
            int in = Ui.dp(this, 8);
            dot.setBackground(new android.graphics.drawable.InsetDrawable(g, in));
            dot.setContentDescription(Lang.tr("Colour") + " " + (i + 1));
            dot.setSelected(on);
            dot.setOnClickListener(v -> {
                tint = tint == k ? -1 : k;
                looks();
            });
            r.addView(dot, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        }
        faces.addView(r, Ui.wide(this, 8));
    }

    private View choice(final int i) {
        final String key = ProfileStore.FACES[i];
        boolean on = face.equals(key);
        LinearLayout t = Kit.column(this);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        int fill = on ? Ui.TONAL : CircleKit.calm(), ink = on ? CircleKit.tonalInk() : CircleKit.accentOn(CircleKit.calm());
        View mark;
        if (ProfileStore.glyph(key) >= 0) {
            Glyph g = new Glyph(this, ProfileStore.glyph(key), ink);
            int in = Ui.dp(this, 11);
            g.setPadding(in, in, in, in);
            mark = g;
        } else {
            TextView l = CircleKit.own(this, CircleClient.initial(typed.isEmpty() ? "A" : typed), 18, ink, true);
            l.setGravity(Gravity.CENTER);
            l.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            mark = l;
        }
        android.graphics.drawable.GradientDrawable b = Ui.box(this, fill, 0, 24);
        if (on) b.setStroke(Ui.dp(this, 2), Ui.TEAL_DARK);
        mark.setBackground(b);
        t.addView(mark, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        TextView n = Ui.label(this, ProfileStore.FACE_NAMES[i], 12, on ? Ui.INK : Ui.MUTED, on);
        n.setGravity(Gravity.CENTER);
        n.setSingleLine(true);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.addView(n, Ui.wide(this, 4));
        t.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
        t.setContentDescription(Lang.tr(ProfileStore.FACE_NAMES[i]));
        t.setSelected(on);
        t.setOnClickListener(v -> {
            face = key;
            looks();
        });
        return t;
    }

    private void save() {
        if (busy) return;
        if (typed.isEmpty()) {
            note.setText("Type your name first.");
            return;
        }
        final Runnable kept = () -> {
            ProfileStore.save(this, typed, face, tint, exam);
            ProfileStore.share(this, hours, live);
        };
        if (CircleStore.signedIn(this)) {
            send(() -> {
                kept.run();
                after();
            });
        } else {
            kept.run();
            if (CircleStore.pro(this) && new AccountStore(this).signedIn()) enter(typed, this::after);
            else after();
        }
    }

    private void after() {
        if (passing && new AccountStore(this).found().isEmpty()) {
            setResult(RESULT_OK);
            finish();
        } else to(ME);
    }

    /** Tells the server; what is wrong with a name is said by it. */
    private void send(final Runnable then) {
        busy(true);
        final String as = typed;
        CircleStore.ask(this, api -> api.call("profile", "name", as, "face", face, "tint", tint, "exam", exam), r -> {
            busy(false);
            if (!r.ok) {
                note.setText(r.error);
                return;
            }
            CircleStore.setName(this, r.str("name"));
            ProfileStore.take(this, r.data, r.str("name"));
            CircleStore.syncSoon(this);
            then.run();
        });
    }

    // ------------------------------------------------------------------ the account

    private void account() {
        frame.title.setText(Lang.tr("My profile"));
        final AccountStore acc = new AccountStore(this);
        final boolean groups = CircleStore.signedIn(this);
        LinearLayout h = Kit.column(this);
        h.setGravity(Gravity.CENTER_HORIZONTAL);
        h.addView(new CircleDraw.Face(this, ProfileStore.me(this), 84), new LinearLayout.LayoutParams(-2, -2));
        TextView n = Ui.display(this, "", 24, Ui.INK);
        CircleKit.asTyped(n);
        n.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        n.setText(ProfileStore.name(this));
        h.addView(n, Ui.wide(this, 4));
        String e = HallKit.examName(ProfileStore.exam(this));
        TextView u = CircleKit.own(this, e.isEmpty() ? acc.email() : Lang.tr("Preparing for") + ": " + e, 15, Ui.MUTED, false);
        u.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        h.addView(u, Ui.wide(this, 2));
        box.addView(h, Ui.wide(this, 4));

        if (!acc.found().isEmpty()) {
            LinearLayout c = CircleKit.card(this, box, 16);
            c.addView(CircleKit.head(this, "A backup was found", null), Ui.wide(this, 0));
            c.addView(CircleKit.quiet(this, Lang.tr("Made on") + ": " + CircleKit.date(acc.found(), "d MMMM yyyy") + ". " + Lang.tr("It has your routine, settings and history.")), Ui.wide(this, 4));
            CircleKit.pair(this, c, CircleKit.answer(this, false, -1, "Not now", v -> {
                acc.setFound("");
                if (passing) finish();
                else draw();
            }), CircleKit.answer(this, true, -1, "Restore", v -> {
                acc.setFound("");
                backup("restore");
            }), 14);
        }

        LinearLayout l = CircleKit.list(this, box, 16);
        final String tag = ProfileStore.tag(this);
        if (groups && !tag.isEmpty()) {
            CircleKit.tap(this, l, CircleKit.icon(this, Glyph.PERSON, Looks.STUDY), Lang.tr("Member ID") + ": " + CircleClient.spaced(tag), Lang.tr("Friends can add you to a group with it. It never changes."), CircleKit.small(this, "Copy", v -> copy(tag)), () -> copy(tag));
        }
        CircleKit.tap(this, l, Glyph.EDIT, Looks.STUDY, "Edit profile", "Name, symbol, colour and exam", () -> to(SET));
        CircleKit.tap(this, l, Glyph.EYE, Looks.STUDY, "What others see", "For the groups you join from now on", () -> to(SEE));

        l = CircleKit.list(this, box, 12);
        final boolean on = acc.signedIn();
        String said = !on ? "Off, tap to sign in" : !acc.drive() ? "Google Drive is not allowed yet" : acc.lastOk() > 0 ? "On" : Cloud.autoAllowed(this) ? "On, the first one comes soon" : "Tap Back up now to make the first one.";
        CircleKit.tap(this, l, Glyph.CLOUD, Looks.STUDY, "Backup", said, () -> {
            if (!on || !acc.drive()) begin(true);
            else backup("backup");
        });
        if (groups) CircleKit.tap(this, l, Glyph.SHIELD, Looks.STUDY, "Blocked people", "You do not see each other in any group", this::blocked);
        CircleKit.tap(this, l, Glyph.HELP, Looks.STUDY, "How study groups work", null, () -> new DBuilder(this).setTitle("How study groups work").setMessage(CirclePage.HOW).setPositiveButton("Got it", null).show());

        l = CircleKit.list(this, box, 12);
        CircleKit.tap(this, l, Glyph.EXIT, Looks.STUDY, "Sign out", acc.email().isEmpty() ? null : "From backup and study groups on this phone", this::signOut);
        if (groups) CircleKit.danger(this, l, Glyph.TRASH, "Delete my account", "Your name and numbers leave the server", this::delete);
        links();
    }

    private void copy(String tag) {
        android.content.ClipboardManager m = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (m == null) return;
        m.setPrimaryClip(android.content.ClipData.newPlainText("Member ID", CircleClient.spaced(tag)));
        say("Copied");
    }

    /** What a new group is shown at first. Each group can be changed on its own, on its page "What I share". */
    private void see() {
        frame.title.setText(Lang.tr("What others see"));
        LinearLayout l = CircleKit.list(this, box, 8);
        CircleKit.toggle(this, l, "Show my study hours", "Only to people in my groups", hours, on -> {
            hours = on;
            ProfileStore.share(this, hours, live);
        });
        CircleKit.toggle(this, l, "Show when I am studying", "My lamp is lit for the group", live, on -> {
            live = on;
            ProfileStore.share(this, hours, live);
        });
        CircleKit.foot(this, box, "For the groups you join from now on. For a group you are in, open it and choose What I share.");
        CircleKit.foot(this, box, "Everyone in a group sees your name, your symbol and, when two names are the same, your member ID.");
    }

    private void blocked() {
        CircleStore.ask(this, api -> api.call("state"), r -> {
            if (!r.ok) {
                CircleKit.failed(this, r);
                if (r.signedOut) draw();
                return;
            }
            final List<CircleClient.Person> who = CircleClient.people(r, "blocked");
            if (who.isEmpty()) {
                say("You have not blocked anyone");
                return;
            }
            LinearLayout in = CircleKit.sheet(this);
            in.addView(Ui.label(this, "You and a blocked person do not see each other in any group. Tap a name to unblock.", 15, Ui.MUTED, false), Ui.wide(this, 0));
            final android.app.AlertDialog[] dlg = new android.app.AlertDialog[1];
            for (CircleClient.Person p : who) {
                LinearLayout row = Kit.line(this);
                row.setMinimumHeight(Ui.dp(this, 56));
                row.addView(CircleKit.mark(this, p));
                row.addView(CircleKit.own(this, p.name, 17, Ui.INK, true), CircleKit.after(this, 14));
                row.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
                row.setOnClickListener((View v) -> {
                    if (dlg[0] != null) dlg[0].dismiss();
                    CircleStore.ask(this, api -> api.call("block", "person", p.id, "on", false), x -> {
                        if (x.ok) CircleStore.syncSoon(this);
                        else CircleKit.failed(this, x);
                    });
                });
                in.addView(row, Ui.wide(this, 6));
            }
            dlg[0] = new DBuilder(this).setTitle("Blocked people").setView(in).setPositiveButton("Close", null).show();
        });
    }

    private void signOut() {
        CircleKit.sure(this, "Sign out?", "Automatic backups stop. Your data stays on this phone, and the last backup stays in your Google Drive."
                + (CircleStore.signedIn(this) ? " You are signed out of your study groups too, and stay a member." : ""), "Sign out", () -> leave(false));
    }

    private void delete() {
        CircleKit.sureRed(this, "Delete your account?", "You leave every group, and your name, your profile and all your numbers are deleted from the server. This cannot be undone. Your routine stays on this phone, and your backup stays in your Google Drive.",
                "Delete", () -> leave(true));
    }

    private void leave(final boolean delete) {
        if (busy) return;
        busy(true);
        final Context app = getApplicationContext();
        new Thread(() -> {
            CircleClient.Answer r = null;
            if (CircleStore.signedIn(app)) try {
                r = CircleStore.client(app).call(delete ? "delete" : "signout");
            } catch (RuntimeException e) {
                CrashLog.note(app, "account leave", e);
            }
            final boolean failed = delete && (r == null || !r.ok && !r.signedOut);   // a deletion that did not happen must not look like one
            final CircleClient.Answer got = r;
            if (!failed) {
                CircleStore.forget(app);
                ProfileStore.forget(app);
                Cloud.signOut(app);
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                busy(false);
                if (failed) {
                    note.setText(got == null ? CircleClient.DOWN : got.error);
                    return;
                }
                say(delete ? "Your account is deleted" : "Signed out");
                finish();
            });
        }, "sign-out").start();
    }
}
