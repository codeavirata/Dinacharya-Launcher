package app.dinacharya.wallpaper;

/**
 * Where the tooltip card of the guided walkthrough goes: above or below the lit place, whichever side has more room left on the screen,
 * kept inside the screen and clear of the system bars, with the caret on the card's edge aimed at the middle of the lit place. When the lit
 * place is so tall that neither side has room for the card (the A to Z strip down the side of the list of apps), the card goes beside it
 * instead, narrower, with the caret on its side edge. All in the same unit (pixels). Pure arithmetic, so it can be tested;
 * {@link GuideOverlay} applies it.
 */
final class GuidePlace {
    /** The edge of the card that carries the caret (the edge that faces the lit place). */
    static final int TOP = 0, BOTTOM = 1, LEFT = 2, RIGHT = 3;

    /** Where to put the card, and how to draw its caret. */
    static final class Spot {
        /** The card's top left corner, and the width it should have. */
        float left, top, width;
        /** The edge with the caret: TOP when the card is below the lit place, BOTTOM when above, LEFT when it is to the right, RIGHT when to the left. */
        int side = TOP;
        /** Whether the card has a caret: it has none when there is no lit place to aim at. */
        boolean caret;
        /** Where the caret's tip is along its edge, from the card's top left corner (across for TOP and BOTTOM, down for LEFT and RIGHT). */
        float caretAt;
        /** True when the card was put beside the lit place and its width was cut to fit: measure it again at {@link #width} and place it once more. */
        boolean sideways;

        boolean above() {
            return side == BOTTOM;
        }
    }

    private GuidePlace() {
    }

    private static float clamp(float v, float lo, float hi) {
        return hi < lo ? lo : Math.max(lo, Math.min(hi, v));
    }

    /**
     * @param w,h           the size of the screen the card sits on
     * @param has           whether there is a lit place
     * @param hl,ht,hr,hb   the lit place (with its padding), when there is one
     * @param cardW,cardH   the card's size; {@code cardH} includes the caret's depth, which is the same on any edge
     * @param top,bottom    what the system bars take at the top and bottom of the screen
     * @param margin        the least gap between the card and the screen's edge
     * @param gap           the gap between the lit place and the card (the ring and its halo live in it)
     * @param caretHalf     half the caret's width: the caret's tip stays this far inside the card's rounded corners (plus {@code corner})
     * @param corner        the card's corner radius
     * @param minSideW      the narrowest the card may be made to sit beside the lit place
     */
    static Spot place(float w, float h, boolean has, float hl, float ht, float hr, float hb, float cardW, float cardH,
                      float top, float bottom, float margin, float gap, float caretHalf, float corner, float minSideW) {
        Spot s = new Spot();
        s.width = cardW;
        float usableTop = top + margin;
        float usableBottom = h - bottom - margin;
        s.left = clamp((w - cardW) / 2f, margin, w - margin - cardW);
        if (!has) {
            s.top = clamp((h - cardH) / 2f, usableTop, usableBottom - cardH);
            s.side = TOP;
            s.caret = false;
            return s;
        }
        float cx = (hl + hr) / 2f;
        float cy = (ht + hb) / 2f;
        float edge = corner + caretHalf;
        float roomBelow = usableBottom - (hb + gap);
        float roomAbove = (ht - gap) - usableTop;
        s.caret = true;
        if (Math.max(roomBelow, roomAbove) < cardH) {
            float roomLeft = hl - gap - margin;
            float roomRight = w - margin - (hr + gap);
            float best = Math.max(roomLeft, roomRight);
            if (best >= minSideW) {
                boolean toRight = roomRight > roomLeft;
                s.sideways = true;
                s.width = Math.min(cardW, best);
                s.side = toRight ? LEFT : RIGHT;
                s.left = toRight ? hr + gap : hl - gap - s.width;
                s.top = clamp(cy - cardH / 2f, usableTop, usableBottom - cardH);
                s.caretAt = clamp(cy - s.top, edge, cardH - edge);
                return s;
            }
        }
        s.side = roomAbove > roomBelow ? BOTTOM : TOP;
        s.left = clamp(cx - cardW / 2f, margin, w - margin - cardW);
        s.top = clamp(s.side == BOTTOM ? ht - gap - cardH : hb + gap, usableTop, usableBottom - cardH);
        s.caretAt = clamp(cx - s.left, edge, cardW - edge);
        return s;
    }
}
