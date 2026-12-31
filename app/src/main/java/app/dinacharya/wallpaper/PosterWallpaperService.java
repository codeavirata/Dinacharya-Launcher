package app.dinacharya.wallpaper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

/**
 * The Dinacharya Minimalist Launcher live wallpaper, which comes with the home screen. It redraws the poster at the start of every minute
 * while the screen is visible, so the date rolls over at midnight, the old day scrolls away towards the next wake-up
 * time, and the highlighted slot moves on by itself.
 *
 * Nothing in here may throw: when a wallpaper service keeps failing, Android gives up on it and puts the phone's own wallpaper back.
 * Every callback is therefore wrapped, a failure is written to the problem log and the frame is skipped, and the upkeep that keeps the
 * alarms set runs a moment after the wallpaper is up, not while it starts.
 */
public class PosterWallpaperService extends WallpaperService {

    /** The wallpapers that are up now, to be told when the home screen is seen. Used on the main thread only. */
    private static final java.util.ArrayList<PosterEngine> UP = new java.util.ArrayList<>();

    /** The home screen has the person's attention, which it never has under a lock screen: the phone is unlocked, whatever else says so later. */
    static void homeSeen() {
        for (PosterEngine e : new java.util.ArrayList<>(UP)) e.safe("home seen", e::unlocked);
    }

    @Override
    public Engine onCreateEngine() {
        return new PosterEngine();
    }

