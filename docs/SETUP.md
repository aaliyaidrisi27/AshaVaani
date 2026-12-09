# Setup (Windows 11)

## Project location
Keep the project OUTSIDE OneDrive (for example `C:\dev\ASHAVaani`). OneDrive syncing build folders causes Gradle file-lock errors.

## Tools
1. Android Studio (latest stable). In SDK Manager > SDK Tools install: NDK (Side by side), CMake, Platform-Tools.
2. Git, and a GitHub account.
3. OpenCode, configured with your DeepSeek key (never commit keys).

## Phone (POCO M4 Pro)
Settings > About phone > tap OS version 7 times > Additional settings > Developer options: enable USB debugging, Install via USB, USB debugging (Security settings). Connect by cable, accept the prompt. Check the phone appears in Android Studio's device list.

## Build
```
./gradlew assembleDebug -q
./gradlew testDebugUnitTest -q
./gradlew installDebug
```

## Models (not in git)
Stage 3+: download whisper ggml tiny/base (and optionally small) from the whisper.cpp model list. Stage 4: Qwen2.5-1.5B-Instruct Q4_K_M GGUF. Copy to the phone's app-private folder using the path the app shows on the "model missing" screen (agent documents the exact adb command here).

## Voice data
Install Marathi and Hindi offline voices: Settings > Language > Text-to-speech > install voice data.

## APK for others
GitHub Releases: attach `app-debug.apk`.
