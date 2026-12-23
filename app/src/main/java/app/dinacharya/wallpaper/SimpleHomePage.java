package app.dinacharya.wallpaper;

import android.content.Intent;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The Home tab in Simple mode: the wallpaper (a preview, and the way to change it), what is still needed to make this the home screen,
 * and how the home screen is used. No day, no slots, no alarms. The Routine style keeps its own Home tab, unchanged.
 */
final class SimpleHomePage extends Page {
    private LinearLayout setupBox;
    private TextView nameLine;
    private PosterView preview;
    private LinearLayout monkBox;
    private AdSlot adSlot;

    SimpleHomePage(MainActivity host) {
        super(host);
    }

    @Override
    String hint() {
        return AppMode.about(AppMode.SIMPLE);
    }

    @Override
    void build(LinearLayout body) {
        TextView title = Ui.display(a, "Your calm home", Ui.modern ? 26 : 30, Ui.INK);
        if (Ui.modern) title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        body.addView(title);
        body.addView(Ui.label(a, AppMode.about(AppMode.SIMPLE), 14, Ui.MUTED, false), Ui.wide(a, 2));

        setupBox = new LinearLayout(a);
        setupBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(setupBox, Ui.wide(a, 8));

        LinearLayout card = Ui.section(a, body, "Wallpaper", null);
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int pw = Math.min((int) (dm.widthPixels * 0.56f), a.dp(250));
        int ph = (int) (pw * (dm.heightPixels / (float) dm.widthPixels));
        preview = new PosterView(a);
        preview.setElevation(a.dp(3));
        LinearLayout.LayoutParams plp = Ui.lp(a, pw, ph, 12);
        plp.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(preview, plp);
        nameLine = Ui.label(a, "", 15, Ui.INK, true);
        nameLine.setGravity(Gravity.CENTER);
        card.addView(nameLine, Ui.wide(a, 12));
        card.addView(Ui.button(a, "Change wallpaper", true, v -> a.startActivity(new Intent(a, CalmGalleryActivity.class))), Ui.wide(a, 12));

        monkBox = new LinearLayout(a);
        monkBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(monkBox, Ui.wide(a, 4));

        LinearLayout how = Ui.section(a, body, "Home screen", "How it works");
        how.addView(Ui.label(a, "Tap a name to open the app. Hold it to change or rename it.", 14, Ui.INK, false), Ui.wide(a, 8));
        how.addView(Ui.label(a, "Swipe up for all your apps.", 14, Ui.INK, false), Ui.wide(a, 6));
        how.addView(Ui.label(a, "Swipe down for your notifications.", 14, Ui.INK, false), Ui.wide(a, 6));
        how.addView(Ui.label(a, "Tap the time to come back here.", 14, Ui.INK, false), Ui.wide(a, 6));
        how.addView(Ui.label(a, "Hold an empty place for the launcher settings.", 14, Ui.INK, false), Ui.wide(a, 6));

        adSlot = new AdSlot(a, R.string.admob_banner_id, a::openPro);
        body.addView(adSlot, Ui.wide(a, 16));
        a.addFooter(body);
    }

    @Override
    void refresh() {
        if (!built()) return;
        String id = CalmStore.chosen(a);
        CalmCatalog.Scene s = CalmCatalog.builtIn(id);
        CalmCatalog.Entry e = s == null ? CalmStore.entry(a, id) : null;
        nameLine.setText(Lang.tr(s != null ? s.name : e != null ? e.name : CalmCatalog.builtIn(CalmCatalog.DEFAULT_ID).name));
        preview.invalidate();
        MonkRow.fill(a, monkBox);
        refreshSetup();
    }

    /** What is still needed for this to be the home screen: shown only while something is missing. */
    private void refreshSetup() {
        setupBox.removeAllViews();
        try {
            if (HomeRole.lostNow(a)) {
                LinearLayout card = Ui.section(a, setupBox, "Home app", "Dinacharya is not your home app");
                card.addView(Ui.label(a, "The Home button opens another launcher now. One tap puts Dinacharya back.", 13, Ui.MUTED, false), Ui.wide(a, 4));
                card.addView(Ui.button(a, "Make it my home app", true, v -> HomeRole.request(a)), Ui.wide(a, 12));
            }
            java.util.List<Integer> todo = Features.unfinished(a);
            if (todo.isEmpty()) return;
            LinearLayout card = Ui.section(a, setupBox, "Setup", "One more setting");
            boolean first = true;
            for (final int f : todo) {
                card.addView(Ui.statusRow(a, Features.title(f), Features.lacking(a, f), false, "Finish", () -> a.startActivity(
                        new Intent(a, SetupActivity.class).putExtra(SetupActivity.EXTRA_REVIEW, true).putExtra(SetupActivity.EXTRA_FEATURE, f))),
                        Ui.wide(a, first ? 8 : 2));
                first = false;
            }
        } catch (RuntimeException ex) {
            CrashLog.note(a, "simple home setup", ex);
        }
    }

    @Override
    void destroy() {
        if (adSlot != null) adSlot.release();
    }
}
