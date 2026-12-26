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
data() { adb shell cat $D/shared_prefs/dinacharya.xml | tr -d '\n' | sed 's/&#10;/\n/g; s/&#9;/\t/g' | grep -E "^(H|D|R)	" | grep -E "	2078[45]|^R" | tr '\t' ' ' | tr '\n' ';' ; }
Q="H	Polity	20784	105&#10;H	History	20784	95	20&#10;D	20784	348	60&#10;D	20783	342	0&#10;"
S="<string name=\"study\">$(xml s)$Q</string>"
clk 112712002026.00

# a point on the screen in thousandths: a page whose clock runs never rests, so its words cannot be asked for
at() { adb shell input tap $((1080*$1/1000)) $((2340*$2/1000)); sleep ${3:-3}; }
if [ "$API" = 26 ]; then BY=880; CY=553; Y1=350; Y2=490; else BY=909; CY=583; Y1=370; Y2=520; fi
lang() { put language "<string name=\"lang\">$1</string>"; }
look() { L="<int name=\"look_design\" value=\"$1\" /><int name=\"look_mode\" value=\"$2\" />$T"; }
CAM="am start -a android.media.action.STILL_IMAGE_CAMERA"
fresh "$L$S"; sign; for g in CAMERA ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION; do for q in com.android.camera2 com.google.android.GoogleCamera; do adb shell pm grant $q android.permission.$g 2>/dev/null; done; done
tab $G; sleep 3; tapon "Start, Maths" 4; tapon "Lock them" 5; say "running: $(data)"; shot j01 0
at 840 $CY 3; shot j02 0; tapon "Allowed apps" 5; shot j03 0; adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 1
st timer; adb shell $CAM >/dev/null 2>&1; sleep 6; say "running, camera: $(top)"
st timer; at 270 $BY 3; shot j04 0; say "paused: $(data)"; adb shell $CAM >/dev/null 2>&1; sleep 6; say "paused, camera: $(top)"; adb shell input keyevent 3; sleep 2
st timer; tapon "Go on" 3; shot j05 0; sleep 62; at 270 $BY 3; at 730 $BY 4; shot j06 0; say "finished: $(data)"; adb shell $CAM >/dev/null 2>&1; sleep 6; say "finished, camera: $(top)"; adb shell input keyevent 3
bad "timer flow"
# killed while it runs: the time goes on, and the lock comes back with the timer
stop; tab $G; tapon "Start, Polity" 5; stop; sleep 20; tab $G; sleep 3; shot j07 0; say "after being closed: $(data)"; st timer; shot j08 0; at 730 $BY 4; shot j09 0
bad "closed while it runs"
stop; co $CE 6 0; at 388 $Y1 4; shot j10 0; adb shell input keyevent 4; sleep 1; at 612 $Y2 4; shot j11 0; tapon "Wake up Vikram" 4; at 612 $Y2 4; shot j12 0; adb shell input keyevent 4; sleep 1
up 700; tapon "Add a mission" 3; shot j13 0; tapon "Light the lamp early" 3; shot j14 0; adb shell input keyevent 4; adb shell input keyevent 4; sleep 1; bad "hall"
# round of pages in one language or look: k = prefix
round() { k=$1; fresh "$L$S"; [ -n "$2" ] && lang $2; sign; tab $G; sleep 3; shot ${k}01 0; up 700; shot ${k}02 0; co $CE 7 0; shot ${k}03 0; up 700; shot ${k}04 0; stop; co $CE 6 1; shot ${k}05 0; up 500; shot ${k}06 0; stop; co $CE 6 2; shot ${k}07 0; up 600; shot ${k}08 0; stop; co $CE 6 3; shot ${k}09 0
  stop; co $CE 6 0; at ${3:-612} $Y2 4; shot ${k}10 0; stop; more $CE manage; up 800; shot ${k}11 0; stop; more $CE share; shot ${k}12 0; up 700; shot ${k}13 0
  stop; hall find; shot ${k}14 0; stop; hall look $PUB; shot ${k}15 0; stop; hall create; shot ${k}16 0; stop; hall exam; shot ${k}17 0; up 600; shot ${k}18 0
  stop; go StudyActivity --es page timer; sleep 3; shot ${k}19 0; bad "round $k $2"; }
case $API in
 26) round p ar 388; round q ru;;
 30) round p hi; look 0 1; round q; look 2 1; round r;;
 34) look 1 2; round p; look 0 2; round q; look 2 2; round r;;
 36) adb shell settings put system font_scale 1.3; round p ta; round q de; adb shell settings put system font_scale 1.0; round r te;;
esac
fresh "$L$S"; sign; tab $G; sleep 8
adb shell monkey -p $P -s 7 --throttle 150 --pct-syskeys 0 --ignore-security-exceptions 700 2>&1 | tail -2 | sed 's/^/@@NOTE monkey /'; bad "random taps"
grep -v " 200" /tmp/circled.log | tail -20 | sed 's/^/@@NOTE server /'
exit 0
