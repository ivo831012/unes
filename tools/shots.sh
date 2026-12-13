#!/bin/bash
# Снимки на всички екрани и облици в емулатора.
set -x
mkdir -p shots
adb root || true
sleep 3
adb shell settings put global auto_time 0
adb shell setprop persist.sys.timezone Europe/Sofia
adb shell "date 121320422026.00" || true
adb shell settings put global hide_error_dialogs 1 || true
sleep 20
adb install -r Unes.apk
P=bg.anastasov.unes
adb shell pm grant $P android.permission.POST_NOTIFICATIONS || true
shot() { sleep "${2:-4}"; adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1; sleep 1; adb exec-out screencap -p > "shots/$1.png"; }
start() { adb shell am start -n $P/.MainActivity "$@" >/dev/null; }

start --ez shot_onboard true
shot onboarding 5
start --es shot_look A --es shot_tab today --ez shot_demo true
shot A-today 6
for L in A B C D; do
  start --es shot_look $L --es shot_tab today; shot $L-today
  start --es shot_look $L --es shot_tab sleep; shot $L-sleep
  start --es shot_look $L --es shot_tab alarm; shot $L-alarm
  start --es shot_look $L --es shot_tab ritual --ei shot_step 2; shot $L-ritual
done
start --es shot_look C --es shot_tab ritual --ei shot_step 0; shot C-ritual-list
start --es shot_look A --es shot_tab ritual --ei shot_step 3; shot A-scan
start --es shot_look B --es shot_tab ritual --ei shot_step 4; shot night
start --es shot_look A --es shot_tab guide; shot guide
start --es shot_look A --es shot_tab me; shot me
adb shell input swipe 500 1800 500 600 400; shot me-2 2
adb shell input swipe 500 1800 500 600 400; shot me-3 2
adb shell am start -n $P/.WakeActivity >/dev/null; shot wake 5
adb shell input keyevent KEYCODE_BACK
adb shell am start -n $P/.WakeActivity --ez dawn true >/dev/null; shot dawn 5
adb logcat -d -b crash > shots/crash.txt || true
adb logcat -d | grep -E "AndroidRuntime|FATAL|bg.anastasov" | tail -200 > shots/log.txt || true
find shots -empty -delete
ls -la shots
