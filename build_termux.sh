#!/data/data/com.termux/files/usr/bin/bash
set -e
export ANDROID_HOME=$HOME/android-sdk
cd "$(dirname "$0")"
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew clean assembleDebug --stacktrace
echo ""
echo "Done. APK: app/build/outputs/apk/debug/app-debug.apk"
