#!/bin/bash
adb() { local s=60; case "$*" in *monkey*-s*|wait-for-device*) s=430;; install*) s=150;; *"am start -W"*) s=25;; esac; timeout $s "$(type -P adb)" "$@"; }
# The whole release test on one Android version. No internet, so that no advert is asked for and nothing reaches the live server.
P=app.dinacharya.launcher; C=app.dinacharya.wallpaper; D=/data/data/$P
adb root; sleep 4; adb wait-for-device
adb shell svc wifi disable; adb shell svc data disable; adb shell settings put global airplane_mode_on 1
adb shell settings put global hide_error_dialogs 1; adb shell settings put global auto_time 0; adb shell settings put global auto_time_zone 0; adb shell settings put system screen_off_timeout 1800000
adb shell setprop persist.sys.timezone Asia/Kolkata; adb shell "date 112710462026.00"; adb shell settings put secure immersive_mode_confirmations confirmed; sleep 10
timeout 1 true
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

# 1. a first install, walked through as a new person does, once for each style
for style in "Minimalist with routine" "Minimalist only"; do k=$(echo $style | tr -dc 'A-Za-z'); say "== 1 first install: $style"; adb uninstall $P >/dev/null 2>&1; adb install out/new.apk 2>&1 | tail -1 | sed 's/^/@@NOTE /'
open_() { adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep ${1:-3}; }
open_ 8; seen=""
for i in $(seq 1 34); do dump; hit=""; tp=$(top)
  case "$tp" in $P/*ChooseActivity) q=$(python3 tt/ui.py "$style") && { adb shell input tap $q; sleep 1; dump; };; $P/*) ;; *permission*|*Permission*|*allpaper*|*equestRole*) ;; *) say "step $i outside: $tp"; adb shell input keyevent 4; sleep 1; open_ 3; continue;; esac
  for w in "Home screen and lock screen" "Home and lock screens" "Set as default" "Set the wallpaper" "Set wallpaper" "Home screen" "Get started" "Use Clean" "Use this wallpaper" "Continue" "Next" "Use this" "Start using" "Skip for now" "Skip this one" "Not now" "Skip" "Done" "Finish" "Go to my home" "Got it" "OK" "Close" "While using the app" "Allow" "Later"; do q=$(python3 tt/ui.py "$w" 2>/dev/null) && { hit="$w"; break; }; done
  shot walk${k}$i 0
  [ -z "$hit" ] && { say "step $i: end at $tp"; break; }
  say "step $i $tp -> $hit"; adb shell input tap $q; sleep 3; done; bad "first install $style"
adb shell input keyevent 3; sleep 1; go LauncherActivity; sleep 4; shot walk${k}home 1; done
fresh() { adb shell am force-stop $P; adb shell pm clear $P >/dev/null; put dinacharya "$base$1"; pro; allow; }

# 2. the lock over another app
adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1
APP=$(adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER | tr -d '\r ' | grep -E "deskclock|contacts|calendar" | head -1); case "$APP" in */.*) APP="${APP%%/*}/${APP%%/*}${APP#*/}";; esac; say "app to lock: $APP"
lock() { sed '/^R/d' tt/n.txt > tt/l.txt; printf 'G\tStudy\t0\t1439\t127\t1\t0\t%s\n' "$APP" >> tt/l.txt; }
lock; sed -i 's/^strong=0/strong=1/' tt/l.txt
base=$(echo "$base" | sed "s|<string name=\"launcher\">.*</string>|@L@|"); LX="<string name=\"launcher\">$(xml l)</string>"; base="${base%%@L@*}$LX${base#*@L@}"
fresh '<int name="look_design" value="1" />'; go MainActivity; sleep 3; go LauncherActivity; sleep 4; say "lock service: $(adb shell dumpsys activity services $P | grep -c 'ServiceRecord.*GuardService')"
adb shell am start -n $APP >/dev/null 2>&1; sleep 5; say "opened the locked app, in front now: $(top)"; shot lock 0; adb shell input keyevent 4; sleep 3; say "after back: $(top)"; adb shell am start -n $APP >/dev/null 2>&1; sleep 4; say "again: $(top)"; adb shell input keyevent 3; sleep 2
for k in 1 2 3 4 5 6; do adb shell am start -n $APP >/dev/null 2>&1; o=""; for z in 1 2 3 4 5 6; do sleep 1; case "$(top)" in *GuardActivity) o=$z; break;; esac; done; say "lock try $k: shown after ${o:-NEVER} s, $(top)"; adb shell input keyevent $([ $((k%2)) = 0 ] && echo 4 || echo 3); sleep 2; done
bad "lock"
for i in 1 2 3 4 5 6 7 8; do put dinacharya "$(echo "$base")"; adb shell am start -n $P/$C.LauncherActivity >/dev/null 2>&1; sleep 0.$((i%3+2)); adb shell am stopservice $P/$C.GuardService >/dev/null 2>&1; done; sleep 12; bad "lock started and stopped quickly"
adb shell input keyevent 3; sleep 1
# 8. after a restart the alarms are set again
say "== 8 restart"; allow; go MainActivity; sleep 4; b=$(adb shell dumpsys alarm | grep -c "$P"); adb reboot; sleep 20; adb wait-for-device; for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 4; done; sleep 15; adb root >/dev/null 2>&1; sleep 5; adb wait-for-device; sleep 15; say "alarms before $b, after the restart $(adb shell dumpsys alarm | grep -c "$P")"; shot restart 3; bad "restart"
adb shell cat $D/files/problems.log 2>/dev/null | cut -c1-400 | tail -25 | sed 's/^/@@LOG /'
exit 0
