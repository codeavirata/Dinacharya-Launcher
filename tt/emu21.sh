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
N=$(ls -d /opt/hostedtoolcache/node/2[2-9]*/x64/bin/node 2>/dev/null | tail -1); [ -z "$N" ] && N=$(which node); $N tt/circled.mjs > /tmp/circled.log 2>&1 & sleep 10; . /tmp/circle.env
CK=com.google.android.deskclock/com.android.deskclock.DeskClock
S="$S<set name=\"study_lock_apps\"><string>com.google.android.deskclock</string></set>"
sign() { put circle "<string name=\"session\">$ME</string><string name=\"name\">Asg</string>"; }
state() { adb shell cat $D/shared_prefs/dinacharya.xml | tr -d '\n' | sed 's/&#10;/\n/g; s/&#9;/ /g' | grep -E '^R ' | head -1; }
grp() { adb shell am start -n $P/$C.MainActivity --es open circle >/dev/null; sleep ${1:-8}; for q in 1 2 3 4; do case "$(top)" in $P/*) break;; *) adb shell input keyevent 4; sleep 2;; esac; done; adb shell am start -n $P/$C.MainActivity --es open circle >/dev/null; sleep 5; }
# without Pro: own study is free, groups are not
fresh; sign; grp; up; shot 01free_groups 1; say "free top $(top)"
adb shell am start -n $P/$C.CircleActivity --es circle $CA >/dev/null; sleep 5; say "group page without Pro: $(top)"
adb shell am start -n $P/$C.HallActivity --es page find >/dev/null; sleep 5; say "find page without Pro: $(top)"; bad free
study; tapon "50 min"; tapon "Start studying" 4; shot 02free_timer 0; say "running $(state)"
# leaving
adb shell input keyevent 4; sleep 2; say "after back $(top)"; adb shell input keyevent 3; sleep 4; say "after home $(top)"; say "running $(state)"
adb shell am start -n com.android.settings/.Settings >/dev/null 2>&1; sleep 5; say "after settings $(top)"
adb shell am start -a android.intent.action.VIEW -d content://media/internal/images/media >/dev/null 2>&1; sleep 5; say "after another app $(top)"; say "running $(state)"
up; up; tapon "Clock" 6; say "allowed app $(top)"; say "running $(state)"; study; say "back $(top)"
adb shell am start -a android.intent.action.DIAL >/dev/null 2>&1; sleep 5; say "phone $(top)"; study
adb shell am start -n $P/$C.ReportActivity >/dev/null 2>&1; sleep 4; say "another screen of the app $(top)"
tapon "Pause" 3; adb shell input keyevent 3; sleep 4; say "paused, home $(top)"; adb shell am start -n com.android.settings/.Settings >/dev/null 2>&1; sleep 4; say "paused, settings $(top)"; bad leaving
# without the permissions: it stops when it is left
adb shell appops set $P GET_USAGE_STATS ignore; study; tapon "Go on" 3; up; shot 03no_permission 0; adb shell am start -n com.android.settings/.Settings >/dev/null 2>&1; sleep 4; say "no permission, left: $(top) $(state)"; study; shot 04back 0; say "back $(state)"
adb shell input keyevent 26; sleep 4; say "screen off $(state)"; adb shell input keyevent 26; sleep 1; adb shell wm dismiss-keyguard; sleep 2; allow; bad nopermission
# with Pro and a group
fresh y; sign; grp 10; shot 05pro_groups 1; study; tapon "50 min"; tapon "Start studying" 8; shot 06members 0; up; shot 07members_more 0; tapon "Other group" 3; shot 08pick 0; tapon "Guided by Meera" 5; down; shot 09other 0; bad members
# the hold
up; up; tapon "Monk hold" 3; shot 10howlong 0; tapon "2 minutes" 3; shot 11sure 0; tapon "Start" 6; tapon "Got it" 2; say "held $(top)"; shot 12held 1
for i in 1 2; do adb shell input keyevent 4; sleep 1; done; adb shell am start -n $CK >/dev/null 2>&1; sleep 5; say "allowed app during the hold $(top)"; sleep 115; shot 13done 0; say "after the hold $(top) $(state)"; bad hold
exit 0
