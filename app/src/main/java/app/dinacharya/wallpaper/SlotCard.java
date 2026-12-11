package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * The frosted card that floats over the home screen when you swipe right over the day: the slot going on with its time and progress, and the
 * things you do to it without leaving home (Finish early, Take a break, Change plan for today, Slot to-dos) and the Library mode switch.
 * Everything is done here, over the home screen, with the same code as the Now card in the dashboard ({@link SlotQuick} for Change plan
 * and the to-do list). See {@link FluidRules} for the numbers and the design.
 */
final class SlotCard {
    /** What the card asks of the home screen. */
    interface Host {
        /** Close the card (the home screen shows again). */
        void close();

        /** Something changed: close the card and redraw. */
        void changed();

        /** Close the card and open Change plan for the slot going on. */
        void changePlan();

        /** Close the card and open the to-do list of the slot going on. */
        void todos();
    }

    private SlotCard() {
    }

    private static int dp(Activity a, float v) {
        return Ui.dp(a, v);
    }

    private static TextView text(Activity a, String s, float sp, int color, Typeface tf, boolean tabular) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        if (tabular) t.setFontFeatureSettings("tnum");
        return t;
    }

    private static GradientDrawable box(int fill, int stroke, float radiusDp, Activity a) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(a, radiusDp));
        if (stroke != 0) g.setStroke(Math.max(1, dp(a, 1)), stroke);
        return g;
    }

    private static int partIndex(Plan.DayPlan saved, Routine.Block b, int tt) {
        if (b.partMs > 0L) return SlotPlay.indexOfPartStart(saved, b.slotSrc(), b.partMs);
        return SlotPlay.indexOfPart(saved, b.slotSrc(), tt);
    }

    /**
     * The card, or null when no slot is going on that it can act on. {@code blur}: the phone blurs what is behind the window, so the card can
     * be more see-through.
     */
    static View build(final Activity a, final Host host, boolean blur) {
        final Routine base = Store.load(a);
        final long nowMs = System.currentTimeMillis();
        final Plan.DayPlan saved;
        final Plan.DayPlan p;
        try {
            saved = Plan.resolve(base, Store.overrides(a, base), nowMs, Store.zone());
            p = Store.livePlan(a, base, saved, nowMs);
        } catch (RuntimeException e) {
            CrashLog.note(a, "slot card", e);
            return null;
        }
        if (p.cur < 0) return null;
        final Routine.Slot sl = p.sc.slots.get(p.cur);
        final Routine.Block b = sl.block;
        final boolean onBreak = b.live == Routine.LIVE_BREAK;
        final boolean waiting = b.live == Routine.LIVE_WAIT;
        final boolean off = b.live == Routine.LIVE_OFF;
        if (off) return null;
        boolean systemNight = (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        final boolean dark = PosterRenderer.isNight(base, systemNight);
        final int ink = dark ? FluidRules.DARK_INK : FluidRules.LIGHT_INK;
        final int ink2 = dark ? FluidRules.DARK_INK2 : FluidRules.LIGHT_INK2;
        final int acc = dark ? FluidRules.KIND_DARK[0] : FluidRules.KIND_LIGHT[0];
        final int hair = dark ? 0x26FFFFFF : 0x1F111827;
        final Typeface semi = Typeface.create("sans-serif-medium", Typeface.BOLD);
        final Typeface med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        final Typeface reg = Typeface.create("sans-serif", Typeface.NORMAL);

        FrameLayout overlay = new FrameLayout(a);
        overlay.setClickable(true);
        overlay.setBackgroundColor(dark ? (blur ? 0x66081014 : 0xB3081014) : (blur ? 0x66EDF3F5 : 0xB3EDF3F5));
        overlay.setOnClickListener(v -> host.close());

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(a, 16), dp(a, 18), dp(a, 16), dp(a, 12));
        int glass = dark ? (blur ? FluidRules.DARK_GLASS : 0xF2121E24) : (blur ? FluidRules.LIGHT_GLASS : 0xF5FFFFFF);
        card.setBackground(box(glass, hair, 24, a));
        card.setClickable(true);   // a tap on the card itself does not close it

        // the header: the slot, its time and how far through it you are
        String title = b.title.isEmpty() ? Routine.KIND_NAMES[b.kind] : b.title;
        card.addView(text(a, title, 20f, ink, semi, false));
        String sub;
        if (onBreak) {
            sub = "On a break  ·  back at " + Routine.formatTime(sl.end, base.fmt24);
        } else if (waiting) {
            sub = "Starts at " + Routine.formatTime(sl.end, base.fmt24);
        } else {
            sub = Routine.formatTime(sl.start, base.fmt24) + " – " + Routine.formatTime(sl.end, base.fmt24) + "  ·  "
                    + Routine.formatDuration(Math.max(0, sl.end - p.tt)) + " left";
        }
        TextView subV = text(a, sub, 13f, ink2, reg, true);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(a, 4);
        card.addView(subV, sp);

        float frac = FluidRules.progress(p.tt, sl.start, sl.end);
        FrameLayout bar = new FrameLayout(a);
        bar.setBackground(box(dark ? 0x33FFFFFF : 0x1A111827, 0, 2, a));
        View fill = new View(a);
        fill.setBackground(box(acc, 0, 2, a));
        bar.addView(fill, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
        final float shown = frac;
        bar.addOnLayoutChangeListener((v, l, t, r, bt, ol, ot, or, ob) -> {
            ViewGroup.LayoutParams lp = fill.getLayoutParams();
            int w = Math.max(shown > 0f ? dp(a, 4) : 0, Math.round((r - l) * shown));
            if (lp.width != w) {
                lp.width = w;
                fill.setLayoutParams(lp);
            }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 4));
        bp.topMargin = dp(a, 12);
        bp.bottomMargin = dp(a, 14);
        card.addView(bar, bp);

        // the actions
        final Routine.Block owner = ownerOf(saved, b, saved.tt);
        final SlotNow strictNow = SlotNow.read(a);
        final boolean strict = strictNow.strict;   // a strict slot: no early finish, no break, no change of plan
        if (strict) {
            addRow(a, card, Glyph.LOCK, "Disciple mode", Strict.clock(a, strictNow.endMs), ink, ink2, hair, acc, dark, v -> Strict.refuse(a));
        }
        if (!waiting && !strict) {
            final EarlyFinish.Offer offer = SlotActions.earlyOffer(a);
            if (offer != null) {
                String label = offer.kind == EarlyFinish.SLEEP ? "Go to sleep early" : (offer.curIsSleep ? "Wake up early" : "Finish early");
                addRow(a, card, Glyph.CHECK, label, null, ink, ink2, hair, acc, dark, v -> {
                    host.close();
                    SlotSheets.finish(a, offer, host::changed);
                });
            }
            if (onBreak) {
                addRow(a, card, Glyph.PLAY, "Back to work", null, ink, ink2, hair, acc, dark, v -> {
                    SlotActions.endBreak(a);
                    host.changed();
                });
            } else if (SlotPlay.canBreak(p)) {
                addRow(a, card, Glyph.TIMER, "Take a break (10 min)", null, ink, ink2, hair, acc, dark, v -> {
                    long end = SlotActions.takeBreak(a, 10);
                    if (end > 0) {
                        java.time.ZonedDateTime z = java.time.Instant.ofEpochMilli(end).atZone(Store.zone());
                        Lang.toast(a, "Break until " + Routine.formatTime(z.getHour() * 60 + z.getMinute(), base.fmt24), Toast.LENGTH_SHORT).show();
                    } else {
                        Lang.toast(a, "No break can be taken in this slot now.", Toast.LENGTH_SHORT).show();
                    }
                    host.changed();
                });
            }
        }
        if (!strict && !onBreak && !waiting && owner.src >= 0 && !owner.skipped && owner.kind != Routine.SLEEP) {
            addRow(a, card, Glyph.CALENDAR, "Change plan for today", null, ink, ink2, hair, acc, dark, v -> host.changePlan());
        }
        final int sIdx = partIndex(saved, b, saved.tt);
        if (sIdx >= 0 && !saved.sc.slots.get(sIdx).block.skipped) {
            String pillText = null;
            try {
                Routine.Block ob = saved.sc.slots.get(sIdx).block;
                List<Routine.Block> blocks = new ArrayList<>();
                for (Routine.Slot s : saved.sc.slots) blocks.add(s.block);
                Todos t = Store.todosFor(a, saved.day, blocks);
                List<SlotTodo.Row> rows = SlotTodo.rows(t, saved.day, blocks, ob.slotSrc(), base.goalsFor(saved.day, blocks),
                        SlotTodo.passedMinutes(saved, ob.slotSrc()));
                int[] cnt = SlotTodo.counts(rows);
                pillText = FluidRules.todoPill(cnt[0], cnt[1]);
            } catch (RuntimeException e) {
                CrashLog.note(a, "slot card to-dos", e);
            }
            addRow(a, card, Glyph.CHECKLIST, "Slot to-dos", pillText, ink, ink2, hair, acc, dark, v -> host.todos());
        }

        // Library mode: tap the row (the switch shows the state) and the usual way of turning it on or off follows
        View div = new View(a);
        div.setBackgroundColor(hair);
        LinearLayout.LayoutParams dv = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(a, 1)));
        dv.topMargin = dp(a, 6);
        dv.bottomMargin = dp(a, 6);
        card.addView(div, dv);
        boolean libOn = false;
        try {
            libOn = Store.library(a).on(nowMs, Store.zone());
        } catch (RuntimeException e) {
            CrashLog.note(a, "slot card library", e);
        }
        final boolean lib = libOn;
        LinearLayout libRow = new LinearLayout(a);
        libRow.setOrientation(LinearLayout.HORIZONTAL);
        libRow.setGravity(Gravity.CENTER_VERTICAL);
        libRow.setMinimumHeight(dp(a, 56));
        libRow.setPadding(dp(a, 4), 0, dp(a, 4), 0);
        libRow.addView(new Glyph(a, Glyph.BOOK, ink2), icon(a, 22, 14));
        LinearLayout words = new LinearLayout(a);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(text(a, "Library mode", 15f, ink, med, false));
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wl.topMargin = dp(a, 2);
        words.addView(text(a, "Silence alerts & lock distracting apps", 12f, ink2, reg, false), wl);
        libRow.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(a);
        sw.setChecked(lib);
        sw.setClickable(false);
        sw.setFocusable(false);
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{0xFFFFFFFF, dark ? 0xFFD2D2D6 : 0xFFFFFFFF}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{acc, dark ? 0x55FFFFFF : 0x33000000}));
        libRow.addView(sw);
        libRow.setOnClickListener(v -> {
            host.close();
            LibraryDialog.set(a, !lib, host::changed);
        });
        libRow.setBackground(ripple(dark, 12, a));
        card.addView(libRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // The spec: anchored low, in the middle of the thumb's reach, with a 24dp margin on each side
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        cp.leftMargin = dp(a, 24);
        cp.rightMargin = dp(a, 24);
        cp.bottomMargin = dp(a, 40);
        if (DayBackground.effective(a) == DaySky.FLUID_SUN) {
            // The sun arc picture: the card sits to the right (99 from the left, 20 from the right) so the rail stays in view beside it;
            // on a narrow screen it keeps at least 250 across.
            float wDp = a.getResources().getDisplayMetrics().widthPixels / a.getResources().getDisplayMetrics().density;
            cp.leftMargin = dp(a, Math.max(24f, Math.min(99f, wDp - 20f - 250f)));
            cp.rightMargin = dp(a, 20);
        }
        overlay.addView(card, cp);
        Insets.pad(overlay);
        overlay.setContentDescription(title + ". Quick actions.");
        return overlay;
    }

    /** The block of the saved plan that this part of the live day belongs to (a break or a wait belongs to the slot it sits in). */
    private static Routine.Block ownerOf(Plan.DayPlan saved, Routine.Block b, int tt) {
        int i = partIndex(saved, b, tt);
        return i >= 0 ? saved.sc.slots.get(i).block : b;
    }

    private static android.graphics.drawable.Drawable ripple(boolean dark, float radiusDp, Activity a) {
        return new RippleDrawable(ColorStateList.valueOf(dark ? 0x22FFFFFF : 0x14000000), null, box(0xFFFFFFFF, 0, radiusDp, a));
    }

    private static LinearLayout.LayoutParams icon(Activity a, float sizeDp, float gapDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(a, sizeDp), dp(a, sizeDp));
        lp.rightMargin = dp(a, gapDp);
        return lp;
    }

    /** One action: 48dp high, a hairline edge, a thin icon, the words, an optional pill (the to-do count) and a chevron. */
    private static void addRow(Activity a, LinearLayout card, int glyph, String label, String pill, int ink, int ink2, int hair, int acc,
                               boolean dark, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(a, 14), 0, dp(a, 12), 0);
        row.setMinimumHeight(dp(a, 48));
        GradientDrawable bg = box(dark ? 0x0DFFFFFF : 0x0A111827, hair, 12, a);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(dark ? 0x22FFFFFF : 0x14000000), bg, box(0xFFFFFFFF, 0, 12, a)));
        row.addView(new Glyph(a, glyph, ink), icon(a, 20, 12));
        TextView t = text(a, label, 15f, ink, Typeface.create("sans-serif-medium", Typeface.NORMAL), false);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (pill != null) {
            TextView p = text(a, pill, 12f, acc, Typeface.create("sans-serif-medium", Typeface.BOLD), true);
            p.setPadding(dp(a, 10), dp(a, 4), dp(a, 10), dp(a, 4));
            p.setBackground(box((acc & 0x00FFFFFF) | 0x26000000, 0, 999, a));
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pl.rightMargin = dp(a, 10);
            row.addView(p, pl);
        }
        LinearLayout.LayoutParams chev = new LinearLayout.LayoutParams(dp(a, 16), dp(a, 16));
        row.addView(new Glyph(a, Glyph.CHEVRON, ink2), chev);
        row.setOnClickListener(click);
        row.setContentDescription(pill == null ? label : label + ", " + pill);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(a, 8);
        card.addView(row, lp);
    }
}
