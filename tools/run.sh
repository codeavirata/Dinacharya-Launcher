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
K() { echo "<int name=\"look_colour_$1\" value=\"$2\" />"; }
at 1150; sky fair 21
for k in 1 2 3 4 5 6 7; do home 1 1 5 "$(K 1 $k)"; shot c${k}_l 1; done
for k in 3 4 5 7; do home 1 2 5 "$(K 1 $k)"; shot c${k}_d 1; done
for k in 0 3 4 5 6; do home 2 1 5 "$(K 2 $k)"; shot t${k}_l 1; done
home 2 2 5 "$(K 2 4)"; shot t4_d 1
tour() { go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 3; shot $1_home 1; find_tap Routine; sleep 3; shot $1_routine 1; find_tap Insights; sleep 3; shot $1_insights 1; adb shell input tap 960 2070; sleep 3; shot $1_settings 1; go AlarmActivity $A; sleep 4; shot $1_alarm 1; }
prefs "$base$(T 1 1 "$(D 5)$(K 1 4)")"; tour m
prefs "$base$(T 2 1 "$(D 5)$(K 2 3)")"; tour p
prefs "$base$(T 1 2 "$(D 5)$(K 1 5)")"; tour o
# the circles, by hand
free="$(echo "$base" | sed 's/<boolean name="pro_owned"[^>]*>//')"
prefs "$free$(T 1 1 "$(D 5)")"; adb shell "run-as $P rm -f shared_prefs/pro.xml"; go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity --es open look; sleep 3; up 1000; shot a1 1; find_tap "Teal"; sleep 4; shot a2 1; find_tap "Maroon"; sleep 3; shot a3 1; adb shell input keyevent 4; sleep 1; go LauncherActivity; sleep 3; shot a4 1
prefs "$free$(T 1 1 "$(D 5)")<string name=\"app_mode\">simple</string>"; adb shell "run-as $P rm -f shared_prefs/pro.xml"; go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 2; adb shell input tap 900 2070; sleep 3; shot a5 1; find_tap "Theme colour"; sleep 3; shot a6 1
adb shell "run-as $P cat files/problems.log" | cut -c1-900 | grep -v "consent\|gms\|android\." | head -20 | sed 's/^/@@NOTE /'
