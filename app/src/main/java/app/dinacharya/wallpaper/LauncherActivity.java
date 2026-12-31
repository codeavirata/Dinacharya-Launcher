package app.dinacharya.wallpaper;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The minimal home screen. It lists no apps: the whole screen is the Dinacharya day, shown by the Dinacharya live
 * wallpaper (which Android asks you to confirm once). Until it is in place the launcher paints the same poster itself.
 * Swipe up for every app (search and an A to Z strip, over a blurred home screen; Dinacharya is in it too and opens the dashboard), swipe down for
 * notifications, left and right for two shortcuts (the camera and the phone by default), tap the day to open the
 * dashboard, press and hold for settings. Opening an app you gave a pause rule shows a wait, or (in Pro) a sum, a
 * sentence, slow breaths or a question, first. It shows no ads.
 */
public class LauncherActivity extends LangActivity {

    @Override
    protected int look() {
        return LOOK_OWN;
    }

    private static final String PREF_PRO_CHECK = "launcher_pro_check";
    static final String PREF_WALL_ASKED = "wallpaper_asked_at";
    static final String PREF_TOUR_DONE = "tour_done";
    private static final int NONE = 0, DRAWER = 1, PAUSE = 2, LOCK = 3, CARD = 4;
    private static final int REQ_ROLE = 7311;
    private static final int REQ_WALL = 7312;

