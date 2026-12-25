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
K() { echo "<int name=\"look_colour_$1\" value=\"$2\" />"; }
N=$(ls -d /opt/hostedtoolcache/node/2[2-9]*/x64/bin/node 2>/dev/null | tail -1); [ -z "$N" ] && N=$(which node); echo "@@NOTE node $N $($N -v)"
$N tools/circled.mjs > /tmp/circled.log 2>&1 & sleep 5; . /tmp/circle.env; echo "@@NOTE circle $CODE"
circ() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$1</map>" > ci.xml; adb push ci.xml /data/local/tmp/ci.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/circle.xml' < /data/local/tmp/ci.xml"; }
inn() { circ "<string name=\"session\">$ME</string><string name=\"name\">Asg</string>"; }
open_() { go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity --es open circle; sleep 5; }
at 1200; sky none 0; lang en
adb shell pm grant $P android.permission.POST_NOTIFICATIONS 2>/dev/null
prefs "$base$(T 1 1 "$(D 5)")"; inn; prefs "$base$(T 1 1 "$(D 5)")"; inn; open_; shot list 1
go MainActivity; find_tap Home; sleep 5; shot home 1
adb shell am start -n $P/app.dinacharya.wallpaper.MainActivity --es open circle >/dev/null; sleep 5; find_tap "UPSC 2027 friends"; sleep 5; find_tap Live; sleep 3; shot live 1
up 900; sleep 1; find_tap "Join live study"; sleep 3; shot ask 1; find_tap "Show it"; sleep 6; shot long 1; find_tap "50 minutes"; sleep 6; adb shell input swipe 540 700 540 1900 300; sleep 2; shot on 1; up 900; shot on2 1
adb shell cmd statusbar expand-notifications; sleep 3; shot note 1; find_tap "Take a break"; sleep 4; shot note2 1; adb shell cmd statusbar collapse; sleep 2
adb shell input swipe 540 700 540 1900 300; sleep 32; shot brk 1; up 900; find_tap "Back to study"; sleep 5; find_tap Finish; sleep 5; shot fin 1
find_tap "Plan a session for later"; sleep 2; shot plan 1; find_tap "25 min study, 5 min break, 4 rounds"; sleep 2; shot when 1; find_tap "In 30 minutes"; sleep 7; adb shell input swipe 540 700 540 1900 300; sleep 1; shot sess 1
find_tap Members; sleep 2; up 1300; find_tap "What I share"; sleep 2; shot share 1; adb shell input keyevent 4; adb shell input keyevent 4; sleep 2
adb shell am start -n $P/app.dinacharya.wallpaper.MainActivity --es open circle >/dev/null; sleep 4; find_tap "Evening batch"; sleep 5; find_tap Live; sleep 3; shot tog 1; find_tap "Join this session"; sleep 4; find_tap "Show it"; sleep 8; shot tog2 1; adb shell cmd statusbar expand-notifications; sleep 3; shot note3 1; adb shell cmd statusbar collapse
adb shell dumpsys alarm | grep -A3 "CircleLive" | grep -iE "tag|when|type" | head -6 | sed 's/^/@@NOTE alarm /'
for x in "2 1 t" "3 2 m"; do set -- $x; prefs "$base$(T $1 $2 "$(D 5)")"; inn; open_; find_tap "UPSC 2027 friends"; sleep 5; find_tap Live; sleep 3; shot $3_live 1; done
grep -E "/live|/session|/share" /tmp/circled.log | sed 's/^/@@NOTE srv /'; echo "@@NOTE srv total $(wc -l < /tmp/circled.log)"
adb shell "run-as $P cat files/problems.log" | cut -c1-900 | grep -v "consent\|gms\|android\." | head -20 | sed 's/^/@@NOTE /' 
