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
at 1200; sky none 0
cnt() { echo "@@NOTE srv $1: $(grep -c 'circle/' /tmp/circled.log)"; }
prefs "$base$(T 1 1 "$(D 5)")"; inn; open_; cnt opened; sleep 75; cnt "after 75 s idle"
find_tap "UPSC 2027 friends"; sleep 5; shot rank 1; find_tap Members; sleep 2; shot mem 1; up 1200; sleep 1; find_tap "Report this circle"; sleep 2; shot rep 1; adb shell input keyevent 4; sleep 1; adb shell input keyevent 4; sleep 2
adb shell am start -W -a android.intent.action.VIEW -d "dinacharya://circle/$CODE" $P | grep -i error; sleep 5; shot link 1; adb shell input keyevent 4; sleep 1
find_tap "Your Circle account"; sleep 2; shot acc 1; adb shell input keyevent 4; sleep 1
find_tap Settings; sleep 3; find_tap "Your days, safe in Google Drive"; sleep 3; shot back 1; adb shell input keyevent 4; sleep 2; shot back2 1
free="$(echo "$base" | sed 's/<boolean name="pro_owned"[^>]*>//')"
prefs "$free$(T 1 1 "$(D 5)")"; adb shell "run-as $P rm -f shared_prefs/pro.xml"; inn; open_; find_tap "Create a circle"; sleep 3; shot make 1; adb shell input tap 540 1750; adb shell input text "Mornings"; adb shell input keyevent 111; sleep 1; find_tap Create; sleep 5; shot pro 1; cnt "after create"
prefs "$base$(T 1 1 "$(D 5)")<string name=\"app_mode\">simple</string>"; go MainActivity; sleep 5; adb shell input keyevent 4; go MainActivity; sleep 2; shot simple 1; adb shell am start -W -a android.intent.action.VIEW -d "dinacharya://circle/$CODE" $P; sleep 4; shot simple2 1
lang hi; prefs "$base$(T 1 1 "$(D 5)")"; circ ""; open_; shot h_in 1; inn; prefs "$base$(T 1 1 "$(D 5)")"; inn; open_; shot h_list 1; find_tap "UPSC 2027 friends"; sleep 5; shot h_rank 1; adb shell input tap 780 440; sleep 2; shot h_mem 1; up 1200; adb shell input tap 540 1560; sleep 2; shot h_share 1
sed 's/^/@@NOTE srv /' /tmp/circled.log | sort | uniq -c | head -30
