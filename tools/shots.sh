#!/bin/bash
adb root; sleep 3; adb wait-for-device
adb shell settings put global hide_error_dialogs 1; sleep 20; adb shell input tap 380 1340; adb shell settings put global auto_time 0; adb shell settings put global auto_time_zone 0; adb shell settings put system screen_off_timeout 1800000
adb shell cmd alarm set-timezone Asia/Kolkata; sleep 1; adb shell "date 112710462026.00"; adb shell date
sudo apt-get install -y -q imagemagick >/dev/null 2>&1
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
P=app.dinacharya.launcher; C=app.dinacharya.wallpaper
adb shell appops set $P GET_USAGE_STATS allow; adb shell appops set $P SYSTEM_ALERT_WINDOW allow
shot() { sleep ${2:-2}; adb shell dumpsys window | grep -q "Application Not Responding" && { adb shell input tap 380 1340; sleep 1; }; adb exec-out screencap -p > s.png; convert s.png -resize 400x -quality 78 s.jpg; echo "@@SHOT $1"; base64 -w 2000 s.jpg | sed 's/^/@@B /'; echo "@@END"; }
prefs() { adb shell am force-stop $P; printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$1</map>" > p.xml; adb push p.xml /data/local/tmp/p.xml >/dev/null; adb shell "run-as $P sh -c 'mkdir -p shared_prefs; cat > shared_prefs/dinacharya.xml' < /data/local/tmp/p.xml"; printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><boolean name=\"pro\" value=\"true\" /><boolean name=\"proLife\" value=\"true\" /></map>" > q.xml; adb push q.xml /data/local/tmp/q.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/pro.xml' < /data/local/tmp/q.xml"; }
go() { adb shell am start -W -n $P/$C.$1 "${@:2}" | grep -i "error\|exception"; }
tap() { adb shell input tap $1 $2; }
up() { adb shell input swipe 540 1700 540 ${1:-500} 600; sleep 1; }
xml() { sed 's/&/\&amp;/g; s/</\&lt;/g; s/$/\&#10;/' tools/cfg/$1.txt | tr -d '\n'; }
base="<boolean name=\"setup_done\" value=\"true\" /><boolean name=\"tour_done\" value=\"true\" /><boolean name=\"fluid_default_applied\" value=\"true\" /><boolean name=\"look_kept\" value=\"true\" /><boolean name=\"pro_owned\" value=\"true\" /><string name=\"routine\">$(xml u)</string><string name=\"launcher\">$(xml n)</string>"
T() { echo "<int name=\"look_design\" value=\"$1\" /><int name=\"look_mode\" value=\"$2\" />$3"; }
MID=$(adb shell date +%s | tr -d '\r')000
A="--es day 2026-11-27 --el slotStart $((MID-60000)) --el slotEnd $((MID+3600000)) --el time $MID"
dash() { go MainActivity; sleep 5; adb shell input keyevent 4; sleep 1; go MainActivity; sleep 2; }
. tools/run.sh
adb logcat -d -b crash | tail -60 | sed 's/^/@@CRASH /'
adb shell "run-as $P sh -c 'cat files/crash* files/*note* 2>/dev/null | tail -c 3000'" | sed 's/^/@@NOTE /'
exit 0
