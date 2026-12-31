package app.dinacharya.wallpaper;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdOptions;

/**
 * A place on a page for one ad of the free version. It takes no room until it is about to come into view; only then is an ad asked for, so
 * nearly every ad that is fetched is also seen. While the ad is on its way a little room is kept, so what the person is reading does not
 * jump, and when there is none the place closes again without a word. An ad that is out of sight, or on a page that is not shown, is paused.
 *
 * In the flow of a page ({@link #FLOW}) it is a native ad in the style of the app where the page has a unit for one ({@link NativeAdCard}),
 * otherwise, or when there is none to show, a banner as wide as the page whose height Google picks. At the foot of a screen
 * ({@link #FOOT}) it is a low banner that stays. There is never a button of the app right beside it: the way to remove the ads is a line of
 * its own at the end of the page ({@link #removeAds}). When someone buys Pro it frees the ad and closes.
 */
final class AdSlot extends LinearLayout {
    static final int FLOW = 0, FOOT = 1;
    /** The least time between two asks for the same place (Google's advice for people who go back and forth between pages). */
    private static final long GAP_MS = 60000L;
    /** After a miss the next ask waits a minute, then two, up to this many. */
    private static final int MAX_WAIT = 5;
    /** A native ad does not change by itself: one that was here this long is replaced when the person comes back to the page. */
    private static final long RENEW_MS = 2 * 60000L;
    /** Room kept while an ad in the flow of a page is on its way. */
    private static final float ROOM_DP = 100f;

    private final Activity a;
    private final int kind, bannerRes, nativeRes;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ViewTreeObserver.OnScrollChangedListener scrolled = this::look;
    private final Runnable check = this::look;
    private AdView banner;
    private NativeAd nativeAd;
    private boolean loading, held, resting;
    private long loadedAt, notBefore;
    private int tries;
    /** Changes with every release, so an answer to an ask from before is dropped. */
    private int turn;

    /**
     * @param bannerRes the string resource with this page's banner unit, so AdMob reports each page on its own; the one of Home stands in while
     *                  it is empty
     * @param nativeRes the string resource with this page's native unit, or 0; empty means none
     */
    AdSlot(Activity host, int kind, int bannerRes, int nativeRes) {
        super(host);
        this.a = host;
        this.kind = kind;
        this.bannerRes = bannerRes;
        this.nativeRes = nativeRes;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setVisibility(GONE);
    }

    /** "Remove ads with Pro", a line for the end of a page, away from the ad. It is there only while ads are. */
    static View removeAds(Activity a, Runnable openPro) {
        TextView t = Kit.link(a, "Remove ads with Pro", v -> openPro.run());
        t.setVisibility(Ads.wanted(a) ? VISIBLE : GONE);
        return t;
    }

    /** Brings the place in line with whether ads are wanted and possible right now. Asks for nothing by itself until it comes near the view. */
    void refresh() {
        if (held || !Ads.wanted(a) || !Ads.get().ready()) {
            release();
            return;
        }
        if (getVisibility() != VISIBLE) setVisibility(VISIBLE);
        soon(700);   // the cards above it are often filled in a moment later: look where it ends up
    }

    /** No ad here for as long as {@code on}: while study time runs, say. */
    void hold(boolean on) {
        held = on;
        refresh();
    }

    private void soon(long ms) {
        ui.removeCallbacks(check);
        ui.postDelayed(check, ms);
    }

    private String unit(int res) {
        return res == 0 ? "" : a.getString(res).trim();
    }

