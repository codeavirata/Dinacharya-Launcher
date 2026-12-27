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
dump() { rm -f u.xml; adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml u.xml >/dev/null 2>&1; }
top() { adb shell dumpsys activity activities | grep -m1 -E "mResumedActivity|topResumedActivity|ResumedActivity" | grep -o "[a-z.]*/[A-Za-z.$]*" | head -1; }
allow() { adb shell appops set $P GET_USAGE_STATS allow; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell appops set $P SCHEDULE_EXACT_ALARM allow 2>/dev/null; adb shell appops set $P USE_FULL_SCREEN_INTENT allow 2>/dev/null; adb shell pm grant $P android.permission.POST_NOTIFICATIONS 2>/dev/null; }
adb logcat -b all -c
adb install out/circle.apk | tail -1
adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1
fresh() { adb shell am force-stop $P; adb shell pm clear $P >/dev/null; put dinacharya "$base$L$S"; [ -n "$1" ] && pro; allow; }
L="<int name=\"look_design\" value=\"1\" /><int name=\"look_mode\" value=\"1\" /><int name=\"share_usage\" value=\"0\" /><boolean name=\"alarms_worked_once\" value=\"true\" />"
S="<string name=\"study\">$(xml s)</string>"
open() { adb shell am start -n $P/$C.MainActivity >/dev/null 2>&1; sleep 6; }
study() { adb shell am start -W -n $P/$C.StudyActivity --es page timer >/dev/null; sleep 4; }
up() { adb shell input swipe 540 1600 540 700 400; sleep 1.5; }
down() { adb shell input swipe 540 700 540 1700 300; sleep 1; }
tapon() { dump; q=$(python3 tt/ui.py "$1" 2>/dev/null) && adb shell input tap $q || say "no $1"; sleep ${2:-2}; }
notes() { say "notification $1: $(adb shell dumpsys notification --noredact | grep -A40 "pkg=$P" | grep -E 'android.title=|"Pause"|"Finish"|actions=' | tr -s ' ' | tr '\n' ' ' | head -c 300)"; }
# free
fresh; open; study; tapon "2 min"; tapon "Start studying" 4; tapon "Not now" 2; shot 01free_timer; up; shot 02free_more; tapon "Monk hold" 3; shot 03free_pro; say "top $(top)"; bad free
# pro
fresh y; open; study; shot 04begin; tapon "50 min"; tapon "Start studying" 4; tapon "Not now" 2; shot 05timer; up; shot 06looks; tapon "Candle" 3; down; shot 07candle; up; tapon "Hourglass" 3; down; shot 08hourglass
tapon "Pause" 3; shot 09paused_hourglass; up; shot 10paused_hold; down; tapon "Go on" 3; notes before; tapon "Finish" 3; bad looks
# hold, 2 minutes
study; tapon "2 min"; tapon "Start studying" 3; tapon "Not now" 2; up; tapon "Candle" 3; up; tapon "Monk hold" 2; shot 11ask; tapon "START MONK HOLD" 8; shot 12held; say "top $(top)"; notes held
adb shell input keyevent 4; sleep 2; say "after back $(top)"; adb shell input keyevent 3; sleep 4; say "after home $(top)"; shot 13after_home
study; say "after opening study $(top)"; adb shell am start -n com.android.settings/.Settings >/dev/null 2>&1; sleep 6; say "after settings $(top)"
adb shell am force-stop $P; sleep 5; adb shell input keyevent 3; sleep 6; say "after kill $(top)"; shot 14after_kill
sleep 110; shot 15done; say "top $(top)"; notes done
say "study $(adb shell cat $D/shared_prefs/dinacharya.xml | tr -d '\n' | sed 's/&#10;/\n/g; s/&#9;/ /g' | grep -E '^(H|D|R|study_)|study_hold|study_visual' | tr '\n' ';' | head -c 300)"
tapon "Return to your day" 3; say "after return $(top)"; study; shot 16study_after; adb shell am start -n com.android.settings/.Settings >/dev/null 2>&1; sleep 5; say "settings after hold $(top)"; bad hold
exit 0
