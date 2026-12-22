#!/bin/bash
# Clean installs of old.apk and the new APK in turn: start time, long main-thread stalls, ANRs. Needs a running emulator.
set -uo pipefail
PKG=org.telegram.messenger
NEW=$(find new -name '*.apk' | head -1)
mkdir -p smoke
adb root >/dev/null; sleep 5; adb wait-for-device
sleep 60 # the system settles after its first boot
for i in 1 2 3; do for v in old new; do
  [ $v = old ] && A=old.apk || A=$NEW
  adb uninstall $PKG >/dev/null 2>&1
  adb install --abi arm64-v8a "$A" >/dev/null || exit 1
  sleep 12
  adb logcat -c
  adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER $PKG/.DefaultIcon | grep -E 'TotalTime|Status' | tr '\n' ' '
  sleep 25
  adb logcat -d > smoke/$v$i.log
  adb exec-out screencap -p > smoke/$v$i.png
  echo "RESULT $v$i anr=$(grep -c 'ANR in org.telegram' smoke/$v$i.log) crash=$(grep -c 'FATAL EXCEPTION' smoke/$v$i.log) skipped=$(grep -oE 'Skipped [0-9]+' smoke/$v$i.log | grep -oE '[0-9]+' | tr '\n' ',') widget_deaths=$(grep -c 'WidgetEngineService.*has died' smoke/$v$i.log) load=$(adb shell cat /proc/loadavg)"
done; done
adb pull /data/anr smoke/anr >/dev/null 2>&1
true
