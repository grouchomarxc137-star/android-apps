#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Set ANDROID_JAR to an Android SDK platform jar}"
: "${BUILD_TOOLS:?Set BUILD_TOOLS to the Android build-tools directory}"
: "${SIGNING_KEY:?Set SIGNING_KEY to an existing private release keystore}"
: "${KEYSTORE_PASS:?Set KEYSTORE_PASS securely}"
mkdir -p build/{gen,classes,dex} release
rm -rf build/gen build/classes build/dex
mkdir -p build/{gen,classes,dex}
"$BUILD_TOOLS/aapt2" compile --dir app/src/main/res -o build/res.zip
"$BUILD_TOOLS/aapt2" link -I "$ANDROID_JAR" --manifest app/src/main/AndroidManifest.xml --java build/gen -A app/src/main/assets -o build/base.apk build/res.zip
if command -v javac >/dev/null; then
 javac -source 8 -target 8 -encoding UTF-8 -classpath "$ANDROID_JAR" -d build/classes $(find app/src/main/java build/gen -name '*.java')
else
 : "${ECJ_JAR:?Set ECJ_JAR or install a JDK}"
 java -jar "$ECJ_JAR" -8 -proc:none -nowarn -encoding UTF-8 -classpath "$ANDROID_JAR" -d build/classes $(find app/src/main/java build/gen -name '*.java')
fi
"$BUILD_TOOLS/d8" --min-api 26 --lib "$ANDROID_JAR" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q -j ../base.apk classes.dex)
"$BUILD_TOOLS/zipalign" -f -p 4 build/base.apk build/aligned.apk
"$BUILD_TOOLS/apksigner" sign --ks "$SIGNING_KEY" --ks-key-alias kitchen --ks-pass env:KEYSTORE_PASS --out release/Lovi-Kitchen-1.0.0.apk build/aligned.apk
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs release/Lovi-Kitchen-1.0.0.apk
