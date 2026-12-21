package app.dinacharya.wallpaper;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * What the app's icon opens. The very first time it is a proper welcome (the picture of the home screen, one sentence, a
 * "Get started" button) that leads to the setup, then the tour, then the dashboard. After that the icon goes straight to
 * the dashboard. The home screen itself has no icon: it is what Android shows when you press Home, and it never shows up
 * in the list of recent apps, so Dinacharya appears there once (the dashboard).
 */
public class WelcomeActivity extends LangActivity {

    @Override
    protected int look() {
        return LOOK_OWN;
    }

    private static final int WHITE = 0xFFF1F3F2;
    private static final int SOFT = 0xFFB8C7C5;
    private static final int TEAL = 0xFFFFC66B;

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        int step = FirstRun.next(Store.prefs(this).getBoolean(SetupActivity.PREF_SETUP_DONE, false),
                Store.prefs(this).getBoolean(LauncherActivity.PREF_TOUR_DONE, false),
                Store.prefs(this).getBoolean(SetupActivity.PREF_SETUP_BEGUN, false));
        try {
            if (step == FirstRun.SETUP) {
                startActivity(new Intent(this, SetupActivity.class).putExtra(SetupActivity.EXTRA_RESUME, true));
                finish();
                return;
            }
            if (step == FirstRun.DASHBOARD) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
                return;
            }
            if (step == FirstRun.TOUR) {
                startActivity(new Intent(this, TourActivity.class).putExtra(TourActivity.EXTRA_FIRST_RUN, true));
                finish();
                return;
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "welcome hand-off", e);
            finish();
            return;
        }
        boolean night = Ui.nightNow(this);
        if (Ui.fluid) {   // Fluid Horizon: the welcome is always on the light, white-card look
            Ui.screen(this, false);
            buildFluid();
            return;
        }
        Ui.screen(this, true);   // night glass
        build();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Typeface.create("sans-serif-medium", Typeface.BOLD) : Typeface.create("sans-serif", Typeface.NORMAL));
        return t;
    }

    /** One line with a small dot in front of it. */
    private View promise(String s) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        View dot = new View(this);
        dot.setBackground(Ui.box(this, TEAL, 0, 4));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(8), dp(8));
        dl.topMargin = dp(8);
        dl.rightMargin = dp(12);
        row.addView(dot, dl);
        TextView t = text(s, 15, WHITE, false);
        t.setLineSpacing(dp(2), 1f);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rl.topMargin = dp(8);
        row.setLayoutParams(rl);
        return row;
    }

    /** The welcome in Fluid Horizon: a sunrise, the name and one line, three plain promises on a card, and one button. */
    private void buildFluid() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(24), dp(20), dp(24), dp(8));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // the language, top right, before anything else, so the welcome and the setup read in it
        TextView lang = Ui.label(this, "\uD83C\uDF10  " + LanguageDialog.summary(this) + "  \u25BE", 14, Ui.INK, false);
        lang.setPadding(dp(14), dp(8), dp(14), dp(8));
        lang.setBackground(Ui.pressable(this, Ui.SURFACE, Ui.EDGE, 20, Ui.RIPPLE));
        lang.setOnClickListener(v -> LanguageDialog.show(this, Ui.dialogTheme()));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.END;
        col.addView(lang, lp);

        col.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));
        Glyph emblem = new Glyph(this, Glyph.SUNRISE, Ui.TEAL_DARK);   // a sunrise, drawn: the same on every phone
        emblem.setBackground(Ui.box(this, 0xFFE6F4F1, 0, 38));
        emblem.setPadding(dp(18), dp(18), dp(18), dp(18));
        emblem.setContentDescription(Lang.tr("Dinacharya Launcher"));
        col.addView(emblem, new LinearLayout.LayoutParams(dp(76), dp(76)));
        TextView name = Ui.label(this, "Dinacharya Launcher", 28, Ui.INK, true);
        name.setGravity(Gravity.CENTER);
        col.addView(name, Ui.wide(this, 20));
        TextView tag = Ui.label(this, "No app clutter. Just your day.", 16, Ui.MUTED, false);
        tag.setGravity(Gravity.CENTER);
        col.addView(tag, Ui.wide(this, 6));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(10), dp(18), dp(16));
        card.setBackground(Ui.box(this, Ui.SURFACE, Ui.EDGE, Ui.cardRadius()));
        for (String s : new String[]{"All your apps stay safe \u2014 swipe up anytime", "Your routine stays private on your phone.",
                "Switch back to your old home screen anytime."}) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView tick = Ui.label(this, "\u2713", 13, Ui.ON_FILL, true);
            tick.setGravity(Gravity.CENTER);
            tick.setBackground(Ui.box(this, Ui.TEAL, 0, 12));
            row.addView(tick, new LinearLayout.LayoutParams(dp(24), dp(24)));
            TextView t = Ui.label(this, s, 15, Ui.INK, false);
            t.setPadding(dp(12), 0, 0, 0);
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(row, Ui.wide(this, 12));
        }
        col.addView(card, Ui.wide(this, 28));
        col.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.VERTICAL);
        foot.setPadding(dp(24), dp(8), dp(24), dp(4));
        foot.addView(Ui.cta(this, "Get started", v -> start()),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView note = Ui.label(this, "It takes about a minute. Every step can be skipped.", 13, Ui.MUTED, false);
        note.setGravity(Gravity.CENTER);
        foot.addView(note, Ui.wide(this, 10));
        BrandMark mark = new BrandMark(this);
        mark.setColors(Ui.MUTED, Ui.MUTED);
        foot.addView(mark, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(foot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Insets.pad(root);
        setContentView(root);
    }

    private void build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(28), dp(24), dp(8));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView eyebrow = text("DINACHARYA", 13, TEAL, true);
        eyebrow.setLetterSpacing(0.14f);
        col.addView(eyebrow);

        FrameLayout stage = new FrameLayout(this);
        int stageH = Math.min(dp(300), (int) (getResources().getDisplayMetrics().heightPixels * 0.38f));
        TourArt art = new TourArt(this);
        art.setPage(TourArt.HOME);
        stage.addView(art, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, stageH);
        sp.topMargin = dp(12);
        col.addView(stage, sp);

        TextView title = text("Welcome to Dinacharya Minimalist Launcher", 28, WHITE, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = dp(20);
        col.addView(title, tp);

        TextView body = text("A calm home screen made from your daily routine: your whole day, live, with nothing else on it. "
                + "Alarms that ask, a pause or a lock for the apps that pull you away, and a report on how each day went.", 16, SOFT, false);
        body.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(10);
        col.addView(body, bp);

        // Three plain promises, so nothing here feels like a leap: the apps are still there, the data stays, and it can be undone.
        LinearLayout promises = new LinearLayout(this);
        promises.setOrientation(LinearLayout.VERTICAL);
        promises.addView(promise("All your apps are still there. Swipe up on the home screen for the list."));
        promises.addView(promise("Your routine and reports stay on your phone. No sign-up is needed."));
        promises.addView(promise("You can switch back to your old home screen any time."));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.topMargin = dp(18);
        col.addView(promises, pp);

        col.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.VERTICAL);
        foot.setPadding(dp(24), dp(8), dp(24), dp(4));
        foot.addView(Ui.button(this, "Get started", true, v -> start()),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView note = text("It takes about a minute. Every step can be skipped.", 13, SOFT, false);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.topMargin = dp(10);
        foot.addView(note, np);
        // the language can be chosen before anything else, so the welcome and the setup read in it
        TextView langLabel = text("Language", 12, SOFT, false);
        langLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ll.topMargin = dp(8);
        foot.addView(langLabel, ll);
        TextView langLink = text(LanguageDialog.summary(this), 14, TEAL, true);
        langLink.setGravity(Gravity.CENTER);
        langLink.setPadding(dp(8), dp(6), dp(8), dp(8));
        langLink.setOnClickListener(v -> LanguageDialog.show(this, R.style.GlassDialogNight));
        foot.addView(langLink, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        BrandMark mark = new BrandMark(this);
        mark.setColors(TEAL, SOFT);
        foot.addView(mark, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(foot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Insets.pad(root);
        setContentView(root);
    }

    /** On to the setup. This screen is finished with, so Back from the setup does not return to it. */
    private void start() {
        try {
            startActivity(new Intent(this, ChooseActivity.class));   // the style first (Simple or Routine), then what that style needs
            finish();
        } catch (RuntimeException e) {
            CrashLog.note(this, "welcome start", e);
        }
    }
}
