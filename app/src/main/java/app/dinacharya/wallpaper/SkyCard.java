package app.dinacharya.wallpaper;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * "Sun and weather" in the settings: whether the wallpapers follow the sky, the approximate location the weather needs (with why, before
 * Android asks), the line of weather on the home screen, and where the weather comes from. The same part stands on the Appearance page and,
 * in Minimalist only, on a page of its own.
 */
final class SkyCard {
    static final int REQ_LOCATION = 83;
    private static final String K_ASKED = "sky_asked";

    private final MainActivity a;
    private final LinearLayout box;
    private Runnable look = () -> { };

    SkyCard(MainActivity a, LinearLayout box) {
        this.a = a;
        this.box = box;
        fill();
    }

    /** What the part says about the weather: 0 no place yet, 1 a place, 2 the weather. */
    private int stage() {
        SkyNow s = SkyStore.now(a, System.currentTimeMillis());
        return !SkyStore.placed(a) ? 0 : s != null && s.known ? 2 : 1;
    }

    /** While the place and the forecast are on their way, looks every two seconds whether there is more to say, for a minute and a half. */
    private void watch(int was, int left) {
        box.removeCallbacks(look);
        look = () -> {
            if (a.isFinishing() || !SkyStore.on(a) || !SkyStore.allowed(a)) return;
            if (stage() != was) {
                a.previewChanged();
                fill();
            } else if (left > 0) watch(was, left - 1);
        };
        box.postDelayed(look, 2000);
    }

    /** Builds the part again: a permission was given or taken back, or a forecast has come. */
    void fill() {
        box.removeCallbacks(look);
        box.removeAllViews();
        final boolean on = SkyStore.on(a);
        box.addView(Ui.toggle(a, "Follow the sun and weather", on, (b, v) -> {
            Store.prefs(a).edit().putBoolean(SkyStore.K_ON, v).apply();
            if (!v) SkyStore.forget(a);   // the place is not kept for a wallpaper that does not follow the sky
            else SkyStore.onScreen(a);
            a.previewChanged();
            box.post(this::fill);
        }), Ui.wide(a, 0));
        note("Your wallpaper goes from sunrise to sunset and night, with the clouds and rain outside.", 2);
        if (!on) return;
        if (!SkyStore.allowed(a)) {
            note("For the weather, Dinacharya needs your approximate location. It is rounded to about 11 km before it leaves your phone, used only to get the weather, and not kept on our server. Without it, sunrise and sunset are estimated and no weather is shown.", 12);
            button("Use my approximate location", this::ask);
        } else {
            boolean off = SkyStore.phoneOff(a);
            SkyNow s = SkyStore.now(a, System.currentTimeMillis());
            if (stage() < 2) watch(stage(), 45);
            if (off && !SkyStore.placed(a)) {
                note("Location is switched off on your phone, so there is no weather yet.", 12);
                button("Open location settings", () -> open(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
            } else if (s != null && s.known) {
                TextView now = Ui.label(a, Lang.tr("Now") + ": " + Lang.tr(SkyNow.WORDS[s.weather]) + " "
                        + SkyNow.degrees(s.temp, java.util.Locale.getDefault().getCountry(), Store.zone().getId()), 14, Ui.INK, false);
                box.addView(now, Ui.wide(a, 12));
            } else if (!SkyStore.placed(a)) note("Looking for your approximate location. This can take a minute.", 12);
            else note("The weather has not been fetched yet. It needs the internet.", 12);
            box.addView(Ui.toggle(a, "Show the weather on the home screen", SkyStore.words(a), (b, v) -> {
                Store.prefs(a).edit().putBoolean(SkyStore.K_WORDS, v).apply();
                a.previewChanged();
            }), Ui.wide(a, 8));
        }
        TextView credit = Ui.label(a, "Weather data: MET Norway, CC BY 4.0, simplified", 12, Ui.TEAL_DARK, false);
        credit.setMinHeight(a.dp(48));
        credit.setGravity(android.view.Gravity.CENTER_VERTICAL);
        credit.setOnClickListener(v -> open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://creativecommons.org/licenses/by/4.0/"))));
        box.addView(credit, Ui.wide(a, 4));
    }

    private void note(String words, int above) {
        box.addView(Ui.label(a, words, 13, Ui.MUTED, false), Ui.wide(a, above));
    }

    private void button(String words, Runnable go) {
        View b = Ui.button(a, words, true, v -> go.run());
        box.addView(b, Ui.wide(a, 10));
    }

    private void ask() {
        boolean asked = Store.prefs(a).getBoolean(K_ASKED, false);
        // turned down for good: Android does not ask again, so the switch is in the phone's own settings of the app
        if (asked && !a.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", a.getPackageName(), null)));
            return;
        }
        Store.prefs(a).edit().putBoolean(K_ASKED, true).apply();
        a.requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
    }

    private void open(Intent i) {
        try {
            a.startActivity(i);
        } catch (RuntimeException e) {
            CrashLog.note(a, "sky settings", e);
        }
    }
}
