#!/bin/sh
# Builds hebrew-date-widget.apk. Ubuntu packages:
#   apt-get install aapt apksigner zipalign android-sdk-platform-23 dalvik-exchange openjdk-21-jdk-headless
set -eu
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
# Keep this key: Android installs an update only if it is signed with the same one.
KEY=${KEYSTORE:-$HOME/.android/hebrewdate.keystore}
PASS=${KEYSTORE_PASS:-android}
rm -rf build && mkdir -p build/gen build/classes build/res

aapt2 compile --dir res -o build/res/res.zip
aapt2 link -o build/unsigned.apk -I "$JAR" --manifest AndroidManifest.xml --java build/gen \
    --min-sdk-version 21 --target-sdk-version 34 --version-code 1 --version-name 1.0 build/res/res.zip
javac -nowarn --release 8 -encoding utf-8 -cp "$JAR" -d build/classes \
    $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=21 --output=build/classes.dex build/classes
(cd build && zip -q unsigned.apk classes.dex)
zipalign -f 4 build/unsigned.apk build/aligned.apk

if [ ! -f "$KEY" ]; then
    mkdir -p "$(dirname "$KEY")"
    keytool -genkeypair -keystore "$KEY" -alias widget -keyalg RSA -keysize 2048 \
        -validity 10000 -storepass "$PASS" -keypass "$PASS" -dname "CN=Hebrew Date Widget"
fi
apksigner sign --ks "$KEY" --ks-pass "pass:$PASS" --out build/hebrew-date-widget.apk build/aligned.apk
apksigner verify build/hebrew-date-widget.apk
echo "built $(pwd)/build/hebrew-date-widget.apk"
