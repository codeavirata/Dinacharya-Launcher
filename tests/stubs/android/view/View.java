package android.view;

/** Stand-in for Android's View, for tests that cannot run Android: it only knows which group it stands in. */
public class View {
    ViewParent parent;

    public final ViewParent getParent() {
        return parent;
    }
}
