#!/bin/bash
adb() { local s=60; case "$*" in *monkey*-s*|wait-for-device*) s=430;; install*) s=150;; *"am start -W"*) s=25;; esac; timeout $s "$(type -P adb)" "$@"; }
# The whole release test on one Android version. No internet, so that no advert is asked for and nothing reaches the live server.
P=app.dinacharya.launcher; C=app.dinacharya.wallpaper; D=/data/data/$P
adb root; sleep 4; adb wait-for-device
:
adb shell settings put global hide_error_dialogs 1; adb shell settings put global auto_time 0; adb shell settings put global auto_time_zone 0; adb shell settings put system screen_off_timeout 1800000
adb shell setprop persist.sys.timezone Asia/Kolkata; adb shell "date 112710462026.00"; adb shell settings put secure immersive_mode_confirmations confirmed; sleep 10
say() { echo "@@NOTE $*"; }
shot() { sleep ${2:-2}; adb exec-out screencap -p > s.png; convert s.png -resize 540x -quality 80 s.jpg; echo "@@SHOT a${API}_$1"; base64 -w 4000 s.jpg | sed 's/^/@@B /'; echo "@@END"; }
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

adb install out/new.apk | tail -1
NX=$(adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | grep -v $P | grep -m1 -i launcher | tr -d ' \r'); say "other home $NX"
fresh() { L="$1"; adb shell cmd package set-home-activity $NX >/dev/null 2>&1; adb shell input keyevent 3; sleep 2; adb shell am force-stop $P; adb shell pm clear $P >/dev/null; sleep 2; say "alive after clearing: $(adb shell pidof $P)"; put dinacharya "$base$1"; allow; adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1; }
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

round() { k=$1; fresh "$L$S"; [ -n "$2" ] && lang $2; sign; stop; tab $G; sleep 3; shot ${k}01 0; up 700; shot ${k}02 0; up 300; shot ${k}03 0; co $CE 7 0; shot ${k}04 0; stop; co $CE 6 1; shot ${k}05 0
  stop; co $CE 6 3; shot ${k}06 0; up 500; shot ${k}07 0; stop; co $CE 6 0; at 612 $Y2 4; shot ${k}08 0; stop; more $CE manage; shot ${k}09 0; up 800; shot ${k}10 0; stop; more $CE share; up 700; shot ${k}11 0
  stop; hall find; shot ${k}12 0; stop; hall look $PUB; shot ${k}13 0; stop; hall create; shot ${k}14 0; at 500 185 3; shot ${k}15 0; stop; hall exam; shot ${k}16 0; stop; more $CE rooms; shot ${k}17 0
  stop; go StudyActivity --es page timer; sleep 3; shot ${k}18 0; tapon "Start studying" 6; shot ${k}19 0; bad "round $k $2"; }
# Google's own test ads (the build has their ids): the real ads library, no real ad
now() { adb shell "date $(TZ=Asia/Kolkata date +%m%d%H%M%Y.%S)" >/dev/null; }
adst() { dump; grep -o 'text="[^"]*"' u.xml | grep -i "ad\b\|test\|remove\|install\|open" | sort | uniq -c | tr '\n' ';' | cut -c1-500 | sed "s/^/@@NOTE $1 /"; echo; }
now; net; adb shell ping -c1 -W5 google.com 2>&1 | grep -c "1 received" | sed 's/^/@@NOTE net /'
IN=756
look 1 1; fresh "$L$S"; stop; open home; sleep 14; shot h1 0; up 900; sleep 5; shot h2 0; adst home; up 700; sleep 3; shot h3 0; up 300; up 300; shot h4 0; adst homeend; bad home
adb shell input tap $IN 2150; sleep 8; shot i1 0; up 1000; sleep 6; shot i2 0; adst insights; up 1000; shot i3 0; tapon Analytics 5; up 300; up 300; up 300; sleep 5; shot i4 0; adst analytics; bad insights
adb shell input tap $G 2150; sleep 8; shot g1 0; up 800; sleep 6; shot g2 0; adst groups; up 900; sleep 4; shot g3 0; bad groups
go PerformanceActivity; sleep 9; shot p1 0; adst report; bad report
adb logcat -d | grep -i "Ads *:" | grep -iv "debug" | tail -15 | cut -c1-200 | sed 's/^/@@NOTE log /'
# the offer
go ProActivity; sleep 6; shot o1 0; tapon "Try one feature" 3; shot o2 0; tapon "Pauses: strict" 3; shot o3 0
tapon "Watch 2 videos" 9; shot v1 0; sleep 38; shot v2 0
for z in 1 2 3 4 5 6; do dump; o=$(python3 tt/ui.py "Close" 2>/dev/null) && adb shell input tap $o || adb shell input tap 1010 165; sleep 3; python3 tt/ui.py "Next video" >/dev/null 2>&1; dump; python3 tt/ui.py "Next video" >/dev/null 2>&1 && break; done; shot v3 0; adst between
tapon "Next video" 46; for z in 1 2 3 4 5 6; do case "$(top)" in *ProActivity) break;; esac; dump; o=$(python3 tt/ui.py "Close" 2>/dev/null) && adb shell input tap $o || adb shell input tap 1010 165; sleep 3; done; sleep 2; shot v4 0; say "top $(top)"
adb shell cat $D/shared_prefs/videos.xml | tr -d '\n' | sed 's/^/@@NOTE videos /'; echo; adb shell cat $D/shared_prefs/pro.xml | tr -d '\n' | cut -c1-600 | sed 's/^/@@NOTE pro /'; echo; bad videos
stop; open home; go CompareActivity; sleep 2; up 300; up 300; up 300; shot o4 0
N0=$(( $(date +%s) * 1000 )); put videos "<string name=\"opens\">$((N0-86400000)),$((N0-3600000)),$((N0-60000))</string>"; adb shell am force-stop $P; put pro ""; go ProActivity; sleep 4; shot o5 0; bad week
# other looks, a language, no network
for q in "1 2" "2 2" "0 1" "3 1"; do set -- $q; look $1 $2; fresh "$L$S"; stop; k=t$1$2; tab $G; sleep 6; up 800; sleep 7; shot ${k}g 0; adb shell input tap $IN 2150; sleep 5; up 1000; sleep 6; shot ${k}i 0; adb shell input tap 108 2150; sleep 5; up 900; sleep 6; shot ${k}h 0; bad "$k"; done
look 1 1; fresh "$L$S"; lang hi; stop; go ProActivity; sleep 5; shot l1 0; at 500 400 3; shot l2 0; tab $G; sleep 5; up 800; sleep 6; shot l3 0
adb shell svc wifi disable; adb shell svc data disable; adb shell settings put global airplane_mode_on 1; sleep 3; fresh "$L$S"; stop; open home; sleep 14; up 900; sleep 4; shot n1 0; adst offline; bad offline
adb shell pidof $P | sed 's/^/@@NOTE pid /'; exit 0
