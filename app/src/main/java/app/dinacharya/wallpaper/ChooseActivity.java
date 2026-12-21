package app.dinacharya.wallpaper;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * "Choose your style": the first thing after the welcome. Simple (a calm wallpaper and a quiet home screen) and Routine (the day in slots,
 * with alarms that ask) are shown side by side, with nothing chosen for the person, and both start with every alarm off.
 * Simple goes on to pick a wallpaper; Routine goes on to the setup as it has always been.
 */
public class ChooseActivity extends LangActivity {
    private int picked = -1;
    private LinearLayout[] cards = new LinearLayout[2];
    private TextView[] marks = new TextView[2];
    private Button go;

    @Override
    protected int look() {
        return LOOK_OWN;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        Ui.nightNow(this);   // also tells whether Fluid Horizon is in use
        Ui.screen(this, !Ui.fluid);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 8));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        col.addView(Ui.eyebrow(this, "Your style"));
        col.addView(Ui.display(this, "How do you want to use Dinacharya?", 28, Ui.INK), Ui.wide(this, 10));
        col.addView(Ui.label(this, "Pick one. You can switch any time in Settings, and nothing is deleted when you do.", 15, Ui.MUTED, false),
                Ui.wide(this, 8));

        addCard(col, AppMode.SIMPLE, Glyph.SUNRISE, "Simple",
                "A calm wallpaper and a quiet home screen.",
                new String[]{"Calm wallpapers, free", "No schedule, no alarms, no reports", "All your apps one swipe up"});
        addCard(col, AppMode.ROUTINE, Glyph.ROUTINE, "Routine",
                "Your day in slots, with alarms that ask.",
                new String[]{"Your whole day, live on the home screen", "Alarms that ask what you are doing", "A report on how each day went"});

        // the same promise for both, said once and in plain sight
        LinearLayout promise = new LinearLayout(this);
        promise.setOrientation(LinearLayout.HORIZONTAL);
        promise.setGravity(Gravity.CENTER_VERTICAL);
        TextView tick = Ui.label(this, "\u2713", 13, Ui.ON_FILL, true);
        tick.setGravity(Gravity.CENTER);
        tick.setBackground(Ui.box(this, Ui.TEAL, 0, 12));
        promise.addView(tick, new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        TextView words = Ui.label(this, "Every alarm starts off. Nothing rings until you switch it on.", 14, Ui.INK, false);
        words.setPadding(Ui.dp(this, 12), 0, 0, 0);
        promise.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(promise, Ui.wide(this, 18));

        LinearLayout foot = new LinearLayout(this);
        foot.setOrientation(LinearLayout.VERTICAL);
        foot.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 14));
        go = Ui.cta(this, "Choose a style", v -> next());
        go.setEnabled(false);
        go.setAlpha(0.45f);
        foot.addView(go, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(foot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Insets.pad(root);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Ui.nightNow(this);
        Ui.mode(!Ui.fluid);
    }

    private void addCard(LinearLayout col, final int mode, int icon, String name, String line, String[] points) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16));
        card.setBackground(Ui.box(this, Ui.SURFACE, Ui.EDGE, Ui.cardRadius()));
        card.setClickable(true);
        card.setOnClickListener(v -> pick(mode));
        card.setContentDescription(name + ". " + line);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Glyph g = new Glyph(this, icon, Ui.TEAL_DARK);
        g.setBackground(Ui.box(this, Ui.TONAL, 0, 14));
        g.setPadding(Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9));
        head.addView(g, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 8), 0);
        names.addView(Ui.label(this, name, 20, Ui.INK, true));
        names.addView(Ui.label(this, line, 14, Ui.MUTED, false), Ui.wide(this, 2));
        head.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView mark = Ui.label(this, "", 14, Ui.ON_FILL, true);
        mark.setGravity(Gravity.CENTER);
        head.addView(mark, new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26)));
        card.addView(head);
        for (String p : points) {   // a dash and the words, as two views, so the words are what gets translated
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(Ui.dp(this, 58), 0, 0, 0);
            TextView dash = Ui.label(this, "\u2013", 14, Ui.MUTED, false);
            row.addView(dash, new LinearLayout.LayoutParams(Ui.dp(this, 16), ViewGroup.LayoutParams.WRAP_CONTENT));
            row.addView(Ui.label(this, p, 14, Ui.INK, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(row, Ui.wide(this, 8));
        }
        col.addView(card, Ui.wide(this, 16));
        cards[mode == AppMode.SIMPLE ? 0 : 1] = card;
        marks[mode == AppMode.SIMPLE ? 0 : 1] = mark;
        paint(mode == AppMode.SIMPLE ? 0 : 1, false);
    }

    /** One card: a ring when it is not the choice, a filled tick when it is. */
    private void paint(int i, boolean on) {
        if (cards[i] == null) return;
        cards[i].setBackground(Ui.box(this, on ? Ui.ACCENT_SOFT : Ui.SURFACE, on ? Ui.TEAL : Ui.EDGE, Ui.cardRadius()));
        marks[i].setText(on ? "\u2713" : "");
        marks[i].setBackground(on ? Ui.box(this, Ui.TEAL, 0, 13) : Ui.box(this, 0x00000000, Ui.MUTED, 13));
    }

    private void pick(int mode) {
        picked = mode;
        paint(0, mode == AppMode.SIMPLE);
        paint(1, mode == AppMode.ROUTINE);
        go.setEnabled(true);
        go.setAlpha(1f);
        go.setText(Lang.tr(mode == AppMode.SIMPLE ? "Continue with Simple" : "Continue with Routine"));
    }

    private void next() {
        if (picked < 0) return;
        try {
            Modes.set(this, picked);
            if (picked == AppMode.SIMPLE) {
                startActivity(new Intent(this, CalmGalleryActivity.class).putExtra(CalmGalleryActivity.EXTRA_SETUP, true));
            } else {
                startActivity(new Intent(this, SetupActivity.class));
            }
            finish();
        } catch (RuntimeException e) {
            CrashLog.note(this, "choose style", e);
        }
    }
}
