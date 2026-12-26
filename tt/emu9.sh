#!/bin/bash
adb() { local s=60; case "$*" in *monkey*-s*|wait-for-device*) s=430;; install*) s=150;; *"am start -W"*) s=25;; esac; timeout $s "$(type -P adb)" "$@"; }
# The whole release test on one Android version. No internet, so that no advert is asked for and nothing reaches the live server.
P=app.dinacharya.launcher; C=app.dinacharya.wallpaper; D=/data/data/$P
adb root; sleep 4; adb wait-for-device
adb shell svc wifi disable; adb shell svc data disable; adb shell settings put global airplane_mode_on 1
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
fresh "$D2"; tab $R; shot r_top 0; tapon "Start of day" 2; shot r_start 0; tapon "Start of day" 1
up 900; shot r_line 0; tapon "Maths practice" 3; shot r_edit1 0; up 1000; shot r_edit2 0; tapon "Monk mode" 3; shot r_monk 0; tapon "Silent" 3; shot r_silent 0; bad routine
fresh "<int name=\"look_design\" value=\"1\" /><int name=\"look_mode\" value=\"1\" />$T$S"; tab $R; shot l_top 0; up 900; tapon "Maths practice" 3; up 1100; shot l_edit 0
tab $G; shot g_out 0; for p in timer exams syllabus revise tests time; do go StudyActivity --es page $p; sleep 2; shot s_$p 0; done; go StudyActivity --es page subject --es subject Polity; sleep 2; shot s_subject 0
go StudyActivity --es page timer; sleep 2; tapon "Start studying" 4; shot s_run 0; adb shell cmd statusbar expand-notifications; shot s_note 2; adb shell cmd statusbar collapse; tapon "Pause" 2; shot s_pause 0; bad study
fresh "<int name=\"look_design\" value=\"3\" /><int name=\"look_mode\" value=\"1\" />$T$S"; tab $R; shot f_top 0; up 900; tapon "Maths practice" 3; up 1100; shot f_edit 0; tab $G; shot f_g 0; go StudyActivity --es page tests; sleep 2; shot f_tests 0
fresh "<int name=\"look_design\" value=\"4\" /><int name=\"look_mode\" value=\"2\" />$T$S"; tab $R; shot t_top 0; up 900; tapon "Maths practice" 3; up 1100; shot t_edit 0; tab $G; shot t_g 0
bad looks
adb shell settings put global airplane_mode_on 0; adb shell cmd connectivity airplane-mode disable; adb shell svc wifi enable; adb shell svc data enable; sleep 5
N=$(ls -d /opt/hostedtoolcache/node/2[2-9]*/x64/bin/node 2>/dev/null | tail -1); [ -z "$N" ] && N=$(which node); $N tt/circled.mjs > /tmp/circled.log 2>&1 & sleep 10; . /tmp/circle.env
adb uninstall $P >/dev/null; adb shell "date 112712002026.00"; adb install out/circle.apk | tail -1
fresh "<int name=\"look_design\" value=\"1\" /><int name=\"look_mode\" value=\"1\" />$T$S"; put circle "<string name=\"session\">$ME</string><string name=\"name\">Asg</string>"
tab $G; sleep 3; shot c_tab 0; up 700; shot c_tab2 0
co() { adb shell am start -n $P/$C.CircleActivity --es circle $1 >/dev/null; sleep ${2:-4}; }
w=1; for x in $CA $CC $CB; do adb shell am force-stop $P; co $x 6; shot c${w}_today 0; up 700; shot c${w}_today2 0; for q in Ranking Group; do tapon $q 3; shot c${w}_$q 0; up 500; shot c${w}_${q}2 0; done; w=$((w+1)); done; bad groups
say "server answers: $(grep -oE ' [0-9]{3} *$' /tmp/circled.log | sort | uniq -c | tr '\n' ' ')"
adb shell cat $D/files/problems.log 2>/dev/null | cut -c1-300 | tail -30 | sed 's/^/@@LOG /'
exit 0
