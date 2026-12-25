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

ftl() { ft "$1" last "$2"; }
press() { dump; q=$(python3 tools/ui.py "$1" $2) || { echo "@@NOTE MISS $1"; return 1; }; echo "@@NOTE press $1 at $q"; adb shell input swipe $q $q 90; sleep 3; }
fling() { adb shell input swipe ${1:-60} 1650 ${1:-60} 650 260; sleep 2; }
rpg() { shot $1 1; cp s.png p0.png; j=2; while [ $j -le $2 ]; do fling $3; adb exec-out screencap -p > s.png; d=$(compare -metric AE -fuzz 4% s.png p0.png null: 2>&1 | cut -d. -f1 | cut -d' ' -f1); [ "${d:-0}" -lt 60000 ] 2>/dev/null && break; shot $1-$j 0; cp s.png p0.png; j=$((j+1)); done; }
rseek() { for k in 1 2 3 4 5 6 7 8; do dump; if q=$(python3 tools/ui.py "$1"); then set -- "$1" $q; if [ $3 -gt 1700 ]; then adb shell input swipe 60 1500 60 1000 500; sleep 1; dump; q=$(python3 tools/ui.py "$1"); fi; adb shell input swipe $q $q 90; sleep 2; return 0; fi; fling; done; echo "@@NOTE MISS $1"; return 1; }
case $PART in
5) :
at 1012; adb shell pm clear $P >/dev/null; adb shell pm grant $P android.permission.POST_NOTIFICATIONS; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null
walk() { for n in $(seq -w 1 $2); do shot $1-$n 1; dump; hit=0; for w in "Get started" "Use Clean" "Continue" "Skip for now" "Skip this one" "Next" "Finish" "Done" "Not now" "Skip" "OK"; do if q=$(python3 tools/ui.py "$w"); then echo "@@NOTE $1 $n $w"; tap $q; hit=1; break; fi; done; [ $hit = 0 ] && break; sleep 4; adb shell dumpsys activity activities | grep -m1 topResumed | grep -q MainActivity && { shot $1-end 2; break; }; done; }
go WelcomeActivity; sleep 5; walk first-start 24
hist; prefs "$base$(T 1 1 "$(D 5)")"; go TourActivity; sleep 5; walk tour 18
at 2106; hist; prefs "$base$(T 1 1 "$(D 5)")"
at 1012; main; seek "Your home screen"; shot home-your-home-screen 1; main; seek "Set up"; shot home-set-up 1
prefs "$base$(T 1 1 "$(D 5)")"; go SetupActivity --ez review true; sleep 4; pg setup-features 3
sky none 0; home 1 1 5; adb shell input swipe 540 1080 541 1081 1100; shot home-slot-quick-card 2
;;
6) :
at 1012; main; press Routine; rpg tab-routine 5
main; press Routine; sleep 3; press "Maths practice"; shot routine-slot-open 1; fling; shot routine-slot-open-2 1
main; press Routine; sleep 3; adb shell input swipe 400 1330 400 1330 90; sleep 3; shot routine-slot-b 1; tap 400 1330; shot routine-slot-c 2; ftl "Maths practice"; shot routine-slot-d 1
main; press Routine; sleep 3; press "New routine"; shot routine-new 1; pg routine-new-more 2
for x in "Time by type" "Activity types" "How to edit slots" "Add slot" "Templates"; do main; press Routine; sleep 2; if rseek "$x"; then shot "routine-$(echo $x | tr 'A-Z ' 'a-z-')" 2; fi; done
main; press Routine; adb shell input swipe 700 1330 120 1330 250; shot routine-swipe-delete 2; main; press Routine; adb shell input swipe 200 1330 900 1330 250; shot routine-swipe-add 2
at 2106; main; ft Insights; seek "Daily goals"; seek "New goal"; pg insights-new-goal 2; main; ft Insights; ft Reports; ft "Thu 26 Nov"; sleep 3; shot insights-one-day 1
adb shell "run-as $P rm -f shared_prefs/pro.xml"; free=$(echo "$base" | sed 's|<boolean name="pro_owned" value="true" />||'); printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$free$(T 1 1 "$(D 5)")</map>" > f.xml; adb push f.xml /data/local/tmp/f.xml >/dev/null; adb shell am force-stop $P; adb shell "run-as $P sh -c 'cat > shared_prefs/dinacharya.xml' < /data/local/tmp/f.xml"; go ProActivity; sleep 4; pg pro 3; go CompareActivity; sleep 3; pg pro-compare 2; for x in "Pauses" "Insights" "Routines and looks"; do ft "$x"; done; shot pro-compare-open 1
;;
7) :
at 1012; main; ft Settings; ftl Backup; sleep 2; pg tab-backup 3; ft Settings last; shot backup-settings 2; back; ft Restore; shot backup-restore 2; back; ft "Other ways to sign in"; shot backup-other-ways 2
main; ft Settings; ftl Style; shot settings-style 1; main; ft Settings; seek Appearance; ft "Sleep screen"; pg settings-sleep-screen 3; main; ft Settings; seek Appearance; seek "Clean"; sleep 2; shot settings-theme 1
sed -i '/^R/d;/^G/d' tools/cfg/n.txt; printf 'R\tcom.sample.videos/com.sample.videos.A@0\t1\t0\t1\t0\nR\tcom.sample.games/com.sample.games.A@0\t2\t30\t1\t3\nG\tEntertainment\t540\t1200\t127\t0\t0\tcom.sample.music/com.sample.music.A@0\n' >> tools/cfg/n.txt
base=$(echo "$base" | sed "s|<string name=\"launcher\">.*</string>|<string name=\"launcher\">$(xml n | sed 's/[&|]/\\&/g')</string>|")
fl() { main; go LauncherSettingsActivity --ei section 1 $2 $3 $4; sleep 3; }
fl; seek "App pauses"; pg focus-app-pauses 3; seek "Videos" ; shot focus-pause-edit 2; fl; seek "App pauses"; seek "Add a pause"; shot focus-pause-add 2; dump; ft "Files" && shot focus-pause-choose 2
fl; seek "Locked groups"; pg focus-locked-groups 3; seek "Entertainment"; pg focus-lock-edit 2; fl; seek "Locked groups"; seek "Lock apps for a time" ; shot focus-lock-now 2
fl; seek "Library and Quiet mode"; ft "Library mode"; pg focus-library-open 2; fl; seek "Library and Quiet mode"; ft "Quiet mode"; pg focus-quiet-open 2; seek "Add a quiet rule"; shot focus-quiet-add 2
fl; seek "Phone use in slots"; pg focus-phone-use 3
main; go LauncherSettingsActivity --ei section 0 --es card hidden; sleep 3; shot settings-hidden-apps 1
main; go GuardActivity --es pkg com.sample.music; sleep 4; shot strong-lock 1
# the invite page with a server that answers
N=$(ls -d /opt/hostedtoolcache/node/2[2-9]*/x64/bin/node 2>/dev/null | tail -1); [ -z "$N" ] && N=$(which node); $N tools/circled.mjs > /tmp/circled.log 2>&1 & sleep 6
main; go InviteActivity; sleep 8; pg invite-friends 2
main; go ZenActivity --ez manual true; sleep 4; ft Custom; shot monk-custom 1; dump; python3 - > ed.txt <<'E'
import re
x=open('u.xml').read(); m=re.search(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x)
print((int(m[1])+int(m[3]))//2,(int(m[2])+int(m[4]))//2) if m else print('')
E
q=$(cat ed.txt); [ -n "$q" ] && { tap $q; sleep 2; adb shell input keyevent 123; for k in 1 2 3 4; do adb shell input keyevent 67; done; adb shell input text 1; sleep 1; adb shell input keyevent 66; sleep 1; ft "Enter Monk mode" "" 4; tap 900 2243; sleep 75; shot monk-complete 1; }
;;
esac
adb shell "run-as $P cat files/problems.log" | cut -c1-500 | grep -v "consent\|gms\|android\." | head -12 | sed 's/^/@@NOTE /'
