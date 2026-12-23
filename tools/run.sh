at() { adb shell "date 1127${1}2026.00"; sleep 1; }
D() { echo "<int name=\"day_style\" value=\"$1\" />"; }
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton; sleep 8
find_tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"[^\"]*$1\"" | grep -o 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' '); set -- $b; echo "@@NOTE tap at $b"; [ -n "$4" ] && tap $((($1+$3)/2)) $((($2+$4)/2)); }
# $1 design, $2 mode, $3 home look, $4 more prefs
home() { prefs "$base$(T $1 $2 "$(D $3)$4")"; go MainActivity; sleep 5; adb shell input keyevent 4; go LauncherActivity; sleep 3; }
look() { prefs "$base$(T $1 $2 "$(D $3)")"; go MainActivity; sleep 5; adb shell input keyevent 4; sleep 1; go MainActivity --es open look; sleep 2; }
lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
todo="<string name=\"todos\">2026-11-27&#9;S6&#9;0&#9;Read chapter 4&#10;2026-11-27&#9;S6&#9;1&#9;Note the articles&#10;</string><string name=\"library\">DINALIB1&#10;until=9223372036854775807&#10;auto=0&#10;days=0&#10;start=540&#10;end=600&#10;</string>"
home 1 1 5 "$todo"; shot cl_todo 2
home 1 2 5 "$todo"; shot cl_todo_d 2
keep=$base; base=$(echo "$keep" | sed 's/top=8/top=14/; s/bottom=9/bottom=16/'); home 1 1 5; shot cl_space 2; base=$keep
home 0 1 5; shot s_day 2
home 2 1 3; shot f_day 2
at 2233; home 1 0 5 "<int name=\"sleep_screen\" value=\"0\" />"; shot cl_night 2; at 1046
look 1 1 5; up 900; shot m0 1; find_tap Dark; shot m1 4
look 0 0 5; up 900; shot ap_s2 1
lang hi; look 1 0 5; up 900; shot ap_hi 2; lang ta; look 1 0 5; up 900; shot ap_ta 2; lang en
look 1 1 5; find_tap Clean; shot th 4
look 0 1 5; find_tap Sunrise; shot th0 4