    private final class PosterEngine extends Engine
            implements SharedPreferences.OnSharedPreferenceChangeListener {

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final PosterRenderer renderer = new PosterRenderer();
        private boolean visible;
        private boolean receiverOn;
        /**
         * The phone was unlocked and has not gone to sleep since. Kept until then, because for a moment after unlocking some phones still answer
         * that they are locked.
         */
        private boolean unlocked;
        /** What was drawn last is the lock screen, without the clock of the poster. */
        private boolean drawnLocked;
        /** How often the wallpaper looks whether the lock screen is gone, while it is showing. */
        private static final long LOCK_LOOK_MS = 300L;

        /**
         * While the lock screen is showing: looks a few times a second whether it is gone. Not every phone says so in time, and the home screen
         * must not stay without its clock. It ends with the lock screen, or when the screen goes dark.
         */
        private final Runnable lockLook = new Runnable() {
            @Override
            public void run() {
                safe("lock look", () -> {
                    if (!visible || !drawnLocked) return;
                    if (lockTop(Store.load(PosterWallpaperService.this)) <= 0f) redraw();
                    else handler.postDelayed(this, LOCK_LOOK_MS);
                });
            }
        };

        private void redraw() {
            drawFrame();
            refreshScreen();
            scheduleNext();
        }

        /** The phone is unlocked (or about to be): the home screen, with its clock, from now until the screen goes off. */
        private void unlocked() {
            unlocked = true;
            if (drawnLocked) redraw();
        }
        private int width;
        private int height;
        /** The screens this engine draws for when it is the real wallpaper (0 in a preview). */
        private int screens;
        /** The sleep-time day report: drawn instead of the poster while the Sleep slot runs (see {@link SleepScreen}). */
        private final SleepArt sleepArt = new SleepArt();
        /** The sleep screen now showing, or null when the poster is. Decided once a minute, and when a setting changes. */
        private SleepScreen.Window sleep;
        /** Simple mode draws a calm picture with the time and date instead of the poster. */
        private final CalmPainter calm = new CalmPainter();
        /** The stars of the sleep screen twinkle about four times a second: slow enough to save battery, fast enough to look alive. */
        private static final long SLEEP_FRAME_MS = 250L;
        private boolean sleepAnimates;
        /** After the sleep screen ran out of memory, the poster is drawn until this time. */
        private long sleepOffUntil;

        private final Runnable tick = new Runnable() {
            @Override
            public void run() {
                safe("tick", () -> {
                    drawFrame();
                    refreshScreen();
                    scheduleNext();
                });
            }
        };

        /** The twinkling of the sleep screen's stars: a frame about four times a second, only while it is showing. */
        private final Runnable anim = new Runnable() {
            @Override
            public void run() {
                safe("sleep frame", () -> {
                    if (!visible || sleep == null || !sleepAnimates || System.currentTimeMillis() >= sleep.endMs) return;
                    drawSleepOnly();
                    if (sleep != null) handler.postDelayed(this, SLEEP_FRAME_MS);
                });
            }
        };

        private final BroadcastReceiver clockChanged = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                safe("clock", () -> {
                    String what = intent == null ? null : intent.getAction();
                    if (Intent.ACTION_USER_PRESENT.equals(what)) unlocked = true;
                    if (Intent.ACTION_SCREEN_OFF.equals(what)) {
                        unlocked = false;
                        if (!visible) return;   // drawn when the screen comes back
                    }
                    redraw();
                });
            }
        };

        /** Runs one step so that a failure in it is written down and skipped instead of closing the wallpaper. */
        private void safe(String what, Runnable step) {
            try {
                step.run();
            } catch (RuntimeException | LinkageError | OutOfMemoryError e) {
                CrashLog.note(PosterWallpaperService.this, "wallpaper " + what, e);
            }
        }

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            safe("start", () -> {
                if (!isPreview()) UP.add(this);
                setTouchEventsEnabled(false);
                Store.prefs(PosterWallpaperService.this).registerOnSharedPreferenceChangeListener(this);
                IntentFilter f = new IntentFilter();
                f.addAction(Intent.ACTION_TIME_CHANGED);
                f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
                f.addAction(Intent.ACTION_DATE_CHANGED);
                f.addAction(Intent.ACTION_SCREEN_OFF);
                f.addAction(Intent.ACTION_SCREEN_ON);
                f.addAction(Intent.ACTION_USER_PRESENT);   // unlocked: the poster of the home screen, with its own clock
                if (Build.VERSION.SDK_INT >= 33) {
                    registerReceiver(clockChanged, f, Context.RECEIVER_NOT_EXPORTED);
                } else {
                    registerReceiver(clockChanged, f);
                }
                receiverOn = true;
            });
            safe("screens", () -> {
                if (!isPreview()) {
                    screens = currentScreens();
                    WallpaperSetup.engineScreens(PosterWallpaperService.this, 0, screens);
                }
            });
            // Keeps the alarms and the end-of-day report set, even if the app is never opened. A moment after the wallpaper is up,
            // so a slow or failing step can never stop the wallpaper itself from starting.
            if (!isPreview()) {
                handler.postDelayed(() -> safe("upkeep", () -> Keeper.ensure(PosterWallpaperService.this, "wallpaper")), 1500L);
            }
        }

        /**
         * The screens the other wallpapers that are up draw for. When Android starts the wallpaper again, the new one can be up before the old
         * one is told to stop; the old one must not take the note away that the new one is there.
         */
        private int othersScreens() {
            int all = 0;
            for (PosterEngine e : UP) if (e != this) all |= e.screens;
            return all;
        }

        /** The home screen, the lock screen or both (older phones cannot say, so the home screen is assumed). */
        private int currentScreens() {
            int f = 0;
            if (Build.VERSION.SDK_INT >= 34) {
                try {
                    f = getWallpaperFlags();
                } catch (RuntimeException ignored) {
                    f = 0;
                }
            }
            f &= WallpaperSetup.HOME | WallpaperSetup.LOCK;
            return f == 0 ? WallpaperSetup.HOME : f;
        }

        /** Android tells a wallpaper that the lock screen is going away, or that the phone goes to sleep, a moment before it does. */
        @Override
        public android.os.Bundle onCommand(String action, int x, int y, int z, android.os.Bundle extras, boolean resultRequested) {
            safe("command", () -> {
                if ("android.wallpaper.keyguardgoingaway".equals(action)) {
                    unlocked();
                } else if ("android.wallpaper.goingtosleep".equals(action)) unlocked = false;
            });
            return super.onCommand(action, x, y, z, extras, resultRequested);
        }

        /** Where the day begins now (see {@link PosterRenderer#lockTop}): under the clock of the phone while it is locked, 0 on the home screen. */
        private float lockTop(Routine r) {
            if (r.lockPct <= 0 || isPreview()) return 0f;
            int f = 0;
            if (Build.VERSION.SDK_INT >= 34) {
                try {
                    f = getWallpaperFlags() & (WallpaperSetup.HOME | WallpaperSetup.LOCK);
                } catch (RuntimeException ignored) {
                    f = 0;
                }
            }
            if (f == WallpaperSetup.HOME) return 0f;   // the lock screen has a wallpaper of its own
            if (unlocked) return 0f;
            android.app.KeyguardManager k = (android.app.KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (k == null || !k.isKeyguardLocked()) return 0f;
            return r.lockPct / 100f;
        }

        @Override
        public void onWallpaperFlagsChanged(int which) {
            super.onWallpaperFlagsChanged(which);
            safe("screens changed", () -> {
                if (isPreview()) return;
                int now = currentScreens();
                WallpaperSetup.engineScreens(PosterWallpaperService.this, screens, now | othersScreens());
                screens = now;
            });
        }

        @Override
        public void onDestroy() {
            UP.remove(this);
            safe("stop", () -> {
                if (screens != 0) {
                    WallpaperSetup.engineScreens(PosterWallpaperService.this, screens, othersScreens());
                    screens = 0;
                }
                handler.removeCallbacksAndMessages(null);
                sleepArt.release();
                calm.release();
                Store.prefs(PosterWallpaperService.this).unregisterOnSharedPreferenceChangeListener(this);
                if (receiverOn) {
                    receiverOn = false;
                    unregisterReceiver(clockChanged);
                }
            });
            super.onDestroy();
        }

        @Override
        public void onVisibilityChanged(boolean isVisible) {
            visible = isVisible;
            safe("visibility", () -> {
                if (isVisible) {
                    drawFrame();
                    refreshScreen();
                    scheduleNext();
                } else {
                    handler.removeCallbacks(tick);
                    handler.removeCallbacks(anim);
                    handler.removeCallbacks(lockLook);
                    sleepArt.release();   // its pictures are rebuilt in a moment when the screen comes back
                    calm.release();
                }
            });
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            width = w;
            height = h;
            safe("surface", this::drawFrame);
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            visible = false;
            handler.removeCallbacks(tick);
            handler.removeCallbacks(anim);
            handler.removeCallbacks(lockLook);
            sleepArt.release();
            super.onSurfaceDestroyed(holder);
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
            safe("settings changed", () -> {
                drawFrame();
                refreshScreen();
                scheduleNext();   // a changed to-do list may now need its pages to move
            });
        }

        /** Reads today's screen time in the background, then redraws. Does nothing if the user turned it off. */
        private void refreshScreen() {
            if (!visible) return;
            if (!isPreview()) SkyStore.sync(PosterWallpaperService.this);   // the forecast, when it is due (the place is only read on a screen of the app)
            if (Modes.quietHome(PosterWallpaperService.this)) return;   // the minimalist home has no screen time, slot use or sleep report to read
            if (Store.load(PosterWallpaperService.this).showScreen) {
                ScreenTime.refresh(PosterWallpaperService.this, () -> safe("screen time", this::drawFrame));
            }
            // phone use in the slots (only when the person turned it on; it does nothing otherwise)
            SlotUseCache.refresh(PosterWallpaperService.this, () -> safe("slot use", this::drawFrame));
            // the day's figures for the sleep screen (nothing is read unless it is showing)
            if (sleep != null) SleepScreen.refresh(PosterWallpaperService.this, sleep.day, () -> safe("sleep report", this::drawFrame));
        }

        private void scheduleNext() {
            handler.removeCallbacks(tick);
            handler.removeCallbacks(anim);
            if (!visible) return;
            long now = System.currentTimeMillis();
            long delay = 60000L - (now % 60000L) + 150L;
            // A to-do list longer than its room moves on to its next page every few seconds, but only while the screen is showing.
            if (renderer.scrolling() && sleep == null && !Modes.quietHome(PosterWallpaperService.this)) delay = Math.min(delay, Todos.PAGE_MS - (now % Todos.PAGE_MS) + 40L);
            handler.postDelayed(tick, delay);
            // the sleep screen's stars twinkle between the minutes
            if (sleep != null && sleepAnimates) handler.postDelayed(anim, SLEEP_FRAME_MS);
        }

        /** Draws the sleep screen on a canvas. False when it cannot (no memory for it): the poster is drawn instead for a while. */
        private boolean drawSleep(Canvas canvas, long now) {
            SleepScreen.Window w = sleep;
            if (w == null) return false;
            try {
                sleepArt.draw(canvas, width, height, w, SleepScreen.data(w.day), Store.zone(), now, sleepAnimates);
                return true;
            } catch (OutOfMemoryError e) {
                sleepArt.release();
                sleep = null;
                sleepOffUntil = now + 10 * 60000L;
                CrashLog.note(PosterWallpaperService.this, "sleep screen", e);
                return false;
            }
        }

        /** One frame of the sleep screen alone (the stars moving), without deciding again which screen is showing. */
        private void drawSleepOnly() {
            if (width <= 0 || height <= 0 || sleep == null) return;
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas != null) drawSleep(canvas, System.currentTimeMillis());
            } catch (RuntimeException e) {
                if (!(e instanceof IllegalArgumentException) && !(e instanceof IllegalStateException)) {
                    CrashLog.note(PosterWallpaperService.this, "sleep frame", e);
                }
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas);
                    } catch (RuntimeException ignored) {
                        // Surface already gone.
                    }
                }
            }
        }

        private void drawFrame() {
            if (width <= 0 || height <= 0) return;
            long clock = System.currentTimeMillis();
            // Which screen: the day report while the Sleep slot runs (when it is chosen), the poster otherwise.
            final boolean simple = Modes.quietHome(PosterWallpaperService.this);   // Simple, or a day off: a calm picture, never the poster or the sleep screen
            sleep = simple || clock < sleepOffUntil ? null : SleepScreen.now(PosterWallpaperService.this, clock);
            sleepAnimates = sleep != null && SleepScreen.animates(PosterWallpaperService.this);
            if (sleep == null) sleepArt.release();
            final float lock = lockTop(Store.load(PosterWallpaperService.this));
            sleepArt.lockTop = lock;
            drawnLocked = lock > 0f;
            handler.removeCallbacks(lockLook);
            if (drawnLocked && visible) handler.postDelayed(lockLook, LOCK_LOOK_MS);
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                // The surface is not cleared between frames: start every frame from plain black, so nothing of the last one (another minute,
                // another theme, another look) can ever show through, whatever a look draws on top.
                if (canvas != null) canvas.drawColor(0xFF000000);
                if (canvas != null && simple) {
                    calm.live = true;
                    calm.draw(canvas, width, height, PosterWallpaperService.this, System.currentTimeMillis(), lock <= 0f);
                } else if (canvas != null && !drawSleep(canvas, clock)) {
                    Routine r = Store.load(PosterWallpaperService.this);
                    long now = System.currentTimeMillis();
                    DayBackground.dress(PosterWallpaperService.this, renderer);
                    renderer.lockTop = lock;
                    renderer.drawLive(canvas, width, height, r, Store.overrides(PosterWallpaperService.this, r), now,
                            Store.zone(), LookStore.dark(PosterWallpaperService.this), r.showScreen ? ScreenTime.last : null,
                            Store.posterExtras(PosterWallpaperService.this, r));
                }
            } catch (RuntimeException | OutOfMemoryError e) {
                // The surface can disappear between the check and the draw; the next frame recovers. Anything else is written down.
                if (!(e instanceof IllegalArgumentException) && !(e instanceof IllegalStateException)) {
                    CrashLog.note(PosterWallpaperService.this, "wallpaper draw", e);
                }
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas);
                    } catch (RuntimeException ignored) {
                        // Surface already gone.
                    }
                }
            }
        }
    }
}
