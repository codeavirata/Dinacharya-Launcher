package app.dinacharya.wallpaper;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

/**
 * Large panels in a row that slide sideways and settle with one in the middle, its neighbours showing at the edges. The one in the middle
 * stands at its full size and the others a little smaller. Everything a swipe does can also be done with {@link #go} (the arrows and dots).
 */
final class PanelSlider extends HorizontalScrollView {
    interface Listener {
        /** The panel nearest to the middle is now {@code index} (told while the finger is still down). */
        void middle(int index);
    }

    private final LinearLayout row;
    private final View[] panels;
    private int panelW, gap;
    private int index = -1;
    private int wanted = 0;
    private float downAt;
    private int downIndex;
    private Listener listener;

    PanelSlider(Context c, View[] panels) {
        super(c);
        this.panels = panels;
        setHorizontalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setClipToPadding(false);
        setClipChildren(false);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);   // the order of the pictures is the same in every language
        row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        addView(row, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        for (int i = 0; i < panels.length; i++) {
            final int at = i;
            row.addView(panels[i], new LinearLayout.LayoutParams(0, 0));
            panels[i].setOnClickListener(v -> go(at, true));
        }
    }

    void setListener(Listener l) {
        listener = l;
    }

    int index() {
        return Math.max(0, index);
    }

    /** Sizes the panels for this view: as tall as there is room for in the shape {@code ratio} (height over width), at most 0.68 of the width. */
    void fit(int w, int h, float ratio) {
        if (w <= 0 || h <= 0) return;
        int pw = (int) Math.min(w * 0.68f, h / ratio);
        int ph = (int) Math.min(h, pw * ratio);
        gap = Ui.dp(getContext(), 14);
        if (pw == panelW && panels[0].getLayoutParams().height == ph) return;
        panelW = pw;
        int side = (w - pw) / 2;
        row.setPadding(side, 0, side, 0);
        for (int i = 0; i < panels.length; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(pw, ph);
            if (i > 0) p.leftMargin = gap;
            panels[i].setLayoutParams(p);
        }
        post(() -> {
            scrollTo(wanted * (panelW + gap), 0);
            follow();
        });
    }

    /** Slides to a panel (without the slide when {@code smooth} is false or the phone has animations off). */
    void go(int to, boolean smooth) {
        wanted = Math.max(0, Math.min(panels.length - 1, to));
        if (panelW == 0) return;   // it is placed when the size is known
        int x = wanted * (panelW + gap);
        if (smooth && ValueAnimator.areAnimatorsEnabled()) smoothScrollTo(x, 0);
        else scrollTo(x, 0);
        follow();
    }

    @Override
    protected void onScrollChanged(int l, int t, int oldl, int oldt) {
        super.onScrollChanged(l, t, oldl, oldt);
        follow();
    }

    /** Sizes the panels by how far they are from the middle, and says which one is nearest to it. */
    private void follow() {
        if (panelW == 0) return;
        float at = getScrollX() / (float) (panelW + gap);
        for (int i = 0; i < panels.length; i++) {
            float off = Math.min(1f, Math.abs(i - at));
            panels[i].setScaleX(1f - 0.1f * off);
            panels[i].setScaleY(1f - 0.1f * off);
            panels[i].setAlpha(1f - 0.25f * off);
        }
        int near = Math.max(0, Math.min(panels.length - 1, Math.round(at)));
        if (near != index) {
            index = near;
            if (listener != null) listener.middle(near);
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downAt = e.getX();
            downIndex = index();
        }
        return super.onInterceptTouchEvent(e);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        boolean r = super.onTouchEvent(e);
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {   // a short flick is enough for one panel; it never passes more than one
            float moved = e.getX() - downAt;
            int to = Math.abs(moved) < Ui.dp(getContext(), 28) ? downIndex : downIndex + (moved < 0 ? 1 : -1);
            post(() -> go(to, true));
        }
        return r;
    }

    @Override
    public void fling(int velocityX) {
        // where it stops is decided when the finger is lifted
    }

    static ViewGroup.LayoutParams full() {
        return new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }
}
