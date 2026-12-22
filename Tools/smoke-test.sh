#!/bin/bash
# Installs the published APK, updates it to the new one, starts it and fails on any crash. Needs a running emulator.
set -uo pipefail
PKG=org.telegram.messenger
NEW=$(find new -name '*.apk' | head -1)
mkdir -p smoke
version() { adb shell dumpsys package $PKG | grep -m1 versionCode; }
start() { # name
  adb logcat -c
  adb shell am force-stop $PKG
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null
  sleep 25
  adb exec-out screencap -p > "smoke/$1.png"
  adb logcat -d > "smoke/$1.log"
  if grep -A25 "FATAL EXCEPTION\|Fatal signal" "smoke/$1.log"; then echo "CRASH in $1"; exit 1; fi
  adb shell pidof $PKG || { echo "$1: the app is not running"; exit 1; }
}
adb install --abi arm64-v8a old.apk || exit 1
echo "published: $(version)"
start old
adb install -r --abi arm64-v8a "$NEW" || { echo "cannot update the published version"; exit 1; }
echo "updated: $(version)"
start updated
adb uninstall $PKG
adb install --abi arm64-v8a "$NEW" || exit 1
start clean
# the login screen, then random taps inside the app
SIZE=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1)
adb shell input tap $(( ${SIZE%x*} / 2 )) $(( ${SIZE#*x} * 88 / 100 ))
sleep 6
adb exec-out screencap -p > smoke/login.png
# offline: a random number typed on the login screen must never get a code
adb shell svc wifi disable; adb shell svc data disable; sleep 4
if adb shell ping -c1 -W3 1.1.1.1 >/dev/null 2>&1; then echo 'still online, random taps skipped'; echo OK; exit 0; fi
adb shell monkey -p $PKG --pct-syskeys 0 --throttle 150 -s 7 300 | tail -3
adb logcat -d > smoke/monkey.log
if grep -A25 "FATAL EXCEPTION\|Fatal signal" smoke/monkey.log; then echo "CRASH under random taps"; exit 1; fi
echo OK
