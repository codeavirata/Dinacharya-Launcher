#!/bin/bash
adb root; sleep 3; adb wait-for-device
adb shell settings put global hide_error_dialogs 1; sleep 20; adb shell input tap 380 1340; adb shell settings put global auto_time 0; adb shell settings put global auto_time_zone 0; adb shell settings put system screen_off_timeout 1800000
adb shell cmd alarm set-timezone Asia/Kolkata; sleep 1; adb shell "date 122310202026.00"; adb shell cmd alarm set-time $(adb shell date +%s | tr -d '\r')000; adb shell date
sudo apt-get install -y -q imagemagick >/dev/null 2>&1
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
P=app.dinacharya.launcher; C=app.dinacharya.wallpaper
adb shell appops set $P GET_USAGE_STATS allow; adb shell appops set $P SYSTEM_ALERT_WINDOW allow
shot() { sleep ${2:-2}; adb shell dumpsys window | grep -q "Application Not Responding" && { adb shell input tap 380 1340; sleep 1; }; adb exec-out screencap -p > s.png; convert s.png -resize 400x -quality 74 s.jpg; echo "@@SHOT $1"; base64 -w 2000 s.jpg | sed 's/^/@@B /'; echo "@@END"; }
prefs() { adb shell am force-stop $P; printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$1</map>" > p.xml; adb push p.xml /data/local/tmp/p.xml >/dev/null; adb shell "run-as $P sh -c 'mkdir -p shared_prefs; cat > shared_prefs/dinacharya.xml' < /data/local/tmp/p.xml"; }
go() { adb shell am start -W -n $P/$C.$1 "${@:2}" | grep -i "error\|exception"; }
tap() { adb shell input tap $1 $2; }
up() { adb shell input swipe 540 1700 540 ${1:-500} 600; sleep 1; }
base="<boolean name=\"setup_done\" value=\"true\" /><boolean name=\"tour_done\" value=\"true\" /><boolean name=\"fluid_default_applied\" value=\"true\" />"
L() { echo "<string name=\"launcher\">$(sed 's/$/\&#10;/' tools/cfg/$1.txt | tr -d '\n')</string>"; }
MID=$(adb shell date +%s | tr -d '\r')000
dash() { go MainActivity; sleep 5; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 2; }
prefs ""; go WelcomeActivity; shot welcome 4; go SetupActivity; shot setup 3
tabs() { # name
  shot home_$1; up 500; shot home2_$1 1; up 300; shot home3_$1 1
  tap 324 2230; sleep 2; shot routine_$1; up 300; up 900; shot routine2_$1 1
  tap 540 2230; sleep 2; shot insights_$1; up 300; shot insights2_$1 1; tap 540 2230; adb shell input swipe 540 600 540 1900 300; adb shell input swipe 540 600 540 1900 300; sleep 1; tap 540 430; shot analytics_$1 2; tap 885 430; shot reports_$1 2
  tap 756 2230; sleep 1; shot backup_$1
  tap 972 2230; sleep 1; shot settings_$1; up 300; shot settings2_$1 1; }
prefs "$base$(L n)"; dash; tabs l
tap 108 2230; sleep 1; adb shell input swipe 540 700 540 2000 200; adb shell input swipe 540 700 540 2000 200; tap 310 964; shot sheet_adjust 2; adb shell input keyevent 4; sleep 1; tap 770 805; shot sheet_break 2; adb shell input keyevent 4; sleep 1; tap 770 964; shot sheet_change 2; adb shell input keyevent 4; sleep 1; tap 540 1124; shot sheet_todo 2; adb shell input keyevent 4; sleep 1; tap 900 266; shot sheet_dayoff 2; adb shell input keyevent 4
go MainActivity --es open look; shot look_l 3; up 400; shot look2_l 1
go LauncherActivity; shot launcher_l 4; adb shell input swipe 540 1700 540 500 200; shot drawer_l 3; adb shell input keyevent 4; adb shell input keyevent 4
go LauncherSettingsActivity; shot lset_l 3; go LauncherSettingsActivity --ei section 1; shot focus_l 3
go ProActivity; shot pro_l 3; up 400; shot pro2_l 1
A="--es day 2026-12-23 --el slotStart $((MID-1200000)) --el slotEnd $((MID+2400000)) --el time $MID"
go AlarmActivity --ei kind 0 --ei src 8 --es title Lunch --ei blockKind 2 $A; shot alarm 4
go AlarmActivity --ei kind 0 --ez wake true --ei src 0 --es title Wake --ei blockKind 3 $A; shot wake 4
go AlarmActivity --ei kind 1 --ei src 18 --es title Sleep --ei blockKind 4 --el plannedBed $MID $A; shot bed 4
adb shell am force-stop $P
go GuardActivity --es pkg com.google.android.deskclock; shot pause_l 3
go GuardActivity --es pkg com.google.android.calendar; shot lock_l 3
adb shell cmd uimode night yes; sleep 2
prefs "$base$(L b)"; dash; tabs d
go LauncherActivity; shot launcher_d 4; adb shell input swipe 540 1700 540 500 200; shot drawer_d 3; adb shell input keyevent 4
go GuardActivity --es pkg com.google.android.deskclock; shot pause_d 3
adb shell cmd uimode night no; adb shell settings put system font_scale 1.3; sleep 2
prefs "$base$(L n)"; dash; tabs big
adb shell settings put system font_scale 1.0; adb shell am force-stop $P
printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">hi</string></map>" > h.xml; adb push h.xml /data/local/tmp/h.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/h.xml"
dash; tabs hi; go GuardActivity --es pkg com.google.android.deskclock; shot pause_hi 3; adb shell am force-stop $P; go LauncherActivity; shot launcher_hi 4
printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">ar</string></map>" > h.xml; adb push h.xml /data/local/tmp/h.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/h.xml"
prefs "$base$(L n)"; dash; shot home_ar; tap 108 2230; sleep 1; shot settings_ar
adb shell "run-as $P rm shared_prefs/language.xml"
for c in 1 3; do prefs "$base$(L n)<int name=\"app_colours\" value=\"$c\" />"; dash; shot home_c$c; tap 540 2230; shot insights_c$c 2; tap 972 2230; shot settings_c$c 2; done
prefs "$base$(L n)<string name=\"app_mode\">simple</string>"; dash; shot shome; up 400; shot shome2 1; tap 900 2230; shot sset 2; go LauncherActivity; shot slaunch 4; adb shell input swipe 540 1700 540 500 200; shot sdrawer 3; adb shell input keyevent 4; adb shell input keyevent 4
go CalmGalleryActivity; shot sgallery 3; prefs "$base$(L n)"; go ChooseActivity; shot choose 3
adb logcat -d -b crash | tail -40 | sed 's/^/@@CRASH /'
exit 0
