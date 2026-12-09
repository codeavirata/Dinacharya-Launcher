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
        FluidDefault.apply(this);   // once: every saved look becomes Fluid Horizon, so no screen is left in an older one
        try {
            Ui.nightNow(this);   // which app colours are in use (Fluid Horizon or another), before any screen is built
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
            }

            @Override
            public void onActivityResumed(Activity a) {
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
