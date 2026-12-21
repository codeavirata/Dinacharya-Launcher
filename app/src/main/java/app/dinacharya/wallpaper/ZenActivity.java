package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.PowerManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Monk mode (once called Zen Space). Three screens in one: the question ("Enter Monk mode", with the picture, sound and muting to choose), the screen that holds the phone while
 * it runs (a timer, an hourglass or a candle, with a soft ambient sound), and the one that says it is complete. While it runs there is no way out:
 * no exit button, Back does nothing, Home comes back here and any other app that comes to the front is sent back by the strong lock's watcher
 * ({@link GuardService}). Calls and emergency calls always work. It never lasts more than 3 hours ({@link ZenRules#MAX_MIN}), and what it needs to
 * go on after a restart is saved ({@link ZenStore}).
 */
public class ZenActivity extends Activity {
    private static final int NONE = 0, SETUP = 1, LIVE = 2, DONE = 3;
    private static final String EXTRA_MANUAL = "manual";

    private final Handler h = new Handler(Looper.getMainLooper());
    private final ZenSound sound = new ZenSound();
    private FrameLayout root;
    private int phase = NONE;

    // what the person chooses on the question, and what the running one holds
    private int visual, soundId, volume;
    private boolean mute;
    private SlotNow slot;
    /** The person started it from the Home tab: no slot, and a length to choose. */
    private boolean manualMode;
    private long manualMs = 3600000L;
    /** "Custom" is chosen: the person types or slides any whole number of minutes from 1 to 180. */
    private boolean customOn;
    private int customMin = 60;
    private TextView manualLasts;
    private boolean typing;
    private ZenRules.State st;
    private boolean h24;

    // the running screen
    private FrameLayout stage;
    private TextView leftText, subText, titleText;
    private View pic;
    private final List<TextView> visualTabs = new ArrayList<>();
    private LinearLayout soundPanel;
    private TextView soundChip;
    private long awayAt;
    private boolean askedAccess;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (phase != LIVE || st == null) return;
            long now = now();
            st.adopt(ZenStore.peek(ZenActivity.this));   // the network may have moved the run (the clock was found to be off)
            if (st.sync(now, SystemClock.elapsedRealtime())) ZenStore.save(ZenActivity.this, st);
            if (now >= st.endMs || st.stopwatchOver(SystemClock.elapsedRealtime(), ZenClock.bootId(ZenActivity.this))) {
                complete();
                return;
            }
            refreshLive(now);
            h.postDelayed(this, 500L);
        }
    };

    /** The time Monk mode goes by: the network's, kept by the phone's stopwatch, so the phone's own clock cannot move it ({@link ZenClock}). */
    private long now() {
        return ZenClock.now(this);
    }

    static Intent intent(Context c) {
        return new Intent(c, ZenActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
    }

    /** The Home tab's "Start Monk mode": the question for a run of the person's own length (a slot that is waiting to be asked comes first). */
    static Intent intentManual(Context c) {
        return intent(c).putExtra(EXTRA_MANUAL, true);
    }

    // ------------------------------------------------------------------ life

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 33) {
            // Back (and the back swipe) does nothing while Zen Space runs: the callback takes the press
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);
        }
        root = new FrameLayout(this);
        setContentView(root);
        try {
            h24 = Store.load(this).fmt24;
        } catch (RuntimeException e) {
            h24 = false;
        }
        visual = ZenStore.visual(this);
        soundId = ZenStore.sound(this);
        volume = ZenStore.volume(this);
        mute = ZenStore.mute(this);
        route();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (phase == LIVE) return;
        if (phase == SETUP && manualMode && !intent.getBooleanExtra(EXTRA_MANUAL, false)) return;   // the page that is open stays
        route();
    }

    @Override
    protected void onStart() {
        super.onStart();
        hideBars();
        if (phase == LIVE && st != null && awayAt > 0L) {
            // the person was somewhere else for a while: one distraction, and the time away is not focus
            long now = now();
            st.distractions++;
            st.awayMs += Math.max(0L, now - awayAt);
            awayAt = 0L;
            ZenStore.save(this, st);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (phase == LIVE && st != null && st.live(now()) && awayAt == 0L) {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm == null || pm.isInteractive()) awayAt = now();   // the screen turning off is not a distraction
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideBars();
        if (askedAccess && phase == SETUP && (slot != null || manualMode)) {
            askedAccess = false;
            if (ZenMute.hasAccess(this)) {   // they allowed it: the switch they tried to turn on is on
                mute = true;
                ZenStore.choose(this, visual, soundId, volume, mute);
            }
            showSetup(slot);
            return;
        }
        if (phase == LIVE) {
            long now = now();
            if (st != null && st.sync(now, SystemClock.elapsedRealtime())) ZenStore.save(this, st);
            if (st != null && (now >= st.endMs || st.stopwatchOver(SystemClock.elapsedRealtime(), ZenClock.bootId(this)))) complete();
        }
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacksAndMessages(null);
        sound.stop();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        h.removeCallbacks(shadeGuard);
        if (hasFocus) {
            hideBars();
        } else if (phase == LIVE) {
            StatusBar.collapse(this);   // the notification shade or quick settings was pulled down: it is closed again, and again until focus is back
            h.postDelayed(shadeGuard, 150L);
        }
    }

    /** While the screen has no focus in the middle of a run (the shade is open, or something is in front), close the shade again and again. */
    private final Runnable shadeGuard = new Runnable() {
        @Override
        public void run() {
            if (phase != LIVE || hasWindowFocus()) return;
            StatusBar.collapse(ZenActivity.this);
            h.postDelayed(this, 150L);
        }
    };

    /** No way out while it runs. Before and after, Back answers "not now" and "return to your day". */
    @Override
    public void onBackPressed() {
        if (phase == LIVE) return;
        if (phase == SETUP) notNow();
        else if (phase == DONE) returnToDay();
        else super.onBackPressed();
    }

    @SuppressWarnings("deprecation")
    private void hideBars() {
        try {
            Window w = getWindow();
            if (Build.VERSION.SDK_INT >= 30) {
                w.setDecorFitsSystemWindows(false);
                WindowInsetsController c = w.getInsetsController();
                if (c != null) {
                    c.hide(WindowInsets.Type.systemBars());
                    c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            } else {
                w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "zen bars", e);
        }
    }

    // ------------------------------------------------------------------ which screen

    private void route() {
        long now = now();
        ZenRules.State s = ZenStore.state(this);
        if (s != null && s.live(now)) {
            showLive(s);
            return;
        }
        if (s != null && s.ended(now)) {
            showDone(s);
            return;
        }
        manualMode = false;
        // a slot that is held by Monk mode and has not been asked about comes first; the Home tab's start is the answer to it
        if (ZenGate.slotAsk(this, now, s) == MonkPlan.ASK) {
            showSetup(ZenClock.slotNow(this));
            return;
        }
        if (getIntent().getBooleanExtra(EXTRA_MANUAL, false) && ZenGate.pro(this)) {
            long lastEnd = ZenStore.lastEnd(this);
            if (MonkPlan.mayStart(now, false, lastEnd)) {
                manualMode = true;
                customOn = false;
                manualMs = 3600000L;
                showSetup(null);
                return;
            }
            Lang.toast(this, Tr.t("Available again at") + " " + clock(MonkPlan.availableAt(lastEnd)), android.widget.Toast.LENGTH_LONG).show();
        }
        leave();
    }

    private void leave() {
        phase = NONE;
        StatusBar.unpin(this);
        finish();
    }

    // ------------------------------------------------------------------ little builders

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView tv(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(Lang.tr(text));
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    private GradientDrawable shape(int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    private LinearLayout.LayoutParams lp(int w, int hgt, float topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, hgt);
        p.topMargin = dp(topDp);
        return p;
    }

    private GradientDrawable background(int vis) {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{ZenViews.top(vis), ZenViews.bottom(vis)});
    }

    private String clock(long ms) {
        ZonedDateTime z = Instant.ofEpochMilli(ms).atZone(Store.zone());
        return Routine.formatTime(z.getHour() * 60 + z.getMinute(), h24);
    }

    private String slotName(String title, int kind) {
        if (title != null && !title.trim().isEmpty()) return title.trim();
        return kind >= 0 && kind < Routine.KIND_NAMES.length ? Lang.tr(Routine.KIND_NAMES[kind]) : Lang.tr("Focus session");
    }

    private TextView pillTag(String text, int accent) {
        TextView t = tv(text, 11f, accent, true);
        t.setText(t.getText().toString().toUpperCase(java.util.Locale.ROOT));
        t.setLetterSpacing(0.18f);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14), dp(7), dp(14), dp(7));
        t.setBackground(shape((accent & 0x00FFFFFF) | 0x22000000, (accent & 0x00FFFFFF) | 0x55000000, 18));
        t.setCompoundDrawablePadding(dp(8));
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(accent);
        dot.setSize(dp(7), dp(7));
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
        return t;
    }

    // ------------------------------------------------------------------ 1. the question

    private void showSetup(final SlotNow n) {
        phase = SETUP;
        slot = n;
        final long now = now();
        final int accent = ZenViews.accent(visual);
        root.removeAllViews();
        root.setBackground(background(visual));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(16), dp(20), dp(24));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(sv);

        // the top: back ("not now"), the name, a question mark
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = tv("‹", 28f, 0xFFFFFFFF, false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(shape(0x1AFFFFFF, 0, 22));
        back.setContentDescription(Lang.tr("Not now"));
        back.setOnClickListener(v -> notNow());
        top.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView name = tv("Monk mode", 20f, 0xFFFFFFFF, true);
        name.setGravity(Gravity.CENTER);
        top.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView help = tv("?", 18f, 0xFFFFFFFF, true);
        help.setGravity(Gravity.CENTER);
        help.setBackground(shape(0x1AFFFFFF, 0, 22));
        help.setContentDescription(Lang.tr("What is Monk mode?"));
        help.setOnClickListener(v -> new DBuilder(this).setTitle("Monk mode")
                .setMessage("Monk mode holds the whole phone: one calm screen with a timer, an hourglass or a candle, and a soft sound. "
                        + "It lasts until the slot ends, or for the time you choose when you start it yourself from the Home tab, 3 hours at most. "
                        + "There is no way out before then, and Back does nothing. Phone calls and emergency calls always work. "
                        + "A slot asks before every Monk mode starts. A new one can start 10 minutes after the last one ends.")
                .setPositiveButton("OK", null).show());
        top.addView(help, new LinearLayout.LayoutParams(dp(44), dp(44)));
        col.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // what it is for: the slot (or a time of the person's own), and how long it holds
        final long end = n != null ? ZenRules.endMs(now, n.endMs) : MonkPlan.endOf(now, manualMs);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(shape(0x14FFFFFF, 0x22FFFFFF, 18));
        TextView slotT = tv(n != null ? slotName(n.title, n.kind) : "Focus session", 19f, 0xFFFFFFFF, true);
        card.addView(slotT);
        TextView lasts = tv(Tr.t("Holds your phone for") + " " + ZenRules.span(end - now) + "  ·  " + Tr.t("until") + " " + clock(end), 14f, 0xB3FFFFFF, false);
        card.addView(lasts, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6));
        if (n != null && ZenRules.cut(now, n.endMs)) {
            TextView cut = tv("Monk mode lasts 3 hours at most. The slot goes on after it.", 12.5f, 0x99FFFFFF, false);
            card.addView(cut, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6));
        }
        col.addView(card, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 18));

        // HOW LONG (only when the person starts it themselves): quick lengths, until the next slot starts, or any minute from 1 to 180
        if (n == null) {
            manualLasts = lasts;
            col.addView(eyebrow("How long?"), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 22));
            long next = ZenClock.slotNow(this).nextStartMs;
            long[] choices = MonkPlan.choices(now, next);
            LinearLayout lengths = new LinearLayout(this);
            lengths.setOrientation(LinearLayout.VERTICAL);
            LinearLayout rowL = null;
            for (int i = 0; i <= choices.length; i++) {   // the last one is "Custom"
                if (i % 3 == 0) {
                    rowL = new LinearLayout(this);
                    lengths.addView(rowL, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, i == 0 ? 0 : 10));
                }
                final boolean isCustom = i == choices.length;
                final long len = isCustom ? 0L : choices[i];
                boolean untilNext = !isCustom && next > 0 && Math.abs(len - (next - now)) < 60000L && len != 15 * 60000L && len != 30 * 60000L
                        && len != 3600000L && len != 7200000L && len != ZenRules.MAX_MS;
                String label = isCustom ? "Custom" : untilNext ? cap(Tr.t("until")) + " " + clock(next) : ZenRules.span(len);
                boolean on = isCustom ? customOn : !customOn && Math.abs(len - manualMs) < 1000L;
                TextView chip = tv(label, 14f, on ? 0xFF0B1424 : 0xFFFFFFFF, true);
                chip.setGravity(Gravity.CENTER);
                chip.setBackground(shape(on ? accent : 0x14FFFFFF, on ? accent : 0x2AFFFFFF, 22));
                chip.setOnClickListener(v -> {
                    if (isCustom) {
                        customOn = true;
                        customMin = (int) Math.max(MonkPlan.RUN_MIN, Math.min(MonkPlan.RUN_MAX, Math.round(manualMs / 60000.0)));
                        manualMs = customMin * 60000L;
                    } else {
                        customOn = false;
                        manualMs = len;
                    }
                    showSetup(null);
                });
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(44), 1f);
                if (i % 3 != 0) cp.leftMargin = dp(10);
                rowL.addView(chip, cp);
            }
            col.addView(lengths, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));
            if (customOn) col.addView(customRow(accent), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12));
        }

        // FOCUS VISUAL
        col.addView(eyebrow("Focus visual"), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 22));
        final LinearLayout cards = new LinearLayout(this);
        final List<LinearLayout> cardViews = new ArrayList<>();
        for (int i = 0; i < ZenRules.VIS_NAMES.length; i++) {
            final int vis = i;
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(dp(8), dp(10), dp(8), dp(10));
            ZenViews.Base prev = (ZenViews.Base) ZenViews.create(this, vis);
            prev.setSpan(now - 40 * 60000L, now + 60 * 60000L);
            prev.setFixed(0.4f);
            if (prev instanceof ZenViews.Timer) ((ZenViews.Timer) prev).numbers = false;
            c.addView(prev, new LinearLayout.LayoutParams(dp(78), dp(78)));
            TextView label = tv(ZenRules.VIS_NAMES[i], 13.5f, 0xFFFFFFFF, true);
            c.addView(label, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8));
            c.setOnClickListener(v -> {
                visual = vis;
                ZenStore.choose(this, visual, soundId, volume, mute);
                showSetup(n);   // draws the page again in the colours of the picture
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cp.leftMargin = i == 0 ? 0 : dp(10);
            cards.addView(c, cp);
            cardViews.add(c);
            boolean on = vis == visual;
            c.setBackground(shape(on ? ((accent & 0x00FFFFFF) | 0x26000000) : 0x10FFFFFF, on ? accent : 0x22FFFFFF, 16));
        }
        col.addView(cards, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        // AMBIENT SOUND
        col.addView(eyebrow("Ambient sound"), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 22));
        col.addView(soundControls(accent), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        // mute the notifications
        LinearLayout muteRow = new LinearLayout(this);
        muteRow.setGravity(Gravity.CENTER_VERTICAL);
        muteRow.setPadding(dp(16), dp(14), dp(14), dp(14));
        muteRow.setBackground(shape(0x10FFFFFF, 0x22FFFFFF, 16));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(tv("Mute all notifications during Monk mode", 15f, 0xFFFFFFFF, true));
        words.addView(tv("Silence incoming calls, alerts, and distractions", 12.5f, 0x99FFFFFF, false), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 3));
        muteRow.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final Switch sw = new Switch(this);
        sw.setChecked(mute && ZenMute.hasAccess(this));
        tint(sw, accent);
        sw.setOnCheckedChangeListener((b, on) -> {
            if (on && !ZenMute.hasAccess(this)) {
                b.setChecked(false);
                mute = false;
                askedAccess = true;
                ZenMute.askAccess(this);   // Android's page for Do Not Disturb access; the switch is set when the person comes back with it given
                return;
            }
            mute = on;
            ZenStore.choose(this, visual, soundId, volume, mute);
        });
        muteRow.addView(sw);
        col.addView(muteRow, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14));

        // what else it needs, once: to hold the other apps too
        if (!StrongMode.hasUsage(this) || !StrongMode.hasOverlay(this)) {
            LinearLayout need = new LinearLayout(this);
            need.setOrientation(LinearLayout.VERTICAL);
            need.setPadding(dp(16), dp(14), dp(16), dp(14));
            need.setBackground(shape(0x14FFB454, 0x44FFB454, 16));
            need.addView(tv("To hold other apps too", 14.5f, 0xFFFFFFFF, true));
            need.addView(tv("Without Usage access and Display over other apps, Monk mode still holds the home screen and Back, but another app can be opened from Recents.",
                    12.5f, 0xB3FFFFFF, false), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 4));
            LinearLayout btns = new LinearLayout(this);
            if (!StrongMode.hasUsage(this)) btns.addView(smallButton("Allow Usage access", v -> UsageAccess.ask(this, true)));
            if (!StrongMode.hasOverlay(this)) btns.addView(smallButton("Allow Display over other apps", v -> StrongMode.askOverlayExplained(this)));
            need.addView(btns, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));
            col.addView(need, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        }

        TextView info = tv("Monk mode keeps your timer visible in full-screen focus mode. There is no way out until it ends.", 12.5f, 0x99FFFFFF, false);
        info.setLineSpacing(dp(2), 1f);
        col.addView(info, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        TextView gap = tv("A new Monk mode can start 10 minutes after the last one ends.", 12.5f, 0x99FFFFFF, false);
        col.addView(gap, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6));

        TextView enter = tv("Enter Monk mode  →", 17f, 0xFF0B1424, true);
        enter.setGravity(Gravity.CENTER);
        enter.setBackground(shape(accent, 0, 28));
        enter.setOnClickListener(v -> enter(n));   // n is null when the person started it from the Home tab
        col.addView(enter, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(56), 18));
        TextView later = tv("Not now", 14.5f, 0xB3FFFFFF, true);
        later.setGravity(Gravity.CENTER);
        later.setOnClickListener(v -> notNow());
        col.addView(later, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(48), 4));

        BrandMark mark = new BrandMark(this);
        mark.setColors(accent, 0x99FFFFFF);
        col.addView(mark, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));
        hideBars();
    }

    /** Rewrites "Holds your phone for ... until ..." for the length now chosen (the page is not drawn again, so a typed number keeps its keyboard). */
    private void updateManualLasts() {
        if (manualLasts == null) return;
        long now = now();
        long end = MonkPlan.endOf(now, manualMs);
        manualLasts.setText(Tr.t("Holds your phone for") + " " + ZenRules.span(end - now) + "  \u00b7  " + Tr.t("until") + " " + clock(end));
    }

    /** The custom length: minus, a number to type (1 to 180), plus, and a slider under them. */
    private LinearLayout customRow(final int accent) {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        final android.widget.EditText field = new android.widget.EditText(this);
        final SeekBar bar = new SeekBar(this);
        final int[] value = {customMin};
        final Runnable apply = () -> {
            customMin = value[0];
            manualMs = customMin * 60000L;
            updateManualLasts();
            bar.setProgress(customMin - MonkPlan.RUN_MIN);
        };
        final TextView minus = stepButton("\u2212");
        final TextView plus = stepButton("+");
        minus.setOnClickListener(v -> {
            value[0] = Math.max(MonkPlan.RUN_MIN, value[0] - 1);
            typing = true;
            field.setText(String.valueOf(value[0]));
            typing = false;
            apply.run();
        });
        plus.setOnClickListener(v -> {
            value[0] = Math.min(MonkPlan.RUN_MAX, value[0] + 1);
            typing = true;
            field.setText(String.valueOf(value[0]));
            typing = false;
            apply.run();
        });
        field.setText(String.valueOf(value[0]));
        field.setTextColor(0xFFFFFFFF);
        field.setTextSize(22f);
        field.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        field.setGravity(Gravity.CENTER);
        field.setSingleLine(true);
        field.setSelectAllOnFocus(true);
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
        field.setBackground(shape(0x14FFFFFF, 0x2AFFFFFF, 14));
        field.setContentDescription(Lang.tr("Minutes"));
        field.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence c, int a, int b, int d) {
            }

            @Override
            public void onTextChanged(CharSequence c, int a, int b, int d) {
            }

            @Override
            public void afterTextChanged(android.text.Editable e) {
                if (typing) return;
                String text = e.toString();
                if (text.trim().isEmpty()) return;   // being retyped: the length stays as it was until a number is there
                value[0] = MonkPlan.minutes(text, value[0]);
                apply.run();
                if (value[0] != parseOr(text, value[0]) && value[0] == MonkPlan.RUN_MAX) {   // 181 and more: shown as 180 at once
                    typing = true;
                    field.setText(String.valueOf(value[0]));
                    field.setSelection(field.getText().length());
                    typing = false;
                }
            }
        });
        field.setOnFocusChangeListener((v, focus) -> {
            if (focus) return;
            typing = true;
            field.setText(String.valueOf(value[0]));   // "0" or nothing: shown as the length that is really set
            typing = false;
        });
        line.addView(minus, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        fp.leftMargin = dp(10);
        fp.rightMargin = dp(10);
        line.addView(field, fp);
        line.addView(plus, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView unit = tv("Minutes", 13f, 0xB3FFFFFF, true);
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        up.leftMargin = dp(12);
        line.addView(unit, up);
        box.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        bar.setMax(MonkPlan.RUN_MAX - MonkPlan.RUN_MIN);
        bar.setProgress(value[0] - MonkPlan.RUN_MIN);
        try {
            bar.setProgressTintList(ColorStateList.valueOf(accent));
            bar.setThumbTintList(ColorStateList.valueOf(accent));
        } catch (RuntimeException ignored) {
            // the default look
        }
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (!fromUser) return;
                value[0] = p + MonkPlan.RUN_MIN;
                typing = true;
                field.setText(String.valueOf(value[0]));
                typing = false;
                customMin = value[0];
                manualMs = customMin * 60000L;
                updateManualLasts();
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        box.addView(bar, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));
        return box;
    }

    private static int parseOr(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private TextView stepButton(String sign) {
        TextView t = tv(sign, 24f, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(0x1AFFFFFF, 0x2AFFFFFF, 24));
        t.setContentDescription(sign.equals("+") ? Lang.tr("More") : Lang.tr("Less"));
        return t;
    }

    private static String cap(String s) {
        return s == null || s.isEmpty() ? "" : s.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + s.substring(1);
    }

    private TextView eyebrow(String text) {
        TextView t = tv(text, 11.5f, 0x99FFFFFF, true);
        t.setText(t.getText().toString().toUpperCase(java.util.Locale.ROOT));
        t.setLetterSpacing(0.16f);
        return t;
    }

    private TextView smallButton(String text, View.OnClickListener l) {
        TextView t = tv(text, 12.5f, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(8), dp(12), dp(8));
        t.setBackground(shape(0x22FFFFFF, 0x33FFFFFF, 18));
        t.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.rightMargin = dp(8);
        t.setLayoutParams(p);
        return t;
    }

    private void tint(Switch s, int accent) {
        try {
            s.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
            s.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{accent, 0x55FFFFFF}));
        } catch (RuntimeException ignored) {
            // the default look
        }
    }

    /** The four sounds as chips, two by two, and a volume slider under them. Choosing one plays it at once, so it can be heard before entering. */
    private LinearLayout soundControls(final int accent) {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        final List<TextView> chips = new ArrayList<>();
        final Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            for (int i = 0; i < chips.size(); i++) {
                boolean on = i == soundId;
                chips.get(i).setTextColor(on ? 0xFF0B1424 : 0xFFFFFFFF);
                chips.get(i).setBackground(shape(on ? accent : 0x14FFFFFF, on ? accent : 0x2AFFFFFF, 22));
            }
        };
        for (int row = 0; row < 2; row++) {
            LinearLayout r = new LinearLayout(this);
            for (int col = 0; col < 2; col++) {
                final int id = row * 2 + col;
                TextView c = tv(ZenRules.SND_NAMES[id], 14f, 0xFFFFFFFF, true);
                c.setGravity(Gravity.CENTER);
                c.setOnClickListener(v -> {
                    soundId = id;
                    ZenStore.choose(this, visual, soundId, volume, mute);
                    sound.play(soundId, volume);
                    paint[0].run();
                });
                chips.add(c);
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(44), 1f);
                if (col == 1) p.leftMargin = dp(10);
                r.addView(c, p);
            }
            box.addView(r, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, row == 0 ? 0 : 10));
        }
        paint[0].run();
        LinearLayout vol = new LinearLayout(this);
        vol.setGravity(Gravity.CENTER_VERTICAL);
        vol.addView(tv("Volume", 13f, 0xB3FFFFFF, true));
        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(volume);
        try {
            bar.setProgressTintList(ColorStateList.valueOf(accent));
            bar.setThumbTintList(ColorStateList.valueOf(accent));
        } catch (RuntimeException ignored) {
            // the default look
        }
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                if (!fromUser) return;
                volume = value;
                sound.setVolume(value);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                ZenStore.choose(ZenActivity.this, visual, soundId, volume, mute);
            }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bp.leftMargin = dp(10);
        vol.addView(bar, bp);
        box.addView(vol, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12));
        return box;
    }

    private void notNow() {
        // "Not now" is an answer: the slot goes on as a Disciple mode slot, and Monk mode is not asked about again for this run
        if (slot != null) ZenStore.setAsked(this, ZenRules.key(slot.day, slot.src, slot.startMs));
        sound.stop();
        leave();
    }

    // ------------------------------------------------------------------ 2. while it runs

    /** "Enter Monk mode": it begins now, and lasts to the end of the slot, or for the length chosen, 3 hours at most. */
    private void enter(SlotNow n) {
        long now = now();
        if (!MonkPlan.mayStart(now, ZenStore.running(this), ZenStore.lastEnd(this))) {   // the rest after the last run is not over, or one is going
            leave();
            return;
        }
        ZenRules.State s = n != null
                ? ZenRules.begin(n.day, n.src, n.kind, n.title, n.startMs, n.endMs, now, visual, soundId, volume, mute)
                : ZenRules.beginManual(slotDayNow(), "", now, manualMs, visual, soundId, volume, mute);
        s.startElapsed = SystemClock.elapsedRealtime();
        s.startBoot = ZenClock.bootId(this);
        if (n != null) ZenStore.setAsked(this, s.key);
        if (mute) s.prevFilter = ZenMute.on(this);
        ZenStore.save(this, s);
        manualMode = false;
        StrongMode.ensureForZen(this);
        SlotNow.changed();
        showLive(s);
    }

    /** Today's date as the plan counts it (a run that began after midnight belongs to that day). */
    private String slotDayNow() {
        try {
            return java.time.Instant.ofEpochMilli(now()).atZone(Store.zone()).toLocalDate().toString();
        } catch (RuntimeException e) {
            return "";
        }
    }

    private void showLive(ZenRules.State s) {
        phase = LIVE;
        st = s;
        if (s.sync(now(), SystemClock.elapsedRealtime())) ZenStore.save(this, s);   // a clock set back does not give time back
        visual = s.visual;
        soundId = s.sound;
        volume = s.volume;
        // after a restart the muting may be gone: put it back
        if (s.mute && s.prevFilter < 1) {
            s.prevFilter = ZenMute.on(this);
            ZenStore.save(this, s);
        }
        StrongMode.ensureForZen(this);
        sound.play(s.sound, s.volume);
        buildLive();
        StatusBar.pin(this, s.key);   // the status bar, the shade and the keys go (Android asks once for each run)
        h.removeCallbacks(tick);
        h.post(tick);
    }

    private void buildLive() {
        final int accent = ZenViews.accent(visual);
        root.removeAllViews();
        root.setBackground(background(visual));
        visualTabs.clear();

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(20), dp(18), dp(20), dp(18));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(col);

        col.addView(pillTag("Monk mode", accent), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        titleText = tv(slotName(st.title, st.kind), 26f, 0xFFFFFFFF, true);
        titleText.setGravity(Gravity.CENTER);
        titleText.setMaxLines(2);
        col.addView(titleText, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        subText = tv("", 14.5f, 0xB3FFFFFF, false);
        subText.setGravity(Gravity.CENTER);
        col.addView(subText, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6));
        leftText = subText;

        stage = new FrameLayout(this);
        col.addView(stage, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        drawPicture();

        // the three pictures, and the sound
        LinearLayout seg = new LinearLayout(this);
        seg.setBackground(shape(0x1AFFFFFF, 0x22FFFFFF, 22));
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        for (int i = 0; i < ZenRules.VIS_NAMES.length; i++) {
            final int vis = i;
            TextView t = tv(ZenRules.VIS_NAMES[i], 14f, 0xFFFFFFFF, true);
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(v -> {
                if (visual == vis) return;
                visual = vis;
                st.visual = vis;
                ZenStore.save(this, st);
                ZenStore.choose(this, visual, soundId, volume, mute);
                buildLive();
                refreshLive(now());
            });
            visualTabs.add(t);
            seg.addView(t, new LinearLayout.LayoutParams(0, dp(40), 1f));
            boolean on = vis == visual;
            t.setTextColor(on ? 0xFF0B1424 : 0xFFFFFFFF);
            t.setBackground(on ? shape(accent, 0, 18) : null);
        }
        col.addView(seg, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        soundChip = tv("", 13.5f, 0xFFFFFFFF, true);
        soundChip.setGravity(Gravity.CENTER);
        soundChip.setPadding(dp(16), dp(9), dp(16), dp(9));
        soundChip.setBackground(shape(0x14FFFFFF, 0x2AFFFFFF, 20));
        soundChip.setOnClickListener(v -> soundPanel.setVisibility(soundPanel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        col.addView(soundChip, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12));
        drawSoundChip();
        soundPanel = new LinearLayout(this);
        soundPanel.setOrientation(LinearLayout.VERTICAL);
        soundPanel.setVisibility(View.GONE);
        soundPanel.addView(liveSoundControls(accent));
        col.addView(soundPanel, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        // no exit: what holds, and the one thing that is always open
        TextView lock = tv(Tr.t("Locked until") + " " + clock(st.endMs) + "  ·  " + Tr.t("calls always work"), 13f, 0x99FFFFFF, false);
        lock.setGravity(Gravity.CENTER);
        col.addView(lock, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        TextView emergency = tv("Emergency call", 13.5f, accent, true);
        emergency.setGravity(Gravity.CENTER);
        emergency.setPadding(dp(16), dp(10), dp(16), dp(10));
        emergency.setOnClickListener(v -> emergencyCall());
        col.addView(emergency, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 2));
        hideBars();
    }

    private void drawPicture() {
        stage.removeAllViews();
        View v = ZenViews.create(this, visual);
        ((ZenViews.Base) v).setSpan(st.startMs, st.endMs);
        pic = v;
        stage.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** The sound choices of the running screen: the same chips and slider as before. */
    private LinearLayout liveSoundControls(int accent) {
        LinearLayout c = soundControls(accent);
        return c;
    }

    private void drawSoundChip() {
        soundChip.setText("♪  " + Lang.tr(ZenRules.SND_NAMES[ZenRules.sound(soundId)]));
    }

    /** Called often: the words under the title, and the sound chip when it changed. */
    private void refreshLive(long now) {
        if (st == null || leftText == null) return;
        long left = ZenRules.remainingMs(st.endMs, now);
        if (visual == ZenRules.VIS_TIMER) leftText.setText(clock(st.startMs) + " – " + clock(st.endMs));
        else leftText.setText(ZenRules.left(left) + "  ·  " + Tr.t("Ends") + " " + clock(st.endMs));
        if (soundId != st.sound) {
            st.sound = soundId;
            st.volume = volume;
            ZenStore.save(this, st);
        }
        drawSoundChip();
    }

    /** Calls to an emergency number must always be possible: the phone's dialer is let through. */
    private void emergencyCall() {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Lang.toast(this, "No phone app was found", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------------ 3. complete

    /** The time is up: the holding stops, the sound stops, the notifications come back. */
    private void complete() {
        h.removeCallbacks(tick);
        sound.stop();
        if (st != null) {
            ZenMute.off(this, st.prevFilter);
            st.prevFilter = -1;
            st.over = true;   // it ended by the trusted clock: it cannot come back, whatever the phone's clock is set to
            st.stamp(now());   // and the rest after it counts from here
            ZenStore.save(this, st);
            StrongMode.ensure(this);   // the watcher goes back to what the locks need (or stops)
            SlotNow.changed();
            StatusBar.unpin(this);
            showDone(st);
        } else {
            leave();
        }
    }

    private void showDone(final ZenRules.State s) {
        phase = DONE;
        StatusBar.unpin(this);
        st = s;
        final int accent = ZenViews.accent(s.visual);
        root.removeAllViews();
        root.setBackground(background(s.visual));
        h.removeCallbacks(tick);
        sound.stop();
        ZenMute.off(this, s.prevFilter);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(24), dp(24), dp(24), dp(24));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(col);
        col.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        TextView tag = tv("Monk mode complete", 12f, accent, true);
        tag.setText(tag.getText().toString().toUpperCase(java.util.Locale.ROOT));
        tag.setLetterSpacing(0.2f);
        col.addView(tag);
        TextView title = tv(slotName(s.title, s.kind), 30f, 0xFFFFFFFF, true);
        title.setGravity(Gravity.CENTER);
        col.addView(title, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        long total = s.totalMs();
        TextView sub = tv(clock(s.startMs) + " – " + clock(s.endMs) + "  ·  " + ZenRules.focused(Math.max(0L, total - s.awayMs)), 14.5f, 0xB3FFFFFF, false);
        sub.setGravity(Gravity.CENTER);
        col.addView(sub, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        LinearLayout chips = new LinearLayout(this);
        chips.addView(statChip(s.distractions + " " + Tr.t(s.distractions == 1 ? "distraction" : "distractions"), accent));
        chips.addView(statChip(ZenRules.focusPercent(total, s.awayMs) + "% " + Tr.t("focus"), accent));
        col.addView(chips, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 22));

        int[] todo = s.manual() ? null : todoCounts(s);
        if (todo != null && todo[1] > 0) {
            TextView t = tv(Tr.t("Slot to-dos completed") + ": " + todo[0] + " " + Tr.t("of") + " " + todo[1], 14f, 0xCCFFFFFF, false);
            col.addView(t, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 20));
        }
        col.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        TextView back = tv("Return to your day", 17f, 0xFF0B1424, true);
        back.setGravity(Gravity.CENTER);
        back.setBackground(shape(accent, 0, 28));
        back.setOnClickListener(v -> returnToDay());
        col.addView(back, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(56), 0));
        BrandMark mark = new BrandMark(this);
        mark.setColors(accent, 0x99FFFFFF);
        col.addView(mark, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        hideBars();
    }

    private TextView statChip(String text, int accent) {
        TextView t = tv(text, 13.5f, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(9), dp(16), dp(9));
        t.setBackground(shape((accent & 0x00FFFFFF) | 0x22000000, (accent & 0x00FFFFFF) | 0x55000000, 20));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.leftMargin = dp(5);
        p.rightMargin = dp(5);
        t.setLayoutParams(p);
        return t;
    }

    /** {done, all} of the slot's to-dos, or null when they cannot be read. */
    private int[] todoCounts(ZenRules.State s) {
        try {
            Routine base = Store.load(this);
            Overrides ov = Store.overrides(this, base);
            java.time.LocalDate day = java.time.LocalDate.parse(s.day);
            Plan.DayPlan saved = Plan.plan(base, ov, day, Store.zone());
            List<Routine.Block> blocks = new ArrayList<>();
            for (Routine.Slot sl : saved.sc.slots) blocks.add(sl.block);
            Todos t = Store.todosFor(this, saved.day, blocks);
            List<SlotTodo.Row> rows = SlotTodo.rows(t, saved.day, blocks, s.src, base.goalsFor(saved.day, blocks), SlotTodo.passedMinutes(saved, s.src));
            return SlotTodo.counts(rows);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void returnToDay() {
        if (st != null) {
            st.done = true;
            st.stamp(now());
            ZenStore.save(this, st);
        }
        phase = NONE;
        try {
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            CrashLog.note(this, "zen home", e);
        }
        finish();
    }
}
