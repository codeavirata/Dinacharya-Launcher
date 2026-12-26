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
bad() { [ "$(adb get-state 2>/dev/null | tr -d "\r")" = device ] || { say "NO PHONE at $1"; exit 1; }; n=$(adb logcat -d -b crash | grep -c "Process: $P\|>>> $P"); a=$(adb logcat -d | grep -c "ANR in $P"); if [ "$n" != 0 ] || [ "$a" != 0 ]; then say "BAD $1 crashes=$n anr=$a"; adb logcat -d -b crash | grep -A 28 "FATAL\|>>> $P" | head -60 | sed 's/^/@@CRASH /'; adb logcat -d | grep -A 12 "ANR in $P" | head -20 | sed 's/^/@@ANR /'; else say "OK $1"; fi; adb logcat -b all -c 2>/dev/null; }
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
# 5. a real alarm, also while the phone sleeps
say "== 5 alarm"; adb shell pm clear $P >/dev/null; adb shell "date 112709202026.00"; put dinacharya "$base<boolean name=\"alarms_worked_once\" value=\"true\" />"; pro; allow; go MainActivity; sleep 6; adb shell input keyevent 3
adb shell dumpsys alarm | grep -A3 "$P" | grep -i "origWhen\|when=\|tag=" | head -6 | sed 's/^ */@@NOTE /'
adb shell input keyevent 223; sleep 2; adb shell dumpsys battery unplug; adb shell dumpsys deviceidle force-idle | sed 's/^/@@NOTE idle /'; adb shell "date 112709242026.40"; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; adb shell dumpsys deviceidle force-idle >/dev/null
for i in 1 2 3 4 5 6 7 8 9; do sleep 5; s=$(adb shell dumpsys activity services $P | grep -c "ServiceRecord.*AlarmService"); [ "$s" != 0 ] && break; done; say "alarm service running=$s after $((i*5+0)) s, now $(adb shell date +%H:%M:%S), top $(top)"
shot alarm_rings 2; adb shell dumpsys notification | grep -c "pkg=$P" | sed 's/^/@@NOTE notifications /'; adb shell dumpsys deviceidle unforce >/dev/null; adb shell dumpsys battery reset; adb shell input keyevent 224; bad "real alarm"

# 5b. the study timer ends by itself, the revision reminder, and a whole Monk run of a person without Pro
tapon() { dump; z=$(python3 tt/ui.py "$1" 2>/dev/null) && adb shell input tap $z || say "no $1"; sleep ${2:-2}; }
say "== 5b study"; NOW=$(adb shell date +%s | tr -d '\r')000; ST="$(xml s)R	Polity	$((NOW-1410000))	0	25&#10;"
fresh "<int name=\"look_design\" value=\"1\" /><boolean name=\"alarms_worked_once\" value=\"true\" /><string name=\"study\">$ST</string>"; go MainActivity; sleep 5; adb shell input keyevent 3; say "study notification: $(adb shell dumpsys notification --noredact | grep -c 'study_now')"
sleep 110; say "after its end: $(adb shell dumpsys notification --noredact | grep -A0 'android.title=' | tr -d '\r' | tr '\n' ' ' | cut -c1-300)"; adb shell cat $D/shared_prefs/dinacharya.xml | tr '\n' '~' | grep -o 'H	Polity	20784	[0-9]*' | sed 's/^/@@NOTE counted /'; adb shell cat $D/shared_prefs/dinacharya.xml | grep -c '^R	' | sed 's/^/@@NOTE still running /'
adb shell dumpsys alarm | grep -c "study_remind" | sed 's/^/@@NOTE reminder alarms /'
adb shell "date 112807582026.00"; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; go MainActivity; sleep 4; adb shell input keyevent 3; adb shell "date 112808012026.00"; sleep 60; say "revision: $(adb shell dumpsys notification --noredact | grep 'android.title=' | tr -d '\r' | tr '\n' ' ' | cut -c1-300)"; bad "study timer"
say "== 5c monk without Pro"; adb shell am force-stop $P; adb shell pm clear $P >/dev/null; put dinacharya "$base<int name=\"look_design\" value=\"1\" /><boolean name=\"alarms_worked_once\" value=\"true\" />"; allow; go ZenActivity; sleep 3; tapon "15m" 1; shot monk_ask 0; tapon "Enter Monk mode" 5; shot monk_on 0; adb shell input keyevent 3; sleep 3; say "after Home: $(top)"; adb shell am start -n com.android.settings/.Settings >/dev/null 2>&1; sleep 3; say "after opening Settings: $(top)"
sleep 905; shot monk_end 0; tapon "See my result" 4; shot monk_result 0; bad "monk without Pro"

# 6. ten thousand random taps, in both kinds of home
for m in routine simple; do say "== 6 random taps $m"; fresh "<int name=\"look_design\" value=\"1\" /><string name=\"app_mode\">$m</string>"; adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1; go MainActivity; sleep 3
for seed in 11 22 33; do adb shell monkey -p $P -s $seed --throttle 40 --pct-syskeys 0 --pct-anyevent 0 --pct-appswitch 8 --pct-touch 58 --pct-motion 22 --pct-nav 6 --pct-majornav 6 --ignore-security-exceptions 2500 > m.txt 2>&1; tail -2 m.txt | tr '\n' ' ' | sed 's/^/@@NOTE monkey /'; echo; grep -m3 -E "^// (CRASH|NOT RESPONDING)" m.txt | sed 's/^/@@NOTE /'; adb shell am force-stop $P; bad "random taps $m $seed"; done; done

exit 0
