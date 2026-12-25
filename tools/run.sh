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
at 1012; sky none 0; lang en; adb shell "run-as $P rm -f shared_prefs/circle.xml"; hist
# 1 home, light and dark, and the other looks
home 1 1 5; shot h_clean 2; home 1 2 5; shot h_clean_dark 2; home 1 1 4; shot h_arc 2; home 1 1 3; shot h_line 2; home 1 1 0; shot h_time 2
home 0 1 5; shot t_sunrise 2; home 2 2 5; shot t_twilight 2; home 3 1 5; shot t_summit 2
# 2 the app: Home, Routine, Insights
prefs "$base$(T 1 1 "$(D 5)")"; go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 3; shot app_home 1; find_tap Routine; sleep 3; shot app_routine 1; up 1000; shot app_routine2 1
at 2106; prefs "$base$(T 1 1 "$(D 5)")"; go MainActivity; sleep 6; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 2; find_tap Insights; sleep 4; shot ins1 1; up 900; shot ins2 1; up 700; shot ins3 1; up 700; shot ins4 1
# 3 alarms
at 0710; prefs "$base$(T 1 1 "$(D 5)")"; go MainActivity; sleep 3; go AlarmActivity --ei kind 0 --ei src 3 --es title "Deep\ work" --ei blockKind 0 --es day 2026-11-27 --el slotStart $(ms 07:10) --el slotEnd $(ms 09:10) --el time $(ms 07:10); sleep 3; shot al_slot 1; adb shell am force-stop $P
at 0530; go AlarmActivity --ei kind 0 --ez wake true --ei src 0 --es title "Wake\ up" --ei blockKind 3 --es day 2026-11-27 --el slotStart $(ms 05:30) --el slotEnd $(ms 06:00) --el time $(ms 05:30); sleep 3; shot al_wake 1; adb shell am force-stop $P
# 4 the pause in front of an app
at 0940; home 1 1 5; up 500; sleep 2; shot apps 1; find_tap Videos; sleep 2; shot pause1 0; adb shell input keyevent 4; adb shell input keyevent 4; sleep 1; up 500; sleep 1; find_tap Games; sleep 2; shot pause2 1; adb shell am force-stop $P
home 1 2 5; up 500; sleep 2; find_tap Videos; sleep 2; shot pause1d 0
# 5 Minimalist only
simple='<string name="app_mode">simple</string>'
sky fair 21; prefs "$base$(T 1 1 "$(D 5)")$simple"; go MainActivity; sleep 5; adb shell input keyevent 4; go MainActivity; sleep 2; shot sm_app 1; go LauncherActivity; sleep 3; shot sm_1 1
go CalmGalleryActivity; sleep 4; shot sm_gal 1; find_tap "Sun and weather"; sleep 2; find_tap "Use this wallpaper"; sleep 2; go LauncherActivity; sleep 3; shot sm_2 1
at 1822; sky fair 24; go LauncherActivity; sleep 4; shot sm_3 1; adb shell input keyevent 4; up 500; shot sm_apps 1
# 6 the sky looks through the day
w 0628 clear 14 1 1 4 sky_dawn; w 1230 fair 24 1 1 4 sky_noon; w 1545 rain 21 1 1 4 sky_rain; w 1800 fair 22 1 1 4 sky_dusk; w 2040 clear 16 1 0 4 sky_night
w 0628 clear 14 1 1 2 sc_dawn; w 1230 fair 24 1 1 2 sc_noon; w 1800 fair 22 1 1 2 sc_dusk; w 1230 fair 24 1 1 1 ds_noon; w 1800 fair 22 1 1 1 ds_dusk
# 7 Monk mode, last because it holds the phone
at 0925; sky none 0; prefs "$base$(T 1 1 "$(D 5)")"; go ZenActivity --ez manual true; sleep 4; shot monk_ask 1; find_tap "Enter Monk mode"; sleep 4; shot monk_a 1; adb shell input tap 540 2100; sleep 2; shot monk_b 1; find_tap "Got it"; sleep 5; shot monk_c 1; adb shell am task lock stop; sleep 2; shot monk_d 1
adb shell "run-as $P cat files/problems.log" | cut -c1-600 | grep -v "consent\|gms\|android\." | head -12 | sed 's/^/@@NOTE /'
