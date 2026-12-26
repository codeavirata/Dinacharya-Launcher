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

N=$(ls -d /opt/hostedtoolcache/node/2[2-9]*/x64/bin/node 2>/dev/null | tail -1); [ -z "$N" ] && N=$(which node); $N tt/circled.mjs > /tmp/circled.log 2>&1 & sleep 10; . /tmp/circle.env
adb install -r out/circle.apk | tail -1
adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1
sign() { put circle "<string name=\"session\">$ME</string><string name=\"name\">Asg</string>"; }
co() { adb shell am start -n $P/$C.CircleActivity --es circle $1 ${3:+--ei page $3} >/dev/null; sleep ${2:-4}; }
more() { adb shell am start -n $P/$C.CircleMoreActivity --es circle $1 --es page $2 $3 $4 $5 >/dev/null; sleep 4; }
st() { go StudyActivity --es page $1 $2 $3 $4; sleep 2; }
topics() { adb shell cat $D/shared_prefs/dinacharya.xml | tr -d '\n' | sed 's/&#10;/\n/g' | grep -E "^(S|T)	" ; }
net() { adb shell settings put global airplane_mode_on 0; adb shell svc wifi enable; adb shell svc data enable; sleep 6; }

L="<int name=\"look_design\" value=\"1\" /><int name=\"look_mode\" value=\"1\" />$T"
fresh "$L$S"; sign; adb shell "date 112712002026.00"; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1
tab $G; sleep 3; shot g1 0; up 700; shot g2 0; up 500; shot g3 0
for x in syllabus revise exams tests time timer; do st $x; shot s_$x 0; done
st subject --es subject Polity; shot s_subject 0
co $CD; shot d1 0; co $CD 4 2; shot d2 0; up 500; shot d3 0; tapon "More" 2; shot d_menu 0; adb shell input keyevent 4
more $CD manage; shot d_man 0; up 500; shot d_man2 0
bad "pages"
# ---- the syllabus, from nothing
fresh "$L"; st syllabus; shot n_syl 0; tapon "Add a subject" 3; shot n_dlg 0; tapon "Add" 1; adb shell input text "Geography"; sleep 1; shot n_dlg2 0; adb shell input keyevent 66; sleep 3; shot n_many 0
adb shell input text "1.%sClimate"; adb shell input keyevent 66; adb shell input text "2.%sRivers"; adb shell input keyevent 66; adb shell input text "Soils"; sleep 1; shot n_many2 0
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; adb shell settings put system user_rotation 0; sleep 3; shot n_turn 0
tapon "Add 3 topics" 3; shot n_sub 0; topics | sed 's/^/@@NOTE A /'
tapon "Add a topic" 2; for i in 1 2 3 4 5 6 7 8 9 10 11 12; do adb shell input text "Topic%s$i"; adb shell input keyevent 66; sleep 1; done; shot n_quick 0; adb shell input text "topic%s3"; adb shell input keyevent 66; sleep 1; shot n_twice 0
adb shell input keyevent 3; sleep 2; st subject --es subject Geography; say "topics after 12 quick ones: $(topics | grep -c '^T') (15)"
adb shell input text x 2>/dev/null; tapon "Climate" 2; shot n_done 0; topics | grep Climate | sed 's/^/@@NOTE B /'
bad "syllabus"
# ---- what an owner does
fresh "$L$S"; sign; co $CD 5 2; tapon "Manage the group" 4; tapon "Name of the group" 3; shot o_name 0; adb shell input text "%s2027"; adb shell input keyevent 66; sleep 4; shot o_name2 0
up 900; tapon "Delete the group" 3; shot o_del 0; adb shell input text "wrong"; tapon "Delete the group" 2; shot o_del2 0; adb shell input keyevent 4; sleep 1; adb shell input keyevent 4; sleep 2
co $CD 4 2; up 600; dump; adb shell input tap $(python3 tt/ui.py "Vikram"); sleep 4; shot o_per 0; up 1200; shot o_per2 0; tapon "Remove from the group" 3; shot o_rem 0; tapon "Remove" 4; shot o_rem2 0
more $CD gone; shot o_gone 0; tapon "Let back in" 4; shot o_gone2 0
more $CD manage; tapon "Hand over" 3; shot o_hand 0; tapon "Kabir" 3; shot o_hand2 0; adb shell input keyevent 4; sleep 1
more $CD rooms; tapon "Open a room" 3; shot o_room 0; adb shell input keyevent 4; sleep 1
more $CD share; tapon "x" 0; dump; shot o_share 0
more $CD manage; up 900; tapon "Delete the group" 3; adb shell input text "RAS%sMains%scircle%s2027"; sleep 1; dump; adb shell input tap $(python3 tt/ui.py "Delete the group" last); sleep 5; shot o_gone3 0
bad "owner"; say "server: $(grep -oE ' [0-9]{3} *$' /tmp/circled.log | sort | uniq -c | tr '\n' ' ')"; grep -vE " 200 *$" /tmp/circled.log | sort | uniq -c | sort -rn | head -15 | sed 's/^/@@NOTE srv /'
exit 0
