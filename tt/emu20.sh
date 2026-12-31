#!/bin/bash
adb() { local s=60; case "$*" in *monkey*-s*|wait-for-device*) s=430;; install*) s=150;; *"am start -W"*) s=25;; esac; timeout $s "$(type -P adb)" "$@"; }
# The whole release test on one Android version. No internet, so that no advert is asked for and nothing reaches the live server.
P=app.dinacharya.launcher; C=app.dinacharya.wallpaper; D=/data/data/$P
adb root; sleep 4; adb wait-for-device
:
adb shell settings put global hide_error_dialogs 1; adb shell settings put global auto_time 0; adb shell settings put global auto_time_zone 0; adb shell settings put system screen_off_timeout 1800000
adb shell setprop persist.sys.timezone Asia/Kolkata; adb shell "date 112710462026.00"; adb shell settings put secure immersive_mode_confirmations confirmed; sleep 10
say() { echo "@@NOTE $*"; }
shot() { sleep ${2:-2}; adb exec-out screencap -p > s.png; convert s.png -resize 420x -quality 80 s.jpg; echo "@@SHOT a${API}_$1"; base64 -w 4000 s.jpg | sed 's/^/@@B /'; echo "@@END"; }
# bad WHAT: any crash or hang since the last time
bad() { n=$(adb logcat -d -b crash | grep -c "Process: $P\|>>> $P"); a=$(adb logcat -d | grep -c "ANR in $P"); if [ "$n" != 0 ] || [ "$a" != 0 ]; then say "BAD $1 crashes=$n anr=$a"; adb logcat -d -b crash | grep -A 28 "FATAL\|>>> $P" | head -60 | sed 's/^/@@CRASH /'; adb logcat -d | grep -A 12 "ANR in $P" | head -20 | sed 's/^/@@ANR /'; else say "OK $1"; fi; adb logcat -b all -c 2>/dev/null; }
put() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map>$2</map>" > f.xml; adb push f.xml /data/local/tmp/f.xml >/dev/null; o=$(adb shell stat -c %u $D | tr -d '\r'); adb shell "mkdir -p $D/shared_prefs; cp /data/local/tmp/f.xml $D/shared_prefs/$1.xml; chown -R $o:$o $D/shared_prefs; chmod 771 $D/shared_prefs; chmod 660 $D/shared_prefs/$1.xml; restorecon -R $D/shared_prefs"; }
xml() { sed 's/&/\&amp;/g; s/</\&lt;/g; s/$/\&#10;/' tt/$1.txt | tr -d '\n'; }
base="<boolean name=\"setup_done\" value=\"true\" /><boolean name=\"tour_done\" value=\"true\" /><boolean name=\"fluid_default_applied\" value=\"true\" /><boolean name=\"look_kept\" value=\"true\" /><string name=\"routine\">$(xml u)</string><string name=\"launcher\">$(xml n)</string>"
pro() { put pro '<boolean name="pro" value="true" /><boolean name="proLife" value="true" />'; }
go() { r=$(adb shell am start -W -n $P/$C.$1 "${@:2}" 2>&1); echo "$r" | grep -i "error\|exception" | head -3 | sed "s/^/@@NOTE start $1: /"; }
dump() { rm -f u.xml; for z in 1 2 3; do adb shell uiautomator dump /sdcard/u.xml 2>&1 | grep -q "dumped" && break; sleep 1; done; adb pull /sdcard/u.xml u.xml >/dev/null 2>&1; }
top() { adb shell dumpsys activity activities | grep -m1 -E "mResumedActivity|topResumedActivity|ResumedActivity" | grep -o "[a-z.]*/[A-Za-z.$]*" | head -1; }
allow() { adb shell appops set $P GET_USAGE_STATS allow; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell appops set $P SCHEDULE_EXACT_ALARM allow 2>/dev/null; adb shell appops set $P USE_FULL_SCREEN_INTENT allow 2>/dev/null; adb shell pm grant $P android.permission.POST_NOTIFICATIONS 2>/dev/null; }
adb logcat -b all -c
adb install out/circle.apk | tail -1
adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1
NX=$(adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | grep -v $P | grep -m1 -i launcher | tr -d ' \r'); say "other home $NX"
fresh() { adb shell cmd package set-home-activity $NX >/dev/null 2>&1; adb shell input keyevent 3; sleep 2; adb shell am force-stop $P; adb shell pm clear $P >/dev/null; sleep 2; say "alive after clearing: $(adb shell pidof $P)"; put dinacharya "$base$L$S"; [ -n "$1" ] && pro; allow; adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1; }
L="<int name=\"look_design\" value=\"1\" /><int name=\"look_mode\" value=\"1\" /><int name=\"share_usage\" value=\"0\" /><boolean name=\"alarms_worked_once\" value=\"true\" />"
S="<string name=\"study\">$(xml s)</string>"
open() { adb shell am start -n $P/$C.MainActivity >/dev/null 2>&1; sleep 6; }
study() { adb shell am start -W -n $P/$C.StudyActivity --es page timer >/dev/null; sleep 4; }
up() { adb shell input swipe 540 1600 540 700 400; sleep 1.5; }
down() { adb shell input swipe 540 700 540 1700 300; sleep 1; }
tapon() { dump; q=$(python3 tt/ui.py "$1" 2>/dev/null) && adb shell input tap $q || say "no $1"; sleep ${2:-2}; }
last() { dump; q=$(python3 tt/ui.py "$1" last 2>/dev/null) && adb shell input tap $q || say "no $1"; sleep ${2:-2}; }
rt() { adb shell am start -n $P/$C.MainActivity >/dev/null 2>&1; sleep 7; for q in 1 2 3 4; do case "$(top)" in $P/*) break;; *) adb shell input keyevent 4; sleep 2;; esac; done; sleep 2; tapon "Routine" 5; }
count() { dump; say "$1: open editors $(grep -o 'Alarm when it starts' u.xml | wc -l), slots shown open $(grep -o 'details shown' u.xml | wc -l)"; }
clk() { adb shell "date $1"; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; }
# seek WHAT up|down: scrolls until the slot is on the screen
seek() { for z in 1 2 3 4 5 6 7 8 9; do dump; q=$(python3 tt/ui.py "$1" 2>/dev/null); y=${q#* }; if [ -n "$q" ] && [ "$y" -gt 330 ] && [ "$y" -lt 1750 ]; then return 0; fi; if [ "$2" = down ]; then adb shell input swipe 540 700 540 1300 500; else adb shell input swipe 540 1500 540 900 500; fi; sleep 1; done; say "not found: $1"; return 1; }
row() { say "$1: $(grep -oE 'content-desc="[^"]*'"$2"'[^"]*"' u.xml | head -2 | tr '\n' ' ')"; }
for look in 1 0 2 3; do
  L="<int name=\"look_design\" value=\"$look\" /><int name=\"look_mode\" value=\"1\" /><int name=\"share_usage\" value=\"0\" /><boolean name=\"alarms_worked_once\" value=\"true\" />"
  fresh y; rt; up; shot ${look}a_list 1
  seek "Lunch" && tapon "Lunch" 2; shot ${look}b_open 0; dump; count "look $look first"; row "look $look first" Lunch
  seek "Tea break" && tapon "Tea break" 2; shot ${look}c_second 0; dump; count "look $look second"; row "look $look second" "Tea break"
  if [ $look = 1 ]; then
    tapon "5 minutes longer" 1; tapon "5 minutes longer" 1; shot 1d_longer 0; dump; row "after 10 more minutes" "Tea break"; row "next slot" Revision
    seek "Lunch" down; shot 1e_back 0; dump; count "back at the first slot"; row "first slot now" Lunch; seek "Tea break"
    seek "Vibrate" && tapon "Vibrate" 2; shot 1f_vibrate 0; seek "Disciple mode" && tapon "Disciple mode" 3; shot 1g_disciple 0; sleep 3; shot 1h_after 0
    say "saved $(adb shell cat $D/shared_prefs/dinacharya.xml | tr -d '\n' | sed 's/&#10;/\n/g' | grep -i 'tea break' | head -2 | sed 's/&#9;/ /g')"
    adb shell input keyevent 3; sleep 3; clk 112715552026.00; sleep 5; adb shell input keyevent 3; sleep 4; shot 1i_home 0; say "top $(top)"
    adb shell am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 8; say "clock app in Disciple slot: $(top)"; shot 1j_clock 0
    adb shell am start -a android.intent.action.DIAL >/dev/null 2>&1; sleep 5; say "phone in Disciple slot: $(top)"; adb shell input keyevent 3; sleep 2; clk 112710462026.00
  fi
  bad "look $look"
done
exit 0
