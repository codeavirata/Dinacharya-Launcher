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
ads() { adb logcat -d -s DinaAd Ads | grep -v beginning | tail -${1:-25} | cut -c1-260 | sed 's/^/@@NOTE log /'; }
bad() { ads 25; n=$(adb logcat -d -b crash | grep -c "Process: $P\|>>> $P"); a=$(adb logcat -d | grep -c "ANR in $P"); if [ "$n" != 0 ] || [ "$a" != 0 ]; then say "BAD $1 crashes=$n anr=$a"; adb logcat -d -b crash | grep -A 28 "FATAL\|>>> $P" | head -60 | sed 's/^/@@CRASH /'; adb logcat -d | grep -A 12 "ANR in $P" | head -20 | sed 's/^/@@ANR /'; else say "OK $1"; fi; adb logcat -b all -c 2>/dev/null; }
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

prof() { adb shell am start -n $P/$C.ProfileActivity "$@" >/dev/null; sleep 4; }
acc() { put account "<string name=\"method\">picker</string><string name=\"email\">asg.study@example.com</string><string name=\"name\">Asg</string>$1"; }
says() { dump; grep -o 'text="[^"]*"' u.xml | sed 's/text="//; s/"$//' | grep -v '^$' | tr '\n' ';' | cut -c1-900 | sed "s/^/@@NOTE $1: /"; echo; }
theme() { look $1 $2; fresh "$L$S"; [ -n "$3" ] && lang $3; pro; }
walk() { k=$1
  # nobody is signed in
  theme $2 $3 $4; stop; open home; adb shell input tap 975 2150; sleep 3; shot ${k}01 0; prof; shot ${k}02 0; says ${k}02
  # signed in to the groups by an older version: the profile is not set up yet
  sign; stop; prof; shot ${k}03 0; up 900; shot ${k}04 0; up 500; shot ${k}05 0; stop; bad "walk $k"; }
walk l 1 1
theme 1 1; sign; acc; stop; prof; sleep 1; dump; tapon "Male" 2; dump; o=$(python3 tt/ui.py "Colour 3" 2>/dev/null) && adb shell input tap $o; sleep 1; shot l06 0; tapon "UPSC" 1; up 500; sleep 1; shot l07 0; tapon "Save and continue" 6; shot l08 0; says l08; up 900; shot l09 0
tapon "What others see" 3; shot l10 0; adb shell input keyevent 4; sleep 2; say "after back $(top)"; adb shell input swipe 540 900 540 1700 300; sleep 1; tapon "Edit profile" 3; shot l11 0; adb shell input keyevent 4; sleep 2
adb shell cat $D/shared_prefs/profile.xml | sed 's/^ */@@NOTE /'; bad profile
stop; tab $G; sleep 4; shot g01 0; up 700; shot g02 0; says g02; tapon "See" 3; shot g03 0; says g03; tapon "Join the group" 8; shot g04 0; say "after joining $(top)"
stop; co $CE 6 0; shot g05 0; stop; co $CE 6 1; shot g06 0; stop; co $CE 6 2; shot g07 0; stop; co $CE 6 3; up 900; shot g08 0; up 900; shot g09 0; says g09
stop; co $CE 6 3; up 500; tapon "Add by member ID" 3; adb shell input text "12"; sleep 1; tapon "Invite" 2; shot g10 0; adb shell input keyevent 67 67; adb shell input text "$FREE"; sleep 1; tapon "Invite" 5; shot g11 0; grep "/invite " /tmp/circled.log | tail -2 | sed 's/^/@@NOTE srv /'
stop; more $CB join; shot g12 0; says g12; stop; adb shell am start -n $P/$C.CircleMoreActivity --es circle $CE --es page person --es person $KTWO --es name Kabir >/dev/null; sleep 5; shot g13 0; stop; go StudyActivity --es page timer; sleep 5; shot g14 0; bad groups
grep -o "^/v1/circle/[a-z]* [0-9]*" /tmp/circled.log | sort | uniq -c | sort -rn | head -14 | sed 's/^/@@NOTE calls /'
# a backup was found at the sign-in
theme 1 1; sign; acc '<string name="found">2026-11-20</string><string name="hold">asg.study@example.com</string>'; put profile '<boolean name="made" value="true" /><string name="face">m</string><int name="tint" value="2" /><string name="exam">upsc</string><string name="tag">7K4P2M</string>'; stop; prof; shot b01 0; says b01; bad found
# Drive was left out at the sign-in
acc '<string name="noDrive">1</string>'; stop; prof; shot b02 0; stop; adb shell am start -n $P/$C.MainActivity --es open backup >/dev/null; sleep 6; shot b03 0; says b03
# without Pro: a profile that stays on the phone
look 1 1; fresh "$L$S"; acc; stop; prof; shot b04 0; tapon "Other" 1; up 900; tapon "Save and continue" 4; shot b05 0; says b05; bad free
# Google's own page, on a phone without an account
look 1 1; fresh "$L$S"; net; stop; prof; tapon "Continue with Google" 9; shot b06 0; say "google $(top)"; says b06; adb shell input keyevent 4; sleep 4; shot b07 0; say "after google $(top)"; says b07; bad google
walk d 1 2; walk s 0 1; walk t 2 2; walk m 3 1
adb shell monkey -p $P -s 11 --throttle 60 --pct-syskeys 0 --pct-anyevent 0 --ignore-security-exceptions 1200 >/dev/null 2>&1; bad monkey
exit 0
