package app.dinacharya.wallpaper;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * The "this is part of Pro" message shared by the home screen, its settings and the dashboard. Besides "See Pro", it offers the one
 * way to use a part of Pro without paying: watch two short videos and that one feature is open for a day (see {@link VideoPass}). The
 * person picks; nothing plays until they do.
 */
final class ProPrompt {
    private ProPrompt() {
    }

    /** Opens the Pro screen on top of the current one. */
    static void open(Activity a) {
        try {
            a.startActivity(new Intent(a, ProActivity.class));
        } catch (RuntimeException e) {
            CrashLog.note(a, "pro screen", e);
        }
    }

    /**
     * Says that {@code what} is part of Pro, with "See Pro", "Not now" and, when videos are on, the way to open just that with
     * videos. {@code item} is the thing asked for: the videos open it and nothing else. When it cannot be opened now (another one is open, or
     * the week's number is used up) the message says so. {@code unlocked} (may be null) runs after the videos have opened it, so the
     * caller can carry on or redraw.
     */
    static void show(final Activity a, final int item, String what, int dialogTheme, final Runnable unlocked) {
        try {
            String message = what + (several(what) ? " are" : " is") + " part of Pro, which also removes the ads.";
            if (DayPass.byVideo(item) && VideoPass.offered(a)) {
                String no = VideoPass.whyNot(a);
                if (no.isEmpty()) {
                    choose(a, "Part of Pro", message + "\n\nOr watch " + VideoProgress.NEED + " short videos to open this one feature free for a day.",
                            item, dialogTheme, unlocked);
                    return;
                }
                message += "\n\n" + no;
            }
            new DBuilder(a, dialogTheme)
                    .setTitle("Part of Pro")
                    .setMessage(message)
                    .setPositiveButton("See Pro", (d, w) -> open(a))
                    .setNegativeButton("Not now", null)
                    .show();
        } catch (RuntimeException e) {
            CrashLog.note(a, "pro prompt", e);
        }
    }

    /** Whether a feature is named in the plural, for the verb after it. */
    static boolean several(String what) {
        for (String s : new String[]{"Study groups", "Strict locks", "Playful pauses", "Pause rules", "Weekly, monthly and custom trends", "Weekday, weekend", "The saved days"}) if (what.startsWith(s)) return true;
        return what.endsWith(" colours");
    }

