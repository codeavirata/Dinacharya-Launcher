at() { adb shell "date 1127${1}2026.00"; sleep 1; }
D() { echo "<int name=\"day_style\" value=\"$1\" />"; }
adb shell cmd overlay enable com.android.internal.systemui.navbar.threebutton; sleep 4
look() { prefs "$base$(T $1 $2 "$(D $3)$4")"; go MainActivity; sleep 3; go LauncherActivity; sleep 1; go MainActivity; sleep 1; go LauncherActivity; }
# by day
look 2 0 3; shot day_fluid 4; look 2 0 4; shot day_arc 4; look 2 0 5; shot day_theme 4
prefs "$base$(T 2 0 "$(D 3)")"; go MainActivity --es open look; sleep 1; shot ap1 4; up 700; shot ap2 1; up 700; shot ap3 1
adb shell input swipe 540 700 540 1500 300; sleep 1
prefs "$base$(T 0 0 "$(D 5)")"; go MainActivity --es open look; sleep 1; shot s_ap1 4; up 900; shot s_ap2 1
prefs "$base$(T 1 0 "$(D 5)")"; go MainActivity --es open look; shot c_ap1 4
dash; tap 972 2180; sleep 1; shot menu 2
# an hour before bedtime (20:45)
at 1944; look 2 0 3; shot eve_before 4; at 1946; look 2 0 3; shot eve_fluid 4; go MainActivity; shot eve_app 4; look 2 0 0; shot eve_simple 4; look 2 0 1; shot eve_sky 4; look 0 0 5; shot eve_sunrise 4; look 2 1 3; shot eve_light 4
at 1944; look 2 0 3; sleep 125; shot eve_turns 1
# in the Sleep slot
at 2233; look 2 0 3; shot night_sleep 6; go MainActivity; shot night_app 4
look 2 0 3 "<int name=\"sleep_screen\" value=\"0\" />"; shot night_off 4
prefs "$base$(T 2 1 "$(D 3)")"; go MainActivity --es open look; sleep 1; up 1100; shot mode0 1
adb shell uiautomator dump /sdcard/u.xml >/dev/null; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep 'text="[^"]*Dark"' | grep -o 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' '); set -- $b; echo "@@NOTE dark at $b"; tap $((($1+$3)/2)) $((($2+$4)/2)); shot mode1 4; go LauncherActivity; shot mode2 4
# the live wallpaper itself
prefs "$base$(T 2 0 "$(D 3)")"; go MainActivity; sleep 3
adb shell am start -a android.service.wallpaper.CHANGE_LIVE_WALLPAPER --ecn android.service.wallpaper.extra.LIVE_WALLPAPER_COMPONENT $P/$C.PosterWallpaperService; shot wp1 5; tap 510 2238; shot wp2 3; tap 540 2100; sleep 4; go LauncherActivity; shot wp_night 5
at 1046; adb shell input keyevent 3; sleep 2; go LauncherActivity; shot wp_day 5
adb shell dumpsys wallpaper | grep -i "mWallpaperComponent\|component=" | head -4 | sed 's/^/@@NOTE /'
