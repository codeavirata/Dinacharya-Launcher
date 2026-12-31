package app.dinacharya.wallpaper;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateFormat;
import android.widget.Toast;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

import java.util.Arrays;
import java.util.List;

/**
 * "Watch two short videos to open this one feature for a day." The person chooses it (nothing plays by itself). Each video watched to the
 * end counts at once and is kept for the rest of the day, so stopping after one never loses it ({@link VideoProgress}); the second opens the
 * one thing that was asked for, for 24 hours ({@link DayPass}), and when the time is up it closes again. One thing is open at a time, and
 * {@link DayPass#WEEK} can be opened in a week. The record is in {@link Pro}.
 *
 * Ad layers: the video is asked for from up to three AdMob ad units in turn, the best paying first ({@link AdLayers}), so each
 * video earns as much as it can and one is still found when the best price is not on offer. One ad is loaded ahead of time while
 * an offer is on screen (and the next one while a video plays), so the person rarely waits.
 *
 * Fair to the person: a reward is given only when the ad has really been shown and the ad network says it was watched to the end
 * (never for a video that did not play), and it is counted at that moment, so a video that cannot be found never costs anything.
 * Someone who owns Pro never sees the offer.
 */
final class VideoPass {
    /** How long one layer may take before the next is asked. */
    private static final long LAYER_TIMEOUT_MS = 10000L;
    /** After every layer failed, ads are not preloaded again for this long. */
    private static final long WARM_PAUSE_MS = 60000L;
    private static final Handler UI = new Handler(Looper.getMainLooper());
    /** A run that has not moved for this long is taken as lost (the screen went away without the ad calling back). */
    private static final long STALE_MS = 6 * 60000L;
    private static Run active;
    private static long activeAt;

    private static AdLayers layers;
    private static RewardedAd cached;
    private static long cachedAt;
    private static boolean warming;
    private static long warmBlockedUntil;

    private VideoPass() {
    }

    /** True when the "watch videos" offer should be shown: ads are on in this build and Pro has not been bought. */
    static boolean offered(Context c) {
        return Ads.wanted(c);
    }

    private static synchronized AdLayers layers(Context c) {
        if (layers == null) {
            layers = new AdLayers(Arrays.asList(c.getString(R.string.admob_rewarded_id), c.getString(R.string.admob_rewarded_id_2),
                    c.getString(R.string.admob_rewarded_id_3)));
        }
        return layers;
    }

    /** What happens when a pass for the items in {@code mask} ends: what was set up with it goes back to the free version. */
    static String endNote(int mask) {
        return PassReset.needsResetMask(mask) ? "What you set up with it goes back to the free version then, unless you get Pro." : "";
    }

