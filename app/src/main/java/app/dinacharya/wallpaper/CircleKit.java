package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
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

    private static int type(CircleClient.Person p) {
        return p.tint >= 0 ? TURN[p.tint % TURN.length] : p.me ? Looks.STUDY : TURN[Math.floorMod(p.id.hashCode(), TURN.length)];
    }

    /** The colour of a person's round mark, always the same for the same person, and of the letter on it. */
    static int ground(CircleClient.Person p) {
        return p.me && p.tint < 0 ? Ui.BTN : Looks.ground(Ui.look, Ui.night, type(p));
    }

    static int letter(CircleClient.Person p) {
        return p.me && p.tint < 0 ? Ui.BTN_INK : Looks.words(Ui.look, Ui.night, type(p));
    }

    /** "You", or the name; with the member ID after it where somebody else here has the same name. */
    static String name(CircleClient.Person p) {
        return p.me ? Lang.tr("You") : p.tag.isEmpty() ? p.name : p.name + "  " + CircleClient.spaced(p.tag);
    }

    /** The same where there is little room: the first half of the ID is enough to tell two people apart. */
    static String brief(CircleClient.Person p) {
        return p.me ? Lang.tr("You") : p.tag.isEmpty() ? p.name : p.name + " " + p.tag.substring(0, 3);
    }

    /** For a column that would cut the ID off: "K. 7K4" where two people are called Kabir. */
    static String narrow(CircleClient.Person p) {
        return p.me || p.tag.isEmpty() ? brief(p) : CircleClient.initial(p.name) + ". " + p.tag.substring(0, 3);
    }

    /** Makes the ID behind a name small and quiet. */
    static void quietTag(TextView t, CircleClient.Person p) {
        String all = t.getText().toString(), id = CircleClient.spaced(p.tag);
        if (p.me || id.isEmpty() || !all.endsWith(id)) return;
        android.text.SpannableString s = new android.text.SpannableString(all);
        int from = all.length() - id.length();
        s.setSpan(new android.text.style.RelativeSizeSpan(0.8f), from, all.length(), 0);
        s.setSpan(new android.text.style.ForegroundColorSpan(Ui.MUTED), from, all.length(), 0);
        t.setText(s);
    }

    /** The round mark of a person: the symbol or the first letter of the name, always in the same colour for the same person. */
    static View mark(Activity a, CircleClient.Person p) {
        if (ProfileStore.glyph(p.face) >= 0) {
            Glyph g = new Glyph(a, ProfileStore.glyph(p.face), letter(p));
            int in = Ui.dp(a, 9);
            g.setPadding(in, in, in, in);
            g.setBackground(Ui.box(a, ground(p), 0, 22));
            g.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 44), Ui.dp(a, 44)));
            g.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            return g;
        }
        TextView t = Ui.label(a, CircleClient.initial(p.name), 16, letter(p), true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.box(a, ground(p), 0, 22));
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

    /** A sheet that asks for one line of text. It stays open while the line is empty, and says so. */
    static void type(Activity a, String title, String line, String hint, String now, int most, boolean code, String yes, Consumer<String> then) {
        ask(a, title, line, hint, now, most, code, yes, s -> {
            then.accept(s);
            return null;
        });
    }

    /** The same with a check: what {@code then} returns is shown under the field, and the sheet stays; null closes it. */
    static android.app.AlertDialog ask(Activity a, String title, String line, String hint, String now, int most, boolean code, String yes, java.util.function.Function<String, String> then) {
        EditText e = field(a, hint, now, most, code);
        LinearLayout box = sheet(a);
        if (line != null) box.addView(Ui.label(a, line, 15, Ui.MUTED, false), Ui.wide(a, 0));
        box.addView(e, Ui.wide(a, line == null ? 4 : 12));
        TextView wrong = wrong(a, box);
        android.app.AlertDialog d = new DBuilder(a).setTitle(title).setView(box).setNegativeButton("Cancel", null).setPositiveButton(yes, null).show();
        stay(d, wrong, () -> {
            String s = e.getText().toString().trim();
            return s.isEmpty() ? "Type something first." : then.apply(s);
        });
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        e.setOnEditorActionListener((v, act, ev) -> {
            boolean enter = ev != null && ev.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER;   // some keyboards send the key itself
            if (act != android.view.inputmethod.EditorInfo.IME_ACTION_DONE && !enter) return false;
            if (enter && ev.getAction() != android.view.KeyEvent.ACTION_DOWN) return true;
            d.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
            return true;
        });
        e.setSelection(e.length());
        keyboard(e);
        return d;
    }

    /** The place under the fields of a sheet that says what is missing. */
    static TextView wrong(Activity a, LinearLayout sheet) {
        TextView t = Ui.label(a, "", 14, Ui.RED, false);
        t.setVisibility(View.GONE);
        t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        sheet.addView(t, Ui.wide(a, 8));
        android.text.TextWatcher typing = new android.text.TextWatcher() {   // it goes as soon as something is typed
            @Override
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {
            }

            @Override
            public void onTextChanged(CharSequence s, int x, int y, int z) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                t.setVisibility(View.GONE);
            }
        };
        for (int i = 0; i < sheet.getChildCount(); i++) if (sheet.getChildAt(i) instanceof EditText) ((EditText) sheet.getChildAt(i)).addTextChangedListener(typing);
        return t;
    }

    /** The main button closes the sheet only when nothing is wrong, so that nobody has to type anything twice. */
    static void stay(android.app.AlertDialog d, TextView wrong, java.util.function.Supplier<String> act) {
        View b = d.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
        if (b != null) b.setOnClickListener(v -> {
            String s = act.get();
            if (s == null) {
                d.dismiss();
                return;
            }
            wrong.setText(s);
            wrong.setVisibility(View.VISIBLE);
        });
    }

    static void keyboard(EditText e) {
        e.requestFocus();
        e.postDelayed(() -> {
            if (e.isAttachedToWindow()) ((android.view.inputmethod.InputMethodManager) e.getContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).showSoftInput(e, 0);
        }, 320);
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
        e.setTextSize(16);
        e.setTypeface(Ui.words(false));
        e.setMinHeight(Ui.dp(a, 54));
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(most)});
        e.setInputType(InputType.TYPE_CLASS_TEXT | (code ? InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS : InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
        android.graphics.drawable.StateListDrawable s = new android.graphics.drawable.StateListDrawable();   // the accent shows where one types
        s.addState(new int[]{android.R.attr.state_focused}, outlined(a, Ui.SURFACE, picked(), 2, chipR() + 2));
        s.addState(new int[]{}, outlined(a, Ui.SURFACE, edge(), 1, chipR() + 2));
        e.setBackground(s);
        e.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 8));
        return e;
    }

    static void sure(Activity a, String title, String line, String yes, Runnable then) {
        new DBuilder(a).setTitle(title).setMessage(line).setPositiveButton(yes, (d, w) -> then.run()).setNegativeButton("Cancel", null).show();
    }

    /** The same for what takes something away: its button is red. */
    static void sureRed(Activity a, String title, String line, String yes, Runnable then) {
        red(a, new DBuilder(a).setTitle(title).setMessage(line).setPositiveButton(yes, (d, w) -> then.run()).setNegativeButton("Cancel", null).show());
    }

    static void red(Activity a, android.app.AlertDialog d) {
        android.widget.Button b = d.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
        if (b == null) return;
        b.setBackground(Ui.pressable(a, Ui.RED, 0, 25, Ui.RIPPLE));
        b.setTextColor(android.graphics.Color.luminance(Ui.RED) > 0.3f ? 0xFF2B0B06 : 0xFFFFFFFF);
    }

    /** What went wrong, and the way to Pro when that would help. */
    static void failed(Activity a, CircleClient.Answer r) {
        if (r.pro) {
            new DBuilder(a).setTitle("Part of Pro")
                    .setMessage("Without Pro you can be in one group, and a group you make holds 10 people. With Pro you can be in 10 groups, and a group you make holds 150.")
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

    // ------------------------------------------------------------------ the parts of the circle screens

    /** The colours that subjects go through, in the tones of the theme. */
    private static final int[] SUBJECTS = {Looks.STUDY, Looks.EXERCISE, Looks.OWN, Looks.MEAL, Looks.AFFAIRS, Looks.NIGHT};

    static int subject(StudyData d, String name) {
        int i = 0;
        for (String n : d.names()) {
            if (n.equalsIgnoreCase(name)) return SUBJECTS[i % SUBJECTS.length];
            i++;
        }
        return Looks.REST;
    }

    static int ground(int type) {
        return Looks.ground(Ui.look, Ui.night, type);
    }

    static int ink(int type) {
        return Looks.words(Ui.look, Ui.night, type);
    }

    static int strong(int type) {
        return Looks.strong(Ui.look, Ui.night, type);
    }

    /** The empty part of a ring or a bar in the colour of {@code type}: told from the full part in every theme. */
    static int trace(int type) {
        return DaySky.mix(CircleDraw.base(), strong(type), Ui.night ? 0.26f : 0.2f);
    }

    // ---- the measures every part keeps to: three sizes of button, one chip, one accent

    /** The corners of a chip, a field and the thumb of a switch between views: those of the theme. */
    static float chipR() {
        return Kit.sunrise() ? 20 : 12;
    }

    /** The accent where it can be read on {@code ground}, and else the plain ink. */
    static int accentOn(int ground) {
        double a = android.graphics.Color.luminance(solid(Ui.TEAL_DARK)), b = android.graphics.Color.luminance(solid(ground));
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05) >= 4.5 ? Ui.TEAL_DARK : Ui.INK;
    }

    private static int solid(int c) {
        int k = c >>> 24;
        return k == 255 ? c : DaySky.mix(CircleDraw.base(), 0xFF000000 | c, k / 255f);
    }

    /** The quiet ground of an icon: one tint of the accent for all of them, so that the words of a list are read first. */
    static int calm() {
        return DaySky.mix(solid(Ui.SURFACE), solid(Ui.TONAL), Ui.night ? 0.62f : 0.6f);
    }

    /** The words on a tonal button and on a chip that is on: the accent, or the plain ink in the themes whose accent is for small marks only. */
    static int tonalInk() {
        return Kit.sunrise() ? Ui.INK : accentOn(Ui.TONAL);
    }

    /** The line round what is picked. */
    private static int picked() {
        return Kit.sunrise() ? Ui.TEAL : Ui.TEAL_DARK;
    }

    /** A field to search in: a quiet round ground, and the accent round it while one types. */
    static void finder(EditText e) {
        Context c = e.getContext();
        android.graphics.drawable.StateListDrawable s = new android.graphics.drawable.StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, outlined(c, calm(), picked(), 2, 27));
        s.addState(new int[]{}, Ui.box(c, calm(), 0, 27));
        e.setBackground(s);
    }

    /** The line round a chip or a field that is not picked. */
    static int edge() {
        return DaySky.mix(CircleDraw.base(), Ui.MUTED, Ui.night ? 0.42f : 0.36f);
    }

    static GradientDrawable outlined(Context c, int fill, int stroke, float strokeDp, float r) {
        GradientDrawable g = Ui.box(c, fill, 0, r);
        if (stroke != 0) g.setStroke(Math.max(1, Ui.dp(c, strokeDp)), stroke);
        return g;
    }

    /** {@code g} with a ripple, {@code up} dp less high than the room that can be touched. */
    private static android.graphics.drawable.Drawable touch(Context c, GradientDrawable g, float r, float up) {
        int in = Ui.dp(c, up);
        return new android.graphics.drawable.InsetDrawable(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Ui.RIPPLE), g, Ui.box(c, 0xFFFFFFFF, 0, r)), 0, in, 0, in);
    }

    /** The large button of a page or a card, 52dp high: filled for the one main answer, tonal for the other. */
    static View answer(Context c, boolean main, int glyph, String label, View.OnClickListener click) {
        LinearLayout b = Kit.line(c);
        int ink = main ? Ui.BTN_INK : tonalInk();
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(Ui.dp(c, 52));
        b.setPadding(Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 4));
        b.setBackground(Ui.pressable(c, main ? Ui.BTN : Ui.TONAL, 0, 26, main ? DaySky.alpha(Ui.BTN_INK, 0.24f) : Ui.RIPPLE));
        b.setClickable(true);
        b.setFocusable(true);
        b.setContentDescription(Lang.tr(label));
        b.setOnClickListener(click);
        Ui.springy(b);
        if (glyph >= 0) b.addView(new Glyph(c, glyph, ink), new LinearLayout.LayoutParams(Ui.dp(c, 18), Ui.dp(c, 18)));
        TextView t = Ui.label(c, label, 15, ink, true);
        t.setMaxLines(2);
        t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);   // two lines of about the same length
        t.setGravity(Gravity.CENTER);
        b.addView(t, Kit.start(c, -2, -2, glyph >= 0 ? 8 : 0));
        return b;
    }

    /** The place of the main button at the foot of a page: a line shows where the page goes on under it, and only while it does. */
    static void dock(Kit.Frame f) {
        final View line = new View(f.root.getContext());
        line.setBackgroundColor(Ui.LINE);
        line.setVisibility(View.INVISIBLE);
        f.root.addView(line, f.root.indexOfChild(f.foot), new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(f.root.getContext(), 1))));
        final Runnable look = () -> line.setVisibility(f.foot.getVisibility() == View.VISIBLE && f.scroll.canScrollVertically(1) ? View.VISIBLE : View.INVISIBLE);
        f.scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> look.run());
        f.scroll.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> v.post(look));
        f.body.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> v.post(look));
        f.root.setTag(line);
    }

    /** An icon on its quiet ground with soft corners. People are round; things are square. Only a lamp has its own yellow. */
    static View icon(Activity a, int glyph, int type) {
        return icon(a, glyph, type, 40);
    }

    static View icon(Activity a, int glyph, int type, float d) {
        if (type == Looks.REST) return icon(a, glyph, DaySky.mix(CircleDraw.base(), Ui.MUTED, Ui.night ? 0.24f : 0.13f), Ui.MUTED, d);   // over, or empty
        boolean lamp = glyph == Glyph.LAMP && type == Looks.MEAL;
        return icon(a, glyph, lamp ? ground(type) : calm(), lamp ? ink(type) : accentOn(calm()), d);
    }

    /** What stands at the end of a row that opens something: a number or a word, and the arrow after it. */
    static View more(Activity a, View end) {
        LinearLayout r = Kit.line(a);
        r.addView(end, new LinearLayout.LayoutParams(-2, -2));
        View c = Kit.chevron(a);
        ((LinearLayout.LayoutParams) c.getLayoutParams()).setMarginStart(Ui.dp(a, 4));
        r.addView(c);
        return r;
    }

    /** A small round light before a few words: on or off. */
    static View light(Activity a, int color) {
        View v = new View(a);
        v.setBackground(Ui.box(a, color, 0, 4));
        v.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 8), Ui.dp(a, 8)));
        return v;
    }

    /** The badge of a group: its first letter. */
    static View letter(Activity a, String name, float d) {
        TextView t = (TextView) tile(a, name, Looks.STUDY, d);
        t.setBackground(Ui.box(a, calm(), 0, d * 0.3f));
        t.setTextColor(accentOn(calm()));
        return t;
    }

    /** The head of a card about a group: its letter, its name with a line under it, and how things stand (may be null). */
    static LinearLayout group(Activity a, LinearLayout into, String name, View under, View end) {
        LinearLayout r = Kit.line(a);
        r.addView(letter(a, name, 44));
        LinearLayout w = Kit.column(a);
        TextView n = own(a, name, 16, Ui.INK, true);
        n.setMaxLines(2);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        w.addView(n, Ui.wide(a, 0));
        w.addView(under, Ui.wide(a, 2));
        r.addView(w, after(a, 14));
        if (end != null) r.addView(end, Kit.start(a, -2, -2, 10));
        into.addView(r, Ui.wide(a, 0));
        return r;
    }

    static View icon(Activity a, int glyph, int fill, int ink, float d) {
        Glyph g = new Glyph(a, glyph, ink);
        int in = Ui.dp(a, d * 0.25f);
        g.setPadding(in, in, in, in);
        g.setBackground(Ui.box(a, fill, 0, d * 0.3f));
        g.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, d), Ui.dp(a, d)));
        g.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return g;
    }

    /** The first letter of a subject or a group on such a ground. */
    static View tile(Activity a, String name, int type, float d) {
        TextView t = own(a, CircleClient.initial(name), d * 0.42f, ink(type), true);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, d * 0.42f);
        t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setBackground(Ui.box(a, ground(type), 0, d * 0.3f));
        t.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, d), Ui.dp(a, d)));
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return t;
    }

    /** A word in a small coloured shape: a role, or how something stands. {@code text} is in the person's language already. */
    static TextView tag(Activity a, String text, int type) {
        TextView t = own(a, text, 12, ink(type), true);
        t.setSingleLine(true);
        t.setBackground(Ui.box(a, ground(type), 0, 8));
        t.setPadding(Ui.dp(a, 8), Ui.dp(a, 3), Ui.dp(a, 8), Ui.dp(a, 3));
        return t;
    }

    /** The heading of a part of a page, on the page itself, with something at its end (may be null). */
    static void section(Activity a, LinearLayout into, String title, View end, float top) {
        LinearLayout r = Kit.line(a);
        r.setMinimumHeight(Ui.dp(a, end == null ? 28 : 48));
        r.setPaddingRelative(Ui.dp(a, 4), 0, 0, 0);
        TextView t = own(a, Lang.tr(title), 17, Ui.INK, true);
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        r.addView(t, Kit.grow());
        if (end != null) r.addView(end);
        into.addView(r, Ui.wide(a, top));
    }

    /** A card that holds nothing but rows. */
    static LinearLayout list(Activity a, LinearLayout into, float top) {
        LinearLayout c = card(a, into, top);
        c.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4));
        return c;
    }

    /** A row that does something. {@code title} and {@code sub} are in the person's language already. */
    static LinearLayout tap(Activity a, LinearLayout into, View mark, String title, String sub, View end, Runnable then) {
        LinearLayout r = item(a, into, mark, title, sub, end);
        r.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
        r.setOnClickListener(v -> then.run());
        return r;
    }

    static LinearLayout tap(Activity a, LinearLayout into, int glyph, int type, String title, String sub, Runnable then) {
        return tap(a, into, icon(a, glyph, type), Lang.tr(title), sub == null ? null : Lang.tr(sub), Kit.chevron(a), then);
    }

    /** An action that takes something away: in red, last on its page. */
    static LinearLayout danger(Activity a, LinearLayout into, int glyph, String title, String sub, Runnable then) {
        LinearLayout r = tap(a, into, icon(a, glyph, DaySky.alpha(Ui.RED, 0.14f), Ui.RED, 40), Lang.tr(title), sub == null ? null : Lang.tr(sub), null, then);
        ((TextView) ((LinearLayout) r.getChildAt(1)).getChildAt(0)).setTextColor(Ui.RED);
        return r;
    }

    /** What a page shows while it has nothing: a picture, what it is for, and one line. */
    static LinearLayout empty(Activity a, LinearLayout into, int glyph, int type, String title, String line, float top) {
        LinearLayout c = card(a, into, top);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(Ui.dp(a, 24), Ui.dp(a, 32), Ui.dp(a, 24), Ui.dp(a, 28));
        c.addView(icon(a, glyph, type, 64));
        TextView t = Ui.label(a, title, 19, Ui.INK, true), u = Ui.label(a, line, 15, Ui.MUTED, false);
        t.setGravity(Gravity.CENTER);
        u.setGravity(Gravity.CENTER);
        c.addView(t, Ui.wide(a, 18));
        c.addView(u, Ui.wide(a, 6));
        return c;
    }

    /** Views one after the other, going on in the next line when there is no more room. */
    static LinearLayout flow(Activity a, java.util.List<? extends View> all, float side) {
        LinearLayout col = Kit.column(a), row = null;
        float dp = a.getResources().getDisplayMetrics().density, room = a.getResources().getDisplayMetrics().widthPixels / dp - side, used = 0;
        for (View v : all) {
            v.measure(0, 0);
            float w = v.getMeasuredWidth() / dp;
            if (row == null || used + 8 + w > room) {
                row = Kit.line(a);
                col.addView(row, Ui.wide(a, col.getChildCount() == 0 ? 0 : 4));
                used = -8;
            }
            row.addView(v, Kit.start(a, -2, -2, used < 0 ? 0 : 8));
            used += 8 + w;
        }
        return col;
    }

    /** A number with what it is under it. {@code big} is in the person's language already. */
    static void number(Activity a, LinearLayout into, String big, String small) {
        LinearLayout w = Kit.column(a);
        TextView t = Ui.display(a, "", 24, Ui.INK);
        asTyped(t);
        t.setText(big);
        t.setSingleLine(true);
        t.setAutoSizeTextTypeUniformWithConfiguration(14, 24, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        w.addView(t, new LinearLayout.LayoutParams(-1, Ui.dp(a, 34)));
        w.addView(quiet(a, Lang.tr(small)), Ui.wide(a, 0));
        into.addView(w, Kit.grow());
    }

    /** A heading of a card with something at its end (may be null). */
    static LinearLayout head(Activity a, String title, View end) {
        LinearLayout r = Kit.line(a);
        TextView t = Ui.label(a, title, 16, Ui.INK, true);
        asTyped(t);
        t.setText(Lang.tr(title));
        r.addView(t, Kit.grow());
        if (end != null) r.addView(end, Kit.start(a, -2, -2, 12));
        return r;
    }

    static TextView quiet(Activity a, String text) {
        return own(a, text, 13, Ui.MUTED, false);
    }

    static LinearLayout card(Activity a, LinearLayout into, float top) {
        LinearLayout c = Kit.card(a);
        into.addView(c, Ui.wide(a, top));
        return c;
    }

    /** A line under a card or a page. */
    static void foot(Activity a, LinearLayout into, String text) {
        TextView t = Ui.label(a, text, 13, Ui.MUTED, false);
        t.setPaddingRelative(Ui.dp(a, 16), 0, Ui.dp(a, 16), 0);
        into.addView(t, Ui.wide(a, 4));
    }

    /** The small tonal answer at the end of a row: 36dp high to see, 48 to touch. */
    static TextView small(Activity a, String label, View.OnClickListener click) {
        return small(a, label, false, click);
    }

    static TextView small(Activity a, String label, boolean main, View.OnClickListener click) {
        TextView t = Ui.label(a, label, 14, main ? Ui.BTN_INK : tonalInk(), true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Ui.dp(a, 48));
        t.setMinWidth(Ui.dp(a, 64));
        t.setMaxWidth(Ui.dp(a, 190));
        t.setBackground(touch(a, Ui.box(a, main ? Ui.BTN : Ui.TONAL, 0, 18), 18, 6));
        t.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 8));   // after the ground, which has a padding of its own
        t.setOnClickListener(click);
        Ui.springy(t);
        return t;
    }

    /** One line of a list: a mark (may be null), words with a line under them, and something at the end (may be null). {@code title} and {@code sub} are in the person's language already. */
    static LinearLayout item(Activity a, LinearLayout into, View mark, String title, String sub, View end) {
        if (into.getChildCount() > 0 && Boolean.TRUE.equals(into.getChildAt(into.getChildCount() - 1).getTag())) {
            LinearLayout.LayoutParams line = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(a, 1)));
            line.setMarginStart(Ui.dp(a, mark == null ? 0 : mark instanceof Kit.Dot ? 42 : 54));   // under the words, not under the picture
            into.addView(Ui.rule(a), line);
        }
        LinearLayout r = Kit.line(a);
        r.setTag(Boolean.TRUE);
        r.setMinimumHeight(Ui.dp(a, 64));
        r.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        if (mark != null) r.addView(mark);
        LinearLayout w = Kit.column(a);
        w.addView(own(a, title, 16, Ui.INK, false), Ui.wide(a, 0));
        if (sub != null && !sub.isEmpty()) w.addView(own(a, sub, 13, Ui.MUTED, false), Ui.wide(a, 1));
        r.addView(w, after(a, mark == null ? 0 : mark instanceof CircleDraw.Face ? 6 : 14));
        if (end != null) {
            android.view.ViewGroup.LayoutParams own = end.getLayoutParams();   // an icon has a size of its own
            r.addView(end, own == null ? Kit.start(a, -2, -2, 12) : Kit.start(a, own.width, own.height, 4));
        }
        into.addView(r, Ui.wide(a, 0));
        return r;
    }

    /** A face at the start of a row; its ring reaches a little out of the column. */
    static View face(Activity a, CircleClient.Person p, float d) {
        CircleDraw.Face f = new CircleDraw.Face(a, p, d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginStart(Ui.dp(a, -6));
        f.setLayoutParams(lp);
        return f;
    }

    static View face(Activity a, String id, String name, float d) {
        CircleClient.Person p = new CircleClient.Person();
        p.id = id;
        p.name = name;
        return face(a, CircleClient.look(p), d);
    }

    /** A face over a name and a line: one place in a grid. */
    static View cell(Activity a, CircleClient.Person p, String line, View.OnClickListener click) {
        LinearLayout t = Kit.column(a);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
        t.addView(new CircleDraw.Face(a, p, 48), new LinearLayout.LayoutParams(-2, -2));
        TextView n = own(a, brief(p), 13, Ui.INK, true);
        TextView s = own(a, line, 12, "study".equals(p.live) ? Ui.TEAL_DARK : "break".equals(p.live) ? Ui.AMBER : Ui.MUTED, false);
        for (TextView v : new TextView[]{n, s}) {
            v.setSingleLine(true);
            v.setEllipsize(android.text.TextUtils.TruncateAt.END);
            v.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        }
        if (p.me) {   // "Next at 1:50 PM" needs two lines in a narrow place
            s.setSingleLine(false);
            s.setMaxLines(2);
        }
        t.addView(n, Ui.wide(a, 2));
        t.addView(s, Ui.wide(a, 0));
        t.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 16, Ui.RIPPLE));
        t.setContentDescription(name(p) + ", " + line);
        t.setOnClickListener(click);
        return t;
    }

    /** Views in rows of {@code across}, all of one width. */
    static void grid(Activity a, LinearLayout into, java.util.List<View> cells, int across, float gap) {
        LinearLayout row = null;
        for (int i = 0; i < cells.size(); i++) {
            if (i % across == 0) {
                row = new LinearLayout(a);
                row.setBaselineAligned(false);
                into.addView(row, Ui.wide(a, i == 0 ? 8 : gap));
            }
            row.addView(cells.get(i), new LinearLayout.LayoutParams(0, -2, 1f));
        }
        for (int i = cells.size() % across; i > 0 && i < across; i++) row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
    }

    /** Chips in one line that can be pushed along; {@code at} is the one that is on (-1: none). */
    static View pills(Activity a, String[] names, int at, java.util.function.IntConsumer pick) {
        android.widget.HorizontalScrollView s = new android.widget.HorizontalScrollView(a);
        s.setHorizontalScrollBarEnabled(false);
        s.setClipToPadding(false);
        LinearLayout r = Kit.line(a);
        for (int i = 0; i < names.length; i++) {
            final int k = i;
            r.addView(pill(a, names[i], i == at, v -> pick.accept(k)), Kit.start(a, -2, -2, i == 0 ? 0 : 8));
        }
        s.addView(r);
        return s;
    }

    static TextView pill(Activity a, String name, boolean on, View.OnClickListener click) {
        return typed(a, Lang.tr(name), on, click);
    }

    /** A chip whose words are in the person's language already, or were typed by a person. */
    static TextView typed(Activity a, String name, boolean on, View.OnClickListener click) {
        TextView t = own(a, name, 14, Ui.INK, true);
        t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Ui.dp(a, 48));
        chip(t, on);
        t.setOnClickListener(click);
        return t;
    }

    /** The look of a chip, 40dp high to see and 48 to touch: filled in the accent when it is on, with a fine line when it is not. */
    static void chip(TextView t, boolean on) {
        Context c = t.getContext();
        t.setBackground(touch(c, outlined(c, on ? Ui.TONAL : Ui.SURFACE, on ? picked() : edge(), 1, chipR()), chipR(), 4));
        t.setPadding(Ui.dp(c, 14), Ui.dp(c, 6), Ui.dp(c, 14), Ui.dp(c, 6));   // after the ground, which has a padding of its own
        t.setTextColor(on ? tonalInk() : Ui.INK);
        t.setSelected(on);
    }

    /** A chip that adds something: a plus before its words. {@code name} is in the person's language already. */
    static TextView adder(Activity a, String name, View.OnClickListener click) {
        TextView t = typed(a, name, false, click);
        int ink = accentOn(CircleDraw.base());
        t.setTextColor(ink);
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(Glyph.drawable(a, Glyph.PLUS, ink, Ui.dp(a, 16)), null, null, null);
        t.setCompoundDrawablePadding(Ui.dp(a, 6));
        t.setPaddingRelative(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 14), Ui.dp(a, 6));
        return t;
    }

    /** Chips that go on in the next line when there is no more room. */
    static View wrapped(Activity a, String[] names, java.util.function.IntPredicate on, java.util.function.IntConsumer pick) {
        return wrappedTyped(a, Lang.tr(names), on, pick);
    }

    /** The same for {@code names} that are not to be translated (again). */
    static View wrappedTyped(Activity a, String[] names, java.util.function.IntPredicate on, java.util.function.IntConsumer pick) {
        LinearLayout col = Kit.column(a), row = null;
        float room = a.getResources().getDisplayMetrics().widthPixels / a.getResources().getDisplayMetrics().density - 74, used = 0;
        for (int i = 0; i < names.length; i++) {
            final int k = i;
            TextView t = typed(a, names[i], on.test(i), v -> pick.accept(k));
            t.measure(0, 0);
            float w = t.getMeasuredWidth() / a.getResources().getDisplayMetrics().density;
            if (row == null || used + 8 + w > room) {
                row = Kit.line(a);
                col.addView(row, Ui.wide(a, col.getChildCount() == 0 ? 0 : 4));
                used = -8;
            }
            row.addView(t, Kit.start(a, -2, -2, used < 0 ? 0 : 8));
            used += 8 + w;
        }
        return col;
    }

    /** Two ways to look at the same thing. */
    static View two(Activity a, String left, String right, int at, java.util.function.IntConsumer pick) {
        return twoTyped(a, Lang.tr(left), Lang.tr(right), at, pick);
    }

    /** The same for words that are in the person's language already. */
    static View twoTyped(Activity a, String left, String right, int at, java.util.function.IntConsumer pick) {
        return HallKit.segments(a, new String[]{left, right}, at, pick);
    }

    /** One of a few answers, with what it means. */
    static void choice(Activity a, LinearLayout into, String title, String sub, boolean on, Runnable then) {
        Kit.Dot d = new Kit.Dot(a);
        d.set(on);
        LinearLayout r = item(a, into, d, Lang.tr(title), Lang.tr(sub), null);
        ((LinearLayout.LayoutParams) r.getChildAt(1).getLayoutParams()).setMarginStart(Ui.dp(a, 14));
        r.setSelected(on);
        r.setBackground(Ui.pressable(a, 0x00FFFFFF, 0, 12, Ui.RIPPLE));
        r.setOnClickListener(v -> then.run());
    }

    static void toggle(Activity a, LinearLayout into, String title, String sub, boolean on, Consumer<Boolean> then) {
        android.widget.Switch s = Ui.toggle(a, "", on, (v, now) -> then.accept(now));
        s.setContentDescription(Lang.tr(title));
        item(a, into, null, Lang.tr(title), Lang.tr(sub), s);
    }

    /** Two large answers beside each other; one under the other when the words are long or large. */
    static void pair(Activity a, LinearLayout into, View one, View two, float top) {
        LinearLayout r = Kit.line(a);
        r.addView(one, new LinearLayout.LayoutParams(0, -1, 1f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
        lp.setMarginStart(Ui.dp(a, 10));
        r.addView(two, lp);
        into.addView(r, Ui.wide(a, top));
    }

    /** A larger field for a few lines. */
    static EditText lines(Activity a, String hint, int most, int lines) {
        EditText e = field(a, hint, "", most, false);
        e.setSingleLine(false);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setMinLines(lines);
        e.setMaxLines(lines + 4);
        e.setTextSize(16);
        e.setGravity(Gravity.TOP | Gravity.START);
        e.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        return e;
    }

    /** "2:30 PM" for a minute of the day. */
    static String clock(android.content.Context c, int minute) {
        int m = Math.floorMod(minute, 1440);
        return java.time.LocalTime.of(m / 60, m % 60).format(java.time.format.DateTimeFormatter.ofPattern(android.text.format.DateFormat.is24HourFormat(c) ? "H:mm" : "h:mm a", Lang.locale())).replace(" am", " AM").replace(" pm", " PM");   // in small letters the "m" reads like minutes when a sentence is translated
    }

    static String date(String day, String pattern) {
        try {
            return java.time.LocalDate.parse(day).format(java.time.format.DateTimeFormatter.ofPattern(pattern, Lang.locale()));
        } catch (RuntimeException e) {
            return day;
        }
    }

    /** "Today", "Tomorrow" or the date. */
    static String due(android.content.Context c, String day) {
        String today = CircleStore.today(c);
        if (day.equals(today)) return Lang.tr("due tonight");
        try {
            if (java.time.LocalDate.parse(today).plusDays(1).toString().equals(day)) return Lang.tr("due tomorrow");
        } catch (RuntimeException e) {
            // shown as it is
        }
        return Lang.tr("due") + " " + date(day, "d MMMM");
    }

    /** The first letters of the days from Monday on. */
    static String[] days() {
        String[] out = new String[7];
        for (int i = 0; i < 7; i++) out[i] = java.time.DayOfWeek.of(i + 1).getDisplayName(java.time.format.TextStyle.NARROW_STANDALONE, Lang.locale());
        return out;
    }

    /** Monday is 0. */
    static int weekday(android.content.Context c) {
        try {
            return java.time.LocalDate.parse(CircleStore.today(c)).getDayOfWeek().getValue() - 1;
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
