package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.Consumer;

/** The small parts both Circle screens are made of. Names of people and circles are shown as they were typed, never translated. */
final class CircleKit {
    private static final int[] TURN = {Looks.MEAL, Looks.STUDY, Looks.OWN, Looks.EXERCISE, Looks.AFFAIRS, Looks.REST};

    private CircleKit() {
    }

    /** The round mark of a person: the first letter of the name, always in the same colour for the same person. */
    static View mark(Activity a, CircleClient.Person p) {
        int type = p.me ? Looks.STUDY : TURN[Math.floorMod(p.id.hashCode(), TURN.length)];
        TextView t = Ui.label(a, CircleClient.initial(p.name), 16, p.me ? Ui.BTN_INK : Looks.words(Ui.look, Ui.night, type), true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.box(a, p.me ? Ui.BTN : Looks.ground(Ui.look, Ui.night, type), 0, 22));
        t.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 44), Ui.dp(a, 44)));
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Lang.keep(t);
        return t;
    }

    /** Words that hold a name: already in the person's language, and left alone after that. */
    static TextView own(Activity a, String text, float sp, int color, boolean bold) {
        TextView t = Ui.label(a, text, sp, color, bold);
        asTyped(t);
        return t;
    }

    /** For a view that holds a name: never translated, and at the side where the language begins, also when the name is in other letters. */
    static void asTyped(View v) {
        Lang.keep(v);
        v.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
    }

    static View bar(Activity a, int percent) {
        return Kit.progress(a, percent / 100f, Ui.TEAL_DARK, Ui.LINE, 8);
    }

    /** A card with a heading and a line under it. */
    static LinearLayout words(Activity a, String title, String line) {
        LinearLayout c = Kit.card(a);
        c.addView(Ui.label(a, title, 17, Ui.INK, true), Ui.wide(a, 0));
        c.addView(Ui.label(a, line, 15, Ui.MUTED, false), Ui.wide(a, 4));
        return c;
    }

    /** A sheet that asks for one line of text. */
    static void type(Activity a, String title, String line, String hint, String now, int most, boolean code, String yes, Consumer<String> then) {
        EditText e = field(a, hint, now, most, code);
        LinearLayout box = sheet(a);
        if (line != null) box.addView(Ui.label(a, line, 15, Ui.MUTED, false), Ui.wide(a, 0));
        box.addView(e, Ui.wide(a, line == null ? 4 : 12));
        new DBuilder(a).setTitle(title).setView(box).setNegativeButton("Cancel", null)
                .setPositiveButton(yes, (d, w) -> then.accept(e.getText().toString().trim())).show();
    }

    /** What a sheet holds, in line with its title. */
    static LinearLayout sheet(Activity a) {
        LinearLayout box = Kit.column(a);
        box.setPadding(Ui.dp(a, 22), Ui.dp(a, 4), Ui.dp(a, 22), 0);
        return box;
    }

    static EditText field(Activity a, String hint, String now, int most, boolean code) {
        EditText e = new EditText(a);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setText(now);
        e.setTextColor(Ui.INK);
        e.setHintTextColor(Ui.MUTED);
        e.setTextSize(18);
        e.setTypeface(Ui.words(false));
        e.setMinHeight(Ui.dp(a, 56));
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(most)});
        e.setInputType(InputType.TYPE_CLASS_TEXT | (code ? InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS : InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
        e.setBackground(Ui.box(a, 0x00FFFFFF, Ui.MUTED, Kit.sunrise() ? 16 : 6));
        e.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 8));
        return e;
    }

    static void sure(Activity a, String title, String line, String yes, Runnable then) {
        new DBuilder(a).setTitle(title).setMessage(line).setPositiveButton(yes, (d, w) -> then.run()).setNegativeButton("Cancel", null).show();
    }

    /** What went wrong, and the way to Pro when that would help. */
    static void failed(Activity a, CircleClient.Answer r) {
        if (r.pro) {
            new DBuilder(a).setTitle("Part of Pro")
                    .setMessage("Without Pro you can be in one circle, and a circle you make holds 10 people. With Pro you can be in 10 circles, and a circle you make holds 50.")
                    .setPositiveButton("See Pro", (d, w) -> ProPrompt.open(a)).setNegativeButton("Not now", null).show();
        } else {
            Lang.toast(a, r.error, android.widget.Toast.LENGTH_LONG).show();
        }
    }

    static boolean pro(Activity a) {
        return Pro.get(a).open() == DayPass.ALL;
    }

    static void web(Activity a, String page) {
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(CircleStore.SITE + page)));
        } catch (ActivityNotFoundException | SecurityException e) {
            CrashLog.note(a, "circle page", e);
        }
    }

    static LinearLayout.LayoutParams after(Activity a, float startDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(Ui.dp(a, startDp));
        return lp;
    }
}
