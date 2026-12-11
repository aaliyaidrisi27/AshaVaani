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

Whisper (Stage 3b): ggml **small q5_1** (default) or **base q5_1** (low-spec). Do not use tiny.
Download once on the PC (no in-app download, no INTERNET permission), then sideload.
The package is `com.example.ashavaani` for both debug and release builds.

Option A - internal storage (debug builds only, `run-as`):
```
adb push ggml-small-q5_1.bin /data/local/tmp/
adb shell run-as com.example.ashavaani mkdir -p files/models
adb shell run-as com.example.ashavaani cp /data/local/tmp/ggml-small-q5_1.bin files/models/
adb shell run-as com.example.ashavaani ls -l files/models
adb shell rm /data/local/tmp/ggml-small-q5_1.bin
```

Option B - app-specific external storage (works for release builds too):
```
adb shell mkdir -p /sdcard/Android/data/com.example.ashavaani/files/models
adb push ggml-small-q5_1.bin /sdcard/Android/data/com.example.ashavaani/files/models/
```

`adb push` cannot write `/data/data/com.example.ashavaani/files` directly (owned by the app UID).
Use `run-as` (debug only) or Option B. The app resolves the model path in one place.
Uninstalling deletes the model; push it again after install. Verify the file with `sha256sum` on the
PC and, for Option A, `adb shell run-as com.example.ashavaani sha256sum files/models/<file>`.

Stage 4: Qwen2.5-1.5B-Instruct Q4_K_M GGUF, same sideload approach.

## Voice data
Install Marathi and Hindi offline voices: Settings > Language > Text-to-speech > install voice data.

## APK for others
GitHub Releases: attach `app-debug.apk`.
