lang() { printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"lang\">$1</string></map>" > l.xml; adb push l.xml /data/local/tmp/l.xml >/dev/null; adb shell "run-as $P sh -c 'cat > shared_prefs/language.xml' < /data/local/tmp/l.xml"; }
adb shell settings put secure immersive_mode_confirmations confirmed
prefs "$base$(T 2 1)"; dash; tap 180 1100; shot t_sheet 4; go AlarmActivity --ei kind 0 --ei src 7 --es title Lunch --ei blockKind 2 $A; shot t_alarm 4
prefs "$base$(T 0 1)"; dash; tap 792 1232; shot s_break 4
prefs "$base$(T 2 1)"; lang ar; go ZenActivity --ez manual true; shot lar_monk 4; lang en
prefs "$base$(T 2 2)"; go ZenActivity --ez manual true; shot td_monk 4
