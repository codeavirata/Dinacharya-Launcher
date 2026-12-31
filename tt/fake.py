# test builds only: the native card drawn from made-up words, to see its layout where Google has no test ad to give
import re
B='app/src/main/java/app/dinacharya/wallpaper/'
s=open(B+'NativeAdCard.java').read()
s=s.replace('static NativeAdView of(Activity a, NativeAd ad, int width)','static NativeAdView of(Activity a, FakeAd ad, int width)').replace('        v.setNativeAd(ad);\n','').replace('media.setMediaContent(ad.getMediaContent());','media.setBackgroundColor(0xFF7FA7C9);').replace('import com.google.android.gms.ads.nativead.NativeAd;\n','')
assert 'setNativeAd' not in s; open(B+'NativeAdCard.java','w').write(s)
open(B+'FakeAd.java','w').write('''package app.dinacharya.wallpaper;
final class FakeAd {
    static int n; final int k = n++;
    static final class Pic { android.graphics.drawable.Drawable getDrawable() { return new android.graphics.drawable.ColorDrawable(0xFFE07A3F); } }
    static final class Media { float getAspectRatio() { return 1.91f; } }
    Pic getIcon() { return k % 2 == 0 ? new Pic() : null; }
    Media getMediaContent() { return new Media(); }
    String getHeadline() { return k % 2 == 0 ? "Sample notebook for students" : "A longer sample headline that needs two lines on the card"; }
    String getAdvertiser() { return k % 2 == 0 ? "Sample Paper Company" : null; }
    String getStore() { return k % 2 == 0 ? null : "Google Play"; }
    String getBody() { return "Sample text of an ad: ruled pages, a hard cover and a ribbon, sent to your home."; }
    String getCallToAction() { return "Learn more"; }
}
''')
s=open(B+'AdSlot.java').read()
s=s.replace('View card = NativeAdCard.of(a, ad, getWidth());','View card = null;')
a='                        else askBanner();\n'; assert s.count(a)==1
s=s.replace(a,'                        else { clear(); put(NativeAdCard.of(a, new FakeAd(), getWidth()), false); banner = null; loadedAt = 1; loading = false; setMinimumHeight(0); }\n')
s=s.replace('if (loading || (loadedAt > 0 && (banner != null || nativeAd != null))','if (loading || loadedAt > 0')
open(B+'AdSlot.java','w').write(s)
