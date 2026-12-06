package app.dinacharya.wallpaper;

import android.view.View;
import android.view.ViewGroup;

/**
 * The Focus and locks page builds its four sections in a page of their own and then moves the chosen one onto the screen's body. Build 100
 * took the section out of the wrong page (the body, where it never was), so Android refused to add it ("The specified child already has a
 * parent") and the section did not open. This runs the move against stand-ins that keep Android's two rules for it (tests/stubs).
 */
public class ReparentTest {
    static int fails = 0;
    static void ok(String n, boolean v) { System.out.println((v ? "PASS " : "FAIL ") + n); if (!v) fails++; }

    public static void main(String[] args) {
        // The page as the settings screen builds it: the sections in a page of their own, an empty body.
        ViewGroup sections = new ViewGroup();
        View[] card = {new ViewGroup(), new ViewGroup(), new ViewGroup(), new ViewGroup()};
        for (View v : card) sections.addView(v, new ViewGroup.LayoutParams());
        ViewGroup body = new ViewGroup();

        // What build 100 did: take it out of the body (it is not there), then add it to the body.
        boolean before;
        try {
            body.removeView(card[2]);
            body.addView(card[2], new ViewGroup.LayoutParams());
            before = false;
        } catch (IllegalStateException e) {
            before = e.getMessage().startsWith("The specified child already has a parent");
        }
        ok("the old way fails as it did on the phone: the section is still in its first page when it is added to the body", before);

        Reparent.into(body, card[2], new ViewGroup.LayoutParams());
        ok("the section is on the body now", card[2].getParent() == body && body.getChildCount() == 1 && body.getChildAt(0) == card[2]);
        ok("and no longer in the page it was built in", sections.getChildCount() == 3 && sections.getChildAt(2) != card[2]);
        ok("the other sections stay where they were", card[0].getParent() == sections && card[1].getParent() == sections && card[3].getParent() == sections);

        // The same view moved twice (the page drawn again) and a view that stands nowhere.
        ViewGroup second = new ViewGroup();
        Reparent.into(second, card[2], new ViewGroup.LayoutParams());
        ok("a view in the body moves to another group too", card[2].getParent() == second && body.getChildCount() == 0);
        View loose = new View();
        Reparent.into(body, loose, new ViewGroup.LayoutParams());
        ok("a view that stands in no group is simply added", loose.getParent() == body && body.getChildCount() == 1);
        Reparent.into(body, loose, new ViewGroup.LayoutParams());
        ok("moving a view into the group it is in already does not fail or double it", loose.getParent() == body && body.getChildCount() == 1);

        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILS");
        if (fails != 0) System.exit(1);
    }
}
