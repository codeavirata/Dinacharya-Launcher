at() { adb shell "date 1127${1}2026.00"; sleep 1; }
D() { echo "<int name=\"day_style\" value=\"$1\" />"; }
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton; sleep 8
find_tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"[^\"]*$1\"" | grep -o 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' '); set -- $b; echo "@@NOTE tap at $b"; [ -n "$4" ] && tap $((($1+$3)/2)) $((($2+$4)/2)); }
# $1 design, $2 mode, $3 home look, $4 more prefs
home() { prefs "$base$(T $1 $2 "$(D $3)$4")"; go MainActivity; sleep 5; adb shell input keyevent 4; go LauncherActivity; sleep 3; }
look() { prefs "$base$(T $1 $2 "$(D $3)")"; go MainActivity; sleep 5; adb shell input keyevent 4; sleep 1; go MainActivity --es open look; sleep 2; }
lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
adb shell pm grant $P android.permission.ACCESS_COARSE_LOCATION 2>&1 | sed 's/^/@@NOTE grant /'
# sky WORD DEGREES: the weather of this hour in New Delhi, as if just fetched ("sky none": no weather)
sky() { adb shell am force-stop $P; n=$(adb shell date +%s | tr -d '\r'); s=$((n-n%3600)); hrs=""; for i in -1 0 1 2 3; do hrs="$hrs$((s+i*3600)),$1,$2;"; done; [ "$1" = none ] && hrs=""
printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><float name=\"lat\" value=\"28.6\" /><float name=\"lon\" value=\"77.2\" /><long name=\"placed_at\" value=\"${n}000\" /><long name=\"fetched_at\" value=\"${n}000\" /><long name=\"next_at\" value=\"$((n+36000))000\" /><string name=\"hours\">$hrs</string></map>" > k.xml; adb push k.xml /data/local/tmp/k.xml >/dev/null; adb shell "run-as $P sh -c 'mkdir -p shared_prefs; cat > shared_prefs/sky_state.xml' < /data/local/tmp/k.xml"; }
# w HHMM word degrees design mode look name
w() { at $1; sky $2 $3; home $4 $5 $6; shot $7 1; }
w 0655 clear 9 2 1 5 t_1
w 1150 fair 21 2 1 5 t_2
w 1640 clear 21 2 1 5 t_3
w 1930 clear 14 2 2 5 t_4
w 1930 clear 14 1 1 1 d_1
w 2030 clear 14 1 1 1 d_2
w 1930 clear 14 1 1 2 s_1
w 1930 cloudy 14 1 2 2 s_2
w 1930 clear 14 2 1 5 t_5
w 1930 clear 14 0 1 5 su_n
w 1930 clear 14 1 1 5 cl_n
# the real wallpaper, and the lock screen
kprefs() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$1</map>" > p.xml; adb push p.xml /data/local/tmp/p.xml >/dev/null; pid=$(adb shell pidof $P | tr -d '\r'); adb shell "run-as $P sh -c 'cat > shared_prefs/dinacharya.xml' < /data/local/tmp/p.xml"; adb shell kill -9 $pid; sleep 13; }
lock() { adb shell input keyevent 223; sleep 2; adb shell input keyevent 224; sleep 3; }
lk() { kprefs "$base$(T $2 $3 "$(D $4)$5")"; lock; shot $1 1; }
at 1320; sky rain 18; adb shell locksettings set-disabled false >/dev/null
simple="<string name=\"app_mode\">simple</string>"
prefs "$base$(T 1 1 "$(D 4)")"; go MainActivity; sleep 7; find_tap "Set wallpaper"; sleep 2; find_tap "Home screen and lock screen"; sleep 5
adb shell cmd package set-home-activity $P/$C.LauncherActivity | sed 's/^/@@NOTE /'
lk lk_sun 1 1 4; lk lk_cl 1 1 5; lk lk_su 0 2 5; lk lk_tw 2 1 5
adb shell input swipe 540 1900 540 400 150; sleep 2; shot un_tw 1
kprefs "$base$(T 1 1 "$(D 5)")$simple"; lock; shot lk_sm 1; adb shell input swipe 540 1900 540 400 150; sleep 2; shot un_sm 1
go MainActivity; sleep 4; shot sm_a 1; find_tap "Sun and weather"; sleep 2; shot sm_b 1; up 1200; shot sm_c 1; find_tap "Sun and weather"; sleep 2; shot sm_d 1
adb shell "run-as $P cat files/problems.log" | cut -c1-900 | head -40 | sed 's/^/@@NOTE /'