    /** Kept while the app process lives, so the list is there at once when Home is pressed again. */
    private static List<AppEntry> cachedApps = new ArrayList<>();
    private final android.os.Handler appsLater = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable reloadApps = this::loadApps;
    private boolean watchingPackages;
    /** An app was installed, removed, updated, turned off or turned on: read the list again (after the burst of broadcasts is over). */
    private final android.content.BroadcastReceiver packageChanged = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            appsLater.removeCallbacks(reloadApps);
            appsLater.postDelayed(reloadApps, 600);
        }
    };

    /** The slot running now, as far as the home screen needs it. */
    private static final class Now {
        int kind = -1;
        int src = -1;
        String day = "";
        String title = "";
        /** The slot as the locks by activity type see it. */
        LockRules.Slot lock = LockRules.Slot.NONE;
    }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private LauncherConfig cfg = new LauncherConfig();
    /** The count of pass resets this screen has taken into account (see {@link PassSettle}). */
    private int passEpoch;
    private LauncherTheme th;
    private AppSource source;
    private List<AppEntry> apps = new ArrayList<>();
    private final Map<String, AppEntry> byKey = new HashMap<>();
    private int loadGen;

    private FrameLayout root;
    private LinearLayout home;
    private TextView defaultPill;
    /** The app names of the minimalist home screen, or null while the home screen shows the day. */
    private LinearLayout names;
    /** Looks at the wallpaper behind the names, for their colour. */
    private final CalmPainter behindNames = new CalmPainter();
    /** Whether the home screen was built as the minimalist one (it is built again when a day off begins or ends). */
    private boolean quiet;
    private Now now = new Now();
    /**
     * The day poster the launcher draws itself. It shows only while the Dinacharya Minimalist Launcher live wallpaper is not the phone's
     * wallpaper yet; once it is, the wallpaper (which shows the same poster) is what is behind the screen.
     */
    private PosterView posterView;
    private boolean ours;
    /** The small button that brings the wallpaper back while it is not in place. */
    private TextView wallPill;
    /** Shown while something is locked or paused and Android has not been told to let the lock hold everywhere. */
    private TextView lockPill;
    private final Runnable lookAgain = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed() || root == null) return;
            try {
                updatePill();
            } catch (RuntimeException e) {
                CrashLog.note(LauncherActivity.this, "wallpaper look again", e);
            }
        }
    };

    private GestureDetector gestures;
    private GestureDetector drawerGestures;
    private boolean swallow, cancelSent, drawerAtTop;
    private int overlayKind = NONE;
    private View overlay;
    private AlertDialog menu;

    // the list of all apps
    private EditText search;
    private ListView drawerList;
    private LetterRail rail;
    /** Fluid Horizon's A to Z wave (used in place of {@link #rail}), and whether the list is drawn in that look. */
    private WaveRail wave;
    /** The search bar of the list of all apps (Fluid Horizon), for the guided walkthrough to point at. */
    private View searchBarView;
    private GuideOverlay guide;
    /** A step of the guided walkthrough to begin at as soon as the screen is up (sent from the dashboard), or -1. */
    private int guideAt = -1;
    private boolean drawerFluid;
    /** The apps that have a pause rule in force, worked out each time the list is filled (they carry a "Paused" tag in Fluid Horizon). */
    private final java.util.Set<String> pausedKeys = new java.util.HashSet<>();
    private DrawerAdapter adapter;
    private final List<AppEntry> shown = new ArrayList<>();
    private int lastLen;
    private View drawerCol;
    private ValueAnimator drawerAnim;
    private float drawerP;
    private boolean drawerBlur, drawerClosing;
    private int introGen;
    private long introUntil;
    private static final int BLUR_DP = 26;

    // the pause screen and the lock screen
    private PauseScreen pauseScreen;
    private LockScreen lockScreen;
    /** The apps whose group is locked right now, worked out each time the list is filled. */
    private final java.util.Set<String> lockedKeys = new java.util.HashSet<>();

    private boolean receiving;
    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            try {
                settlePass();
                refreshNow();
                if (overlayKind == NONE && (quiet != Modes.quietHome(LauncherActivity.this) || th.dark != LauncherTheme.of(LauncherActivity.this, cfg).dark)) {
                    buildScreen();   // the day off is over, or has begun; or the evening has, and Auto turns dark
                } else if (overlayKind == NONE) {
                    updateBars();   // the sleep screen may have come or gone
                    colourNames();   // the wallpaper follows the sun, and the names follow the wallpaper
                }
            } catch (RuntimeException e) {
                CrashLog.note(LauncherActivity.this, "home screen tick", e);
            }
        }
    };

    // ------------------------------------------------------------------ life cycle

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        source = new AppSource(this);
        try {
            guideAt = getIntent().getIntExtra(WalkSteps.EXTRA_STEP, -1);   // the dashboard handed the walkthrough over
            getIntent().removeExtra(WalkSteps.EXTRA_STEP);
            if (Build.VERSION.SDK_INT >= 33) {
                getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                        android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
            }
            cfg = LauncherStore.load(this);
            apps = new ArrayList<>(cachedApps);
            index();
            buildScreen();
            loadApps();
            // The home screen is the app that is always there, so it keeps the alarms and the end-of-day report set.
            AlarmScheduler.reschedule(this);
            DayCloser.schedule(this);
            int first = b != null ? FirstRun.DASHBOARD : FirstRun.next(Store.prefs(this).getBoolean(SetupActivity.PREF_SETUP_DONE, false),
                    Store.prefs(this).getBoolean(PREF_TOUR_DONE, false), Store.prefs(this).getBoolean(SetupActivity.PREF_SETUP_BEGUN, false));
            if (first == FirstRun.SETUP) {
                // The setup was cut short (Android's home app page opens the home screen when it closes, for one): carry on from
                // the features already chosen, in the app's own task, not from the welcome.
                startActivity(new Intent(this, SetupActivity.class).putExtra(SetupActivity.EXTRA_RESUME, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } else if (first != FirstRun.DASHBOARD) {
                // The first run was not finished (Home was pressed before the welcome, setup and tour were done): pick it up.
                startActivity(new Intent(this, WelcomeActivity.class));
            }
        } catch (RuntimeException | LinkageError e) {
            // The home screen must always come up: if anything in the normal start fails, a plain list of apps is shown instead.
            CrashLog.note(this, "home screen start", e);
            showFallback();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        try {
            source.watch(this::loadApps);
            // Android only tells the watcher about changes while it is watching, and it stops when this screen does. An app that was
            // turned off or on in Settings (or installed or removed) in the meantime would be missing or stale, so read the list again.
            loadApps();
            // Turning an app off or on is told by the package broadcast on every Android version (the watcher above can miss it), and
            // the phone can still be finishing the change when this screen comes back, so the list is read once more a moment later.
            if (!watchingPackages) {
                IntentFilter pf = new IntentFilter(Intent.ACTION_PACKAGE_CHANGED);
                pf.addAction(Intent.ACTION_PACKAGE_ADDED);
                pf.addAction(Intent.ACTION_PACKAGE_REMOVED);
                pf.addAction(Intent.ACTION_PACKAGE_REPLACED);
                pf.addDataScheme("package");
                if (Build.VERSION.SDK_INT >= 33) registerReceiver(packageChanged, pf, Context.RECEIVER_NOT_EXPORTED);
                else registerReceiver(packageChanged, pf);
                watchingPackages = true;
            }
            appsLater.removeCallbacks(reloadApps);
            appsLater.postDelayed(reloadApps, 1500);
        } catch (RuntimeException e) {
            CrashLog.note(this, "home screen watch", e);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (root == null) return;
        if (guideAt >= 0) ui.postDelayed(this::startGuideIfPending, 450);
        try {
            // An alarm is ringing and nobody answered (the screen did not come up, or you came home first): show it now.
            if (AlarmService.showIfRinging(this)) return;
            if (ZenGate.check(this)) return;   // Zen Space is running (or a Zen slot has begun): it holds the phone, and asks first
            HomeRole.look(this);   // remembers that Dinacharya is the home app, so a later loss can be noticed
            StrongMode.afterReturn(this);   // the strong lock runs whenever something is locked or paused and it is allowed; asks for the next permission
            PassSettle.run(this);   // a video pass that has ended gives back what was made with it
            Pro.get(this).recheck();   // a refund or the end of a plan is noticed when the person comes back (asks Play at most every five minutes)
            passEpoch = PassSettle.epoch();
            cfg = LauncherStore.load(this);
            LookStore.forgetEvening();
            SkyStore.onScreen(this);
            if (posterView != null) posterView.recheck();
            root.postDelayed(() -> {   // once the screen has been laid out
                if (Insets.noteBar(this) && posterView != null) {
                    posterView.invalidate();
                    liftPill();
                }
            }, 400);
            if (overlayKind == NONE) {
                buildScreen();
            } else if (overlayKind == DRAWER) {
                refreshDrawer();   // an app shown again (or hidden) in the settings is shown (or gone) at once
            }
            tellAboutPass();
            refreshNow();
            updatePill();
            if (!receiving) {
                IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
                f.addAction(Intent.ACTION_TIME_CHANGED);
                f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
                if (Build.VERSION.SDK_INT >= 33) registerReceiver(tick, f, Context.RECEIVER_NOT_EXPORTED);
                else registerReceiver(tick, f);
                receiving = true;
            }
            checkProDaily();
            // Every time Home is pressed the alarms and the wallpaper are looked at again: Android drops both, without a word, when the
            // app is closed from App info or stopped by the phone.
            Keeper.ensure(this, "home");
        } catch (RuntimeException | LinkageError e) {
            CrashLog.note(this, "home screen resume", e);
            // Whatever failed on the screen, the alarms, the wallpaper look-out and the quiet rules are still looked after.
            try {
                Keeper.ensure(this, "home");
            } catch (RuntimeException | LinkageError again) {
                CrashLog.note(this, "home screen keeper", again);
            }
        }
    }

    @Override
    protected void onPause() {
        if (receiving) {
            try {
                unregisterReceiver(tick);
            } catch (RuntimeException ignored) {
                // not registered any more
            }
            receiving = false;
        }
        if (overlayKind == PAUSE || overlayKind == LOCK) closeOverlay();
        super.onPause();
    }

    @Override
    protected void onStop() {
        source.unwatch();
        appsLater.removeCallbacks(reloadApps);
        if (watchingPackages) {
            try {
                unregisterReceiver(packageChanged);
            } catch (RuntimeException ignored) {
                // not registered any more
            }
            watchingPackages = false;
        }
        super.onStop();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) PosterWallpaperService.homeSeen();   // no lock screen is over it: the wallpaper shows its clock again
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Pressing Home again: back to the plain home screen. (The dashboard may instead be handing the walkthrough over.)
        try {
            setIntent(intent);
            if (guide != null) guide.stop();
            int step = intent.getIntExtra(WalkSteps.EXTRA_STEP, -1);
            intent.removeExtra(WalkSteps.EXTRA_STEP);
            if (step >= 0) guideAt = step;
            closeOverlay();
            if (menu != null) {
                menu.dismiss();
                menu = null;
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "home screen new intent", e);
        }
        if (guideAt >= 0) ui.postDelayed(this::startGuideIfPending, 450);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_ROLE) {
            updatePill();
            // Next in the same setup: the wallpaper.
            if (HomeRole.isDefault(this) && !WallpaperSetup.settled(this)) {
                Store.prefs(this).edit().putLong(PREF_WALL_ASKED, System.currentTimeMillis()).apply();
                WallpaperSetup.request(this, REQ_WALL);
            }
        } else if (requestCode == REQ_WALL) {
            WallpaperSetup.noteResult(this, resultCode == RESULT_OK);
            updatePill();
            // The wallpaper starts a moment after Android's preview closes: look again once it has.
            ui.postDelayed(() -> {
                if (isFinishing() || isDestroyed()) return;
                updatePill();
                if (WallpaperSetup.lockOnly(this)) {
                    Lang.toast(this, "That set the lock screen only. Open the wallpaper step again and choose the home screen too.",
                            Toast.LENGTH_LONG).show();
                }
            }, 1500);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        handleBack();
    }

    private void handleBack() {
        if (guiding()) {   // the walkthrough closes first
            endGuide();
            return;
        }
        if (overlayKind == DRAWER) {
            dismissDrawer();
        } else if (overlayKind != NONE) {
            closeOverlay();
        } else if (!HomeRole.isDefault(this)) {
            finish();
        }
        // As the home app there is nothing behind this screen to go back to.
    }

    // ------------------------------------------------------------------ building the screen

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    @SuppressWarnings("deprecation")
    private void buildScreen() {
        th = LauncherTheme.of(this, cfg);
        Ui.mode(th.dark);   // the dialogs and cards built here wear the same glass
        Window w = getWindow();
        Insets.under(w);
        if (Build.VERSION.SDK_INT >= 29) w.setNavigationBarContrastEnforced(false);
        if (root == null) {
            root = new FrameLayout(this);
            setContentView(root);
            gestures = new GestureDetector(this, new HomeGestures());
            drawerGestures = new GestureDetector(this, new DrawerGestures());
            // The day poster is the home screen's background. It is part of the launcher: there is nothing to switch on.
            posterView = new PosterView(this);
            posterView.setFullScreen(true);
            root.addView(posterView, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        buildHome();
        updateBars();
        syncWallpaper();
    }

    /**
     * Shows the launcher's own poster whenever the live wallpaper (which draws the same thing) is not really in place, so the home screen
     * is never plain. The wallpaper is looked at on the phone every time, not taken from an old note.
     */
    private void syncWallpaper() {
        int st = WallpaperSetup.status(this);
        ours = WallpaperWatch.inPlace(st);
        if (posterView != null) posterView.setVisibility(ours ? View.GONE : View.VISIBLE);
        // With the wallpaper in place the window is see-through, so the wallpaper itself is what you see.
        root.setBackgroundColor(ours ? 0x00000000 : th.bg);
        if (wallPill != null) {
            boolean setupDone = Store.prefs(this).getBoolean(SetupActivity.PREF_SETUP_DONE, false);
            wallWanted = setupDone && WallpaperWatch.needsAttention(st);
            if (Modes.simple(this)) wallPill.setText(st == WallpaperWatch.LOST ? "Bring back your wallpaper" : "Set your wallpaper");
            else wallPill.setText(st == WallpaperWatch.LOST ? "Bring back your day wallpaper" : "Set your day wallpaper");
            onePill();
        }
        // Just started, or just confirmed: Android may still be putting it in place, so look once more a moment later.
        long again = WallpaperSetup.checkAgainMs(this);
        ui.removeCallbacks(lookAgain);
        if (again > 0) ui.postDelayed(lookAgain, again);
    }

    /** Status and navigation bar icons that read against what is behind them: the poster, or the list's own colour. */
    private void updateBars() {
        boolean darkIcons = overlayKind == NONE ? (posterView == null || !posterView.isNight()) : !th.dark;
        boolean open = overlayKind == NONE && posterView != null;
        Insets.bars(this, darkIcons && !(open && posterView.nightSky()), darkIcons && !(open && posterView.nightLand()));
        // the sleep screen has a line of its own where the button stands: the button then stands over it
        if (home == null) return;
        if (posterView != null && posterView.sleeping()) home.setTranslationY(-dp(44));
        else if (home.getHeight() == 0) home.post(this::liftPill);
        else liftPill();
    }

    /** Stands the button at the foot of the home screen over the credit, wherever "Space at the bottom" and the phone's own buttons put it. */
    private void liftPill() {
        if (home == null || home.getHeight() == 0 || posterView != null && posterView.sleeping()) return;
        float up = 0f;
        final int look = DayBackground.effective(this);
        if ((look == DaySky.THEME || DaySky.isFluid(look)) && !Modes.simple(this)) {
            Routine r = Store.load(this);
            if (r.showMark) {
                float foot = home.getHeight() - home.getPaddingBottom() - dp(6);
                up = Math.min(0f, PosterRenderer.creditTop(Insets.barShare(this), r, home.getWidth(), home.getHeight()) - dp(6) - foot);
            }
        }
        home.setTranslationY(up);
    }

    private TextView text(String s, float sp, int color, boolean light) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(light ? "sans-serif-light" : "sans-serif", Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    /** A small label that stays readable on the poster, light or dark: white words on a soft dark pill. */
    /** The edge of the little buttons on the home screen: the accent of the theme. */
    private int pillAccent() {
        int look = DayBackground.effective(this);
        return look == DaySky.THEME ? Looks.tok(th.design, true).accent : DaySky.isFluid(look) ? 0xFF2DD4BF : 0xFFFFC66B;
    }

    private TextView chip(String s, float sp, int stroke) {
        TextView t = text(s, sp, 0xFFFFFFFF, false);
        t.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(24));
        bg.setColor(0xB3141418);
        if (stroke != 0) bg.setStroke(dp(1), stroke);
        t.setBackground(bg);
        return t;
    }

    /** What sits on the poster: only the "make this your home app" button, until it is. */
    private void buildHome() {
        if (home != null) root.removeView(home);
        home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        int side = dp(28);
        // Small and low, so the poster stays visible: the day fills the screen down to its last slot.
        home.setPadding(side, dp(24), side, dp(14));
        quiet = Modes.quietHome(this);
        names = null;
        if (quiet) buildNames();
        else home.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        wallPill = chip("Bring back your day wallpaper", 13, pillAccent());
        wallPill.setPadding(dp(18), dp(10), dp(18), dp(10));
        wallPill.setVisibility(View.GONE);
        wallPill.setOnClickListener(v -> {
            Store.prefs(this).edit().putLong(PREF_WALL_ASKED, System.currentTimeMillis()).apply();
            WallpaperSetup.request(this, REQ_WALL);
        });
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wp.gravity = Gravity.CENTER_HORIZONTAL;
        wp.bottomMargin = dp(6);
        home.addView(wallPill, wp);

        lockPill = chip("Make your locks hold everywhere", 13, pillAccent());
        lockPill.setPadding(dp(18), dp(10), dp(18), dp(10));
        lockPill.setVisibility(View.GONE);
        lockPill.setOnClickListener(v -> StrongMode.ask(this));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp2.gravity = Gravity.CENTER_HORIZONTAL;
        lp2.bottomMargin = dp(6);
        home.addView(lockPill, lp2);

        defaultPill = chip("Make this your home app", 13, pillAccent());
        defaultPill.setPadding(dp(18), dp(10), dp(18), dp(10));
        defaultPill.setOnClickListener(v -> {
            if (!HomeRole.isDefault(this)) HomeRole.request(this);
        });
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.gravity = Gravity.CENTER_HORIZONTAL;
        pp.bottomMargin = dp(6);
        home.addView(defaultPill, pp);

        root.addView(home, 1, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(home);
    }

    // ------------------------------------------------------------------ the names on the minimalist home screen

    /** The app names under the time: plain words, no icons. They stand low, within reach of the thumb, and never over the time. */
    private void buildNames() {
        names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        int side = cfg.homeAlign == LauncherConfig.ALIGN_RIGHT ? Gravity.RIGHT
                : cfg.homeAlign == LauncherConfig.ALIGN_CENTRE ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
        names.setGravity(Gravity.BOTTOM | side);
        final LinearLayout col = names;
        col.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != ob - ot || r - l != or - ol) col.post(() -> fitNames(col));
        });
        home.addView(names, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        fillFirstNames();
        fillNames();
    }

    private void fillNames() {
        if (names == null) return;
        names.removeAllViews();
        boolean light = CalmStore.lightNow(this, System.currentTimeMillis());   // until their places are known: colourNames
        for (int i = 0; i < cfg.homeCount; i++) {
            final int place = i;
            final LauncherConfig.HomeApp h = cfg.homeApps[i];
            TextView t = text(nameOn(h), LauncherConfig.textSp(cfg.size), CalmInk.ink(light), false);
            t.setTypeface(CalmPainter.face(this, CalmPainter.MEDIUM));
            t.setLetterSpacing(-0.01f);
            Lang.keep(t);   // an app's name stays as the phone, or the person, gives it
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setMinWidth(dp(96));
            if (cfg.homeAlign == LauncherConfig.ALIGN_RIGHT) t.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
            else if (cfg.homeAlign == LauncherConfig.ALIGN_CENTRE) t.setGravity(Gravity.CENTER);
            if (h.key.isEmpty()) t.setAlpha(0.85f);
            t.setOnClickListener(v -> {
                if (h.key.isEmpty()) pickName(place);
                else openName(h);
            });
            t.setOnLongClickListener(v -> {
                nameMenu(place);
                return true;
            });
            names.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(LauncherConfig.HOME_ROW_MAX_DP)));
        }
        fitNames(names);
    }

    /** Gives the names the height there is under the time: roomy rows for a few, closer ones for many or on a small screen. */
    private void fitNames(LinearLayout col) {
        if (col != names || root == null || col.getHeight() <= 0 || root.getHeight() <= 0) return;
        int n = col.getChildCount();
        if (n == 0) return;
        int[] at = new int[2];
        int[] base = new int[2];
        col.getLocationInWindow(at);
        root.getLocationInWindow(base);
        float top = CalmPainter.clockBottom(root.getWidth(), root.getHeight()) + dp(16) - (at[1] - base[1]);
        int room = col.getHeight() - Math.max(0, Math.round(top));
        int below = Math.round(root.getHeight() * 0.12f);
        int row = LauncherConfig.homeRow(room, below, n, dp(48), dp(LauncherConfig.HOME_ROW_MAX_DP));
        int pad = Math.max(0, Math.min(below, room - row * n));
        int edge = Math.max(0, Math.round(root.getWidth() * CalmPainter.SIDE) - dp(28));   // in line with the time, which keeps a part of the width
        if (col.getPaddingBottom() != pad || col.getPaddingLeft() != edge) col.setPadding(edge, 0, edge, pad);
        float px = Math.min(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, LauncherConfig.textSp(cfg.size), getResources().getDisplayMetrics()), row * 0.62f);
        for (int i = 0; i < n; i++) {
            TextView t = (TextView) col.getChildAt(i);
            t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
            ViewGroup.LayoutParams lp = t.getLayoutParams();
            if (lp.height != row) {
                lp.height = row;
                t.setLayoutParams(lp);
            }
        }
        colourNames();
        if (overlayKind == NONE) updateBars();   // the size is known now, so the phone's own icons take their colour from the wallpaper too
    }

    /** Gives every name the colour that reads best on the part of the wallpaper it stands on: one for all where that works. */
    private void colourNames() {
        LinearLayout col = names;
        if (col == null || root == null || col.getHeight() <= 0 || root.getHeight() <= 0) return;
        int n = col.getChildCount();
        if (n == 0) return;
        try {
            long now = System.currentTimeMillis();
            String id = CalmStore.chosen(this);
            int w = root.getWidth(), h = root.getHeight();
            int[] at = new int[2];
            int[] base = new int[2];
            col.getLocationInWindow(at);
            root.getLocationInWindow(base);
            float foot = at[1] - base[1] + col.getHeight() - col.getPaddingBottom();   // the rows stand on the bottom, one height each
            int row = col.getChildAt(0).getLayoutParams().height;
            behindNames.live = true;
            int[][] under = new int[n][];
            boolean known = true;
            for (int i = 0; i < n; i++) {
                TextView t = (TextView) col.getChildAt(i);
                float wide = Math.min(w, Math.max(t.getMinWidth(), t.getPaint().measureText(t.getText().toString())));
                float x = cfg.homeAlign == LauncherConfig.ALIGN_RIGHT ? w - w * CalmPainter.SIDE - wide
                        : cfg.homeAlign == LauncherConfig.ALIGN_CENTRE ? (w - wide) / 2f : w * CalmPainter.SIDE;
                float mid = foot - row * (n - i - 0.5f), half = t.getTextSize() * 0.6f;
                under[i] = behindNames.behind(this, id, w, h, now, x, mid - half, x + wide, mid + half);
                known &= under[i] != null;
            }
            boolean[] light = new boolean[n];
            if (known) light = CalmInk.lines(under);
            else java.util.Arrays.fill(light, CalmStore.lightNow(this, now));
            for (int i = 0; i < n; i++) {
                TextView t = (TextView) col.getChildAt(i);
                t.setTextColor(CalmInk.ink(light[i]));
                int edge = CalmInk.edge(light[i], CalmInk.rough(under[i], light[i]));
                t.setShadowLayer(edge == 0 ? 0 : dp(4), 0, 0, edge);
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "home names colour", e);
        }
    }

    /** What stands in a place: the name the person gave, or the app's own. */
    private String nameOn(LauncherConfig.HomeApp h) {
        if (h.key.isEmpty()) return Lang.tr("Choose an app");
        if (!h.name.isEmpty()) return h.name;
        if (AppKey.isAction(h.key)) return Lang.tr(AppKey.actionName(h.key));
        AppEntry e = byKey.get(h.key);
        return e != null ? e.shown() : h.label.isEmpty() ? AppKey.pkg(h.key) : h.label;
    }

    private void openName(LauncherConfig.HomeApp h) {
        if (!AppKey.isAction(h.key) && !byKey.containsKey(h.key)) {
            Lang.toast(this, "That app could not be opened.", Toast.LENGTH_SHORT).show();
            loadApps();
            return;
        }
        runAction(h.key);   // the same way as from the list: its pause or its lock still comes first
    }

    /** The first time: the phone, the messages, the camera and the browser, as far as the phone names them. Never done twice. */
    private void fillFirstNames() {
        if (cfg.homeReady || byKey.isEmpty()) return;
        String sms = null;
        String web = null;
        try {
            sms = android.provider.Telephony.Sms.getDefaultSmsPackage(this);
            android.content.pm.ResolveInfo ri = getPackageManager().resolveActivity(
                    new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://example.com")), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null) web = ri.activityInfo.packageName;
        } catch (RuntimeException e) {
            CrashLog.note(this, "first home names", e);
        }
        cfg.setHomeApp(0, AppKey.PHONE, "Phone");
        AppEntry m = mainApp(sms);
        if (m != null) cfg.setHomeApp(1, m.key, m.label);
        cfg.setHomeApp(2, AppKey.CAMERA, "Camera");
        AppEntry b = mainApp(web);
        if (b != null) cfg.setHomeApp(3, b.key, b.label);
        LauncherStore.save(this, cfg);
    }

    private AppEntry mainApp(String pkg) {
        if (pkg == null || pkg.isEmpty()) return null;
        for (AppEntry e : apps) if (pkg.equals(e.pkg) && !e.work && !cfg.hidden.contains(e.key)) return e;
        return null;
    }

    /** What holding a name offers. */
    private void nameMenu(final int place) {
        final LauncherConfig.HomeApp h = cfg.homeApps[place];
        if (h.key.isEmpty()) {
            pickName(place);
            return;
        }
        menu = new DBuilder(this, th.dialog())
                .setTitle(nameOn(h))
                .setItems(new String[]{"Change app", "Rename"}, (d, which) -> {
                    if (which == 0) pickName(place);
                    else renameName(place);
                })
                .show();
    }

    private void pickName(final int place) {
        List<AppEntry> list = new ArrayList<>();
        for (AppEntry e : apps) if (!cfg.hidden.contains(e.key)) list.add(e);
        AppPicker.show(this, th.dialog(), "Choose an app", list, new String[]{"Nothing", "Camera", "Phone"},
                new String[]{"", AppKey.CAMERA, AppKey.PHONE}, key -> {
                    AppEntry e = byKey.get(key);
                    cfg.setHomeApp(place, key, e != null ? e.shown() : AppKey.actionName(key));
                    LauncherStore.save(this, cfg);
                    fillNames();
                });
    }

    private void renameName(final int place) {
        final LauncherConfig.HomeApp h = cfg.homeApps[place];
        android.app.AlertDialog.Builder b = new DBuilder(this, th.dialog());
        final EditText field = new EditText(b.getContext());
        field.setSingleLine(true);
        field.setText(nameOn(h));
        field.setSelection(field.getText().length());
        Lang.keep(field);
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(field, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        menu = b.setTitle("Rename")
                .setMessage("Leave it empty to use the app’s own name.")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String typed = field.getText().toString();
                    if (typed.trim().equals(nameOn(h))) return;   // nothing was changed
                    cfg.renameHomeApp(place, typed);
                    LauncherStore.save(this, cfg);
                    fillNames();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Whether a touch is on one of the names: the name answers it itself. */
    private boolean onName(MotionEvent e) {
        if (names == null) return false;
        android.graphics.Rect r = new android.graphics.Rect();
        int[] at = new int[2];
        for (int i = 0; i < names.getChildCount(); i++) {
            View v = names.getChildAt(i);
            v.getLocationOnScreen(at);
            r.set(at[0], at[1], at[0] + v.getWidth(), at[1] + v.getHeight());
            if (r.contains((int) e.getRawX(), (int) e.getRawY())) return true;
        }
        return false;
    }

    /** The one button that is left to press: the home app first, then the wallpaper. Gone when both are done. */
    private void updatePill() {
        if (defaultPill == null) return;
        syncWallpaper();
        if (lockPill != null) {
            boolean setupDone = Store.prefs(this).getBoolean(SetupActivity.PREF_SETUP_DONE, false);
            lockWanted = setupDone && StrongMode.needsAttention(this);
        }
        homeWanted = !HomeRole.isDefault(this);
        onePill();
    }

    /** Which of the buttons on the home screen still have something to ask. */
    private boolean homeWanted, lockWanted, wallWanted;

    /** One button at a time (the home app, then the locks, then the wallpaper), and the day ends above it, so no slot is ever covered. */
    private void onePill() {
        if (defaultPill == null || lockPill == null || wallPill == null) return;
        defaultPill.setVisibility(homeWanted ? View.VISIBLE : View.GONE);
        lockPill.setVisibility(!homeWanted && lockWanted ? View.VISIBLE : View.GONE);
        wallPill.setVisibility(!homeWanted && !lockWanted && wallWanted ? View.VISIBLE : View.GONE);
        if (posterView != null) posterView.setFootRoom(homeWanted || lockWanted || wallWanted ? PILL_ROOM : 0f);
    }

    /** The room the button on the home screen takes under the day, in the poster's own units (about a dp). */
    private static final float PILL_ROOM = 40f;

    /** Works out which slot is running, for the focus rules and the log of paused apps. */
    private void refreshNow() {
        Now n = new Now();
        try {
            // The same reading the strong lock uses: while a break is on, no slot runs and the rules of the slot are lifted.
            SlotNow s = SlotNow.read(this);
            n.kind = s.kind;
            n.src = s.src;
            n.day = s.day;
            n.title = s.title;
            n.lock = s.toLock();
        } catch (RuntimeException e) {
            CrashLog.note(this, "home screen slot", e);
        }
        now = n;
    }

    private android.graphics.drawable.Drawable ripple() {
        int c = th.dark ? 0x33FFFFFF : 0x22000000;
        return new RippleDrawable(ColorStateList.valueOf(c), null, new ColorDrawable(0xFFFFFFFF));
    }

    // ------------------------------------------------------------------ apps

    private void index() {
        byKey.clear();
        for (AppEntry e : apps) byKey.put(e.key, e);
    }

    private void loadApps() {
        final int gen = ++loadGen;
        new Thread(() -> {
            final List<AppEntry> list;
            try {
                list = source.load();
            } catch (RuntimeException e) {
                CrashLog.note(getApplicationContext(), "home screen apps", e);
                return;
            }
            runOnUiThread(() -> {
                if (isDestroyed() || gen != loadGen || list.isEmpty()) return;
                apps = list;
                cachedApps = list;
                index();
                prune();
                try {
                    if (names != null) {
                        fillFirstNames();
                        fillNames();
                    }
                    if (overlayKind == DRAWER) refreshDrawer();
                } catch (RuntimeException e) {
                    CrashLog.note(this, "home screen apps shown", e);
                }
            });
        }, "launcher-apps").start();
    }

    /** Forgets apps that were uninstalled (only main-profile apps, where the phone can say for sure). */
    private void prune() {
        Set<String> refs = new LinkedHashSet<>(cfg.hidden);
        for (LauncherConfig.Rule r : cfg.rules) refs.add(r.key);
        refs.add(cfg.swipeLeft);
        refs.add(cfg.swipeRight);
        for (LauncherConfig.HomeApp h : cfg.homeApps) refs.add(h.key);
        boolean changed = false;
        for (String k : refs) {
            if (k == null || k.isEmpty() || AppKey.isAction(k) || byKey.containsKey(k)) continue;
            if (AppKey.user(k) != 0) continue;
            try {
                getPackageManager().getApplicationInfo(AppKey.pkg(k), 0);
            } catch (android.content.pm.PackageManager.NameNotFoundException e) {
                cfg.forget(k);
                changed = true;
            } catch (RuntimeException ignored) {
                // cannot tell: keep it
            }
        }
        if (changed) LauncherStore.save(this, cfg);
    }

    /**
     * A finished video pass gives back what was made with it (see {@link PassSettle}). If that changed the saved settings
     * since this screen read them, it reads them again.
     */
    private void settlePass() {
        PassSettle.run(this);
        if (PassSettle.epoch() != passEpoch) {
            passEpoch = PassSettle.epoch();
            cfg = LauncherStore.load(this);
            if (overlayKind == NONE) buildScreen();
        }
        tellAboutPass();
    }

    private void tellAboutPass() {
        String text = PassSettle.takeMessage(this);
        if (text != null) Lang.toast(this, text, Toast.LENGTH_LONG).show();
    }

    private void checkProDaily() {
        long last = Store.prefs(this).getLong(PREF_PRO_CHECK, 0);
        long t = System.currentTimeMillis();
        if (t - last < 24L * 3600 * 1000) return;
        Store.prefs(this).edit().putLong(PREF_PRO_CHECK, t).apply();
        try {
            Pro.get(this).start();
        } catch (RuntimeException e) {
            CrashLog.note(this, "home screen pro check", e);
        }
    }

    // ------------------------------------------------------------------ opening things

    private void openDashboard() {
        try {
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            CrashLog.note(this, "open dashboard", e);
        }
    }

    /** Today's report, from a tap on the home screen while the sleep screen is showing. */
    private void openDayReport() {
        try {
            startActivity(new Intent(this, PerformanceActivity.class));
        } catch (RuntimeException e) {
            CrashLog.note(this, "open day report", e);
            openDashboard();
        }
    }

    private void openSettings() {
        try {
            startActivity(new Intent(this, LauncherSettingsActivity.class));
        } catch (RuntimeException e) {
            CrashLog.note(this, "open home settings", e);
        }
    }

    private void openIntent(Intent i, String missing) {
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Lang.toast(this, missing, Toast.LENGTH_SHORT).show();
        }
    }

    private void runAction(String key) {
        if (key == null || key.isEmpty()) return;
        if (AppKey.DASHBOARD.equals(key)) {
            openDashboard();
            return;
        }
        if (AppKey.CAMERA.equals(key)) {
            openIntent(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "No camera app found");
            return;
        }
        if (AppKey.PHONE.equals(key)) {
            openIntent(new Intent(Intent.ACTION_DIAL), "No phone app found");
            return;
        }
        AppEntry e = byKey.get(key);
        if (e != null) openApp(e);
    }

    /** Opens an app, after a pause if its rule asks for one. */
    private void openApp(AppEntry e) {
        if (getPackageName().equals(e.pkg)) {
            closeOverlay();
            openDashboard();
            return;
        }
        FocusRules.Decision d = null;
        try {
            // A locked group comes first: it holds the app until its time is over.
            refreshNow();
            LockRules.Hit lock = LockRules.check(cfg, e.key, Pro.open(this), System.currentTimeMillis(), Store.zone(), now.lock);
            if (lock != null && !(lock.group == LockRules.DISCIPLE && phoneApp(e.pkg))) {   // calls work in Disciple mode too
                closeOverlay();
                showLock(e, lock);
                return;
            }
        } catch (RuntimeException ex) {
            CrashLog.note(this, "lock check", ex);
        }
        try {
            int open = Pro.open(this);   // each part of a pause follows its own item
            LauncherConfig.Rule r = cfg.ruleFor(e.key);
            long used = (r != null && r.limitMin > 0 && DayPass.has(open, DayPass.PAUSE_LIMIT)) ? AppUsage.todayMs(this, e.pkg) : 0;
            d = FocusRules.decide(cfg, e.key, open, now.kind, used);
        } catch (RuntimeException ex) {
            CrashLog.note(this, "focus decision", ex);
        }
        closeOverlay();
        if (d == null || d.type == FocusRules.ALLOW) launchNow(e);
        else showPause(e, d);
    }

    /** The phone app and the system's own: they are never held. */
    private boolean phoneApp(String pkg) {
        if (GuardRules.alwaysSafe().contains(pkg)) return true;
        try {
            android.content.pm.ResolveInfo dial = getPackageManager().resolveActivity(new Intent(Intent.ACTION_DIAL), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
            return dial != null && dial.activityInfo != null && pkg.equals(dial.activityInfo.packageName);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void launchNow(AppEntry e) {
        if (!source.launch(this, e.key)) {
            Lang.toast(this, "That app could not be opened.", Toast.LENGTH_SHORT).show();
            loadApps();
        }
    }

    @SuppressWarnings("JavaReflectionMemberAccess")
    private void expandShade() {
        try {
            Object sb = getSystemService("statusbar");
            Class<?> k = Class.forName("android.app.StatusBarManager");
            k.getMethod("expandNotificationsPanel").invoke(sb);
        } catch (Exception e) {
            // Not every phone allows it: swiping down from the very top still works.
        }
    }

    // ------------------------------------------------------------------ gestures

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (guiding()) return super.dispatchTouchEvent(ev);   // the walkthrough takes every touch: no swipe opens anything under it
        try {
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                swallow = false;
                cancelSent = false;
                if (overlayKind == DRAWER) drawerAtTop = listAtTop();
            }
            GestureDetector g = overlayKind == NONE ? gestures : (overlayKind == DRAWER ? drawerGestures : null);
            if (g != null) g.onTouchEvent(ev);
            if (swallow) {
                if (!cancelSent) {
                    cancelSent = true;
                    MotionEvent c = MotionEvent.obtain(ev);
                    c.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(c);
                    c.recycle();
                }
                return true;
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "home screen touch", e);
        }
        return super.dispatchTouchEvent(ev);
    }

    /** Whether a touch at this height on the screen is on the slot that is going on (its card on the day poster, Fluid Horizon only). */
    private boolean onActiveSlot(float rawY) {
        try {
            RectF r = activeSlotRect();
            if (r == null) return false;
            int[] at = new int[2];
            root.getLocationOnScreen(at);
            float y = rawY - at[1];
            float pad = dp(14);
            return y >= r.top - pad && y <= r.bottom + pad;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Where the card of the slot going on is on the home screen (in pixels of this screen), or null when there is none to point at. It is
     * asked of the poster even while the live wallpaper is the one that is shown, since both draw the same day.
     */
    private RectF activeSlotRect() {
        if (posterView == null || root == null || overlayKind != NONE || !DayBackground.hasCard(DayBackground.effective(this))) return null;
        return posterView.activeSlotRectFor(root.getWidth(), root.getHeight());
    }

    /** The day was changed from the quick card: read it again and draw it. */
    private void slotChanged() {
        refreshNow();
        if (posterView != null) posterView.invalidate();
    }

    // ------------------------------------------------------------------ the guided walkthrough

    private boolean guiding() {
        return guide != null && guide.active();
    }

    /** Closes the walkthrough, and the list of apps with it if the walkthrough was the one that opened it. */
    private void endGuide() {
        if (guide != null) guide.stop();
        if (overlayKind == DRAWER) dismissDrawer();
    }

    private void startGuideIfPending() {
        if (guideAt < 0 || isFinishing() || isDestroyed() || root == null) return;
        int at = guideAt;
        guideAt = -1;
        startGuide(at);
    }

    /** Starts the guided walkthrough at step {@code first} over the home screen (or hands it back to the dashboard, if that step is there). */
    private void startGuide(int first) {
        if (root == null) return;
        if (guide != null) guide.stop();
        guide = new GuideOverlay(this, new GuideStage(), GuideOverlay.Look.of(th.design, th.dark));
        guide.start(root, first);
    }

    /** The home screen as the walkthrough's stage: the slot going on, then the list of all apps with its A to Z strip and search. */
    private final class GuideStage implements GuideOverlay.Stage {
        @Override
        public boolean shows(WalkSteps.Step s) {
            return s.onLauncher();
        }

        @Override
        public void enter(WalkSteps.Step s) {
            if (s.surface == WalkSteps.ON_DRAWER) {
                if (overlayKind != DRAWER) {
                    closeOverlay();
                    openDrawer();
                }
            } else if (overlayKind != NONE) {
                closeOverlay();
            }
        }

        @Override
        public long settleMs(WalkSteps.Step s) {
            return s.surface == WalkSteps.ON_DRAWER ? 560 : 320;
        }

        @Override
        public RectF locate(WalkSteps.Step s) {
            if (s.anchor == null) return null;
            int[] at = new int[2];
            switch (s.anchor) {
                case "slot": {
                    RectF r = activeSlotRect();
                    if (r == null) return null;
                    root.getLocationOnScreen(at);
                    r.offset(at[0], at[1]);
                    return r;
                }
                case "wave": {
                    if (wave == null || !wave.isShown() || wave.getWidth() == 0) return null;
                    RectF r = new RectF();
                    wave.stripBounds(r);
                    wave.getLocationOnScreen(at);
                    r.offset(at[0], at[1]);
                    return r;
                }
                case "search": {
                    View v = searchBarView;
                    if (v == null || !v.isShown() || v.getWidth() == 0) return null;
                    android.graphics.Rect r = new android.graphics.Rect();
                    return v.getGlobalVisibleRect(r) ? new RectF(r) : null;
                }
                default:
                    return null;
            }
        }

        @Override
        public int[] room() {
            try {
                WindowInsets wi = root.getRootWindowInsets();
                if (wi != null) return Insets.room(wi);
            } catch (RuntimeException ignored) {
                // no bars to keep clear of that can be read
            }
            return new int[4];
        }

        @Override
        public void handoff(int step) {
            try {
                if (overlayKind == DRAWER) closeOverlay();
                startActivity(new Intent(LauncherActivity.this, MainActivity.class).putExtra(WalkSteps.EXTRA_STEP, step)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            } catch (RuntimeException e) {
                CrashLog.note(LauncherActivity.this, "walkthrough to dashboard", e);
            }
        }

        @Override
        public void ended(boolean finished) {
            Store.prefs(LauncherActivity.this).edit().putBoolean(MainActivity.PREF_GUIDE_SEEN, true).apply();
            if (overlayKind == DRAWER) dismissDrawer();
        }
    }

    private boolean listAtTop() {
        if (drawerList == null || drawerList.getChildCount() == 0) return true;
        return drawerList.getFirstVisiblePosition() == 0 && drawerList.getChildAt(0).getTop() >= 0;
    }

    private final class HomeGestures extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(MotionEvent e) {
            return true;
        }

        @Override
        public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
            if (e1 == null || e2 == null) return false;
            float dx = e2.getX() - e1.getX();
            float dy = e2.getY() - e1.getY();
            float min = ViewConfiguration.get(LauncherActivity.this).getScaledMinimumFlingVelocity() * 3f;
            if (Math.abs(dy) >= Math.abs(dx)) {
                if (Math.abs(dy) < dp(70) || Math.abs(vy) < min) return false;
                swallow = true;
                if (dy < 0) openDrawer();
                else expandShade();
            } else {
                if (Math.abs(dx) < dp(70) || Math.abs(vx) < min) return false;
                swallow = true;
                // In Fluid Horizon a swipe right on the slot that is going on opens the quick card for it; anywhere else, and a swipe left,
                // still do what they were set to (the shortcuts)
                if (dx > 0 && onActiveSlot(e1.getRawY()) && openCard()) {
                    return true;
                }
                runAction(dx < 0 ? cfg.swipeLeft : cfg.swipeRight);
            }
            return true;
        }

        /** A tap on the day opens the dashboard, or the day's report at night (a tap on the "make this your home app" button does not). */
        @Override
        public boolean onSingleTapConfirmed(MotionEvent e) {
            if (defaultPill != null && defaultPill.getVisibility() == View.VISIBLE) {
                int[] at = new int[2];
                defaultPill.getLocationOnScreen(at);
                if (e.getRawX() >= at[0] && e.getRawX() <= at[0] + defaultPill.getWidth()
                        && e.getRawY() >= at[1] && e.getRawY() <= at[1] + defaultPill.getHeight()) {
                    return false;
                }
            }
            if (quiet) {   // the minimalist home: a name answers for itself, the time opens the dashboard, and an empty place does nothing
                if (onName(e)) return false;
                int[] at = new int[2];
                root.getLocationOnScreen(at);
                if (CalmPainter.onClock(e.getRawY() - at[1], root.getWidth(), root.getHeight())) openDashboard();
                return true;
            }
            // while the sleep screen is on the wallpaper, a tap opens the day's report, as its hint says
            if (SleepScreen.reportOnTap(LauncherActivity.this) || !ours && posterView != null && posterView.sleeping()) {
                openDayReport();
                return true;
            }
            openDashboard();
            return true;
        }

        /** A hold on the slot that is going on opens its quick card; a hold anywhere else opens the settings. */
        @Override
        public void onLongPress(MotionEvent e) {
            if (onName(e)) return;   // its own menu opens
            swallow = true;
            if (onActiveSlot(e.getRawY()) && openCard()) return;
            openSettings();
        }
    }

    private final class DrawerGestures extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(MotionEvent e) {
            return true;
        }

        @Override
        public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
            if (e1 == null || e2 == null || !drawerAtTop) return false;
            float dx = e2.getX() - e1.getX();
            float dy = e2.getY() - e1.getY();
            float min = ViewConfiguration.get(LauncherActivity.this).getScaledMinimumFlingVelocity() * 3f;
            if (dy > dp(80) && dy > Math.abs(dx) * 1.5f && vy > min) {
                swallow = true;
                dismissDrawer();
                return true;
            }
            return false;
        }
    }

    // ------------------------------------------------------------------ the quick card

    /** Floats the frosted quick card over the day (Fluid Horizon). Returns false when there is no slot going on to act on. */
    private boolean openCard() {
        if (overlayKind != NONE) return false;
        try {
            refreshNow();
            if (now.kind < 0) return false;
            boolean blur = canBlur();
            View card = SlotCard.build(this, new SlotCard.Host() {
                @Override
                public void close() {
                    closeOverlay();
                }

                @Override
                public void changed() {
                    closeOverlay();
                    refreshNow();
                    if (posterView != null) posterView.invalidate();
                }

                @Override
                public void changePlan() {
                    closeOverlay();
                    SlotQuick.changePlan(LauncherActivity.this, LauncherActivity.this::slotChanged);
                }

                @Override
                public void todos() {
                    closeOverlay();
                    SlotQuick.todos(LauncherActivity.this, LauncherActivity.this::slotChanged);
                }
            }, blur);
            if (card == null) return false;
            root.addView(card, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            overlay = card;
            overlayKind = CARD;
            updateBars();
            if (blur && Build.VERSION.SDK_INT >= 31) {
                try {
                    getWindow().setBackgroundBlurRadius(dp(18));
                } catch (RuntimeException ignored) {
                    // this phone does not blur: the dimming alone does the job
                }
            }
            card.setAlpha(0f);
            card.setTranslationY(dp(24));
            card.animate().alpha(1f).translationY(0f).setDuration(200).setInterpolator(new DecelerateInterpolator(1.6f)).start();
            return true;
        } catch (RuntimeException e) {
            CrashLog.note(this, "quick card", e);
            closeOverlay();
            return false;
        }
    }

    // ------------------------------------------------------------------ all apps

    private void openDrawer() {
        if (overlayKind != NONE) return;
        refreshNow();   // what runs now decides which apps a lock by activity type hides
        drawerBlur = canBlur();
        drawerClosing = false;
        drawerFluid = true;
        FrameLayout d = new FrameLayout(this);
        // See-through: the poster or wallpaper shows faintly behind the list, blurred where the phone can do it.
        if (drawerFluid) {
            // the window itself is blurred where the phone can (see applyDrawer), so the tint is lighter then; without it, the design's own fallback
            d.setBackgroundColor(th.scrim(drawerBlur ? 0xD8 : 0xF8));
        } else {
            d.setBackgroundColor(th.scrim(drawerBlur ? 0xE0 : 0xF5));
        }
        d.setClickable(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(12), drawerFluid ? 0 : dp(8), dp(8));
        drawerCol = col;

        search = new EditText(this);
        search.setHint("Search apps");
        search.setHintTextColor(th.muted);
        search.setTextColor(th.text);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        search.setSingleLine(true);
        GradientDrawable field = new GradientDrawable();
        field.setCornerRadius(dp(28));
        field.setColor(th.dark ? 0x26FFFFFF : 0x14000000);
        field.setStroke(dp(1), th.dark ? 0x2EFFFFFF : 0x1F000000);
        search.setBackground(field);
        search.setPadding(dp(20), dp(13), dp(20), dp(13));
        search.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.rightMargin = dp(16);
        sp.bottomMargin = dp(6);
        if (!drawerFluid) col.addView(search, sp);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        drawerList = new ListView(this);
        Lang.keep(drawerList);   // the names of the person's apps stay as the phone gives them
        drawerList.setDivider(null);
        drawerList.setSelector(new ColorDrawable(0));
        drawerList.setVerticalScrollBarEnabled(false);
        drawerList.setOverScrollMode(View.OVER_SCROLL_NEVER);
        drawerList.setClipToPadding(false);
        adapter = new DrawerAdapter();
        drawerList.setAdapter(adapter);
        drawerList.setOnItemClickListener((p, v, pos, id) -> {
            if (pos >= 0 && pos < shown.size()) openApp(shown.get(pos));
        });
        drawerList.setOnItemLongClickListener((p, v, pos, id) -> {
            if (pos >= 0 && pos < shown.size()) showAppMenu(shown.get(pos));
            return true;
        });
        if (drawerFluid) {
            // Fluid Horizon: the list runs under the A to Z wave, which has room to swing out over it, and the search bar is at the bottom
            FrameLayout stack = new FrameLayout(this);
            drawerList.setPadding(0, 0, dp(40), dp(8));
            stack.addView(drawerList, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            wave = new WaveRail(this);
            wave.setColors(th.text, th.muted,
                    th.tok.fill, th.tok.onFill);
            wave.setListener(this::jumpTo);
            FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(dp(110), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END);
            wp.topMargin = dp(8);
            wp.bottomMargin = dp(8);
            stack.addView(wave, wp);
            drawerTiles = DayBackground.effective(this) == DaySky.THEME;
            searchBarView = fluidSearchBar();
            if (drawerTiles) col.addView(searchBarView, searchBarParams());   // the design of the themes has the search at the top
            col.addView(stack, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            if (!drawerTiles) col.addView(searchBarView, searchBarParams());
        } else {
            body.addView(drawerList, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

            rail = new LetterRail(this);
            rail.setColors(th.accent, th.muted);
            rail.setListener(this::jumpTo);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(dp(26), ViewGroup.LayoutParams.MATCH_PARENT);
            rp.topMargin = dp(8);
            rp.bottomMargin = dp(8);
            body.addView(rail, rp);
            col.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        }

        d.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(d, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(col);
        overlay = d;
        overlayKind = DRAWER;
        updateBars();
        lastLen = 0;
        introGen++;
        introUntil = SystemClock.uptimeMillis() + 700;
        applyDrawer(0f);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                boolean grew = s.length() > lastLen;
                lastLen = s.length();
                refreshDrawer();
                // Two letters at least, so a single letter never opens something by surprise.
                AppEntry one = s.toString().trim().length() >= 2 ? AppSearch.autoOpen(shown, s.toString(), cfg.autoOpen) : null;
                if (one != null && grew) openApp(one);
            }
        });
        search.setOnEditorActionListener((v, action, ev) -> {
            if (!shown.isEmpty()) openApp(shown.get(0));
            return true;
        });
        refreshDrawer();
        animateDrawer(true, null);
        if (cfg.keyboard && !guiding()) {   // the walkthrough keeps the keyboard down: it would cover the very place it is pointing at
            search.requestFocus();
            showKeyboardSoon(0);
        }
    }

    /** True when the list of all apps is dressed as the design of the themes has it: the search on top, a small tile before each name. */
    private boolean drawerTiles;

    private LinearLayout.LayoutParams searchBarParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(drawerTiles ? 56 : 52));
        lp.rightMargin = dp(drawerTiles ? 16 : 24);
        lp.leftMargin = drawerTiles ? -dp(8) : 0;
        lp.topMargin = dp(8);
        lp.bottomMargin = dp(10);
        return lp;
    }

    /** Fluid Horizon's search: a glass pill at the bottom, where the thumb is, with a magnifying glass and "Search apps...". */
    private View fluidSearchBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable glass = new GradientDrawable();
        glass.setCornerRadius(dp(999));
        glass.setColor(DaySky.alpha(th.tok.surface, 0.94f));
        glass.setStroke(Math.max(1, dp(1)), th.tok.line);
        bar.setBackground(glass);
        bar.setPadding(dp(18), 0, dp(18), 0);
        final int ink2 = th.muted;
        View icon = new View(this) {
            private final android.graphics.Paint pt = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(android.graphics.Canvas c) {
                float s = getWidth();
                pt.setStyle(android.graphics.Paint.Style.STROKE);
                pt.setStrokeWidth(s * 0.1f);
                pt.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                pt.setColor(ink2);
                c.drawCircle(s * 0.43f, s * 0.43f, s * 0.28f, pt);
                c.drawLine(s * 0.64f, s * 0.64f, s * 0.9f, s * 0.9f, pt);
            }
        };
        bar.addView(icon, new LinearLayout.LayoutParams(dp(20), dp(20)));
        search.setHint(drawerTiles ? "Search apps" : "Search apps...");
        search.setHintTextColor(ink2);
        search.setTextColor(th.text);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        search.setBackground(null);
        search.setPadding(dp(12), 0, 0, 0);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        bar.addView(search, ep);
        return bar;
    }

    /** Waits (in ms) before each try at showing the keyboard for the search field of the list of all apps. */
    private static final long[] KEYBOARD_TRIES = {60L, 200L, 450L, 900L};

    /**
     * Brings the keyboard up for the search field once the list is on screen. Some phones ignore the first request while the list is
     * still sliding in, so it is tried again a few times until the system accepts it (or the list is closed).
     */
    private void showKeyboardSoon(final int attempt) {
        if (attempt >= KEYBOARD_TRIES.length) return;
        ui.postDelayed(() -> {
            if (overlayKind != DRAWER || search == null || drawerClosing) return;
            boolean accepted = false;
            try {
                if (!search.hasFocus()) search.requestFocus();
                if (Build.VERSION.SDK_INT >= 30) {
                    WindowInsetsController wic = search.getWindowInsetsController();
                    if (wic != null) wic.show(WindowInsets.Type.ime());
                    WindowInsets ins = search.getRootWindowInsets();
                    accepted = ins != null && ins.isVisible(WindowInsets.Type.ime());
                }
                InputMethodManager m = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (m != null) accepted |= m.showSoftInput(search, InputMethodManager.SHOW_IMPLICIT);
            } catch (RuntimeException e) {
                CrashLog.note(this, "keyboard", e);
            }
            if (!accepted) showKeyboardSoon(attempt + 1);
        }, KEYBOARD_TRIES[attempt]);
    }

    private void refreshDrawer() {
        if (search == null || adapter == null) return;
        List<AppEntry> visible = new ArrayList<>();
        lockedKeys.clear();
        pausedKeys.clear();
        Set<String> keepOut = new LinkedHashSet<>();
        try {
            long t = System.currentTimeMillis();
            int open = Pro.open(this);
            for (LauncherConfig.Group g : cfg.groups) {
                if (LockRules.groupLocked(g, t, Store.zone(), now.lock)) lockedKeys.addAll(LockRules.heldApps(cfg, g, open));
            }
            if (LockRules.disciple(now.lock, open, t) != null) for (AppEntry e : apps) if (!phoneApp(e.pkg) && !getPackageName().equals(e.pkg)) lockedKeys.add(e.key);
            // A group set to hide its apps takes them out of the list and out of search while its lock holds.
            keepOut.addAll(LockRules.hiddenNow(cfg, open, t, Store.zone(), now.lock));
            if (drawerFluid) {
                for (AppEntry e : apps) if (cfg.ruleFor(e.key) != null && FocusRules.active(cfg, e.key, open)) pausedKeys.add(e.key);
            }
        } catch (RuntimeException ex) {
            CrashLog.note(this, "locked apps", ex);
        }
        for (AppEntry e : apps) if (!cfg.hidden.contains(e.key) && !keepOut.contains(e.key)) visible.add(e);
        String q = search.getText().toString();
        shown.clear();
        shown.addAll(AppSearch.filter(visible, q));
        adapter.notifyDataSetChanged();
        boolean letters = q.trim().isEmpty();
        boolean[] present = new boolean[27];
        for (AppEntry e : shown) present[LetterRail.indexOf(AppSearch.letter(e.label))] = true;
        if (rail != null) {
            rail.setVisibility(letters ? View.VISIBLE : View.INVISIBLE);
            rail.setPresent(present);
        }
        if (wave != null) {
            wave.setVisibility(letters ? View.VISIBLE : View.INVISIBLE);
            wave.setPresent(present);
        }
    }

    private void jumpTo(char letter) {
        int want = LetterRail.indexOf(letter);
        for (int i = 0; i < shown.size(); i++) {
            if (LetterRail.indexOf(AppSearch.letter(shown.get(i).label)) >= want) {
                drawerList.setSelectionFromTop(i, 0);
                return;
            }
        }
        if (!shown.isEmpty()) drawerList.setSelectionFromTop(shown.size() - 1, 0);
    }

    /** One line of the list of all apps: just the name. */
    private final class Row extends LinearLayout {
        final TextView label;
        /** The first letter of the app on a small tile, in the colours of the theme. */
        final TextView letter;
        /** The small tag after the name in Fluid Horizon: Dashboard, Locked or Paused. */
        final TextView tag;
        int introGen;

        Row(Context c) {
            super(c);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(dp(52));
            setPadding(dp(4), dp(6), dp(12), dp(6));
            setBackground(ripple());
            letter = text("", 15f, th.tok.onTab, false);
            letter.setGravity(Gravity.CENTER);
            letter.setTypeface(LookStore.words(th.design, true));
            letter.setVisibility(View.GONE);
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(dp(36), dp(36));
            ll.setMarginEnd(dp(16));
            addView(letter, ll);
            label = text("", Math.max(18, LauncherConfig.textSp(cfg.size) - 4), th.text, false);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tag = text("", 12f, th.text, false);
            tag.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            tag.setPadding(dp(10), dp(4), dp(10), dp(4));
            tag.setVisibility(View.GONE);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tp.leftMargin = dp(10);
            addView(tag, tp);
        }

        /** Fluid Horizon: the name at 19sp, and a tag after it when the app is the dashboard, locked or paused. */
        void fluid(AppEntry e, boolean locked, boolean paused, boolean own) {
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, drawerTiles ? Math.max(15, LauncherConfig.textSp(cfg.size) - 6) : 19);
            label.setTypeface(drawerTiles ? LookStore.words(th.design, false) : Typeface.create("sans-serif-medium", Typeface.NORMAL));
            letter.setVisibility(drawerTiles ? View.VISIBLE : View.GONE);
            if (drawerTiles) {
                String n = e.shown().trim();
                letter.setText(n.isEmpty() ? "" : n.substring(0, n.offsetByCodePoints(0, 1)).toUpperCase(Lang.locale()));
                GradientDrawable tile = new GradientDrawable();
                tile.setCornerRadius(dp(th.design == Looks.CLEAN ? 18 : 12));
                tile.setColor(th.tok.tab);
                letter.setBackground(tile);
            }
            label.setText(e.shown());
            label.setTextColor(th.text);
            String word = own ? "Dashboard" : (locked ? "Locked" : (paused ? "Paused" : null));
            if (word == null) {
                tag.setVisibility(View.GONE);
            } else {
                int acc = th.accent;
                int ink = own ? acc : (locked ? th.tok.red : th.muted);
                tag.setText(Lang.tr(word));
                tag.setTextColor(ink);
                GradientDrawable pill = new GradientDrawable();
                pill.setCornerRadius(dp(999));
                pill.setColor((ink & 0x00FFFFFF) | 0x26000000);
                tag.setBackground(pill);
                tag.setVisibility(View.VISIBLE);
            }
            label.setAlpha(locked || paused ? 0.55f : 1f);
        }
    }

    private final class DrawerAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return shown.size();
        }

        @Override
        public Object getItem(int i) {
            return shown.get(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int i, View convert, ViewGroup parent) {
            Row r = convert instanceof Row ? (Row) convert : new Row(LauncherActivity.this);
            AppEntry e = shown.get(i);
            boolean locked = lockedKeys.contains(e.key);
            if (drawerFluid) {
                r.fluid(e, locked, pausedKeys.contains(e.key), getPackageName().equals(e.pkg));
            } else {
                r.tag.setVisibility(View.GONE);
                r.label.setText(locked ? e.shown() + "  ·  " + Lang.tr("locked") : e.shown());
                r.label.setAlpha(locked ? 0.5f : 1f);
            }
            if (r.introGen != introGen) {
                r.introGen = introGen;
                r.animate().cancel();
                if (SystemClock.uptimeMillis() < introUntil && i < 14) {
                    // The first rows rise into place one after another as the list opens.
                    r.setAlpha(0f);
                    r.setTranslationY(dp(26));
                    r.animate().alpha(1f).translationY(0f).setStartDelay(50L + i * 26L).setDuration(280)
                            .setInterpolator(new DecelerateInterpolator(1.6f)).start();
                } else {
                    r.setAlpha(1f);
                    r.setTranslationY(0f);
                }
            }
            return r;
        }
    }

    // ------------------------------------------------------------------ the list's motion and glass

    private boolean canBlur() {
        if (Build.VERSION.SDK_INT < 31) return false;
        try {
            WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            return wm != null && wm.isCrossWindowBlurEnabled();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** p = 0: the home screen as it is. p = 1: the list fully open, with the day pushed back, dimmed and blurred behind it. */
    private void applyDrawer(float p) {
        drawerP = p;
        if (overlay != null && overlayKind == DRAWER) {
            overlay.setAlpha(p);
            if (drawerCol != null) drawerCol.setTranslationY((1f - p) * dp(44));
        }
        float scale = 1f - 0.06f * p;
        if (posterView != null) {
            posterView.setScaleX(1f + 0.03f * p);   // a little nearer, so its edges never show beside the list
            posterView.setScaleY(1f + 0.03f * p);
            posterView.setAlpha(1f - 0.85f * p);
        }
        if (home != null) {
            home.setScaleX(scale);
            home.setScaleY(scale);
            home.setAlpha(1f - p);
        }
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                getWindow().setBackgroundBlurRadius(drawerBlur ? Math.round(dp(BLUR_DP) * p) : 0);
            } catch (RuntimeException ignored) {
                // this phone does not blur: the dimming alone does the job
            }
        }
    }

    private void animateDrawer(boolean open, final Runnable end) {
        if (drawerAnim != null) drawerAnim.cancel();
        ValueAnimator va = ValueAnimator.ofFloat(drawerP, open ? 1f : 0f);
        va.setDuration(open ? 320 : 210);
        va.setInterpolator(open ? new DecelerateInterpolator(1.8f) : new AccelerateInterpolator(1.3f));
        va.addUpdateListener(an -> applyDrawer((Float) an.getAnimatedValue()));
        final boolean[] cancelled = {false};
        va.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationCancel(Animator an) {
                cancelled[0] = true;
            }

            @Override
            public void onAnimationEnd(Animator an) {
                if (!cancelled[0] && end != null) end.run();
            }
        });
        drawerAnim = va;
        va.start();
    }

    /** Closes the list of all apps the way it opened, in reverse. */
    private void dismissDrawer() {
        if (overlayKind != DRAWER) {
            closeOverlay();
            return;
        }
        if (drawerClosing) return;
        drawerClosing = true;
        hideKeyboard();
        animateDrawer(false, this::closeOverlay);
    }

    private void hideKeyboard() {
        try {
            InputMethodManager m = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (m != null && search != null) m.hideSoftInputFromWindow(search.getWindowToken(), 0);
        } catch (RuntimeException ignored) {
            // the keyboard closes with the screen anyway
        }
    }

    // ------------------------------------------------------------------ overlays

    private void closeOverlay() {
        if (drawerAnim != null) {
            drawerAnim.cancel();
            drawerAnim = null;
        }
        if (pauseScreen != null) {
            pauseScreen.release();
            pauseScreen = null;
        }
        if (lockScreen != null) {
            lockScreen.release();
            lockScreen = null;
        }
        hideKeyboard();
        if (overlay != null) root.removeView(overlay);
        overlay = null;
        overlayKind = NONE;
        drawerClosing = false;
        drawerCol = null;
        applyDrawer(0f);
        updateBars();
        search = null;
        drawerList = null;
        rail = null;
        wave = null;
        searchBarView = null;
        drawerFluid = false;
        adapter = null;
    }

    private void showPause(final AppEntry app, final FocusRules.Decision dec) {
        final Now at = now;
        String msg;
        if (dec.type == FocusRules.LIMIT) {
            msg = "You have used it for " + Routine.formatDuration(Math.max(1, dec.usedMin)) + " today.\nYour limit is "
                    + Routine.formatDuration(dec.limitMin) + ".";
        } else if (dec.type == FocusRules.STRICT) {
            msg = at.title.isEmpty() ? "This is a focus time." : "Right now: " + at.title + ".\nThis is a focus time.";
        } else if (!at.title.isEmpty()) {
            msg = "Right now: " + at.title + ".\nIs this the best use of the next few minutes?";
        } else {
            msg = "Take a breath.\nIs this what you meant to open?";
        }
        PauseScreen ps = new PauseScreen(this, th, app, msg, at.title, dec, new PauseScreen.Exit() {
            @Override
            public void goBack() {
                logLaunch(app, at, true);
                closeOverlay();
            }

            @Override
            public void open() {
                logLaunch(app, at, false);
                closeOverlay();
                GuardService.passed(app.pkg);   // the strong lock (if on) must not stop an app the person was just let into
                launchNow(app);
            }
        });
        View v = ps.view();
        root.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay = v;
        pauseScreen = ps;
        overlayKind = PAUSE;
        updateBars();
        ps.start();
    }

    private void showLock(final AppEntry app, final LockRules.Hit hit) {
        final Now at = now;
        boolean h24 = false;
        try {
            h24 = Store.load(this).fmt24;
        } catch (RuntimeException ignored) {
            // the 12-hour clock is the fallback
        }
        LockScreen ls = new LockScreen(this, th, app, hit, h24, new LockScreen.Exit() {
            @Override
            public void goBack() {
                logLaunch(app, at, true);
                closeOverlay();
            }

            @Override
            public void open() {
                logLaunch(app, at, false);
                closeOverlay();
                GuardService.passed(app.pkg);   // the strong lock (if on) must not stop an app the person was just let into
                launchNow(app);
            }
        });
        View v = ls.view();
        root.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay = v;
        lockScreen = ls;
        overlayKind = LOCK;
        updateBars();
        ls.start();
    }

    private void logLaunch(AppEntry app, Now at, boolean wentBack) {
        try {
            String day = at.day.isEmpty() ? java.time.LocalDate.now(Store.zone()).toString() : at.day;
            Store.history(this).append(Ev.launch(System.currentTimeMillis(), day, at.src, app.pkg, app.label, wentBack));
        } catch (RuntimeException e) {
            CrashLog.note(this, "log launch", e);
        }
    }

    // ------------------------------------------------------------------ the press-and-hold menu

    /**
     * True for an app in the main profile that Android can remove: one the person installed, or a phone app that has had updates
     * (Android then takes the updates off). A phone app with no updates can only be turned off, in App info; work apps are not offered.
     */
    private boolean canUninstall(AppEntry e) {
        if (getPackageName().equals(e.pkg) || AppKey.user(e.key) != 0) return false;
        try {
            android.content.pm.ApplicationInfo ai = getPackageManager().getApplicationInfo(e.pkg, 0);
            boolean system = (ai.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean updated = (ai.flags & android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            return !system || updated;
        } catch (android.content.pm.PackageManager.NameNotFoundException | RuntimeException ex) {
            return false;
        }
    }

    /** True for a phone app with updates: "Uninstall" then removes the updates and leaves the app that came with the phone. */
    private boolean removesUpdatesOnly(AppEntry e) {
        try {
            return (getPackageManager().getApplicationInfo(e.pkg, 0).flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0;
        } catch (android.content.pm.PackageManager.NameNotFoundException | RuntimeException ex) {
            return false;
        }
    }

    private void showAppMenu(final AppEntry e) {
        final List<String> labels = new ArrayList<>();
        final List<Runnable> acts = new ArrayList<>();
        if (getPackageName().equals(e.pkg)) {
            // This app opens the dashboard, so a pause or a lock would make no sense for it.
            labels.add("Open the dashboard");
            acts.add(this::openDashboard);
        } else {
            LauncherConfig.Rule r = cfg.ruleFor(e.key);
            labels.add(r == null ? "Add a pause" : "Change the pause");
            acts.add(() -> FocusDialog.show(this, th.dialog(), cfg, e, Pro.open(this), null));
        }
        labels.add("Hide from the list");
        acts.add(() -> {
            cfg.hidden.add(e.key);
            LauncherStore.save(this, cfg);
            if (overlayKind == DRAWER) refreshDrawer();
            Lang.toast(this, "Hidden. You can show it again in the home screen settings.", Toast.LENGTH_LONG).show();
        });
        labels.add("App info");
        acts.add(() -> {
            if (!source.details(this, e.key)) {
                Lang.toast(this, "Could not open the app info.", Toast.LENGTH_SHORT).show();
            }
        });
        if (canUninstall(e)) {
            labels.add(removesUpdatesOnly(e) ? "Uninstall updates" : "Uninstall");
            acts.add(() -> {
                try {
                    startActivity(new Intent(Intent.ACTION_DELETE, android.net.Uri.parse("package:" + e.pkg)));
                } catch (RuntimeException ex) {
                    Lang.toast(this, "Could not open the uninstall screen.", Toast.LENGTH_SHORT).show();
                }
            });
        }
        menu = new DBuilder(this, th.dialog())
                .setTitle(e.shown())
                .setItems(labels.toArray(new String[0]), (dlg, which) -> {
                    try {
                        acts.get(which).run();
                    } catch (RuntimeException ex) {
                        CrashLog.note(this, "home screen menu", ex);
                    }
                })
                .show();
    }

    // ------------------------------------------------------------------ if something goes wrong

    /** A plain screen with a way out, so a problem here can never leave the phone without a working home screen. */
    private void showFallback() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setBackgroundColor(0xFF141418);
        col.setPadding(dp(32), dp(32), dp(32), dp(32));
        TextView t = new TextView(this);
        t.setText("The home screen could not start.\nYour apps are fine. Try again, or pick another home app.");
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(17);
        t.setGravity(Gravity.CENTER);
        col.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addFallbackButton(col, "Try again", v -> recreate());
        addFallbackButton(col, "Change home app", v -> HomeRole.openChooser(this));
        addFallbackButton(col, "Open Dinacharya", v -> openDashboard());
        setContentView(col);
    }

    private void addFallbackButton(LinearLayout col, String label, View.OnClickListener l) {
        android.widget.Button b = new android.widget.Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(12);
        col.addView(b, p);
    }
}
