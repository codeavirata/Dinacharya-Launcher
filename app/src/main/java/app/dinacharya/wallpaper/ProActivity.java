package app.dinacharya.wallpaper;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Dinacharya Pro: what is free, what Pro adds, the two plans (monthly, or lifetime) with the prices Google Play shows, and the
 * subscribe, buy, manage and restore buttons. Every
 * "See Pro" button in the app opens this one screen, on top of whatever the person was doing, so Back returns to it.
 */
public class ProActivity extends LangActivity {
    private final Pro.Listener listener = this::render;
    private LinearLayout body, foot;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        Kit.Frame f = Kit.frame(this, "Dinacharya Pro", this::finish);
        body = f.body;
        foot = f.foot;
        foot.setVisibility(View.VISIBLE);
        Insets.pad(f.root);
        setContentView(f.root);
        render();
        if (b == null) Telemetry.log(this, TelemetryRules.PRO_PAGE);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Pro.get(this).addListener(listener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Pro.get(this).start();   // refreshes the price and what this account owns
        render();
    }

    @Override
    protected void onStop() {
        Pro.get(this).removeListener(listener);
        super.onStop();
    }

    private void render() {
        if (body == null) return;
        try {
            body.removeAllViews();
            final Pro p = Pro.get(this);
            boolean owned = p.owned();
            boolean life = p.lifetimeOwned();
            boolean month = p.monthlyOwned();
            foot.removeAllViews();
            body.addView(promise(owned), Ui.wide(this, 4));
            fluidTrial(p, owned);

            if (month && !life) {
                body.addView(small("Your monthly plan is active. It renews every month until you cancel it in Google Play.", Ui.MUTED),
                        Ui.wide(this, 6));
                body.addView(Ui.button(this, "Manage subscription", false, v -> p.manageSubscription(this)), Ui.wide(this, 12));
            }

            if (!owned || (month && !life)) {
                addPlans(p, owned, month);
                if (!owned && p.monthlyPrice().isEmpty() && p.price().isEmpty()) {
                    TextView note = Ui.label(this, "The price comes from Google Play. It shows here once Play answers, and Pro can only be "
                            + "bought in a copy of the app that was installed from Google Play.", 12, Ui.MUTED, false);
                    note.setLineSpacing(Ui.dp(this, 2), 1f);
                    body.addView(note, Ui.wide(this, 6));
                }
            } else if (p.debugPro()) {
                body.addView(Ui.label(this, "Switched on for testing on this phone.", 14, Ui.TEAL_DARK, true), Ui.wide(this, 10));
            }

            LinearLayout links = Kit.line(this);
            links.addView(Kit.link(this, "Compare Free and Pro", v -> startActivity(new android.content.Intent(this, CompareActivity.class))), Kit.grow());
            links.addView(Kit.link(this, "Restore my purchase", v -> p.restore()), Kit.grow());
            foot.addView(links, Ui.wide(this, 4));
            body.addView(small("Tied to your Google Play account, so it comes back on a new phone. Refunds follow Google Play's rules. "
                    + "If Pro ever ends (a refund, say), nothing you made is taken away: a routine, a lock or a pause that goes past the "
                    + "free limit stays saved and starts working again with Pro. A video pass is different: when its time is up, "
                    + "what you set up with it goes back to the free version.", Ui.MUTED), Ui.wide(this, 10));

            String said = p.report();
            if (!said.isEmpty()) body.addView(small(said, Ui.MUTED), Ui.wide(this, 6));

            if (p.debuggable()) {
                LinearLayout dev = Ui.section(this, body, "For testing", "Test build only");
                dev.addView(Ui.toggle(this, "Pretend I have Pro", p.debugPro(), (b, on) -> p.setDebugPro(on)), Ui.wide(this, 6));
            }
        } catch (RuntimeException e) {
            CrashLog.note(this, "pro screen", e);
        }
    }

