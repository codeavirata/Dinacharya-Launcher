package app.dinacharya.wallpaper;

import android.app.Activity;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.gms.ads.nativead.MediaView;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdView;

/**
 * A native ad as a card in the colours of the app, always with the word "Ad" on it and an outline that no card of the app has, so nobody
 * takes it for a part of the app. The taps belong to Google's library: nothing here listens for them.
 */
final class NativeAdCard {
    private NativeAdCard() {
    }

    /** @param width how wide the card will be, in pixels */
    static NativeAdView of(Activity a, NativeAd ad, int width) {
        NativeAdView v = new NativeAdView(a);
        LinearLayout c = Kit.column(a);
        int side = Ui.dp(a, 16);
        c.setPadding(side, Ui.dp(a, 14), side, Ui.dp(a, 16));
        c.setBackground(Ui.box(a, Ui.SURFACE, Ui.LINE, Kit.cardR()));
        v.addView(c, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // who it is from: the picture, the headline, and "Ad" with the name of the advertiser
        LinearLayout head = Kit.line(a);
        if (ad.getIcon() != null && ad.getIcon().getDrawable() != null) {
            ImageView icon = new ImageView(a);
            icon.setImageDrawable(ad.getIcon().getDrawable());
            icon.setBackground(Ui.box(a, Ui.SURFACE, 0, 10));
            icon.setClipToOutline(true);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Ui.dp(a, 44), Ui.dp(a, 44));
            ip.setMarginEnd(Ui.dp(a, 12));
            head.addView(icon, ip);
            v.setIconView(icon);
        }
        LinearLayout words = Kit.column(a);
        TextView title = CircleKit.own(a, ad.getHeadline() == null ? "" : ad.getHeadline(), 16, Ui.INK, true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(title, Ui.wide(a, 0));
        v.setHeadlineView(title);
        LinearLayout by = Kit.line(a);
        TextView mark = Ui.label(a, "Ad", 12, Ui.INK, true);
        mark.setPadding(Ui.dp(a, 7), Ui.dp(a, 1), Ui.dp(a, 7), Ui.dp(a, 1));
        mark.setMinHeight(Ui.dp(a, 18));
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(Ui.box(a, Ui.TONAL, 0, 6));
        by.addView(mark);
        String from = ad.getAdvertiser() != null ? ad.getAdvertiser() : ad.getStore();
        if (from != null && !from.isEmpty()) {
            TextView t = CircleKit.own(a, from, 13, Ui.MUTED, false);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams fp = Kit.grow();
            fp.setMarginStart(Ui.dp(a, 8));
            by.addView(t, fp);
            if (ad.getAdvertiser() != null) v.setAdvertiserView(t);
            else v.setStoreView(t);
        }
        words.addView(by, Ui.wide(a, 4));
        LinearLayout.LayoutParams wp = Kit.grow();
        wp.setMarginEnd(Ui.dp(a, 24));   // the corner belongs to the AdChoices mark
        head.addView(words, wp);
        c.addView(head, Ui.wide(a, 0));

        if (ad.getMediaContent() != null) {
            MediaView media = new MediaView(a);
            float ratio = ad.getMediaContent().getAspectRatio();
            int w = Math.max(1, width - 2 * side);
            int h = Math.round(w / (ratio > 0.2f ? ratio : 1.91f));
            h = Math.max(Ui.dp(a, 120), Math.min(Ui.dp(a, 190), h));   // Google plays no video in less than 120
            media.setImageScaleType(ImageView.ScaleType.FIT_CENTER);
            c.addView(media, Ui.lp(a, ViewGroup.LayoutParams.MATCH_PARENT, h, 12));
            v.setMediaView(media);
            media.setMediaContent(ad.getMediaContent());
        }
        if (ad.getBody() != null && !ad.getBody().isEmpty()) {
            TextView t = CircleKit.own(a, ad.getBody(), 14, Ui.MUTED, false);
            t.setMaxLines(3);
            t.setEllipsize(TextUtils.TruncateAt.END);
            c.addView(t, Ui.wide(a, 10));
            v.setBodyView(t);
        }
        if (ad.getCallToAction() != null && !ad.getCallToAction().isEmpty()) {
            TextView t = CircleKit.own(a, ad.getCallToAction(), 15, Ui.INK, true);
            t.setGravity(Gravity.CENTER);
            t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            t.setMinHeight(Ui.dp(a, 48));
            t.setBackground(Ui.box(a, Ui.TONAL, 0, 24));
            c.addView(t, Ui.wide(a, 14));
            v.setCallToActionView(t);
        }
        v.setNativeAd(ad);
        return v;
    }
}
