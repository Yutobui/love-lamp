#!/usr/bin/env bash
# 在模擬手機上打開 App，確認畫面有出來、沒有當掉
set -euo pipefail
PKG=io.github.yutobui.lovelamp
adb install -r LoveLamp.apk
adb logcat -c
adb shell am start -W -n "$PKG/.MainActivity"
sleep 15
adb exec-out screencap -p > screen.png
ok=0
for i in 1 2 3 4 5; do
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb shell cat /sdcard/ui.xml > ui.xml || true
  if grep -qE '想念日記|在想你' ui.xml; then ok=1; break; fi
  sleep 5
done
grep -oE 'text="[^"]+"' ui.xml | head -40 || true
adb shell pidof "$PKG"
if adb logcat -d | grep -A15 'FATAL EXCEPTION'; then echo 'App 當掉了'; exit 1; fi
[ "$ok" = 1 ] || { echo '畫面沒有出來'; adb logcat -d | grep -i chromium | tail -20; exit 1; }
echo 'SMOKE OK'
