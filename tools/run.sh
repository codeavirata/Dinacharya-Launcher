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
# the real thing: the live server, the real date, the emulator's own location
B=https://dinacharya-invites.codeavirata.workers.dev
for q in '{"lat":28.6,"lon":77.2}' '{"lat":19.1,"lon":72.9}' '{"lat":999,"lon":1}'; do echo "@@NOTE POST $q -> $(curl -s -m 20 -w ' [%{http_code}]' -H 'content-type: application/json' -d "$q" $B/v1/weather | cut -c1-260)"; done
echo "@@NOTE invites $(curl -s -m 20 -o /dev/null -w '%{http_code}' $B/privacy/) policy $(curl -s -m 20 $B/privacy/ | grep -c 'Sun and weather') calm $(curl -s -m 20 $B/calm/manifest.tsv | wc -l)"
echo "@@NOTE site $(curl -sL -m 20 https://dinacharya.codeavirata.in/privacy | grep -o 'Last updated: [0-9A-Za-z ]*') $(curl -sL -m 20 https://dinacharya.codeavirata.in/privacy | grep -c 'id="sun-and-weather"')"
now() { adb shell "date $(TZ=Asia/Kolkata date +%m%d%H%M%Y.%S)"; }
adb shell am force-stop $P; adb shell "run-as $P rm -f shared_prefs/sky_state.xml"; now
adb shell cmd location set-location-enabled true; adb emu geo fix 77.2090 28.6139 | sed 's/^/@@NOTE geo /'
prefs "$base$(T 1 1 "$(D 5)")"; go MainActivity; sleep 5; adb emu geo fix 77.2090 28.6139 >/dev/null; go MainActivity --es open look; sleep 3; up 1000; up 700; adb emu geo fix 77.2091 28.6138 >/dev/null; sleep 25; shot live_set 1
adb shell "run-as $P cat shared_prefs/sky_state.xml" | cut -c1-400 | sed 's/^/@@NOTE state /'
go LauncherActivity; sleep 4; shot live_home 1
adb shell dumpsys location | grep -i "last location\|provider:" | head -8 | cut -c1-200 | sed 's/^/@@NOTE loc /'
adb shell "run-as $P cat files/problems.log" | cut -c1-900 | head -40 | sed 's/^/@@NOTE /'
