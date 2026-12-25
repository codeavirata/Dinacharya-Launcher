package app.dinacharya.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * The day poster as a view. In the setup screen it is a small rounded preview; as the home screen's background
 * ({@link #setFullScreen}) it fills the screen. It redraws every minute, but only while its window is showing.
 */
final class PosterView extends View {
    private final PosterRenderer renderer = new PosterRenderer();
    private final CalmPainter calm = new CalmPainter();
    private final Path clip = new Path();
    private final RectF bounds = new RectF();
    private final Runnable minuteTick = new Runnable() {
        @Override
        public void run() {
            invalidate();
            refreshScreen();
            scheduleNext();
        }
    };

    private final Runnable pageTick = new Runnable() {
        @Override
        public void run() {
            if (getWindowVisibility() == VISIBLE && getVisibility() == VISIBLE) invalidate();
        }
    };

    /** The routine being edited on screen; when set, the preview draws it instead of the saved one. */
    private Routine source;
    private boolean failedOnce;
    private boolean full;

    PosterView(Context context) {
        super(context);
    }

    /** Fills the whole view, square-cornered: the poster is the home screen's background. */
    void setFullScreen(boolean on) {
        full = on;
        invalidate();
    }

    /** Draws the lock screen, with a stand-in for the clock of the phone (the small picture in the settings). */
    private boolean lockPicture;

    void setLockPicture(boolean on) {
        lockPicture = on;
        invalidate();
    }

    private void phoneClock(Canvas c, int w, int h, long now, Routine r) {
        android.graphics.Paint t = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        t.setColor(0xFFFFFFFF);
        t.setTextAlign(android.graphics.Paint.Align.CENTER);
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(now);
        String time = Routine.formatTime(cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE), r.fmt24);
        int sp = time.indexOf(' ');
        t.setTextSize(w * 0.2f);
        c.drawText(sp > 0 ? time.substring(0, sp) : time, w / 2f, h * 0.185f, t);
        t.setTextSize(w * 0.045f);
        c.drawText(new java.text.SimpleDateFormat("EEE, d MMMM", Lang.locale()).format(cal.getTime()), w / 2f, h * 0.22f, t);
    }

    /** Leaves room under the day for a button that stands there (0 for none), in the poster's units: the screen is {@link DaySky#W} wide. */
    void setFootRoom(float units) {
        if (renderer.footRoom == units) return;
        renderer.footRoom = units;
        invalidate();
    }

    /** Where the slot going on is drawn as a card, in pixels of this view, or null when there is none to point at. */
    RectF activeSlotRect() {
        return sleeping() ? null : renderer.activeSlotRect();
    }

    /** Whether the poster is drawn in its night colours right now (so the status bar icons can match). */
    /** Whether the navigation bar stands on something dark under a light sky: the land of Sunrise and Summit, and Scenic's pines and lake after dark. */
    boolean nightLand() {
        try {
            if (quiet()) return calmLight(0.965f, 1f);
            if (lookDesign >= 0 || sleeping()) return false;
            int look = DayBackground.effective(getContext());
            return look == DaySky.THEME ? Looks.sun(LookStore.design(getContext())) : look == DaySky.SCENIC && nightSky();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Whether a band of the calm wallpaper is dark, so that what stands on it is white. */
    private boolean calmLight(float from, float to) {
        long now = System.currentTimeMillis();
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return CalmStore.lightNow(getContext(), now);
        calm.live = true;
        return calm.light(getContext(), w, h, now, 0, h * from, w, h * to);
    }

    /** Day sky and Scenic after dark: a night sky behind the status bar, whatever the panel below it is. */
    boolean nightSky() {
        try {
            if (quiet() || lookDesign >= 0 || sleeping()) return false;
            int look = DayBackground.effective(getContext());
            if (look == DaySky.SIMPLE || look == DaySky.THEME || DaySky.isFluid(look)) return false;
            SkyNow n = SkyStore.now(getContext(), System.currentTimeMillis());
            return n != null && n.night > 0.5f;
        } catch (RuntimeException e) {
            return false;
        }
    }

    boolean isNight() {
        if (quiet()) return calmLight(0f, 0.045f);   // dark at the top, so the icons there are light
        try {
            if (lookDesign >= 0) return lookDark;
            if (sleeping()) return true;
            int look = DayBackground.effective(getContext());
            if (look == DaySky.THEME) return LookStore.dark(getContext());
            // Day sky and Scenic keep their light sky at the top in the night setting too: the panel below it is what turns dark (Fluid Horizon turns dark whole)
            if (look != DaySky.SIMPLE && !DaySky.isFluid(look)) return false;
            return LookStore.dark(getContext());
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Draws the day in this theme whatever is chosen (for the theme picker); a design of -1 goes back to the one in use. */
    void setLook(int design, boolean dark) {
        lookDesign = design;
        lookDark = dark;
        invalidate();
    }

    private int lookDesign = -1;
    private boolean lookDark;

    // ------------------------------------------------------------------ the sleep screen

    private final SleepArt sleepArt = new SleepArt();
    private SleepScreen.Window sleep;
    private long sleepMinute = -1, sleepOffUntil;

    /** Whether the home screen shows the sleep screen now: only as the background of the home screen itself, never in a preview. */
    boolean sleeping() {
        if (!full || source != null || lookDesign >= 0 || quiet()) return false;
        long now = System.currentTimeMillis();
        if (now < sleepOffUntil) return false;
        if (sleepMinute != now / 60000L) {
            sleepMinute = now / 60000L;
            try {
                sleep = SleepScreen.now(getContext(), now);
            } catch (RuntimeException e) {
                CrashLog.note(getContext(), "sleep screen", e);
                sleep = null;
            }
            if (sleep == null) sleepArt.release();
        }
        return sleep != null;
    }

    /** Asks again which screen it is: a setting, the bedtime or an answer may have changed since the last minute. */
    void recheck() {
        sleepMinute = -1;
        invalidate();
    }

    private boolean drawSleep(Canvas canvas, int w, int h, long now, boolean shown) {
        if (!sleeping()) return false;
        if (!shown) return true;   // only asked where the card of the slot is: there is none
        try {
            sleepArt.draw(canvas, w, h, sleep, SleepScreen.data(sleep.day), Store.zone(), now, false);
            SleepScreen.refresh(getContext(), sleep.day, this::invalidate);
            return true;
        } catch (OutOfMemoryError e) {
            sleepArt.release();
            sleepOffUntil = now + 10 * 60000L;
            CrashLog.note(getContext(), "sleep screen", e);
            return false;
        }
    }

    void setSource(Routine r) {
        source = r;
        invalidate();
    }

    /** Whether the minimalist home is what the home screen shows now (a routine being edited is always drawn as itself). */
    private boolean quiet() {
        return source == null && lookDesign < 0 && Modes.quietHome(getContext());
    }

    private Routine routine() {
        return source != null ? source : Store.load(getContext());
    }

    /** Reads today's screen time in the background, then redraws the preview. */
    void refreshScreen() {
        if (routine().showScreen) {
            ScreenTime.refresh(getContext(), () -> invalidate());
        }
        SlotUseCache.refresh(getContext(), () -> invalidate());   // phone use in the slots, if the person turned it on
    }

    private void scheduleNext() {
        removeCallbacks(minuteTick);
        long now = System.currentTimeMillis();
        postDelayed(minuteTick, 60000L - (now % 60000L) + 150L);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getWindowVisibility() == VISIBLE && getVisibility() == VISIBLE) scheduleNext();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        syncTicking();
    }

    @Override
    protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (changed == this) syncTicking();
    }

    /** Redraws every minute only while the poster can actually be seen. */
    private void syncTicking() {
        if (getWindowVisibility() == VISIBLE && getVisibility() == VISIBLE) {
            invalidate();
            refreshScreen();
            scheduleNext();
        } else {
            removeCallbacks(minuteTick);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(minuteTick);
        removeCallbacks(pageTick);
        sleepArt.release();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        canvas.save();
        if (!full) {
            float r = w * 0.07f;
            bounds.set(0, 0, w, h);
            clip.reset();
            clip.addRoundRect(bounds, r, r, Path.Direction.CW);
            canvas.clipPath(clip);
        }
        paint(canvas, w, h, true);
        canvas.restore();
    }

    /** Draws the poster at the size given (a drawing problem is noted once and shows a plain card instead); {@code shown} is false for a drawing that nobody sees. */
    private void paint(Canvas canvas, int w, int h, boolean shown) {
        try {
            long now = System.currentTimeMillis();
            if (quiet()) {   // Simple, or a day off: the calm picture with the time and date, as the live wallpaper draws it
                calm.live = true;
                calm.draw(canvas, w, h, getContext(), now, !lockPicture);
                if (lockPicture) phoneClock(canvas, w, h, now, routine());
                return;
            }
            if (drawSleep(canvas, w, h, now, shown)) return;   // from bedtime until the wake-up: how the day went, as the live wallpaper shows it
            Routine routine = routine();
            renderer.barShare = Insets.barShare(getContext());
            if (lookDesign >= 0) renderer.setLook(lookDesign, lookDark, LookStore.head(lookDesign));
            else DayBackground.dress(getContext(), renderer);
            renderer.lockTop = lockPicture ? routine.lockPct / 100f : 0f;
            renderer.drawLive(canvas, w, h, routine, Store.overrides(getContext(), routine), now, Store.zone(),
                    LookStore.dark(getContext()), routine.showScreen ? ScreenTime.last : null,
                    Store.posterExtras(getContext(), routine));
            if (lockPicture) phoneClock(canvas, w, h, now, routine);
            // A to-do list longer than its room moves on to its next page every few seconds (only drawn while the view is showing).
            if (shown && renderer.scrolling()) {
                removeCallbacks(pageTick);
                postDelayed(pageTick, Todos.PAGE_MS - (now % Todos.PAGE_MS) + 40L);
            }
        } catch (RuntimeException e) {
            // A drawing problem must never close the setup screen. Note it once and show a plain card.
            if (!failedOnce) CrashLog.note(getContext(), "preview", e);
            failedOnce = true;
            canvas.drawColor(0xFFF3F7F6);
        }
    }

    /**
     * Where the slot going on is (or would be) drawn as a card on a screen of this size, in pixels. While the live wallpaper is in place this
     * view is not shown and never draws, so the poster is drawn once onto a recording that is not shown, only to learn where the card falls.
     */
    RectF activeSlotRectFor(int w, int h) {
        if (w <= 0 || h <= 0) return null;
        if (quiet()) return null;   // the minimalist home has no slot card
        try {
            android.graphics.Picture pic = new android.graphics.Picture();
            Canvas c = pic.beginRecording(w, h);
            try {
                paint(c, w, h, false);
            } finally {
                pic.endRecording();
            }
            return activeSlotRect();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
