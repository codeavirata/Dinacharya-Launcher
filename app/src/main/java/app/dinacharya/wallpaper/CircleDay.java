package app.dinacharya.wallpaper;

import android.app.Activity;
import android.widget.LinearLayout;

import java.time.LocalDate;
import java.util.List;

/** A lighter tomorrow, suggested by a mentor: the last study slots of the day are taken off, for that day only, and only if the person wants it. */
final class CircleDay {
    private CircleDay() {
    }

    static void offer(final Activity a, String from, final Runnable seen) {
        if (!Modes.schedules(a)) {
            seen.run();
            return;
        }
        final Routine base = Store.load(a);
        final Overrides ov = Store.overrides(a, base);
        final LocalDate day = LocalDate.parse(CircleStore.today(a)).plusDays(1);
        final Plan.DayPlan d = Plan.plan(base, ov, day, Store.zone());
        final List<Integer> off = CircleRules.lighter(d.sc.slots);
        if (off.isEmpty()) {
            Lang.toast(a, "Tomorrow is light already.", android.widget.Toast.LENGTH_LONG).show();
            seen.run();
            return;
        }
        LinearLayout in = CircleKit.sheet(a);
        in.addView(CircleKit.own(a, from + ": " + Lang.tr("take tomorrow a little easier. These slots would be free:"), 15, Ui.INK, false), Ui.wide(a, 0));
        for (int i = off.size() - 1; i >= 0; i--) CircleKit.item(a, in, null, d.sc.slots.get(off.get(i)).block.title, CircleLive.clock(a, d.slotStartMs(off.get(i))) + " \u2013 " + CircleLive.clock(a, d.slotEndMs(off.get(i))), null);
        in.addView(Ui.label(a, "Only tomorrow changes. Your routine stays as it is, and you can bring a slot back in the Routine tab.", 13, Ui.MUTED, false), Ui.wide(a, 8));
        new DBuilder(a).setTitle("A lighter day?").setView(in).setNegativeButton("No, thank you", (x, w) -> seen.run()).setPositiveButton("Use it tomorrow", (x, w) -> {
            try {
                for (int i : off) Plan.edit(base, ov, day, d.sc.slots.get(i).block.src, true, null);
                Store.saveOverrides(a, base, ov);
                AlarmScheduler.reschedule(a);
                Lang.toast(a, "Tomorrow is lighter now.", android.widget.Toast.LENGTH_LONG).show();
            } catch (RuntimeException e) {
                CrashLog.note(a, "lighter day", e);
            }
            seen.run();
        }).show();
    }
}
