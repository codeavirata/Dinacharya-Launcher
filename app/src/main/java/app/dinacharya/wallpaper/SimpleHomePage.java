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
    private android.view.View removeAds;

    SimpleHomePage(MainActivity host) {
        super(host);
    }

    @Override
    String hint() {
        return AppMode.about(AppMode.SIMPLE);
    }

    @Override
    void build(LinearLayout body) {
        if (Kit.twilight()) body.addView(Kit.pill(a, Glyph.SUN, "Simple"), Ui.wrap(a, 0));
        TextView title = Ui.display(a, "Your calm home", Kit.twilight() ? 32 : Kit.clean() ? 24 : 28, Ui.INK);
        title.setPaddingRelative(a.dp(4), 0, 0, 0);
        body.addView(title, Ui.wide(a, Kit.twilight() ? 10 : 4));
        TextView about = Ui.label(a, AppMode.about(AppMode.SIMPLE), 15, Ui.INK, false);
        about.setPaddingRelative(a.dp(4), 0, a.dp(4), 0);
        body.addView(about, Ui.wide(a, 4));

        setupBox = new LinearLayout(a);
        setupBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(setupBox, Ui.wide(a, 8));

        // the wallpaper as the home screen shows it: the top of the screen, with the time, across the page
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        final int pw = dm.widthPixels - a.dp(32), whole = (int) (pw * (dm.heightPixels / (float) dm.widthPixels));
        android.widget.FrameLayout frame = new android.widget.FrameLayout(a);
        frame.setBackground(Ui.box(a, Ui.SURFACE, 0, 28));
        frame.setClipToOutline(true);
        preview = new PosterView(a);
        frame.addView(preview, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, whole));
        frame.setOnClickListener(v -> a.startActivity(new Intent(a, CalmGalleryActivity.class)));
        frame.setContentDescription(Lang.tr("Change wallpaper"));
        body.addView(frame, Ui.lp(a, ViewGroup.LayoutParams.MATCH_PARENT, a.dp(300), 14));
        LinearLayout under = Kit.line(a);
        LinearLayout words = Kit.column(a);
        nameLine = Ui.label(a, "", 17, Ui.INK, true);
        words.addView(nameLine, Ui.wide(a, 0));
        words.addView(Ui.label(a, "Calm wallpapers for your home screen", 14, Ui.MUTED, false), Ui.wide(a, 0));
        LinearLayout.LayoutParams wl = Kit.grow();
        wl.setMarginStart(a.dp(4));
        wl.setMarginEnd(a.dp(12));
        under.addView(words, wl);
        TextView change = Ui.label(a, "Change wallpaper", 15, Ui.INK, true);
        change.setGravity(Gravity.CENTER);
        change.setMinHeight(a.dp(48));
        change.setPadding(a.dp(20), 0, a.dp(20), 0);
        change.setBackground(Ui.pressable(a, Ui.TONAL, 0, 24, Ui.RIPPLE));
        change.setOnClickListener(v -> a.startActivity(new Intent(a, CalmGalleryActivity.class)));
        under.addView(change);
        body.addView(under, Ui.wide(a, 14));

        monkBox = new LinearLayout(a);
        monkBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(monkBox, Ui.wide(a, 4));
        adSlot = new AdSlot(a, AdSlot.FLOW, R.string.admob_banner_id, 0);
        body.addView(adSlot, Ui.wide(a, 0));

        body.addView(Kit.over(a, "How it works"), Ui.wide(a, 24));
        LinearLayout how = Kit.column(a);
        String[] lines = {"Swipe up for all your apps.", "Swipe down for your notifications.", "Tap a name to open the app. Hold it to change or rename it.",
                "Tap the time to come back here.", "Hold an empty place for the launcher settings."};
        int[] icons = {Glyph.SWIPE_UP, Glyph.DOWNLOAD, Glyph.LIST, Glyph.CLOCK, Glyph.GEAR};
        for (int i = 0; i < lines.length; i++) how.addView(Kit.row(a, Kit.badge(a, icons[i], i), lines[i], null, null), Ui.wide(a, 0));
        Kit.dressRows(how);
        body.addView(how, Ui.wide(a, 10));

        removeAds = AdSlot.removeAds(a, a::openPro);
        body.addView(removeAds, Ui.wide(a, 16));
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
        adSlot.refresh();
        removeAds.setVisibility(Ads.wanted(a) ? android.view.View.VISIBLE : android.view.View.GONE);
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
            if (todo.isEmpty()) {
                android.view.View sky = setupBox.getChildCount() == 0 ? HomePage.skyOffer(a, this::refreshSetup) : null;
                if (sky != null) setupBox.addView(sky, Ui.wide(a, 6));
                return;
            }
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
