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
bring() { up 300; up 300; up 300; }
stop() { adb shell am force-stop $P; sleep 1; }
pick() { dump; o=$(python3 tt/ui.py "$1" last) && adb shell input tap $o || say "no $1"; sleep ${2:-3}; }

clk() { adb shell "date $1"; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; }
hall() { adb shell am start -n $P/$C.HallActivity --es page $1 ${2:+--es what $2} >/dev/null; sleep ${3:-5}; }
data() { adb shell cat $D/shared_prefs/dinacharya.xml | tr -d '\n' | sed 's/&#10;/\n/g' | grep -E "^(H|D|R)	" | grep -E "	2078[45]|^R" | tr '\t' ' ' | tr '\n' ';' ; }
Q="H	Polity	20784	105&#10;H	History	20784	95	20&#10;D	20784	348	60&#10;D	20783	342	0&#10;"
S="<string name=\"study\">$(xml s)$Q</string>"
clk 112712002026.00
fresh "$L$S"; sign; tab $G; sleep 4; shot h01 0; up 500; shot h02 0; up 300; shot h03 0
bad "groups tab"
stop; tab $G; sleep 3; tapon "Study Maths" 4; say "$(top)"; shot h04 0; tapon "Lock them" 5; shot h05 0; bad "timer"
say "run: $(data)"
adb shell am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1 || true; sleep 5; say "after opening the clock app: $(top)"
adb shell am start -a android.settings.SETTINGS >/dev/null 2>&1; sleep 4; say "after opening settings: $(top)"; shot h06 0
adb shell am start -a android.intent.action.VIEW -t vnd.android.cursor.dir/contact >/dev/null 2>&1; sleep 5; say "after opening contacts: $(top)"
adb shell am start -a android.media.action.STILL_IMAGE_CAMERA >/dev/null 2>&1; sleep 6; say "after opening the camera: $(top)"; shot h07 0
st timer; tapon "Change" 3; shot h08 0; tapon "Allowed apps" 6; shot h09 0; adb shell input keyevent 4; sleep 1
co $CE 6 0; shot h10 0; sleep 3; shot h11 0; up 700; shot h12 0
co2() { stop; co "$@"; }
st timer; tapon "Pause" 3; shot h13 0; adb shell am start -a android.media.action.STILL_IMAGE_CAMERA >/dev/null 2>&1; sleep 5; say "paused, camera: $(top)"
st timer; tapon "Go on" 65; tapon "Pause" 2; tapon "Finish" 4; shot h14 0; say "after finish: $(data)"; bad "timer flow"
co2 $CE 6 0; shot h15 0; tapon "Kabir" 5; shot h16 0; adb shell input keyevent 4; sleep 1; tapon "Vikram" 5; shot h17 0; tapon "Wake up Vikram" 4; tapon "Vikram" 5; shot h18 0; adb shell input keyevent 4; sleep 1
tapon "Done" 4; up 700; shot h19 0; tapon "Add a mission" 3; shot h20 0; tapon "Light the lamp early" 3; shot h21 0; adb shell input keyevent 4; sleep 1
bad "hall"
co2 $CE 6 1; shot h22 0; tapon "Week" 4; shot h23 0; tapon "Month" 4; shot h24 0; tapon "Day" 4; tapon "Before" 4; shot h25 0; bad "ranking"
co2 $CE 6 2; shot h26 0; tapon "Send a note" 3; shot h27 0; adb shell input text "One%sslot%sfirst"; sleep 1; tapon "Send the note" 5; tapon "Before" 4; shot h28 0; bad "attendance"
co2 $CE 6 3; shot h29 0; up 500; shot h30 0; tapon "Challenges" 5; shot h31 0
stop; more $CE manage; shot h32 0; up 700; shot h33 0; tapon "What the group is about" 3; shot h34 0; adb shell input keyevent 4; adb shell input keyevent 4; sleep 1
stop; more $CE share; shot h35 0; up 500; shot h36 0
stop; adb shell am start -n $P/$C.CircleActivity --es circle $CC --es only teams >/dev/null; sleep 6; shot h37 0
co2 $CB 7 0; shot h38 0; up 500; shot h39 0; co2 $CC 7 0; shot h40 0; co2 $CC 7 1; shot h41 0; co2 $CC 7 2; shot h42 0
bad "other groups"

stop; go HallActivity --es page find; sleep 5; shot i01 0; tapon "Hindi" 4; shot i02 0; tapon "Hindi" 3; tapon "State PSC" 4; shot i03 0; tapon "UPSC" 3; tapon "Name, exam or city" 2; adb shell input text "jaipur"; sleep 4; shot i04 0; adb shell input keyevent 4; bad "find"
stop; go HallActivity --es page look --es what $PUB; sleep 5; shot i05 0; tapon "Polity" 2; shot i06 0; tapon "Report this group" 3; shot i07 0; adb shell input keyevent 4; sleep 1; tapon "Join the group" 8; say "$(top)"; shot i08 0; bad "join"
stop; go HallActivity --es page look --es what $ASK; sleep 5; shot i09 0; tapon "Ask to join" 5; say "after asking: $(top)"
stop; go HallActivity --es page look --es what $CODE; sleep 5; say "own code: $(top)"
stop; go HallActivity --es page create; sleep 4; shot i10 0; tapon "Create the group" 2; shot i11 0; tapon "Name of the group" 2; adb shell input text "Morning%sbatch"; sleep 1; adb shell input keyevent 4; sleep 1; tapon "State PSC" 2; tapon "8h" 2; pick "Anyone" 2; up 700; shot i12 0; tapon "Create the group" 8; say "$(top)"; shot i13 0; up 600; shot i14 0; bad "create"
stop; go HallActivity --es page exam; sleep 5; shot i15 0; up 700; shot i16 0; tapon "Take part" 3; adb shell input text "Asg_7"; sleep 1; shot i17 0; pick "Take part" 6; shot i18 0; tapon "Week" 5; shot i19 0; bad "exam"
stop; tab $G; sleep 4; shot i20 0
adb shell pm revoke $P x >/dev/null 2>&1; fresh "$L"; tab $G; shot i21 0; up 600; shot i22 0; tapon "Add your first subject" 4; shot i23 0
bad "without an account"
fresh "$L$S"; sign; adb shell cmd uimode night yes; tab $G; sleep 3; shot i24 0; co $CE 6 0; shot i25 0; co2 $CE 6 1; shot i26 0; co2 $CE 6 2; shot i27 0; tapon "Kabir" 4; shot i28 0; adb shell cmd uimode night no
adb shell monkey -p $P -s 7 --throttle 120 --pct-syskeys 0 --ignore-security-exceptions 900 2>&1 | tail -2 | sed 's/^/@@NOTE monkey /'; bad "random taps"
grep -v " 200" /tmp/circled.log | tail -20 | sed 's/^/@@NOTE server /'
exit 0
