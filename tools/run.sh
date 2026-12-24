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
at 1150
adb shell pm clear $P >/dev/null; go WelcomeActivity; sleep 5; shot n1 1; find_tap "Get started"; sleep 3; find_tap "Minimalist with routine"; sleep 1; find_tap "Continue"; sleep 4; shot n2 1
find_tap "Use Clean"; sleep 3; shot n3 1; pfd=$(adb shell "run-as $P cat shared_prefs/dinacharya.xml" | grep -o 'name="look_[a-z]*"[^/]*' | tr '\n' ';'); echo "@@NOTE saved $pfd"
adb shell pm clear $P >/dev/null; prefs "$(echo "$base" | sed 's/<boolean name="pro_owned"[^>]*>//')$(T 1 1 "$(D 5)")"; adb shell "run-as $P rm -f shared_prefs/pro.xml"; go ThemeActivity; sleep 4; shot c1 1
for k in 2 3 4; do adb shell input swipe 850 900 200 900 250; sleep 2; shot c$k 1; done
find_tap "Get Pro to use Twilight"; sleep 3; shot c5 1; adb shell input keyevent 4
prefs "$(echo "$base" | sed 's/<boolean name="pro_owned"[^>]*>//')$(T 0 1 "$(D 5)")"; adb shell "run-as $P rm -f shared_prefs/pro.xml"; go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 3; shot free_sun 1
w 1150 clear 21 0 1 5 s_h1
w 1930 clear 14 0 2 5 s_h2
w 1720 clear 19 3 1 5 m_h1
w 1930 clear 14 3 2 5 m_h2
at 1150; sky fair 21
for d in 0 3; do prefs "$base$(T $d 1 "$(D 5)")"; go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 3; shot p${d}_home 1; find_tap Routine; sleep 3; shot p${d}_routine 1; find_tap Insights; sleep 3; shot p${d}_insights 1; adb shell input tap 960 2070; sleep 3; shot p${d}_settings 1; go AlarmActivity $A; sleep 4; shot p${d}_alarm 1; done
prefs "$base$(T 0 2 "$(D 5)")"; go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 3; shot p0d_home 1; find_tap Routine; sleep 3; shot p0d_routine 1
adb shell "run-as $P cat files/problems.log" | cut -c1-900 | head -20 | sed 's/^/@@NOTE /'
