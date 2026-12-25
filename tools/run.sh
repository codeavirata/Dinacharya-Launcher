at() { adb shell "date 1127${1}2026.00"; sleep 1; demo $1; }
demo() { adb shell settings put global sysui_demo_allowed 1; for x in "enter" "clock -e hhmm $1" "battery -e level 100 -e plugged false" "network -e wifi show -e level 4 -e fully true" "network -e mobile show -e datatype none -e level 4 -e fully true" "notifications -e visible false" "status -e volume hide -e bluetooth hide -e location hide -e alarm hide -e mute hide"; do adb shell am broadcast -a com.android.systemui.demo -e command $x >/dev/null; done; }
D() { echo "<int name=\"day_style\" value=\"$1\" />"; }
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural; sleep 8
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

shot() { sleep ${2:-2}; adb exec-out screencap -p > s.png; convert s.png -quality 93 -sampling-factor 4:4:4 s.jpg; echo "@@SHOT $1"; base64 -w 4000 s.jpg | sed 's/^/@@B /'; echo "@@END"; }
# three sample apps with everyday names, so that no real brand is in a store picture
BT=$(ls -d $ANDROID_HOME/build-tools/* | tail -1); AJ=$(ls $ANDROID_HOME/platforms/*/android.jar | tail -1)
keytool -genkeypair -keystore k.jks -storepass sample1 -keypass sample1 -alias k -dname CN=sample -keyalg RSA -validity 3000 2>/dev/null
app() { rm -rf x; mkdir -p x/res/drawable; printf '%s' "<vector xmlns:android=\"http://schemas.android.com/apk/res/android\" android:width=\"48dp\" android:height=\"48dp\" android:viewportWidth=\"48\" android:viewportHeight=\"48\"><path android:fillColor=\"$3\" android:pathData=\"M24,2a22,22 0,1 0,0.01 0z\"/><path android:fillColor=\"#ffffff\" android:pathData=\"$4\"/></vector>" > x/res/drawable/i.xml
printf '%s' "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\"com.sample.$1\" android:versionCode=\"1\" android:versionName=\"1\"><uses-sdk android:minSdkVersion=\"26\" android:targetSdkVersion=\"33\"/><application android:hasCode=\"false\" android:label=\"$2\" android:icon=\"@drawable/i\"><activity android:name=\"com.sample.$1.A\" android:exported=\"true\"><intent-filter><action android:name=\"android.intent.action.MAIN\"/><category android:name=\"android.intent.category.LAUNCHER\"/></intent-filter></activity></application></manifest>" > x/M.xml
$BT/aapt2 compile --dir x/res -o x/r.zip && $BT/aapt2 link -I $AJ --manifest x/M.xml -o x/u.apk x/r.zip && $BT/zipalign -f 4 x/u.apk x/a.apk && $BT/apksigner sign --ks k.jks --ks-pass pass:sample1 x/a.apk && adb install -r x/a.apk 2>&1 | tail -1 | sed "s/^/@@NOTE app $1 /"; }
app videos Videos '#D6453D' 'M19,14l16,10l-16,10z'; app games Games '#6B4FD8' 'M14,18h20v12h-20z'; app music Music '#1E8E5A' 'M20,14h12v4h-8v14h-4z'
adb push tools/history /data/local/tmp/hist >/dev/null; adb shell chmod -R 755 /data/local/tmp/hist
hist() { adb shell "run-as $P sh -c 'rm -rf files/history; mkdir -p files; cp -r /data/local/tmp/hist files/history'"; }
adb shell cmd package set-home-activity $P/$C.LauncherActivity | sed 's/^/@@NOTE /'
adb shell "cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER" | grep / | tr -d '\r' | tr '\n' ' ' | sed 's/^/@@NOTE apps /'; echo
adb shell pm grant $P android.permission.POST_NOTIFICATIONS 2>/dev/null; adb shell pm grant $P android.permission.ACCESS_COARSE_LOCATION 2>/dev/null
ms() { echo $(( $(TZ=Asia/Kolkata date -d "2026-11-27 $1" +%s) * 1000 )); }

