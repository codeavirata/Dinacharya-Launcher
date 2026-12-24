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
adb shell cmd location set-location-enabled true
pf() { adb shell "run-as $P cat shared_prefs/dinacharya.xml" | grep -o '[^<]*name="\(app_mode\|setup_done\|setup_begun\|tour_done\|features_chosen\|setup_done_at\)"[^<]*' | tr '\n' ';' | sed "s/^/@@NOTE $1 /"; echo; }
top() { adb shell dumpsys activity activities | grep -m1 -i "ResumedActivity" | sed "s/^/@@NOTE top $1 /"; }
# A: a new phone, Minimalist only first
adb shell pm clear $P >/dev/null; go WelcomeActivity; sleep 5; shot a01 1
find_tap "Get started"; sleep 2; shot a02 1; find_tap "Minimalist only"; sleep 1; find_tap "Continue"; sleep 3; shot a03 1
for t in "Use this theme" "Continue" "Use Sunrise"; do find_tap "$t"; done; sleep 3; shot a04 1
for t in "Use this wallpaper" "Continue"; do find_tap "$t"; done; sleep 4; shot a05 1; pf simple; top simple
find_tap "Not now"; sleep 3; shot a06 1; find_tap "Skip this one"; sleep 3; shot a07 1; find_tap "Use my approximate location"; sleep 3; shot a08 1
find_tap "While using the app"; sleep 4; shot a09 1; find_tap "Done"; sleep 4; shot a10 1; adb shell input keyevent 4; sleep 2; shot a11 1; top dash
go MainActivity; sleep 3; find_tap "Settings"; sleep 2; find_tap "Style"; sleep 1; adb shell uiautomator dump /sdcard/u.xml >/dev/null; shot a12 1; find_tap "Minimalist only · A calm wallpaper and a quiet home screen"; sleep 2; shot a13 1
adb shell "input tap 540 860"; sleep 2; shot a14 1; find_tap "Switch"; sleep 4; shot a15 1; pf switched; top switched
find_tap "Day alarms"; sleep 1; shot a16 0; find_tap "Set up 1 feature"; sleep 3; shot a17 1; find_tap "Allow notifications"; sleep 2; shot a18 1
# B: somebody who switched in the older version
prefs "$base" ; adb shell "run-as $P sed -i 's/.*setup_begun.*//' shared_prefs/dinacharya.xml"; pf raw
small='<boolean name="setup_done" value="true" /><boolean name="tour_done" value="true" /><string name="app_mode">routine</string><int name="look_design" value="1" /><int name="look_mode" value="1" /><int name="features_chosen" value="8" />'
adb shell pm revoke $P android.permission.ACCESS_COARSE_LOCATION
prefs "$small"; go WelcomeActivity; sleep 6; shot b1 1; pf older; top older
# C: the card on Home
adb shell pm clear $P >/dev/null; prefs "$base$(T 1 1 "$(D 5)")"; go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 3; shot c1 1; up 700; shot c2 1; top c
prefs "$base$(T 1 1 "$(D 5)")<string name=\"app_mode\">simple</string>"; go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 3; shot c3 1; find_tap "Not now"; sleep 2; shot c4 1
adb shell "run-as $P cat files/problems.log" | cut -c1-900 | head -40 | sed 's/^/@@NOTE /'
