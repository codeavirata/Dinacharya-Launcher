package app.dinacharya.wallpaper;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Brings the tasks of a mentor into the to-do list of the next study slot, and tells the circle when they are ticked there. Which item belongs to
 * which task is kept in the Circle file: "tk_" and the task's id, with the day, the list and the words of the item.
 */
final class CircleTasks {
    private CircleTasks() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("circle", Context.MODE_PRIVATE);
    }

    private static Todos.Item find(Todos t, String[] at) {
        for (Todos.Item i : t.items(LocalDate.parse(at[0]), at[1])) if (i.text.equals(at[2])) return i;
        return null;
    }

    /** After the circles were read: ticked ones are told, new ones are put in. Not on the main thread. True when something was told. */
    static boolean carry(Context c, CircleClient api) {
        if (!Modes.schedules(c)) return false;
        boolean told = false;
        try {
            Map<String, CircleAlerts.Item> open = new HashMap<>();
            for (CircleAlerts.Item i : CircleAlerts.read(c)) if (i.type.equals("task")) open.put(i.id, i);
            Todos t = Store.todos(c);
            SharedPreferences.Editor e = p(c).edit();
            LocalDate today = LocalDate.parse(CircleStore.today(c));
            boolean changed = false;
            for (Map.Entry<String, ?> k : p(c).getAll().entrySet()) {
                if (!k.getKey().startsWith("tk_") || !(k.getValue() instanceof String)) continue;
                String id = k.getKey().substring(3);
                String[] at = ((String) k.getValue()).split("\t");
                CircleAlerts.Item task = open.get(id);
                if (task == null || at.length != 3) {   // done elsewhere, over or taken back
                    e.remove(k.getKey());
                    continue;
                }
                Todos.Item i = find(t, at);
                if (i != null && i.done) {
                    if (api.call("taskdone", "circle", task.circle, "id", id, "on", true).ok) {
                        told = true;
                        e.remove(k.getKey());
                    }
                    open.remove(id);
                } else if (i == null && !LocalDate.parse(at[0]).isBefore(today)) open.remove(id);   // the person took it off the list: it is not put back
                else if (!LocalDate.parse(at[0]).isBefore(today)) open.remove(id);
                else e.remove(k.getKey());   // left over from a day that is past: it goes into a slot of today
            }
            if (!open.isEmpty()) {
                Routine base = Store.load(c);
                Plan.DayPlan d = Plan.resolve(base, Store.overrides(c, base), System.currentTimeMillis(), Store.zone());
                String scope = null;
                for (int i = Math.max(0, d.cur); i < d.sc.slots.size() && scope == null; i++) {
                    Routine.Block b = d.sc.slots.get(i).block;
                    int type = b.kind == Routine.TASK ? Looks.type(b.kind, b.sub) : -1;
                    if (type == Looks.STUDY || type == Looks.AFFAIRS) scope = Todos.slotScope(b.src);
                }
                if (scope != null) for (CircleAlerts.Item i : open.values()) {
                    int n = t.add(d.day, scope, i.text + " (" + i.name + ")");
                    if (n < 0) continue;
                    e.putString("tk_" + i.id, d.day + "\t" + scope + "\t" + t.items(d.day, scope).get(n).text);
                    changed = true;
                }
            }
            e.apply();
            if (changed) Store.saveTodos(c, t);
        } catch (RuntimeException ex) {
            CrashLog.note(c, "circle tasks", ex);
        }
        return told;
    }

    /** Done on the circle's page: the item in the to-do list gets its tick too. */
    static void done(Context c, String id) {
        try {
            String s = p(c).getString("tk_" + id, "");
            if (s.isEmpty()) return;
            String[] at = s.split("\t");
            Todos t = Store.todos(c);
            List<Todos.Item> l = t.items(LocalDate.parse(at[0]), at[1]);
            for (int i = 0; i < l.size(); i++) if (l.get(i).text.equals(at[2])) t.setDone(LocalDate.parse(at[0]), at[1], i, true);
            Store.saveTodos(c, t);
            p(c).edit().remove("tk_" + id).apply();
        } catch (RuntimeException e) {
            CrashLog.note(c, "circle task done", e);
        }
    }
}