    /** The offer: two videos for a day of {@code item}, with "See Pro" and "Not now" beside it. */
    private static void choose(final Activity a, String title, String intro, final int item, int dialogTheme, final Runnable unlocked) {
        final boolean was = Ui.night, dark = Ui.dialogDark(dialogTheme);
        try {
            if (was != dark) Ui.mode(dark);   // the parts take the colours of the sheet, not those of the screen under it
            final AlertDialog.Builder b = new DBuilder(a, dialogTheme);
            final Context cx = b.getContext();
            final AlertDialog[] dlg = new AlertDialog[1];
            LinearLayout box = new LinearLayout(cx);
            box.setOrientation(LinearLayout.VERTICAL);
            int side = Ui.dp(cx, 22);
            box.setPadding(side, Ui.dp(cx, 6), side, 0);
            TextView msg = Ui.label(cx, intro, 15, Ui.MUTED, false);
            msg.setLineSpacing(Ui.dp(cx, 2), 1f);
            box.addView(msg);
            int counted = VideoPass.counted(cx);
            if (counted > 0) {
                TextView got = Ui.label(cx, VideoProgress.progressText(counted), 13, Ui.INK, true);
                LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                gp.topMargin = Ui.dp(cx, 8);
                box.addView(got, gp);
            }
            android.view.View o = CircleKit.answer(cx, false, Glyph.PLAY, VideoProgress.buttonText(counted), v -> {
                if (dlg[0] != null) dlg[0].dismiss();
                VideoPass.watch(a, item, unlocked);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(cx, 16);
            box.addView(o, lp);
            TextView note = Ui.label(cx, "One feature at a time, up to " + DayPass.WEEK + " a week. Only videos you watch to the end count. "
                    + "When the day is up, it closes again and what you set up with it goes back to the free version.", 12, Ui.MUTED, false);
            note.setLineSpacing(Ui.dp(cx, 2), 1f);
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            np.topMargin = Ui.dp(cx, 12);
            box.addView(note, np);
            ScrollView scroll = new ScrollView(cx);
            scroll.addView(box);
            b.setTitle(title).setView(scroll)
                    .setPositiveButton("See Pro", (d, w) -> open(a))
                    .setNegativeButton("Not now", null);
            dlg[0] = b.create();
            dlg[0].show();
            VideoPass.warm(a);   // the first video is fetched while the person reads
        } catch (RuntimeException e) {
            CrashLog.note(a, "pro choice", e);
        } finally {
            if (was != dark) Ui.mode(was);
        }
    }

    /**
     * Under a locked view or a card of Pro things: a button to open one of the things in {@code mask} (a {@link DayPass} mask) with videos.
     * With a single thing it plays the videos for it; with several the person picks one first. When nothing can be opened now it says why.
     * Nothing is added when videos are off, Pro is owned, or all of it is open.
     */
    static void addOffer(final Activity a, final int mask, LinearLayout parent, float topDp, final Runnable unlocked) {
        try {
            if (!VideoPass.offered(a) || Pro.get(a).owned()) return;
            String no = VideoPass.whyNot(a);
            if (!no.isEmpty()) {
                TextView t = Ui.label(a, no, 13, Ui.MUTED, false);
                t.setLineSpacing(Ui.dp(a, 2), 1f);
                parent.addView(t, Ui.wide(a, topDp));
                return;
            }
            final int can = mask & DayPass.BY_VIDEO & ~Pro.open(a);
            if (can == 0) return;
            final boolean one = DayPass.count(can) == 1;
            int counted = VideoPass.counted(a);
            if (counted > 0) parent.addView(Ui.label(a, VideoProgress.progressText(counted), 13, Ui.MUTED, false), Ui.wide(a, topDp));
            parent.addView(Ui.button(a, one ? VideoProgress.buttonText(counted) : "Try one feature free for a day", false,
                    v -> pick(a, can, unlocked)), Ui.wide(a, counted > 0 ? 6 : topDp));
            VideoPass.warm(a);
        } catch (RuntimeException e) {
            CrashLog.note(a, "video offer", e);
        }
    }

    /** Which one of the things in {@code mask} to open: a list, then what it takes. With one thing the videos start at once. */
    static void pick(final Activity a, int mask, final Runnable unlocked) {
        try {
            int can = mask & DayPass.BY_VIDEO & ~Pro.open(a);
            final int n = DayPass.count(can);
            if (n == 0) return;
            if (n == 1) {
                VideoPass.watch(a, DayPass.firstItem(can), unlocked);
                return;
            }
            final int[] items = new int[n];
            String[] names = new String[n];
            int k = 0;
            for (int i = DayPass.FIRST; i <= DayPass.LAST; i++) {
                if (!DayPass.has(can, i)) continue;
                items[k] = i;
                names[k++] = DayPass.title(i);
            }
            new DBuilder(a, Ui.dialogTheme()).setTitle("Which one do you want to open?")
                    .setItems(names, (d, w) -> choose(a, DayPass.title(items[w]),
                            "Watch " + VideoProgress.NEED + " short videos to open this one feature free for a day.", items[w], Ui.dialogTheme(), unlocked))
                    .setNegativeButton("Not now", null).show();
        } catch (RuntimeException e) {
            CrashLog.note(a, "video pick", e);
        }
    }

    /** "Strict pauses: open until tomorrow 4:30 PM." while a pass runs, otherwise empty. */
    static String runningLine(Context c) {
        return VideoPass.openNow(c);
    }
}