    /** What the running passes open and until when ("Strict pauses: open until tomorrow 4:30 PM."), or an empty string. */
    static String line(Context c) {
        try {
            List<PassLedger.Entry> run = Pro.get(c).runningPasses();
            if (run.isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            int all = 0;
            for (PassLedger.Entry e : run) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(openLine(c, e));
                all |= e.mask;
            }
            String end = endNote(all);
            return end.isEmpty() ? sb.toString() : sb + "\n" + end;
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** What the running passes open and until when, without the note on what happens then; empty when none runs. */
    static String openNow(Context c) {
        StringBuilder sb = new StringBuilder();
        try {
            for (PassLedger.Entry e : Pro.get(c).runningPasses()) sb.append(sb.length() == 0 ? "" : "\n").append(openLine(c, e));
        } catch (RuntimeException e) {
            CrashLog.note(c, "open now", e);
        }
        return sb.toString();
    }

    /** Why nothing can be opened with videos right now, in words: something is open already, or the week's number is used up. Empty when it can. */
    static String whyNot(Context c) {
        try {
            String open = openNow(c);
            if (!open.isEmpty()) return open + "\nYou can open one feature at a time.";
            long at = VideoProgress.nextAt(opens(c), System.currentTimeMillis());
            if (at > 0) return "You have opened " + DayPass.WEEK + " features this week. You can open the next one from "
                    + LockRules.untilText(at, System.currentTimeMillis(), Store.zone(), DateFormat.is24HourFormat(c)) + ".";
        } catch (RuntimeException e) {
            CrashLog.note(c, "video why not", e);
        }
        return "";
    }

    private static String opens(Context c) {
        return c.getSharedPreferences("videos", Context.MODE_PRIVATE).getString("opens", "");
    }

    /** "Strict pauses: open until tomorrow 4:30 PM." for one pass. */
    private static String openLine(Context c, PassLedger.Entry e) {
        String what = DayPass.count(e.mask) == 1 ? DayPass.shortName(DayPass.firstItem(e.mask)) : DayPass.maskName(e.mask);
        if (!what.isEmpty()) what = Character.toUpperCase(what.charAt(0)) + what.substring(1);
        return what + ": open until "
                + LockRules.untilText(e.until, System.currentTimeMillis(), Store.zone(), DateFormat.is24HourFormat(c)) + ".";
    }

    private static void say(Context c, String text) {
        Lang.toast(c, text, Toast.LENGTH_LONG).show();
    }

    private static void tell(Activity a, String title, String message) {
        try {
            if (gone(a)) return;
            new DBuilder(a).setTitle(title).setMessage(message).setPositiveButton("OK", null).show();
        } catch (RuntimeException e) {
            CrashLog.note(a, "video message", e);
        }
    }

    private static boolean gone(Activity a) {
        return a.isFinishing() || a.isDestroyed();
    }

    // ------------------------------------------------------------------ the day's count

    private static int shownToday(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences("videos", Context.MODE_PRIVATE);
            return AdLayers.dayKey(System.currentTimeMillis(), Store.zone()).equals(p.getString("day", "")) ? p.getInt("count", 0) : 0;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** The videos watched towards the next pass today (0 or 1). */
    static int counted(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences("videos", Context.MODE_PRIVATE);
            return VideoProgress.counted(p.getString("pday", ""), p.getInt("pcount", 0), AdLayers.dayKey(System.currentTimeMillis(), Store.zone()));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static void keepCount(Context c, int count) {
        try {
            String day = AdLayers.dayKey(System.currentTimeMillis(), Store.zone());
            c.getSharedPreferences("videos", Context.MODE_PRIVATE).edit().putString("pday", day).putInt("pcount", Math.max(0, count)).apply();
        } catch (RuntimeException e) {
            CrashLog.note(c, "video progress", e);
        }
    }

    private static void countShown(Context c) {
        try {
            String day = AdLayers.dayKey(System.currentTimeMillis(), Store.zone());
            SharedPreferences p = c.getSharedPreferences("videos", Context.MODE_PRIVATE);
            int n = day.equals(p.getString("day", "")) ? p.getInt("count", 0) : 0;
            p.edit().putString("day", day).putInt("count", n + 1).apply();
        } catch (RuntimeException e) {
            CrashLog.note(c, "video count", e);
        }
    }

    // ------------------------------------------------------------------ asking for a video, layer by layer

    /** Where an ask for a video ended up. */
    private interface Done {
        void loaded(RewardedAd ad, int layer);

        void failed(String why);
    }

    /** One ask that may be given up on (the person pressed Cancel). */
    private static final class Chain {
        boolean cancelled;
    }

    /** Asks the layers in {@code plan} one after the other, starting at {@code pos}, until one gives a video. */
    private static void load(final Context app, final AdLayers ly, final int[] plan, final int pos, final Chain ch, final String why,
                             final Done done) {
        if (ch.cancelled) return;
        if (pos >= plan.length) {
            done.failed(why.isEmpty() ? "no ad units" : why);
            return;
        }
        final int layer = plan[pos];
        final boolean[] settled = {false};
        final Runnable timeout = () -> {
            if (settled[0]) return;
            settled[0] = true;
            ly.failed(layer, AdLayers.CODE_NETWORK, System.currentTimeMillis());
            Ads.get().noteVideo("layer " + (layer + 1) + " took too long");
            load(app, ly, plan, pos + 1, ch, "layer " + (layer + 1) + " took too long", done);
        };
        UI.postDelayed(timeout, LAYER_TIMEOUT_MS);
        Ads.get().noteVideo("asked layer " + (layer + 1) + " of " + ly.size());
        try {
            RewardedAd.load(app, ly.id(layer), new AdRequest.Builder().build(), new RewardedAdLoadCallback() {
                @Override
                public void onAdFailedToLoad(LoadAdError error) {
                    UI.removeCallbacks(timeout);
                    if (settled[0]) return;   // it took too long and the next layer is already being asked
                    settled[0] = true;
                    ly.failed(layer, error.getCode(), System.currentTimeMillis());
                    String what = "layer " + (layer + 1) + " failed, code " + error.getCode() + ": " + error.getMessage();
                    Ads.get().noteVideo(what);
                    load(app, ly, plan, pos + 1, ch, what, done);
                }

                @Override
                public void onAdLoaded(RewardedAd ad) {
                    UI.removeCallbacks(timeout);
                    ly.loaded(layer);
                    if (settled[0] || ch.cancelled) {   // too late for the ask it was for: keep it for the next one
                        stash(ad);
                        return;
                    }
                    settled[0] = true;
                    Ads.get().noteVideo("layer " + (layer + 1) + " loaded");
                    done.loaded(ad, layer);
                }
            });
        } catch (RuntimeException e) {
            UI.removeCallbacks(timeout);
            if (settled[0]) return;
            settled[0] = true;
            ly.failed(layer, AdLayers.CODE_INTERNAL, System.currentTimeMillis());
            CrashLog.note(app, "rewarded video load", e);
            load(app, ly, plan, pos + 1, ch, "layer " + (layer + 1) + " could not be asked", done);
        }
    }

    private static void stash(RewardedAd ad) {
        long now = System.currentTimeMillis();
        if (cached == null || !AdLayers.fresh(cachedAt, now)) {
            cached = ad;
            cachedAt = now;
        }
    }

    private static RewardedAd takeCached() {
        RewardedAd ad = cached;
        long at = cachedAt;
        cached = null;
        return ad != null && AdLayers.fresh(at, System.currentTimeMillis()) ? ad : null;
    }

    /**
     * Gets one video ready ahead of time, so the next "watch" starts at once. Called while an offer is on screen. Does nothing
     * when videos are not offered, one is ready already, one is being fetched, or a fetch just failed on every layer.
     */
    static void warm(Context context) {
        if (!busy()) preload(context);
    }

    private static void preload(Context context) {
        try {
            final Context app = context.getApplicationContext();
            long now = System.currentTimeMillis();
            if (!offered(app) || !Ads.get().ready() || warming || now < warmBlockedUntil) return;
            if (cached != null && AdLayers.fresh(cachedAt, now)) return;
            if (!AdLayers.underCap(shownToday(app))) return;
            warming = true;
            final AdLayers ly = layers(app);
            load(app, ly, ly.plan(now), 0, new Chain(), "", new Done() {
                @Override
                public void loaded(RewardedAd ad, int layer) {
                    warming = false;
                    stash(ad);
                }

                @Override
                public void failed(String why) {
                    warming = false;
                    warmBlockedUntil = System.currentTimeMillis() + WARM_PAUSE_MS;
                }
            });
        } catch (RuntimeException e) {
            warming = false;
            CrashLog.note(context, "video warm", e);
        }
    }

    // ------------------------------------------------------------------ one run of videos

    /** The videos one choice asks for, and how far it has got. */
    private static final class Run {
        final Activity a;
        /** The one thing the videos open. */
        final int item;
        final int need;
        final Runnable done;
        int earned;
        /** The ad on screen was really shown (the ad network said so); no reward counts before that. */
        boolean shown;
        /** The ad network said this video was watched to the end. */
        boolean rewardThis;
        boolean over;
        /** The last video was watched and the thing was opened. */
        boolean opened;
        Chain chain = new Chain();
        AlertDialog wait;

        Run(Activity a, int item, int need, Runnable done) {
            this.a = a;
            this.item = item;
            this.need = need;
            this.done = done;
        }
    }

    /** True while a run is going on. A run that stopped moving (its screen went away) is let go, so it never blocks the next one. */
    private static boolean busy() {
        Run r = active;
        if (r == null) return false;
        if (r.over || gone(r.a) || System.currentTimeMillis() - activeAt > STALE_MS) {
            active = null;
            return false;
        }
        return true;
    }

    private static void touch() {
        activeAt = System.currentTimeMillis();
    }

    /**
     * Plays the videos still needed for the pass (up to two): each one watched to the end is counted at once, and the last opens
     * {@code item} for a day. {@code opened} (may be null) runs afterwards, on the main thread, when it was opened.
     */
    static void watch(final Activity a, final int item, final Runnable opened) {
        if (!DayPass.byVideo(item)) return;
        final Pro pro = Pro.get(a);
        begin(new Run(a, item, VideoProgress.remaining(counted(a)), opened), pro);
    }

    private static void begin(Run run, Pro pro) {
        final Activity a = run.a;
        try {
            if (pro.owned()) return;
            if (busy()) {
                say(a, "A video is already on its way.");
                return;
            }
            String no = whyNot(a);
            if (!pro.canStartPass() || !no.isEmpty()) {   // nothing is asked of the person and nothing is given
                if (!no.isEmpty()) say(a, no);
                return;
            }
            if (!AdLayers.underCap(shownToday(a))) {
                tell(a, "That is plenty for today", "You have watched a lot of videos today. Try again tomorrow, or get Pro: it opens "
                        + "everything and removes the ads.");
                return;
            }
            if (!Ads.get().ready()) {
                Ads.get().start(a);
                Ads.get().noteVideo("not asked for: ads are not ready yet");
                say(a, "Videos are not ready yet. Check your connection and try again in a moment.");
                return;
            }
            active = run;
            touch();
            next(run);
        } catch (RuntimeException e) {
            active = null;
            CrashLog.note(a, "rewarded video", e);
            say(a, "A video could not be started. Try again in a moment.");
        }
    }

    /** Plays the next video of the run: the one ready ahead of time, or one asked for now. */
    private static void next(final Run run) {
        final Activity a = run.a;
        try {
            touch();
            if (gone(a)) {
                finish(run);
                return;
            }
            RewardedAd ready = takeCached();
            if (ready != null) {
                Ads.get().noteVideo("using the video that was ready");
                present(run, ready);
                return;
            }
            run.shown = false;
            run.rewardThis = false;
            run.chain = new Chain();
            run.wait = new DBuilder(a)
                    .setMessage(run.earned == 0 ? "Getting a short video…" : "Getting the next video…")
                    .setNegativeButton("Cancel", (d, w) -> cancelWait(run))
                    .setOnCancelListener(d -> cancelWait(run))
                    .create();
            run.wait.show();
            final AdLayers ly = layers(a);
            load(a.getApplicationContext(), ly, ly.plan(System.currentTimeMillis()), 0, run.chain, "", new Done() {
                @Override
                public void loaded(RewardedAd ad, int layer) {
                    dismiss(run.wait);
                    if (run.over) {
                        stash(ad);
                        return;
                    }
                    try {
                        present(run, ad);
                    } catch (RuntimeException e) {
                        CrashLog.note(a, "rewarded video show", e);
                        finish(run);
                        say(a, "The video could not be shown. Try again in a little while.");
                    }
                }

                @Override
                public void failed(String why) {
                    dismiss(run.wait);
                    if (run.over) return;
                    Ads.get().noteVideo("failed: " + why);
                    CrashLog.note(a, "rewarded video", new IllegalStateException(why));
                    boolean any = run.earned > 0;
                    finish(run);   // a later video that is missing never costs the earlier ones: they were given when they ended
                    if (!any) tell(a, "No video right now", "There is no video to show at the moment. Try again in a little while. "
                            + "Nothing was used up and nothing was opened.");
                    else say(a, "The next video could not be found. You keep what you already earned.");
                }
            });
        } catch (RuntimeException e) {
            CrashLog.note(a, "rewarded video", e);
            finish(run);
            say(a, "A video could not be started. Try again in a moment.");
        }
    }

    private static void cancelWait(Run run) {
        if (run.over) return;
        run.chain.cancelled = true;
        finish(run);
    }

    private static void present(final Run run, final RewardedAd ad) {
        final Activity a = run.a;
        if (gone(a)) {
            stash(ad);
            finish(run);
            return;
        }
        run.shown = false;
        run.rewardThis = false;
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdShowedFullScreenContent() {
                run.shown = true;
                touch();
                countShown(a);
                // while this one plays, the next is fetched, so "next video" starts at once
                if (run.earned + 1 < run.need) preload(a);
            }

            @Override
            public void onAdDismissedFullScreenContent() {
                touch();
                if (run.over) return;
                if (run.rewardThis) {
                    if (run.earned >= run.need) finish(run);
                    else askNext(run);
                } else if (run.earned > 0) {
                    finish(run);   // closed early, but the earlier videos still count
                } else {
                    finish(run);
                    say(a, "Watch the whole video to open it. Nothing was opened.");
                }
            }

            @Override
            public void onAdFailedToShowFullScreenContent(AdError error) {
                String what = "could not be shown, code " + error.getCode() + ": " + error.getMessage();
                Ads.get().noteVideo(what);
                CrashLog.note(a, "rewarded video", new IllegalStateException(what));
                if (run.over) return;
                boolean any = run.earned > 0;
                finish(run);
                if (!any) tell(a, "No video right now", "The video could not be shown. Try again in a little while. Nothing was opened.");
            }
        });
        ad.show(a, reward -> {
            // Only an ad that was really shown, and only once per video, can earn anything.
            if (!run.shown || run.rewardThis || run.over) {
                Ads.get().noteVideo("reward ignored: shown=" + run.shown + " already=" + run.rewardThis);
                return;
            }
            run.rewardThis = true;
            Ads.get().noteVideo("watched, reward given");
            reward(run);
        });
    }

    /** The video was watched to the end: counts it now, so nothing earned is ever lost; the last opens what was asked for. */
    private static void reward(Run run) {
        final Activity a = run.a;
        try {
            run.earned++;
            int count = VideoProgress.after(counted(a));
            if (VideoProgress.earned(count)) {
                keepCount(a, 0);
                if (Pro.get(a).grantPass(run.item)) {
                    run.opened = true;
                    a.getSharedPreferences("videos", Context.MODE_PRIVATE).edit()
                            .putString("opens", VideoProgress.opened(opens(a), System.currentTimeMillis())).apply();
                }
            } else {
                keepCount(a, count);
            }
        } catch (RuntimeException e) {
            CrashLog.note(a, "video grant", e);
        }
    }

    /** Between two videos: how many are left, and a way to stop (what has been watched today stays counted). */
    private static void askNext(final Run run) {
        final Activity a = run.a;
        try {
            touch();
            if (gone(a)) {
                finish(run);
                return;
            }
            final int watched = VideoProgress.NEED - VideoProgress.remaining(counted(a));
            final int left = VideoProgress.remaining(counted(a));
            String title = "Video " + watched + " of " + VideoProgress.NEED + " watched";
            String message = (left == 1 ? "Watch one more video to open it for a day."
                    : "Watch " + left + " more videos to open it for a day.")
                    + "\n\nOr stop here: the videos you watched today stay counted.";
            new DBuilder(a)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton("Next video", (d, w) -> next(run))
                    .setNegativeButton("Stop here", (d, w) -> finish(run))
                    .setOnCancelListener(d -> finish(run))
                    .show();
        } catch (RuntimeException e) {
            CrashLog.note(a, "video next", e);
            finish(run);
        }
    }

    /** The run is over, whichever way: tells the person what is open now (or how far they are) and lets the screen carry on. */
    private static void finish(Run run) {
        if (run.over) return;
        run.over = true;
        run.chain.cancelled = true;
        if (active == run) active = null;
        dismiss(run.wait);
        final Activity a = run.a;
        if (run.earned <= 0) return;
        try {
            Pro pro = Pro.get(a);
            if (run.opened) {
                String open = line(a);
                if (open.isEmpty()) {
                    if (!pro.owned()) say(a, "It could not be opened. Please try again.");
                    return;
                }
                say(a, "Thank you for watching.\n" + open);
                if (run.done != null) run.done.run();
                return;
            }
            int left = VideoProgress.remaining(counted(a));
            say(a, VideoProgress.progressText(VideoProgress.NEED - left) + ". "
                    + (left == 1 ? "One more opens it for a day." : left + " more open it for a day."));
        } catch (RuntimeException e) {
            CrashLog.note(a, "video finish", e);
        }
    }

    private static void dismiss(AlertDialog d) {
        try {
            if (d != null && d.isShowing()) d.dismiss();
        } catch (RuntimeException ignored) {
            // the screen is already gone
        }
    }
}