dump() { rm -f u.xml; adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml u.xml >/dev/null 2>&1; }
ft() { dump; q=$(python3 tools/ui.py "$1" $2) || { echo "@@NOTE MISS $1"; return 1; }; tap $q; sleep ${3:-2}; }
down() { adb shell input swipe 540 1680 540 560 900; sleep 1; }
seek() { for k in 1 2 3 4 5 6 7; do dump; if q=$(python3 tools/ui.py "$1"); then set -- "$1" $q; if [ $3 -gt 1950 ]; then adb shell input swipe 540 1500 540 1000 700; sleep 1; dump; q=$(python3 tools/ui.py "$1"); fi; tap $q; sleep 2; return 0; fi; down; done; echo "@@NOTE MISS $1"; return 1; }
back() { adb shell input keyevent 4; sleep 1; }
# pg name most: this screen, and the rest of it as one scrolls down
pg() { shot $1 1; cp s.png p0.png; j=2; while [ $j -le ${2:-4} ]; do down; adb exec-out screencap -p > s.png; d=$(compare -metric AE -fuzz 4% s.png p0.png null: 2>&1 | cut -d. -f1 | cut -d' ' -f1); [ "${d:-0}" -lt 20000 ] 2>/dev/null && break; shot $1-$j 0; cp s.png p0.png; j=$((j+1)); done; }
main() { adb shell am force-stop $P; prefs "$base$(T 1 1 "$(D 5)")$1"; go MainActivity; sleep 6; back; go MainActivity; sleep 3; }
adb shell settings put secure immersive_mode_confirmations confirmed; adb shell "run-as $P rm -f shared_prefs/circle.xml"; hist
alarm() { go AlarmActivity --ei kind $1 --ei src $2 --es title "$3" --ei blockKind $4 --es day 2026-11-27 --el slotStart $(ms $5) --el slotEnd $(ms $6) --el time $(ms $5) $7 $8 $9; sleep 3; }
case $PART in
1) :

# ---------- first run
at 1012; adb shell pm clear $P >/dev/null; adb shell pm grant $P android.permission.POST_NOTIFICATIONS; adb shell appops set $P GET_USAGE_STATS allow; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null
go MainActivity; sleep 7; for n in 01 02 03 04 05 06 07 08 09 10 11 12 13 14 15 16; do shot first-$n 1; dump; hit=0; for w in "Get started" "Use Clean" "Continue" "Skip this one" "Next" "Finish" "Done" "Not now" "Start"; do if q=$(python3 tools/ui.py "$w"); then echo "@@NOTE first $n $w"; tap $q; hit=1; break; fi; done; [ $hit = 0 ] && break; sleep 3; done
# ---------- the looks of the home screen
hist; sky none 0
w 1012 fair 24 1 1 5 home-clean; w 1012 fair 24 1 1 0 home-timeline; w 1012 fair 24 1 1 3 home-fluid-horizon; w 1012 fair 24 1 1 4 home-sun-arc; w 1012 fair 24 1 1 1 home-day-sky; w 1012 fair 24 1 1 2 home-scenic
sky none 0; at 1012; home 1 1 5; tap 540 1080; shot home-slot-card 3; back; go LauncherActivity; sleep 2; up 500; sleep 1; shot app-list 1; dump; q=$(python3 tools/ui.py "Camera"); [ -n "$q" ] && adb shell input swipe $q $q 900; shot app-menu 2; back; back
go LauncherActivity; sleep 1; adb shell input swipe 540 1700 541 1701 1000; shot home-long-press 2; back
echo; at 2215; adb push tools/sleep.txt /data/local/tmp/sl.txt >/dev/null; adb shell "run-as $P sh -c 'cat /data/local/tmp/sl.txt >> files/history/events.log'"; home 1 1 5; shot home-sleep-screen 2; hist
# ---------- the Home tab and its sheets
at 1012; main; pg tab-home 5
for x in "Adjust time|sheet-adjust-time" "Change plan|sheet-change-plan" "To-do|sheet-to-do" "Break|sheet-break" "Finish|sheet-finish" "Day off|sheet-day-off" "Library mode|sheet-library-mode"; do main; seek "${x%|*}" && pg "${x#*|}" 2; done
main; ft Break; ft "Start the break" "" 4; shot home-on-a-break 1

;;
2) :

# ---------- the Routine tab
at 1012; main; ft Routine; sleep 2; pg tab-routine 4
main; ft Routine; ft "Maths practice"; pg routine-slot 3
main; ft Routine; ft "More"; shot routine-menu 1
for x in "Slots" "Templates" "Rename routine" "Days of this routine" "Time by type" "Activity types" "Share this routine" "Add rests" "Start of day" "How to edit slots" "Add a slot"; do main; ft Routine; ft More; if ft "$x"; then pg "routine-$(echo $x | tr 'A-Z ' 'a-z-')" 2; fi; done
main; ft Routine; ft "New routine"; pg routine-new 3
main; go MainActivity --es open plan; sleep 3; pg plan-the-day 3
# ---------- Insights
at 2106; main; ft Insights; sleep 3; pg tab-insights 5
main; ft Insights; for x in "Time and apps in each slot" "Phone use today" "Habits"; do seek "$x" && shot "insights-$(echo $x | tr 'A-Z ' 'a-z-')" 2; done
main; ft Insights; seek "Daily goals"; pg insights-goals 2
main; ft Insights; ft Analytics; sleep 2; for x in "Weekly Trends|insights-weekly" "Monthly|insights-monthly"; do ft "${x%|*}"; sleep 2; shot "${x#*|}" 1; done; ft Daily; pg insights-analytics 4
main; ft Insights; ft Reports; sleep 2; pg insights-reports 3
go ReportActivity --es day 2026-11-26; sleep 4; pg report-of-a-day 5; go PerformanceActivity; sleep 4; pg day-in-detail 4

