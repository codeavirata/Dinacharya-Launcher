package app.dinacharya.wallpaper;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.AbsSeekBar;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * The main screen: five tabs on a bar at the bottom (Home, Routine, Circle, Insights, Settings; Backup is a page of Settings).
 * Holds the routine being edited and saves it; the tabs themselves are in the *Page classes.
 */
public class MainActivity extends LangActivity {
    static final int TAB_HOME = 0, TAB_ROUTINE = 1, TAB_CIRCLE = 2, TAB_INSIGHTS = 3, TAB_BACKUP = 4, TAB_SETTINGS = 5;
    /** How the app is used (see {@link AppMode}): Simple has no Routine and no Insights tab. Read when the screen is made; a switch remakes it. */
    private int appMode = AppMode.ROUTINE;
    private static final String[] TAB_NAMES = {"Home", "Routine", "Groups", "Insights", "Backup", "Settings"};
    private static final int[] TAB_ICONS = {Glyph.HOME, Glyph.ROUTINE, Glyph.LAMP, Glyph.CHART, Glyph.CLOUD, Glyph.GEAR};
    static final int REQ_GOOGLE = 81;
    /** An extra other screens can send to open a page: "pro" opens the Dinacharya Pro page, "ready" shows the end-of-setup message. */
    static final String EXTRA_OPEN = "open";
    /** Set once the guided walkthrough has been finished or skipped. */
    static final String PREF_GUIDE_SEEN = "guide_seen";
    /** Typing is saved this long after the last key, so the phone is not busy on every letter. */
    private static final long SAVE_DELAY_MS = 500;
    private static final long UNDO_MS = 6000;

    private Routine routine;
    ExtraSections extras;
    private final Page[] pages = new Page[6];
    /** The screen the pages and the bottom bar sit in: the guided walkthrough draws over it. */
    private FrameLayout shellRoot;
    private GuideOverlay guide;
    /** What the system bars (and the keyboard) take: left, top, right, bottom. The root consumes the insets, so the screens over it read them from here. */
    private final int[] room = new int[4];
    /** Places on the pages that the guided walkthrough can point at, by name (see {@link WalkSteps}). They are held weakly: a page that is made again marks its new views. */
    private final java.util.Map<String, java.lang.ref.WeakReference<View>> marks = new java.util.HashMap<>();
    private final Glyph[] tabIcons = new Glyph[6];
    private final TextView[] tabLabels = new TextView[6];
    private final View[] tabPills = new View[6];
    private FrameLayout content;
    private int tab = -1;
    private final List<PosterView> previews = new ArrayList<>();

    private final Handler ui = new Handler(Looper.getMainLooper());
    /**
     * Counts every change that a page could show (anything saved, the alarms, Pro, a return to the app). A page that was brought up to date
     * at the present count need not be built again when it is switched to.
     */
    private long revision = 1;
    /** When the screen was last touched, so the pages not yet seen are built while the person is not doing anything. */
    private long lastTouch;
    private int warmNext;
    private boolean watching = true;
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener prefsWatch = (p, k) -> revision++;
    private boolean savePending;
    private final Runnable saveTask = new Runnable() {
        @Override
        public void run() {
            persistNow();
        }
    };

