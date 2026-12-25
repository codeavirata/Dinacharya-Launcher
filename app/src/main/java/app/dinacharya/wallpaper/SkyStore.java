package app.dinacharya.wallpaper;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The phone's side of the wallpapers that follow the sun and the weather: the switches, the place, the forecast that was fetched, and when to
 * fetch the next one. The place is only the approximate one (Android's coarse location), asked for by the person, rounded to a tenth of a
 * degree (about 11 km) before it is kept or sent, and read only while a screen of the app is open. The forecast comes from the developer's
 * server, which asks the Norwegian Meteorological Institute; the request carries the rounded place and nothing about the person. Without a
 * place the sun is worked out from the time zone and there is no weather.
 */
final class SkyStore {
    static final String K_ON = "sky_live", K_WORDS = "sky_words";
    /** Written to the usual settings when there is something new to draw: the wallpaper and the home screen listen to those. */
    private static final String K_TOUCH = "sky_at";
    private static final String STATE = "sky_state", LAT = "lat", LON = "lon", PLACED = "placed_at", HOURS = "hours", FETCHED = "fetched_at", NEXT = "next_at", FAILS = "fails", TRIED = "tried_at";
    private static final long MIN = 60000L, HOUR = 3600000L;
    /** How long a place is good for before it is looked at again, and how far a move has to be to ask for another forecast (degrees). */
    private static final long PLACE_MS = 2 * HOUR;
    private static final double MOVED = 0.25;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean fetching;
    private static volatile boolean locating;

    private SkyStore() {
    }

    private static SharedPreferences state(Context c) {
        return c.getApplicationContext().getSharedPreferences(STATE, Context.MODE_PRIVATE);
    }

    static boolean on(Context c) {
        return Store.prefs(c).getBoolean(K_ON, true);
    }

    static boolean words(Context c) {
        return Store.prefs(c).getBoolean(K_WORDS, true);
    }

    /** Whether the wallpaper in use now changes with the sky: every look but Timeline, and the calm wallpapers that come with the app. */
    static boolean shows(Context c) {
        try {
            if (Modes.simple(c)) return CalmCatalog.builtIn(CalmStore.chosen(c)) != null;
            return DayBackground.effective(c) != DaySky.SIMPLE;
        } catch (RuntimeException e) {
            return true;
        }
    }

    static final int REQ_LOCATION = 83;
    private static final String K_ASKED = "sky_asked", K_NO = "sky_not_now";

    /** Whether Home should offer the weather: only while nobody has been asked, and not after "Not now". */
    static boolean offer(Context c) {
        SharedPreferences p = Store.prefs(c);
        return on(c) && !allowed(c) && shows(c) && !p.getBoolean(K_ASKED, false) && !p.getBoolean(K_NO, false);
    }

    static void notNow(Context c) {
        Store.prefs(c).edit().putBoolean(K_NO, true).apply();
    }

    /** Android's question for the approximate location. Turned down for good, Android does not ask again: then the app's own page in the phone's settings. */
    static void ask(android.app.Activity a) {
        boolean asked = Store.prefs(a).getBoolean(K_ASKED, false);
        if (asked && !a.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            try {
                a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", a.getPackageName(), null)));
            } catch (RuntimeException e) {
                CrashLog.note(a, "sky settings", e);
            }
            return;
        }
        Store.prefs(a).edit().putBoolean(K_ASKED, true).apply();
        a.requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
    }

    static boolean allowed(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /** The place is known (and may still be used: taking the permission back forgets it). */
    static boolean placed(Context c) {
        return allowed(c) && state(c).contains(LAT);
    }

    /** Forgets the place and the forecast. */
    static void forget(Context c) {
        state(c).edit().clear().apply();
        touch(c);
    }

    private static void touch(Context c) {
        Store.prefs(c).edit().putLong(K_TOUCH, System.currentTimeMillis()).apply();
    }

    /** The sky at {@code now}, or null when the wallpapers do not follow it. Never throws. */
    static SkyNow now(Context c, long now) {
        try {
            if (!on(c)) return null;
            java.util.TimeZone tz = java.util.TimeZone.getTimeZone(Store.zone());
            SharedPreferences p = state(c);
            if (!placed(c)) {
                double[] g = SunTimes.guess(tz);
                return SkyNow.at(now, tz, g[0], g[1]);
            }
            return SkyNow.at(now, tz, p.getFloat(LAT, 0f), p.getFloat(LON, 0f)).weather(p.getString(HOURS, ""), now);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** "Rain 20°", or null when the weather is not known or not wanted on the home screen. */
    static String text(Context c, SkyNow s) {
        if (s == null || !s.known || !words(c)) return null;
        return Lang.tr(SkyNow.WORDS[s.weather]) + " " + SkyNow.degrees(s.temp, Locale.getDefault().getCountry(), Store.zone().getId());
    }

    /** When the forecast in use was fetched (0 for never). */
    static long fetchedAt(Context c) {
        return state(c).getLong(FETCHED, 0);
    }

    // ------------------------------------------------------------------ the place

    /** Whether the location of the whole phone is switched off. */
    static boolean phoneOff(Context c) {
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        try {
            return lm == null || (Build.VERSION.SDK_INT >= 28 ? !lm.isLocationEnabled() : !lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** A screen of the app has come up: looks where the phone is when that is due, then fetches the forecast when that is due. */
    static void onScreen(Context ctx) {
        final Context c = ctx.getApplicationContext();
        try {
            if (!on(c) || !allowed(c)) {
                if (state(c).contains(LAT)) forget(c);   // switched off, or the permission was taken back
                return;
            }
            long at = state(c).getLong(PLACED, 0), now = System.currentTimeMillis();
            // the last try failed (no internet, say): somebody looking at the app does not wait out the pause between the tries
            if (state(c).getInt(FAILS, 0) > 0 && Math.abs(now - state(c).getLong(TRIED, 0)) > MIN) state(c).edit().remove(NEXT).apply();
            if (now - at < PLACE_MS && now >= at) sync(c);
            else locate(c);
        } catch (RuntimeException e) {
            CrashLog.note(c, "sky", e);
        }
    }

    private static void locate(final Context c) {
        if (locating || !allowed(c)) return;
        final LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return;
        Location best = null;
        final java.util.List<String> ask = new java.util.ArrayList<>();
        String[] from = Build.VERSION.SDK_INT >= 31 ? new String[]{LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER}
                : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER};
        for (String f : from) {
            try {
                if (!lm.getAllProviders().contains(f)) continue;
                Location l = lm.getLastKnownLocation(f);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                if (!LocationManager.PASSIVE_PROVIDER.equals(f) && lm.isProviderEnabled(f)) ask.add(f);
            } catch (SecurityException | IllegalArgumentException e) {
                // the next one
            }
        }
        if (best != null) keep(c, best);
        if (best != null && System.currentTimeMillis() - best.getTime() < PLACE_MS || ask.isEmpty()) {
            sync(c);
            return;
        }
        locating = true;
        ask(c, lm, ask, 0);
    }

    /**
     * Asks the ways a phone knows its place one after the other until one answers: some phones have the quick ones switched off or without an
     * answer. The satellites are the last one, only from Android 12 on, where Android itself rounds their answer for an app like this.
     */
    private static void ask(final Context c, final LocationManager lm, final java.util.List<String> from, final int i) {
        if (i >= from.size()) {
            locating = false;   // no answer from any: go on with the place that is kept
            sync(c);
            return;
        }
        final boolean[] done = {false};
        final LocationListener one = new LocationListener() {
            @Override
            public void onLocationChanged(Location l) {
                if (done[0]) return;
                done[0] = true;
                try {
                    lm.removeUpdates(this);
                } catch (RuntimeException ignored) {
                    // it was asked for once only
                }
                if (l == null) {
                    ask(c, lm, from, i + 1);
                    return;
                }
                locating = false;
                keep(c, l);
                sync(c);
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onProviderDisabled(String provider) {
            }
        };
        try {
            if (Build.VERSION.SDK_INT >= 30) lm.getCurrentLocation(from.get(i), null, c.getMainExecutor(), l -> one.onLocationChanged(l));
            else lm.requestSingleUpdate(from.get(i), one, Looper.getMainLooper());
        } catch (SecurityException | IllegalArgumentException e) {
            one.onLocationChanged((Location) null);
            return;
        }
        MAIN.postDelayed(() -> one.onLocationChanged((Location) null), i + 1 < from.size() ? 10000L : 30000L);
    }

    private static void keep(Context c, Location l) {
        float lat = Math.round(l.getLatitude() * 10.0) / 10f, lon = Math.round(l.getLongitude() * 10.0) / 10f;
        if (Float.isNaN(lat) || Float.isNaN(lon) || Math.abs(lat) > 90f || Math.abs(lon) > 180f) return;
        SharedPreferences p = state(c);
        boolean had = p.contains(LAT);
        boolean moved = !had || Math.abs(p.getFloat(LAT, 0f) - lat) > MOVED || Math.abs(p.getFloat(LON, 0f) - lon) > MOVED;
        SharedPreferences.Editor e = p.edit().putFloat(LAT, lat).putFloat(LON, lon).putLong(PLACED, System.currentTimeMillis());
        if (moved) e.remove(HOURS).remove(NEXT).remove(FAILS);   // the forecast was for somewhere else
        e.apply();
        if (moved) touch(c);
    }

    // ------------------------------------------------------------------ the forecast

    /**
     * Fetches the forecast when it is due: about once an hour while the wallpaper or a screen of the app is seen, never otherwise. The minutes
     * differ from phone to phone, so they do not all ask at once. After a failure it waits longer each time.
     */
    static void sync(Context ctx) {
        final Context c = ctx.getApplicationContext();
        final SharedPreferences p = state(c);
        final long now = System.currentTimeMillis();
        long next = p.getLong(NEXT, 0);
        if (fetching || !on(c) || !placed(c) || now < next && next - now < 8 * HOUR) return;
        fetching = true;
        final float lat = p.getFloat(LAT, 0f), lon = p.getFloat(LON, 0f);
        new Thread(() -> {
            String hours = null;
            try {
                Map<String, String> head = new HashMap<>();
                head.put("Content-Type", "application/json");
                String ask = String.format(Locale.ROOT, "{\"lat\":%.1f,\"lon\":%.1f}", lat, lon);
                Http.Resp r = new Http.Url(8000, 10000).send("POST", InviteClient.BASE + "/v1/weather", head, ask.getBytes(StandardCharsets.UTF_8));
                if (r.code == 200 && r.body.length < 8192) hours = new org.json.JSONObject(r.text()).optString("hours", null);
            } catch (Exception e) {
                // no network, or the server is down: the last forecast is used as long as it lasts
            }
            final String got = hours != null && hours.length() > 10 ? hours : null;
            MAIN.post(() -> {
                fetching = false;
                long at = System.currentTimeMillis();
                SharedPreferences.Editor e = p.edit();
                if (got != null) e.putString(HOURS, got).putLong(FETCHED, at).putInt(FAILS, 0).putLong(NEXT, at + HOUR + (long) (Math.random() * 15 * MIN));
                else {
                    int f = Math.min(5, p.getInt(FAILS, 0) + 1);
                    e.putInt(FAILS, f).putLong(TRIED, at).putLong(NEXT, at + f * 15 * MIN + (long) (Math.random() * 5 * MIN));
                }
                e.apply();
                if (got != null) touch(c);
            });
        }, "sky").start();
    }
}