    /** True while the lifetime card is the one picked (the default). */
    private boolean pickLife = true;

    /**
     * Fluid Horizon: Monthly and Lifetime side by side (the prices are Google Play's own), the picked one ringed in teal, and one
     * button for what is picked. With a monthly plan already running only Lifetime is offered.
     */
    private void addPlans(final Pro p, boolean owned, boolean subscribed) {
        final boolean both = !owned;
        if (!both) pickLife = true;
        TextView how = Ui.label(this, "Choose a monthly plan or pay once for life. Paid through Google Play.", 15, Ui.INK, false);
        how.setPaddingRelative(Ui.dp(this, 4), 0, 0, 0);
        body.addView(how, Ui.wide(this, 16));
        String mp = p.monthlyPrice(), lp = p.price();
        String[][] words = {{"Monthly", mp.isEmpty() ? "\u2026" : mp, "/ mo", "Billed monthly \u00B7 Cancel anytime"},
                {"Lifetime", lp.isEmpty() ? "\u2026" : lp, "once", "One-time payment \u00B7 Own forever"}};
        for (int i = both ? 0 : 1; i < 2; i++) {   // the plans, one under the other: a mark, what it is, and its price at the end
            final int idx = i;
            final boolean on = pickLife == (i == 1);
            LinearLayout c = Kit.line(this);
            c.setMinimumHeight(Ui.dp(this, 80));
            c.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
            GradientDrawable g = Kit.corners(this, on ? (Kit.twilight() ? Ui.T.now : Ui.TONAL) : Ui.SURFACE, 24, 24, 24, 24);
            g.setStroke(Ui.dp(this, on ? 2 : 1), on ? Ui.TEAL_DARK : Ui.MUTED);
            c.setBackground(Kit.touch(this, g, 24, 24, 24, 24, Ui.RIPPLE));
            c.addView(new Radio(this, on), new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
            LinearLayout mid = Kit.column(this);
            LinearLayout nameRow = Kit.line(this);
            nameRow.addView(Ui.label(this, words[i][0], 17, Ui.INK, true));
            if (i == 1 && both) nameRow.addView(Ui.label(this, "Best value", 13, Ui.INK, true), Kit.start(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 12));
            mid.addView(nameRow, Ui.wide(this, 0));
            mid.addView(Ui.label(this, words[i][3], 14, DaySky.alpha(Ui.INK, 0.8f), false), Ui.wide(this, 2));
            LinearLayout.LayoutParams ml = Kit.grow();
            ml.setMarginStart(Ui.dp(this, 14));
            ml.setMarginEnd(Ui.dp(this, 10));
            c.addView(mid, ml);
            TextView price = Ui.label(this, words[i][1], 17, Ui.INK, true);
            price.setFontFeatureSettings("tnum");
            c.addView(price);
            c.addView(Ui.label(this, words[i][2], 14, Ui.INK, false), Kit.start(this, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 4));
            c.setContentDescription(Lang.tr(words[i][0]) + ", " + words[i][1] + " " + Lang.tr(words[i][2]) + (on ? ", " + Lang.tr("selected") : ""));
            c.setOnClickListener(v -> {
                pickLife = idx == 1;
                render();
            });
            body.addView(c, Ui.wide(this, 12));
        }
        if (subscribed) {
            body.addView(small("If you buy lifetime, cancel the monthly plan in Google Play so it does not renew.", Ui.MUTED), Ui.wide(this, 10));
        }
        foot.addView(pickLife ? Kit.answer(this, true, Glyph.SPARK, "Get lifetime Pro", v -> p.buyLifetime(this))
                : Kit.answer(this, true, Glyph.SPARK, "Subscribe monthly", v -> p.buyMonthly(this)), Ui.wide(this, 0));
    }

    /** The promise of Pro on its own card: amber in Twilight, a sunrise in Sunrise, blue in Clean. */
    private View promise(boolean owned) {
        String title = owned ? "You have Pro. Thank you!" : "Unlock your full routine", line = "Zero ads, unlimited routines, strict locks, goals & themes.";
        boolean twilight = Kit.twilight();
        int ink = twilight ? Ui.INK : Ui.T.onHero;
        LinearLayout h = Kit.hero(this, Ui.T.hero);
        if (twilight) h.setBackground(Kit.corners(this, Ui.night ? 0xFF5A3F00 : 0xFFFFDDA3, 28, 28, 28, 28));
        else if (Kit.sunrise()) {
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Ui.T.hero, Ui.T.hero2});
            g.setCornerRadius(Ui.dp(this, 28));
            h.setBackground(g);
        }
        LinearLayout top = Kit.line(this);
        if (twilight) top.addView(Kit.orb(this, Glyph.SPARK, Ui.night ? 0xFFF2BF5B : 0xFF6B4700, Ui.night ? 0xFF5A3F00 : 0xFFFFDDA3, 48));
        else top.addView(Kit.badge(this, Glyph.SPARK, DaySky.alpha(ink, 0.14f), ink));
        TextView t = Ui.display(this, title, 22, ink);
        LinearLayout.LayoutParams tl = Kit.grow();
        tl.setMarginStart(Ui.dp(this, 14));
        top.addView(t, tl);
        h.addView(top, Ui.wide(this, 0));
        h.addView(Ui.label(this, line, 15, ink, false), Ui.wide(this, 14));
        return h;
    }

    /** A round radio mark: an empty ring, or a teal ring with a dot when it is the one picked. */
    private static final class Radio extends View {
        private final boolean on;
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        Radio(android.content.Context c, boolean on) {
            super(c);
            this.on = on;
        }

        @Override
        protected void onDraw(android.graphics.Canvas c) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f;
            float stroke = 2f * getResources().getDisplayMetrics().density;
            paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setColor(on ? Ui.TEAL : Ui.MUTED);
            c.drawCircle(w / 2f, h / 2f, r - stroke, paint);
            if (on) {
                paint.setStyle(android.graphics.Paint.Style.FILL);
                c.drawCircle(w / 2f, h / 2f, r * 0.42f, paint);
            }
        }
    }

    /** The free-day banner: a play circle, "Try Pro free for 24 hours", "Watch 3 short videos", a chevron. Tapping it starts the videos. */
    private void fluidTrial(Pro p, boolean owned) {
        try {
            if (owned || !VideoPass.offered(this)) return;
            boolean can = p.canStartPass();
            String running = can ? "" : ProPrompt.runningLine(this);
            if (!can && running.isEmpty()) return;
            int counted = VideoPass.counted(this);
            LinearLayout banner = Kit.column(this);
            LinearLayout r = Kit.row(this, Kit.badge(this, Glyph.PLAY, 1), can ? (counted > 0 ? VideoProgress.buttonText(counted) : "Try Pro free for 24 hours") : running,
                    can ? (counted > 0 ? VideoProgress.progressText(counted) : "Watch " + VideoProgress.NEED + " short videos") : null, can ? Kit.chevron(this) : null);
            if (can) {
                r.setOnClickListener(v -> VideoPass.watch(this, this::render));
                r.setContentDescription(Lang.tr("Try Pro free for 24 hours") + ", " + Lang.tr("Watch") + " " + VideoProgress.NEED + " " + Lang.tr("short videos"));
                VideoPass.warm(this);
            }
            banner.addView(r, Ui.wide(this, 0));
            Kit.dressRows(banner);
            body.addView(banner, Ui.wide(this, 14));
        } catch (RuntimeException e) {
            CrashLog.note(this, "pro trial banner", e);
        }
    }

    private TextView small(String text, int color) {
        TextView t = Ui.label(this, text, 13, color, false);
        t.setLineSpacing(Ui.dp(this, 2), 1f);
        return t;
    }
}
