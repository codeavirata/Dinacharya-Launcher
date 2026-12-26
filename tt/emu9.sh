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
open() { adb shell am start -n $P/$C.MainActivity --es open $1 >/dev/null 2>&1; sleep ${2:-5}; for q in 1 2 3; do case "$(top)" in $P/*) break;; *) adb shell input keyevent 4; sleep 2;; esac; done; }
tapon() { dump; q=$(python3 tt/ui.py "$1" 2>/dev/null) && adb shell input tap $q || say "no $1"; sleep ${2:-2}; }
up() { adb shell input swipe 540 1700 540 ${1:-700} 400; sleep 1.5; }
D2='<int name="look_design" value="1" /><int name="look_mode" value="2" /><boolean name="alarms_worked_once" value="true" />'
fresh "$D2"; open routine 8; shot r_top 0; tapon "Start of day" 2; shot r_start 0; tapon "Start of day" 1
up 900; shot r_line 0; tapon "Maths practice" 3; shot r_edit1 0; up 1000; shot r_edit2 0; tapon "Monk mode" 3; shot r_monk 0; tapon "Silent" 3; shot r_silent 0
bad routine
fresh '<int name="look_design" value="1" /><int name="look_mode" value="1" />'; open routine 8; shot l_top 0; up 900; tapon "Maths practice" 3; up 1100; shot l_edit 0
fresh '<int name="look_design" value="3" /><int name="look_mode" value="1" />'; open routine 8; shot s_top 0; up 900; tapon "Maths practice" 3; up 1100; shot s_edit 0
fresh '<int name="look_design" value="4" /><int name="look_mode" value="2" />'; open routine 8; shot t_top 0; up 900; tapon "Maths practice" 3; up 1100; shot t_edit 0
fresh "$D2"; go ChooseActivity; sleep 3; shot choose 0; go FeedbackActivity; sleep 3; shot feedback 0; tapon "Send" 2; shot feedback2 0; go CompareActivity; sleep 3; shot compare 0; up 500; shot compare2 0
go TourActivity; sleep 3; for i in 1 2 3 4 5 6 7 8 9; do case $i in 7|8|9) shot tour$i 0;; esac; tapon "Next" 1; done
open settings 5; shot settings 0; bad others
put language '<string name="lang">hi</string>'; adb shell am force-stop $P; open routine 8; up 900; tapon "Maths practice" 3; up 1100; shot h_edit 0
adb shell cat $D/files/problems.log 2>/dev/null | cut -c1-300 | tail -30 | sed 's/^/@@LOG /'
exit 0
