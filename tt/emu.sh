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

# 1. a first install, walked through as a new person does
say "== 1 first install"; adb install out/new.apk 2>&1 | tail -1 | sed 's/^/@@NOTE /'
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 8; shot first 1; say "top $(top)"
last=""
for i in $(seq 1 34); do dump; hit=""
  for w in "Get started" "Next" "Continue" "Start using" "Use this" "Done" "Finish" "Not now" "Skip for now" "Skip" "Later" "Go to my home" "Go" "OK" "Got it" "Open the dashboard" "Allow" "While using the app"; do q=$(python3 tt/ui.py "$w" 2>/dev/null) && { hit="$w"; break; }; done
  [ -z "$hit" ] && { say "step $i: no known button, $(top)"; shot walk$i 0; adb shell input keyevent 4; sleep 2; [ "$last" = none ] && break; last=none; continue; }
  last="$hit"; say "step $i $(top) -> $hit"; [ $((i%4)) = 1 ] && shot walk$i 0; adb shell input tap $q; sleep 3; done
shot walkend 1; bad "first install"

# 2. updates from the versions before
for old in old131 old138; do
  say "== 2 update from $old"; adb uninstall $P >/dev/null; adb install out/$old.apk 2>&1 | tail -1 | sed 's/^/@@NOTE /'; put dinacharya "$base"; pro; allow
  go MainActivity; sleep 6; go LauncherActivity; sleep 4; [ $old = old131 ] && shot ${old}_before 1; bad "$old before the update"
  adb shell cat $D/shared_prefs/dinacharya.xml > before.xml
  adb install -r out/new.apk 2>&1 | tail -1 | sed 's/^/@@NOTE /'; sleep 4; bad "$old: the update itself"
  say "alarms after the update, app not opened: $(adb shell dumpsys alarm | grep -c "$P")"
  go LauncherActivity; sleep 5; shot ${old}_home 1; go MainActivity; sleep 6; shot ${old}_dash 1; adb shell cat $D/shared_prefs/dinacharya.xml > after.xml
  python3 - <<'PY'
import xml.etree.ElementTree as E
g=lambda f:{x.get('name'):(x.get('value') or x.text) for x in E.parse(f).getroot()}
a,b=g('before.xml'),g('after.xml'); lost=[k for k in a if k not in b]
r=lambda t:[l for l in (t or '').split('\n') if l[:2] in('B\t','G\t')]
print('@@NOTE kept',len(a),'settings, lost',lost,'; routine the same:',r(a.get('routine'))==r(b.get('routine')),len(r(a.get('routine'))))
PY
  bad "after the update from $old"
done

# 3. every screen, in three looks
fresh() { adb shell am force-stop $P; adb shell pm clear $P >/dev/null; put dinacharya "$base$1<string name=\"study\">$(xml s)</string>"; pro; allow; }
MID=$(adb shell date +%s | tr -d '\r')000
scr="MainActivity LauncherActivity LauncherSettingsActivity ChooseActivity ThemeActivity CalmGalleryActivity SetupActivity TourActivity ProActivity InviteActivity CircleActivity CompareActivity PerformanceActivity ReportActivity GuardActivity WelcomeActivity ZenActivity FeedbackActivity StudyActivity"
sweep() { for s in $scr; do go $s; sleep 2.5; [ "$2" = y ] && shot $1_$s 0; adb shell am force-stop $P; done; for t in home routine circle insights settings look alarms backup; do adb shell am start -n $P/$C.MainActivity --es open $t >/dev/null 2>&1; sleep 3; [ "$2" = y ] && shot $1_tab_$t 0; for k in 1 2 3; do adb shell input swipe 540 1700 540 500 300; done; sleep 1; done
for pg in timer exams syllabus revise tests time subject; do adb shell am start -n $P/$C.StudyActivity --es page $pg --es subject Polity >/dev/null 2>&1; sleep 1.5; done
for pg in live rooms common person result task notices join mine share timer; do adb shell am start -n $P/$C.CircleMoreActivity --es circle none --es page $pg >/dev/null 2>&1; sleep 1.5; done
for k in 0 1 2 3; do adb shell am start -n $P/$C.AlarmActivity --ei kind $k --ei src 1 --es title Maths --ei blockKind 0 --es day 2026-11-27 --el slotStart $((MID-60000)) --el slotEnd $((MID+3600000)) --el time $MID >/dev/null 2>&1; sleep 2.5; [ "$2" = y ] && shot $1_alarm$k 0; adb shell am force-stop $P; done; bad "every screen, $1"; }
say "== 3 screens"; fresh '<int name="look_design" value="1" /><int name="look_mode" value="1" />'; sweep light y
fresh '<int name="look_design" value="1" /><int name="look_mode" value="2" />'; sweep dark
fresh '<int name="look_design" value="0" /><int name="look_mode" value="1" /><string name="app_mode">simple</string>'; go LauncherActivity; shot simple 3; sweep minimal

