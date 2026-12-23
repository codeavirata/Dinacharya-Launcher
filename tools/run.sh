at() { adb shell "date 1127${1}2026.00"; sleep 1; }
D() { echo "<int name=\"day_style\" value=\"$1\" />"; }
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton; sleep 8
find_tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"[^\"]*$1\"" | grep -o 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' '); set -- $b; echo "@@NOTE tap at $b"; [ -n "$4" ] && tap $((($1+$3)/2)) $((($2+$4)/2)); }
# $1 design, $2 mode, $3 home look, $4 more prefs
home() { prefs "$base$(T $1 $2 "$(D $3)$4")"; go MainActivity; sleep 5; adb shell input keyevent 4; go LauncherActivity; sleep 3; }
look() { prefs "$base$(T $1 $2 "$(D $3)")"; go MainActivity; sleep 5; adb shell input keyevent 4; sleep 1; go MainActivity --es open look; sleep 2; }
lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
at 1126
adb shell locksettings set-disabled false | sed 's/^/@@NOTE /'
look 1 1 0; tap 540 413; sleep 1; up 500; up 400; shot lk_set 2
prefs "$base$(T 1 1 "$(D 4)")"; go MainActivity; sleep 7
find_tap "Set wallpaper"; sleep 2; find_tap "Home screen and lock screen"; sleep 5
adb shell cmd package set-home-activity $P/$C.LauncherActivity | sed 's/^/@@NOTE /'
# new settings without stopping the app (a stopped app loses its wallpaper): write them, then let the process start again
kprefs() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$1</map>" > p.xml; adb push p.xml /data/local/tmp/p.xml >/dev/null; pid=$(adb shell pidof $P | tr -d '\r'); adb shell "run-as $P sh -c 'cat > shared_prefs/dinacharya.xml' < /data/local/tmp/p.xml"; adb shell kill -9 $pid; sleep 13; }
lock() { adb shell input keyevent 223; sleep 2; adb shell input keyevent 224; sleep 3; }
lk() { kprefs "$base$(T $2 $3 "$(D $4)$5")"; lock; shot $1 1; }
adb shell input keyevent 3; sleep 3; shot lk_home 1
lock; shot lk_sun 1; adb shell dumpsys window | grep -i "isKeyguardShowing\|mShowingLockscreen\|mDreamingLockscreen" | head -3 | sed 's/^/@@NOTE /'
adb shell input swipe 540 1800 540 500 200; sleep 0.3; shot lk_open0 0; shot lk_open 3
lk lk_line 1 1 3; adb shell dumpsys wallpaper | grep -i "mWallpaperComponent" | head -2 | sed 's/^/@@NOTE /'
lk lk_flat 1 1 0; lk lk_s 0 1 5; lk lk_c 1 1 5; lk lk_t 2 1 5; lk lk_cd 1 2 5; lk lk_day 1 1 1; lk lk_scen 1 1 2
at 2233; lk lk_sleep 1 0 5; at 1126
keep=$base; base=$(echo "$keep" | sed 's/top=8/top=8\&#10;lock=0/'); lk lk_off 1 1 4; base=$keep
