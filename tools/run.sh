nopro() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map></map>" > q.xml; adb push q.xml /data/local/tmp/q.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/pro.xml' < /data/local/tmp/q.xml"; }
lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
back() { adb shell input keyevent 4; sleep 1; }
for t in "s 0" "c 1" "t 2"; do set -- $t; n=$1; d=$2
  prefs "$base$(T $d 1)"; dash
  shot ${n}_home; tap 324 2230; sleep 2; shot ${n}_routine; up 300; shot ${n}_routine2 1
  tap 540 2230; sleep 3; shot ${n}_insights
  tap 756 2230; sleep 1; shot ${n}_backup
  tap 972 2230; sleep 1; shot ${n}_settings
  go LauncherActivity; shot ${n}_launcher 4; adb shell input swipe 540 1700 540 500 200; sleep 2; shot ${n}_drawer 3; back; back
  go AlarmActivity --ei kind 0 --ei src 7 --es title Lunch --ei blockKind 2 $A; shot ${n}_alarm 4
  go LauncherSettingsActivity --ei section 1; shot ${n}_focus 2; back
  go LauncherSettingsActivity --ei section 0; shot ${n}_homeset 2; back
  go InviteActivity; shot ${n}_invite 2; back
  go ChooseActivity; sleep 1; tap 540 1000; shot ${n}_choose 1; back
  go TourActivity --ez first_run true; sleep 1; tap 900 2200; shot ${n}_tour 2; adb shell am force-stop $P
  prefs "$base$(T $d 1)"; go SetupActivity --ez review true; shot ${n}_setupf 2; back
  go SetupActivity --ez review true --ei feature 1; shot ${n}_setup 2; back
  go SetupActivity --ez review true --ei feature 0; shot ${n}_setup0 2; back
  go ZenActivity --ez manual true; shot ${n}_monk 3; back
  go ThemeActivity; shot ${n}_theme 3; back
  prefs "$base$(T $d 1 "<string name=\"app_mode\">simple</string>")"; dash; shot ${n}_simple; go CalmGalleryActivity --ez setup true; shot ${n}_gallery 3; back
  prefs "$(T $d 1)"; go WelcomeActivity; shot ${n}_welcome 3
done
prefs "$base$(T 0 1)"; nopro; go ProActivity; shot s_pro 4; go CompareActivity; sleep 1; tap 540 900; shot s_compare 2
for t in "c 1" "t 2"; do set -- $t; prefs "$base$(T $2 1)"; go ProActivity; shot $1_pro 4; go CompareActivity; sleep 1; tap 540 900; shot $1_compare 2; done
prefs "$base$(T 0 1)"; dash; tap 792 1232; shot s_break 3; back; tap 204 1452; shot s_adjust 3; back; tap 540 1452; shot s_change 3
prefs "$base$(T 2 2)"; dash; shot td_home; go LauncherActivity; shot td_launcher 4; go LauncherSettingsActivity --ei section 1; shot td_focus 2; go ZenActivity --ez manual true; shot td_monk 3; go ProActivity; shot td_pro 3
prefs "$base$(T 0 2)"; dash; shot sd_home; go LauncherActivity; shot sd_launcher 4; go InviteActivity; shot sd_invite 2
prefs "$base$(T 1 2)"; dash; shot cd_home; go LauncherActivity; shot cd_launcher 4; go LauncherSettingsActivity --ei section 1; shot cd_focus 2
for l in hi ar; do prefs "$base$(T 2 1)"; lang $l; dash; shot l${l}_home; tap 540 2230; sleep 3; shot l${l}_insights; go LauncherSettingsActivity --ei section 1; shot l${l}_focus 2; go LauncherActivity; shot l${l}_launcher 4; done; lang en
adb shell settings put system font_scale 1.3; for t in "s 0" "c 1" "t 2"; do set -- $t; prefs "$base$(T $2 1)"; dash; shot $1b_home; tap 324 2230; sleep 2; shot $1b_routine; tap 972 2230; sleep 1; shot $1b_settings; go LauncherActivity; shot $1b_launcher 4; done; adb shell settings put system font_scale 1.0
prefs "$base$(T 2 1)"; go ZenActivity --ez manual true; sleep 2; tap 540 2100; sleep 3; shot t_live 2; adb shell am task lock stop; shot t_live2 2
