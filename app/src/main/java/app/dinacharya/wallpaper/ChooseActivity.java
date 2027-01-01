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
 * Both go on to pick a theme; then Simple picks a wallpaper and Routine goes on to the setup as it has always been.
 */
public class ChooseActivity extends LangActivity {
    private int picked = -1;
    private LinearLayout[] cards = new LinearLayout[2];
    private Kit.Dot[] marks = new Kit.Dot[2];
    private Button go;

    @Override
    protected int look() {
        return LOOK_OWN;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        Ui.screen(this, Ui.nightNow(this));

        Kit.Frame f = Kit.frame(this, null, null);
        LinearLayout col = f.body;
        if (Kit.twilight()) col.addView(Kit.pill(this, Glyph.PALETTE, "Your style"), Ui.wrap(this, 4));
        else col.addView(Kit.over(this, "Your style"), Ui.wide(this, 4));
        TextView q = Ui.display(this, "How do you want to use Dinacharya?", Kit.twilight() ? 32 : 28, Ui.INK);
        q.setPaddingRelative(Ui.dp(this, 4), 0, 0, 0);
        col.addView(q, Ui.wide(this, 12));
        TextView lead = Ui.label(this, "Pick one. You can switch any time in Settings, and nothing is deleted when you do.", 15, Ui.INK, false);
        lead.setPaddingRelative(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        col.addView(lead, Ui.wide(this, 8));

        addCard(col, AppMode.ROUTINE, Glyph.ROUTINE, AppMode.title(AppMode.ROUTINE),
                "A clock, your apps and your day",
                new String[]{"Your whole day, live on the home screen", "Alarms that ask what you are doing", "A report on how each day went"});
        addCard(col, AppMode.SIMPLE, Glyph.SUN, AppMode.title(AppMode.SIMPLE),
                "A clock and your apps",
                new String[]{"Calm wallpapers, free", "No schedule, no alarms, no reports", "Your apps as plain names, no icons"});

        f.foot.setVisibility(View.VISIBLE);
        go = Ui.cta(this, "Choose a style", v -> next());
        f.foot.addView(go, Ui.wide(this, 0));
        pick(AppMode.ROUTINE);   // the recommended one is chosen already, so the way on is one tap
        // the same promise for both, said once and in plain sight
        TextView quiet = Ui.label(this, "Every alarm starts off. Nothing rings until you switch it on.", 13, Ui.INK, false);
        quiet.setGravity(Gravity.CENTER);
        f.foot.addView(quiet, Ui.wide(this, 10));
        LinearLayout root = f.root;
        Insets.pad(root);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Ui.mode(Ui.nightNow(this));
    }

    private void addCard(LinearLayout col, final int mode, int icon, String name, String line, String[] points) {
        LinearLayout card = Kit.column(this);
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 18));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> pick(mode));
        card.setContentDescription(Lang.tr(name) + ". " + Lang.tr(line) + (mode == AppMode.ROUTINE ? ". " + Lang.tr("Recommended") : ""));
        boolean simple = mode == AppMode.SIMPLE;
        LinearLayout head = Kit.line(this);
        head.addView(Kit.twilight() ? Kit.orb(this, icon, simple ? (Ui.night ? 0xFFF2BF5B : 0xFF805600) : Ui.TEAL_DARK, Ui.SURFACE, 48) : Kit.badge(this, icon, simple ? 0 : 1));
        LinearLayout names = Kit.column(this);
        names.addView(Ui.display(this, name, 21, Ui.INK), Ui.wide(this, 0));
        names.addView(Ui.label(this, line, 14, DaySky.alpha(Ui.INK, 0.82f), false), Ui.wide(this, 1));
        LinearLayout.LayoutParams nl = Kit.grow();
        nl.setMarginStart(Ui.dp(this, 14));
        nl.setMarginEnd(Ui.dp(this, 8));
        head.addView(names, nl);
        Kit.Dot mark = new Kit.Dot(this);
        head.addView(mark);
        if (!simple) {   // the one most people are here for
            TextView tag = Ui.label(this, "Recommended", 12, Ui.ON_FILL, true);
            tag.setPadding(Ui.dp(this, 10), Ui.dp(this, 3), Ui.dp(this, 10), Ui.dp(this, 3));
            tag.setBackground(Kit.corners(this, Ui.TEAL, 12, 12, 12, 12));
            card.addView(tag, Ui.wrap(this, 0));
        }
        card.addView(head, Ui.wide(this, simple ? 0 : 10));
        for (String p : points) {   // a tick and the words, as two views, so the words are what gets translated
            LinearLayout row = Kit.line(this);
            row.addView(new Glyph(this, Glyph.CHECK, Ui.TEAL_DARK), new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
            LinearLayout.LayoutParams pl = Kit.grow();
            pl.setMarginStart(Ui.dp(this, 14));
            row.addView(Ui.label(this, p, 15, Ui.INK, false), pl);
            card.addView(row, Ui.wide(this, 10));
        }
        col.addView(card, Ui.wide(this, simple ? 12 : 18));
        cards[simple ? 0 : 1] = card;
        marks[simple ? 0 : 1] = mark;
        paint(simple ? 0 : 1, false);
    }

    /** One card: a ring when it is not the choice, a filled tick when it is. */
    private void paint(int i, boolean on) {
        if (cards[i] == null) return;
        cards[i].setBackground(Kit.pickable(this, on));
        cards[i].setSelected(on);
        marks[i].set(on);
    }

    private void pick(int mode) {
        picked = mode;
        paint(0, mode == AppMode.SIMPLE);
        paint(1, mode == AppMode.ROUTINE);
        go.setEnabled(true);
        go.setAlpha(1f);
        go.setText(Lang.tr("Continue"));
    }

    private void next() {
        if (picked < 0) return;
        try {
            Modes.set(this, picked);
            startActivity(new Intent(this, ThemeActivity.class).putExtra(ThemeActivity.EXTRA_SETUP, true));   // then the wallpaper, or the setup
            finish();
        } catch (RuntimeException e) {
            CrashLog.note(this, "choose style", e);
        }
    }
}