;;
3) :

# ---------- Settings
at 1012; main; ft Settings; sleep 1; pg tab-settings 5
sett() { main; ft Settings; seek "$1" && { sleep 2; pg "$2" ${3:-4}; }; }
sett Style settings-style 1; sett Appearance settings-appearance 5; sett Backup settings-backup 3; sett "Home app" settings-home-app 2; sett Shortcut settings-shortcuts 2; sett "App list" settings-app-list 2; sett Alarms settings-alarms 5; sett Permissions settings-permissions 4; sett Language settings-language 2; sett "Feature guide" settings-feature-guide 5; sett "Help and problem report" settings-help 3; sett About settings-about 3; sett "Guided walkthrough" settings-walkthrough 1; sett "Invite friends" invite-friends 3
main; ft Settings; seek Appearance; ft Display; pg settings-display 3; ft "Sleep screen"; pg settings-sleep-screen 2
main; go ThemeActivity; sleep 4; pg theme-chooser 2
# ---------- Focus and locks
sed -i '/^R/d;/^G/d' tools/cfg/n.txt; printf 'R\tcom.sample.videos/com.sample.videos.A@0\t1\t0\t1\t0\nR\tcom.sample.games/com.sample.games.A@0\t2\t30\t1\t3\nG\tEntertainment\t540\t1200\t127\t0\t0\tcom.sample.music/com.sample.music.A@0\n' >> tools/cfg/n.txt
base=$(echo "$base" | sed "s|<string name=\"launcher\">.*</string>|<string name=\"launcher\">$(xml n | sed 's/[&|]/\\&/g')</string>|")
main; go LauncherSettingsActivity --ei section 1; sleep 3; pg focus-and-locks 5
for x in "Add a pause for an app" "Add a locked group" "Lock apps for a time" "Entertainment" "Videos" "Games" "Quiet mode" "Library mode" "How locks work"; do main; go LauncherSettingsActivity --ei section 1; sleep 2; if seek "$x"; then pg "focus-$(echo $x | tr 'A-Z ' 'a-z-')" 3; fi; done
openapp() { home 1 1 5; up 500; sleep 1; for k in 1 2 3 4; do dump; q=$(python3 tools/ui.py "$1") && break; up 400; done; [ -n "$q" ] && tap $q; sleep 2; }
openapp Videos; shot pause-countdown 0; openapp Games; shot pause-breathing 0; openapp Music; shot locked-app 1; ft "Break the lock"; shot locked-app-break 1
# ---------- alarms (Clean shows them dark at any hour)
main; at 0710; alarm 0 3 "Deep\ work" 0 07:10 09:10; shot alarm-slot 1; ft "Change plan"; shot alarm-change-plan 1; adb shell am force-stop $P
at 0530; alarm 0 0 "Wake\ up" 3 05:30 06:00 --ez wake true; shot alarm-wake-up 1; adb shell am force-stop $P
at 2130; alarm 1 19 Sleep 4 21:30 23:59 --el plannedBed $(ms 21:30); shot alarm-bedtime 1; adb shell am force-stop $P
at 1012; alarm 3 5 "Maths\ practice" 0 09:25 10:55; shot alarm-break-over 1; adb shell am force-stop $P; alarm 5 -1 Plan 0 10:12 10:20; shot alarm-plan-the-day 1; adb shell am force-stop $P
# ---------- Pro, first as someone who has it, then as someone who has not
main; go ProActivity; sleep 3; pg pro-owned 3; go CompareActivity; sleep 3; pg pro-compare 4
adb shell am force-stop $P; adb shell "run-as $P rm -f shared_prefs/pro.xml"; free=$(echo "$base" | sed 's|<boolean name="pro_owned" value="true" />||'); printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$free$(T 1 1 "$(D 5)")</map>" > f.xml; adb push f.xml /data/local/tmp/f.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/dinacharya.xml' < /data/local/tmp/f.xml"; go ProActivity; sleep 4; pg pro 4
# ---------- Monk mode
main; go ZenActivity --ez manual true; sleep 4; pg monk-start 2; ft Timer; ft "Enter Monk mode" "" 4; tap 900 2243; sleep 8; shot monk-timer 1; ft Hourglass "" 6; shot monk-hourglass 0; ft Candle "" 6; shot monk-candle 0

