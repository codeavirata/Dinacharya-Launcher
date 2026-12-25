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
simple='<string name="app_mode">simple</string>'
{ sed '/^R/d;/^G/d' tools/cfg/n.txt; echo "homeReady=1"; i=0; for x in "com.google.android.dialer/com.google.android.dialer.extensions.GoogleDialtactsActivity@0|Phone" "com.google.android.apps.messaging/com.google.android.apps.messaging.ui.ConversationListActivity@0|Messages" "com.android.camera2/com.android.camera.CameraLauncher@0|Camera" "com.sample.music/com.sample.music.A@0|Music"; do printf 'H\t%s\t%s\t%s\t\n' $i "${x%|*}" "${x#*|}"; i=$((i+1)); done; } > tools/cfg/m.txt
base=$(echo "$base" | sed "s|<string name=\"launcher\">.*</string>|<string name=\"launcher\">$(xml m | sed 's/[&|]/\\&/g')</string>|")
sm() { prefs "$base$(T 1 1 "$(D 5)")$simple$list<string name=\"calm_scene\">$1</string>"; go LauncherActivity; sleep 4; shot $2 1; }
N=$(ls -d /opt/hostedtoolcache/node/2[2-9]*/x64/bin/node 2>/dev/null | tail -1); [ -z "$N" ] && N=$(which node)
$N tools/circled.mjs > /tmp/circled.log 2>&1 & sleep 8; . /tmp/circle.env
adb root >/dev/null 2>&1; sleep 3; adb wait-for-device
circ() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$1</map>" > ci.xml; adb push ci.xml /data/local/tmp/ci.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/circle.xml' < /data/local/tmp/ci.xml"; }
inn() { adb shell am force-stop $P; prefs "$base$(T ${2:-1} ${3:-1} "$(D 5)")"; circ "<string name=\"session\">$1</string><string name=\"name\">Asg</string>"; adb shell am start -n $P/$C.MainActivity --es open circle >/dev/null; sleep 9; back; sleep 1; adb shell am start -n $P/$C.MainActivity --es open circle >/dev/null; sleep 5; }
co() { adb shell am start -n $P/$C.CircleActivity --es circle $1 >/dev/null; sleep 5; }
cp_() { adb shell am start -n $P/$C.CircleMoreActivity --es circle $1 --es page $2 $3 $4 $5 $6 $7 $8 >/dev/null; sleep 5; }
at 1200; sky none 0
adb shell pm grant $P android.permission.POST_NOTIFICATIONS 2>/dev/null
case $PART in
5) inn $ME; pg s_tab 2; co $CA; pg s_today 3; ftl Week; pg s_week 2; ftl Challenges 4; pg s_chal 3; ftl Members; pg s_memb 2; back
cp_ $CA common; pg s_common 2; back; cp_ $CA person --es person $KABIR --es name Kabir; pg s_person 2; back; cp_ $CA share; pg s_share 2; back; cp_ $CA mine; pg s_mine 2; back; cp_ $CA rooms; shot s_rooms 1; back
curl -s --noproxy '*' -X POST localhost:8787/v1/circle/week -d '{}' >/dev/null; adb shell am force-stop $P; adb shell "date 113012002026.00"; demo 1200; cp_ $CA result; pg s_result 2 ;;
6) inn $ME; co $CC; ftl Week; adb shell input tap 780 580; sleep 3; pg b_teams 3 ;;


