package app.dinacharya.wallpaper;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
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
    static final int MENU = -1, LOOK = 0, ALARMS = 1, PERMISSIONS = 2, HELP = 3, ABOUT = 4, GUIDE = 5, SKY = 6, COLOUR = 7;
    /** The page to come back to when the screen is rebuilt in the other colours (the person is still on it). */
    private static int reopen = MENU;
    /** How far down that page the person was. */
    private static int reopenDown;
    private int open = takeReopen();

    /** Says which page a new Settings opens on, once (the screen was rebuilt while the person was on it). */
    static void reopenAt(int page, int down) {
        reopenDown = down;
        reopen = page >= LOOK && page <= GUIDE ? page : MENU;
    }

    int openPage() {
        return open;
    }

    int down() {
        return scroll == null ? 0 : scroll.getScrollY();
    }

    private PosterView preview;
    private BackgroundPicker bgPicker;
    private LinearLayout swatchBox;
    /** The part of the look page that belongs to the looks of their own: their colours. */
    private LinearLayout colourBox;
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
        final int down = open == MENU ? 0 : reopenDown;
        reopenDown = 0;
        if (down > 0) {   // back where the person was, once the page has its height
            scroll.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    if (scroll.getHeight() == 0) return;
                    scroll.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    scroll.scrollTo(0, down);
                }
            });
        }
        show(open);
    }

    @Override
    void refresh() {
        if (!built()) return;
        if (open == ALARMS || open == PERMISSIONS) a.extras.refresh();
        if (open == PERMISSIONS) show(PERMISSIONS);
        if (skyCard != null && (open == LOOK || open == SKY)) skyCard.fill();
        if (open == LOOK) {
            refreshAccess();
            if (liveCaption != null) liveCaption.setText(lookCaption());   // the theme may have been changed
            if (preview != null) preview.invalidate();
            lookChanged();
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
                case SKY: skyPage(); break;
                case COLOUR: colourPage(); break;
                case ALARMS: alarms(); break;
                case PERMISSIONS: permissions(); break;
                case HELP: help(); break;
                case GUIDE: guide(); break;
                case ABOUT: about(); break;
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
        Kit.Head h = Kit.head(a, Glyph.GEAR, "Settings", null, helpAction("Settings"));
        if (Kit.clean()) h.title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 36);
        body.addView(h.view, Ui.wide(a, Kit.clean() ? 20 : 0));
        try {
            proCard();
        } catch (RuntimeException e) {
            CrashLog.note(a, "settings pro card", e);
        }
        menuFluid();
    }

    // ------------------------------------------------------------------ the rows of the menu

    private static final int V_NONE = 0, V_PLAIN = 1, V_TEAL = 2, V_GREEN = 3, V_AMBER = 4;

    /** The groups of the menu that are being filled, dressed once all their rows are in. */
    private final java.util.List<LinearLayout> groups = new java.util.ArrayList<>();
    private int turn;

    /** A group of the menu, with its small label above it (Sunrise lets the first ones run on from the Pro card, with none). */
    private LinearLayout group(String label) {
        if (label != null) {
            TextView t = Ui.eyebrow(a, label);
            t.setPaddingRelative(a.dp(Kit.sunrise() ? 0 : Kit.clean() ? 8 : 6), 0, 0, 0);
            body.addView(t, Ui.wide(a, Kit.sunrise() ? 18 : Kit.clean() ? 26 : 22));
        }
        LinearLayout box = Kit.column(a);
        body.addView(box, Ui.wide(a, label == null ? (Kit.sunrise() ? 0 : 12) : Kit.sunrise() ? 4 : 8));
        groups.add(box);
        return box;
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
     * The Settings menu: a few groups, a row for each place, and the rows that only led to one more page folded into the page they belong to
     * (Hidden apps in the shortcuts, Features in Permissions, the tour in the guide).
     */
    private void menuFluid() {
        final boolean simple = a.simpleMode();
        final boolean plain = Kit.sunrise();
        int mode = simple ? AppMode.SIMPLE : AppMode.ROUTINE;
        groups.clear();
        turn = 0;
        LinearLayout who = group(plain ? null : "Account");
        boolean in = new AccountStore(a).signedIn() || CircleStore.signedIn(a);
        String called = in ? ProfileStore.name(a) : "";
        row(who, Glyph.PERSON, in ? "My profile" : "Sign in", in ? "Your account, on any phone" : "Your backup and your study groups, on any phone", called.isEmpty() ? null : called, () -> ProfileActivity.open(a));
        LinearLayout style = group(plain ? null : "Style");
        style.setTag(0);
        row(style, Glyph.SUN, "Style", Lang.tr(AppMode.title(mode)) + " \u00B7 " + Lang.tr(simple ? "A clock and your apps" : "A clock, your apps and your day"), null, this::chooseStyle);
        if (simple) row(style, Glyph.LAYERS, "Theme", null, themeValue(), this::openThemes);   // Simple has a wallpaper, and no look of the day to choose
        if (simple && Looks.colourful(LookStore.design(a))) row(style, Glyph.PALETTE, "Theme colour", null, Looks.COLOUR_NAMES[Math.max(0, LookStore.colour(a, LookStore.design(a)))], () -> show(COLOUR));
        if (simple) row(style, Glyph.PALETTE, "Sun and weather", "A wallpaper that follows the sky outside", null, () -> show(SKY));
        else row(style, Glyph.PALETTE, "Appearance", "Theme, light or dark, and your home screen", themeValue(), () -> show(LOOK));
        if (!simple) {
            LinearLayout safe = group(plain ? null : "Backup");
            row(safe, Glyph.CLOUD, "Backup", "Your days, safe in Google Drive", backupValue(), () -> a.go(MainActivity.TAB_BACKUP));
        }
        LinearLayout home = group(plain ? null : "Home screen");
        a.mark("homeapp", home);   // for the guided walkthrough
        boolean def = false;
        try {
            def = HomeRole.isDefault(a);
        } catch (RuntimeException ignored) {
            // not known: shown as not set
        }
        row(home, Glyph.HOME, "Home app", null, def ? "Dinacharya Minimalist Launcher" : "Not set", def ? V_PLAIN : V_AMBER, openHome(LauncherSettingsActivity.SEC_HOME, "home"));
        if (simple) row(home, Glyph.PALETTE, "Wallpaper", null, calmName(), this::openCalm);
        if (simple) row(home, Glyph.PERSON, "Home screen apps", "The apps you name on your home screen", null, openHome(LauncherSettingsActivity.SEC_HOME, "names"));
        row(home, Glyph.SWAP, "Shortcut", "What swiping left and right opens", null, openHome(LauncherSettingsActivity.SEC_HOME, "swipes"));
        row(home, Glyph.ROWS, "App list", "Colours, text size and the keyboard in the list of all apps", null, openHome(LauncherSettingsActivity.SEC_HOME, "list"));

        LinearLayout focus = group("Focus and locks");
        String held = groupsValue();
        row(focus, Glyph.LOCK, "Focus and locks", "Pauses, locked apps, Library and Quiet mode", held, V_GREEN, openHome(LauncherSettingsActivity.SEC_FOCUS, null));

        LinearLayout phone = group("Alarms and phone");
        String[] al = alarmsValue();
        if (!simple) row(phone, Glyph.ALARM, "Alarms", null, al[0], Integer.parseInt(al[1]), () -> show(ALARMS));
        row(phone, Glyph.SHIELD, "Permissions", "What the app may do, and why", null, () -> show(PERMISSIONS));

        LinearLayout general = group("General");
        row(general, Glyph.GLOBE, "Language", null, languageSummary(), () -> LanguageDialog.show(a, Ui.dialogTheme()));
        if (!simple) {
            row(general, Glyph.WAND, "Guided walkthrough", "A short tour with your own screens", null, a::startWalkthrough);
            a.mark("walkrow", general.getChildAt(general.getChildCount() - 1));   // for the guided walkthrough
        }
        row(general, Glyph.GIFT, "Invite friends", "Share your code. You and your friend get free Pro days", null, () -> a.startActivity(new Intent(a, InviteActivity.class)));
        row(general, Glyph.INFO, "Feature guide", "Every feature in a few words", null, () -> show(GUIDE));
        row(general, Glyph.HELP, "Help and problem report", "When something does not work", null, () -> show(HELP));
        try {
            if (Ads.wanted(a) && Ads.get().privacyOptionsRequired()) {
                row(general, Glyph.SHIELD, "Ad privacy choices", null, null, () -> Ads.get().showPrivacyOptions(a));
            }
        } catch (RuntimeException e) {
            CrashLog.note(a, "settings ad privacy row", e);
        }
        row(general, Glyph.MAIL, "Send feedback", "What you like and what should be better", null, this::feedback);
        row(general, Glyph.STAR, "Rate Dinacharya", "On Google Play", null, () -> RateApp.open(a));
        row(general, Glyph.UPLOAD, "App updates", null, AppUpdate.label(a), () -> AppUpdate.checkNow(a));
        row(general, Glyph.INFO, "About", "Version, privacy and credits", null, () -> show(ABOUT));
        for (LinearLayout g : groups) Kit.dressRows(g);
        a.addFooter(body);
    }

    /** When the last backup was, or null when there is none yet. */
    private String backupValue() {
        AccountStore acc = new AccountStore(a);
        long at = acc.lastOk();
        if (!acc.signedIn() || at <= 0) return null;
        java.time.ZonedDateTime t = java.time.Instant.ofEpochMilli(at).atZone(Store.zone());
        return Lang.tr("Last backup") + ": " + t.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", Lang.locale()));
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
                    .setTitle(toSimple ? "Switch to Simple?" : "Switch to Planner?")
                    .setMessage(toSimple
                            ? "A calm wallpaper and a quiet home screen. Alarms, slots and day reports are set aside, not deleted: switch back and your routine "
                            + "is as you left it."
                            : Modes.firstRoutine(a) ? "Your day in slots, with alarms that ask and a report on how it went. A short setup comes next. "
                            + "It asks only for what you choose."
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

    /** "Sunrise · Auto": the theme in use, and whether it is light, dark or follows the phone. */
    private String themeValue() {
        try {
            return Lang.tr(Looks.NAMES[LookStore.design(a)]) + " \u00B7 " + Lang.tr(Looks.MODES[LookStore.mode(a)]);
        } catch (RuntimeException e) {
            return "";
        }
    }

    private void openThemes() {
        a.startActivity(new Intent(a, ThemeActivity.class));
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
     * One row of the menu: its icon in the shape of the theme, the name, and under it what is set now or what it is for.
     */
    private void row(LinearLayout parent, int icon, String title, String sub, String value, final Runnable action) {
        row(parent, icon, title, sub, value, V_PLAIN, action);
    }

    /** The same with the look of the value chosen: quiet words, or green or amber ones. */
    private void row(LinearLayout parent, int icon, String title, String sub, String value, int kind, final Runnable action) {
        boolean set = value != null && !value.isEmpty();
        LinearLayout row = Kit.row(a, Kit.badge(a, icon, turn++), title, set ? value : sub, Kit.twilight() ? Kit.chevron(a) : null);
        if (set && (kind == V_AMBER || kind == V_GREEN)) {
            LinearLayout words = (LinearLayout) row.getChildAt(1);
            ((TextView) words.getChildAt(1)).setTextColor(kind == V_AMBER ? Ui.AMBER : Ui.night ? 0xFF7ADB99 : 0xFF146C2E);
        }
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> run(action, title));
        parent.addView(row, Ui.wide(a, 0));
    }

    /** "‹ Settings" and the page title. */
    private void header(String title) {
        if (Ui.modern) {   // a back arrow and the title on one line
            LinearLayout bar = Kit.line(a);
            bar.setMinimumHeight(a.dp(56));
            LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(a.dp(48), a.dp(48));
            al.setMarginStart(a.dp(-10));
            bar.addView(Ui.back(a, "Settings", v -> show(MENU)), al);
            TextView t = Ui.display(a, title, 24, Ui.INK);
            t.setPaddingRelative(a.dp(4), 0, 0, 0);
            bar.addView(t, Kit.grow());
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

    // ------------------------------------------------------------------ look

    /** The part of the look page that is showing: 0 Look, 1 Display, 2 Sleep screen. It is kept while the app is open. */
    private static int lookTab;

    /**
     * Appearance, in three parts picked with the switch at the top, none of them folded away: Look (the live preview and
     * the theme), Display (what the home screen shows, and its spacing) and Sleep screen.
     */
    private void look() {
        header("Appearance");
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
        lookFluid(lookBox, r);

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
        space.addView(Ui.label(a, "Top space moves the clock and your day down. Bottom space leaves room for the app dock.",
                12, Ui.MUTED, false), Ui.wide(a, 4));

        lockPart(Ui.modern ? quiet(displayBox, "On the lock screen", 28) : Ui.section(a, displayBox, "On the lock screen", null), r);

        // ---- Sleep screen
        new SleepPicker(a, Ui.modern ? quiet(sleepBox, null, 8) : Ui.section(a, sleepBox, "Sleep screen", null));

        tabs.setListener(i -> showLookTab(i, lookBox, displayBox, sleepBox));
        tabs.pick(lookTab, false);
        showLookTab(lookTab, lookBox, displayBox, sleepBox);
        a.addFooter(body);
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

    private SkyCard skyCard;

    /** The location was allowed or not: the part says so, and the pictures are drawn again. */
    void skyChanged() {
        if (skyCard != null && (open == LOOK || open == SKY)) skyCard.fill();
        a.previewChanged();
    }

    /** Simple has no Appearance page: the colour of its theme is a page of its own there. */
    private void colourPage() {
        header("Theme colour");
        LinearLayout box = Kit.column(a);
        body.addView(box, Ui.wide(a, 12));
        new ColourCard(a, box, this::colourChosen);
    }

    /** Another colour: the screen is built again in it, on this page. */
    private void colourChosen() {
        a.previewChanged();
        if (!a.restyle()) show(open);
    }

    /** Simple has no Appearance page: "Sun and weather" is a page of its own there. */
    private void skyPage() {
        header("Sun and weather");
        LinearLayout box = Kit.column(a);
        body.addView(box, Ui.wide(a, 12));
        skyCard = new SkyCard(a, box);
    }

    /**
     * The Look part of Home screen look, top to bottom: the live preview (a band across the screen, the top of your home screen in a frame with
     * its name under it), Background (the looks in a row that slides sideways: the one of the theme, Simple, both Fluid Horizon looks, Day sky
     * and Scenic), and what belongs to the chosen one: the theme, or Light and Night and the four sets of colours.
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

        // ---- the theme of the app, which comes first
        lookBox.addView(Ui.eyebrow(a, "Theme"), Ui.wide(a, 19));
        LinearLayout themeBox = Kit.column(a);
        lookBox.addView(themeBox, Ui.wide(a, 12));
        String name = Looks.NAMES[LookStore.design(a)];
        LinearLayout themeRow = Kit.row(a, Kit.badge(a, Glyph.LAYERS, 0), name, Looks.ABOUT[LookStore.design(a)], Kit.chevron(a));
        themeRow.setContentDescription(Lang.tr("Theme") + ": " + Lang.tr(name));
        themeRow.setClickable(true);
        themeRow.setOnClickListener(v -> run(this::openThemes, "Theme"));
        themeBox.addView(themeRow, Ui.wide(a, 0));
        Kit.dressRows(themeBox);

        // ---- the colour of the theme, for the two that can take one
        if (Looks.colourful(LookStore.design(a))) {
            lookBox.addView(Ui.eyebrow(a, "Theme colour"), Ui.wide(a, 24));
            LinearLayout colours = Kit.column(a);
            lookBox.addView(colours, Ui.wide(a, 8));
            new ColourCard(a, colours, this::colourChosen);
        }

        // ---- light or dark: one choice, for the app and for the home screen whatever its look
        lookBox.addView(Ui.eyebrow(a, "Light or dark"), Ui.wide(a, 24));
        Segmented modeSeg = new Segmented(a, Looks.MODES, 40);
        modeSeg.pick(LookStore.mode(a), false);
        final TextView modeNote = Ui.label(a, modeWords(), 13, Ui.MUTED, false);
        modeSeg.setListener(i -> {
            LookStore.setMode(a, i);
            modeNote.setText(Lang.tr(modeWords()));
            modeChosen();
        });
        lookBox.addView(modeSeg, Ui.wide(a, 12));
        lookBox.addView(modeNote, Ui.wide(a, 8));

        // ---- the home screen: as the theme has it, or one of the looks of its own
        lookBox.addView(Ui.eyebrow(a, "Home screen look"), Ui.wide(a, 24));
        bgPicker = new BackgroundPicker(a, lookBox);
        bgPicker.onChanged(this::lookChanged);

        // ---- the sky of the home screen
        lookBox.addView(Ui.eyebrow(a, "Sun and weather"), Ui.wide(a, 24));
        LinearLayout skyBox = Kit.column(a);
        lookBox.addView(skyBox, Ui.wide(a, 8));
        skyCard = new SkyCard(a, skyBox);

        // ---- the looks of their own have four sets of colours
        colourBox = Kit.column(a);
        colourBox.setClipChildren(false);
        lookBox.addView(colourBox, Ui.wide(a, 0));
        colourBox.addView(Ui.eyebrow(a, "Colours"), Ui.wide(a, 24));
        swatchBox = new LinearLayout(a);
        swatchBox.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sbl = Ui.wide(a, 8);
        sbl.leftMargin = -edge;
        sbl.rightMargin = -edge;
        colourBox.addView(swatchBox, sbl);
        rebuildSwatches();
        lookChanged();
    }

    /** Shows the parts of the page that belong to the look in use. */
    private void lookChanged() {
        if (colourBox == null) return;
        colourBox.setVisibility(DayBackground.effective(a) == DaySky.THEME ? View.GONE : View.VISIBLE);   // the theme has its own colours
        if (liveCaption != null) liveCaption.setText(lookCaption());
    }

    /** What the choice of light or dark means, in a line under it. */
    private String modeWords() {
        switch (LookStore.mode(a)) {
            case Looks.LIGHT: return "The app and the home screen stay light, day and night.";
            case Looks.DARK: return "The app and the home screen stay dark, day and night.";
            default: return "Dark when your phone is dark, and from one hour before bedtime until you wake up. Light the rest of the day.";
        }
    }

    /** Light or dark was picked: the screen is built again in the other colours, on this page, or only its pictures are drawn again. */
    private void modeChosen() {
        if (a.restyle()) return;
        rebuildSwatches();
        a.previewChanged();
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

    /** "Fluid Horizon \u00B7 Teal \u00B7 Auto": the look, its colours, and light, dark or automatic, as the preview shows it. */
    private String lookCaption() {
        try {
            if (DayBackground.effective(a) == DaySky.THEME) return themeValue();
            return Lang.tr(DaySky.NAMES[DayBackground.effective(a)]) + " \u00B7 " + Lang.tr(Routine.PALETTE_NAMES[a.routine().palette]) + " \u00B7 "
                    + Lang.tr(Looks.MODES[LookStore.mode(a)]);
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

    /** Applies a set of colours: saves it and redraws the swatches and everything that shows the day. */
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
        boolean night = LookStore.dark(a);
        if (liveCaption != null) liveCaption.setText(lookCaption());
        // round swatches of 44dp: the picked one ringed in teal, "PRO" under the ones that need it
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
    }

    private PosterView lockView;

    /** The lock screen: whether the poster makes room for the clock of the phone there, how much, and a small picture of it. */
    private void lockPart(LinearLayout box, final Routine r) {
        final LinearLayout more = new LinearLayout(a);
        more.setOrientation(LinearLayout.VERTICAL);
        box.addView(Ui.toggle(a, "Make room for the phone's clock", r.lockPct > 0, (b, on) -> {
            r.lockPct = on ? Routine.LOCK_PCT : 0;
            a.persist();
            more.setVisibility(on ? View.VISIBLE : View.GONE);
            if (on) fillLock(more, r);
            a.previewChanged();
        }), Ui.wide(a, 4));
        box.addView(Ui.label(a, "While your phone is locked, its own clock stands over your day. The clock and date of Dinacharya are then left out, and your day begins lower.",
                12, Ui.MUTED, false), Ui.wide(a, 2));
        box.addView(more, Ui.wide(a, 0));
        more.setVisibility(r.lockPct > 0 ? View.VISIBLE : View.GONE);
        if (r.lockPct > 0) fillLock(more, r);
    }

    private void fillLock(LinearLayout more, final Routine r) {
        more.removeAllViews();
        final String name = "Where your day begins";
        final TextView t = Ui.label(a, Lang.tr(name) + ": " + r.lockPct + "%", 14, Ui.INK, false);
        more.addView(t, Ui.wrap(a, 12));
        SeekBar sb = new SeekBar(a);
        sb.setMax(Routine.LOCK_MAX - Routine.LOCK_MIN);
        sb.setProgress(r.lockPct - Routine.LOCK_MIN);
        sb.setContentDescription(Lang.tr(name));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                a.routine().lockPct = Routine.LOCK_MIN + progress;
                t.setText(Lang.tr(name) + ": " + (Routine.LOCK_MIN + progress) + "%");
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
        more.addView(sb, Ui.wide(a, 2));
        if (lockView == null) {
            lockView = new PosterView(a);
            lockView.setLockPicture(true);
            lockView.setContentDescription(Lang.tr("Your lock screen"));
            a.registerPreview(lockView);
        }
        if (lockView.getParent() != null) ((ViewGroup) lockView.getParent()).removeView(lockView);
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int w = Math.min((int) (dm.widthPixels * 0.42f), a.dp(200));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, Math.round(w * Math.min(2.25f, dm.heightPixels / (float) dm.widthPixels)));
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        lp.topMargin = a.dp(14);
        lp.bottomMargin = a.dp(6);
        more.addView(lockView, lp);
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
        String pass = owned ? "" : VideoPass.line(a);
        String line = owned ? "Thank you for supporting the app." : pass.isEmpty() ? "Goals, unlimited locks, themes & no ads" : pass;
        View card;
        if (Kit.clean()) {   // a row like the others, with a blue star
            LinearLayout box = Kit.column(a);
            LinearLayout r = Kit.row(a, Kit.badge(a, Glyph.STAR, Ui.T.fill, Ui.T.onFill), "Dinacharya Pro", line, null);
            box.addView(r, Ui.wide(a, 0));
            Kit.dressRows(box);
            r.setOnClickListener(v -> a.openPro());
            body.addView(box, Ui.wide(a, 20));
            return;
        }
        if (Kit.sunrise()) {   // a card with a sun coming up in its corner
            android.widget.FrameLayout sun = new android.widget.FrameLayout(a);
            sun.setBackground(Kit.corners(a, Looks.sunOf(Ui.look).card, 28, 28, 28, 28));
            sun.setClipToOutline(true);
            sun.setMinimumHeight(a.dp(124));
            View disc = new View(a);
            disc.setBackground(Ui.box(a, Looks.sunOf(Ui.look).cardSun, 0, 75));
            android.widget.FrameLayout.LayoutParams dl = new android.widget.FrameLayout.LayoutParams(a.dp(150), a.dp(150), Gravity.BOTTOM | Gravity.END);
            dl.setMarginEnd(a.dp(-24));
            dl.bottomMargin = a.dp(-54);
            sun.addView(disc, dl);
            LinearLayout words = Kit.column(a);
            words.setPaddingRelative(a.dp(20), a.dp(20), a.dp(132), a.dp(20));
            TextView t = Ui.label(a, "Dinacharya Pro", 20, Looks.sunOf(Ui.look).cardInk, true);
            t.setTypeface(LookStore.strong(Ui.look));
            words.addView(t, Ui.wide(a, 0));
            words.addView(Ui.label(a, line, 15, Looks.sunOf(Ui.look).cardInk, false), Ui.wide(a, 0));
            sun.addView(words, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            card = sun;
        } else {   // an amber card with a round star
            int fill = Ui.night ? 0xFF5F4100 : 0xFFFFDEA6, ink = Ui.night ? 0xFFFFDEA6 : 0xFF281900, star = Ui.night ? 0xFFF2BF5B : 0xFF805600;
            LinearLayout h = Kit.hero(a, fill);
            LinearLayout top = Kit.line(a);
            View orb = Kit.orb(a, Glyph.SPARK, star, fill, 56);
            LinearLayout.LayoutParams ol = (LinearLayout.LayoutParams) orb.getLayoutParams();
            ol.setMargins(a.dp(-6), a.dp(-6), a.dp(-6), a.dp(-6));
            top.addView(orb, ol);
            LinearLayout words = Kit.column(a);
            words.addView(Ui.label(a, "Dinacharya Pro", 16, ink, true), Ui.wide(a, 0));
            words.addView(Ui.label(a, line, 14, ink, false), Ui.wide(a, 0));
            LinearLayout.LayoutParams wl = Kit.grow();
            wl.setMarginStart(a.dp(22));
            top.addView(words, wl);
            top.addView(new Glyph(a, owned ? Glyph.CHECK : Glyph.CHEVRON, ink), Kit.start(a, a.dp(24), a.dp(24), 8));
            h.addView(top, Ui.wide(a, 0));
            card = h;
        }
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(Lang.tr("Dinacharya Pro"));
        card.setOnClickListener(v -> a.openPro());
        body.addView(card, Ui.wide(a, Kit.sunrise() ? 16 : 12));
        if (Kit.sunrise()) body.addView(new View(a), Ui.lp(a, 1, a.dp(14), 0));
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
        perm(card, "Approximate location", "The weather on your wallpaper.", SkyStore.allowed(a), () -> SkyStore.ask(a));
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
            {"Home screen", "Dinacharya is your home screen: no apps on it, just your day, with the slot you are in highlighted. "
                    + "Tap your day to open the dashboard, swipe up for every app, down for notifications, press and hold for its settings. Settings > Home screen has the rest, and Take the tour shows it all."},
            {"Routine", "Pick a start time; every slot follows. Drag ≡ to move a slot, swipe left to delete, swipe right to add one below. "
                    + "Tap ⋮ on a slot for notes, duplicating and more."},
            {"Weekdays and weekends", "On the Routine tab, add another routine and tap the days it is used on. "
                    + "Alarms, the home screen and reports follow the right one each day."},
            {"Alarms", "Turn alarms on from the Alarms card on Home. When one rings, say if you continue as planned or change the slot for today. "
                    + "If one does not ring, open Settings > Alarms: the checklist shows what is missing, and Ring a test alarm tries it in 10 seconds."},
            {"Goals", "On Insights, set a daily goal for a type such as Study. Kept slots of that type fill it up; days in a row make a streak."},
            {"Undo", "After deleting, moving or adding, a bar with Undo appears for a few seconds."},
            {"Backup", "On Backup, sign in with Google and choose Daily, Weekly or Monthly. Restore on a new phone from the same page."},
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
        return deviceLine(a);
    }

    static String deviceLine(Context a) {
        return "Dinacharya Minimalist Launcher " + buildName(a) + " on Android " + Build.VERSION.RELEASE + " (" + Build.MANUFACTURER + " " + Build.MODEL + ")"
                + ", language " + Lang.current();
    }

    /** The feedback page: things to tick and a comment, sent by the phone's email app. */
    private void feedback() {
        a.startActivity(new Intent(a, FeedbackActivity.class));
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
                        + "Set it up: open Backup in Settings.",
                "Open", () -> a.go(MainActivity.TAB_BACKUP));
        no = topic(card, parts, no, "Look, theme and language",
                "Choose one of four themes, each light, dark or automatic: Clean is free, and Pro adds Sunrise, Summit and Twilight. You can also change the clock, the phone use and the spacing. The app speaks English, Hindi, Marathi, Gujarati, Bengali, Tamil, Telugu, French, Italian, Russian, German, Spanish, Indonesian, Portuguese and Arabic. "
                        + "Set it up: Settings > Appearance, and Settings > Language.",
                "Appearance", () -> show(LOOK),
                "Language", () -> LanguageDialog.show(a, Ui.dialogTheme()));
        no = topic(card, parts, no, "Free and Pro",
                "Free keeps the home screen, alarms, to-dos, today's report, one paused app and one locked app, with a small ad on some dashboard screens. Pro removes the ads and opens goals, every saved day, more pauses and locks, extra routines and all themes. "
                        + "When it is offered, you can try a Pro feature first: watch two short videos and it opens for a day. Study groups come only with Pro. Set it up: the Pro card at the top of Settings.",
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