;;
4) :

# ---------- Minimalist only
simple='<string name="app_mode">simple</string>'
{ sed '/^R/d;/^G/d' tools/cfg/n.txt; echo "homeReady=1"; i=0; for x in "com.google.android.dialer/com.google.android.dialer.extensions.GoogleDialtactsActivity@0|Phone" "com.google.android.apps.messaging/com.google.android.apps.messaging.ui.ConversationListActivity@0|Messages" "com.android.camera2/com.android.camera.CameraLauncher@0|Camera" "com.sample.music/com.sample.music.A@0|Music"; do printf 'H\t%s\t%s\t%s\t\n' $i "${x%|*}" "${x#*|}"; i=$((i+1)); done; } > tools/cfg/m.txt
full="$base"; base=$(echo "$base" | sed "s|<string name=\"launcher\">.*</string>|<string name=\"launcher\">$(xml m | sed 's/[&|]/\\&/g')</string>|")
at 0940; sky fair 21; for s in dawn dunes mist sage lake night; do prefs "$base$(T 1 1 "$(D 5)")$simple<string name=\"calm_scene\">$s</string>"; go LauncherActivity; sleep 4; shot simple-home-$s 1; done
main "$simple"; go LauncherActivity; sleep 2; dump; q=$(python3 tools/ui.py Messages); adb shell input swipe $q $q 900; shot simple-name-menu 2; back; go LauncherActivity; up 500; shot simple-app-list 1
main "$simple"; pg simple-tab-home 3; main "$simple"; ft Backup; pg simple-tab-backup 3; main "$simple"; ft Settings; pg simple-tab-settings 4
go CalmGalleryActivity; sleep 4; shot simple-wallpapers 1; main "$simple"; ft Settings; seek "Sun and weather"; pg simple-sun-and-weather 2; main "$simple"; ft Settings; seek "Home screen apps"; pg simple-home-screen-apps 2
sky none 0; base="$full"
# ---------- Circle, against the real server code with sample people
N=$(ls -d /opt/hostedtoolcache/node/2[2-9]*/x64/bin/node 2>/dev/null | tail -1); [ -z "$N" ] && N=$(which node)
$N tools/circled.mjs > /tmp/circled.log 2>&1 & sleep 5; . /tmp/circle.env; echo "@@NOTE circle $CODE"
circ() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$1</map>" > ci.xml; adb push ci.xml /data/local/tmp/ci.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/circle.xml' < /data/local/tmp/ci.xml"; }
inn() { circ "<string name=\"session\">$ME</string><string name=\"name\">Asg</string>"; }
open_() { go MainActivity; sleep 6; back; adb shell am start -n $P/$C.MainActivity --es open circle >/dev/null; sleep 6; }
at 1200; main; ft Circle "" 3; pg circle-sign-in 3
prefs "$base$(T 1 1 "$(D 5)")"; inn; open_; pg circle-list 3; ft "Create a circle"; shot circle-create 1; back; ft "Join with a code"; shot circle-join 1; back
ft Home "" 5; shot circle-card-on-home 1; open_; ft "UPSC 2027 friends" "" 6; pg circle-ranking 3; ft Members; pg circle-members 3; seek "What I share"; pg circle-what-i-share 2; back; seek "Report this circle"; shot circle-report 1; back
open_; ft "UPSC 2027 friends" "" 6; ft Live "" 3; shot circle-live 1; ft "Join live study"; ft "Show it" "" 4; shot circle-live-length 1; find_tap "50 minutes"; sleep 7; shot circle-live-studying 1; adb shell cmd statusbar expand-notifications; sleep 3; shot circle-live-notification 1; adb shell cmd statusbar collapse; find_tap "Take a break"; sleep 7; shot circle-live-break 1; find_tap "Finish"; sleep 6; find_tap "Plan a session for later"; sleep 2; shot circle-live-plan 1
open_; ft "Evening batch" "" 6; ft Live "" 4; shot circle-live-session 1

;;
esac
adb shell "run-as $P cat files/problems.log" | cut -c1-500 | grep -v "consent\|gms\|android\." | head -12 | sed 's/^/@@NOTE /'
