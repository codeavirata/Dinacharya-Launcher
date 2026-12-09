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
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 24));
        sv.addView(body, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (Ui.fluid) {   // Fluid Horizon: a bar with the way back, the name and a close, and a hairline under it
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            LinearLayout bar = new LinearLayout(this);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
            TextView back = Ui.label(this, "\u2190", 26, Ui.INK, false);
            back.setGravity(Gravity.CENTER);
            back.setContentDescription(Lang.tr("Back"));
            back.setBackground(Ui.pressable(this, 0x00000000, 0, 24, Ui.RIPPLE));
            back.setOnClickListener(v -> finish());
            bar.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
            TextView name = Ui.label(this, "Dinacharya Pro", 18, Ui.INK, true);
            name.setGravity(Gravity.CENTER);
            bar.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView close = Ui.label(this, "\u2715", 20, Ui.INK, false);
            close.setGravity(Gravity.CENTER);
            close.setContentDescription(Lang.tr("Close"));
            close.setBackground(Ui.pressable(this, 0x00000000, 0, 24, Ui.RIPPLE));
            close.setOnClickListener(v -> finish());
            bar.addView(close, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
            root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            root.addView(Ui.rule(this), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
            root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            Insets.pad(root);
            setContentView(root);
        } else {
            Insets.pad(sv);
            setContentView(sv);
        }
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
            if (Ui.fluid) {   // Fluid Horizon: a hero card, then the plans side by side
                FrameLayout heroFrame = new FrameLayout(this);
                heroFrame.setBackground(Ui.box(this, Ui.SURFACE, Ui.EDGE, Ui.cardRadius()));
                heroFrame.addView(new HeroArt(this), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                LinearLayout hero = new LinearLayout(this);
                hero.setOrientation(LinearLayout.VERTICAL);
                hero.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 22));
                heroFrame.addView(hero, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                TextView badge = Ui.label(this, "\u2726  DINACHARYA PRO", 12, Ui.TEAL_DARK, true);
                badge.setLetterSpacing(0.06f);
                badge.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5));
                badge.setBackground(Ui.box(this, Ui.night ? 0x262DD4BF : 0xFFE6F4F1, 0, 14));
                hero.addView(badge, Ui.wrap(this, 0));
                hero.addView(Ui.label(this, owned ? "You have Pro. Thank you!" : "Unlock your full routine", 28, Ui.INK, true), Ui.wide(this, 14));
                hero.addView(Ui.label(this, "Zero ads, unlimited routines, strict locks, goals & themes.", 15, Ui.MUTED, false), Ui.wide(this, 6));
                body.addView(heroFrame, Ui.wide(this, 6));
            } else {
            body.addView(Ui.eyebrow(this, "Dinacharya"));
            body.addView(Ui.display(this, "Dinacharya Pro", 34, Ui.INK), Ui.wide(this, 4));
            body.addView(Ui.label(this, owned ? "You have Pro. Thank you!"
                    : "Choose a monthly plan or pay once for life. Paid through Google Play.",
                    15, owned ? Ui.TEAL_DARK : Ui.MUTED, owned), Ui.wide(this, 6));
            }

            if (month && !life) {
                body.addView(small("Your monthly plan is active. It renews every month until you cancel it in Google Play.", Ui.MUTED),
                        Ui.wide(this, 6));
                body.addView(Ui.button(this, "Manage subscription", false, v -> p.manageSubscription(this)), Ui.wide(this, 12));
            }

            if (!owned || (month && !life)) {
                if (Ui.fluid) addPlans(p, owned, month);
                else {
                    if (!owned) addMonthly(p);
                    addLifetime(p, month);
                }
                if (!owned && p.monthlyPrice().isEmpty() && p.price().isEmpty()) {
                    TextView note = Ui.label(this, "The price comes from Google Play. It shows here once Play answers, and Pro can only be "
                            + "bought in a copy of the app that was installed from Google Play.", 12, Ui.MUTED, false);
                    note.setLineSpacing(Ui.dp(this, 2), 1f);
                    body.addView(note, Ui.wide(this, 6));
                }
            } else if (p.debugPro()) {
                body.addView(Ui.label(this, "Switched on for testing on this phone.", 14, Ui.TEAL_DARK, true), Ui.wide(this, 10));
            }

            if (Ui.fluid) {
                fluidTrial(p, owned);
                fluidCompare();
            }
            if (!Ui.fluid && !owned && VideoPass.offered(this)) {
                LinearLayout trial = Ui.section(this, body, "Try Pro free for a day", "Watch " + VideoProgress.NEED + " short videos");
                trial.addView(small("Watch " + VideoProgress.NEED + " short videos and everything in Pro is open for 24 hours: every saved day and the week "
                        + "in Insights, the deeper analysis, more pauses and locks, routines, goals and the colour looks. Nothing is charged. "
                        + "When the day is up, what you set up with it goes back to the free version (Pro keeps it for good).", Ui.MUTED), Ui.wide(this, 4));
                ProPrompt.addOffer(this, trial, 10, this::render);
            }

            if (!Ui.fluid) {
                LinearLayout card = Ui.section(this, body, "What is free, and what Pro adds", null);
                card.addView(small("Everything the app does, Free and Pro side by side, in groups you open one at a time.", Ui.MUTED), Ui.wide(this, 2));
                card.addView(Ui.button(this, "Compare Free and Pro", false, v -> startActivity(new android.content.Intent(this, CompareActivity.class))),
                        Ui.wide(this, 12));
            }

            Button restore = Ui.button(this, "Restore my purchase", false, v -> p.restore());
            if (Ui.fluid) {   // a quiet underlined link, centred
                restore.setBackground(null);
                restore.setGravity(Gravity.CENTER);
                restore.setTextColor(Ui.MUTED);
                restore.setPaintFlags(restore.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
            }
            body.addView(restore, Ui.wide(this, 18));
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
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final View[] cards = new View[2];
        String mp = p.monthlyPrice(), lp = p.price();
        String[][] words = {{"Monthly", mp.isEmpty() ? "\u2026" : mp, "/ mo", "Billed monthly \u00B7 Cancel anytime"},
                {"Lifetime", lp.isEmpty() ? "\u2026" : lp, "once", "One-time payment \u00B7 Own forever"}};
        for (int i = both ? 0 : 1; i < 2; i++) {
            final int idx = i;
            final boolean on = pickLife == (i == 1);
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
            LinearLayout nameRow = new LinearLayout(this);
            nameRow.setOrientation(LinearLayout.HORIZONTAL);
            nameRow.setGravity(Gravity.CENTER_VERTICAL);
            nameRow.addView(Ui.label(this, words[i][0], 16, Ui.INK, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            nameRow.addView(new Radio(this, on), new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
            c.addView(nameRow);
            LinearLayout price = new LinearLayout(this);
            price.setOrientation(LinearLayout.HORIZONTAL);
            price.setGravity(Gravity.BOTTOM);
            TextView big = Ui.label(this, words[i][1], 30, on ? Ui.TEAL_DARK : Ui.INK, true);
            big.setFontFeatureSettings("tnum");
            price.addView(big);
            TextView per = Ui.label(this, "  " + words[i][2], 16, on ? Ui.TEAL_DARK : Ui.MUTED, false);
            price.addView(per);
            c.addView(price, Ui.wide(this, 8));
            c.addView(Ui.label(this, words[i][3], 12, Ui.MUTED, false), Ui.wide(this, 8));
            c.setContentDescription(Lang.tr(words[i][0]) + ", " + words[i][1] + " " + Lang.tr(words[i][2]) + (on ? ", " + Lang.tr("selected") : ""));
            cards[i] = c;
            c.setOnClickListener(v -> {
                pickLife = idx == 1;
                render();
            });
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (both) {
                if (i == 0) cl.rightMargin = Ui.dp(this, 6); else cl.leftMargin = Ui.dp(this, 6);
            }
            c.setBackground(Ui.box(this, Ui.SURFACE, Ui.EDGE, 20));
            if (on) {
                GradientDrawable ring = new GradientDrawable();
                ring.setCornerRadius(Ui.dp(this, 20));
                ring.setColor(Ui.night ? 0xFF0F2A2B : 0xFFE6F4F1);
                ring.setStroke(Ui.dp(this, 2), Ui.TEAL);
                c.setBackground(ring);
            }
            // the card sits a little lower in a frame, so BEST VALUE can straddle its top edge
            FrameLayout frame = new FrameLayout(this);
            FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            fl.topMargin = Ui.dp(this, 12);
            frame.addView(c, fl);
            if (i == 1 && both) {
                TextView best = Ui.label(this, "BEST VALUE", 11, Ui.ON_FILL, true);
                best.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4));
                best.setBackground(Ui.box(this, Ui.TEAL, 0, 12));
                best.setLetterSpacing(0.06f);
                FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                bl.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                frame.addView(best, bl);
            }
            row.addView(frame, cl);
        }
        body.addView(row, Ui.wide(this, 6));
        if (subscribed) {
            body.addView(small("If you buy lifetime, cancel the monthly plan in Google Play so it does not renew.", Ui.MUTED), Ui.wide(this, 8));
        }
        Button buy = pickLife ? Ui.cta(this, "Get lifetime Pro", v -> p.buyLifetime(this)) : Ui.cta(this, "Subscribe monthly", v -> p.buyMonthly(this));
        body.addView(buy, Ui.wide(this, 14));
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

    /** Faint teal outlines in the top right corner of the hero card: a few turned squares and a circle, drawn thin. */
    private static final class HeroArt extends View {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        HeroArt(android.content.Context c) {
            super(c);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onDraw(android.graphics.Canvas c) {
            float w = getWidth(), h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeWidth(1.2f * d);
            int teal = Ui.night ? 0xFF2DD4BF : 0xFF0F766E;
            c.save();
            c.clipRect(0, 0, w, h);
            float cx = w - 56 * d, cy = 46 * d;
            paint.setColor((teal & 0x00FFFFFF) | 0x1F000000);
            c.drawCircle(cx, cy + 40 * d, 92 * d, paint);
            for (int i = 0; i < 3; i++) {
                c.save();
                c.rotate(18f + i * 22f, cx, cy + 10 * d);
                paint.setColor((teal & 0x00FFFFFF) | (0x44 - i * 0x10) << 24);
                android.graphics.RectF rr = new android.graphics.RectF(cx - 58 * d, cy - 52 * d, cx + 58 * d, cy + 68 * d);
                c.drawRoundRect(rr, 26 * d, 26 * d, paint);
                c.restore();
            }
            c.restore();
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
            LinearLayout banner = new LinearLayout(this);
            banner.setOrientation(LinearLayout.HORIZONTAL);
            banner.setGravity(Gravity.CENTER_VERTICAL);
            banner.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16));
            banner.setBackground(Ui.pressable(this, Ui.night ? 0xFF0F2A2B : 0xFFE6F4F1, Ui.night ? 0xFF1B4A47 : 0xFFB7DDD6, 20, Ui.RIPPLE));
            Glyph play = new Glyph(this, Glyph.PLAY, Ui.TEAL_DARK);
            banner.addView(play, new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
            LinearLayout words = new LinearLayout(this);
            words.setOrientation(LinearLayout.VERTICAL);
            words.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 8), 0);
            words.addView(Ui.label(this, can ? (counted > 0 ? VideoProgress.buttonText(counted) : "Try Pro free for 24 hours") : running,
                    can ? 17 : 14, Ui.INK, can));
            if (can) {
                words.addView(Ui.label(this, counted > 0 ? VideoProgress.progressText(counted) : "\u2014 Watch " + VideoProgress.NEED + " short videos",
                        14, Ui.MUTED, false), Ui.wide(this, 3));
            }
            banner.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (can) {
                banner.addView(new Glyph(this, Glyph.CHEVRON, Ui.MUTED), new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
                banner.setOnClickListener(v -> VideoPass.watch(this, this::render));
                banner.setContentDescription(Lang.tr("Try Pro free for 24 hours") + ", " + Lang.tr("Watch") + " " + VideoProgress.NEED + " " + Lang.tr("short videos"));
                VideoPass.warm(this);
            }
            body.addView(banner, Ui.wide(this, 14));
        } catch (RuntimeException e) {
            CrashLog.note(this, "pro trial banner", e);
        }
    }

    /**
     * "Compare Free & Pro": the groups of the full comparison as rows, with a teal tick where a plan has the whole group, a dash where
     * it has none of it, and "Some" where it has part. The way to every row of every group is the link under the table.
     */
    private void fluidCompare() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 8));
        card.setBackground(Ui.box(this, Ui.SURFACE, Ui.EDGE, 20));
        card.addView(Ui.label(this, "Compare Free & Pro", 20, Ui.INK, true));
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.label(this, "Feature", 15, Ui.MUTED, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(columnWords("Free", Ui.MUTED), new LinearLayout.LayoutParams(Ui.dp(this, 56), ViewGroup.LayoutParams.WRAP_CONTENT));
        head.addView(columnWords("Pro", Ui.MUTED), new LinearLayout.LayoutParams(Ui.dp(this, 56), ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(head, Ui.wide(this, 18));
        card.addView(Ui.rule(this), Ui.lp(this, ViewGroup.LayoutParams.MATCH_PARENT, 1, 10));
        for (PlanTable.Group g : PlanTable.groups()) {
            boolean freeAll = g.allFree();
            boolean freeAny = false;
            for (PlanTable.Row r : g.rows) freeAny |= r.inFree();
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setMinimumHeight(Ui.dp(this, 50));
            line.addView(Ui.label(this, g.name, 15, Ui.INK, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            line.addView(mark(freeAll ? 2 : freeAny ? 1 : 0), new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 24)));
            line.addView(mark(2), new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 24)));
            line.setContentDescription(Lang.tr(g.name) + ", " + Lang.tr("Free") + ": " + Lang.tr(freeAll ? "all" : freeAny ? "some" : "none")
                    + ", " + Lang.tr("Pro") + ": " + Lang.tr("all"));
            card.addView(line);
            card.addView(Ui.rule(this), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
        TextView every = Ui.label(this, "See every feature \u203A", 14, Ui.TEAL_DARK, true);
        every.setGravity(Gravity.CENTER);
        every.setPadding(Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14));
        every.setOnClickListener(v -> startActivity(new android.content.Intent(this, CompareActivity.class)));
        card.addView(every, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(card, Ui.wide(this, 14));
    }

    private TextView columnWords(String s, int color) {
        TextView t = Ui.label(this, s, 15, color, false);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** 2 a teal tick, 1 "Some" in muted words, 0 a muted dash. */
    private View mark(int kind) {
        if (kind == 1) return columnWords("Some", Ui.MUTED);
        return new View(this) {
            private final android.graphics.Paint pt = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(android.graphics.Canvas c) {
                float d = getResources().getDisplayMetrics().density;
                float cx = getWidth() / 2f, cy = getHeight() / 2f;
                pt.setStyle(android.graphics.Paint.Style.STROKE);
                pt.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                pt.setStrokeJoin(android.graphics.Paint.Join.ROUND);
                pt.setStrokeWidth(2.2f * d);
                if (kind == 2) {
                    pt.setColor(Ui.TEAL_DARK);
                    android.graphics.Path path = new android.graphics.Path();
                    path.moveTo(cx - 8 * d, cy + 0.5f * d);
                    path.lineTo(cx - 2.5f * d, cy + 6 * d);
                    path.lineTo(cx + 8.5f * d, cy - 6 * d);
                    c.drawPath(path, pt);
                } else {
                    pt.setColor(Ui.MUTED);
                    c.drawLine(cx - 7 * d, cy, cx + 7 * d, cy, pt);
                }
            }
        };
    }

    /** The monthly plan: its price, what it is, and the button. */
    private void addMonthly(final Pro p) {
        String price = p.monthlyPrice();
        LinearLayout card = Ui.section(this, body, "Monthly plan", price.isEmpty() ? null : price + " a month");
        card.addView(small("Pro for as long as you subscribe. Renews every month; cancel any time in Google Play.", Ui.MUTED), Ui.wide(this, 6));
        card.addView(Ui.button(this, "Subscribe monthly", false, v -> p.buyMonthly(this)), Ui.wide(this, 12));
    }

    /** The lifetime purchase: its price, what it is, and the button. {@code subscribed} adds the note about the monthly plan. */
    private void addLifetime(final Pro p, boolean subscribed) {
        String price = p.price();
        LinearLayout card = Ui.section(this, body, "Lifetime plan", price.isEmpty() ? null : price + " once");
        card.addView(small("Pay once and keep Pro for good.", Ui.MUTED), Ui.wide(this, 6));
        if (subscribed) {
            card.addView(small("If you buy lifetime, cancel the monthly plan in Google Play so it does not renew.", Ui.MUTED), Ui.wide(this, 4));
        }
        card.addView(Ui.button(this, "Get lifetime Pro", true, v -> p.buyLifetime(this)), Ui.wide(this, 12));
    }

    private TextView small(String text, int color) {
        TextView t = Ui.label(this, text, 13, color, false);
        t.setLineSpacing(Ui.dp(this, 2), 1f);
        return t;
    }
}