7) inn $ME; co $CB; pg m_board 3; cp_ $CB person --es person $POOJA --es name Pooja; pg m_student 3; back; cp_ $CB task; shot m_task 1; back; cp_ $CB join; shot m_join 1; back
inn $MEERA; shot m_tab 1; co $CC; pg h_board 3; cp_ $CC join; pg h_join 2; back ;;
8) inn $ME 1 2; pg d_tab 2; co $CA; pg d_today 3; ftl Week; shot d_week 1; ftl Challenges 4; shot d_chal 1; co $CC; pg d_big 2; cp_ $CC live; shot d_live 1; back; cp_ $CB person --es person $POOJA --es name Pooja; shot d_student 1; back
inn $ME 0 1; co $CA; pg r_today 2; inn $ME 2 1; co $CA; pg t_today 2 ;;
9) for v in "0700 lake l_dawn" "1200 lake l_day" "1840 lake l_dusk" "2130 lake l_night" "0700 dawn a_dawn" "1200 dawn a_day" "1840 dawn a_dusk" "2130 dawn a_night" "1200 dunes u_day" "1200 mist f_day" "1200 sage i_day" "2130 night n_night"; do set -- $v; at $1; sky none 0; sm $2 $3; done
sky rain 24; at 1200; sm lake l_rain ;;
10) lang hi; inn $ME; pg k_tab 3; co $CA; pg k_today 3; cp_ $CC notices; shot k_note 1; back; cp_ $CA share; pg k_share 2; back; cp_ $CA mine; pg k_mine 2 ;;
11) for g in ta te; do lang $g; inn $ME; shot ${g}_tab 1; co $CA; pg ${g}_today 2; adb shell input tap 390 370; sleep 2; shot ${g}_week 1; co $CC; shot ${g}_big 1; co $CB; shot ${g}_board 1; cp_ $CA person --es person $KABIR --es name Kabir; shot ${g}_person 1; back; cp_ $CC rooms; shot ${g}_rooms 1; back; cp_ $CA share; shot ${g}_share 1; back; done ;;
12) for g in ar ru; do lang $g; inn $ME; shot ${g}_tab 1; co $CA; pg ${g}_today 2; adb shell input tap 390 370; sleep 2; shot ${g}_week 1; co $CC; shot ${g}_big 1; co $CB; shot ${g}_board 1; cp_ $CA person --es person $KABIR --es name Kabir; shot ${g}_person 1; back; cp_ $CC rooms; shot ${g}_rooms 1; back; cp_ $CA share; shot ${g}_share 1; back; done ;;
13) for g in de fr; do lang $g; inn $ME; shot ${g}_tab 1; co $CA; pg ${g}_today 2; adb shell input tap 390 370; sleep 2; shot ${g}_week 1; co $CC; shot ${g}_big 1; co $CB; shot ${g}_board 1; cp_ $CA person --es person $KABIR --es name Kabir; shot ${g}_person 1; back; cp_ $CC rooms; shot ${g}_rooms 1; back; cp_ $CA share; shot ${g}_share 1; back; done ;;
14) for g in bn gu; do lang $g; inn $ME; shot ${g}_tab 1; co $CA; pg ${g}_today 2; adb shell input tap 390 370; sleep 2; shot ${g}_week 1; co $CC; shot ${g}_big 1; co $CB; shot ${g}_board 1; cp_ $CA person --es person $KABIR --es name Kabir; shot ${g}_person 1; back; cp_ $CC rooms; shot ${g}_rooms 1; back; cp_ $CA share; shot ${g}_share 1; back; done ;;
15) for g in mr id; do lang $g; inn $ME; shot ${g}_tab 1; co $CA; pg ${g}_today 2; adb shell input tap 390 370; sleep 2; shot ${g}_week 1; co $CC; shot ${g}_big 1; co $CB; shot ${g}_board 1; cp_ $CA person --es person $KABIR --es name Kabir; shot ${g}_person 1; back; cp_ $CC rooms; shot ${g}_rooms 1; back; cp_ $CA share; shot ${g}_share 1; back; done ;;
16) for g in ta te; do lang $g; inn $ME; co $CA; shot ${g}_today 1; co $CB; pg ${g}_board 2; done; x=520; [ 16 = 17 ] && x=660; co $CA; adb shell input tap 390 370; sleep 2; shot ${g}_week 1; lang ${g%% *} ;;
17) for g in ru ar; do lang $g; inn $ME; co $CA; shot ${g}_today 1; co $CB; pg ${g}_board 2; done; x=520; [ 17 = 17 ] && x=660; co $CA; adb shell input tap 390 370; sleep 2; shot ${g}_week 1; lang ${g%% *} ;;
18) for g in de es; do lang $g; inn $ME; co $CA; shot ${g}_today 1; co $CB; pg ${g}_board 2; done; x=520; [ 18 = 17 ] && x=660; co $CA; adb shell input tap 390 370; sleep 2; shot ${g}_week 1; lang ${g%% *} ;;
19) for g in it pt; do lang $g; inn $ME; co $CA; shot ${g}_today 1; co $CB; pg ${g}_board 2; done; x=520; [ 19 = 17 ] && x=660; co $CA; adb shell input tap 390 370; sleep 2; shot ${g}_week 1; lang ${g%% *} ;;
20) for g in en de ta ru id; do lang $g; inn $ME; co $CA; shot ${g}_today 1; done ;;
esac
grep -vE " 200 *$" /tmp/circled.log | head -20 | sed 's/^/@@NOTE srv /'
adb shell "run-as $P cat files/problems.log" | cut -c1-500 | grep -v "consent\|gms\|android\." | head -12 | sed 's/^/@@NOTE /'
