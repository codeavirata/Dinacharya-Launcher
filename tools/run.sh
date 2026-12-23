at() { adb shell "date 1127${1}2026.00"; sleep 1; }
D() { echo "<int name=\"day_style\" value=\"$1\" />"; }
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton; sleep 8
find_tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep -i "text=\"[^\"]*$1\"" | grep -o 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' '); set -- $b; echo "@@NOTE tap at $b"; [ -n "$4" ] && tap $((($1+$3)/2)) $((($2+$4)/2)); }
# $1 design, $2 mode, $3 home look, $4 more prefs
home() { prefs "$base$(T $1 $2 "$(D $3)$4")"; go MainActivity; sleep 5; adb shell input keyevent 4; go LauncherActivity; sleep 3; }
look() { prefs "$base$(T $1 $2 "$(D $3)")"; go MainActivity; sleep 5; adb shell input keyevent 4; sleep 1; go MainActivity --es open look; sleep 2; }
lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
todo="<string name=\"todos\">2026-11-27&#9;S6&#9;0&#9;Read chapter 4&#10;2026-11-27&#9;S6&#9;1&#9;Note the articles&#10;</string>"
at 1126; home 1 1 4 "$todo"; shot sa_todo 2
home 1 1 4; shot sa_day 2
home 1 2 4; shot sa_dark 2
at 0530; home 1 1 4; shot sa_early 2
at 1810; home 1 1 4; shot sa_late 2
at 1126; keep=$base; base=$(echo "$keep" | sed 's/clock=1/clock=0/'); home 1 1 4; shot sa_noclock 2; base=$keep
adb shell wm size 1080x1920; sleep 3; home 1 1 4; shot sa_short 2; adb shell wm size reset; sleep 3
lang hi; home 1 1 4; shot sa_hi 2; lang en
look 1 1 0; up 900; shot tl_name 2; find_tap Display; up 900; up 900; shot lk_set 2
# the live wallpaper itself, on both screens
prefs "$base$(T 1 1 "$(D 4)")"; go MainActivity; sleep 7; shot wp1 1
find_tap "Set wallpaper"; sleep 2; shot wp2 1; find_tap "Home screen and lock screen"; find_tap "Home and lock screens"; sleep 5; shot wp3 1
adb shell dumpsys wallpaper | grep -i "mWallpaperComponent\|name=\|which" | head -6 | sed 's/^/@@NOTE /'
adb shell cmd package set-home-activity $P/$C.LauncherActivity | sed 's/^/@@NOTE /'
lock() { adb shell input keyevent 223; sleep 2; adb shell input keyevent 224; sleep 3; }
lk() { prefs "$base$(T $2 $3 "$(D $4)$5")"; adb shell input keyevent 3; sleep 4; lock; shot $1 1; }
lk lk_sun 1 1 4; adb shell input keyevent 82; sleep 1; shot lk_open0 0; sleep 3; adb shell input keyevent 3; shot lk_open 2
lk lk_sund 1 2 4; lk lk_line 1 1 3; lk lk_flat 1 1 0; lk lk_s 0 1 5; lk lk_c 1 1 5; lk lk_t 2 1 5; lk lk_day 1 1 1; lk lk_scen 1 1 2
at 2233; lk lk_sleep 1 0 5; at 1126
base=$(echo "$keep" | sed 's/top=8/top=8\&#10;lock=0/'); lk lk_off 1 1 4; base=$keep
adb shell input keyevent 82