# 4. large text on a small phone, a tablet, and a language read from the right
say "== 4 sizes"; adb shell settings put system font_scale 1.3; adb shell wm size 720x1280; adb shell wm density 320; fresh '<int name="look_design" value="1" /><int name="look_mode" value="1" />'
for s in MainActivity LauncherActivity ThemeActivity ProActivity; do go $s; sleep 4; shot small_$s 0; done; bad "small phone, large text"
adb shell settings put system font_scale 1.0; adb shell wm size 1600x2560; adb shell wm density 320; for s in MainActivity LauncherActivity; do adb shell am force-stop $P; go $s; sleep 4; shot tablet_$s 0; done; bad "tablet"; adb shell wm size reset; adb shell wm density reset
put language '<string name="lang">ar</string>'; adb shell am force-stop $P; go MainActivity; sleep 4; shot arabic 0; bad arabic

# 5. a real alarm, also while the phone sleeps
say "== 5 alarm"; adb shell pm clear $P >/dev/null; adb shell "date 112709202026.00"; put dinacharya "$base<boolean name=\"alarms_worked_once\" value=\"true\" />"; pro; allow; go MainActivity; sleep 6; adb shell input keyevent 3
adb shell dumpsys alarm | grep -A3 "$P" | grep -i "origWhen\|when=\|tag=" | head -6 | sed 's/^ */@@NOTE /'
adb shell input keyevent 223; sleep 2; adb shell dumpsys battery unplug; adb shell dumpsys deviceidle force-idle | sed 's/^/@@NOTE idle /'; adb shell "date 112709242026.40"; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null 2>&1; adb shell dumpsys deviceidle force-idle >/dev/null
for i in 1 2 3 4 5 6 7 8 9; do sleep 5; s=$(adb shell dumpsys activity services $P | grep -c "ServiceRecord.*AlarmService"); [ "$s" != 0 ] && break; done; say "alarm service running=$s after $((i*5+0)) s, now $(adb shell date +%H:%M:%S), top $(top)"
shot alarm_rings 2; adb shell dumpsys notification | grep -c "pkg=$P" | sed 's/^/@@NOTE notifications /'; adb shell dumpsys deviceidle unforce >/dev/null; adb shell dumpsys battery reset; adb shell input keyevent 224; bad "real alarm"

# 6. ten thousand random taps, in both kinds of home
for m in routine simple; do say "== 6 random taps $m"; fresh "<int name=\"look_design\" value=\"1\" /><string name=\"app_mode\">$m</string>"; adb shell cmd package set-home-activity $P/$C.LauncherActivity >/dev/null 2>&1; go MainActivity; sleep 3
for seed in 11 22 33; do adb shell monkey -p $P -s $seed --throttle 40 --pct-syskeys 0 --pct-anyevent 0 --pct-appswitch 8 --pct-touch 58 --pct-motion 22 --pct-nav 6 --pct-majornav 6 --ignore-security-exceptions 2500 > m.txt 2>&1; tail -2 m.txt | tr '\n' ' ' | sed 's/^/@@NOTE monkey /'; echo; grep -m3 -E "^// (CRASH|NOT RESPONDING)" m.txt | sed 's/^/@@NOTE /'; adb shell am force-stop $P; bad "random taps $m $seed"; done; done

# 7. speed and memory
say "== 7 speed"; fresh '<int name="look_design" value="1" />'; for s in MainActivity LauncherActivity; do for i in 1 2 3; do adb shell am force-stop $P; sleep 1; adb shell am start -W -n $P/$C.$s | grep TotalTime | tr -d '\r' | sed "s/^/@@NOTE $s /"; done; sleep 4; adb shell dumpsys meminfo $P | grep -m1 -E "TOTAL( PSS)?:? " | sed "s/^ */@@NOTE memory /"; done

# 8. after a restart the alarms are set again
say "== 8 restart"; allow; go MainActivity; sleep 4; b=$(adb shell dumpsys alarm | grep -c "$P"); adb reboot; sleep 20; adb wait-for-device; for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 4; done; adb root >/dev/null 2>&1; sleep 25; adb wait-for-device; say "alarms before $b, after the restart $(adb shell dumpsys alarm | grep -c "$P")"; shot restart 3; bad "restart"
adb shell cat $D/files/problems.log 2>/dev/null | cut -c1-400 | tail -25 | sed 's/^/@@LOG /'
exit 0
