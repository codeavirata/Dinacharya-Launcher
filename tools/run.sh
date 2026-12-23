lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
back() { adb shell input keyevent 4; sleep 1; }
adb shell settings put secure immersive_mode_confirmations confirmed
for t in "s 0" "c 1" "t 2"; do set -- $t; n=$1; d=$2
  prefs "$base$(T $d 1)"; dash; shot ${n}_home
  tap 324 2230; sleep 2; shot ${n}_routine; up 300; up 300; up 300; up 300; up 300; shot ${n}_routine3 1
  tap 540 2230; sleep 3; tap 540 700; sleep 1; shot ${n}_ana; up 500; shot ${n}_ana2
  go LauncherActivity; shot ${n}_launcher 4; adb shell input swipe 540 1700 540 500 200; sleep 2; back; shot ${n}_drawer 2; back
  go LauncherSettingsActivity --ei section 1; shot ${n}_focus 2; go LauncherSettingsActivity --ei section 1 --es card pauses; shot ${n}_pauses 2; back
  go ZenActivity --ez manual true; shot ${n}_monk 3; back
  go MainActivity --es open look; shot ${n}_look 3
  go AlarmActivity --ei kind 0 --ei src 7 --es title Lunch --ei blockKind 2 $A; shot ${n}_alarm 4
  prefs "$(T $d 1)"; go WelcomeActivity; shot ${n}_welcome 3
done
prefs "$base$(T 0 1)"; dash; tap 540 1452; shot s_change 3; up 500; shot s_change2 1
prefs "$base$(T 2 1)"; dash; tap 180 1100; sleep 1; shot t_sheet 3; back; go LauncherSettingsActivity --ei section 0 --es card list; shot t_list 2
for k in 0 1 2 3 4; do prefs "$base$(T 2 1 "<int name=\"day_style\" value=\"$k\" />")"; go LauncherActivity; shot look_$k 4; done
prefs "$base$(T 2 1 "<int name=\"day_style\" value=\"3\" />")"; go MainActivity --es open look; shot fh_look 3; go ThemeActivity; sleep 1; tap 400 1870; shot fh_theme 3
for l in hi ar; do prefs "$base$(T 2 1)"; lang $l; dash; tap 540 2230; sleep 3; shot l${l}_insights; go LauncherSettingsActivity --ei section 1; shot l${l}_focus 2; go LauncherActivity; shot l${l}_launcher 4; go ZenActivity --ez manual true; shot l${l}_monk 3; back; done; lang en
prefs "$base$(T 2 1)"; go ZenActivity --ez manual true; sleep 2; tap 540 2110; sleep 4; tap 900 2300; sleep 1; shot t_live 2
