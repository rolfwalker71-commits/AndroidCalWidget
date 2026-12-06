#!/bin/sh
# Builds the signed, minified release APK into apk/CalWidget-<version>-<versionCode>.apk.
#   sh scripts/build-apk.sh               → uses versionCode from app/build.gradle.kts
#   sh scripts/build-apk.sh 2026120602    → sets versionCode first
set -e
cd "$(dirname "$0")/.."
[ -z "$JAVA_HOME" ] && export JAVA_HOME=$(/usr/libexec/java_home -v 21)
[ -f keystore.properties ] || { echo "keystore.properties fehlt (Schlüssel liegt nur lokal)."; exit 1; }
if [ -n "$1" ]; then
  sed -i '' "s/versionCode = [0-9]*/versionCode = $1/" app/build.gradle.kts
fi
./gradlew assembleRelease --console=plain
NAME=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
CODE=$(sed -n 's/.*versionCode = \([0-9]*\).*/\1/p' app/build.gradle.kts)
mkdir -p apk
cp app/build/outputs/apk/release/app-release.apk "apk/CalWidget-$NAME-$CODE.apk"
echo "apk/CalWidget-$NAME-$CODE.apk"
