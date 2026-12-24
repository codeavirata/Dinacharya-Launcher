at() { adb shell "date 1127${1}2026.00"; sleep 1; }
D() { echo "<int name=\"day_style\" value=\"$1\" />"; }
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton; sleep 8
find_tap() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; b=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep "text=\"[^\"]*$1\"" | grep -o 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' '); set -- $b; echo "@@NOTE tap at $b"; [ -n "$4" ] && tap $((($1+$3)/2)) $((($2+$4)/2)); }
# $1 design, $2 mode, $3 home look, $4 more prefs
home() { prefs "$base$(T $1 $2 "$(D $3)$4")"; go MainActivity; sleep 5; adb shell input keyevent 4; go LauncherActivity; sleep 3; }
look() { prefs "$base$(T $1 $2 "$(D $3)")"; go MainActivity; sleep 5; adb shell input keyevent 4; sleep 1; go MainActivity --es open look; sleep 2; }
lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
adb shell pm grant $P android.permission.ACCESS_COARSE_LOCATION 2>&1 | sed 's/^/@@NOTE grant /'
# sky WORD DEGREES: the weather of this hour in New Delhi, as if just fetched ("sky none": no weather)
sky() { adb shell am force-stop $P; n=$(adb shell date +%s | tr -d '\r'); s=$((n-n%3600)); hrs=""; for i in -1 0 1 2 3; do hrs="$hrs$((s+i*3600)),$1,$2;"; done; [ "$1" = none ] && hrs=""
printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><float name=\"lat\" value=\"28.6\" /><float name=\"lon\" value=\"77.2\" /><long name=\"placed_at\" value=\"${n}000\" /><long name=\"fetched_at\" value=\"${n}000\" /><long name=\"next_at\" value=\"$((n+36000))000\" /><string name=\"hours\">$hrs</string></map>" > k.xml; adb push k.xml /data/local/tmp/k.xml >/dev/null; adb shell "run-as $P sh -c 'mkdir -p shared_prefs; cat > shared_prefs/sky_state.xml' < /data/local/tmp/k.xml"; }
# w HHMM word degrees design mode look name
w() { at $1; sky $2 $3; home $4 $5 $6; shot $7 1; }
w 0655 clear 9 1 1 4 sun_1
w 1150 fair 21 1 1 4 sun_2
w 1320 rain 18 1 1 4 sun_3
w 1715 clear 20 1 1 4 sun_4
w 1930 clear 14 1 1 4 sun_5
w 1150 fair 21 1 2 4 sund_2
w 1320 thunder 18 1 2 4 sund_3
w 1930 clear 14 1 2 4 sund_5
w 0655 fair 9 1 1 5 cl_1
w 1150 clear 21 1 1 5 cl_2
w 1320 heavyrain 18 1 1 5 cl_3
w 1720 fair 19 1 1 5 cl_4
w 1930 clear 14 1 2 5 cl_5
w 0655 clear 9 0 1 5 su_1
w 1150 cloudy 20 0 1 5 su_2
w 1320 snow 0 0 1 5 su_3
w 1720 clear 19 0 1 5 su_4
w 1930 cloudy 14 0 2 5 su_5
w 0655 fog 7 2 1 5 tw_1
w 1150 clear 21 2 1 5 tw_2
w 1320 rain 18 2 2 5 tw_3
w 1720 fair 19 2 1 5 tw_4
w 1930 clear 14 2 2 5 tw_5
w 1150 fair 21 1 1 3 dl_1
w 1320 thunder 18 1 1 3 dl_2
w 1930 clear 14 1 2 3 dl_3
w 1150 fair 21 1 1 1 ds_1
w 1320 rain 18 1 1 1 ds_2
w 1930 clear 14 1 1 1 ds_3
w 1150 cloudy 21 1 1 2 sc_1
w 1720 clear 18 1 1 2 sc_2
w 1320 snow 0 1 1 2 sc_3
w 1150 fair 21 1 1 0 tl_1
at 1150; sky fair 21
look 1 1 5; find_tap "Sun and weather"; up 1000; shot ap_1 1; up 700; shot ap_2 1
sky fair 21; look 1 2 5; up 1000; up 700; shot ap_3 1
lang hi; sky heavyrain 21; home 1 1 5; shot hi_1 1; look 1 1 5; up 1000; up 700; shot hi_2 1
lang ar; sky thunder 21; home 1 1 5; shot ar_1 1; lang ta; sky fair 21; home 1 1 4; shot ta_1 1; lang en
sky fair 21; prefs "$base$(T 1 1 "$(D 5)")<string name=\"app_mode\">simple</string>"; go MainActivity; sleep 5; shot sm_1 1; up 900; shot sm_2 1; find_tap "Sun and weather"; sleep 2; shot sm_3 1; go LauncherActivity; sleep 3; shot sm_4 1
adb shell pm revoke $P android.permission.ACCESS_COARSE_LOCATION; look 1 1 5; up 1000; up 700; shot no_1 1; find_tap "Use my approximate location"; sleep 2; shot no_2 1
adb shell "run-as $P cat shared_prefs/sky_state.xml" | head -5 | sed 's/^/@@NOTE state /'
adb shell "run-as $P cat files/problems.log" | cut -c1-900 | head -40 | sed 's/^/@@NOTE /'
