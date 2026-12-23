at() { adb shell "date 1127${1}2026.00"; sleep 1; }
D() { echo "<int name=\"day_style\" value=\"$1\" />"; }
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton; sleep 8
find_tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"[^\"]*$1\"" | grep -o 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' '); set -- $b; echo "@@NOTE tap at $b"; [ -n "$4" ] && tap $((($1+$3)/2)) $((($2+$4)/2)); }
# $1 design, $2 mode, $3 home look, $4 more prefs
home() { prefs "$base$(T $1 $2 "$(D $3)$4")"; go MainActivity; sleep 5; adb shell input keyevent 4; go LauncherActivity; sleep 3; }
look() { prefs "$base$(T $1 $2 "$(D $3)")"; go MainActivity; sleep 5; adb shell input keyevent 4; sleep 1; go MainActivity --es open look; sleep 2; }
lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
todo="<string name=\"todos\">2026-11-27&#9;S4&#9;0&#9;Read chapter 4&#10;2026-11-27&#9;S4&#9;1&#9;Note the articles&#10;</string>"
home 1 1 5; shot cl_day 2
home 1 2 5; shot cl_dark 2
home 1 1 5 "$todo"; shot cl_todo 2
at 0530; home 1 1 5; shot cl_early 2
at 1810; home 1 1 5; shot cl_late 2
at 2010; home 1 0 5; shot cl_eve 2
at 1046
keep=$base; base=$(echo "$base" | sed 's/fmt24=0/fmt24=1/'); home 1 1 5; shot cl_24 2
base=$(echo "$keep" | sed 's/clock=1/clock=0/'); home 1 1 5; shot cl_noclock 2
base=$(echo "$keep" | sed 's/top=8/top=14/; s/bottom=9/bottom=16/'); home 1 1 5; shot cl_space 2
base=$keep
adb shell wm size 1080x1920; sleep 3; home 1 1 5; shot cl_short 2; adb shell wm size reset; sleep 3
lang hi; home 1 1 5; shot cl_hi 2; lang ar; home 1 1 5; shot cl_ar 2; lang en
look 1 0 5; shot ap_c1 3; up 900; shot ap_c2 1; up 700; shot ap_c3 1
look 0 0 5; shot ap_s1 3; up 900; shot ap_s2 1
look 2 0 3; shot ap_t1 3; up 900; shot ap_t2 1
look 1 1 5; up 900; shot m0 1; find_tap Dark; shot m1 4
lang hi; look 1 0 5; up 900; shot ap_hi 2; lang en
prefs "$base$(T 1 1 "$(D 5)")"; go MainActivity; sleep 5; adb shell input keyevent 4; sleep 1; adb shell "run-as $P am start -n $P/$C.ThemeActivity" ; sleep 4; shot th 2
