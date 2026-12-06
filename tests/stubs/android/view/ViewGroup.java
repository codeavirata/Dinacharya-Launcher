package android.view;

import java.util.ArrayList;
import java.util.List;

/**
 * Stand-in for Android's ViewGroup, for tests that cannot run Android. It keeps the two rules of the real one that matter for moving a view:
 * adding a view that still has a parent throws (ViewGroup.addViewInner), and removing a view that is not a child of this group does nothing
 * (ViewGroup.removeView finds no index for it).
 */
public class ViewGroup extends View implements ViewParent {
    public static class LayoutParams {
    }

    private final List<View> children = new ArrayList<>();

    public void addView(View child, LayoutParams params) {
        if (child.parent != null) {
            throw new IllegalStateException("The specified child already has a parent. You must call removeView() on the child's parent first.");
        }
        children.add(child);
        child.parent = this;
    }

    public void addView(View child) {
        addView(child, new LayoutParams());
    }

    public void removeView(View view) {
        if (children.remove(view)) view.parent = null;
    }

    public int getChildCount() {
        return children.size();
    }

    public View getChildAt(int i) {
        return i >= 0 && i < children.size() ? children.get(i) : null;
    }
}
