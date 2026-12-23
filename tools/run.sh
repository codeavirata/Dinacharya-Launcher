for t in "s 0" "c 1" "t 2"; do set -- $t; n=$1; d=$2
  prefs "$base$(T $d 1)"; dash
  shot ${n}_home; up 900; shot ${n}_home2 1
  tap 324 2230; sleep 2; shot ${n}_routine; up 300; shot ${n}_routine2 1
  tap 540 2230; sleep 3; shot ${n}_insights; up 300; shot ${n}_insights2 1
  tap 756 2230; sleep 1; shot ${n}_backup
  tap 972 2230; sleep 1; shot ${n}_settings; up 500; shot ${n}_settings2 1
  go MainActivity --es open look; shot ${n}_look 3; up 700; shot ${n}_look2 1
  go LauncherActivity; shot ${n}_launcher 4; adb shell input swipe 540 1700 540 500 200; shot ${n}_drawer 3; adb shell input keyevent 4; adb shell input keyevent 4
  go AlarmActivity --ei kind 0 --ei src 7 --es title Lunch --ei blockKind 2 $A; shot ${n}_alarm 4
  go AlarmActivity --ei kind 0 --ez wake true --ei src 0 --es title Wake --ei blockKind 3 $A; shot ${n}_wake 4
  go AlarmActivity --ei kind 1 --ei src 17 --es title Sleep --ei blockKind 4 --el plannedBed $MID $A; shot ${n}_bed 4
  prefs "$base$(T $d 2)"; dash
  shot ${n}d_home; tap 324 2230; sleep 2; shot ${n}d_routine; tap 540 2230; sleep 3; shot ${n}d_insights; tap 972 2230; sleep 1; shot ${n}d_settings
  go LauncherActivity; shot ${n}d_launcher 4; go AlarmActivity --ei kind 0 --ei src 7 --es title Lunch --ei blockKind 2 $A; shot ${n}d_alarm 4
done
for k in 0 1 2 3 4; do prefs "$base$(T 1 1 "<int name=\"day_style\" value=\"$k\" />")"; go LauncherActivity; shot look_$k 4; done
