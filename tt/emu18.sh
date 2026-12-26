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

adb install out/new.apk | tail -1
fresh() { adb shell am force-stop $P; adb shell pm clear $P >/dev/null; put dinacharya "$base$1"; pro; allow; }
open() { adb shell am start -n $P/$C.MainActivity >/dev/null 2>&1; sleep ${2:-6}; for q in 1 2 3 4; do case "$(top)" in $P/*) break;; *) adb shell input keyevent 4; sleep 2;; esac; done; adb shell am start -n $P/$C.MainActivity --es open $1 >/dev/null 2>&1; sleep 3; }
tab() { open home; adb shell input tap $1 2150; sleep 3; }
R=325; G=540
tapon() { dump; q=$(python3 tt/ui.py "$1" 2>/dev/null) && adb shell input tap $q || say "no $1"; sleep ${2:-2}; }
up() { adb shell input swipe 540 1700 540 ${1:-700} 400; sleep 1.5; }
T='<int name="share_usage" value="0" /><boolean name="alarms_worked_once" value="true" />'
D2="<int name=\"look_design\" value=\"1\" /><int name=\"look_mode\" value=\"2\" />$T"
S="<string name=\"study\">$(xml s)</string>"

N=$(ls -d /opt/hostedtoolcache/node/2[2-9]*/x64/bin/node 2>/dev/null | tail -1); [ -z "$N" ] && N=$(which node); DELAY=4000 $N tt/circled.mjs > /tmp/circled.log 2>&1 & sleep 10; . /tmp/circle.env
adb install -r out/circle.apk | tail -1
adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1
sign() { put circle "<string name=\"session\">$ME</string><string name=\"name\">Asg</string>"; }
co() { adb shell am start -n $P/$C.CircleActivity --es circle $1 ${3:+--ei page $3} >/dev/null; sleep ${2:-4}; }
more() { adb shell am start -n $P/$C.CircleMoreActivity --es circle $1 --es page $2 $3 $4 $5 >/dev/null; sleep 4; }
st() { go StudyActivity --es page $1 $2 $3 $4; sleep 2; }
topics() { adb shell cat $D/shared_prefs/dinacharya.xml | tr -d '\n' | sed 's/&#10;/\n/g' | grep -E "^(S|T)	" ; }
net() { adb shell settings put global airplane_mode_on 0; adb shell svc wifi enable; adb shell svc data enable; sleep 6; }

L="<int name=\"look_design\" value=\"1\" /><int name=\"look_mode\" value=\"1\" />$T"
bring() { up 300; up 300; up 300; }
stop() { adb shell am force-stop $P; sleep 1; }
pick() { dump; o=$(python3 tt/ui.py "$1" last) && adb shell input tap $o || say "no $1"; sleep ${2:-3}; }

clk() { adb shell "date $1"; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; }
hall() { adb shell am start -n $P/$C.HallActivity --es page $1 ${2:+--es what $2} >/dev/null; sleep ${3:-5}; }
data() { adb shell cat $D/shared_prefs/dinacharya.xml | tr -d '\n' | sed 's/&#10;/\n/g; s/&#9;/\t/g' | grep -E "^(H|D|R)	" | grep -E "	2078[45]|^R" | tr '\t' ' ' | tr '\n' ';' ; }
Q="H	Polity	20784	105&#10;H	History	20784	95	20&#10;D	20784	348	60&#10;D	20783	342	0&#10;"
S="<string name=\"study\">$(xml s)$Q</string>"
clk 112712002026.00


# every answer of the test server takes 4 seconds: what is on the screen 1 second after a tap came from the phone alone
typed() { adb shell input keycombination 113 29; adb shell input text "$1"; sleep 1; }
mng() { stop; more $CE manage; sleep 14; }
fresh "$L$S"; sign; tab $G; sleep 14
mng; shot 01manage 0
tapon "Name of the group" 1.5; typed Early%sbirds; tapon "Save" 0.2; shot 02rename_at_once 0.3; shot 03rename_later 12
tapon "Name of the group" 1.5; typed me@x.com; tapon "Save" 0.2; shot 04bad_name_at_once 0.3; shot 05bad_name_taken_back 9
mng; tapon "Daily goal for everyone" 1.5; tapon "4h" 0.2; shot 06goal_at_once 0.3; shot 07goal_later 12
mng; up 600; tapon "Remove after" 0.2; shot 08switch_at_once 0.3; shot 09switch_later 12
stop; co $CE 16 0; shot 10hall 0; tapon "Done" 0.2; shot 11tick_at_once 0.3; shot 12tick_later 14
stop; hall create "" 3; shot 13create 0; tapon "Name of the group" 1; adb shell input text Quick%sgroup; adb shell input keyevent 4; sleep 1; up 200; up 200; tapon "Create the group" 0.2; shot 14create_1s 0.5; shot 15create_6s 4; shot 16create_done 12; bad create
stop; more $CD manage; sleep 14; up 200; up 200; tapon "Delete the group" 1.5; shot 17delete_ask 0; adb shell input text RAS%sMains%scircle; sleep 1; tapon "Delete" 0.2; shot 18delete 6.5; bad delete
bad all
grep -v " 200" /tmp/circled.log | tail -10 | sed 's/^/@@NOTE server /'
exit 0
