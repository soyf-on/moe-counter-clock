#!/bin/bash
# Builds moe-clock.apk with the plain Android SDK tools (no Gradle). Needs: Android SDK (build-tools and a platform), a JDK, zip.
set -e
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT=$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -1)
JAR="$SDK/platforms/android-36/android.jar"
[ -f "$JAR" ] || { echo "Install the Android 36 platform first: sdkmanager 'platforms;android-36' 'build-tools;36.0.0'" >&2; exit 1; }
# The signing key lives outside the project so it can't be published by accident. Keep it: Android only
# installs an update that is signed with the same key.
KEYS="${MOE_CLOCK_KEYS:-$HOME/.local/share/moe-counter-clock-signing}"

rm -rf build; mkdir -p build/{classes,gen,assets}
cp ../themes.json build/assets/
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml -A build/assets --java build/gen -o build/app.apk build/res.zip
javac -nowarn --release 11 -classpath "$JAR" -d build/classes $(find src build/gen -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$JAR" --output build $(find build/classes -name '*.class')
(cd build && zip -q app.apk classes.dex)
"$BT/zipalign" -f 4 build/app.apk build/aligned.apk
if [ ! -f "$KEYS/key.jks" ]; then
  umask 077; mkdir -p "$KEYS"; head -c 24 /dev/urandom | base64 | tr -d '/+=' > "$KEYS/key.pass"
  keytool -genkeypair -keystore "$KEYS/key.jks" -storepass:file "$KEYS/key.pass" -alias moe -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=Moe Clock" 2>/dev/null
fi
"$BT/apksigner" sign --v4-signing-enabled false --ks "$KEYS/key.jks" --ks-pass "file:$KEYS/key.pass" --out moe-clock.apk build/aligned.apk
"$BT/apksigner" verify moe-clock.apk
ls -l moe-clock.apk
