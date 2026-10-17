#!/bin/bash
# Build a Nightclub Story APK with the offline backend baked in.
#   usage: ./build.sh <version-tag>      e.g. ./build.sh v1
#
# Needs: apktool, Android SDK (platform-tools + android-35 platform +
# build-tools 36.0.0), uber-apk-signer.jar, Android Studio's bundled JDK.
# The original APK is NOT part of this repo (copyrighted game asset) --
# drop it at ~/Downloads/nightclub-story-1-0-4-1-en-android.apk yourself.
set -e

TAG="${1:?usage: build.sh <version-tag>}"
HERE="$(cd "$(dirname "$0")" && pwd)"
DECODED="$HERE/decoded_v3"
ORIG="$HOME/Downloads/nightclub-story-1-0-4-1-en-android.apk"
SIGNER="$HERE/uber-apk-signer.jar"
AJAR="$HOME/Library/Android/sdk/platforms/android-35/android.jar"
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"

if [ ! -f "$ORIG" ]; then
  echo "missing $ORIG -- place the original APK there first" >&2
  exit 1
fi
if [ ! -f "$SIGNER" ]; then
  echo "fetching uber-apk-signer..."
  curl -fSL -o "$SIGNER" \
    https://github.com/patrickfav/uber-apk-signer/releases/download/v1.3.0/uber-apk-signer-1.3.0.jar
fi
if [ ! -d "$DECODED" ]; then
  echo "[0/6] first run: decoding original APK"
  apktool d -f -o "$DECODED" "$ORIG"
fi

cd "$HERE"
rm -rf build/classes build/dex build/dexout build/wrap.apk
mkdir -p build/classes build/dex

echo "[1/7] generate item catalog from bundled sprites"
python3 gen_catalog.py "$DECODED"

echo "[2/7] javac"
javac -source 8 -target 8 -nowarn -bootclasspath "$AJAR" \
      -d build/classes $(find src stubs -name '*.java')

echo "[3/7] d8"
~/Library/Android/sdk/build-tools/36.0.0/d8 --min-api 7 --lib "$AJAR" \
      --classpath build/classes --output build/dex \
      build/classes/com/nightclub/offline/*.class

echo "[4/7] dex -> smali"
cp "$ORIG" build/wrap.apk
( cd build/dex && zip -q ../wrap.apk classes.dex )
apktool d -r -f -o build/dexout build/wrap.apk
rm -rf "$DECODED/smali/com/nightclub"
cp -R build/dexout/smali/com/nightclub "$DECODED/smali/com/"

echo "[5/7] patch smali"
python3 patch_smali.py "$DECODED"

echo "[6/7] apktool build"
# --debuggable lets `adb shell run-as` read the saved state during
# development; harmless in a debug-signed sideloaded build
apktool b -f --debuggable -o "build/$TAG-unsigned.apk" "$DECODED"

echo "[7/7] sign"
rm -rf "build/signed-$TAG"
java -jar "$SIGNER" -a "build/$TAG-unsigned.apk" \
     -o "build/signed-$TAG" --allowResign > /dev/null
OUT="$HOME/Downloads/nightclub-story-offline-$TAG.apk"
cp build/signed-$TAG/*.apk "$OUT"
echo "ready: $OUT"
