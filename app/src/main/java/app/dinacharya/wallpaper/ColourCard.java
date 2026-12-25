package app.dinacharya.wallpaper;

import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The eight colours of Clean and Twilight as circles with their names, two rows of four, for the settings. A colour that needs Pro has the small pill. */
final class ColourCard {
    private static final int IN_ROW = 4;

    private final MainActivity a;
    private final LinearLayout box;
    private final Runnable changed;

    /** {@code changed} is called when another colour was chosen, before anything is drawn again. */
    ColourCard(MainActivity a, LinearLayout box, Runnable changed) {
        this.a = a;
        this.box = box;
        this.changed = changed;
        fill();
    }

    private void fill() {
        box.removeAllViews();
        final int design = LookStore.design(a), now = LookStore.colour(a, design);
        LinearLayout row = null;
        for (int i = 0; i < Looks.COLOURS; i++) {
            if (i % IN_ROW == 0) {
                row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                box.addView(row, Ui.wide(a, i == 0 ? 0 : 6));
            }
            row.addView(cell(design, i, i == now), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        TextView note = Ui.label(a, a.simpleMode() ? "Colours the buttons and the tabs of the app."
                : "Colours the buttons, the tabs and the slot you are in, in the app and on the home screen of your theme.", 13, Ui.MUTED, false);
        box.addView(note, Ui.wide(a, 10));
    }

    private View cell(final int design, final int colour, boolean on) {
        final boolean open = LookStore.colourAllowed(a, design, colour);
        LinearLayout cell = new LinearLayout(a);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(0, a.dp(8), 0, a.dp(8));
        cell.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
        final int paint = Looks.colour(colour, Ui.night);
        FrameLayout disc = new FrameLayout(a);
        GradientDrawable ring = new GradientDrawable(), core = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(0x00FFFFFF);
        ring.setStroke(a.dp(2), on ? paint : 0x00FFFFFF);
        core.setShape(GradientDrawable.OVAL);
        core.setColor(paint);
        LayerDrawable both = new LayerDrawable(new android.graphics.drawable.Drawable[]{ring, core});
        final int in = a.dp(5);
        both.setLayerInset(1, in, in, in, in);
        disc.setBackground(both);
        if (on) disc.addView(new Glyph(a, Glyph.CHECK, Ui.night ? 0xFF14181F : 0xFFFFFFFF), new FrameLayout.LayoutParams(a.dp(22), a.dp(22), Gravity.CENTER));
        cell.addView(disc, new LinearLayout.LayoutParams(a.dp(48), a.dp(48)));
        TextView name = Ui.label(a, Looks.COLOUR_NAMES[colour], 13, on ? Ui.INK : Ui.MUTED, on);
        name.setGravity(Gravity.CENTER);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        cell.addView(name, Ui.wide(a, 4));
        View pill = Ui.proPill(a);
        pill.setVisibility(open ? View.INVISIBLE : View.VISIBLE);   // it keeps its place, so the rows are as high whatever is open
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pl.topMargin = a.dp(2);
        if (!allOpen(design)) cell.addView(pill, pl);
        cell.setClickable(true);
        cell.setFocusable(true);
        cell.setSelected(on);
        cell.setContentDescription(Lang.tr(Looks.COLOUR_NAMES[colour]) + (on ? ", " + Lang.tr("selected") : open ? "" : ", Pro"));
        cell.setOnClickListener(v -> pick(design, colour));
        return cell;
    }

    private boolean allOpen(int design) {
        for (int i = 0; i < Looks.COLOURS; i++) if (!LookStore.colourAllowed(a, design, i)) return false;
        return true;
    }

    private void pick(final int design, final int colour) {
        if (colour == LookStore.colour(a, design)) return;
        if (!LookStore.colourAllowed(a, design, colour)) {
            ProPrompt.show(a, DayPass.THEME_COLOURS, "This colour", Ui.dialogTheme(), () -> {
                if (!a.isFinishing() && LookStore.colourAllowed(a, design, colour)) use(design, colour);
            });
            return;
        }
        use(design, colour);
    }

    private void use(int design, int colour) {
        try {
            LookStore.chooseColour(a, design, colour);
            changed.run();
        } catch (RuntimeException e) {
            CrashLog.note(a, "theme colour", e);
        }
    }
}
