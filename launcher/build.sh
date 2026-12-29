#!/bin/bash
# ./build.sh        builds build/glass-home.apk, which can be set as the home screen
# ./build.sh trial  builds build/glass-trial.apk, a normal app that never offers to be the home screen
# No Gradle. Needs JDK 17+, build-tools 34.0.0 and platform android-27.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK:-$HOME/Library/Android/sdk}"; BT="$SDK/build-tools/34.0.0"; JAR="$SDK/platforms/android-27/android.jar"
[ -x "$BT/aapt2" ] && [ -f "$JAR" ] || { echo "Android build tools not found in $SDK" >&2; exit 1; }
NAME=glass-home; [ "${1:-}" = trial ] && NAME=glass-trial
mkdir -p build; rm -rf build/gen build/classes build/*.dex build/"$NAME".apk*; mkdir -p build/gen build/classes .private; chmod 700 .private
cp AndroidManifest.xml build/AndroidManifest.xml
[ "$NAME" = glass-trial ] && sed -i "" "/category.HOME/d" build/AndroidManifest.xml
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -I "$JAR" --manifest build/AndroidManifest.xml --java build/gen -o build/base.apk build/res.zip
find src build/gen -name '*.java' > build/sources.txt
# -parameters: without it, JDK 21 leaves null parameter names that crash d8 8.2.
javac -Xlint:-options -parameters --release 8 -classpath "$JAR" -d build/classes @build/sources.txt
"$BT/d8" --release --min-api 26 --lib "$JAR" --output build $(find build/classes -name '*.class')
(cd build && zip -q base.apk classes.dex)
"$BT/zipalign" -f 4 build/base.apk build/aligned.apk
if [ ! -f .private/key.jks ]; then
  (umask 077; openssl rand -hex 24 > .private/pass)
  keytool -genkeypair -keystore .private/key.jks -storepass:file .private/pass -alias home -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Glass Home" 2>/dev/null
fi
"$BT/apksigner" sign --ks .private/key.jks --ks-pass file:.private/pass --out "build/$NAME.apk" build/aligned.apk
"$BT/apksigner" verify --verbose "build/$NAME.apk" | head -3
ls -l "build/$NAME.apk"
