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
prefs "$base$(T 1 1 "$(D 4)")"; go MainActivity; sleep 7
find_tap "Set wallpaper"; sleep 2; find_tap "Home screen and lock screen"; sleep 5
adb shell cmd package set-home-activity $P/$C.LauncherActivity | sed 's/^/@@NOTE /'
# new settings without stopping the app (a stopped app loses its wallpaper): write them, then let the process start again
kprefs() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$1</map>" > p.xml; adb push p.xml /data/local/tmp/p.xml >/dev/null; pid=$(adb shell pidof $P | tr -d '\r'); adb shell "run-as $P sh -c 'cat > shared_prefs/dinacharya.xml' < /data/local/tmp/p.xml"; adb shell kill -9 $pid; sleep 13; }
lock() { adb shell input keyevent 223; sleep 2; adb shell input keyevent 224; sleep 3; }
lk() { kprefs "$base$(T $2 $3 "$(D $4)$5")"; lock; shot $1 1; }
todo="<string name=\"todos\">2026-11-27&#9;S6&#9;0&#9;Read chapter 4&#10;2026-11-27&#9;S6&#9;1&#9;Note the articles&#10;</string>"
adb shell settings put secure lock_screen_show_notifications 0
adb shell input keyevent 3; sleep 3
adb shell settings put secure lock_screen_show_notifications 1
frames() { adb shell input swipe 540 1900 540 400 150; for n in 1 2 3 4 5 6; do shot $1_$n 0; done; sleep 3; shot $1_end 0; }
say() { echo "@@NOTE == $1"; adb shell dumpsys wallpaper | grep -i "mWallpaperComponent\|mInfo\|mEngine" | head -4 | sed 's/^/@@NOTE /'; }
for look in "sun 1 1 4" "flat 1 1 0" "clean 1 1 5" "sunr 0 1 5" "twi 2 1 5"; do set -- $look; nm=$1; kprefs "$base$(T $2 $3 "$(D $4)")"; adb shell input keyevent 3; sleep 2; lock; shot ul_${nm}_lock 1; frames ul_$nm; say $nm; lock; frames ul_${nm}b; done
adb shell "run-as $P cat files/problems.log" | cut -c1-900 | head -40 | sed 's/^/@@NOTE /'
