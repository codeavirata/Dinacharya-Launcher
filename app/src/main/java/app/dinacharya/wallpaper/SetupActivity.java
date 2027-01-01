package app.dinacharya.wallpaper;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The first-start setup, and "Features" in Settings. It starts by asking what the person wants Dinacharya to do: each feature is a card with
 * a small moving picture of it. Nothing is asked of the phone until a feature is chosen, and then only what that feature needs, one thing at a
 * time, each on a page that shows what it is for and says what happens without it. Every page can be skipped, and a feature that was left
 * unfinished can be finished later from Home or Settings.
 */
public class SetupActivity extends LangActivity {
    static final String PREF_SETUP_DONE = "setup_done";
    /** Set when the first-run setup has started, so that if it is cut short it is picked up again, not started over from the welcome. */
    static final String PREF_SETUP_BEGUN = "setup_begun";
    /** Opens on the steps of the features chosen so far (what is already allowed is skipped), as the way back into a setup that was cut short. */
    static final String EXTRA_RESUME = "resume";
    static final String EXTRA_REVIEW = "review";
    /** Opens straight on the steps of one feature (a number from {@link FeaturePlan}), without the list of features. */
    static final String EXTRA_FEATURE = "feature";

    private static final int PICK = 0, STEP = 1, DONE = 2;

    @Override
    protected int look() {
        return LOOK_OWN;
    }

    private FrameLayout content;
    private LinearLayout foot;
    private int mode = PICK;
    private boolean review;
    private int direct = -1;
    private boolean busy;
    /** True while the page is being built for a setup that is picked up again: no slide between pages, nothing to slide from. */
    private boolean instant;

    /** The setup that is open, so a second one (started from the home screen after Android's home app page) replaces it instead of piling up. */
    private static java.lang.ref.WeakReference<SetupActivity> live;

    private final boolean[] picked = new boolean[FeaturePlan.FEATURES];
    private final View[] cards = new View[FeaturePlan.FEATURES];
    private final Kit.Dot[] checks = new Kit.Dot[FeaturePlan.FEATURES];

