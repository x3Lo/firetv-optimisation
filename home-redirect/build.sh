#!/bin/sh
# Compile l'APK sans Gradle. Usage : sh build.sh (depuis Git Bash)
set -e
cd "$(dirname "$0")"
SDK="$LOCALAPPDATA/Android/Sdk"; BT="$SDK/build-tools/34.0.0"; JAR="$SDK/platforms/android-34/android.jar"
JDK="/c/Program Files/Android/Android Studio/jbr/bin"
export PATH="$JDK:$PATH"
rm -rf build && mkdir -p build/classes build/dex
"$BT/aapt2.exe" compile --dir res -o build/res.zip
"$BT/aapt2.exe" link -I "$JAR" --manifest AndroidManifest.xml -o build/unsigned.apk build/res.zip --java build/gen
javac -source 8 -target 8 -nowarn -classpath "$JAR" -d build/classes $(find src build/gen -name '*.java') 2>&1 | grep -v "bootstrap\|obsolete\|^warning\|^[0-9] warning" || true
"$BT/d8.bat" --min-api 22 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && "$JDK/jar" uf ../unsigned.apk classes.dex)
"$BT/zipalign.exe" -f 4 build/unsigned.apk build/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias key -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=homeredirect" >/dev/null 2>&1
"$BT/apksigner.bat" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --min-sdk-version 22 --out build/home-redirect.apk build/aligned.apk
"$BT/apksigner.bat" verify --min-sdk-version 22 build/home-redirect.apk && echo "OK -> build/home-redirect.apk"
