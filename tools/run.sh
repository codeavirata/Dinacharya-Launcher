at() { adb shell "date 1127${1}2026.00"; sleep 1; }
D() { echo "<int name=\"day_style\" value=\"$1\" />"; }
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton; sleep 8
adb shell dumpsys window | grep -i "navigationBars" | head -3 | sed 's/^/@@NOTE /'
find_tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"[^\"]*$1\"" | grep -o 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' '); set -- $b; echo "@@NOTE tap at $b"; [ -n "$4" ] && tap $((($1+$3)/2)) $((($2+$4)/2)); }
page() { prefs "$base$(T $1 $2 "$(D $3)")"; go MainActivity --es open look; sleep 2; }
page 2 0 3; shot ap1 4; up 900; shot ap2 1; up 700; shot ap3 1
page 0 0 5; shot s_ap1 4; up 900; shot s_ap2 1
page 1 0 5; shot c_ap1 4; up 900; shot c_ap2 1
at 2233; page 2 1 3; up 900; shot mode0 1; find_tap Dark; shot mode1 4; up 900; shot mode2 1; at 1046
lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
prefs "$base$(T 2 0 "$(D 5)")"; lang hi; go MainActivity --es open look; sleep 2; up 900; shot lhi_ap 2; lang en
home() { prefs "$base$(T $1 $2 "$(D $3)")"; go MainActivity; sleep 5; go LauncherActivity; sleep 3; }
for k in 3 4 5 1 0; do home 2 0 $k; shot h_$k 2; done; home 0 0 5; shot h_s 2; home 1 0 5; shot h_c 2
at 2233; home 2 0 3; shot n_sleep 3
