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
        Ui.screen(this, Ui.nightNow(this));
        buildFluid();
        Telemetry.log(this, TelemetryRules.SETUP_STARTED);
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    /** The welcome in Fluid Horizon: a sunrise, the name and one line, three plain promises on a card, and one button. */
    private void buildFluid() {
        Kit.Frame f = Kit.frame(this, null, null);
        LinearLayout root = f.root, col = f.body;

        // the language, top right, before anything else, so the welcome and the setup read in it
        LinearLayout lang = Kit.line(this);
        lang.setMinimumHeight(dp(48));
        lang.setPadding(dp(14), 0, dp(12), 0);
        lang.setBackground(new android.graphics.drawable.InsetDrawable(Ui.pressable(this, 0x00FFFFFF, Ui.MUTED, 12, Ui.RIPPLE), 0, dp(4), 0, dp(4)));
        lang.addView(new Glyph(this, Glyph.GLOBE, Ui.INK), new LinearLayout.LayoutParams(dp(18), dp(18)));
        lang.addView(Ui.label(this, LanguageDialog.summary(this), 14, Ui.INK, true), Kit.start(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8));
        lang.addView(new Glyph(this, Glyph.CHEVRON_DOWN, Ui.INK), Kit.start(this, dp(16), dp(16), 8));
        lang.setOnClickListener(v -> LanguageDialog.show(this, Ui.dialogTheme()));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.END;
        col.addView(lang, lp);

        // a small picture of what the home screen will be
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(212), ViewGroup.LayoutParams.WRAP_CONTENT);
        dl.gravity = Gravity.CENTER_HORIZONTAL;
        dl.topMargin = dp(8);
        col.addView(dayPicture(), dl);

        LinearLayout tag = Kit.pill(this, Glyph.SUN, "No app clutter. Just your day.");
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tl.gravity = Gravity.CENTER_HORIZONTAL;
        tl.topMargin = dp(16);
        col.addView(tag, tl);
        TextView name = Ui.display(this, "Dinacharya Minimalist Launcher", 26, Ui.INK);
        name.setGravity(Gravity.CENTER);
        col.addView(name, Ui.wide(this, 10));

        LinearLayout list = Kit.column(this);
        String[] promises = {"All your apps stay safe. Swipe up anytime.", "Your routine stays private on your phone.", "Switch back to your old home screen anytime."};
        int[] icons = {Glyph.SWIPE_UP, Glyph.SHIELD, Glyph.HOME};
        for (int i = 0; i < 3; i++) list.addView(Kit.row(this, Kit.badge(this, icons[i], i), promises[i], null, null), Ui.wide(this, 0));
        Kit.dressRows(list);
        col.addView(list, Ui.wide(this, 18));

        f.foot.setVisibility(android.view.View.VISIBLE);
        f.foot.addView(Kit.answer(this, true, Glyph.SEND, "Get started", v -> start()), Ui.wide(this, 0));
        TextView note = Ui.label(this, "It takes about a minute. Every step can be skipped.", 13, Ui.INK, false);
        note.setGravity(Gravity.CENTER);
        f.foot.addView(note, Ui.wide(this, 10));
        BrandMark mark = new BrandMark(this);
        mark.setColors(Ui.MUTED, Ui.MUTED);
        col.addView(mark, Ui.wide(this, 14));
        Insets.pad(root);
        setContentView(root);
    }

    /** A day as the home screen shows it, small: the time, the date, and four slots with the one going on lit. */
    private android.view.View dayPicture() {
        LinearLayout p = Kit.column(this);
        p.setPadding(dp(16), dp(14), dp(16), dp(16));
        android.graphics.drawable.GradientDrawable g = Kit.corners(this, Ui.SURFACE, 28, 28, 28, 28);
        g.setStroke(dp(1), Ui.LINE);
        p.setBackground(g);
        LinearLayout time = Kit.line(this);
        time.setGravity(Gravity.BOTTOM);
        time.addView(Ui.display(this, "7:42", 34, Ui.INK));
        time.addView(Ui.label(this, "AM", 14, Ui.INK, false), Kit.start(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 4));
        p.addView(time, Ui.wide(this, 0));
        p.addView(Ui.label(this, java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM", Lang.locale())), 13, Ui.INK, false), Ui.wide(this, 2));
        String[] names = {"Wake up", "Yoga & pranayama", "GS study", "Lunch"}, times = {"6:00", "6:45", "7:40", "12:25"};
        int[] types = {Looks.OWN, Looks.EXERCISE, Looks.STUDY, Looks.MEAL};
        for (int i = 0; i < 4; i++) {
            LinearLayout r = Kit.line(this);
            r.setMinimumHeight(dp(27));
            r.setPadding(dp(10), dp(4), dp(10), dp(4));
            r.setBackground(Ui.box(this, i == 2 ? (Kit.twilight() ? Ui.T.now : Ui.TONAL) : DaySky.alpha(Ui.LINE, 0.4f), 0, 9));
            android.view.View dot = new android.view.View(this);
            dot.setBackground(Ui.box(this, Looks.strong(Ui.look, Ui.night, types[i]), 0, 4));
            r.addView(dot, new LinearLayout.LayoutParams(dp(7), dp(7)));
            TextView t = Ui.label(this, names[i], 12.5f, Ui.INK, i == 2);
            t.setSingleLine(true);
            LinearLayout.LayoutParams nl = Kit.grow();
            nl.setMarginStart(dp(8));
            r.addView(t, nl);
            r.addView(Ui.label(this, times[i], 12.5f, Ui.INK, false));
            p.addView(r, Ui.wide(this, i == 0 ? 10 : 4));
        }
        p.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        return p;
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
