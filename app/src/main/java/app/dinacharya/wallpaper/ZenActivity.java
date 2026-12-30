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
    /** When the ad after the run was last asked for. */
    private long adAsked;

    /** The colours of the page now: the theme's, or, while the hourglass or the candle runs, light words on the dark scene they stand in. */
    private int ink, soft, panel, edge, accent, onAccent;

    private void colours(boolean scene) {
        Ui.mode(Ui.nightNow(this));
        ink = scene ? 0xFFFFFFFF : Ui.INK;
        soft = scene ? 0xCCFFFFFF : Ui.MUTED;
        panel = scene ? 0x1AFFFFFF : Ui.TONAL;
        edge = scene ? 0x40FFFFFF : 0;
        accent = scene ? ZenViews.accent(visual) : Ui.BTN;
        onAccent = scene ? 0xFF0B1424 : Ui.BTN_INK;
        root.setBackground(scene ? background(visual) : Ui.ground(this, Ui.night));
    }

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
            if (st.endMs - now < 180000L && now - adAsked > 20000L) {   // the last minutes: the free version's one ad is made ready
                adAsked = now;
                MonkAd.warm(ZenActivity.this);
            }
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
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Lang.wrap(base));   // the system words and the direction of the language chosen in the app
    }

    /** "1h", "1h 30m", in the language of the app. */
    private static String length(long ms) {
        String s = ZenRules.span(ms);
        return Tr.t(s.endsWith("h 0m") ? s.substring(0, s.length() - 3) : s);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 33) {
            // Back (and the back swipe) does nothing while Zen Space runs: the callback takes the press
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);
        }
        Ui.screen(this, Ui.nightNow(this));
        root = new FrameLayout(this);
        setContentView(root);
        try {
            h24 = Modes.h24(this);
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
                Insets.under(w);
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
        t.setTypeface(Ui.words(bold));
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

    /** The small label at the top: a lock and the words. */
    private LinearLayout pillTag(String text) {
        LinearLayout p = Kit.line(this);
        p.setPaddingRelative(dp(12), dp(6), dp(16), dp(6));
        p.setBackground(shape(panel, edge, 18));
        p.addView(new Glyph(this, Glyph.LOCK, ink), new LinearLayout.LayoutParams(dp(18), dp(18)));
        p.addView(tv(text, 14f, ink, true), Kit.start(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8));
        return p;
    }

    // ------------------------------------------------------------------ 1. the question

    private void showSetup(final SlotNow n) {
        phase = SETUP;
        slot = n;
        final long now = now();
        colours(false);
        root.removeAllViews();
        Kit.Frame f = Kit.frame(this, "Monk mode", this::notNow, Kit.action(this, Glyph.INFO, "What is Monk mode?", v -> new DBuilder(this).setTitle("Monk mode")
                .setMessage("Monk mode holds the whole phone: one calm screen with a timer, an hourglass or a candle, and a soft sound. "
                        + "It lasts until the slot ends, or for the time you choose when you start it yourself from the Home tab, 3 hours at most. "
                        + "There is no way out before then, and Back does nothing. Phone calls and emergency calls always work. "
                        + "A slot asks before every Monk mode starts. A new one can start 10 minutes after the last one ends.")
                .setPositiveButton("OK", null).show()));
        f.bar.getChildAt(0).setContentDescription(Lang.tr("Not now"));
        LinearLayout col = f.body;
        root.addView(f.root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(f.root);

        // what it is for: the slot (or a time of the person's own), and how long it holds
        final long end = n != null ? ZenRules.endMs(now, n.endMs) : MonkPlan.endOf(now, manualMs);
        LinearLayout card = Kit.twilight() ? Kit.hero(this, Ui.SURFACE) : Kit.card(this);
        LinearLayout line = Kit.line(this);
        line.addView(Kit.twilight() ? Kit.orb(this, Glyph.LOCK, Looks.strong(Ui.look, Ui.night, Looks.NIGHT), Ui.SURFACE, 48) : Kit.badge(this, Glyph.LOCK, 3));
        LinearLayout says = Kit.column(this);
        TextView slotT = Ui.display(this, n != null ? slotName(n.title, n.kind) : "Focus session", 22, ink);
        says.addView(slotT, Ui.wide(this, 0));
        TextView lasts = Ui.label(this, Tr.t("Holds your phone for") + " " + length(end - now) + " \u00B7 " + Tr.t("until") + " " + clock(end), 14, soft, false);
        Lang.keep(lasts);
        says.addView(lasts, Ui.wide(this, 2));
        LinearLayout.LayoutParams sl = Kit.grow();
        sl.setMarginStart(dp(14));
        line.addView(says, sl);
        card.addView(line, Ui.wide(this, 0));
        if (n != null && ZenRules.cut(now, n.endMs)) {
            card.addView(Ui.label(this, "Monk mode lasts 3 hours at most. The slot goes on after it.", 13, soft, false), Ui.wide(this, 12));
        }
        col.addView(card, Ui.wide(this, 4));

        // what else it needs, once: to hold the other apps too
        if (!StrongMode.hasUsage(this) || !StrongMode.hasOverlay(this)) {
            LinearLayout need = Kit.column(this);
            need.setPadding(dp(18), dp(18), dp(18), dp(18));
            need.setBackground(Ui.box(this, Kit.twilight() ? (Ui.night ? 0xFF5A3F00 : 0xFFFFDDA3) : Ui.AMBER_SOFT, 0, Kit.cardR()));
            LinearLayout nl = Kit.line(this);
            nl.setGravity(Gravity.TOP);
            nl.addView(new Glyph(this, Glyph.INFO, ink), new LinearLayout.LayoutParams(dp(24), dp(24)));
            LinearLayout nw = Kit.column(this);
            nw.addView(Ui.label(this, "To hold other apps too", 16, ink, true), Ui.wide(this, 0));
            nw.addView(Ui.label(this, "Without Usage access and Display over other apps, Monk mode still holds the home screen and Back, but another app can be opened from Recents.",
                    14.5f, ink, false), Ui.wide(this, 2));
            LinearLayout.LayoutParams ml = Kit.grow();
            ml.setMarginStart(dp(12));
            nl.addView(nw, ml);
            need.addView(nl, Ui.wide(this, 0));
            if (!StrongMode.hasUsage(this)) need.addView(Kit.answer(this, false, -1, "Allow Usage access", v -> UsageAccess.ask(this, true)), Ui.wide(this, 14));
            if (!StrongMode.hasOverlay(this)) need.addView(Kit.answer(this, false, -1, "Allow Display over other apps", v -> StrongMode.askOverlayExplained(this)), Ui.wide(this, 8));
            col.addView(need, Ui.wide(this, 12));
        }

        // how long (only when the person starts it themselves): quick lengths, until the next slot starts, or any minute from 1 to 180
        if (n == null) {
            manualLasts = lasts;
            col.addView(eyebrow("How long?"), Ui.wide(this, 20));
            long next = ZenClock.slotNow(this).nextStartMs;
            long[] choices = MonkPlan.choices(now, next);
            Glass.Flow lengths = new Glass.Flow(this, 8, Kit.sunrise() ? 8 : 0);
            for (int i = 0; i <= choices.length; i++) {   // the last one is "Custom"
                final boolean isCustom = i == choices.length;
                final long len = isCustom ? 0L : choices[i];
                boolean untilNext = !isCustom && next > 0 && Math.abs(len - (next - now)) < 60000L && len != 15 * 60000L && len != 30 * 60000L
                        && len != 3600000L && len != 7200000L && len != ZenRules.MAX_MS;
                String label = isCustom ? Lang.tr("Custom") : untilNext ? cap(Tr.t("until")) + " " + clock(next) : length(len);
                boolean on = isCustom ? customOn : !customOn && Math.abs(len - manualMs) < 1000L;
                lengths.addView(Kit.choice(this, label, on, -1, v -> {
                    if (isCustom) {
                        customOn = true;
                        customMin = (int) Math.max(MonkPlan.RUN_MIN, Math.min(MonkPlan.RUN_MAX, Math.round(manualMs / 60000.0)));
                        manualMs = customMin * 60000L;
                    } else {
                        customOn = false;
                        manualMs = len;
                    }
                    showSetup(null);
                }));
            }
            col.addView(lengths, Ui.wide(this, 6));
            if (customOn) col.addView(customRow(), Ui.wide(this, 12));
        }

        // the picture that shows the time
        col.addView(eyebrow("Focus visual"), Ui.wide(this, 20));
        Segmented pictures = new Segmented(this, ZenRules.VIS_NAMES);
        pictures.pick(visual, false);
        pictures.setListener(vis -> {
            visual = vis;
            ZenStore.choose(this, visual, soundId, volume, mute);
        });
        col.addView(pictures, Ui.wide(this, 8));

        // the sound
        col.addView(eyebrow("Ambient sound"), Ui.wide(this, 20));
        col.addView(soundControls(), Ui.wide(this, 6));

        // mute the notifications
        LinearLayout muteRow = Kit.line(this);
        muteRow.setPadding(dp(18), dp(14), dp(16), dp(14));
        muteRow.setBackground(Ui.box(this, Ui.SURFACE, 0, Kit.cardR()));
        LinearLayout words = Kit.column(this);
        words.addView(Ui.label(this, "Mute all notifications during Monk mode", 16, ink, Kit.sunrise()), Ui.wide(this, 0));
        words.addView(Ui.label(this, "Silence incoming calls, alerts, and distractions", 14, soft, false), Ui.wide(this, 1));
        LinearLayout.LayoutParams ww = Kit.grow();
        ww.setMarginEnd(dp(12));
        muteRow.addView(words, ww);
        final Switch sw = Ui.toggle(this, "", mute && ZenMute.hasAccess(this), null);
        sw.setContentDescription(Lang.tr("Mute all notifications during Monk mode"));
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
        col.addView(muteRow, Ui.wide(this, 20));

        // what is agreed to, said before the one filled button
        f.foot.setVisibility(View.VISIBLE);
        TextView info = Ui.label(this, Lang.tr("Monk mode keeps your timer visible in full-screen focus mode. There is no way out until it ends.") + " "
                + Lang.tr("A new Monk mode can start 10 minutes after the last one ends."), 13, soft, false);
        Lang.keep(info);
        info.setGravity(Gravity.CENTER);
        f.foot.addView(info, Ui.wide(this, 0));
        f.foot.addView(Kit.answer(this, true, Glyph.SEND, "Enter Monk mode", v -> sure(n)), Ui.wide(this, 10));   // n is null when the person started it from the Home tab
        f.foot.addView(Kit.link(this, "Not now", v -> notNow()), Ui.wide(this, 2));
        hideBars();
    }

    /** Rewrites "Holds your phone for ... until ..." for the length now chosen (the page is not drawn again, so a typed number keeps its keyboard). */
    private void updateManualLasts() {
        if (manualLasts == null) return;
        long now = now();
        long end = MonkPlan.endOf(now, manualMs);
        manualLasts.setText(Tr.t("Holds your phone for") + " " + length(end - now) + " \u00B7 " + Tr.t("until") + " " + clock(end));
    }

    /** The custom length: minus, a number to type (1 to 180), plus, and a slider under them. */
    private LinearLayout customRow() {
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
        field.setTextColor(ink);
        field.setTextSize(22f);
        field.setTypeface(Ui.words(true));
        field.setGravity(Gravity.CENTER);
        field.setSingleLine(true);
        field.setSelectAllOnFocus(true);
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
        field.setBackground(shape(Ui.SURFACE, Ui.MUTED, 12));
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
        TextView unit = tv("Minutes", 14f, soft, true);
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
        TextView t = tv(sign, 24f, ink, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(panel, edge, 24));
        t.setContentDescription(sign.equals("+") ? Lang.tr("More") : Lang.tr("Less"));
        return t;
    }

    private static String cap(String s) {
        return s == null || s.isEmpty() ? "" : s.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + s.substring(1);
    }

    private TextView eyebrow(String text) {
        TextView t = tv(text, 14f, soft, true);
        t.setPaddingRelative(dp(4), 0, 0, 0);
        return t;
    }

    /** The four sounds as chips, and a volume slider under them. Choosing one plays it at once, so it can be heard before entering. */
    private LinearLayout soundControls() {
        final LinearLayout box = Kit.column(this);
        final Glass.Flow chips = new Glass.Flow(this, 8, Kit.sunrise() ? 8 : 0);
        final boolean scene = phase == LIVE && visual != ZenRules.VIS_TIMER;
        final Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            chips.removeAllViews();
            for (int i = 0; i < ZenRules.SND_NAMES.length; i++) {
                final int id = i;
                final boolean on = i == soundId;
                View.OnClickListener click = v -> {
                    soundId = id;
                    ZenStore.choose(this, visual, soundId, volume, mute);
                    sound.play(soundId, volume);
                    paint[0].run();
                };
                if (!scene) {
                    chips.addView(Kit.choice(this, Lang.tr(ZenRules.SND_NAMES[i]), on, -1, click));
                    continue;
                }
                TextView c = tv(ZenRules.SND_NAMES[i], 14f, on ? onAccent : ink, true);   // over a dark scene
                c.setGravity(Gravity.CENTER);
                c.setMinHeight(dp(48));
                c.setPadding(dp(16), 0, dp(16), 0);
                c.setBackground(shape(on ? accent : panel, on ? accent : edge, 24));
                c.setOnClickListener(click);
                chips.addView(c);
            }
        };
        paint[0].run();
        box.addView(chips, Ui.wide(this, 0));
        LinearLayout vol = new LinearLayout(this);
        vol.setGravity(Gravity.CENTER_VERTICAL);
        vol.addView(tv("Volume", 14f, soft, true));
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
    /** The last question before a hold that nothing can end: for how long and until when, never more than 3 hours. */
    private void sure(final SlotNow n) {
        long now = now(), end = n != null ? ZenRules.endMs(now, n.endMs) : MonkPlan.endOf(now, manualMs);
        new DBuilder(this).setTitle("Start Monk mode?")
                .setMessage(length(end - now) + ", " + Lang.tr("until") + " " + clock(end) + ".\n\n" + Lang.tr("There is no way out before then, and no Pause. Calls and emergency calls always work.") + " " + Lang.tr("Monk mode never lasts more than 3 hours."))
                .setPositiveButton("Start", (d, w) -> enter(n)).setNegativeButton("Not now", null).show();
    }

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
        colours(visual != ZenRules.VIS_TIMER);
        root.removeAllViews();
        visualTabs.clear();

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(20), dp(18), dp(20), dp(18));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(col);

        col.addView(pillTag(StudyStore.isHold(this, st) ? "Monk hold" : "Monk mode"), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        titleText = tv(slotName(st.title, st.kind), 26f, ink, false);
        titleText.setTypeface(Ui.head());
        titleText.setGravity(Gravity.CENTER);
        titleText.setMaxLines(2);
        col.addView(titleText, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        subText = tv("", 14.5f, soft, false);
        subText.setGravity(Gravity.CENTER);
        col.addView(subText, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6));
        leftText = subText;

        stage = new FrameLayout(this);
        col.addView(stage, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        drawPicture();

        // the three pictures, and the sound
        LinearLayout seg = new LinearLayout(this);
        seg.setBackground(shape(visual == ZenRules.VIS_TIMER ? Ui.SURFACE : panel, edge, 28));
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        for (int i = 0; i < ZenRules.VIS_NAMES.length; i++) {
            final int vis = i;
            TextView t = tv(ZenRules.VIS_NAMES[i], 14f, ink, true);
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(v -> {
                if (visual == vis) return;
                visual = vis;
                st.visual = vis;
                if (StudyStore.isHold(this, st)) StudyStore.look(this, vis);
                ZenStore.save(this, st);
                ZenStore.choose(this, visual, soundId, volume, mute);
                buildLive();
                refreshLive(now());
            });
            visualTabs.add(t);
            seg.addView(t, new LinearLayout.LayoutParams(0, dp(48), 1f));
            boolean on = vis == visual;
            boolean own = visual == ZenRules.VIS_TIMER;   // in the theme the picked one has its tint; over a dark scene the light of the scene
            t.setTextColor(on && !own ? onAccent : ink);
            t.setBackground(on ? shape(own ? Ui.TONAL : accent, 0, 24) : null);
        }
        col.addView(seg, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        soundChip = tv("", 14f, ink, true);
        soundChip.setGravity(Gravity.CENTER);
        soundChip.setMinHeight(dp(48));
        soundChip.setPadding(dp(18), 0, dp(18), 0);
        soundChip.setBackground(shape(panel, edge, 24));
        soundChip.setOnClickListener(v -> soundPanel.setVisibility(soundPanel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        col.addView(soundChip, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12));
        drawSoundChip();
        soundPanel = new LinearLayout(this);
        soundPanel.setOrientation(LinearLayout.VERTICAL);
        soundPanel.setVisibility(View.GONE);
        soundPanel.addView(soundControls());
        col.addView(soundPanel, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        if (StudyStore.isHold(this, st)) company(col);

        // no exit: what holds, and the one thing that is always open
        TextView lock = tv(Tr.t("Locked until") + " " + clock(st.endMs) + " \u00B7 " + Tr.t("calls always work"), 14f, soft, false);
        lock.setGravity(Gravity.CENTER);
        col.addView(lock, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        LinearLayout emergency = Kit.line(this);
        emergency.setGravity(Gravity.CENTER);
        emergency.setMinimumHeight(dp(48));
        emergency.setPadding(dp(20), 0, dp(20), 0);
        int call = visual == ZenRules.VIS_TIMER ? Ui.TEAL_DARK : ink;
        emergency.setBackground(shape(0x00FFFFFF, soft, 24));
        emergency.addView(new Glyph(this, Glyph.CALL, call), new LinearLayout.LayoutParams(dp(18), dp(18)));
        emergency.addView(tv("Emergency call", 15f, call, true), Kit.start(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));
        emergency.setContentDescription(Lang.tr("Emergency call"));
        emergency.setOnClickListener(v -> emergencyCall());
        col.addView(emergency, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12));
        hideBars();
    }

    /** On a study hold: who studies too, from the group with the most lamps lit. */
    private void company(LinearLayout col) {
        CircleClient.Circle best = null;
        for (CircleClient.Circle c : CircleStore.circles(this)) if (c.shareLive && !c.paused && !c.names.isEmpty() && c.studying > 0 && (best == null || c.live > best.live)) best = c;
        if (best == null) return;
        TextView t = tv("", 14f, soft, false);
        int more = best.studying - best.names.size();
        t.setText(more > 0 ? String.join(", ", best.names) + " " + Lang.tr("and " + more + " more") + " " + Lang.tr("are studying too")
                : HallKit.names(best.names) + " " + Lang.tr(best.studying == 1 ? "is studying too" : "are studying too"));
        Lang.keep(t);
        t.setGravity(Gravity.CENTER);
        col.addView(t, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 10));
    }

    private void drawPicture() {
        stage.removeAllViews();
        View v = ZenViews.create(this, visual);
        ((ZenViews.Base) v).setSpan(st.startMs, st.endMs);
        pic = v;
        stage.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void drawSoundChip() {
        soundChip.setText("♪ " + Lang.tr(ZenRules.SND_NAMES[ZenRules.sound(soundId)]));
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

    /** The run is over. Free, with an ad ready: first "Well done", then the ad when the result is asked for, then the result. Otherwise all on one page. */
    private void showDone(final ZenRules.State s) {
        showDone(s, !MonkAd.ready(this));
    }

    private void showDone(final ZenRules.State s, final boolean result) {
        phase = DONE;
        StatusBar.unpin(this);
        st = s;
        colours(false);
        root.removeAllViews();
        h.removeCallbacks(tick);
        sound.stop();
        ZenMute.off(this, s.prevFilter);

        Kit.Frame f = Kit.frame(this, null, null);
        LinearLayout col = f.body;
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(f.root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Insets.pad(f.root);
        col.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));
        col.addView(Kit.mark(this, Glyph.CHECK, Looks.STUDY, Ui.T.bg));
        col.addView(pillTag("Monk mode complete"), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 18));
        TextView well = Ui.display(this, "Well done.", Kit.twilight() ? 34 : 30, ink);
        well.setGravity(Gravity.CENTER);
        col.addView(well, Ui.wide(this, 14));
        if (!result) {
            TextView sub = Ui.label(this, "Your time is up and your phone is open again.", 15, soft, false);
            sub.setGravity(Gravity.CENTER);
            col.addView(sub, Ui.wide(this, 6));
            col.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));
            f.foot.setVisibility(View.VISIBLE);
            f.foot.addView(Kit.answer(this, true, Glyph.CHART, "See my result", v -> {
                v.setEnabled(false);
                MonkAd.show(this, () -> {
                    if (!isFinishing() && !isDestroyed()) showDone(s, true);
                });
            }), Ui.wide(this, 0));
            TextView ad = Ui.label(this, "A short ad comes first. Pro has no ads.", 12, soft, false);
            ad.setGravity(Gravity.CENTER);
            f.foot.addView(ad, Ui.wide(this, 8));
            hideBars();
            return;
        }
        long total = s.totalMs();
        TextView sub = Ui.label(this, slotName(s.title, s.kind) + " \u00B7 " + clock(s.startMs) + " \u2013 " + clock(s.endMs) + "\n" + ZenRules.focused(Math.max(0L, total - s.awayMs)), 15, soft, false);
        Lang.keep(sub);
        sub.setGravity(Gravity.CENTER);
        col.addView(sub, Ui.wide(this, 6));

        LinearLayout chips = Kit.line(this);
        chips.addView(statChip(Glyph.PHONE, s.distractions + " " + Tr.t(s.distractions == 1 ? "distraction" : "distractions")));
        chips.addView(statChip(Glyph.TARGET, ZenRules.focusPercent(total, s.awayMs) + "% " + Tr.t("focus")));
        col.addView(chips, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 18));

        int[] todo = s.manual() ? null : todoCounts(s);
        if (todo != null && todo[1] > 0) {
            TextView t = tv(Tr.t("Slot to-dos completed") + ": " + todo[0] + " " + Tr.t("of") + " " + todo[1], 15f, ink, false);
            col.addView(t, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 20));
        }
        col.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        f.foot.setVisibility(View.VISIBLE);
        f.foot.addView(Kit.answer(this, true, Glyph.SEND, "Return to your day", v -> returnToDay()), Ui.wide(this, 0));
        BrandMark mark = new BrandMark(this);
        mark.setColors(Ui.MUTED, Ui.MUTED);
        f.foot.addView(mark, Ui.wide(this, 4));
        hideBars();
    }

    /** One number of the run, in an outlined chip with an icon. */
    private View statChip(int glyph, String text) {
        LinearLayout t = Kit.line(this);
        t.setMinimumHeight(dp(40));
        t.setPadding(dp(14), dp(6), dp(16), dp(6));
        t.setBackground(shape(0x00FFFFFF, soft, 12));
        t.addView(new Glyph(this, glyph, ink), new LinearLayout.LayoutParams(dp(18), dp(18)));
        t.addView(tv(text, 14f, ink, true), Kit.start(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.leftMargin = dp(4);
        p.rightMargin = dp(4);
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