    // ------------------------------------------------------------------ is it seen

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnScrollChangedListener(scrolled);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnScrollChangedListener(scrolled);
        super.onDetachedFromWindow();
    }

    @Override
    public void onVisibilityAggregated(boolean shown) {
        super.onVisibilityAggregated(shown);
        if (ui == null) return;   // called while the view is being made
        if (!shown) {
            rest(true);
            return;
        }
        if (nativeAd != null && SystemClock.elapsedRealtime() - loadedAt > RENEW_MS) loadedAt = 0;   // a new one next time it is near
        soon(500);
    }

    /** True while the place is on the screen or, with {@code screens} 1, at most one screen away from it. */
    private boolean near(float screens) {
        if (!isAttachedToWindow() || !isShown() || getWidth() <= 0) return false;
        int[] at = new int[2];
        getLocationOnScreen(at);
        int h = getResources().getDisplayMetrics().heightPixels;
        return at[0] > -getWidth() && at[0] < getWidth() && at[1] < h * (1 + screens) && at[1] + getHeight() > -h * screens;
    }

    /** Pauses or wakes a banner, so it asks for a new ad only while it is seen. */
    private void rest(boolean on) {
        if (resting == on) return;
        resting = on;
        if (banner == null) return;
        if (on) banner.pause();
        else banner.resume();
    }

    /** The page was scrolled, shown or filled: asks for an ad when the place has come near, and pauses the one that went away. */
    private void look() {
        try {
            if (getVisibility() != VISIBLE) return;
            rest(!near(0));
            if (loading || (loadedAt > 0 && (banner != null || nativeAd != null)) || !near(0.6f)) return;
            long now = SystemClock.elapsedRealtime();
            if (now < notBefore) {
                soon(notBefore - now + 100);
                return;
            }
            if (held || !Ads.wanted(a) || !Ads.get().ready()) return;
            ask();
        } catch (RuntimeException e) {
            CrashLog.note(a, "ad place", e);
        }
    }

    // ------------------------------------------------------------------ asking

    private void ask() {
        loading = true;
        notBefore = SystemClock.elapsedRealtime() + GAP_MS;
        if (banner == null && nativeAd == null) setMinimumHeight(Ui.dp(a, kind == FLOW ? ROOM_DP : 50));
        if (kind == FLOW && !unit(nativeRes).isEmpty()) askNative();
        else askBanner();
    }

    private void askNative() {
        final int mine = turn;
        Ads.get().noteBanner("native asked for");
        new AdLoader.Builder(a, unit(nativeRes))
                .forNativeAd(ad -> {
                    if (mine != turn || a.isDestroyed()) {
                        ad.destroy();
                        return;
                    }
                    try {
                        NativeAd old = nativeAd;
                        View card = NativeAdCard.of(a, ad, getWidth());
                        clear();
                        put(card, false);
                        nativeAd = ad;
                        if (old != null) old.destroy();
                        done("native loaded");
                    } catch (RuntimeException e) {
                        CrashLog.note(a, "native ad", e);
                        ad.destroy();
                        failed("native could not be shown");
                    }
                })
                .withAdListener(new AdListener() {
                    @Override
                    public void onAdFailedToLoad(LoadAdError error) {
                        if (mine != turn) return;
                        Ads.get().noteBanner("native failed, code " + error.getCode() + ": " + error.getMessage());
                        if (nativeAd != null) done("native kept");   // the one that is there stays
                        else askBanner();
                    }
                })
                .withNativeAdOptions(new NativeAdOptions.Builder().setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                        .setMediaAspectRatio(NativeAdOptions.NATIVE_MEDIA_ASPECT_RATIO_LANDSCAPE).build())
                .build().loadAd(new AdRequest.Builder().build());
    }

    private void askBanner() {
        final int mine = turn;
        final AdView v = new AdView(a);
        String id = unit(bannerRes);
        v.setAdUnitId(id.isEmpty() ? a.getString(R.string.admob_banner_id) : id);
        v.setAdSize(size());
        v.setAdListener(new AdListener() {
            @Override
            public void onAdLoaded() {
                if (mine != turn) return;
                done("loaded");
                if (getChildCount() > 1) getChildAt(0).setVisibility(VISIBLE);
            }

            @Override
            public void onAdFailedToLoad(LoadAdError error) {
                String what = "failed, code " + error.getCode() + ": " + error.getMessage();
                Ads.get().noteBanner(what);
                if (mine != turn || loadedAt > 0) return;   // a later one that is missing leaves the ad that is there
                failed(what);
            }
        });
        clear();
        banner = v;
        resting = false;
        put(v, true);
        Ads.get().noteBanner("asked for");
        v.loadAd(new AdRequest.Builder().build());
    }

    /** As wide as the place; in the flow of a page the height is up to Google, within less than half the screen. */
    @SuppressWarnings("deprecation")
    private AdSize size() {
        float d = getResources().getDisplayMetrics().density;
        int w = Math.max(280, (int) (getWidth() / d));
        int tall = (int) (getResources().getDisplayMetrics().heightPixels / d);
        return kind == FLOW ? AdSize.getInlineAdaptiveBannerAdSize(w, Math.max(100, Math.min(300, tall * 2 / 5)))
                : AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(a, w);
    }

    /** Puts the ad in, with room around it, and for a banner the word "Ad" above it (a native ad carries its own). */
    private void put(View ad, boolean label) {
        if (kind == FLOW) setPadding(0, Ui.dp(a, 28), 0, Ui.dp(a, 12));
        if (label && kind == FLOW) {
            TextView t = Ui.label(a, "Ad", 12, Ui.MUTED, false);
            t.setGravity(Gravity.CENTER);
            t.setVisibility(INVISIBLE);
            LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(a, 6);
            addView(t, lp);
        }
        FrameLayout box = new FrameLayout(a);
        box.addView(ad, new FrameLayout.LayoutParams(label ? ViewGroup.LayoutParams.WRAP_CONTENT : ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        addView(box, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void done(String what) {
        loading = false;
        tries = 0;
        loadedAt = SystemClock.elapsedRealtime();
        setMinimumHeight(0);
        Ads.get().noteBanner(what);
        rest(!near(0));
    }

    /** Nothing to show: the place closes, and is tried again a while later if it is still near the view. */
    private void failed(String what) {
        CrashLog.note(a, "ad place", new IllegalStateException(what));
        loading = false;
        tries = Math.min(MAX_WAIT, tries + 1);
        clear();
        setMinimumHeight(0);
        notBefore = SystemClock.elapsedRealtime() + GAP_MS * tries;
        soon(GAP_MS * tries + 200);
    }

    /** Takes out what is shown (a native ad is freed by whoever replaces it). */
    private void clear() {
        if (banner != null) {
            banner.destroy();
            banner = null;
        }
        removeAllViews();
        setPadding(0, 0, 0, 0);
        loadedAt = 0;
    }

    /** Takes the ad away and frees it. */
    void release() {
        try {
            turn++;
            ui.removeCallbacksAndMessages(null);
            clear();
            if (nativeAd != null) {
                nativeAd.destroy();
                nativeAd = null;
            }
            loading = false;
            resting = false;
            setMinimumHeight(0);
            setVisibility(GONE);
        } catch (RuntimeException e) {
            CrashLog.note(a, "ad release", e);
        }
    }
}
