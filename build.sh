#!/bin/sh
set -e
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
ZIP4J=/usr/share/java/zip4j.jar
[ -f "$JAR" ] && [ -f "$ZIP4J" ] || { apt-get update && apt-get install -y --no-install-recommends aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 libzip4j-java; }
rm -rf build
KEYSTORE="${KEYSTORE:-keys/personal.keystore}"
KEYSTORE_PASS="${KEYSTORE_PASS:-changeit}"
if [ ! -f "$KEYSTORE" ]; then
    mkdir -p "$(dirname "$KEYSTORE")"
    keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KEYSTORE_PASS" -keypass "$KEYSTORE_PASS" -alias personal -keyalg RSA -keysize 2048 -validity 12000 -dname "CN=ZipViewer"
fi
mkdir -p build/gen build/classes build/stubs
javac -nowarn -source 8 -target 8 -bootclasspath $JAR -d build/stubs $(find stubs -name '*.java')
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I $JAR -F build/unsigned.apk
javac -nowarn -source 8 -target 8 -encoding UTF-8 -bootclasspath $JAR -classpath $ZIP4J:build/stubs -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes $ZIP4J
(cd build && zip -q unsigned.apk classes.dex)
zipalign -f 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KEYSTORE_PASS" --out ZipViewer.apk build/aligned.apk
apksigner verify ZipViewer.apk
echo "Built ZipViewer.apk"