    /** The things still to ask, in order, and who asked for each. */
    private final List<Integer> queue = new ArrayList<>();
    private final Map<Integer, Integer> owner = new HashMap<>();
    private int at;
    /** The step whose Android page was opened, so coming back can look at whether it was allowed. */
    private int launched = -1;
    private boolean tried;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        if (android.os.Build.VERSION.SDK_INT >= 33) {   // newer phones do not call onBackPressed for the back gesture
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);
        }
        review = getIntent().getBooleanExtra(EXTRA_REVIEW, false);
        direct = getIntent().getIntExtra(EXTRA_FEATURE, -1);
        if (direct >= FeaturePlan.FEATURES) direct = -1;
        SetupActivity before = live == null ? null : live.get();
        if (before != null && before != this && !before.isFinishing()) before.finish();
        live = new java.lang.ref.WeakReference<>(this);
        boolean resume = getIntent().getBooleanExtra(EXTRA_RESUME, false);
        if (!review && direct < 0) Store.prefs(this).edit().putBoolean(PREF_SETUP_BEGUN, true).apply();
        Ui.screen(this, Ui.nightNow(this));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.VERTICAL);
        foot.setPadding(dp(20), dp(8), dp(20), dp(14));
        root.addView(foot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Insets.pad(root);
        setContentView(root);

        if (direct >= 0) {
            picked[direct] = true;
            begin();
        } else if (resume && Features.chosenAny(this)) {
            int mask = Features.chosen(this);
            for (int f = 0; f < FeaturePlan.FEATURES; f++) picked[f] = FeaturePlan.has(mask, f);
            instant = true;
            begin();
            instant = false;
        } else {
            showPicker();
        }
    }

    @Override
    protected void onDestroy() {
        if (live != null && live.get() == this) live = null;
        super.onDestroy();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Ui.mode(Ui.nightNow(this));
        checkReturn();
    }

    /** Back from one of Android's pages: carry on if the step was allowed, otherwise say so and let the person try again or skip. */
    private void checkReturn() {
        if (mode != STEP || launched < 0 || busy) return;
        int step = launched;
        if (Permissions.isOk(this, step)) {
            launched = -1;
            tried = false;
            if (step == Permissions.WEATHER) SkyStore.onScreen(this);   // fetched now, so it is there when the setup is done
            advance();
        } else {
            tried = true;
            showStep(false);
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == Permissions.REQ_WALL) {
            WallpaperSetup.noteResult(this, result == RESULT_OK);
            // The wallpaper starts a moment after Android's preview closes: look again once it has.
            content.postDelayed(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (WallpaperSetup.lockOnly(this)) {
                    Lang.toast(this, "That set the lock screen only. Tap Set again and choose the home screen too.",
                            android.widget.Toast.LENGTH_LONG).show();
                }
                checkReturn();
            }, 1500);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (mode == STEP && direct < 0) {
            showPicker();
            return;
        }
        finishSetup();
    }

    // ------------------------------------------------------------------ pieces

    private LinearLayout body() {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(dp(20), dp(26), dp(20), dp(16));
        return b;
    }

    /** A block that takes the free room in a page and keeps what is in it in the middle of that room. */
    private LinearLayout middle(LinearLayout body) {
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(mid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return mid;
    }

    private void setPage(LinearLayout body) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(body, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.removeAllViews();
        content.addView(sv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Fluid Horizon has one accent (teal) for every feature; the other looks give each feature its own colour. */
    private static int tint(int own) {
        return Ui.fluid ? Ui.TEAL_DARK : own;
    }

    private TextView words(String s, float sp, int color) {
        TextView t = Ui.label(this, s, sp, color, false);
        t.setLineSpacing(0, 1.14f);
        return t;
    }

    /** The big pill at the bottom, in the colour of what is being asked. */
    private Button cta(String text, int accent, View.OnClickListener click) {
        if (Ui.fluid) {   // Fluid Horizon: one teal pill for every step
            return Ui.cta(this, text, click);
        }
        Button b = Ui.button(this, text, true, click);
        if (accent != 0) {
            b.setBackground(Ui.pressable(this, accent, 0, 26, 0x40000000));
            b.setTextColor(0xFF1B1405);
        }
        b.setMinHeight(dp(52));
        b.setMinimumHeight(dp(52));
        return b;
    }

    private TextView link(String text, int color, View.OnClickListener click) {
        TextView t = Ui.label(this, text, 15, color, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(12), dp(8), dp(12));
        t.setOnClickListener(click);
        return t;
    }

    private void setFoot(View... views) {
        foot.removeAllViews();
        for (View v : views) {
            foot.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    /** Fades the old page out and the new one in, with a short slide. */
    private void swap(final boolean forward, final Runnable build) {
        if (busy) return;
        busy = true;
        final float shift = dp(26) * (forward ? 1 : -1);
        content.animate().alpha(0f).translationX(-shift).setDuration(110).withEndAction(() -> {
            build.run();
            content.setTranslationX(shift);
            content.animate().alpha(1f).translationX(0f).setDuration(170).withEndAction(() -> busy = false).start();
        }).start();
    }

    // ------------------------------------------------------------------ which features

    private void showPicker() {
        mode = PICK;
        launched = -1;
        tried = false;
        LinearLayout body = body();
        LinearLayout top = Kit.line(this);
        LinearLayout where = Kit.pill(this, Glyph.LAYERS, review ? "Features" : "Step 1 of 2");
        top.addView(where);
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        if (!review) top.addView(Kit.link(this, "Skip", v -> finishSetup()));
        body.addView(top, Ui.wide(this, 0));
        TextView title = Ui.display(this, review ? "Add or fix a feature" : "What would you like Dinacharya to do?", Kit.twilight() ? 32 : 28, Ui.INK);
        title.setPaddingRelative(dp(4), 0, 0, 0);
        body.addView(title, Ui.wide(this, 12));
        TextView lead = words(review
                ? "Turn on a feature and Dinacharya asks only for what that feature needs."
                : "Choose only what you want. Dinacharya asks your phone for a permission only when a feature you choose needs it, and tells you why first.",
                15, Ui.INK);
        lead.setPaddingRelative(dp(4), 0, dp(4), 0);
        body.addView(lead, Ui.wide(this, 8));
        int[] order = {FeaturePlan.F_ALARMS, FeaturePlan.F_USAGE, FeaturePlan.F_FOCUS, FeaturePlan.F_HOME, FeaturePlan.F_QUIET};
        for (int i = 0; i < order.length; i++) body.addView(featureCard(order[i]), Ui.wide(this, i == 0 ? 18 : 10));
        setPage(body);
        updatePickerFoot();
    }

    private View featureCard(final int f) {
        final boolean ready = Features.ready(this, f);
        final int[] icons = {Glyph.ALARM, Glyph.CHART, Glyph.LOCK, Glyph.HOME, Glyph.MOON};   // in the order of the F_ numbers
        final int[] tints = {Looks.STUDY, Looks.AFFAIRS, Looks.NIGHT, Looks.OWN, Looks.REST};
        LinearLayout card = Kit.line(this);
        card.setGravity(Gravity.TOP);
        card.setPadding(dp(14), dp(16), dp(16), dp(16));
        card.addView(Kit.twilight() ? Kit.orb(this, icons[f], Looks.strong(Ui.look, Ui.night, tints[f]), Ui.SURFACE, 44)
                : Kit.badge(this, icons[f], Looks.ground(Ui.look, Ui.night, tints[f]), Looks.words(Ui.look, Ui.night, tints[f])));
        LinearLayout text = Kit.column(this);
        LinearLayout titleRow = Kit.line(this);
        titleRow.addView(Ui.label(this, Features.title(f), 17, Ui.INK, true), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        String badge = ready ? "On" : (f == FeaturePlan.F_ALARMS ? "Start here" : null);
        if (badge != null) titleRow.addView(Ui.label(this, badge, 13, Ui.TEAL_DARK, true), Kit.start(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12));
        text.addView(titleRow, Ui.wide(this, 0));
        text.addView(words(Features.tagline(f), 15, DaySky.alpha(Ui.INK, 0.86f)), Ui.wide(this, 3));
        String asks = Features.asks(f);
        if (!asks.isEmpty() && !ready) text.addView(Ui.label(this, Lang.tr("Asks for") + ": " + asks, 13, DaySky.alpha(Ui.INK, 0.8f), false), Ui.wide(this, 8));
        LinearLayout.LayoutParams tl = Kit.grow();
        tl.setMarginStart(dp(12));
        tl.setMarginEnd(dp(10));
        card.addView(text, tl);
        Kit.Dot check = new Kit.Dot(this);
        check.set(ready);
        card.addView(check);
        checks[f] = check;
        cards[f] = card;
        paintCard(f);
        if (!ready) {
            card.setFocusable(true);
            card.setOnClickListener(v -> toggle(f));
        }
        return card;
    }

    private void paintCard(int f) {
        if (cards[f] == null) return;
        boolean ready = Features.ready(this, f);
        cards[f].setBackground(ready ? Kit.corners(this, Ui.SURFACE, Kit.cardR(), Kit.cardR(), Kit.cardR(), Kit.cardR()) : Kit.pickable(this, picked[f]));
        cards[f].setSelected(picked[f]);
        if (checks[f] != null) checks[f].set(ready || picked[f]);
    }

    private void toggle(int f) {
        picked[f] = !picked[f];
        paintCard(f);
        updatePickerFoot();
    }

    private int pickedCount() {
        int n = 0;
        for (boolean p : picked) if (p) n++;
        return n;
    }

    private void updatePickerFoot() {
        int n = pickedCount();
        String label = n == 0 ? (review ? "Close" : "Skip for now") : n == 1 ? "Set up 1 feature" : "Set up " + n + " features";
        Button main = cta(label, 0, v -> {
            if (pickedCount() == 0) finishSetup();
            else begin();
        });
        TextView note = Ui.label(this, "You can add or change any feature later in Settings.", 13, Ui.MUTED, false);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, dp(10), 0, 0);
        setFoot(main, note);
    }

    // ------------------------------------------------------------------ the steps

    /** The features are chosen: remember them and start on what they need. */
    private void begin() {
        List<Integer> chosen = new ArrayList<>();
        for (int f = 0; f < FeaturePlan.FEATURES; f++) if (picked[f]) chosen.add(f);
        int mask = 0;
        owner.clear();
        queue.clear();
        for (int f : chosen) {
            mask |= FeaturePlan.bit(f);
            for (int s : Features.needs(f)) {
                if (!owner.containsKey(s)) owner.put(s, f);
            }
        }
        Features.choose(this, mask);
        if (!review && direct < 0 && !instant) Telemetry.log(this, TelemetryRules.FEATURES_CHOSEN);
        final int sdk = Build.VERSION.SDK_INT;
        int[] arr = new int[chosen.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = chosen.get(i);
        for (int s : FeaturePlan.queue(arr, sdk, AlarmHealth.knownPhoneMaker())) {
            if (FeaturePlan.automatic(s)) {
                Permissions.request(this, s);   // only switches something on inside the app: no page, nothing asked of the phone
            } else if (!Permissions.isOk(this, s)) {
                queue.add(s);
            }
        }
        at = 0;
        launched = -1;
        tried = false;
        if (queue.isEmpty()) {
            mode = DONE;
            if (direct >= 0 || instant) showDone();
            else swap(true, this::showDone);
        } else if (direct >= 0 || instant) {
            showStep(true);
        } else {
            swap(true, () -> showStep(true));
        }
    }

    private void advance() {
        at++;
        launched = -1;
        tried = false;
        if (at >= queue.size()) swap(true, this::showDone);
        else swap(true, () -> showStep(true));
    }

    private void showStep(boolean fresh) {
        mode = STEP;
        final int step = queue.get(at);
        final int f = owner.containsKey(step) ? owner.get(step) : 0;
        final int accent = tint(Features.stepAccent(step));
        LinearLayout body = body();

        // where we are, then one thing: what it is, why, and what happens next
        LinearLayout where = Kit.pill(this, stepGlyph(step), "");
        TextView whereWords = (TextView) where.getTag();
        Lang.keep(whereWords);
        whereWords.setText(Lang.tr("Setup") + " \u00B7 " + Lang.tr((at + 1) + " of " + queue.size()));
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wl.gravity = Gravity.CENTER_HORIZONTAL;
        body.addView(where, wl);

        LinearLayout mid = middle(body);
        mid.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        View mark = Kit.mark(this, stepGlyph(step), Looks.STUDY, Ui.T.bg);
        ((LinearLayout.LayoutParams) mark.getLayoutParams()).topMargin = dp(20);
        mid.addView(mark);
        TextView title = Ui.display(this, Features.stepTitle(step), Kit.twilight() ? 32 : 28, Ui.INK);
        title.setGravity(Gravity.CENTER);
        mid.addView(title, Ui.wide(this, 24));
        TextView why = words(Features.stepWhy(step), 16, Ui.INK);
        why.setGravity(Gravity.CENTER);
        mid.addView(why, Ui.wide(this, 12));
        // what Android will show next, so the page that opens after the button is no surprise
        LinearLayout next = Kit.line(this);
        next.setPadding(dp(16), dp(14), dp(16), dp(14));
        next.setBackground(Ui.box(this, Ui.SURFACE, 0, Kit.cardR() - 4));
        next.addView(new Glyph(this, Glyph.INFO, Ui.TEAL_DARK), new LinearLayout.LayoutParams(dp(24), dp(24)));
        LinearLayout.LayoutParams nl = Kit.grow();
        nl.setMarginStart(dp(14));
        next.addView(words(Features.stepNext(step), 14.5f, Ui.INK), nl);
        mid.addView(next, Ui.wide(this, 24));
        if (tried) {
            TextView hint = words("Not allowed yet. You can try again, or skip this for now.", 14, Ui.AMBER);
            hint.setPadding(dp(12), dp(9), dp(12), dp(9));
            hint.setBackground(Ui.box(this, Ui.AMBER_SOFT, 0, 14));
            mid.addView(hint, Ui.wide(this, 14));
        }
        final String extra = Features.stepExtra(this, step);
        if (extra != null) {
            TextView more = Ui.label(this, extra, 14, accent, true);
            more.setGravity(Gravity.CENTER);
            more.setMinHeight(dp(48));
            more.setOnClickListener(v -> Permissions.requestExtra(this, step));
            mid.addView(more, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        setPage(body);

        Button main = cta(tried ? "Try again" : Features.stepAction(step), accent, v -> {
            launched = step;
            Permissions.request(this, step);
            // asked for something that needs no Android page (it is already on): carry on
            if (Permissions.isOk(this, step) && step != Permissions.WALLPAPER) checkReturn();
        });
        TextView skip = link(FeaturePlan.optional(step) ? "Skip this one" : "Not now", Ui.TEAL_DARK, v -> {
            launched = -1;
            advanceSkipping();
        });
        setFoot(main, skip);
    }

    /** The picture of a step. */
    private static int stepGlyph(int step) {
        switch (step) {
            case FeaturePlan.S_NOTIF: return Glyph.BELL;
            case FeaturePlan.S_ALARMS_ON:
            case FeaturePlan.S_EXACT: return Glyph.ALARM;
            case FeaturePlan.S_FULLSCREEN: return Glyph.LOCK;
            case FeaturePlan.S_USAGE: return Glyph.CHART;
            case FeaturePlan.S_BATTERY:
            case FeaturePlan.S_MAKER: return Glyph.SHIELD;
            case FeaturePlan.S_HOME: return Glyph.HOME;
            case FeaturePlan.S_WALLPAPER: return Glyph.WALL;
            case FeaturePlan.S_WEATHER: return Glyph.SUN;
            case FeaturePlan.S_OVERLAY: return Glyph.LAYERS;
            default: return Glyph.MOON;
        }
    }

    private void advanceSkipping() {
        tried = false;
        advance();
    }

    // ------------------------------------------------------------------ all set

    private void showDone() {
        mode = DONE;
        LinearLayout body = body();
        int n = pickedCount();
        LinearLayout mid = middle(body);
        mid.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        View mark = Kit.mark(this, n == 0 ? Glyph.SUN : Glyph.CHECK, Looks.STUDY, Ui.T.bg);
        ((LinearLayout.LayoutParams) mark.getLayoutParams()).topMargin = dp(36);
        mid.addView(mark);
        TextView title = Ui.display(this, n == 0 ? "Nothing to set up yet" : "Your features are ready", Kit.twilight() ? 32 : 28, Ui.INK);
        title.setGravity(Gravity.CENTER);
        mid.addView(title, Ui.wide(this, 24));
        TextView said = words(n == 0
                ? "That is fine. Add any feature later from Settings, and Dinacharya asks only for what it needs then."
                : "Here is what you chose. Anything that still needs a setting can be finished now or later.", 16, Ui.INK);
        said.setGravity(Gravity.CENTER);
        mid.addView(said, Ui.wide(this, 10));
        if (n > 0) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(6), dp(16), dp(6));
            card.setBackground(Ui.box(this, Ui.SURFACE, 0, Kit.cardR()));
            boolean first = true;
            for (int f = 0; f < FeaturePlan.FEATURES; f++) {
                if (!picked[f]) continue;
                final int feature = f;
                boolean ready = Features.ready(this, f);
                if (!first) card.addView(Ui.rule(this), Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, dp(1), 2));
                first = false;
                card.addView(Ui.statusRow(this, Features.title(f), ready ? "Ready" : "Needs one more setting", ready, "Finish", () -> {
                    for (int g = 0; g < picked.length; g++) picked[g] = g == feature;
                    begin();
                }));
            }
            mid.addView(card, Ui.wide(this, 16));
        }
        setPage(body);
        setFoot(cta(review || direct >= 0 ? "Done" : "Continue", 0, v -> finishSetup()));
    }

    private void finishSetup() {
        if (!Store.prefs(this).getBoolean(PREF_SETUP_DONE, false)) RoutineGuard.setupFinished(this);   // a day to arrange the routine first
        Store.prefs(this).edit().putBoolean(PREF_SETUP_DONE, true).apply();
        if (!review && direct < 0) {
            Telemetry.log(this, TelemetryRules.SETUP_DONE);
            // First time: on to the tour, which ends in the dashboard. (If the tour was already seen, straight to the dashboard.)
            try {
                if (!Store.prefs(this).getBoolean(LauncherActivity.PREF_TOUR_DONE, false)) {
                    startActivity(new Intent(this, TourActivity.class).putExtra(TourActivity.EXTRA_FIRST_RUN, true));
                } else {
                    startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_OPEN, "ready"));
                }
            } catch (RuntimeException e) {
                CrashLog.note(this, "setup to tour", e);
            }
        }
        finish();
    }
}
