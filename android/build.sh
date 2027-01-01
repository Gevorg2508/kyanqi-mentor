#!/bin/bash
# Build the Android app without Gradle. The web app in the repository root is bundled as the app's pages,
# so the phone app and the web app always come from the same code.
# Needs: JDK 17+, Android build-tools (aapt2, d8, zipalign, apksigner) and a platform android.jar.
# Usage: BT=/path/to/build-tools/36.0.0 JAR=/path/to/platforms/android-36/android.jar KS=/path/to/keystore.jks KSPASS=... VER=2.0 CODE=7 ./build.sh
# The signing keystore is not in the repository. Updates install over the old app only when signed with the same key.
set -e
cd "$(dirname "$0")"
BT=${BT:?set BT}; JAR=${JAR:?set JAR}; KS=${KS:?set KS}; KSPASS=${KSPASS:?set KSPASS}; VER=${VER:-1.0}; CODE=${CODE:-1}
rm -rf build assets && mkdir -p build/gen build/classes build/dex assets/www
cp ../index.html ../deep-*.js assets/www/
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I $JAR --manifest AndroidManifest.xml --java build/gen -A assets build/res.zip --min-sdk-version 26 --target-sdk-version 34 --version-code $CODE --version-name $VER
javac -nowarn -source 11 -target 11 -cp $JAR -d build/classes $(find build/gen src -name '*.java')
$BT/d8 --lib $JAR --min-api 26 --release --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/u.apk && (cd build/dex && zip -q -j ../u.apk classes.dex)
$BT/zipalign -f -p 4 build/u.apk build/a.apk
$BT/apksigner sign --ks "$KS" --ks-pass pass:"$KSPASS" --key-pass pass:"$KSPASS" --out build/KyanqiMentor-$VER.apk build/a.apk
echo built build/KyanqiMentor-$VER.apk
