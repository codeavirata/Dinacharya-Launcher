package app.dinacharya.wallpaper;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** The Settings tab: a menu, and one page per group of settings. */
final class SettingsPage extends Page {
    static final int MENU = -1, LOOK = 0, ALARMS = 1, PERMISSIONS = 2, HELP = 3, ABOUT = 4, GUIDE = 5, COLOURS = 6;
    /** The page to come back to when the screen is rebuilt in the other colours (the person is still on it). */
    private static int reopen = MENU;
    private int open = takeReopen();
    private PosterView preview;
    /** The choice of background on the "Home screen look" page; its previews are drawn again when the colours change. */
    private BackgroundPicker bgPicker;
    private LinearLayout swatchBox;
    private Button accessBtn;
    private TextView accessNote;

    SettingsPage(MainActivity host) {
        super(host);
    }

    private static int takeReopen() {
        int page = reopen;
        reopen = MENU;
        return page;
    }

    @Override
    String hint() {
        return "Nothing here is final. Alarms, locks and the home screen each have their own section, and each can be changed or switched off.";
    }

    @Override
    void build(LinearLayout body) {
        show(open);
    }

    @Override
    void refresh() {
        if (!built()) return;
        if (open == ALARMS || open == PERMISSIONS) a.extras.refresh();
        if (open == PERMISSIONS) show(PERMISSIONS);
        if (open == LOOK) {
            refreshAccess();
            if (liveCaption != null) liveCaption.setText(lookCaption());   // the background may have been changed
        }
    }

    @Override
    boolean onBack() {
        if (open == MENU) return false;
        show(MENU);
        return true;
    }

    /** Opens one settings page (or the menu). */
    void open(int which) {
        view();
        show(which);
    }

    private void show(int which) {
        open = which;
        body.removeAllViews();
        if (scroll != null) scroll.scrollTo(0, 0);
        try {
            switch (which) {
                case LOOK: look(); break;
                case ALARMS: alarms(); break;
                case PERMISSIONS: permissions(); break;
                case HELP: help(); break;
                case GUIDE: guide(); break;
                case ABOUT: about(); break;
                case COLOURS: colours(); break;
                default: menu(); break;
            }
        } catch (RuntimeException e) {
            // A page that cannot be drawn leaves a note and the way back; it never closes the app.
            CrashLog.note(a, "settings page " + which, e);
            try {
                body.removeAllViews();
                if (which != MENU) header("Settings");
                body.addView(a.note("This page could not be drawn. Go back and open it again. If it stays like this, open Settings, "
                        + "then Help and problem report, and send the details."), Ui.wide(a, 8));
            } catch (RuntimeException ignored) {
                // nothing more to show
            }
        }
    }

    /** Runs what a row or button of Settings does; if that fails the app stays open, the cause is written down and the person is told. */
    private void run(Runnable action, String what) {
        try {
            action.run();
        } catch (RuntimeException e) {
            CrashLog.note(a, "settings: " + what, e);
            a.toastText("That could not be opened. The details are under Settings, Help and problem report.");
        }
    }

    // ------------------------------------------------------------------ menu

    private void menu() {
        title("Settings", null);
        try {
            proCard();
        } catch (RuntimeException e) {
            CrashLog.note(a, "settings pro card", e);
        }
        if (Ui.modern) {
            menuFluid();
            return;
        }
        final boolean simple = a.simpleMode();
        LinearLayout style = Ui.section(a, body, "Style", null);
        itemValue(style, Glyph.SUNRISE, "Style", AppMode.about(a.simpleMode() ? AppMode.SIMPLE : AppMode.ROUTINE),
                AppMode.title(a.simpleMode() ? AppMode.SIMPLE : AppMode.ROUTINE), this::chooseStyle);
        LinearLayout home = Ui.section(a, body, "Home screen", null);
        a.mark("homeapp", home);   // for the guided walkthrough
        homeValue(home, Glyph.HOME, "Home app", "Make it your home app, and the wallpaper. You can switch back to your old one any time",
                homeAppValue(), LauncherSettingsActivity.SEC_HOME, "home");
        if (simple) itemValue(home, Glyph.PALETTE, "Wallpaper", "Calm wallpapers for your home screen", calmName(), this::openCalm);
        else itemValue(home, Glyph.PALETTE, "Home screen look", "Colours, clock, phone use, spacing", lookValue(), () -> show(LOOK));
        homeItem(home, Glyph.GEAR, "Shortcut", "What swiping left and right opens", LauncherSettingsActivity.SEC_HOME, "swipes");
        homeItem(home, Glyph.CHART, "App list", "Colours, text size and the keyboard in the list of all apps", LauncherSettingsActivity.SEC_HOME, "list");
        homeItem(home, Glyph.PERSON, "Hidden apps", "Apps kept out of the list of all apps", LauncherSettingsActivity.SEC_HOME, "hidden");
        LinearLayout focus = Ui.section(a, body, "Focus and locks", null);
        homeItem(focus, Glyph.TARGET, "App pauses", "A short wait before apps open", LauncherSettingsActivity.SEC_FOCUS, "pauses");
        homeItem(focus, Glyph.SHIELD, "Locked apps", "Lock apps for a time", LauncherSettingsActivity.SEC_FOCUS, "locks");
        if (!simple) {   // these two belong to the day's slots
            homeItem(focus, Glyph.BELL, "Library and Quiet mode", "Library mode, and quiet rules for the ringer", LauncherSettingsActivity.SEC_FOCUS, "quiet");
            homeItem(focus, Glyph.ROUTINE, "Phone use in slots", "See when you pick up the phone during a slot", LauncherSettingsActivity.SEC_FOCUS, "use");
        }
        LinearLayout card2 = Ui.section(a, body, "Alarms and phone", null);
        if (!simple) item(card2, Glyph.BELL, "Alarms", "On or off, test alarm, phone checklist", ALARMS);
        item(card2, Glyph.SHIELD, "Permissions", "What the app may do, and why", PERMISSIONS);
        LinearLayout general = Ui.section(a, body, "General", null);
        itemAction(general, Glyph.GLOBE, "Language", languageSummary(),
                () -> LanguageDialog.show(a, Ui.dialogTheme()));
        item(general, Glyph.PALETTE, "App theme", coloursName(Ui.chosenColours(a)), COLOURS);
        if (!simple) {   // the tour and the walkthrough show the day, the slots and the alarms
            itemAction(general, Glyph.HELP, "Take the tour", "A short walk through what the app does",
                    () -> a.startActivity(new Intent(a, TourActivity.class)));
            itemAction(general, Glyph.TARGET, "Guided walkthrough", "Step by step, on your own screens", a::startWalkthrough);
            a.mark("walkrow", general.getChildAt(general.getChildCount() - 1));   // for the guided walkthrough
        }
        itemAction(general, Glyph.SHIELD, "Features", "Choose what Dinacharya does. It asks your phone only for what each feature needs",
                () -> a.startActivity(new Intent(a, SetupActivity.class).putExtra(SetupActivity.EXTRA_REVIEW, true)));
        itemAction(general, Glyph.PERSON, "Invite friends", "Share your code. You and your friend get free Pro days", () -> a.startActivity(new Intent(a, InviteActivity.class)));
        LinearLayout card3 = Ui.section(a, body, "Support", null);
        item(card3, Glyph.INFO, "Feature guide", "Every feature, and how to set it up", GUIDE);
        item(card3, Glyph.HELP, "Help and problem report", "How things work, send or copy a report", HELP);
        try {
            if (Ads.wanted(a) && Ads.get().privacyOptionsRequired()) {
                itemAction(card3, Glyph.SHIELD, "Ad privacy choices", "Change what you agreed to for ads",
                        () -> Ads.get().showPrivacyOptions(a));
            }
        } catch (RuntimeException e) {
            CrashLog.note(a, "settings ad privacy row", e);
        }
        itemAction(card3, Glyph.MAIL, "Send feedback", "Ideas, problems or questions, to the developer by email", this::feedback);
        itemAction(card3, Glyph.STAR, "Rate Dinacharya", "Give it a rating on Google Play", () -> RateApp.open(a));
        itemAction(card3, Glyph.UPLOAD, "App updates", "Look for a new version on Google Play", () -> AppUpdate.checkNow(a));
        item(card3, Glyph.INFO, "About", "Version and developer", ABOUT);
        a.addFooter(body);
    }

    // ------------------------------------------------------------------ the menu of Fluid Horizon

    private static final int V_NONE = 0, V_PLAIN = 1, V_TEAL = 2, V_GREEN = 3, V_AMBER = 4;

    /** A group of the menu: its small label above and a card with a hairline under each row. */
    private LinearLayout group(String label) {
        LinearLayout card = Ui.section(a, body, label, null);
        card.setPadding(0, a.dp(2), 0, a.dp(2));
        return card;
    }

    private Runnable openHome(final int section, final String card) {
        return () -> a.startActivity(new Intent(a, LauncherSettingsActivity.class)
                .putExtra(LauncherSettingsActivity.EXTRA_SECTION, section)
                .putExtra(LauncherSettingsActivity.EXTRA_CARD, card));
    }

