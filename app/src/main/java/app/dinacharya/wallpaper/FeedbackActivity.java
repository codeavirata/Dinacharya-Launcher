package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.window.OnBackInvokedDispatcher;

import java.util.ArrayList;
import java.util.List;

/**
 * Feedback to the developer: a few things to tick and a box to write in. It goes by the phone's own email app, so the person sees all that is
 * sent. It has nothing to do with the rating on Google Play and does not lead to it.
 */
public final class FeedbackActivity extends Activity {
    private static final String[] GOOD = {"Home screen", "Routine and alarms", "Disciple and Monk mode", "Study groups", "Reports", "Design"};
    private static final String[] BETTER = {"Easier to understand", "Alarms on time", "Battery use", "More features", "Translation", "Something is broken"};
    private final List<String> good = new ArrayList<>(), better = new ArrayList<>();
    private EditText words;
    private TextView missing;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        Ui.screen(this, Ui.nightNow(this));
        if (b != null) {
            keep(good, b.getStringArrayList("good"));
            keep(better, b.getStringArrayList("better"));
        }
        Kit.Frame f = Kit.frame(this, "Send feedback", this::finish);
        LinearLayout col = f.body;
        col.addView(Ui.label(this, "It goes only to the developer, by email. You see everything before it is sent.", 15, Ui.MUTED, false), Ui.wide(this, 4));
        list(col, "What do you like?", GOOD, good);
        list(col, "What should be better?", BETTER, better);
        LinearLayout say = Kit.card(this);
        say.addView(Ui.label(this, "Your comment", 16, Ui.INK, true), Ui.wide(this, 0));
        words = CircleKit.field(this, "Tell us in your own words", "", 1500, false);
        words.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        words.setSingleLine(false);
        words.setMinLines(4);
        words.setGravity(Gravity.TOP | Gravity.START);
        say.addView(words, Ui.wide(this, 10));
        col.addView(say, Ui.wide(this, 12));
        missing = Ui.label(this, "", 13, Ui.RED, false);
        missing.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        f.foot.setVisibility(View.VISIBLE);
        f.foot.addView(missing, Ui.wide(this, 0));
        f.foot.addView(Kit.answer(this, true, Glyph.SEND, "Send", v -> send()), Ui.wide(this, 4));
        Insets.pad(f.root);
        setContentView(f.root);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::finish);
        }
    }

    private static void keep(List<String> into, List<String> from) {
        if (from != null) into.addAll(from);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putStringArrayList("good", new ArrayList<>(good));
        out.putStringArrayList("better", new ArrayList<>(better));
    }

    private void list(LinearLayout col, String title, String[] names, final List<String> into) {
        LinearLayout card = Kit.card(this);
        card.addView(Ui.label(this, title, 16, Ui.INK, true), Ui.wide(this, 0));
        for (final String n : names) {
            android.widget.CheckBox box = new android.widget.CheckBox(this);
            box.setText(Lang.tr(n));
            box.setTextSize(15);
            box.setTextColor(Ui.INK);
            box.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.TEAL_DARK));
            box.setMinHeight(Ui.dp(this, 48));
            box.setPaddingRelative(Ui.dp(this, 10), 0, 0, 0);
            box.setChecked(into.contains(n));
            box.setOnCheckedChangeListener((v, on) -> {
                into.remove(n);
                if (on) into.add(n);
                missing.setText("");
            });
            card.addView(box, Ui.wide(this, 0));
        }
        col.addView(card, Ui.wide(this, 12));
    }

    private void send() {
        String said = words.getText().toString().trim();
        if (said.isEmpty() && good.isEmpty() && better.isEmpty()) {
            missing.setText(Lang.tr("Tick something or write a comment first."));
            return;
        }
        // the ticks are written in English, so that the developer can read them whatever the language of the app
        StringBuilder sb = new StringBuilder();
        if (!good.isEmpty()) sb.append("I like: ").append(String.join(", ", good)).append("\n");
        if (!better.isEmpty()) sb.append("Should be better: ").append(String.join(", ", better)).append("\n");
        if (!said.isEmpty()) sb.append("\n").append(said).append("\n");
        sb.append("\n---\n").append(SettingsPage.deviceLine(this));
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                .putExtra(Intent.EXTRA_EMAIL, new String[]{SettingsPage.SUPPORT_EMAIL})
                .putExtra(Intent.EXTRA_SUBJECT, "Dinacharya Minimalist Launcher feedback")
                .putExtra(Intent.EXTRA_TEXT, sb.toString());
        try {
            startActivity(i);
            finish();
        } catch (RuntimeException e) {   // no email app: the words are not lost
            CrashLog.note(this, "feedback: no email app", e);
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Dinacharya feedback", SettingsPage.SUPPORT_EMAIL + "\n\n" + sb));
            missing.setText(Lang.tr("No email app on this phone. The address and the message were copied: ") + SettingsPage.SUPPORT_EMAIL);
        }
    }
}
