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
back_() { [ "$(adb get-state 2>/dev/null | tr -d "\r")" = device ] && return; say "connection lost at $1; the emulator program runs: $(pgrep -fc qemu-system)"; sleep 5; tail -70 live.txt | cut -c1-230 | sed 's/^/@@CRASHLOG /'; tail -30 m.txt | cut -c1-160 | sed 's/^/@@CRASH /'; ps -eo pid,pcpu,stat,etime,comm | grep -i qemu | head -3 | sed 's/^/@@NOTE proc /'; sudo dmesg | grep -i 'segfault\|trap\|killed\|qemu\|oom' | tail -8 | cut -c1-260 | sed 's/^/@@NOTE dmesg /'; free -m | head -2 | tail -1 | sed 's/^/@@NOTE mem /'; (echo "auth $(cat ~/.emulator_console_auth_token 2>/dev/null)"; sleep 1; echo "vm status"; echo "avd status"; sleep 2; echo quit) | timeout 10 nc localhost 5554 | tr -d '\r' | tail -6 | sed 's/^/@@NOTE console /'; exit 1; }
bad() { back_ "$1";   n=$(adb logcat -d -b crash | grep -c "Process: $P\|>>> $P"); a=$(adb logcat -d | grep -c "ANR in $P"); if [ "$n" != 0 ] || [ "$a" != 0 ]; then say "BAD $1 crashes=$n anr=$a"; adb logcat -d -b crash | grep -A 28 "FATAL\|>>> $P" | head -60 | sed 's/^/@@CRASH /'; adb logcat -d | grep -A 12 "ANR in $P" | head -20 | sed 's/^/@@ANR /'; else say "OK $1"; fi; adb logcat -b all -c 2>/dev/null; }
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
# 6. ten thousand random taps, in both kinds of home
(while true; do timeout 1500 $(type -P adb) logcat -v time >> live.txt 2>/dev/null; sleep 1; done) &
for turn in 1 2 3; do m=routine; say "== turn $turn routine"; fresh "<int name=\"look_design\" value=\"1\" /><string name=\"app_mode\">$m</string>"; adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1; go MainActivity; sleep 3
adb shell "rm -f /data/anr/*"
adb shell monkey -p $P -s 11 --throttle 40 --pct-syskeys 0 --pct-anyevent 0 --pct-appswitch 8 --pct-touch 58 --pct-motion 22 --pct-nav 6 --pct-majornav 6 --ignore-security-exceptions -v -v 2500 > m.txt 2>&1; grep -E "Events injected|System appears" m.txt | tr '\n' ' ' | sed 's/^/@@NOTE monkey /'; echo; sleep 6
for x in $(adb shell ls /data/anr | tr -d '\r'); do say "trace $x"; adb shell cat /data/anr/$x > tr.txt; grep -m1 -A 45 '^"main"' tr.txt | cut -c1-200 | sed 's/^/@@NOTE T /'; grep -m1 -A 14 '^"RenderThread"' tr.txt | cut -c1-160 | sed 's/^/@@NOTE R /'; done
adb logcat -d | grep -E "Skipped [0-9]+ frames|Davey" | tail -12 | cut -c1-200 | sed 's/^/@@NOTE F /'; adb logcat -d | grep -A 40 "ANR in $P" | grep "%" | head -14 | cut -c1-160 | sed 's/^/@@NOTE CPU /'
adb shell am force-stop $P; bad "routine 11 turn $turn"; done
exit 0
