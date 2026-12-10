package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Random;

/**
 * The screen in front of an app whose group is locked: the name of the group, when the lock ends and how long is left.
 * Go back is always there. A lock you started yourself can be broken by waiting half a minute and typing a sentence;
 * a strict lock (Pro) cannot be broken at all. When the lock runs out while the screen is showing, the app opens.
 */
final class LockScreen {
    interface Exit {
        void goBack();

        /** The lock was broken or it ran out: open the app. */
        void open();
    }

    /** Seconds to wait before the sentence to break a lock appears. */
    static final int BREAK_WAIT_SEC = 30;

    private final Activity a;
    private final LauncherTheme th;
    private final AppEntry app;
    private final LockRules.Hit hit;
    private final Exit exit;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();

    private final FrameLayout root;
    private final LinearLayout col;
    private final TextView left;
    private final TextView breakBtn;
    private final FrameLayout stage;
    private final TextView goBack;
    private EditText input;
    private boolean released;
    private boolean breaking;
    private boolean phraseShown;
    private boolean ended;
    private Bar bar;
    private long breakStart;
    /** True in the Fluid Horizon look: a card on the twilight, with a pill for how long is left. */
    private final boolean fluidUi;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (released) return;
            update();
            h.postDelayed(this, 250);
        }
    };

    LockScreen(Activity activity, LauncherTheme theme, AppEntry app, LockRules.Hit hit, boolean h24, Exit exit) {
        this.a = activity;
        this.th = theme;
        this.app = app;
        this.hit = hit;
        this.exit = exit;

        root = new FrameLayout(a);
        fluidUi = DaySky.isFluid(DayBackground.effective(a));
        if (fluidUi) root.setBackground(new FluidBackdrop(th.dark));
        else root.setBackgroundColor(th.scrim(0xF2));
        root.setClickable(true);

        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(dp(32), dp(24), dp(32), dp(24));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(sv);

        if (fluidUi) {
            // "DINACHARYA LAUNCHER", then one glass card: a lock, what holds it, how long is left; the way back under it.
            TextView brand = text("DINACHARYA LAUNCHER", 12, th.muted, false);
            brand.setLetterSpacing(0.2f);
            brand.setGravity(Gravity.CENTER);
            col.addView(brand, wide(0));
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(dp(24), dp(24), dp(24), dp(24));
            GradientDrawable glass = new GradientDrawable();
            glass.setCornerRadius(dp(24));
            glass.setColor(th.dark ? 0xB8121E24 : 0xD9FFFFFF);
            glass.setStroke(dp(1), th.dark ? 0x26FFFFFF : 0xFFE5E7EB);
            card.setBackground(glass);
            card.setClipToOutline(true);
            col.addView(card, wide(28));
            Glyph lock = new Glyph(a, Glyph.LOCK, th.accent);
            lock.setPadding(dp(15), dp(15), dp(15), dp(15));
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setColor(th.dark ? 0x262DD4BF : 0xFFE6F4F1);
            ring.setStroke(dp(1), (th.accent & 0x00FFFFFF) | 0x66000000);
            lock.setBackground(ring);
            card.addView(lock, new LinearLayout.LayoutParams(dp(56), dp(56)));
            String group0 = hit.group.name.isEmpty() ? "locked group" : hit.group.name;
            TextView kindPill = text((hit.strict ? "STRICT LOCK \u00B7 " : "LOCK \u00B7 ") + group0.toUpperCase(java.util.Locale.ROOT), 12, th.accent, false);
            kindPill.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            kindPill.setLetterSpacing(0.06f);
            kindPill.setPadding(dp(12), dp(5), dp(12), dp(5));
            GradientDrawable kp = new GradientDrawable();
            kp.setCornerRadius(dp(14));
            kp.setColor(th.dark ? 0x262DD4BF : 0xFFE6F4F1);
            card.addView(kindPill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            kindPill.setBackground(kp);
            ((LinearLayout.LayoutParams) kindPill.getLayoutParams()).topMargin = dp(14);
            TextView name0 = text(app.shown() + " is locked", 22, th.text, false);
            name0.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            name0.setGravity(Gravity.CENTER);
            card.addView(name0, wide(14));
            if (!hit.during.isEmpty() || hit.library) {
                TextView w0 = text(hit.during.isEmpty() ? "Library mode is on" : "While you are on:  \u25CF " + hit.during, 15, th.muted, false);
                w0.setGravity(Gravity.CENTER);
                card.addView(w0, wide(8));
            }
            View rule = new View(a);
            rule.setBackgroundColor(th.dark ? 0x26FFFFFF : 0xFFE5E7EB);
            card.addView(rule, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
            ((LinearLayout.LayoutParams) rule.getLayoutParams()).topMargin = dp(18);
            left = text("", 32, th.text, false);
            left.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            left.setFontFeatureSettings("tnum");
            left.setGravity(Gravity.CENTER);
            card.addView(left, wide(18));
            long now0 = System.currentTimeMillis();
            String untilWords = hit.untilOpen ? "Until library mode is switched off" : LockRules.untilText(hit.untilMs, now0, Store.zone(), h24);
            if (untilWords.startsWith("Until ")) untilWords = "Ends at " + untilWords.substring(6);
            TextView ends = text(untilWords, 15, th.muted, false);
            ends.setGravity(Gravity.CENTER);
            card.addView(ends, wide(4));
            if (hit.startMs > 0 && hit.untilMs > hit.startMs && !hit.untilOpen) {   // how much of the lock has passed
                bar = new Bar(a);
                card.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)));
                ((LinearLayout.LayoutParams) bar.getLayoutParams()).topMargin = dp(18);
            }
            stage = new FrameLayout(a);
            goBack = pill("Go back to your day", true);
            goBack.setOnClickListener(x -> exit.goBack());
            if (th.dark) {
                GradientDrawable pb = new GradientDrawable();
                pb.setCornerRadius(dp(30));
                pb.setColor(0xFFEAE7DF);
                goBack.setBackground(pb);
                goBack.setTextColor(0xFF111827);
            }
            col.addView(goBack, wide(30));
            breakBtn = pill("Break the lock", false);
            if (hit.strict) {
                TextView note = text("Strict locks cannot be broken until the slot ends.", 14, th.muted, false);
                note.setGravity(Gravity.CENTER);
                col.addView(note, wide(16));
            } else {
                breakBtn.setOnClickListener(x -> beginBreak());
                col.addView(breakBtn, wide(12));
                col.addView(stage, wide(16));
            }
            BrandMark mark = new BrandMark(a);
            mark.setColors(th.accent, th.muted);
            col.addView(mark, wide(8));
            update();
            return;
        }

        TextView name = text(app.shown(), 30, th.text, true);
        name.setGravity(Gravity.CENTER);
        col.addView(name, wide(0));

        String group = hit.group.name.isEmpty() ? "a locked group" : hit.group.name;
        TextView kind = text(hit.strict ? "Strictly locked  ·  " + group : "Locked  ·  " + group, 15, th.accent, false);
        kind.setGravity(Gravity.CENTER);
        col.addView(kind, wide(12));

        long now = System.currentTimeMillis();
        boolean why = !hit.during.isEmpty() || hit.library;
        if (!hit.during.isEmpty()) {
            TextView w = text("While you are on: " + hit.during, 14, th.muted, false);
            w.setGravity(Gravity.CENTER);
            col.addView(w, wide(8));
        } else if (hit.library) {
            TextView w = text("Library mode is on", 14, th.muted, false);
            w.setGravity(Gravity.CENTER);
            col.addView(w, wide(8));
        }
        TextView until = text(hit.untilOpen ? "Until library mode is switched off" : "Until " + LockRules.untilText(hit.untilMs, now, Store.zone(), h24),
                hit.untilOpen ? 19 : 22, th.text, true);
        until.setGravity(Gravity.CENTER);
        col.addView(until, wide(why ? 14 : 22));

        left = text("", 17, th.muted, false);
        left.setGravity(Gravity.CENTER);
        col.addView(left, wide(6));

        goBack = pill("Go back", true);
        goBack.setOnClickListener(x -> exit.goBack());
        col.addView(goBack, wide(30));

        breakBtn = pill("Break the lock", false);
        stage = new FrameLayout(a);
        if (hit.strict) {
            TextView note = text("This lock is strict. There is no way past it until it ends.", 14, th.muted, false);
            note.setGravity(Gravity.CENTER);
            note.setLineSpacing(0, 1.15f);
            col.addView(note, wide(18));
        } else {
            breakBtn.setOnClickListener(x -> beginBreak());
            col.addView(breakBtn, wide(12));
            col.addView(stage, wide(16));
        }
        update();
    }

    /** The slim rounded bar of the lock card: how much of the lock has passed, in the accent. */
    private final class Bar extends View {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF box = new android.graphics.RectF();
        private float fraction;

        Bar(Context c) {
            super(c);
        }

        void set(float f) {
            f = Math.max(0f, Math.min(1f, f));
            if (Math.abs(f - fraction) < 0.001f) return;
            fraction = f;
            invalidate();
        }

        @Override
        protected void onDraw(android.graphics.Canvas c) {
            float r = getHeight() / 2f;
            paint.setColor(th.dark ? 0x26FFFFFF : 0xFFE5E7EB);
            box.set(0, 0, getWidth(), getHeight());
            c.drawRoundRect(box, r, r, paint);
            paint.setColor(th.accent);
            box.set(0, 0, Math.max(getHeight(), getWidth() * fraction), getHeight());
            c.drawRoundRect(box, r, r, paint);
        }
    }

    View view() {
        return root;
    }

    /** Call once the view is on screen: starts the clock and the entrance. */
    void start() {
        root.setAlpha(0f);
        col.setScaleX(0.94f);
        col.setScaleY(0.94f);
        root.animate().alpha(1f).setDuration(220).start();
        col.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
        h.postDelayed(tick, 250);
    }

    /** Stops the clock and closes the keyboard. */
    void release() {
        released = true;
        h.removeCallbacksAndMessages(null);
        try {
            InputMethodManager m = (InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (m != null) m.hideSoftInputFromWindow(root.getWindowToken(), 0);
        } catch (RuntimeException ignored) {
            // the keyboard closes with the screen anyway
        }
    }

    // ------------------------------------------------------------------ the clock

    /** Runs four times a second: the time left, the end of the lock, and the half-minute wait. */
    private void update() {
        long now = System.currentTimeMillis();
        long ms = hit.untilMs - now;
        if (ms <= 0) {
            if (!ended) showEnded();
            return;
        }
        left.setText(hit.untilOpen ? "" : LockRules.left(hit.untilMs, now) + (fluidUi ? " remaining" : " left"));
        if (bar != null) bar.set((now - hit.startMs) / (float) (hit.untilMs - hit.startMs));
        if (breaking && !phraseShown) {
            if (root.getWindowVisibility() != View.VISIBLE) {
                breakStart = SystemClock.uptimeMillis();   // left the screen: the wait starts again
                return;
            }
            long el = SystemClock.uptimeMillis() - breakStart;
            long sec = BREAK_WAIT_SEC - el / 1000L;
            if (sec <= 0) showPhrase();
            else if (waitText != null) waitText.setText(String.valueOf(sec));
        }
    }

    private void showEnded() {
        ended = true;
        left.setText("The lock has ended.");
        stage.removeAllViews();
        breakBtn.setVisibility(View.GONE);
        goBack.setText("Open " + app.shown());
        goBack.setOnClickListener(x -> exit.open());
    }

    // ------------------------------------------------------------------ breaking a lock

    private TextView waitText;

    private void beginBreak() {
        if (breaking || ended) return;
        breaking = true;
        breakStart = SystemClock.uptimeMillis();
        breakBtn.setVisibility(View.GONE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView ask = text("A lock is a promise to yourself. Wait a moment before you break it.", 14, th.muted, false);
        ask.setGravity(Gravity.CENTER);
        ask.setLineSpacing(0, 1.15f);
        box.addView(ask, wide(0));
        waitText = text(String.valueOf(BREAK_WAIT_SEC), 64, th.accent, true);
        waitText.setGravity(Gravity.CENTER);
        box.addView(waitText, wide(8));
        stage.removeAllViews();
        stage.addView(box);
    }

    private void showPhrase() {
        phraseShown = true;
        final String phrase = PauseChallenge.phrase(rnd);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView ask = text("Type this to break the lock", 14, th.muted, false);
        ask.setGravity(Gravity.CENTER);
        box.addView(ask, wide(0));
        TextView p = text("“" + phrase + "”", 22, th.text, true);
        p.setGravity(Gravity.CENTER);
        p.setLineSpacing(0, 1.1f);
        box.addView(p, wide(10));
        input = field();
        final EditText typed = input;
        box.addView(typed, wide(14));
        final TextView note = text(" ", 14, th.accent, false);
        note.setGravity(Gravity.CENTER);
        box.addView(note, wide(8));
        final Runnable check = () -> {
            if (PauseChallenge.phraseMatches(typed.getText().toString(), phrase)) {
                exit.open();
            } else {
                note.setText("Not the same yet. Check each word.");
                shake(typed);
            }
        };
        typed.setOnEditorActionListener((v, actionId, ev) -> {
            check.run();
            return true;
        });
        TextView go = pill("Break the lock", true);
        go.setOnClickListener(x -> check.run());
        box.addView(go, wide(10));
        stage.removeAllViews();
        stage.addView(box);
        typed.requestFocus();
        h.postDelayed(() -> {
            if (released) return;
            try {
                InputMethodManager m = (InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (m != null) m.showSoftInput(typed, 0);
            } catch (RuntimeException ignored) {
                // the keyboard opens when the field is tapped
            }
        }, 300);
    }

    // ------------------------------------------------------------------ small helpers

    private int dp(float v) {
        return Ui.dp(a, v);
    }

    private LinearLayout.LayoutParams wide(float topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(topDp);
        return p;
    }

    private TextView text(String s, float sp, int color, boolean light) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(light ? "sans-serif-light" : "sans-serif", Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    private TextView pill(String label, boolean filled) {
        TextView b = text(label, 17, filled ? (th.dark ? 0xFF17171B : 0xFFFFFFFF) : th.text, false);
        b.setGravity(Gravity.CENTER);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setMinHeight(dp(54));
        b.setPadding(dp(24), dp(14), dp(24), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(30));
        if (filled) bg.setColor(th.accent);
        else {
            bg.setColor(th.dark ? 0x1FFFFFFF : 0x14000000);
            bg.setStroke(dp(1), th.dark ? 0x40FFFFFF : 0x33000000);
        }
        b.setBackground(bg);
        return b;
    }

    private EditText field() {
        EditText e = new EditText(a);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setSingleLine(true);
        e.setHint("Type it here");
        e.setHintTextColor(th.muted);
        e.setTextColor(th.text);
        e.setGravity(Gravity.CENTER);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        bg.setColor(th.dark ? 0x1FFFFFFF : 0x14000000);
        bg.setStroke(dp(1), th.dark ? 0x33FFFFFF : 0x26000000);
        e.setBackground(bg);
        e.setPadding(dp(16), dp(12), dp(16), dp(12));
        return e;
    }

    private void shake(final View v) {
        v.animate().translationX(dp(12)).setDuration(60).withEndAction(() ->
                v.animate().translationX(-dp(10)).setDuration(80).withEndAction(() ->
                        v.animate().translationX(0f).setDuration(70).start()).start()).start();
    }
}
