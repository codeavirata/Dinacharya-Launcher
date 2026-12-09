package app.dinacharya.wallpaper;

/** The tooltip card of the guided walkthrough: above or below the lit place by room, kept on the screen, its caret aimed at the place. */
public class GuidePlaceTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    // a 400 x 800 screen (in dp): bars of 24 and 48, a card 340 wide and 160 tall, 16 margin, 14 gap, 8 caret, 20 corner
    static GuidePlace.Spot at(float l, float t, float r, float b) {
        return GuidePlace.place(400, 800, true, l, t, r, b, 340, 160, 24, 48, 16, 14, 8, 20, 230);
    }

    static boolean inside(GuidePlace.Spot s, float cardH) {
        return s.left >= 16 - 0.01f && s.left + s.width <= 400 - 16 + 0.01f && s.top >= 24 + 16 - 0.01f && s.top + cardH <= 800 - 48 - 16 + 0.01f;
    }

    public static void main(String[] args) {
        // a place in the upper half: the card goes below it
        GuidePlace.Spot s = at(40, 120, 360, 220);
        ok("a place high on the screen: the card is below it, caret on top", s.side == GuidePlace.TOP && !s.above() && s.caret && s.top >= 220 + 14 - 0.01f);
        ok("it stays on the screen", inside(s, 160));
        ok("the caret aims at the middle of the place", Math.abs(s.left + s.caretAt - 200) < 0.01f);

        // a place in the lower half: above it
        s = at(40, 600, 360, 700);
        ok("a place low on the screen: the card is above it, caret on the bottom edge", s.side == GuidePlace.BOTTOM && s.above() && s.top + 160 <= 600 - 14 + 0.01f);
        ok("above: it stays on the screen", inside(s, 160));

        // the side with more room wins
        GuidePlace.Spot hi = at(40, 300, 360, 400);   // 300 above, 400 below (to 736)
        GuidePlace.Spot lo = at(40, 400, 360, 500);   // 400 above, 300 below
        ok("more room below: below", hi.side == GuidePlace.TOP);
        ok("more room above: above", lo.side == GuidePlace.BOTTOM);

        // the caret follows a place that is not in the middle, and stays off the card's rounded corners
        s = at(20, 120, 60, 200);
        ok("a place at the left edge: the caret is as far left as the corner allows, not past it", Math.abs(s.caretAt - 28) < 0.01f && s.left == 16);
        s = at(340, 120, 380, 200);
        ok("a place at the right edge: the caret is as far right as the corner allows", Math.abs(s.caretAt - (s.width - 28)) < 0.01f);
        s = at(250, 120, 330, 200);
        ok("a place right of the middle: the card is moved right to meet it and the caret is on it", Math.abs(s.left + s.caretAt - 290) < 0.01f && inside(s, 160));

        // a place with no room either side: the card is clamped on the screen, not lost
        s = at(40, 60, 360, 740);
        ok("a place that fills the screen: the card still lies inside it", inside(s, 160) && s.caret);

        // the A to Z strip: tall, narrow, at the right edge: the card goes beside it, narrower
        s = at(354, 80, 400, 720);
        ok("a tall strip at the right edge: the card is beside it, caret on the right edge", s.sideways && s.side == GuidePlace.RIGHT);
        ok("it is narrower than a full card and ends before the strip", s.width < 340 && s.left + s.width <= 354 - 14 + 0.01f && s.width >= 230);
        float cardH2 = 200;
        GuidePlace.Spot again = GuidePlace.place(400, 800, true, 354, 80, 400, 720, s.width, cardH2, 24, 48, 16, 14, 8, 20, 230);
        ok("measured again at that width it stays beside the strip, centred on it, on the screen", again.sideways && again.side == GuidePlace.RIGHT
                && Math.abs(again.top + again.caretAt - 400) < 0.01f && again.top >= 40 - 0.01f && again.top + cardH2 <= 736 + 0.01f);
        s = GuidePlace.place(400, 800, true, 0, 80, 46, 720, 340, 160, 24, 48, 16, 14, 8, 20, 230);
        ok("a tall strip at the left edge: the card is to its right, caret on the left edge", s.sideways && s.side == GuidePlace.LEFT && s.left >= 46 + 14 - 0.01f);
        s = GuidePlace.place(400, 800, true, 150, 80, 250, 720, 340, 160, 24, 48, 16, 14, 8, 20, 230);
        ok("a tall place in the middle with no room beside it either: clamped above or below, never lost", !s.sideways && inside(s, 160));

        // no lit place: the card is centred, with no caret
        s = GuidePlace.place(400, 800, false, 0, 0, 0, 0, 340, 160, 24, 48, 16, 14, 8, 20, 230);
        ok("no lit place: centred on the screen with no caret", !s.caret && Math.abs(s.left - 30) < 0.01f && Math.abs(s.top - 320) < 0.01f);

        // a narrow screen and a card wider than it
        s = GuidePlace.place(300, 600, true, 20, 100, 280, 160, 268, 150, 24, 48, 16, 14, 8, 20, 230);
        ok("a narrow screen: the card keeps its margins", s.left >= 16 - 0.01f && s.left + s.width <= 300 - 16 + 0.01f);

        // the system bars are respected on both sides
        s = GuidePlace.place(400, 800, true, 40, 40, 360, 90, 340, 160, 120, 200, 16, 14, 8, 20, 230);
        ok("big bars: the card keeps below the top bar and above the bottom one", s.top >= 120 + 16 - 0.01f && s.top + 160 <= 800 - 200 - 16 + 0.01f);
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails > 0) System.exit(1);
    }
}
