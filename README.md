# Sweetheart AI (Core build)

## What this zip contains (working now)
- Home screen with animated AI orb, status, mic button, text input, quick shortcuts, battery
- Chat screen with conversation history
- Gemini chat (REST API) with Girlfriend / Assistant personality modes
- Encrypted storage of your API key (Android Keystore + EncryptedSharedPreferences)
- Settings: API key, model, creativity slider, personality, your name, test connection
- Voice: speech-to-text (SpeechRecognizer) and text-to-speech (TextToSpeech, best-effort female voice)
- Local phone commands: open YouTube / WhatsApp / Chrome / Maps / Settings / Camera / Gallery,
  play a song on YouTube (search), battery %, flashlight on/off, volume up/down

## Not in this zip yet (next zips)
Memory and study modules, coding editor, accessibility service, YouTube playback controls,
wake word, continuous conversation, avatar, full settings (permissions, theme, privacy).

## Gemini API key setup
1. Create a key at https://aistudio.google.com/app/apikey
2. Open the app, go to Settings, paste the key, tap Save.
3. Tap Test connection. "Connected" means it works.
4. If you get HTTP 404, change the model name in Settings (e.g. gemini-1.5-flash).
The key is stored only on your phone, encrypted. It is never in the source code.

## Termux build (one time setup)
```
pkg update -y && pkg upgrade -y
pkg install -y openjdk-17 gradle unzip wget git aapt2
termux-setup-storage

mkdir -p ~/android-sdk/cmdline-tools && cd ~/android-sdk
wget -O cmd.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip -q cmd.zip -d tmp && mv tmp/cmdline-tools cmdline-tools/latest && rm -rf tmp cmd.zip

export ANDROID_HOME=$HOME/android-sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin
yes | sdkmanager --licenses > /dev/null
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
```
Add the two exports to ~/.bashrc so they persist.

## Build the project
```
cd ~/SweetheartAI          # unzip the project here first
gradle wrapper --gradle-version 8.9
chmod +x gradlew
./build_termux.sh
```
The APK is created at: app/build/outputs/apk/debug/app-debug.apk

## Install the APK
```
cp app/build/outputs/apk/debug/app-debug.apk /sdcard/Download/SweetheartAI.apk
```
Open the Files app, go to Download, tap SweetheartAI.apk, and allow "Install unknown apps" for Termux or your file manager.

## Permissions
- Microphone: asked the first time you tap the mic.
- Internet: needed for Gemini and YouTube search.
name: Build Sweetheart AI APK

on:
push:
branches: ["main"]
workflow_dispatch:

jobs:
build:
runs-on: ubuntu-latest

steps:
  - name: Checkout project
    uses: actions/checkout@v4

  - name: Setup Java
    uses: actions/setup-java@v4
    with:
      distribution: temurin
      java-version: "17"

  - name: Setup Android SDK
    uses: android-actions/setup-android@v3

  - name: Setup Gradle
    uses: gradle/actions/setup-gradle@v4

  - name: Grant permission
    run: chmod +x gradlew

  - name: Build debug APK
    run: ./gradlew assembleDebug --stacktrace

  - name: Upload APK
    uses: actions/upload-artifact@v4
    with:
      name: SweetheartAI-debug-apk
      path: app/build/outputs/apk/debug/app-debug.apk
      if-no-files-found: error
      retention-days: 7
