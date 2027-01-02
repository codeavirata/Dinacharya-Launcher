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

N=$(ls -d /opt/hostedtoolcache/node/2[2-9]*/x64/bin/node 2>/dev/null | tail -1); [ -z "$N" ] && N=$(which node); $N tt/circled.mjs > /tmp/circled.log 2>&1 & for q in $(seq 1 40); do grep -q '^up' /tmp/circled.log 2>/dev/null && break; sleep 2; done; . /tmp/circle.env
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
walk() { k=$1; theme $2 $3 $4; stop; open home; adb shell input tap 975 2150; sleep 3; shot ${k}01 0; prof; shot ${k}02 0
  sign; stop; prof; shot ${k}03 0; up 900; up 500; shot ${k}05 0; put profile '<boolean name="made" value="true" /><string name="face">f</string><int name="tint" value="3" /><string name="exam">upsc</string><string name="tag">7K4P2M</string>'; stop; prof; shot ${k}06 0; up 900; shot ${k}07 0; stop; co $CE 6 3; up 900; shot ${k}08 0; bad "walk $k"; }
clean() { adb shell cmd package set-home-activity $NX >/dev/null 2>&1; adb shell input keyevent 3; sleep 2; adb shell am force-stop $P; adb shell pm clear $P >/dev/null; sleep 3; }
start() { adb shell am start -W -n $P/$C.WelcomeActivity | grep -E "TotalTime|Activity:" | tr -d '\r' | tr '\n' ' ' | sed 's/^/@@NOTE cold start: /'; echo; sleep 4; }
told() { adb shell cat $D/shared_prefs/dinacharya.xml | grep -o 'name="told_[a-z_]*"' | tr '\n' ' ' | sed "s/^/@@NOTE told $1: /"; echo; say "told checked $1"; }
step() { shot $1 0; says $1; say "$1 on $(top)"; }
foc() { adb shell dumpsys window windows | grep -E "mCurrentFocus|mFocusedApp" | tr -d '\r' | tr '\n' ' ' | cut -c1-260 | sed "s/^/@@NOTE focus $1: /"; echo; }
IN=com.google.android.deskclock; OUT=com.google.android.calendar
# day WORDS: the routine with the slot going on (Learn a language, 11:40 to 12:30) set to a mode; ALERT is its alarm and mode in one number
day() { sed "s/^B\t3\t50\tLearn a language\t1\t/B\t3\t50\tLearn a language\t$1\t/" tt/u.txt > tt/u2.txt; printf 'DINALAUNCH1\ntheme=0\nsize=1\nautoOpen=0\nkbd=0\nfocusKinds=1\npauseSec=10\nstrictSec=30\nswipes=2\n%b' "$2" > tt/n2.txt; }
begin() { adb shell cmd package set-home-activity $NX >/dev/null 2>&1; adb shell input keyevent 3; sleep 2; adb shell am force-stop $P; adb shell pm clear $P >/dev/null; sleep 2; clk ${5:-112712002026.00}
  put dinacharya "<boolean name=\"setup_done\" value=\"true\" /><boolean name=\"tour_done\" value=\"true\" /><boolean name=\"fluid_default_applied\" value=\"true\" /><boolean name=\"look_kept\" value=\"true\" /><int name=\"alarm_on\" value=\"0\" /><string name=\"routine\">$(xml u2)</string><string name=\"launcher\">$(xml n2)</string>$L$4"; allow; [ "$3" = pro ] && pro
  adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1; adb shell am start -n $P/$C.MainActivity >/dev/null 2>&1; sleep 7; }
try() { adb shell input keyevent 3; sleep 2; case $1 in settings) adb shell am start -a android.settings.SETTINGS >/dev/null 2>&1;; phone) adb shell am start -a android.intent.action.DIAL >/dev/null 2>&1;; *) adb shell monkey -p $1 -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1;; esac; sleep 5; t=$(top); case "$t" in *GuardActivity*) echo HELD;; *ZenActivity*) echo MONK;; *StudyActivity*) echo TIMER;; $P/*) echo "own:$t";; *) echo open;; esac; }
four() { say "== $1 | locked app: $(try $IN) | other app: $(try $OUT) | settings: $(try settings) | phone: $(try phone) | watcher: $(adb shell dumpsys activity services $P | grep -c 'GuardService}')"; }
GR="G\tSocial\t540\t1020\t%d\t%d\t0\t$IN/a.B#0\n"
g() { printf "$GR" $1 $2 | sed 's/\t/\\t/g' | tr '\n' '~' | sed 's/~/\\n/g'; }
day 1 ""; begin a x pro; four "nothing set"
day 1 "$(g 0 1)GX\t0\t0\t3:reading\n"; begin b x pro; four "Disciple lock of one app during Reading (Pro)"; shot lock1 0; try $IN >/dev/null; shot lock2 1
day 1 "$(g 0 1)GX\t0\t0\t3:reading\n"; begin b x free; four "Disciple lock of one app during Reading (free)"
open routine; sleep 2; shot lock3 0; bad groups
day 1 "$(g 0 0)GX\t0\t0\t3:reading\n"; begin c x pro; four "normal lock of one app during Reading"
day 1 "$(g 127 1)"; begin d x pro; four "Disciple lock of one app by time"
U=$(grep -o 'FOCUS_UNIT = [0-9]*' app/src/main/java/app/dinacharya/wallpaper/Routine.java | grep -o '[0-9]*$')
day $((1+2*U)) ""; begin e x pro; four "slot in Disciple mode"; try $OUT >/dev/null; shot lock4 1; clk 112712312026.00; sleep 25; four "the same, after the slot ended"; bad disciple
day $((1+3*U)) ""; begin f x pro; adb shell input keyevent 3; sleep 5; say "monk slot, home: $(top)"; shot lock5 0; says monk; tapon "Not now" 4; say "after Not now: $(top)"; four "slot in Monk mode, declined"; bad monk
day 1 "$(g 0 1)GX\t0\t0\t3:reading\nGZ\t0\t1\n"; begin g x pro; adb shell input keyevent 3; sleep 5; tapon "Not now" 4; four "Monk mode from a lock of one app, declined"
day $((1+2*U)) "$(g 0 1)GX\t0\t0\t3:reading\n"; begin h x pro; four "slot in Disciple mode and a lock of one app"
day $((1+1*U)) "$(g 0 1)GX\t0\t0\t3:reading\n"; begin i x pro; four "slot set to Normal, its type has a Disciple lock of one app"
day 1 ""; begin j x pro "$S"; go StudyActivity --es page timer; sleep 3; tapon "Start studying" 6; say "timer: $(top)"; four "study timer running"; bad study
exit 0
