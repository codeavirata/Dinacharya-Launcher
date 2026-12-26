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


fresh() { adb shell am force-stop $P; adb shell pm clear $P >/dev/null; put dinacharya "$base$1"; pro; allow; }
open() { adb shell am start -n $P/$C.MainActivity >/dev/null 2>&1; sleep ${2:-6}; for q in 1 2 3 4; do case "$(top)" in $P/*) break;; *) adb shell input keyevent 4; sleep 2;; esac; done; adb shell am start -n $P/$C.MainActivity --es open $1 >/dev/null 2>&1; sleep 3; }
tab() { open home; adb shell input tap $1 2150; sleep 3; }
R=325; G=540
tapon() { dump; q=$(python3 tt/ui.py "$1" 2>/dev/null) && adb shell input tap $q || say "no $1"; sleep ${2:-2}; }
up() { adb shell input swipe 540 1700 540 ${1:-700} 400; sleep 1.5; }
T='<int name="share_usage" value="0" /><boolean name="alarms_worked_once" value="true" />'
D2="<int name=\"look_design\" value=\"1\" /><int name=\"look_mode\" value=\"2\" />$T"
S="<string name=\"study\">$(xml s)</string>"

shotp() { sleep ${2:-2}; adb exec-out screencap -p > s_$1.png; convert s_$1.png -resize 420x -quality 80 s.jpg; echo "@@SHOT a${API}_$1"; base64 -w 4000 s.jpg | sed 's/^/@@B /'; echo "@@END"; }
adb shell svc wifi disable; adb shell svc data disable
L="<int name=\"look_design\" value=\"1\" /><int name=\"look_mode\" value=\"1\" />$T"
all() { v=$1; adb uninstall $P >/dev/null 2>&1; adb install out/$v.apk | tail -1; adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1
fresh "$L$S"; adb shell "date 112709302026.00"; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; sleep 2
open home; shotp ${v}_home 0; tab $G; shotp ${v}_groups 0; adb shell am force-stop $P; go StudyActivity --es page add --es subject Polity; sleep 3; shotp ${v}_keys 0; adb shell input keyevent 4; adb shell am force-stop $P; go StudyActivity --es page subject --es subject Polity; shotp ${v}_subj 0
for x in ThemeActivity ChooseActivity TourActivity WelcomeActivity CompareActivity InviteActivity ProActivity PerformanceActivity LauncherSettingsActivity ReportActivity FeedbackActivity SetupActivity CalmGalleryActivity; do adb shell am force-stop $P; go $x; shotp ${v}_$x 0; done
adb shell am force-stop $P; go LauncherActivity; shotp ${v}_launcher 2; adb shell input swipe 540 1700 540 500 200; shotp ${v}_drawer 0
bad "$v"; }
monk() { v=$1; fresh "$L$S"; open home; up 500; up 500; tapon "Start Monk mode" 4; shotp ${v}_monk0 0; tapon "15m" 1; tapon "Enter Monk mode" 6; shotp ${v}_monk 0; bad "$v monk"; }

kb() { adb shell dumpsys input_method | grep -c "mInputShown=true"; }
keys() { v=$1; adb uninstall $P >/dev/null 2>&1; adb install out/$v.apk | tail -1; fresh "$L$S"; adb shell "date 112709302026.00"; open home
for k in 1 2 3 4 5; do adb shell am force-stop $P; go StudyActivity --es page add --es subject Polity; sleep 4; say "$v add $k keyboard $(kb)"; done; [ "$(kb)" = 0 ] && adb shell input tap 540 700; sleep 2; say "$v add tapped $(kb)"; adb shell input text "Rivers"; sleep 1; shotp ${v}_keys 1
adb shell am force-stop $P; go StudyActivity --es page subject --es subject Polity; sleep 4; tapon "Add a topic" 2; [ "$(kb)" = 0 ] && adb shell input tap 400 2050; sleep 2; say "$v quick $(kb)"; shotp ${v}_quick 1; adb shell input keyevent 4; adb shell am force-stop $P; go StudyActivity --es page syllabus; sleep 3; tapon "Add a subject" 4; say "$v sheet $(kb)"; shotp ${v}_sheet 0
for x in SetupActivity FeedbackActivity InviteActivity CalmGalleryActivity TourActivity ProActivity ThemeActivity CompareActivity; do adb shell am force-stop $P; go $x; sleep 5; shotp ${v}_$x 0; done; bad $v; }
keys old; keys new
for f in s_old_*.png; do n=${f#s_old_}; say "diff $n $(convert $f s_new_$n -crop 1080x2060+0+90 +repage miff:- | compare -metric AE -fuzz 8% - null: 2>&1)"; done
exit 0
