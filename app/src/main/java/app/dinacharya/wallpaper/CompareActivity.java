package app.dinacharya.wallpaper;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * The last screen of the tour, also opened from the Pro screen: everything the app does on one page, Free and Pro side by side. The two
 * columns are named at the top; the features are in groups that open one at a time, each showing what Free gives and what Pro gives in
 * two columns. At the bottom: three short videos for a day of Pro, and the way to Pro itself. The words come from {@link PlanTable}.
 */
public class CompareActivity extends LangActivity {
    /** Set when this is the last step of the first-run tour, so that closing it opens the dashboard. */
    static final String EXTRA_FIRST_RUN = TourActivity.EXTRA_FIRST_RUN;

    private LinearLayout body, foot;
    private int openGroup = -1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        if (android.os.Build.VERSION.SDK_INT >= 33) {   // newer phones do not call onBackPressed for the back gesture
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::close);
        }
        if (b != null) openGroup = b.getInt("open", -1);
        Kit.Frame f = Kit.frame(this, "Compare Free and Pro", this::close);
        body = f.body;
        foot = f.foot;
        foot.setVisibility(View.VISIBLE);
        Insets.pad(f.root);
        setContentView(f.root);
        Pro.get(this).start();
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("open", openGroup);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();   // Pro may have been bought, or a day of Pro may have started, on the screen in between
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        close();
    }

    private void close() {
        if (getIntent().getBooleanExtra(EXTRA_FIRST_RUN, false)) {
            try {
                startActivity(new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_OPEN, "ready"));
            } catch (RuntimeException e) {
                CrashLog.note(this, "compare to dashboard", e);
            }
        }
        finish();
    }

    private void render() {
        if (body == null) return;
        try {
            body.removeAllViews();
            final Pro p = Pro.get(this);
            final boolean owned = p.owned();
            foot.removeAllViews();
            TextView sub = Ui.label(this, "Everything the app does, Free and Pro side by side.", 15, Ui.MUTED, false);
            sub.setPaddingRelative(Ui.dp(this, 4), 0, 0, 0);
            body.addView(sub, Ui.wide(this, 0));

            // the groups in one list, one open at a time
            final LinearLayout list = Kit.column(this);
            final List<PlanTable.Group> groups = PlanTable.groups();
            for (int i = 0; i < groups.size(); i++) list.addView(group(groups.get(i), i), Ui.wide(this, 0));
            Kit.dressRows(list);
            body.addView(list, Ui.wide(this, 14));

            if (owned) {
                body.addView(small("Everything in this list is open for you, and there are no ads."), Ui.wide(this, 14));
            } else {
                LinearLayout card = Kit.card(this);
                card.addView(Ui.label(this, "Try one feature free for a day", 17, Ui.INK, true), Ui.wide(this, 0));
                card.addView(small("Pick one, watch " + VideoProgress.NEED + " short videos, and it is open for 24 hours. You can do this " + DayPass.WEEK + " times a week. Nothing is charged. "
                        + "When the day is up, what you set up with it goes back to the free version."), Ui.wide(this, 4));
                ProPrompt.addOffer(this, DayPass.BY_VIDEO, card, 12, this::render);
                body.addView(card, Ui.wide(this, 14));
                foot.addView(Kit.answer(this, true, -1, "See Pro", v -> ProPrompt.open(this)), Ui.wide(this, 0));
            }
            if (getIntent().getBooleanExtra(EXTRA_FIRST_RUN, false)) foot.addView(Kit.link(this, "Done", v -> close()), Ui.wide(this, 2));
            foot.setVisibility(foot.getChildCount() == 0 ? View.GONE : View.VISIBLE);
        } catch (RuntimeException e) {
            CrashLog.note(this, "free and pro screen", e);
        }
    }

    /** One group: its name and what it says in short; a tap opens its rows under it and closes the one that was open. */
    private View group(PlanTable.Group g, final int at) {
        final boolean open = at == openGroup;
        LinearLayout box = Kit.column(this);
        Glyph turn = new Glyph(this, Glyph.CHEVRON_DOWN, open ? Ui.TEAL_DARK : Ui.MUTED);
        turn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        if (open) turn.setRotation(180f);
        LinearLayout head = Kit.row(this, null, g.name, g.summary, turn);
        head.setContentDescription(Lang.tr(g.name) + ", " + Lang.tr(g.summary) + ", " + Lang.tr(open ? "expanded" : "collapsed"));
        box.addView(head, Ui.wide(this, 0));
        box.setOnClickListener(v -> {
            openGroup = open ? -1 : at;
            render();
        });
        if (!open) return box;
        LinearLayout in = Kit.column(this);
        int side = Ui.dp(this, Kit.sunrise() ? 0 : Kit.clean() ? 16 : 18);
        in.setPadding(side, 0, side, Ui.dp(this, 16));
        for (int i = 0; i < g.rows.size(); i++) {
            PlanTable.Row r = g.rows.get(i);
            in.addView(Ui.label(this, r.what, 15, Ui.INK, true), Ui.wide(this, i == 0 ? 4 : 16));
            LinearLayout cells = Kit.line(this);
            cells.setGravity(android.view.Gravity.TOP);
            cells.addView(cell("Free", r.free, r.inFree()), Kit.grow());
            cells.addView(cell("Pro", r.pro, true), Kit.grow());
            in.addView(cells, Ui.wide(this, 4));
        }
        box.addView(in, Ui.wide(this, 0));
        return box;
    }

    /** What one plan gives for a feature, in words under the name of the plan: nothing depends on a colour or a tick. */
    private View cell(String plan, String text, boolean has) {
        LinearLayout c = Kit.column(this);
        c.setPaddingRelative(0, 0, Ui.dp(this, 12), 0);
        c.addView(Ui.label(this, plan, 13, "Pro".equals(plan) ? Ui.TEAL_DARK : Ui.MUTED, true), Ui.wide(this, 0));
        c.addView(Ui.label(this, text, 15, has ? Ui.INK : Ui.MUTED, false), Ui.wide(this, 1));
        return c;
    }

    private TextView small(String s) {
        TextView t = Ui.label(this, s, 14, Ui.MUTED, false);
        t.setLineSpacing(Ui.dp(this, 2), 1f);
        return t;
    }
}
