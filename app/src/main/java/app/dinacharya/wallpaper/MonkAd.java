package app.dinacharya.wallpaper;

import android.app.Activity;
import android.content.Context;
import android.os.SystemClock;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

/**
 * The one short ad of the free version after a run of Monk mode or a long study session. It stands between two pages, "Well done" and the
 * result, after the person has tapped "See my result": never by itself, never on the way to the home screen, and never when no ad is ready
 * (nobody waits for one). Pro has none.
 */
final class MonkAd {
    /** Google lets a loaded ad be shown for an hour; a little less is safe. */
    private static final long FRESH_MS = 50L * 60000L;
    private static InterstitialAd ad;
    private static long loadedAt;
    private static boolean loading;

    private MonkAd() {
    }

    private static String unit(Context c) {
        return c.getString(R.string.admob_interstitial_id);
    }

    /**
     * Gets the ad ready while the last minutes run. Does nothing with Pro, without consent, or when one is ready. False when Google's library
     * had to be started first (the phone had closed the app meanwhile): then it is worth asking again in a moment.
     */
    static boolean warm(final Activity a) {
        try {
            if (loading || !Ads.wanted(a) || unit(a).isEmpty() || ready(a)) return true;
            if (!Ads.get().ready()) {
                Ads.get().resume(a);
                return false;
            }
            loading = true;
            InterstitialAd.load(a.getApplicationContext(), unit(a), new AdRequest.Builder().build(), new InterstitialAdLoadCallback() {
                @Override
                public void onAdLoaded(InterstitialAd it) {
                    loading = false;
                    ad = it;
                    loadedAt = SystemClock.elapsedRealtime();
                }

                @Override
                public void onAdFailedToLoad(LoadAdError e) {
                    loading = false;
                    Ads.get().noteVideo("after Monk mode or study: code " + e.getCode() + ": " + e.getMessage());
                }
            });
        } catch (RuntimeException e) {
            loading = false;
            CrashLog.note(a, "monk ad load", e);
        }
        return true;
    }

    /** Whether the study session that just ended is followed by the page with the ad. Not in a strict slot: its lock would close what an ad opens. */
    static boolean afterStudy(Activity a, int minutes) {
        try {
            if (!Ads.wanted(a) || !AdLayers.afterStudy(minutes, last(a), System.currentTimeMillis()) || Strict.now(a)) return false;
            warm(a);
            return loading || ready(a);
        } catch (RuntimeException e) {
            CrashLog.note(a, "study ad", e);
            return false;
        }
    }

    /** When a full-screen ad was shown last, 0 for never. */
    private static long last(Context c) {
        return c.getSharedPreferences("ads", Context.MODE_PRIVATE).getLong("full_at", 0);
    }

    static boolean ready(Context c) {
        return ad != null && Ads.wanted(c) && SystemClock.elapsedRealtime() - loadedAt < FRESH_MS;
    }

    /** Shows the ad, then runs {@code then}: also when the ad cannot be shown. */
    static void show(Activity a, final Runnable then) {
        final InterstitialAd it = ready(a) ? ad : null;
        ad = null;
        if (it == null) {
            then.run();
            return;
        }
        final boolean[] gone = {false};
        final Runnable on = () -> {
            if (gone[0]) return;
            gone[0] = true;
            then.run();
        };
        try {
            it.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdShowedFullScreenContent() {
                    a.getSharedPreferences("ads", Context.MODE_PRIVATE).edit().putLong("full_at", System.currentTimeMillis()).apply();
                }

                @Override
                public void onAdDismissedFullScreenContent() {
                    on.run();
                }

                @Override
                public void onAdFailedToShowFullScreenContent(AdError e) {
                    on.run();
                }
            });
            it.show(a);
        } catch (RuntimeException e) {
            CrashLog.note(a, "monk ad show", e);
            on.run();
        }
    }
}