    /** "2 groups active" when locked groups are in force right now, otherwise nothing. */
    private String groupsValue() {
        try {
            LauncherConfig cfg = LauncherStore.load(a);
            int open = Pro.open(a);
            int n = 0;
            for (LauncherConfig.Group g : cfg.groups) if (LockRules.active(cfg, g, open)) n++;
            return n == 0 ? "" : n == 1 ? "1 group active" : n + " groups active";
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** What the Alarms row says: Off, "On · Checklist ready", or what is still to fix. */
    private String[] alarmsValue() {
        try {
            Routine r = a.routine();
            if (!r.alarmOn) return new String[]{"Off", String.valueOf(V_PLAIN)};
            int todo = 0;
            for (AlarmHealth.Item it : AlarmHealth.check(a, r)) if (it.id != AlarmHealth.ON && it.state == AlarmHealth.NEEDED) todo++;
            return todo == 0 ? new String[]{"On \u00B7 Checklist ready", String.valueOf(V_GREEN)}
                    : new String[]{"On \u00B7 " + todo + (todo == 1 ? " thing to fix" : " things to fix"), String.valueOf(V_AMBER)};
        } catch (RuntimeException e) {
            return new String[]{"", String.valueOf(V_NONE)};
        }
    }

    /**
     * The Settings menu in Fluid Horizon: four groups, a row for each place, and the rows that only led to one more page folded into the
     * page they belong to (App colours in the look picker, Hidden apps in the shortcuts, Features in Permissions, the tour in the guide).
     */
    private void menuFluid() {
        final boolean simple = a.simpleMode();
        LinearLayout style = group("Style");
        int mode = simple ? AppMode.SIMPLE : AppMode.ROUTINE;
        row(style, Glyph.SUNRISE, "Style", AppMode.about(mode), AppMode.title(mode), V_TEAL, this::chooseStyle);
        LinearLayout home = group("Home screen");
        a.mark("homeapp", home);   // for the guided walkthrough
        boolean def = false;
        try {
            def = HomeRole.isDefault(a);
        } catch (RuntimeException ignored) {
            // not known: shown as not set
        }
        row(home, Glyph.HOME, "Home app", null, def ? "Dinacharya" : "Not set", def ? V_TEAL : V_AMBER, openHome(LauncherSettingsActivity.SEC_HOME, "home"));
        if (simple) row(home, Glyph.PALETTE, "Wallpaper", null, calmName(), V_PLAIN, this::openCalm);
        else row(home, Glyph.PALETTE, "Home screen look", null, lookValue(), V_PLAIN, () -> show(LOOK));
        if (simple) row(home, Glyph.PERSON, "Home screen apps", null, null, V_NONE, openHome(LauncherSettingsActivity.SEC_HOME, "names"));
        row(home, Glyph.GRID, "Shortcuts & app list", null, null, V_NONE, openHome(LauncherSettingsActivity.SEC_HOME, "swipes"));

        LinearLayout focus = group("Focus and locks");
        String held = groupsValue();
        row(focus, Glyph.LOCK, "Focus and locks", null, held, held.isEmpty() ? V_NONE : V_TEAL,
                openHome(LauncherSettingsActivity.SEC_FOCUS, null));

        LinearLayout phone = group("Alarms and phone");
        String[] al = alarmsValue();
        if (!simple) row(phone, Glyph.ALARM, "Alarms", null, al[0], Integer.parseInt(al[1]), () -> show(ALARMS));
        row(phone, Glyph.SHIELD, "Permissions & features", null, null, V_NONE, () -> show(PERMISSIONS));

        LinearLayout general = group("General");
        row(general, Glyph.GLOBE, "Language", null, languageSummary(), V_PLAIN, () -> LanguageDialog.show(a, Ui.dialogTheme()));
        if (!simple) {
            row(general, Glyph.WAND, "Guided walkthrough", null, null, V_NONE, a::startWalkthrough);
            a.mark("walkrow", general.getChildAt(general.getChildCount() - 1));   // for the guided walkthrough
        }
        row(general, Glyph.GIFT, "Invite friends", null, "Earn Pro", V_AMBER, () -> a.startActivity(new Intent(a, InviteActivity.class)));
        row(general, Glyph.INFO, "Feature guide", null, null, V_NONE, () -> show(GUIDE));
        row(general, Glyph.HELP, "Help and problem report", null, null, V_NONE, () -> show(HELP));
        try {
            if (Ads.wanted(a) && Ads.get().privacyOptionsRequired()) {
                row(general, Glyph.SHIELD, "Ad privacy choices", null, null, V_NONE, () -> Ads.get().showPrivacyOptions(a));
            }
        } catch (RuntimeException e) {
            CrashLog.note(a, "settings ad privacy row", e);
        }
        row(general, Glyph.MAIL, "Send feedback", null, null, V_NONE, this::feedback);
        row(general, Glyph.STAR, "Rate Dinacharya", null, null, V_NONE, () -> RateApp.open(a));
        row(general, Glyph.UPLOAD, "App updates", null, AppUpdate.label(a), V_PLAIN, () -> AppUpdate.checkNow(a));
        row(general, Glyph.INFO, "About", null, null, V_NONE, () -> show(ABOUT));
        a.addFooter(body);
    }

    /** The name of the wallpaper in use (Simple). */
    private String calmName() {
        try {
            String id = CalmStore.chosen(a);
            CalmCatalog.Scene sc = CalmCatalog.builtIn(id);
            if (sc != null) return sc.name;
            CalmCatalog.Entry en = CalmStore.entry(a, id);
            return en != null ? en.name : "";
        } catch (RuntimeException e) {
            return "";
        }
    }

    private void openCalm() {
        a.startActivity(new Intent(a, CalmGalleryActivity.class));
    }

    /** Asks before switching between Simple and Routine, and says what changes (and that nothing is deleted). */
    private void chooseStyle() {
        final boolean toSimple = !a.simpleMode();
        final int target = toSimple ? AppMode.SIMPLE : AppMode.ROUTINE;
        try {
            new DBuilder(a)
                    .setTitle(toSimple ? "Switch to Minimalist only?" : "Switch to Minimalist with routine?")
                    .setMessage(toSimple
                            ? "A calm wallpaper and a quiet home screen. Alarms, slots and day reports are set aside, not deleted: switch back and your routine "
                            + "is as you left it."
                            : "Your day in slots, with alarms that ask and a report on how it went. Your routine is as you left it. "
                            + "Alarms ring only if you have switched them on.")
                    .setPositiveButton("Switch", (d, w) -> a.switchMode(target))
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (RuntimeException e) {
            CrashLog.note(a, "settings style", e);
        }
    }

    /** "Dinacharya" when it is the home app, "Not set" when it is not. */
    private String homeAppValue() {
        try {
            return HomeRole.isDefault(a) ? "Dinacharya" : "Not set";
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** The look of the home screen in two words: its background and whether it is light, night or auto. */
    private String lookValue() {
        try {
            int look = DayBackground.effective(a);
            Routine r = a.routine();
            String mode = r.theme == Routine.THEME_NIGHT ? "Night" : r.theme == Routine.THEME_LIGHT ? "Light" : "Auto";
            return DaySky.NAMES[look] + " \u00B7 " + mode;
        } catch (RuntimeException e) {
            return "";
        }
    }

    private void homeValue(LinearLayout parent, int icon, String title, String sub, String value, final int section, final String card) {
        itemValue(parent, icon, title, sub, value, () -> a.startActivity(new Intent(a, LauncherSettingsActivity.class)
                .putExtra(LauncherSettingsActivity.EXTRA_SECTION, section)
                .putExtra(LauncherSettingsActivity.EXTRA_CARD, card)));
    }

    /** A row with a short value on the right (a pill when the value is a name, plain words when it is a pair). With the other colours, the long line stays under the title. */
    private void itemValue(LinearLayout parent, int icon, String title, String sub, String value, final Runnable action) {
        if (!Ui.modern || value == null || value.isEmpty()) {
            itemAction(parent, icon, title, value == null || value.isEmpty() ? sub : value + ". " + sub, action);
            return;
        }
        row(parent, icon, title, null, value, action);
    }

    private String languageSummary() {
        try {
            return LanguageDialog.summary(a);
        } catch (RuntimeException e) {
            CrashLog.note(a, "settings language summary", e);
            return "";
        }
    }

    /** A line that opens one of the home and focus settings pages, with the card for this line open. */
    private void homeItem(LinearLayout parent, int icon, String title, String sub, final int section, final String card) {
        itemAction(parent, icon, title, sub, () -> a.startActivity(new Intent(a, LauncherSettingsActivity.class)
                .putExtra(LauncherSettingsActivity.EXTRA_SECTION, section)
                .putExtra(LauncherSettingsActivity.EXTRA_CARD, card)));
    }

    private void item(LinearLayout parent, int icon, String title, String sub, final int target) {
        itemAction(parent, icon, title, sub, () -> show(target));
    }

    private void itemAction(LinearLayout parent, int icon, String title, String sub, final Runnable action) {
        row(parent, icon, title, sub, null, action);
    }

    /**
     * One line of a settings card: an icon, the title, a line under it (not in Fluid Horizon, where a row is one line of at least 48dp
     * and the long explanation is on the page it opens) or a short value on the right, and a chevron.
     */
    private void row(LinearLayout parent, int icon, String title, String sub, String value, final Runnable action) {
        row(parent, icon, title, sub, value, -1, action);
    }

    /** The same with the look of the value chosen: V_PLAIN words, or a teal, green or amber pill. */
    private void row(LinearLayout parent, int icon, String title, String sub, String value, int kind, final Runnable action) {
        boolean compact = Ui.modern;
        if (compact && parent.getChildCount() > 0) {   // a hairline between two rows of a card
            parent.addView(Ui.rule(a), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(a.dp(compact ? 56 : 0));
        row.setPadding(a.dp(compact ? 16 : 4), a.dp(compact ? 8 : 10), a.dp(compact ? 12 : 4), a.dp(compact ? 8 : 10));
        row.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, compact ? 0 : 14, Ui.RIPPLE));
        Glyph g = new Glyph(a, icon, compact ? Ui.MUTED : Ui.TEAL_DARK);
        if (!compact) {
            g.setBackground(Ui.box(a, Ui.TONAL, 0, 14));
            g.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(8));
        }
        row.addView(g, new LinearLayout.LayoutParams(a.dp(compact ? 26 : 42), a.dp(compact ? 26 : 42)));
        LinearLayout words = new LinearLayout(a);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(a.dp(compact ? 16 : 14), 0, a.dp(6), 0);
        TextView name = Ui.label(a, title, 16, Ui.INK, !compact);
        words.addView(name);
        if (sub != null && !sub.isEmpty() && !compact) words.addView(Ui.label(a, sub, 13, Ui.MUTED, false), Ui.wide(a, 1));
        else if (sub != null && !sub.isEmpty() && value == null) words.addView(Ui.label(a, sub, 13, Ui.MUTED, false), Ui.wide(a, 1));
        row.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null && !value.isEmpty()) {
            if (kind < 0) kind = value.indexOf('\u00B7') < 0 && value.length() < 18 ? V_TEAL : V_PLAIN;
            boolean pill = kind >= V_TEAL;
            int ink = Ui.MUTED, fill = 0;
            if (kind == V_TEAL) {
                ink = Ui.TEAL_DARK;
                fill = Ui.ACCENT_SOFT;
            } else if (kind == V_GREEN) {
                ink = Ui.night ? 0xFF5BC57F : 0xFF15803D;
                fill = Ui.night ? 0xFF1D322B : 0xFFDCFCE7;
            } else if (kind == V_AMBER) {
                ink = Ui.night ? 0xFFF0B048 : 0xFFB45309;
                fill = Ui.night ? 0xFF37301E : 0xFFFEF3C7;
            }
            TextView v = Ui.label(a, value, compact ? 14 : 13, ink, false);
            if (pill) {
                v.setPadding(a.dp(12), a.dp(5), a.dp(12), a.dp(5));
                v.setBackground(Ui.box(a, fill, 0, 999));
            }
            LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            vl.rightMargin = a.dp(6);
            // the value stands at the end of the line while both fit on it; with large text or longer words it goes under the title
            float have = a.getResources().getDisplayMetrics().widthPixels - a.dp(32 + 16 + 26 + 16 + 6 + 6 + 22 + 12);
            float need = name.getPaint().measureText(Lang.tr(title)) + v.getPaint().measureText(Lang.tr(value)) + a.dp(pill ? 32 : 8);
            if (compact && need > have) words.addView(v, Ui.wrap(a, 4));
            else row.addView(v, vl);
        }
        row.addView(new Glyph(a, Glyph.CHEVRON, Ui.MUTED), new LinearLayout.LayoutParams(a.dp(22), a.dp(22)));
        row.setOnClickListener(v -> run(action, title));
        parent.addView(row, Ui.wide(a, compact ? 0 : 2));
    }

    /** "‹ Settings" and the page title. */
    private void header(String title) {
        if (Ui.modern) {   // Fluid Horizon: a back arrow and the title on one line
            LinearLayout bar = new LinearLayout(a);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            TextView arrow = Ui.back(a, "Settings", v -> show(MENU));
            bar.addView(arrow, new LinearLayout.LayoutParams(a.dp(48), a.dp(48)));
            TextView t = Ui.label(a, title, 26, Ui.INK, true);
            t.setPadding(a.dp(6), 0, 0, 0);
            bar.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            body.addView(bar, Ui.wide(a, 0));
            return;
        }
        TextView back = Ui.label(a, "‹  Settings", 15, Ui.TEAL_DARK, true);
        back.setPadding(a.dp(4), a.dp(8), a.dp(12), a.dp(8));
        back.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
        back.setOnClickListener(v -> show(MENU));
        body.addView(back, Ui.wrap(a, 0));
        body.addView(Ui.display(a, title, 30, Ui.INK), Ui.wide(a, 6));
    }

    // ------------------------------------------------------------------ app colours

    private static String coloursName(int which) {
        return which == Ui.COLOURS_SYSTEM ? "System default" : which == Ui.COLOURS_PAPER ? "Light" : which == Ui.COLOURS_LEMON ? "Lemon"
                : which == Ui.COLOURS_FLUID ? "Fluid Horizon" : "Dark";
    }

    /** Four tiles, each a small picture of the app in its colours: Dark (Graphite & Amber), Light (White & Black), Lemon (Lemon & Black) and System default. */
    private void colours() {
        header("App theme");
        body.addView(a.note("Choose how the whole app looks. System default follows your phone's dark mode. "
                + "The wallpaper has its own Light, Night and Auto look, under Home screen look."), Ui.wide(a, 4));
        int[] order = {Ui.COLOURS_FLUID, Ui.COLOURS_GRAPHITE, Ui.COLOURS_PAPER, Ui.COLOURS_LEMON, Ui.COLOURS_SYSTEM};
        for (int r = 0; r < 3; r++) {   // two by two, the last one alone
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 2; c++) {
                int at = r * 2 + c;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c == 0) lp.rightMargin = a.dp(5); else lp.leftMargin = a.dp(5);
                if (at < order.length) row.addView(coloursTile(order[at]), lp);
                else row.addView(new View(a), lp);
            }
            body.addView(row, Ui.wide(a, r == 0 ? 12 : 10));
        }
    }

    /** The small picture of the app in one look: the ground, a card that stands out, a glass card, and two chips. */
    private View coloursMini(boolean paper) {
        return coloursMini(paper ? 1 : 0);
    }

    /** {@code look}: 0 Graphite & Amber, 1 White & Black, 2 Lemon & Black. */
    private View coloursMini(int look) {
        boolean paper = look == 1;
        if (look == 3 || look == 4) {   // Fluid Horizon, night (3) and day (4): a flat canvas, a card with a hairline, a teal pill
            boolean day = look == 4;
            LinearLayout mini = new LinearLayout(a);
            mini.setOrientation(LinearLayout.VERTICAL);
            mini.setPadding(a.dp(7), a.dp(7), a.dp(7), a.dp(7));
            mini.setBackground(Ui.box(a, day ? 0xFFF5F6F8 : 0xFF0B0C0E, day ? 0xFFE5E7EB : 0xFF22252A, 12));
            View hero = new View(a);
            hero.setBackground(Ui.box(a, day ? 0xFFFFFFFF : 0xFF14171A, day ? 0xFFE5E7EB : 0xFF22252A, 8));
            mini.addView(hero, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, a.dp(30)));
            View card = new View(a);
            card.setBackground(Ui.box(a, day ? 0xFFFFFFFF : 0xFF14171A, day ? 0xFFE5E7EB : 0xFF22252A, 8));
            mini.addView(card, Ui.lp(a, ViewGroup.LayoutParams.MATCH_PARENT, a.dp(20), 6));
            View bar = new View(a);
            bar.setBackground(Ui.box(a, day ? 0xFF0F766E : 0xFF2DD4BF, 0, 8));
            mini.addView(bar, Ui.lp(a, a.dp(46), a.dp(12), 7));
            return mini;
        }
        if (look == 2) {
            LinearLayout mini = new LinearLayout(a);
            mini.setOrientation(LinearLayout.VERTICAL);
            mini.setPadding(a.dp(7), a.dp(7), a.dp(7), a.dp(7));
            mini.setBackground(Ui.box(a, 0xFFFFFFFF, 0xFFECECEF, 12));
            View hero = new View(a);
            hero.setBackground(Ui.box(a, 0xFFF5F27E, 0, 8));
            mini.addView(hero, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, a.dp(30)));
            View card = new View(a);
            card.setBackground(Ui.box(a, 0xFFDDE6FC, 0, 8));
            mini.addView(card, Ui.lp(a, ViewGroup.LayoutParams.MATCH_PARENT, a.dp(20), 6));
            View bar = new View(a);
            bar.setBackground(Ui.box(a, 0xFF0E0E10, 0, 8));
            mini.addView(bar, Ui.lp(a, ViewGroup.LayoutParams.MATCH_PARENT, a.dp(14), 7));
            return mini;
        }
        LinearLayout mini = new LinearLayout(a);
        mini.setOrientation(LinearLayout.VERTICAL);
        mini.setPadding(a.dp(7), a.dp(7), a.dp(7), a.dp(7));
        GradientDrawable ground = new GradientDrawable(GradientDrawable.Orientation.TL_BR, paper
                ? new int[]{0xFFF8F8F6, 0xFFEDEDEA, 0xFFDEDEDA} : new int[]{0xFF2E2D33, 0xFF1B1B20, 0xFF0C0C0F});
        ground.setCornerRadius(a.dp(12));
        mini.setBackground(ground);
        View hero = new View(a);
        hero.setBackground(paper ? Ui.box(a, 0xFF111111, 0, 8) : Ui.box(a, 0x38FFFFFF, 0x40FFFFFF, 8));
        mini.addView(hero, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, a.dp(30)));
        View card = new View(a);
        card.setBackground(paper ? Ui.box(a, 0xFFFFFFFF, 0x1A000000, 8) : Ui.box(a, 0x1FFFFFFF, 0x2BFFFFFF, 8));
        mini.addView(card, Ui.lp(a, ViewGroup.LayoutParams.MATCH_PARENT, a.dp(20), 6));
        LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        View on = new View(a);
        on.setBackground(Ui.box(a, paper ? 0xFF111111 : 0xFFFFB84D, 0, 6));
        chips.addView(on, new LinearLayout.LayoutParams(a.dp(24), a.dp(12)));
        View off = new View(a);
        off.setBackground(Ui.box(a, paper ? 0x1F000000 : 0x33FFFFFF, 0, 6));
        LinearLayout.LayoutParams offLp = new LinearLayout.LayoutParams(a.dp(24), a.dp(12));
        offLp.leftMargin = a.dp(5);
        chips.addView(off, offLp);
        mini.addView(chips, Ui.wrap(a, 7));
        return mini;
    }

    private View coloursTile(final int which) {
        boolean sel = Ui.chosenColours(a) == which;
        LinearLayout tile = new LinearLayout(a);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(10));
        tile.setBackground(ring(Ui.SURFACE, sel ? Ui.TEAL : Ui.LINE, 18, sel ? 2.5f : 1));
        tile.setClickable(true);
        if (which == Ui.COLOURS_SYSTEM) {   // half dark, half light
            LinearLayout split = new LinearLayout(a);
            split.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            split.addView(coloursMini(false), half);
            LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            half2.leftMargin = a.dp(3);
            split.addView(coloursMini(true), half2);
            tile.addView(split, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, a.dp(100)));
        } else {
            if (which == Ui.COLOURS_FLUID) {   // night and day side by side
                LinearLayout split = new LinearLayout(a);
                split.setOrientation(LinearLayout.HORIZONTAL);
                split.addView(coloursMini(3), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                LinearLayout.LayoutParams h2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                h2.leftMargin = a.dp(3);
                split.addView(coloursMini(4), h2);
                tile.addView(split, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, a.dp(100)));
            } else tile.addView(coloursMini(which == Ui.COLOURS_LEMON ? 2 : which == Ui.COLOURS_PAPER ? 1 : 0),
                    new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, a.dp(100)));
        }
        String name = coloursName(which);
        LinearLayout title = new LinearLayout(a);
        title.setOrientation(LinearLayout.HORIZONTAL);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.addView(Ui.label(a, name, 14, Ui.INK, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (sel) title.addView(Ui.label(a, "✓", 14, Ui.TEAL_DARK, true));
        tile.addView(title, Ui.wide(a, 9));
        tile.addView(Ui.label(a, which == Ui.COLOURS_SYSTEM ? "Follows your phone" : which == Ui.COLOURS_PAPER ? "White & Black"
                : which == Ui.COLOURS_LEMON ? "Lemon & Black" : which == Ui.COLOURS_FLUID ? "Midnight teal, follows your phone" : "Charcoal & Amber",
                12, Ui.MUTED, false), Ui.wide(a, 2));
        tile.setContentDescription(sel ? name + ", selected" : name);
        tile.setOnClickListener(v -> {
            if (Ui.chosenColours(a) == which) return;
            applyColours(which);
        });
        return tile;
    }

    /** Saves the pick and dresses the app in it: the screen is rebuilt when the colours flip, and comes back to this page. */
    private void applyColours(int which) {
        Ui.chooseColours(a, which);
        reopen = COLOURS;
        if (a.restyle()) return;
        reopen = MENU;
        show(COLOURS);
    }

    // ------------------------------------------------------------------ look

    private boolean nightNow() {
        Routine r = a.routine();
        if (r.theme == Routine.THEME_NIGHT) return true;
        if (r.theme == Routine.THEME_LIGHT) return false;
        return (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    /** The part of the look page that is showing: 0 Look, 1 Display, 2 Sleep screen. It is kept while the app is open. */
    private static int lookTab;

    /**
     * Home screen look, in three parts picked with the switch at the top, none of them folded away: Look (the live preview, the
     * theme, the colours and the background), Display (what the home screen shows, and its spacing) and Sleep screen.
     */
    private void look() {
        header("Home screen look");
        final Routine r = a.routine();

        Segmented tabs = new Segmented(a, new String[]{Lang.tr("Look"), Lang.tr("Display"), Lang.tr("Sleep screen")}, Ui.modern ? 32 : 40);
        body.addView(tabs, Ui.wide(a, 4));
        body.setClipToPadding(false);   // Fluid Horizon: the preview, the row of looks and the colours run from one edge of the screen to the other
        final LinearLayout lookBox = new LinearLayout(a);
        lookBox.setOrientation(LinearLayout.VERTICAL);
        lookBox.setClipChildren(false);
        final LinearLayout displayBox = new LinearLayout(a);
        displayBox.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout sleepBox = new LinearLayout(a);
        sleepBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(lookBox, Ui.wide(a, 0));
        body.addView(displayBox, Ui.wide(a, 0));
        body.addView(sleepBox, Ui.wide(a, 0));

        // ---- Look: the live preview, theme, colours, background
        if (preview == null) {
            preview = new PosterView(a);
            preview.setElevation(a.dp(3));
            a.registerPreview(preview);
        }
        if (preview.getParent() != null) ((ViewGroup) preview.getParent()).removeView(preview);
        if (Ui.modern) {
            lookFluid(lookBox, r);
        } else {
            preview.setElevation(a.dp(3));
            preview.setClipToOutline(false);
            preview.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
            DisplayMetrics dm = a.getResources().getDisplayMetrics();
            int pw = Math.min((int) (dm.widthPixels * 0.42f), a.dp(190));
            int ph = (int) (pw * (dm.heightPixels / (float) dm.widthPixels));
            LinearLayout.LayoutParams plp = Ui.lp(a, pw, ph, 14);
            plp.gravity = Gravity.CENTER_HORIZONTAL;
            lookBox.addView(preview, plp);
            LinearLayout.LayoutParams cap = Ui.wrap(a, 6);
            cap.gravity = Gravity.CENTER_HORIZONTAL;
            lookBox.addView(Ui.label(a, "Live preview", 12, Ui.MUTED, false), cap);

            LinearLayout card = Ui.section(a, lookBox, "Theme", null);
            Segmented themeSeg = new Segmented(a, new String[]{"Light", "Night", "Auto"});
            themeSeg.pick(r.theme, false);
            themeSeg.setListener(i -> themeChosen(r, i));
            card.addView(themeSeg, Ui.wide(a, 10));
            card.addView(Ui.label(a, "Colours", 13, Ui.MUTED, true), Ui.wrap(a, 16));
            swatchBox = new LinearLayout(a);
            swatchBox.setOrientation(LinearLayout.HORIZONTAL);
            card.addView(swatchBox, Ui.wide(a, 6));
            rebuildSwatches();

            // The background behind the schedule: Simple and the two Fluid Horizon looks (free), Day sky and Scenic (Pro)
            bgPicker = new BackgroundPicker(a, Ui.section(a, lookBox, "Background", null));
        }

        // ---- Display: what the home screen shows, and its spacing
        LinearLayout show = Ui.modern ? quiet(displayBox, "On the home screen", 8) : Ui.section(a, displayBox, "On the home screen", null);
        show.addView(Ui.toggle(a, "24-hour clock", r.fmt24, (b, on) -> {
            r.fmt24 = on;
            a.persist();
            a.routineChanged();
        }), Ui.wide(a, 4));
        show.addView(Ui.toggle(a, "Show the time", r.showClock, (b, on) -> {
            r.showClock = on;
            a.persist();
            a.previewChanged();
        }), Ui.wide(a, 0));
        show.addView(Ui.toggle(a, "Show phone use today", r.showScreen, (b, on) -> {
            r.showScreen = on;
            a.persist();
            if (on) preview.refreshScreen();
            refreshAccess();
            a.previewChanged();
        }), Ui.wide(a, 0));
        accessNote = Ui.label(a, "", 12, Ui.MUTED, false);
        show.addView(accessNote, Ui.wide(a, 2));
        accessBtn = Ui.button(a, "Allow usage access", false, v -> openUsageAccess());
        show.addView(accessBtn, Ui.wide(a, 8));
        show.addView(Ui.toggle(a, "Show “Developed by” mark", r.showMark, (b, on) -> {
            r.showMark = on;
            a.persist();
            a.previewChanged();
        }), Ui.wide(a, 0));
        refreshAccess();

        LinearLayout space = Ui.modern ? quiet(displayBox, "Spacing", 28) : Ui.section(a, displayBox, "Spacing", null);
        addSlider(space, "Space at top", r.topPct, true);
        addSlider(space, "Space at bottom", r.bottomPct, false);
        space.addView(Ui.label(a, "Add top space if your lock screen shows a big clock, and bottom space for the app dock.",
                12, Ui.MUTED, false), Ui.wide(a, 4));

        // ---- Sleep screen
        new SleepPicker(a, Ui.modern ? quiet(sleepBox, null, 8) : Ui.section(a, sleepBox, "Sleep screen", null));

        tabs.setListener(i -> showLookTab(i, lookBox, displayBox, sleepBox));
        tabs.pick(lookTab, false);
        showLookTab(lookTab, lookBox, displayBox, sleepBox);
        a.addFooter(body);
    }

    private void themeChosen(Routine r, int i) {
        r.theme = i;
        a.persist();
        rebuildSwatches();
        a.previewChanged();
    }

    /**
     * Fluid Horizon, Home screen look: a part of the page with its small heading over it and no card around it, so the page is one calm
     * column. Returns the part to add the content to; {@code title} may be null.
     */
    private LinearLayout quiet(LinearLayout page, String title, float topDp) {
        if (title != null) page.addView(Ui.eyebrow(a, title), Ui.wide(a, topDp));
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        page.addView(box, Ui.wide(a, title == null ? topDp : 12));
        return box;
    }

    /**
     * The Look part of Home screen look in Fluid Horizon, top to bottom: the live preview (a band across the screen, the top of your
     * home screen in a frame with its name under it), Theme, Background (the looks in a row that slides sideways), Colours (one big
     * swatch for each, across the screen) and the App theme row.
     */
    private void lookFluid(LinearLayout lookBox, final Routine r) {
        final int edge = a.dp(BackgroundPicker.PAGE_EDGE_DP);
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int pw = Math.min((int) (dm.widthPixels * 0.345f), a.dp(190));   // the frame, bezel and all
        int bezel = a.dp(4);
        int cropH = (int) (pw * 1.28f);   // the frame shows the top of the home screen; the caption sits where it is cut

        // ---- the band: a hairline above and below, across the whole width
        LinearLayout band = new LinearLayout(a);
        band.setOrientation(LinearLayout.VERTICAL);
        band.setClipChildren(false);
        band.addView(Ui.rule(a), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        LinearLayout inner = new LinearLayout(a);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(edge, a.dp(12), edge, a.dp(13));
        band.addView(inner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        band.addView(Ui.rule(a), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        LinearLayout.LayoutParams bandLp = Ui.wide(a, 10);
        bandLp.leftMargin = -edge;
        bandLp.rightMargin = -edge;
        lookBox.addView(band, bandLp);

        LinearLayout eb = new LinearLayout(a);   // "● LIVE PREVIEW"
        eb.setOrientation(LinearLayout.HORIZONTAL);
        eb.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(a);
        dot.setBackground(Ui.box(a, Ui.TEAL_DARK, 0, 5));
        eb.addView(dot, new LinearLayout.LayoutParams(a.dp(8), a.dp(8)));
        TextView ebText = Ui.eyebrow(a, "Live preview");
        ebText.setPadding(a.dp(8), 0, 0, 0);
        eb.addView(ebText);
        inner.addView(eb);

        PreviewFrame frame = new PreviewFrame(a, bezel);
        int screenW = pw - 2 * bezel;
        int fullH = (int) (screenW * (dm.heightPixels / (float) dm.widthPixels));
        preview.setElevation(0);
        final int corner = a.dp(16);
        preview.setClipToOutline(true);
        preview.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), corner);   // its foot is below the frame, so only the top corners show
            }
        });
        android.widget.FrameLayout.LayoutParams pl = new android.widget.FrameLayout.LayoutParams(screenW, fullH);
        pl.leftMargin = bezel;
        pl.topMargin = bezel;
        frame.addView(preview, pl);
        LinearLayout.LayoutParams flp = Ui.lp(a, pw, cropH, 8);
        flp.gravity = Gravity.CENTER_HORIZONTAL;
        inner.addView(frame, flp);

        LinearLayout pill = new LinearLayout(a);   // "● Day sky · Graphite · Auto", where the frame is cut
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(a.dp(14), a.dp(5), a.dp(14), a.dp(5));
        pill.setBackground(Ui.box(a, Ui.SURFACE, Ui.LINE, 16));
        View pdot = new View(a);
        pdot.setBackground(Ui.box(a, Ui.TEAL_DARK, 0, 4));
        LinearLayout.LayoutParams pdl = new LinearLayout.LayoutParams(a.dp(6), a.dp(6));
        pdl.rightMargin = a.dp(8);
        pill.addView(pdot, pdl);
        liveCaption = Ui.label(a, lookCaption(), 13, Ui.MUTED, false);
        pill.addView(liveCaption);
        LinearLayout.LayoutParams pillLp = Ui.wrap(a, -1);
        pillLp.gravity = Gravity.CENTER_HORIZONTAL;
        inner.addView(pill, pillLp);

        // ---- Theme
        lookBox.addView(Ui.eyebrow(a, "Theme"), Ui.wide(a, 19));
        Segmented themeSeg = new Segmented(a, new String[]{"Light", "Night", "Auto"}, 32);
        themeSeg.pick(r.theme, false);
        themeSeg.setListener(i -> themeChosen(r, i));
        lookBox.addView(themeSeg, Ui.wide(a, 12));

        // ---- Background
        lookBox.addView(Ui.eyebrow(a, "Background"), Ui.wide(a, 19));
        bgPicker = new BackgroundPicker(a, lookBox);

        // ---- Colours: the swatches use the whole width, so the four are spread evenly
        lookBox.addView(Ui.eyebrow(a, "Colours"), Ui.wide(a, 26));
        swatchBox = new LinearLayout(a);
        swatchBox.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sbl = Ui.wide(a, 8);
        sbl.leftMargin = -edge;
        sbl.rightMargin = -edge;
        lookBox.addView(swatchBox, sbl);
        rebuildSwatches();

        // ---- App theme: one row, the whole app's colours are chosen on its own page
        lookBox.addView(Ui.eyebrow(a, "App theme"), Ui.wide(a, 28));
        LinearLayout appRow = new LinearLayout(a);
        appRow.setOrientation(LinearLayout.HORIZONTAL);
        appRow.setGravity(Gravity.CENTER_VERTICAL);
        appRow.setMinimumHeight(a.dp(44));
        appRow.setPadding(a.dp(14), 0, a.dp(10), 0);
        appRow.setBackground(Ui.pressable(a, Ui.SURFACE, Ui.LINE, 14, Ui.RIPPLE));
        appRow.addView(new Glyph(a, Glyph.PALETTE, Ui.MUTED), new LinearLayout.LayoutParams(a.dp(22), a.dp(22)));
        TextView appName = Ui.label(a, "App theme", 15, Ui.INK, false);
        appName.setPadding(a.dp(12), 0, 0, 0);
        appRow.addView(appName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        appRow.addView(Ui.label(a, coloursName(Ui.chosenColours(a)), 14, Ui.MUTED, false), Ui.wrap(a, 0));
        LinearLayout.LayoutParams chev = new LinearLayout.LayoutParams(a.dp(22), a.dp(22));
        chev.leftMargin = a.dp(4);
        appRow.addView(new Glyph(a, Glyph.CHEVRON, Ui.MUTED), chev);
        appRow.setContentDescription(Lang.tr("App theme"));
        appRow.setOnClickListener(v -> run(() -> show(COLOURS), "App theme"));
        lookBox.addView(appRow, Ui.wide(a, 12));
    }

    /** The frame of the preview: a bezel around the top of the home screen, open at the foot (where the caption is). */
    private static final class PreviewFrame extends android.widget.FrameLayout {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF box = new android.graphics.RectF();
        private final float radius;

        PreviewFrame(Context c, int bezelPx) {
            super(c);
            setWillNotDraw(false);
            radius = bezelPx * 5f;
            paint.setColor(Ui.LINE);
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            canvas.save();
            canvas.clipRect(0, 0, getWidth(), getHeight());
            box.set(0, 0, getWidth(), getHeight() + radius * 2);   // the bottom corners are below the frame, so the foot is open
            canvas.drawRoundRect(box, radius, radius, paint);
            canvas.restore();
        }
    }

    private void showLookTab(int tab, View lookBox, View displayBox, View sleepBox) {
        lookTab = tab;
        lookBox.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        displayBox.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        sleepBox.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
    }

    private TextView liveCaption;

    /** "Fluid Horizon · Teal · Auto": the background, the colours and the theme the preview shows. */
    private String lookCaption() {
        try {
            Routine r = a.routine();
            String mode = r.theme == Routine.THEME_NIGHT ? "Night" : r.theme == Routine.THEME_LIGHT ? "Light" : "Auto";
            return Lang.tr(DaySky.NAMES[DayBackground.effective(a)]) + " \u00B7 " + Lang.tr(Routine.PALETTE_NAMES[r.palette]) + " \u00B7 " + Lang.tr(mode);
        } catch (RuntimeException e) {
            return "";
        }
    }

    private GradientDrawable ring(int fill, int stroke, float radiusDp, float strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(a.dp(radiusDp));
        g.setStroke(a.dp(strokeDp), stroke);
        return g;
    }

    /** Applies a colour look: saves it and redraws the swatches and everything that shows the day. */
    private void choosePalette(Routine r, int id) {
        r.palette = id;
        a.persist();
        rebuildSwatches();
        a.routineChanged();
    }

    private void rebuildSwatches() {
        if (swatchBox == null) return;
        if (bgPicker != null) bgPicker.reload();   // Day sky and Scenic take the colours and the Light or Night setting
        swatchBox.removeAllViews();
        final Routine r = a.routine();
        boolean night = nightNow();
        if (liveCaption != null) liveCaption.setText(lookCaption());
        if (Ui.modern) {   // round swatches of 44dp: the picked one ringed in teal, "PRO" under the ones that need it
            for (int i = 0; i < Routine.PALETTE_NAMES.length; i++) {
                final int id = i;
                int[] c = PosterRenderer.swatch(i, night);
                boolean sel = r.palette == i;
                LinearLayout cell = new LinearLayout(a);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(0, a.dp(4), 0, a.dp(2));
                android.widget.FrameLayout disc = new android.widget.FrameLayout(a);
                disc.setBackground(sel ? ring(0, Ui.TEAL_DARK, 28, 2f) : ring(0, 0, 28, 0));
                disc.setPadding(a.dp(4), a.dp(4), a.dp(4), a.dp(4));
                View dotv = new View(a);
                dotv.setBackground(Ui.box(a, c[2], 0, 22));
                disc.addView(dotv, new android.widget.FrameLayout.LayoutParams(a.dp(44), a.dp(44)));
                if (sel) {
                    Glyph tick = new Glyph(a, Glyph.CHECK, 0xFFFFFFFF);
                    android.widget.FrameLayout.LayoutParams tl = new android.widget.FrameLayout.LayoutParams(a.dp(22), a.dp(22));
                    tl.gravity = Gravity.CENTER;
                    disc.addView(tick, tl);
                }
                cell.addView(disc, new LinearLayout.LayoutParams(a.dp(56), a.dp(56)));
                cell.addView(Ui.label(a, Routine.PALETTE_NAMES[i], 13, sel ? Ui.TEAL_DARK : Ui.INK, sel), Ui.wrap(a, 6));
                boolean locked = !Pro.hasLook(a, id) && !sel;
                if (locked) cell.addView(Ui.proPill(a), Ui.wrap(a, 4));
                cell.setContentDescription(Routine.PALETTE_NAMES[i] + " colours" + (sel ? ", selected" : locked ? ", needs Pro" : ""));
                cell.setOnClickListener(v -> {
                    if (r.palette == id) return;
                    if (id > 0 && !a.requirePro(DayPass.lookItem(id), "The " + Routine.PALETTE_NAMES[id] + " colours", () -> choosePalette(r, id))) return;
                    choosePalette(r, id);
                });
                swatchBox.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            return;
        }
        for (int i = 0; i < Routine.PALETTE_NAMES.length; i++) {
            final int id = i;
            int[] c = PosterRenderer.swatch(i, night);
            boolean sel = r.palette == i;
            LinearLayout tile = new LinearLayout(a);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(10));
            tile.setBackground(sel ? ring(c[0], c[2], 16, 2.5f) : ring(c[0], Ui.LINE, 16, 1));
            LinearLayout dots = new LinearLayout(a);
            dots.setOrientation(LinearLayout.HORIZONTAL);
            dots.setGravity(Gravity.CENTER);
            for (int k : new int[]{2, 4, 5, 6}) {
                View dot = new View(a);
                dot.setBackground(Ui.box(a, c[k], 0, 6));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(a.dp(11), a.dp(11));
                p.leftMargin = a.dp(2);
                p.rightMargin = a.dp(2);
                dots.addView(dot, p);
            }
            tile.addView(dots, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            boolean locked = !Pro.hasLook(a, id) && !sel;
            tile.addView(Ui.label(a, Routine.PALETTE_NAMES[i] + (sel ? " ✓" : locked ? " 🔒" : ""), 12, c[1], sel), Ui.wrap(a, 7));
            tile.setContentDescription(sel ? Routine.PALETTE_NAMES[i] + " colours, selected" : Routine.PALETTE_NAMES[i] + " colours");
            tile.setOnClickListener(v -> {
                if (r.palette == id) return;
                if (id > 0 && !a.requirePro(DayPass.lookItem(id), "The " + Routine.PALETTE_NAMES[id] + " colours", () -> choosePalette(r, id))) return;
                choosePalette(r, id);
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) p.leftMargin = a.dp(8);
            swatchBox.addView(tile, p);
        }
    }

    private void addSlider(LinearLayout card, final String name, int value, final boolean top) {
        final TextView t = Ui.label(a, name + ": " + value + "%", 14, Ui.INK, false);
        card.addView(t, Ui.wrap(a, 10));
        SeekBar sb = new SeekBar(a);
        sb.setMax(35);
        sb.setProgress(value);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                t.setText(name + ": " + progress + "%");
                if (!fromUser) return;
                if (top) a.routine().topPct = progress;
                else a.routine().bottomPct = progress;
                a.persistSoon();
                a.previewChanged();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        card.addView(sb, Ui.wide(a, 2));
    }

    private void refreshAccess() {
        if (accessBtn == null) return;
        boolean ok;
        try {
            ok = ScreenTime.hasAccess(a);
        } catch (RuntimeException e) {
            ok = false;
        }
        boolean on = a.routine().showScreen;
        accessBtn.setVisibility(ok || !on ? View.GONE : View.VISIBLE);
        accessNote.setVisibility(on ? View.VISIBLE : View.GONE);
        accessNote.setText(ok ? "Phone use is read on this phone only. Nothing is sent anywhere."
                : "To show phone use, Android needs your OK. Tap the button, find Dinacharya Minimalist Launcher in the list and switch it on.");
    }

    private void openUsageAccess() {
        UsageAccess.ask(a);
    }

    // ------------------------------------------------------------------ pro

    /** The card at the top of the Settings menu. */
    private void proCard() {
        boolean owned = Pro.isPro(a);
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(a.dp(18), a.dp(16), a.dp(14), a.dp(16));
        card.setBackground(owned ? Ui.box(a, Ui.SURFACE, 0, Ui.cardRadius()) : Ui.accent(a, Ui.cardRadius()));
        LinearLayout words = new LinearLayout(a);
        words.setOrientation(LinearLayout.VERTICAL);
        int ink = owned ? Ui.INK : Ui.onAccent();
        int soft = owned ? Ui.MUTED : (Ui.onAccent() & 0x00FFFFFF) | 0xE6000000;
        words.addView(Ui.label(a, owned ? "Dinacharya Pro \u2713" : "Dinacharya Pro", 18, ink, true));
        String pass = owned ? "" : VideoPass.line(a);
        words.addView(Ui.label(a, owned ? "Thank you for supporting the app."
                : Ui.modern && pass.isEmpty() ? "Goals, unlimited locks, themes & no ads"
                : !pass.isEmpty() ? pass
                : VideoPass.offered(a)
                ? "No ads, every saved day and deeper analysis, goals, more pauses and locks, routines, colours. Or watch " + VideoProgress.NEED + " short videos for a free day of Pro"
                : "No ads, every saved day and deeper analysis, goals, more pauses and locks, routines, colours", 13, soft, false), Ui.wide(a, 3));
        card.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (Ui.modern && !owned) {   // Fluid Horizon: the star, and a white "See Pro" pill
            Glyph star = new Glyph(a, Glyph.CROWN, 0xFFF59E0B);
            card.addView(star, 0, new LinearLayout.LayoutParams(a.dp(34), a.dp(34)));
            words.setPadding(a.dp(14), 0, a.dp(8), 0);
            TextView see = Ui.label(a, "See Pro \u203A", 14, 0xFF111827, true);
            see.setGravity(Gravity.CENTER);
            see.setPadding(a.dp(14), a.dp(9), a.dp(14), a.dp(9));
            see.setBackground(Ui.box(a, 0xFFFFFFFF, 0, 20));
            card.addView(see, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            card.addView(new Glyph(a, Glyph.CHEVRON, owned ? Ui.MUTED : Ui.onAccent()), new LinearLayout.LayoutParams(a.dp(22), a.dp(22)));
        }
        card.setOnClickListener(v -> a.openPro());
        body.addView(card, Ui.wide(a, 16));
    }

    // ------------------------------------------------------------------ alarms

    private void alarms() {
        header("Alarms");
        a.extras.buildAlarms(body);
        a.extras.refresh();
        body.addView(a.note("Each slot has an alarm switch on the Routine tab: switch it off for slots that should not ring."), Ui.wide(a, 12));
        a.addFooter(body);
    }

    // ------------------------------------------------------------------ permissions

    private void permissions() {
        header("Permissions");
        boolean usage;
        try {
            usage = ScreenTime.hasAccess(a);
        } catch (RuntimeException e) {
            usage = false;
        }
        boolean notif = true;
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
            notif = nm == null || nm.areNotificationsEnabled();
        } catch (RuntimeException ignored) {
            // assume yes
        }
        boolean exact = AlarmScheduler.exactAllowed(a);
        boolean battery = false;
        try {
            android.os.PowerManager pm = (android.os.PowerManager) a.getSystemService(Context.POWER_SERVICE);
            battery = pm != null && pm.isIgnoringBatteryOptimizations(a.getPackageName());
        } catch (RuntimeException ignored) {
            // assume no
        }
        if (Ui.modern) {   // what Dinacharya does, with the permission each feature needs, is chosen here
            LinearLayout feats = Ui.section(a, body, "Features", null);
            feats.setPadding(0, a.dp(2), 0, a.dp(2));
            row(feats, Glyph.CHECKLIST, "Choose what Dinacharya does", null, null, V_NONE,
                    () -> a.startActivity(new Intent(a, SetupActivity.class).putExtra(SetupActivity.EXTRA_REVIEW, true)));
        }
        LinearLayout card = Ui.section(a, body, "This phone", null);
        perm(card, "Usage access", "Phone use on the home screen and in reports.", usage, () -> openUsageAccess());
        perm(card, "Notifications", "The alarm question, also on the lock screen.", notif, () -> {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
            start(i);
        });
        perm(card, "Exact alarms", "Rings at the exact minute a slot starts.", exact, () -> {
            if (Build.VERSION.SDK_INT >= 31) {
                Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                i.setData(Uri.parse("package:" + a.getPackageName()));
                start(i);
            }
        });
        perm(card, "No battery limits", "Keeps alarms and backups on time on phones that stop apps.", battery,
                () -> BatterySetup.ask(a));
        body.addView(a.note("Your routine and reports stay on this phone. Google Drive is used only for your own backup, "
                + "after you sign in. The free version shows small ads from Google AdMob, which may use your device's "
                + "advertising ID; Pro removes them. Nothing else is sent anywhere."), Ui.wide(a, 14));
        a.addFooter(body);
    }

    private void perm(LinearLayout parent, String name, String why, boolean ok, final Runnable fix) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, a.dp(8), 0, a.dp(8));
        TextView mark = Ui.label(a, ok ? "✓" : "!", 16, ok ? Ui.ON_FILL : Ui.INK, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(Ui.box(a, ok ? Ui.TEAL : Ui.AMBER_SOFT, ok ? 0 : Ui.AMBER, 16));
        row.addView(mark, new LinearLayout.LayoutParams(a.dp(32), a.dp(32)));
        LinearLayout words = new LinearLayout(a);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(a.dp(12), 0, a.dp(8), 0);
        words.addView(Ui.label(a, name, 15, Ui.INK, true));
        words.addView(Ui.label(a, ok ? why : why + " Not allowed yet.", 12, Ui.MUTED, false));
        row.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!ok) {
            TextView btn = Ui.label(a, "Allow", 14, Ui.TEAL_DARK, true);
            btn.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
            btn.setBackground(Ui.pressable(a, Ui.TONAL, 0, 14, Ui.RIPPLE));
            btn.setOnClickListener(v -> run(fix, name));
            row.addView(btn);
        }
        parent.addView(row, Ui.wide(a, 4));
    }

    private void start(Intent i) {
        try {
            a.startActivity(i);
        } catch (RuntimeException e) {
            try {
                a.startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (RuntimeException e2) {
                a.toastText("Open the phone's Settings, then Apps, Dinacharya Minimalist Launcher");
            }
        }
    }

    // ------------------------------------------------------------------ help

    private void help() {
        header("Help");
        LinearLayout card = Ui.section(a, body, "Quick guide", null);
        int tipNo = 0;
        final Accordion helpParts = new Accordion();   // only one tip, or the problem report, is open at a time
        String[][] tips = {
            {"Home screen", "Dinacharya Minimalist Launcher is your home screen: no apps on it, just your day, with the slot you are in highlighted. "
                    + "Tap your day to open the dashboard, swipe up for every app, down for notifications, press and hold for its settings. Settings > Home screen has the rest, and Take the tour shows it all."},
            {"Routine", "Pick a start time; every slot follows. Drag ≡ to move a slot, swipe left to delete, swipe right to add one below. "
                    + "Tap ⋮ on a slot for notes, duplicating and more."},
            {"Weekdays and weekends", "On the Routine tab, add another routine and tap the days it is used on. "
                    + "Alarms, the home screen and reports follow the right one each day."},
            {"Alarms", "Turn alarms on from the Alarms card on Home. When one rings, say if you continue as planned or change the slot for today. "
                    + "If one does not ring, open Settings > Alarms: the checklist shows what is missing, and Ring a test alarm tries it in 10 seconds."},
            {"Goals", "On Insights, set a daily goal for a type such as Study. Kept slots of that type fill it up; days in a row make a streak."},
            {"Undo", "After deleting, moving or adding, a bar with Undo appears for a few seconds."},
            {"Backup", "On Backup, sign in with Google and choose Daily, Weekly or Monthly. Restore on a new phone from the same tab."},
        };
        for (String[] t : tips) {
            Expander.Part tip = helpParts.add(Expander.more(a, card, t[0], "help_tip_" + (tipNo++), false));
            tip.body.addView(a.note(t[1]), Ui.wide(a, 2));
        }
        String crash = CrashLog.lastCrash(a);
        String notes = CrashLog.notes(a);
        LinearLayout rep = helpParts.add(Expander.card(a, body, "Problem report", null,
                crash == null && notes.isEmpty() ? "Nothing written down" : "Some problems were written down", "help_report", false)).body;
        rep.addView(a.note(crash == null && notes.isEmpty()
                ? "No problems have been written down. If something goes wrong, the details are kept here so you can send them."
                : "Some problems were written down. Email them to the developer, or copy them."), Ui.wide(a, 4));
        rep.addView(Ui.button(a, "Email problem report", true, v -> mail("Dinacharya Minimalist Launcher problem report",
                "What went wrong (optional):\n\n\n" + reportText(crash, notes))), Ui.wide(a, 10));
        rep.addView(Ui.button(a, "Copy problem report", false, v -> {
            String text = reportText(crash, notes);
            try {
                ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Dinacharya problem report", text));
                a.toastText("Report copied");
            } catch (RuntimeException e) {
                a.toastText("Could not copy");
            }
        }), Ui.wide(a, 10));
        a.addFooter(body);
    }

    /** One part of the problem report: if it cannot be worked out, the rest of the report is still there. */
    private static String safe(java.util.function.Supplier<String> part) {
        try {
            String v = part.get();
            return v == null ? "" : v;
        } catch (RuntimeException e) {
            return "(not available)";
        }
    }

    private String reportText(String crash, String notes) {
        return deviceLine() + "\n\n"
                + "Alarms:\n" + safe(() -> a.extras.alarmReport()) + "\n\n" + "Locks:\n" + safe(() -> StrongMode.report(a)) + "\n\n"
                + "Home app:\n" + safe(() -> HomeRole.report(a))
                + "\n\n" + safe(() -> Ads.get().status(a)) + "\n\n"
                + (crash == null ? "No crash recorded." : crash) + "\n\n" + (notes.isEmpty() ? "No handled problems." : notes);
    }

    // ------------------------------------------------------------------ feedback by email

    /** Where feedback and problem reports go. */
    static final String SUPPORT_EMAIL = "codeavirata.support@gmail.com";

    /** "Dinacharya Minimalist Launcher 1.0 (build 86) on Android 14 (Google Pixel 6), language hi": what the developer needs to know first. */
    private String deviceLine() {
        return "Dinacharya Minimalist Launcher " + buildName(a) + " on Android " + Build.VERSION.RELEASE + " (" + Build.MANUFACTURER + " " + Build.MODEL + ")"
                + ", language " + Lang.current();
    }

    /** The feedback message, ready in the phone's email app: the words are the person's, the line at the end says which phone and version. */
    private void feedback() {
        mail("Dinacharya Minimalist Launcher feedback", "\n\n\n---\n" + deviceLine());
    }

    /**
     * Opens the phone's email app with a message to {@link #SUPPORT_EMAIL}, ready to send. Nothing is sent by the app itself. With no
     * email app on the phone, the address is copied so it can be pasted elsewhere.
     */
    private void mail(String subject, String text) {
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                .putExtra(Intent.EXTRA_EMAIL, new String[]{SUPPORT_EMAIL})
                .putExtra(Intent.EXTRA_SUBJECT, subject)
                .putExtra(Intent.EXTRA_TEXT, text);
        try {   // straight to the email app (Android asks which one when there are several); with none, this throws and the address is copied
            a.startActivity(i);
            return;
        } catch (RuntimeException e) {   // no email app, or the phone refused the message
            CrashLog.note(a, "feedback: no email app", e);
        }
        try {
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Dinacharya support", SUPPORT_EMAIL + "\n\n" + text));
            a.toastText("No email app on this phone. The address and the message were copied: " + SUPPORT_EMAIL);
        } catch (RuntimeException e) {
            a.toastText("Write to " + SUPPORT_EMAIL);
        }
    }

    // ------------------------------------------------------------------ feature guide

    /** Opens a home or focus settings page, with one card open. */
    private Runnable homeSettings(final int section, final String card) {
        return () -> a.startActivity(new Intent(a, LauncherSettingsActivity.class)
                .putExtra(LauncherSettingsActivity.EXTRA_SECTION, section)
                .putExtra(LauncherSettingsActivity.EXTRA_CARD, card));
    }

    /** Every feature in a few words, and where to set it up, each with a button that goes straight there. */
    private void guide() {
        header("Feature guide");
        LinearLayout card = Ui.section(a, body, "Every feature", null);
        card.addView(a.note("Tap a feature to read what it does and how to set it up. The button under it opens the right place."), Ui.wide(a, 4));
        card.addView(Ui.button(a, "Take the tour", false, v -> a.startActivity(new Intent(a, TourActivity.class))), Ui.wide(a, 8));
        final Accordion parts = new Accordion();   // only one feature is open at a time
        int no = 0;
        no = topic(card, parts, no, "Home screen and wallpaper",
                "Your day is your home screen: the time, the date and every slot, with the slot you are in highlighted. Swipe up for all apps, down for notifications, left for the camera and right for the phone. "
                        + "Set it up: in Settings > Home screen, make it your home app and confirm the wallpaper once. Shortcut changes the left and right swipes, App list changes the list, and Hidden apps keeps apps out of it.",
                "Open", homeSettings(LauncherSettingsActivity.SEC_HOME, "home"));
        no = topic(card, parts, no, "Routine and slots",
                "Your routine is a list of slots that always adds up to 24 hours. Tap a slot to change its name, category, activity type and length. Lengthen, add or delete a slot and the minutes come from, or go back to, Sleep, which stays between 4 and 12 hours. "
                        + "Wake-up and Sleep are always there, and a slot is at least 5 minutes. "
                        + "Set it up: open the Routine tab and pick your start time. Drag ≡ to move a slot, swipe left to delete, swipe right to add one below.",
                "Open", () -> a.go(MainActivity.TAB_ROUTINE));
        no = topic(card, parts, no, "Weekend, exam and one-day routines",
                "Keep a different routine for weekends, exam days, or just tomorrow. Alarms, the home screen and reports follow the right one each day. "
                        + "Set it up: on the Routine tab, add another routine and tap the days it is used on, or add a routine for one day. Extra routines are part of Pro.",
                "Open", () -> a.go(MainActivity.TAB_ROUTINE));
        no = topic(card, parts, no, "Alarms",
                "Each slot can ring, vibrate, show a silent notification or do nothing when it starts, and it asks if you are continuing or changing the plan. The wake-up alarm keeps ringing until you start your day, with an optional challenge. At bedtime it asks when you really went to sleep. "
                        + "Set it up: turn alarms on from the Alarms card on Home, then open Settings > Alarms. The checklist shows anything that is missing, and the test alarm rings in 10 seconds.",
                "Open", () -> show(ALARMS));
        no = topic(card, parts, no, "Change plan",
                "When a slot starts, or from the card on Home, tap Change plan and choose one: replace the slot with something else (pick its category and activity type), continue the previous slot, or swap it with another slot, by name or by place and time. "
                        + "Change a few minutes only, or the whole slot. The rest of the slot goes back to your saved plan. Set it up: nothing to turn on, and your saved routine is not changed.",
                null, null);
        no = topic(card, parts, no, "Breaks and finishing early",
                "Take a break with − and +, or until the slot ends, and tap Back to work to end it. To finish a slot early, tap Finish: take a break, start the next slot now, or begin a new activity. "
                        + "To change how long today's slot runs, tap Adjust time and take the minutes from a later slot, or give them to one. "
                        + "Set it up: all of these are under the slot that is going on, on the Home tab.",
                "Open", () -> a.go(MainActivity.TAB_HOME));
        no = topic(card, parts, no, "To-dos and goals",
                "Give a slot its own to-do list. Tasks can repeat, and they show on your home screen while the slot runs. A daily goal for a slot fills up as you keep slots of that type, and days in a row make a streak. "
                        + "Set it up: add tasks under the slot on the Home tab, and set goals on the Insights tab with the + button. Goals are part of Pro.",
                "Open", () -> a.go(MainActivity.TAB_INSIGHTS));
        no = topic(card, parts, no, "Pauses",
                "Pick the apps that pull you away. During focus time they wait a few seconds before they open, and Open anyway is always there. Pro adds strict pauses, daily limits, any number of apps and playful pauses: a quick sum, a sentence, slow breaths, or saying why. "
                        + "Set it up: Settings > Focus and locks > Focus.",
                "Open", homeSettings(LauncherSettingsActivity.SEC_FOCUS, "pauses"));
        no = topic(card, parts, no, "Locked apps and the strong lock",
                "Lock the apps that eat your time, such as a Social group, for hours you choose, for the next hour, or while an activity type such as Study is on. Break a lock by waiting 30 seconds and typing a sentence; strict locks cannot be broken. "
                        + "The strong lock makes locks hold wherever an app is opened from, and needs Usage access and Display over other apps. Set it up: Settings > Focus and locks > Locked apps.",
                "Open", homeSettings(LauncherSettingsActivity.SEC_FOCUS, "locks"));
        no = topic(card, parts, no, "Library and Quiet mode",
                "Library mode keeps every alarm silent, with only vibration. Quiet rules set the ringer to ring, vibrate, silent or Do Not Disturb by time or by activity type. "
                        + "Set it up: Settings > Focus and locks > Library and Quiet mode.",
                "Open", homeSettings(LauncherSettingsActivity.SEC_FOCUS, "quiet"));
        no = topic(card, parts, no, "Insights and reports",
                "Every day gets a score, with your time by activity type and by app. Today's report is free. Pro adds every saved day, the weekly view, deeper analysis, suggestions, and any day as a PDF to save or share. "
                        + "Set it up: open the Insights tab. To see when you pick up the phone during a slot, turn on Settings > Focus and locks > Phone use in slots.",
                "Open", () -> a.go(MainActivity.TAB_INSIGHTS));
        no = topic(card, parts, no, "Backup and restore",
                "Sign in with Google to back up your routines, settings, to-dos and reports to a private space in your own Google Drive. Choose Daily, Weekly or Monthly; a change is also backed up a few minutes later. On a new phone, sign in and tap Restore. "
                        + "Set it up: open the Backup tab.",
                "Open", () -> a.go(MainActivity.TAB_BACKUP));
        no = topic(card, parts, no, "Look, theme and language",
                "Choose Light, Night or Auto for your day wallpaper, and a colour look: Teal is free and Pro adds the rest. You can also change the clock, the phone use and the spacing. The app speaks English, Hindi, Marathi, Gujarati, Bengali, Tamil, Telugu, French, Italian, Russian, German, Spanish, Indonesian, Portuguese and Arabic. "
                        + "Set it up: Settings > Home screen > Home screen look, and Settings > Language.",
                "Home screen look", () -> show(LOOK),
                "Language", () -> LanguageDialog.show(a, Ui.dialogTheme()));
        no = topic(card, parts, no, "App theme",
                "Choose how the whole app looks: Dark, glass with warm amber; Light, white with black; or System default, which follows your phone's dark mode. "
                        + "All three are free. The wallpaper keeps its own Light, Night and Auto look. "
                        + "Set it up: Settings > App theme.",
                "App theme", () -> show(COLOURS));
        no = topic(card, parts, no, "Free and Pro",
                "Free keeps the home screen, alarms, to-dos, today's report, one paused app and one locked app, with a small ad on some dashboard screens. Pro removes the ads and opens goals, every saved day, more pauses and locks, extra routines and all colour looks. "
                        + "When it is offered, you can try Pro first: watch a few short videos and everything in Pro opens for a day. Set it up: the Pro card at the top of Settings.",
                "Pro", a::openPro);
        no = topic(card, parts, no, "Permissions and problem report",
                "Alarms, the wallpaper and locks need a few permissions: notifications, exact alarms, the alarm screen over the lock screen, Usage access and Display over other apps. The checklist shows what is missing. "
                        + "Set it up: Settings > Permissions, or Check phone settings. If something goes wrong, open Help and email the problem report to the developer, or use Send feedback.",
                "Permissions", () -> show(PERMISSIONS),
                "Help and problem report", () -> show(HELP));
        a.addFooter(body);
    }

    /** One feature of the guide: a dropdown with the words and a button that goes to the place. Returns the next number. */
    private int topic(LinearLayout card, Accordion parts, int no, String title, String words, String label, Runnable go) {
        return topic(card, parts, no, title, words, label, go, null, null);
    }

    /** The same with a second button. */
    private int topic(LinearLayout card, Accordion parts, int no, String title, String words,
                      String label1, Runnable go1, String label2, Runnable go2) {
        Expander.Part part = parts.add(Expander.more(a, card, title, "guide_" + no, false));
        part.body.addView(a.note(words), Ui.wide(a, 2));
        if (label1 != null && go1 != null) {
            part.body.addView(Ui.button(a, label1, false, v -> go1.run()), Ui.wide(a, 8));
        }
        if (label2 != null && go2 != null) {
            part.body.addView(Ui.button(a, label2, false, v -> go2.run()), Ui.wide(a, 6));
        }
        return no + 1;
    }

    // ------------------------------------------------------------------ about

    /** "1.0 (build 18)": the version and the build number of the app that is installed on this phone. */
    @SuppressWarnings("deprecation")
    private static String buildName(Context c) {
        try {
            android.content.pm.PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
            return BackupData.APP_VERSION + " (build " + code + ")";
        } catch (android.content.pm.PackageManager.NameNotFoundException | RuntimeException e) {
            return BackupData.APP_VERSION;
        }
    }

    private void about() {
        header("About");
        LinearLayout card = Ui.section(a, body, "Dinacharya Minimalist Launcher", null);
        card.addView(Ui.label(a, "Version " + buildName(a), 15, Ui.INK, true), Ui.wide(a, 6));
        card.addView(a.note("A minimal home screen that is your daily routine, with alarms for every slot, weekday and weekend routines, "
                + "daily goals and reports, and a Google Drive backup. Dinacharya means “daily routine”."), Ui.wide(a, 6));
        BrandMark mark = new BrandMark(a);
        card.addView(mark, Ui.wide(a, 18));
        card.addView(a.note("Designed and developed by Code Avirata."), Ui.wide(a, 4));
        card.addView(a.note("Free with small ads. Dinacharya Pro, monthly or for life, removes the ads and unlocks the extras."), Ui.wide(a, 8));
        card.addView(Ui.button(a, "Rate on Google Play", false, v -> RateApp.open(a)), Ui.wide(a, 14));
        card.addView(Ui.button(a, "Send feedback", false, v -> feedback()), Ui.wide(a, 8));
        card.addView(a.note("Support: " + SUPPORT_EMAIL), Ui.wide(a, 8));
        card.addView(Ui.toggle(a, "Share anonymous usage numbers (no names, apps or routines)", Telemetry.enabled(a),
                (sw, on) -> Telemetry.setEnabled(a, on)), Ui.wide(a, 10));
        a.addFooter(body);
    }
}
