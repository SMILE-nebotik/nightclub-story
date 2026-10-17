#!/bin/bash
# Install a build on the tablet, launch it, dump the interesting log lines.
#   usage: ./deploy.sh <version-tag>
TAG="${1:?usage: deploy.sh <version-tag>}"
export PATH="$HOME/Library/Android/sdk/platform-tools:$PATH"
D=1cb46c19
PKG=com.teamlava.nightclubstory
APK="$HOME/Downloads/nightclub-story-offline-$TAG.apk"

adb -s $D push "$APK" /data/local/tmp/nc.apk >/dev/null
# pm install sometimes never returns on MIUI even though it succeeds
adb -s $D shell pm uninstall $PKG >/dev/null 2>&1
( adb -s $D shell pm install -r /data/local/tmp/nc.apk >/dev/null 2>&1 ) &
for i in $(seq 1 40); do
  if adb -s $D shell pm path $PKG 2>/dev/null | grep -q package:; then break; fi
  sleep 2
done
if ! adb -s $D shell pm path $PKG 2>/dev/null | grep -q package:; then
  echo "INSTALL FAILED"; exit 1
fi
echo "installed $TAG"
adb -s $D logcat -c
adb -s $D shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 8
adb -s $D shell pidof $PKG >/dev/null 2>&1 && echo "ALIVE" || echo "DEAD"
