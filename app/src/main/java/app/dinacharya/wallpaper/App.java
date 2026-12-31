package app.dinacharya.wallpaper;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

/** Starts before any screen, service or receiver of the app, so the crash guard and the language cover all of them. */
public class App extends Application {
    /** How many of the app's screens are started (on screen, or about to be) right now. */
    private static volatile int started;

    /** True while one of the app's own screens is in front of the person. */
    static boolean inFront() {
        return started > 0;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        CrashLog.install(this);
        try {
            Lang.init(this);
        } catch (RuntimeException e) {
            CrashLog.note(this, "language start", e);
        }
        LookStore.loadType(this);
        LookStore.begin(this);   // once: which theme an older version becomes
        FluidDefault.apply(this);   // once: home screen looks saved by the oldest versions become Fluid Horizon
        try {
            Ui.nightNow(this);   // which theme is in use, before any screen is built
        } catch (RuntimeException e) {
            CrashLog.note(this, "app colours start", e);
        }
        Telemetry.apply(this);   // Firebase collects only if the person has not switched it off
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityStarted(Activity a) {
                started++;
            }

            @Override
            public void onActivityStopped(Activity a) {
                if (started > 0) started--;
            }

            @Override
            public void onActivityCreated(Activity a, Bundle b) {
                if ((a instanceof CircleScreen && !(a instanceof ProfileActivity) || a instanceof HallActivity) && !CircleStore.pro(a)) {   // study groups are part of Pro: the Groups tab says so
                    a.startActivity(new android.content.Intent(a, MainActivity.class).putExtra(MainActivity.EXTRA_OPEN, "circle").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
                    a.finish();
                }
            }

            @Override
            public void onActivityResumed(Activity a) {
                try {
                    StudyLock.keep(a);
                } catch (RuntimeException e) {
                    CrashLog.note(a, "study keep", e);
                }
            }

            @Override
            public void onActivityPaused(Activity a) {
            }

            @Override
            public void onActivitySaveInstanceState(Activity a, Bundle b) {
            }

            @Override
            public void onActivityDestroyed(Activity a) {
            }
        });
    }
}