    /** Builds the tabs not yet seen, one at a time and only while the screen is quiet, so the first visit to each is not a pause. */
    private final Runnable warm = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed() || tab < 0) return;
            if (SystemClock.uptimeMillis() - lastTouch < 900) {
                ui.postDelayed(this, 700);
                return;
            }
            int[] order = {TAB_ROUTINE, TAB_INSIGHTS, TAB_SETTINGS, TAB_CIRCLE, TAB_BACKUP};
            while (warmNext < order.length) {
                int t = order[warmNext++];
                Page p = pages[t];
                if (p == null || p.built() || !AppMode.shows(appMode, t)) continue;   // a tab this style does not have is never built
                try {
                    p.view();
                    if (t == TAB_ROUTINE) {   // its slots are the longest to draw
                        p.refresh();
                        p.stamp(revision);
                    }
                } catch (RuntimeException e) {
                    CrashLog.note(MainActivity.this, "prepare " + TAB_NAMES[t], e);
                }
                break;
            }
            if (warmNext < order.length) ui.postDelayed(this, 450);
        }
    };

    private LinearLayout undoBar;
    private TextView undoText;
    private TextView barBtn;
    /** What the bar's button does. Each action hides the bar itself. */
    private Runnable barAction;
    private String undoSnapshot;
    private final Runnable hideUndo = new Runnable() {
        @Override
        public void run() {
            hideUndoBar();
        }
    };

    private PickerAuth.Callback googleCallback;
    private final Pro.Listener proListener = this::monetizationChanged;
    /** The count of pass resets this screen has taken into account (see {@link PassSettle}). */
    private int passEpoch;
    /** True while the "make Dinacharya your home app again" offer has been made during this visit. */
    private boolean homeOffered;
    private final Runnable passTimer = () -> {
        settlePass();
        monetizationChanged();   // the locked and open states of the pages follow the end of the pass
    };

    // ------------------------------------------------------------------ life cycle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SettingsPage.reopenAt(savedInstanceState != null ? savedInstanceState.getInt("settings_page", SettingsPage.MENU) : SettingsPage.MENU,
                savedInstanceState != null ? savedInstanceState.getInt("settings_down", 0) : 0);
        CrashLog.install(this);
        PassSettle.run(this);   // a video pass that ended while the app was closed gives its changes back first
        passEpoch = PassSettle.epoch();
        routine = Store.load(this);
        startOfDayByDefault();
        Store.since(this);
        extras = new ExtraSections(this);
        appMode = Modes.get(this);
        final boolean setup = savedInstanceState == null && Modes.startSetup(this);   // switched to Routine before the switch opened the setup
        pages[TAB_HOME] = homePage();
        pages[TAB_ROUTINE] = new RoutinePage(this);
        pages[TAB_CIRCLE] = new CirclePage(this);
        pages[TAB_INSIGHTS] = new InsightsPage(this);
        pages[TAB_BACKUP] = new BackupPage(this);
        pages[TAB_SETTINGS] = new SettingsPage(this);
        buildShell();
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }
        watchSaved();
        int start = savedInstanceState != null ? savedInstanceState.getInt("tab", TAB_HOME) : TAB_HOME;
        go(start);
        ui.postDelayed(warm, 1200);
        if (setup) ui.post(this::openSetup);
        else if (savedInstanceState == null) handleOpenExtra(getIntent());

        AlarmScheduler.reschedule(this);
        DayCloser.schedule(this);
        DriveJob.schedule(this);
        Pro.get(this).addListener(proListener);
        Ads.get().setOnReady(this::monetizationChanged);
        Pro.get(this).start();
        Ads.get().start(this);
        PassSettle.schedule(this);
        showPassMessage();
        armPassTimer();
        // Close any finished days that were missed while the phone was off, then refresh what shows them.
        final Context app = getApplicationContext();
        new Thread(() -> {
            try {
                DayCloser.closeFinished(app);
            } catch (RuntimeException e) {
                CrashLog.note(app, "closing days", e);
            }
            runOnUiThread(() -> {
                if (!isFinishing()) refreshVisible();
            });
        }, "close-days").start();
    }

    /** Any change to what the app has saved counts as a change a page may have to show. */
    private void watchSaved() {
        try {
            Store.prefs(this).registerOnSharedPreferenceChangeListener(prefsWatch);
            getSharedPreferences("pro", MODE_PRIVATE).registerOnSharedPreferenceChangeListener(prefsWatch);
            getSharedPreferences("account", MODE_PRIVATE).registerOnSharedPreferenceChangeListener(prefsWatch);
        } catch (RuntimeException e) {
            CrashLog.note(this, "watch saved", e);
            watching = false;   // without the watch no page may be skipped
        }
    }

    /** The count of changes pages could show; see {@link Page#upToDate(long)}. */
    long revision() {
        return revision;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        lastTouch = SystemClock.uptimeMillis();
        return super.dispatchTouchEvent(e);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOpenExtra(intent);
    }

    /** Opens the page another screen asked for (the home screen's "See Pro", for one). */
    private void handleOpenExtra(Intent intent) {
        if (intent == null) return;
        final int step = intent.getIntExtra(WalkSteps.EXTRA_STEP, -1);
        if (step >= 0) {   // the walkthrough carries on here (from the home screen's Back)
            intent.removeExtra(WalkSteps.EXTRA_STEP);
            ui.postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) startGuide(step);
            }, 350);
        }
        String open = intent.getStringExtra(EXTRA_OPEN);
        if (open == null) return;
        intent.removeExtra(EXTRA_OPEN);
        if (open.startsWith("circle")) {   // a circle's link, with its code after the slash
            go(TAB_CIRCLE);
            if (tab == TAB_CIRCLE) ((CirclePage) pages[TAB_CIRCLE]).offer(CircleClient.code(open));
            else new DBuilder(this).setTitle("Study groups").setMessage("Study groups are part of Planner. You can switch the style in Settings.").setPositiveButton("OK", null).show();
        } else if ("pro".equals(open)) openPro();
        else if ("alarms".equals(open)) {
            go(TAB_SETTINGS);
            ((SettingsPage) pages[TAB_SETTINGS]).open(SettingsPage.ALARMS);
        } else if ("look".equals(open)) {
            go(TAB_SETTINGS);
            ((SettingsPage) pages[TAB_SETTINGS]).open(SettingsPage.LOOK);
        } else if ("ready".equals(open)) {
            showReady();
        } else if ("plan".equals(open)) {
            openPlan();
        } else if ("change_plan".equals(open) || "slot_todos".equals(open)) {
            // from the quick card on the home screen: the Home tab, on that very sheet
            go(TAB_HOME);
            if (pages[TAB_HOME] instanceof HomePage) ((HomePage) pages[TAB_HOME]).quick(open);   // Simple has no slot to open
        }
    }

    /** Takes the person to the routine so the day can be planned again (after a day off). */
    void openPlan() {
        go(TAB_ROUTINE);
        toastText("Make the schedule for the rest of today, then save it");
    }

    /** The end of the first-run welcome: everything is set up, and what to do next. */
    private void showReady() {
        try {
            final boolean home = HomeRole.isDefault(this);
            android.app.AlertDialog.Builder b = new DBuilder(this)
                    .setTitle("You\u2019re all set")
                    .setMessage(home
                            ? "Press the Home button to see your day. Everything else is here in the dashboard: your routine, insights, backup and settings."
                            : "One more step: make Dinacharya your home app, so your day is what you see when you press Home. "
                            + "Everything else is here in the dashboard: your routine, insights, backup and settings.")
                    .setNegativeButton("Stay here", null)
                    .setNeutralButton("Show me around", (d, w) -> startGuide(0));
            if (home) {
                b.setPositiveButton("Go to my home screen", (d, w) -> startActivity(new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
            } else {
                b.setPositiveButton("Make it my home app", (d, w) -> HomeRole.request(this));
            }
            b.show();
        } catch (RuntimeException e) {
            CrashLog.note(this, "ready message", e);
        }
    }

    /**
     * The first slot is the start-of-day alarm by default. A routine saved before that was so gets it once, here; after that the choice
     * is the person's (the slot's bell undoes it) and is never put back.
     */
    private void startOfDayByDefault() {
        try {
            android.content.SharedPreferences p = Store.prefs(this);
            if (p.getBoolean("start_of_day_default", false)) return;
            p.edit().putBoolean("start_of_day_default", true).apply();
            if (routine.wakeIndex() < 0 && routine.setWake(0, true)) Store.save(this, routine);
        } catch (RuntimeException e) {
            CrashLog.note(this, "start of day default", e);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
        if (pages[TAB_SETTINGS] instanceof SettingsPage) {
            out.putInt("settings_page", ((SettingsPage) pages[TAB_SETTINGS]).openPage());
            out.putInt("settings_down", ((SettingsPage) pages[TAB_SETTINGS]).down());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        LookStore.forgetEvening();
        SkyStore.onScreen(this);
        ui.postDelayed(() -> Insets.noteBar(this), 600);   // once the screen has been laid out
        revision++;   // the phone's settings, the clock and the other apps may have changed while this screen was away
        syncAlarmSwitch();   // a setup screen may have switched alarms on while this one was behind it
        if (AlarmService.showIfRinging(this)) return;
        Pro.get(this).start();
        settlePass();
        HomeRole.look(this);
        StrongMode.afterReturn(this);   // the strong lock runs whenever something is locked or paused and it is allowed; asks for the next permission
        Quiet.refresh(this);   // library mode may have begun or ended while the app was closed
        InstallReferrerReader.check(this, () -> InviteOffer.maybeShow(this));   // the code of a friend's invite link, read once after an install from Play
        ui.postDelayed(() -> InviteOffer.maybeShow(this), 2500);   // the offer waits for the other first-run questions
        CircleStore.opened(this, () -> {
            if (tab == TAB_HOME) ((HomePage) pages[TAB_HOME]).circleRead();
        });
        CircleStore.CircleJob.schedule(this);
        InviteSync.opened(this);   // free Pro days from invites: counts a day of use for a friend's record, collects rewards in the background
        RateApp.used(this);   // counts the days the app is in use, for the card that offers a rating on Google Play
        AppUpdate.onDashboard(this);   // looks for a new version on Google Play every few hours; never during Monk mode
        // The alarms and the wallpaper are looked at again every time the dashboard comes up (settlePass above saved first).
        Keeper.ensure(this, "dashboard");
        if (LookStore.news(this)) {   // said once, and only it this time: the other questions wait for the next visit
            ui.postDelayed(this::tellThemes, 700);
        } else if (HomeRole.lost(this) && !homeOffered) {
            homeOffered = true;   // once each time the dashboard is opened
            ui.postDelayed(() -> HomeRole.offerBack(this, 0), 600);
        } else {
            askForWallpaper();   // one question at a time: the home app first, the wallpaper when that is settled
        }
        for (PosterView p : previews) {
            p.refreshScreen();
            p.invalidate();
        }
        refreshVisible();
    }

    /** Android's preview is about to be opened (so it is not asked for twice). */
    private boolean wallAskPending;

    /**
     * The live wallpaper is part of the app. When it is not in place (the app was closed from App info, or another wallpaper was chosen)
     * Android's preview is opened here, in the app, when the dashboard comes up: at once the first time, and again after ten minutes if the
     * person turned it down (once a day when it was never set). It is never opened over the home screen: pressing Home must always
     * show the day, and the home screen paints it itself while the wallpaper is gone. See {@link WallpaperWatch#shouldAsk}.
     */
    private void askForWallpaper() {
        try {
            if (wallAskPending || isFinishing() || !wantsWallpaperAsk()) return;
            wallAskPending = true;
            ui.postDelayed(() -> {
                wallAskPending = false;
                if (isFinishing() || isDestroyed() || !wantsWallpaperAsk()) return;
                Store.prefs(this).edit().putLong(LauncherActivity.PREF_WALL_ASKED, System.currentTimeMillis()).apply();
                WallpaperSetup.request(this, Permissions.REQ_WALL);
            }, 1200);
        } catch (RuntimeException e) {
            wallAskPending = false;
            CrashLog.note(this, "wallpaper ask", e);
        }
    }

    private boolean wantsWallpaperAsk() {
        boolean setupDone = Store.prefs(this).getBoolean(SetupActivity.PREF_SETUP_DONE, false);
        long last = Store.prefs(this).getLong(LauncherActivity.PREF_WALL_ASKED, 0);
        long since = last == 0 ? -1 : Math.max(0, System.currentTimeMillis() - last);
        return WallpaperWatch.shouldAsk(WallpaperSetup.status(this), setupDone, since);
    }

    @Override
    protected void onPause() {
        if (savePending) persistNow();
        if (tab >= 0) pages[tab].hidden();
        super.onPause();
    }

    @Override
    protected void onStop() {
        homeOffered = false;   // the offer is made again the next time the dashboard comes back after being left
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(saveTask);
        ui.removeCallbacks(hideUndo);
        ui.removeCallbacks(passTimer);
        ui.removeCallbacks(warm);
        try {
            Store.prefs(this).unregisterOnSharedPreferenceChangeListener(prefsWatch);
            getSharedPreferences("pro", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(prefsWatch);
            getSharedPreferences("account", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(prefsWatch);
        } catch (RuntimeException ignored) {
            // the screen is closing anyway
        }
        Pro.get(this).removeListener(proListener);
        Ads.get().setOnReady(null);
        for (Page p : pages) {
            if (p != null) p.destroy();
        }
        super.onDestroy();
    }

    /** Back: close a sub-page, else go to Home, else leave the app. */
    // ------------------------------------------------------------------ the guided walkthrough

    /** Says that {@code v} is the place called {@code id} on its page, for the guided walkthrough. */
    void mark(String id, View v) {
        marks.put(id, new java.lang.ref.WeakReference<>(v));
    }

    /** The place called {@code id} if it is on the screen now (its tab is showing and it has a size), otherwise null. */
    View marked(String id) {
        java.lang.ref.WeakReference<View> r = marks.get(id);
        View v = r == null ? null : r.get();
        return v != null && v.isShown() && v.getWidth() > 0 && v.getHeight() > 0 ? v : null;
    }

    /** What the system bars take now: left, top, right, bottom. */
    int[] room() {
        return room;
    }

    /** Starts the guided walkthrough on the first step. */
    void startWalkthrough() {
        startGuide(0);
    }

    /** Starts the guided walkthrough at step {@code first}: over this screen, or, when the step is on the home screen, there. */
    void startGuide(int first) {
        if (shellRoot == null) return;
        if (guide != null) guide.stop();
        guide = new GuideOverlay(this, new GuideStage(), GuideOverlay.Look.app());
        guide.start(shellRoot, first);
    }

    /** Brings the Settings tab back to its menu, where the walkthrough's last steps are. */
    void settingsMenu() {
        Page p = pages[TAB_SETTINGS];
        if (p instanceof SettingsPage) ((SettingsPage) p).open(SettingsPage.MENU);
    }

    /** The dashboard as the walkthrough's stage: it moves to a step's tab, finds its place and hands the home screen's steps over. */
    private final class GuideStage implements GuideOverlay.Stage {
        @Override
        public boolean shows(WalkSteps.Step s) {
            return !s.onLauncher();
        }

        @Override
        public void enter(WalkSteps.Step s) {
            go(s.tab);
            if (s.tab == WalkSteps.SETTINGS) settingsMenu();
        }

        @Override
        public long settleMs(WalkSteps.Step s) {
            return 280;
        }

        @Override
        public RectF locate(WalkSteps.Step s) {
            View t = s.anchor == null ? null : marked(s.anchor);
            if (t == null) return null;
            reveal(t);
            Rect r = new Rect();
            return t.getGlobalVisibleRect(r) ? new RectF(r) : null;
        }

        @Override
        public int[] room() {
            return room;
        }

        @Override
        public void handoff(int step) {
            try {
                startActivity(new Intent(MainActivity.this, LauncherActivity.class).putExtra(WalkSteps.EXTRA_STEP, step)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            } catch (RuntimeException e) {
                CrashLog.note(MainActivity.this, "walkthrough to home", e);
            }
        }

        @Override
        public void ended(boolean finished) {
            Store.prefs(MainActivity.this).edit().putBoolean(PREF_GUIDE_SEEN, true).apply();
        }
    }

    /** Scrolls the page so that the place is in view, a quarter of the way down, where the card can sit below it or above it; leaves it if it already is. */
    private void reveal(View t) {
        try {
            View p = t;
            while (p.getParent() instanceof View && !(p instanceof ScrollView)) p = (View) p.getParent();
            if (!(p instanceof ScrollView)) return;
            ScrollView sv = (ScrollView) p;
            Rect r = new Rect();
            t.getDrawingRect(r);
            sv.offsetDescendantRectToMyCoords(t, r);
            int top = sv.getScrollY();
            int margin = dp(24);
            if (r.top >= top + margin && r.bottom <= top + sv.getHeight() - margin) return;
            sv.scrollTo(0, Math.max(0, r.top - sv.getHeight() / 4));
        } catch (RuntimeException e) {
            CrashLog.note(this, "walkthrough scroll", e);
        }
    }

    private void handleBack() {
        if (guide != null && guide.active()) {   // the walkthrough closes first
            guide.stop();
            return;
        }
        if (Glass.back(this)) return;   // a sheet over the screen closes first
        if (tab >= 0 && pages[tab].onBack()) return;
        if (AppMode.lit(appMode, tab) != tab) {   // Backup, opened from Settings
            go(TAB_SETTINGS);
            return;
        }
        if (tab != TAB_HOME) {
            go(TAB_HOME);
            return;
        }
        finish();
    }

    // Android 13 and later send Back to a callback (and Android 16 stops calling onBackPressed);
    // earlier versions still call onBackPressed.
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        handleBack();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == SkyStore.REQ_LOCATION) {
            SkyStore.onScreen(this);
            refreshVisible();   // the card on Home that asked for it goes
            if (pages[TAB_SETTINGS] instanceof SettingsPage) ((SettingsPage) pages[TAB_SETTINGS]).skyChanged();
        }
        if (requestCode == ExtraSections.REQ_NOTIFICATIONS) {
            if (routine.alarmOn) extras.nextPermissionStep();   // then the exact-alarm switch, if it is still off
            extras.refresh();
            refreshAlarmViews();
            refreshVisible();
        }
    }

    /** Pro was bought or lost, or ads became possible: every built page updates what it shows. */
    void monetizationChanged() {
        armPassTimer();
        revision++;
        // the page in view is updated now; the others when they are switched to (they are then no longer up to date)
        Page p = tab >= 0 ? pages[tab] : null;
        if (p == null || !p.built()) return;
        try {
            p.monetizationChanged();
            p.stamp(revision);
        } catch (RuntimeException e) {
            CrashLog.note(this, "monetization views", e);
        }
    }

    /**
     * A one-day video pass that has ended gives back what was made with it (see {@link PassSettle}): the saved settings
     * are changed, this screen reads them again, and the person is told. Safe to call at any time.
     */
    private void settlePass() {
        try {
            flushSave();
            PassSettle.run(this);
            if (PassSettle.epoch() != passEpoch) {
                passEpoch = PassSettle.epoch();
                reloadAll();
            }
            showPassMessage();
        } catch (RuntimeException e) {
            CrashLog.note(this, "pass reset", e);
        }
        armPassTimer();
    }

    /** Wakes this screen up just after the running pass ends, if it is still open then. */
    private void armPassTimer() {
        ui.removeCallbacks(passTimer);
        long until = Pro.get(this).passUntil();
        if (until <= 0) return;
        long wait = until - System.currentTimeMillis() + 1500L;
        if (wait < 1000L) wait = 1000L;
        ui.postDelayed(passTimer, Math.min(wait, DayPass.MAX_MS));
    }

    private void showPassMessage() {
        String text = PassSettle.takeMessage(this);
        if (text == null || isFinishing() || isDestroyed()) return;
        try {
            new DBuilder(this)
                    .setTitle("Your video pass has ended")
                    .setMessage(text)
                    .setPositiveButton("OK", null)
                    .setNeutralButton("See Pro", (d, w) -> openPro())
                    .show();
        } catch (RuntimeException e) {
            CrashLog.note(this, "pass message", e);
        }
    }

    /** Opens the Dinacharya Pro page in Settings. */
    void openPro() {
        ProPrompt.open(this);
    }

    /**
     * Something Pro unlocks was tapped. Does nothing and returns true when {@code feature} (a {@link DayPass} feature)
     * is open, because of Pro or a video pass; otherwise shows what Pro is, with the offer of a video that opens just
     * that feature for a day, and returns false so the caller stops. If a video opens it, {@code proceed} (may be null)
     * runs, so what the person was doing carries on.
     */
    boolean requirePro(int feature, String what, Runnable proceed) {
        if (Pro.has(this, feature)) return true;
        ProPrompt.show(this, feature, what, 0, proceed);
        return false;
    }

    /**
     * The setup steps switch alarms on by saving the routine themselves, and this screen keeps its own copy of it. Without taking the
     * saved switch over, the dashboard would still say "Alarms are off", and the next thing it saved would switch them off again and
     * cancel them in Android.
     */
    void syncAlarmSwitch() {
        try {
            boolean saved = Store.load(this).alarmOn;
            if (routine == null || saved == routine.alarmOn) return;
            routine.alarmOn = saved;
            extras.routineChanged();
            refreshAlarmViews();
            refreshVisible();
        } catch (RuntimeException e) {
            CrashLog.note(this, "alarm switch", e);
        }
    }

    /** Once after the update that brought the themes: what changed, what was kept, and the way to them. */
    private void tellThemes() {
        if (isFinishing() || isDestroyed() || !LookStore.news(this)) return;
        try {
            new DBuilder(this)
                    .setTitle("New themes")
                    .setMessage("Dinacharya has a new design in four themes: Clean, Sunrise, Summit and Twilight. You are on Twilight, and it stays free for you. "
                            + "Your home screen keeps the look you chose; it can also go with the theme.")
                    .setPositiveButton("See the themes", (d, w) -> startActivity(new Intent(this, ThemeActivity.class)))
                    .setNegativeButton("Not now", null)
                    .show();
            LookStore.told(this);
        } catch (RuntimeException e) {
            CrashLog.note(this, "themes news", e);
        }
    }

    /** Tells every built page that alarms were switched or their permissions changed. */
    void refreshAlarmViews() {
        revision++;
        // the page in view is updated now; the others when they are switched to (they are then no longer up to date)
        Page p = tab >= 0 ? pages[tab] : null;
        if (p == null || !p.built()) return;
        try {
            p.alarmsChanged();
            p.stamp(revision);
        } catch (RuntimeException e) {
            CrashLog.note(this, "alarm views", e);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Permissions.REQ_WALL) {
            // Back from Android's wallpaper preview: the wallpaper starts a moment later, so look again once it has.
            WallpaperSetup.noteResult(this, resultCode == RESULT_OK);
            ui.postDelayed(() -> {
                if (isFinishing() || isDestroyed()) return;
                refreshAlarmViews();
            }, 1500);
            return;
        }
        if (requestCode != REQ_GOOGLE) return;
        PickerAuth.Callback cb = googleCallback;
        googleCallback = null;
        if (cb == null) return;
        // Even when Google's screen reports "cancelled", its answer often carries the real error code; read it.
        if (data != null) {
            try {
                String token = PickerAuth.finish(this, data);
                if (token != null && !token.isEmpty()) {
                    cb.token(token);
                    return;
                }
            } catch (Exception e) {
                CrashLog.note(this, "Google sign-in (result " + resultCode + ")", e);
                cb.failed(PickerAuth.explain(e), true);
                return;
            }
        }
        CrashLog.note(this, "Google sign-in", new IllegalStateException("closed with result " + resultCode
                + (data == null ? ", no data" : ", no token")));
        cb.failed(PickerAuth.CLOSED + "\n\n(Result " + resultCode + (data == null ? ", no details from Google)" : ")"), true);
    }

    /** Opens Google's account list. The answer comes back to {@code cb}. */
    void signInWithGoogle(PickerAuth.Callback cb) {
        signIn(PickerAuth.request(), cb);
    }

    /** For Circle: only who the person is. The token this gives cannot open the backup, so it is safe to show to the server. */
    void signInToCircle(PickerAuth.Callback cb) {
        signIn(PickerAuth.whoOnly(this), cb);
    }

    private void signIn(com.google.android.gms.auth.api.identity.AuthorizationRequest what, PickerAuth.Callback cb) {
        googleCallback = cb;
        PickerAuth.begin(this, what, REQ_GOOGLE, new PickerAuth.Callback() {
            @Override
            public void token(String accessToken) {
                googleCallback = null;
                cb.token(accessToken);
            }

            @Override
            public void failed(String message, boolean useCodeInstead) {
                googleCallback = null;
                cb.failed(message, useCodeInstead);
            }
        });
    }

    /** The Home tab of the way the app is used: the day (Routine) or the calm wallpaper (Simple). */
    private Page homePage() {
        return appMode == AppMode.SIMPLE ? new SimpleHomePage(this) : new HomePage(this);
    }

    /** True when the app is used in the Simple way. */
    boolean simpleMode() {
        return appMode == AppMode.SIMPLE;
    }

    /** Opens the first setup in place of the dashboard (it ends in the dashboard again). False when it could not be opened. */
    private boolean openSetup() {
        try {
            startActivity(new Intent(this, SetupActivity.class));
            finish();
            return true;
        } catch (RuntimeException e) {
            CrashLog.note(this, "setup after a switch", e);
            return false;
        }
    }

    /**
     * Switches between Routine and Simple (Settings asks first). Nothing is deleted: Simple sets the routine aside and Routine brings it back.
     * The screen is made again, so the tabs, the Home tab, the alarms and the wallpaper all follow.
     */
    boolean switchMode(int mode) {
        if (mode == appMode) return false;
        if (mode == AppMode.SIMPLE) {
            // Simple takes the schedule away, and with it a strict slot's locks: it must never be a way out of Disciple or Monk mode
            boolean held;
            try {
                held = SlotNow.readRaw(this).strict || ZenStore.live(this) != null;
            } catch (RuntimeException e) {
                held = true;   // when in doubt, it waits
            }
            if (held) {
                toastText("A strict slot or Monk mode is on. You can switch to Simple when it ends.");
                return false;
            }
        }
        Modes.set(this, mode);
        boolean setup = Modes.startSetup(this);
        AlarmScheduler.reschedule(this);   // sets the day's alarm in Routine, takes it away in Simple
        DayCloser.schedule(this);
        previewChanged();
        if (setup && openSetup()) return true;
        recreate();
        return true;
    }

    // ------------------------------------------------------------------ the frame: pages, bottom bar, undo bar

    /** The background of the bottom bar: rounded at the top in Sunrise and Twilight, a flat strip in Clean. */
    private android.graphics.drawable.Drawable navGround() {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(Ui.BAR);
        float r = Kit.sunrise() ? dp(36) : Ui.look == Looks.TWILIGHT ? dp(28) : 0f;
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return g;
    }

    /** What stands behind the icon of the tab that is on: an arch in Sunrise, a pill in the others. */
    private android.graphics.drawable.Drawable tabGround() {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(Ui.T.tab);
        float r = Kit.sunrise() ? dp(17) : dp(16), foot = Kit.sunrise() ? dp(6) : r;
        g.setCornerRadii(new float[]{r, r, r, r, foot, foot, foot, foot});
        return g;
    }

    private SunSky sky;
    private boolean skyOn;

    /** The sun behind the score of Insights is shown from now on (Sunrise only). */
    void sunSky(boolean on) {
        skyOn = on;
        placeSky();
    }

    /** Keeps the sun with the page it belongs to: it goes up as the page is scrolled and sideways when the tabs are swiped. */
    private void placeSky() {
        if (sky == null) return;
        Page p = pages[TAB_INSIGHTS];
        boolean show = skyOn && p != null && p.built() && p.view().getVisibility() == View.VISIBLE && p.view().getParent() != null;
        if (sky.getVisibility() != (show ? View.VISIBLE : View.INVISIBLE)) sky.setVisibility(show ? View.VISIBLE : View.INVISIBLE);
        if (!show) return;
        View v = p.view();
        sky.place(room[1]);
        if (sky.getTranslationX() != v.getTranslationX()) sky.setTranslationX(v.getTranslationX());
        if (sky.getTranslationY() != -v.getScrollY()) sky.setTranslationY(-v.getScrollY());
        if (sky.getAlpha() != v.getAlpha()) sky.setAlpha(v.getAlpha());
    }

    /** A sun of 300dp with two rings of light, its middle a little above the score. */
    private static final class SunSky extends View {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private int top = -1;

        SunSky(Context c) {
            super(c);
            setVisibility(INVISIBLE);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void place(int inset) {
            if (top == inset) return;
            top = inset;
            invalidate();
        }

        @Override
        protected void onDraw(android.graphics.Canvas c) {
            float dp = getResources().getDisplayMetrics().density, x = getWidth() / 2f, y = Math.max(0, top) + 54 * dp;
            p.setColor(DaySky.alpha(Looks.sunOf(Ui.look).disc, Ui.night ? 0.10f : 0.18f));
            c.drawCircle(x, y, 240 * dp, p);
            p.setColor(DaySky.alpha(Looks.sunOf(Ui.look).disc, Ui.night ? 0.16f : 0.35f));
            c.drawCircle(x, y, 190 * dp, p);
            p.setColor(Looks.sunOf(Ui.look).disc);
            c.drawCircle(x, y, 150 * dp, p);
        }
    }

    private void buildShell() {
        FrameLayout root = new FrameLayout(this);
        shellRoot = root;
        sky = Kit.sunrise() ? new SunSky(this) : null;
        if (sky != null) {   // the large sun behind the score of Insights: it stands behind the bars of the phone too, and moves with the page
            root.addView(sky, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            root.getViewTreeObserver().addOnPreDrawListener(() -> {
                placeSky();
                return true;
            });
        }
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        content = new SwipeFrame(this);
        column.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackground(navGround());
        nav.setPadding(dp(8), dp(12), dp(8), dp(8));
        nav.setMinimumHeight(dp(80));
        for (int i = 0; i < pages.length; i++) {
            final int t = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 22, Ui.RIPPLE));
            item.setPadding(0, dp(4), 0, dp(2));
            item.setContentDescription(TAB_NAMES[i]);
            FrameLayout pill = new FrameLayout(this);
            Glyph g = new Glyph(this, TAB_ICONS[i], Ui.MUTED);
            final boolean sun = Kit.sunrise();   // an arch in Sunrise, a wide pill in the others
            pill.addView(g, new FrameLayout.LayoutParams(dp(sun ? 22 : 24), dp(sun ? 22 : 24), Gravity.CENTER));
            item.addView(pill, new LinearLayout.LayoutParams(dp(sun ? 48 : Kit.clean() ? 60 : 64), dp(sun ? 34 : 32)));
            TextView label = Ui.label(this, TAB_NAMES[i], 12, Ui.MUTED, false);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(1);
            label.setPadding(dp(1), 0, dp(1), 0);
            label.setAutoSizeTextTypeUniformWithConfiguration(7, 12, 1, android.util.TypedValue.COMPLEX_UNIT_SP);   // a long name gets smaller letters and never reaches the next one
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(19 * Math.max(1, Math.min(1.5f, getResources().getConfiguration().fontScale))));
            ll.topMargin = dp(Kit.sunrise() ? 1 : 3);
            item.addView(label, ll);
            item.setOnClickListener(v -> go(t));
            if (!AppMode.shows(appMode, i)) item.setVisibility(View.GONE);   // Simple: no Routine, no Insights (the others share the bar)
            tabIcons[i] = g;
            tabLabels[i] = label;
            tabPills[i] = pill;
            nav.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        final FrameLayout navWrap = new FrameLayout(this);
        navWrap.addView(nav, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        column.addView(navWrap, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // The undo bar floats just above the bottom bar.
        undoBar = new LinearLayout(this);
        undoBar.setOrientation(LinearLayout.HORIZONTAL);
        undoBar.setGravity(Gravity.CENTER_VERTICAL);
        undoBar.setBackground(Ui.box(this, Ui.INK, 0, 14));   // the ink of the theme with its page colour on it, so it stands out on both
        undoBar.setElevation(dp(10));
        undoBar.setPadding(dp(16), dp(6), dp(6), dp(6));
        undoText = Ui.label(this, "", 14, Ui.T.bg, false);
        undoText.setMaxLines(3);
        undoBar.addView(undoText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView undoBtn = Ui.label(this, "UNDO", 14, Looks.tok(Ui.look, !Ui.night).accent, true);
        undoBtn.setLetterSpacing(0.08f);
        undoBtn.setGravity(Gravity.CENTER);
        undoBtn.setPadding(dp(14), dp(12), dp(14), dp(12));
        undoBtn.setBackground(Ui.pressable(this, 0x00FFFFFF, 0, 10, DaySky.alpha(Ui.T.bg, 0.25f)));
        undoBtn.setOnClickListener(v -> {
            Runnable r = barAction;
            if (r != null) r.run();
        });
        barBtn = undoBtn;
        undoBar.addView(undoBtn);
        FrameLayout.LayoutParams ulp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        ulp.leftMargin = dp(12);
        ulp.rightMargin = dp(12);
        ulp.bottomMargin = dp(96);
        undoBar.setVisibility(View.GONE);
        root.addView(undoBar, ulp);

        final FrameLayout.LayoutParams undoLp = ulp;
        Insets.watch(root, (l, t, r, b) -> {
            room[0] = l;
            room[1] = t;
            room[2] = r;
            room[3] = b;
            if (guide != null) guide.roomChanged();
            content.setPadding(l, t, r, 0);
            nav.setPadding(dp(8) + l, dp(12), dp(8) + r, dp(8) + b);
            undoLp.bottomMargin = dp(96) + b;
            undoBar.setLayoutParams(undoLp);
        });
        setContentView(root);
    }

    /**
     * The area the pages sit in. A quick, mostly sideways swipe on it moves to the next tab (swipe left) or the previous one (swipe right),
     * and the pages follow the finger while it moves: the page you are on slides out and the next one slides in beside it. Let go early
     * and it slides back. A touch that lands on something that uses sideways moves itself (a slider, a switch, a row that swipes to
     * delete, a strip that scrolls sideways) or that a child takes at once (a drag handle) is left alone. The decision is made by
     * {@link TabSwipe}.
     */
    private final class SwipeFrame extends FrameLayout {
        private final TabSwipe swipe;
        private boolean touching;
        private boolean dragging;
        private float grabX;
        /** The tab whose page is sliding in beside the current one, or -1. */
        private int neighbour = -1;
        /** True when that page was built or refreshed for the drag, so it must be told when it is not shown after all. */
        private boolean neighbourFresh;

        SwipeFrame(Context c) {
            super(c);
            swipe = new TabSwipe(ViewConfiguration.get(c).getScaledTouchSlop(), Ui.dp(c, 72), Ui.dp(c, 40));
        }

        @Override
        public void requestDisallowInterceptTouchEvent(boolean disallow) {
            if (disallow && touching) swipe.cancel();   // a child grabbed the finger the moment it touched down
            super.requestDisallowInterceptTouchEvent(disallow);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return super.dispatchTouchEvent(e);
            swipe.down(e.getX(), e.getY(), e.getEventTime(), tab >= 0 && !usesSideways(this, e.getX(), e.getY()));
            touching = true;
            try {
                return super.dispatchTouchEvent(e);
            } finally {
                touching = false;
            }
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_CANCEL:
                    swipe.cancel();
                    return false;
                case MotionEvent.ACTION_MOVE:
                    if (!swipe.takes(e.getX(), e.getY())) return false;
                    beginDrag(e.getX());   // clearly sideways: the page below gets a cancel, so no tap follows
                    return true;
                default:
                    return false;
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_CANCEL:
                    swipe.cancel();
                    if (dragging) endDrag(TabSwipe.STAY, 0);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!dragging && swipe.takes(e.getX(), e.getY())) beginDrag(e.getX());   // nothing below wanted this finger
                    if (dragging) dragTo(e.getX() - grabX);
                    return true;
                case MotionEvent.ACTION_UP: {
                    int next = swipe.release(e.getX(), e.getY(), e.getEventTime(), tab, pages.length, getWidth());
                    if (next != TabSwipe.STAY) {   // a swipe skips the tabs this style does not have
                        next = AppMode.step(appMode, tab, next > tab ? 1 : -1);
                        if (next < 0) next = TabSwipe.STAY;
                    }
                    if (dragging) endDrag(next, e.getX() - grabX);
                    else if (next != TabSwipe.STAY) go(next);
                    return true;
                }
                default:
                    return true;   // DOWN: nothing below wanted this finger, so follow it to see whether it swipes
            }
        }

        private void beginDrag(float x) {
            if (tab < 0) return;
            dragging = true;
            grabX = x;
            hideStrays(tab);
            View cur = pages[tab].view();
            cur.animate().cancel();
            cur.setAlpha(1f);
            cur.setTranslationX(0f);
        }

        /** The pages follow the finger: {@code offset} is how far it has moved since the swipe was recognised. */
        private void dragTo(float offset) {
            if (tab < 0) return;
            View cur = pages[tab].view();
            int w = Math.max(1, cur.getWidth());
            int dir = offset < 0 ? 1 : offset > 0 ? -1 : 0;
            int want = dir == 0 ? -1 : AppMode.step(appMode, tab, dir);   // the next tab this style has, on that side
            if (want < 0 || want >= pages.length) want = -1;
            if (want != neighbour) {
                retire(neighbour);
                neighbour = want;
                if (want >= 0) bring(want);
            }
            float progress = Math.min(1f, Math.abs(offset) / w);
            if (neighbour < 0) {
                // no tab on that side: the page only gives a little, like a stretched band
                cur.setTranslationX(offset * 0.3f);
                cur.setAlpha(1f);
                return;
            }
            View nb = pages[neighbour].view();
            cur.setTranslationX(offset);
            cur.setAlpha(1f - 0.4f * progress);
            nb.setTranslationX(offset + dir * w);   // the next page waits one page width away on the side the finger is going to
            nb.setAlpha(0.6f + 0.4f * progress);
        }

        /** The finger was lifted: finish the move to {@code next}, or slide back when that is {@link TabSwipe#STAY}. */
        private void endDrag(int next, float offset) {
            dragging = false;
            if (tab < 0) {
                neighbour = -1;
                return;
            }
            final View cur = pages[tab].view();
            int w = Math.max(1, cur.getWidth());
            float left = 1f - Math.min(1f, Math.abs(offset) / w);   // how much of the way is still to go
            long ms = 110 + (long) (140 * left);
            if (next == TabSwipe.STAY || next < 0 || next >= pages.length) {
                final int back = neighbour;
                final boolean fresh = neighbourFresh;
                neighbour = -1;
                neighbourFresh = false;
                cur.animate().translationX(0f).alpha(1f).setDuration(ms).setInterpolator(new DecelerateInterpolator()).start();
                if (back >= 0) {
                    final View nb = pages[back].view();
                    int dir = back > tab ? 1 : -1;
                    nb.animate().translationX(dir * w).setDuration(ms).setInterpolator(new DecelerateInterpolator())
                            .withEndAction(() -> {
                                if (!inUse(nb)) hidePage(nb);
                            }).start();
                    if (fresh) pages[back].hidden();
                }
                return;
            }
            int dir = next > tab ? 1 : -1;
            if (neighbour != next) {
                retire(neighbour);
                neighbour = next;
                bring(next);
                pages[next].view().setTranslationX(cur.getTranslationX() + dir * w);
            }
            final View nb = pages[next].view();
            boolean fresh = neighbourFresh;
            neighbour = -1;
            neighbourFresh = false;
            pages[tab].hidden();
            final View old = cur;
            tab = next;
            markTab(next);
            if (!fresh) showed(next);
            old.animate().translationX(-dir * w).alpha(0f).setDuration(ms).setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> {
                        if (!inUse(old)) hidePage(old);
                    }).start();
            nb.animate().translationX(0f).alpha(1f).setDuration(ms).setInterpolator(new DecelerateInterpolator()).start();
        }

        /** True for the page that is shown or is being slid in. */
        private boolean inUse(View v) {
            return tab >= 0 && (pages[tab].view() == v || (neighbour >= 0 && pages[neighbour].view() == v));
        }

        /** Forgets a move in progress (the pages were all built again). */
        void reset() {
            dragging = false;
            neighbour = -1;
            neighbourFresh = false;
            swipe.cancel();
        }

        /** Puts the page of tab {@code t} beside the current one, ready to slide in. */
        private void bring(int t) {
            boolean first = !pages[t].built();
            View v = pages[t].view();
            if (v.getParent() == null) {
                addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
            v.animate().cancel();
            v.setVisibility(View.VISIBLE);
            v.setAlpha(0.6f);
            boolean empty = first || !pages[t].stamped();
            neighbourFresh = empty;
            if (empty) {   // a page seen for the first time would be empty until it is refreshed
                pages[t].refresh();
                pages[t].stamp(revision);
            }
        }

        /** Takes a page that was brought beside the current one away again. */
        private void retire(int t) {
            if (t < 0) return;
            if (neighbourFresh) pages[t].hidden();
            neighbourFresh = false;
            hidePage(pages[t].view());
        }
    }

    private static void hidePage(View v) {
        v.animate().cancel();
        v.setVisibility(View.GONE);
        v.setTranslationX(0f);
        v.setAlpha(1f);
    }

    /** Hides every page except the one of tab {@code keep} (one that was still sliding away when a new move starts). */
    private void hideStrays(int keep) {
        for (int i = 0; i < pages.length; i++) {
            if (i == keep || pages[i] == null || !pages[i].built()) continue;
            View v = pages[i].view();
            if (v.getVisibility() == View.VISIBLE) hidePage(v);
        }
    }

    /** True when a view at this point (in the parent's coordinates) is one that uses sideways finger moves itself. */
    private static boolean usesSideways(ViewGroup parent, float x, float y) {
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View c = parent.getChildAt(i);
            if (c.getVisibility() != View.VISIBLE) continue;
            float cx = x + parent.getScrollX() - c.getLeft();
            float cy = y + parent.getScrollY() - c.getTop();
            if (cx < 0 || cy < 0 || cx >= c.getWidth() || cy >= c.getHeight()) continue;
            if (c instanceof SwipeRow || c instanceof HorizontalScrollView || c instanceof AbsSeekBar || c instanceof Switch) return true;
            if (c instanceof ViewGroup && usesSideways((ViewGroup) c, cx, cy)) return true;
        }
        return false;
    }

    /** Shows a tab. */
    void go(int t) {
        if (t < 0 || t >= pages.length) t = TAB_HOME;
        t = AppMode.landing(appMode, t);   // a tab this style does not have opens Home
        if (t == tab) {
            showed(t);
            return;
        }
        if (tab >= 0) {
            pages[tab].hidden();
            pages[tab].view().setVisibility(View.GONE);
        }
        tab = t;
        View v = pages[t].view();
        if (v.getParent() == null) {
            content.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        v.animate().cancel();   // it may still be sliding from an earlier swipe
        v.setVisibility(View.VISIBLE);
        v.setAlpha(0f);
        v.setTranslationX(0f);
        hideStrays(t);
        markTab(t);
        showed(t);   // the page is made right before it fades in, so the fade itself is never held up
        v.animate().alpha(1f).setDuration(160).withLayer().start();
    }

    /** True when the page of tab {@code t} shows everything as it is now. */
    private boolean pageGood(int t) {
        return watching && pages[t].upToDate(revision);
    }

    /** The page of tab {@code t} is now the one in view: it is brought up to date, unless nothing it shows has changed. */
    private void showed(int t) {
        Page p = pages[t];
        if (pageGood(t)) {
            p.revive();
            return;
        }
        p.refresh();
        p.stamp(revision);
    }

    /** Lights the tab on the bottom bar. */
    private void markTab(int t) {
        t = AppMode.lit(appMode, t);
        for (int i = 0; i < pages.length; i++) {
            boolean on = i == t;
            tabIcons[i].setColor(on ? Ui.T.onTab : Ui.MUTED);
            tabLabels[i].setTextColor(on ? Ui.INK : Ui.MUTED);
            tabLabels[i].setTypeface(Kit.sunrise() ? on ? LookStore.strong(Ui.look) : Ui.words(false) : Ui.words(true));
            tabPills[i].setBackground(on ? tabGround() : null);
        }
    }

    int currentTab() {
        return tab;
    }

    Page page(int t) {
        return pages[t];
    }

    private void refreshVisible() {
        if (tab >= 0) {
            try {
                pages[tab].refresh();
                pages[tab].stamp(revision);
            } catch (RuntimeException e) {
                CrashLog.note(this, "refresh " + TAB_NAMES[tab], e);
            }
        }
    }

    // ------------------------------------------------------------------ shared with the pages

    int dp(float v) {
        return Ui.dp(this, v);
    }

    Routine routine() {
        return routine;
    }

    void toastText(String msg) {
        Lang.toast(this, msg, Toast.LENGTH_SHORT).show();
    }

    void persistRoutine() {
        persist();
    }

    /** Saves now and sets the next alarm. */
    void persist() {
        revision++;
        ui.removeCallbacks(saveTask);
        persistNow();
    }

    /** Saves a moment after the last change; used while typing or tapping quickly. */
    void persistSoon() {
        revision++;
        savePending = true;
        ui.removeCallbacks(saveTask);
        ui.postDelayed(saveTask, SAVE_DELAY_MS);
    }

    void flushSave() {
        if (savePending) persistNow();
    }

    /** True while a restore is going on: nothing from this screen may be saved over the backup being put in. */
    private volatile boolean restoring;

    void beginRestore() {
        flushSave();
        restoring = true;
    }

    void endRestore() {
        restoring = false;
    }

    private void persistNow() {
        savePending = false;
        if (restoring) return;
        if (PassSettle.epoch() != passEpoch) {
            // A finished video pass changed the saved routine behind this screen's back: keep that, read it again.
            passEpoch = PassSettle.epoch();
            ui.post(this::reloadAll);
            AlarmScheduler.reschedule(this);   // the alarms follow the routine that was kept, not the one on this screen
            return;
        }
        // A slot that has started today and has something in the history is part of the day as it was lived: the Routine tab may not
        // change it (Change plan on Home is for today). Everything else saves as before.
        Routine before = Store.load(this);
        RoutineGuard.Verdict v = RoutineGuard.check(this, before, routine);
        if (v.refused) {
            refuseEdit(before, v);
            return;
        }
        commitSave(before, v.keep, v.editsToday ? v.day : null);
    }

    /** Writes the routine on this screen, sets today's kept edits and the alarms, and tells the other tabs. */
    private void commitSave(Routine before, Overrides keep, java.time.LocalDate editedDay) {
        try {
            Store.save(this, routine);
            RoutineGuard.afterSave(this, before, routine, keep);
            SlotActions.noticeReplan(this, routine);
            if (editedDay != null) RoutineGuard.logEdit(this, editedDay);
        } catch (RuntimeException e) {
            CrashLog.note(this, "save", e);
            toastText("Could not save. Please try again.");
        }
        AlarmScheduler.reschedule(this);
        StrongMode.ensure(this);   // a slot may have been put in Disciple mode, or taken out of it
        extras.routineChanged();
        DriveJob.changedSoon(this);
    }

    /** The sheet about a refused edit, while it is open (a second refusal does not pile another on top). */
    private AlertDialog refusal;

    /**
     * The edit would change a slot of today that was already lived: nothing is saved and the screen goes back to the saved routine. A sheet
     * says what the change is and offers to save it from tomorrow, with today left as it was.
     */
    private void refuseEdit(Routine before, RoutineGuard.Verdict v) {
        final String editedText = routine.serialize();
        java.util.List<String> changes = RoutineDiff.changes(before, routine, v.day, before.fmt24);
        routine.replaceWith(before);
        routineChanged();
        if (isFinishing() || (refusal != null && refusal.isShowing())) return;
        refusal = SaveTomorrowDialog.show(this, v.slot, v.canPin, changes, () -> saveFromTomorrow(editedText));
    }

    /** Saves the refused routine so that today stays exactly as it was and the change starts tomorrow. */
    private void saveFromTomorrow(String editedText) {
        ui.removeCallbacks(hideUndo);
        hideUndoBar();
        Routine ed = Routine.parse(editedText);
        if (ed == null) return;
        Routine before = Store.load(this);
        RoutineGuard.Verdict v = RoutineGuard.check(this, before, ed);
        Overrides keep = v.keep;
        if (v.refused) {
            if (!v.canPin || v.day == null) return;
            keep = RoutineGuard.pin(this, before, ed, v.day);
        }
        revision++;
        ui.removeCallbacks(saveTask);
        savePending = false;
        routine.replaceWith(ed);
        commitSave(before, keep, !v.refused && v.editsToday ? v.day : null);
        routineChanged();
        toastText(v.refused ? "Today stays as it was. The change starts tomorrow." : "Saved");
    }

    void registerPreview(PosterView p) {
        p.setSource(routine);
        previews.add(p);
    }

    void previewChanged() {
        for (PosterView p : previews) p.invalidate();
    }

    /** The routine as text, taken before a change so it can be undone. */
    String snapshot() {
        return routine.serialize();
    }

    /** Shows {@code msg} with an Undo button that puts the routine back to {@code snapshot}. */
    void undoable(String msg, String snapshot) {
        bar(msg, "UNDO", this::undo, UNDO_MS);
        undoSnapshot = snapshot;
    }

    /** The bar above the bottom bar: a message and, when {@code label} is given, one button that runs {@code action}. */
    private void bar(String msg, String label, Runnable action, long ms) {
        undoSnapshot = null;
        barAction = action;
        undoText.setText(msg);
        barBtn.setText(label == null ? "" : label);
        barBtn.setVisibility(label == null ? View.GONE : View.VISIBLE);
        ui.removeCallbacks(hideUndo);
        if (undoBar.getVisibility() != View.VISIBLE) {
            undoBar.setVisibility(View.VISIBLE);
            undoBar.setAlpha(0f);
            undoBar.setTranslationY(dp(16));
            undoBar.animate().alpha(1f).translationY(0).setDuration(180).start();
        }
        ui.postDelayed(hideUndo, ms);
    }

    private void hideUndoBar() {
        undoSnapshot = null;
        barAction = null;
        if (undoBar.getVisibility() != View.VISIBLE) return;
        undoBar.animate().alpha(0f).translationY(dp(16)).setDuration(160)
                .withEndAction(() -> undoBar.setVisibility(View.GONE)).start();
    }

    private void undo() {
        String snap = undoSnapshot;
        ui.removeCallbacks(hideUndo);
        hideUndoBar();
        if (snap == null) return;
        Routine back = Routine.parse(snap);
        if (back == null) return;
        routine.replaceWith(back);
        persist();
        routineChanged();
        toastText("Undone");
    }

    /** The routine changed in a way other tabs show (slots, times, types, goals). */
    void routineChanged() {
        revision++;
        previewChanged();
        // the page in view is updated now; the others when they are switched to (they are then no longer up to date)
        Page current = tab >= 0 ? pages[tab] : null;
        if (current != null) {
            current.refresh();
            current.stamp(revision);
        }
    }

    /** After a restore: read everything again and start from Home. */
    void reloadAll() {
        restoring = false;
        revision++;
        warmNext = 0;
        ui.removeCallbacks(warm);
        ui.postDelayed(warm, 1500);
        routine.replaceWith(Store.load(this));
        if (content instanceof SwipeFrame) ((SwipeFrame) content).reset();
        content.removeAllViews();
        previews.clear();
        extras = new ExtraSections(this);
        pages[TAB_HOME] = homePage();
        pages[TAB_ROUTINE] = new RoutinePage(this);
        pages[TAB_INSIGHTS] = new InsightsPage(this);
        pages[TAB_SETTINGS] = new SettingsPage(this);
        int keep = tab;
        tab = -1;
        go(keep == TAB_BACKUP ? TAB_BACKUP : TAB_HOME);
    }

    /** A thin line and the "Developed by" mark, for the bottom of a page. */
    void addFooter(LinearLayout body) {
        body.addView(Ui.rule(this), Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, dp(1), 28));
        body.addView(new BrandMark(this), Ui.wide(this, 8));
    }

    /** A small screen-wide note line, used by pages for status. */
    TextView note(String text) {
        TextView t = Ui.label(this, text, 13, Ui.MUTED, false);
        t.setLineSpacing(dp(2), 1f);
        return t;
    }

    /** Text sizes in sp for consistency. */
    static void size(TextView t, float sp) {
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }
}
