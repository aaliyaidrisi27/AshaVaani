# STATUS (update after every task)

Last updated: 2026-12-12, Stage 3b-3 (Whisper as default STT)
Current stage: 3b-3 — code, build and unit tests done; on-device run pending

## Done
- Planning docs created.
- UI_SPEC.md written (16 screens; Figma file has the first 8).
- Stage 1 PART A (domain only):
  - Copied `data/danger_signs.json` -> `app/src/main/assets/danger_signs.json` (byte-identical).
  - `domain/`: models (RiskLevel, Symptom, CombinationRule, RulesConfig, ExtractedCase, TriageResult),
    `TextNormalizer` (Devanagari nukta fold, whitespace/punctuation), `MiniJson` (dependency-free parser),
    `SymptomExtractor` + `KeywordExtractor` (longest keyword first, matched span masked),
    `RuleEngine` (highest level wins, combination rules, retry/Green-only-when-explicit).
  - `data/RulesRepository` (asset loader + pure `parseRules(json)`).
  - Unit tests: all 11 cases in `data/test_cases.json`, every keyword of every RED sign,
    RuleEngine, KeywordExtractor, TextNormalizer. 27 tests, 0 failures.
- Stage 1 PART B:
  - Theme from DESIGN.md: brand + risk tokens (`ui/theme/Color.kt`), text styles (`Type.kt`),
    fixed light scheme with dynamic color/dark mode off (`Theme.kt`), sizes (`Dimens.kt`).
  - Strings: `values/strings.xml` (en default), `values-hi`, `values-mr` from the UI_SPEC table.
    In-app language switch overrides resources via `LocalContext` + `LocalResources` (no appcompat);
    mr/hi buttons show the English label as 14sp subtitle, en shows none.
  - Components: `AppTopBar` (with 3-segment lang pill), `PrimaryButton`, `SecondaryButton`,
    `RiskBanner`, `SignChip`, `RiskChip`, `InfoCard`, `CaseCard`, `MicButton`, `DisclaimerFooter`,
    `ScreenScaffold`, dashed-border modifier.
  - Screens 1,3,4,5,6,7,8,9,10,11: home, confirm, risk (one composable, 3 levels), retry, log,
    typed, processing, settings. Navigation-Compose graph in `ui/nav/AppNavHost.kt`.
  - Room v1 `cases` table per DATABASE.md (`data/db/`), `CaseRepository`, `LogViewModel`.
  - Typed input -> confirm -> processing -> risk/retry -> save -> log works; risk comes only from
    the existing `RuleEngine`. Retry is never saved; unknown text never becomes GREEN.
  - Settings persisted in SharedPreferences (language, voice speed, ambulance number).
  - New deps recorded in DECISIONS.md: navigation-compose 2.10.2, room 2.8.5 + KSP 2.3.15,
    lifecycle-viewmodel-compose 2.11.1, compose material-icons-core.
  - `./gradlew assembleDebug -q` and `./gradlew testDebugUnitTest -q` pass (32 tests, 0 failures).
    Merged manifest has no INTERNET permission.
- Stage 1 PART C (fix pass):
  - Copied `data/roman_keywords.json` -> `app/src/main/assets/roman_keywords.json` (hash-identical).
    Added `data/RomanKeywordsRepository` + pure `parseRomanKeywords(json)`.
  - `domain/RomanNormalizer`: aa->a, ee/ii->i, oo/uu->u, collapse doubled, drop h after
    k/g/c/j/t/d/p/b, collapse again, w->v. Same folding applied to keywords and input.
  - `KeywordExtractor(rules, romanKeywords)`: Roman-script input matches the selected language's
    roman keywords + English keywords from `danger_signs.json`; whole words only with spaces
    inside phrases ignored ("head ache" == "headache", "sirdard" == "sir dard", "fits" !=
    "benefits"). Devanagari keeps substring matching. Longest keyword first, masked spans.
  - Tests run both `data/test_cases.json` and `data/test_cases_roman.json`; new
    `RomanKeywordsTest` fails if a roman keyword sign id is missing from `danger_signs.json`.
    42 tests, 0 failures.
  - Screen 7 retry split: empty/unintelligible -> "Didn't catch that"; text with no sign ->
    "No danger sign found in this text" + hint + "Edit text" (typed screen pre-filled) +
    "No danger signs". Still never GREEN automatically.
  - Buttons: disabled buttons are one blush rounded shape (#EDBECA) with maroon 50% content,
    no shadow; button height grows past 72dp so the mr/hi two-line label never clips.
  - GREEN action line now uses `refer_if_worried` (not `risk_green`).
  - New strings en/hi/mr: `no_sign_found`, `add_detail_hint`, `edit_text`.
  - `./gradlew testDebugUnitTest -q` (42 tests) and `./gradlew assembleDebug -q` pass.
- Stage 1 PART D:
  - Typed screen has no separate input-language state: its language chips now change the app
    language (same setting as the top-bar switch/Settings), UI updates immediately, and the
    extractor uses that language + English.
  - `KeywordExtractor`: after Roman normalization and space removal, hi/mr Roman keywords of 5+
    characters match whole words/phrases with exactly one vowel (a e i o u) substituted.
    Keywords under 5 chars and English keywords still require an exact match (so mr "tap" does
    not match "top"/"tip").
  - New screen 16 `checklist` (docs/UI_SPEC.md): Home SecondaryButton `select_signs` (72dp)
    between "Type instead" and the log/settings row; one tile per sign from danger_signs.json
    (64dp+, radius 16, 22sp; blush/maroon unselected, brand/white + check selected, no risk
    colors); fixed bottom "Check" (disabled when empty) + "No danger signs".
  - `domain/SignChecklist` sends selected sign ids straight to `RuleEngine` (no extraction);
    `TriageViewModel.evaluateChecklist` rejects an empty selection. Saved transcript = selected
    sign names joined by ", ". "No danger signs" is the same GREEN path as the Confirm screen.
  - mr/hi sign display names added as `sign_<id>` (English kept); Risk chips now resolve them.
  - New tests: `VowelTolerantRomanMatchingTest` (hi "tez sar dard"/"sar me tez dard" -> RED,
    "sar dard" -> YELLOW, mr "top"/"tip" -> Retry, two substitutions rejected) and
    `SignChecklistTest` (heavy_bleeding RED, fever YELLOW, headache_mild+swelling follows the
    rules file, empty selection null). 50 tests, 0 failures.
  - `./gradlew testDebugUnitTest -q` (50 tests) and `./gradlew assembleDebug -q` pass.
- Stage 2 (spoken advice, Android system TTS, offline):
  - `speech/TtsSpeaker`: wraps `android.speech.tts.TextToSpeech`, created once in
    `AppContainer`, shut down from `MainActivity.onDestroy` when finishing. State
    `INITIALIZING/READY/VOICE_MISSING/ERROR` + `isSpeaking` (UtteranceProgressListener).
  - Speaks in Locale mr-IN / hi-IN / en-IN (from the app language), prefers an installed
    (non-network) voice, applies the voice-speed setting live, stops on the next utterance or
    when leaving the result screen. No INTERNET permission, no cloud TTS.
  - Manifest `<queries>` for `android.intent.action.TTS_SERVICE`.
  - `domain/SpokenText.build(result, resolve)` (pure): RED/YELLOW = "<risk word>. <action>.
    <sign names>", GREEN = "<risk word>. <refer_if_worried>"; actionKey from the rules JSON
    (`refer_today`) maps to the `_action` string keys; missing names are skipped.
  - Result screen: "Listen again" enabled (taps stop the current utterance), auto-speak once on
    open when `auto_speak` is on (default ON), `VoiceMissing` InfoCard + "Install voice"
    (ACTION_INSTALL_TTS_DATA -> TTS settings fallback). Screen works without voice.
  - Settings: speed slider updates the engine live, auto-speak switch (persisted), "Test voice".
  - New strings en/hi/mr: `voice_missing`, `install_voice`, `auto_speak`, `test_voice`,
    `test_voice_sample`. New tests `SpokenTextTest` (en/hi/mr RED/YELLOW/GREEN + edge cases).
  - `./gradlew testDebugUnitTest -q` (62 tests) and `./gradlew assembleDebug -q` pass.

- Stage 3 (speech to text, SpeechRecognizer first):
  - `speech/SttEngine` interface (`listen`/`stop`/`release`, `SttEvent`) + one selector
    (`selectSttEngine`, `SttCapabilities`, `SttEngineKind`). Auto order: Whisper (model ready) ->
    on-device SpeechRecognizer -> unavailable. Release builds always AUTO.
  - `speech/AndroidSttEngine`: `createOnDeviceSpeechRecognizer` (API 31+) + `EXTRA_PREFER_OFFLINE`;
    no network path; mr-IN/hi-IN/en-IN tags; partial results; language/error mapping.
    `speech/SttController` is the single place to add whisper later (`WhisperStt` stub = false).
  - `speech/MicPermission` (pure state mapper) + `data/PermissionRepository` (asked flag).
  - `ui/screens/PermissionsScreen`: mic-only rationale / denied / permanently denied / granted-later
    (`ON_RESUME` re-check, Open app settings). RECORD_AUDIO requested only after the user taps
    "Allow microphone"; typed input always reachable. Notifications deferred to the reminders stage.
  - `ui/screens/ListeningScreen` + `ui/listening/ListeningViewModel`: live transcript, stop, retry,
    voice-unavailable state with Type instead / Try Hindi (explicit) / voice input settings.
    Back cancels recognition and releases the recognizer (`DisposableEffect`).
  - Debug-only engine override (`DebugSttOverride`, prefs `ashavaani_debug`, default AUTO) reachable by
    long-pressing the Settings version line only when `BuildConfig.DEBUG`. English labels live in the
    debug screen; no release setting or string changes. Active engine name shown on Listening in debug.
  - Navigation: Home mic -> Permissions (or Listening when granted) -> Listening -> Confirm.
    Result Back -> Confirm (typed/listening) or Checklist; Confirm Back -> previous entry;
    Confirm -> Processing keeps Confirm, Processing replaces only itself. Checklist result keeps the
    checklist on the stack.
  - Manifest: `RECORD_AUDIO` only; no INTERNET (checked merged debug manifest).
  - New strings en/hi/mr: permission/voice/listening keys (see below). New deps: navigation-testing
    (androidTest), lifecycle-runtime-compose (already transitive).
  - New tests: `SttSelectionTest` (6), `MicPermissionTest` (4); `BackStackTest` instrumented
    (3 cases; compiled, not run — see blockers).
  - `./gradlew testDebugUnitTest -q` (72 tests, 0 failures), `assembleDebug -q`,
    `assembleDebugAndroidTest -q` pass.
- Stage 3 fix (API < 31 mic crash):
  - API 31 SpeechRecognizer calls moved out of `AndroidSttEngine` into
    `speech/SpeechRecognizerCompat`: a `private @RequiresApi(S) object
    OnDeviceSpeechRecognizerApi31` holds `createOnDeviceSpeechRecognizer` /
    `isOnDeviceRecognitionAvailable`, so API 26-30 never load/verify those references.
  - `SpeechRecognizerCompat.isAvailable` = on-device check on 31+, `isRecognitionAvailable`
    below. `create` = on-device factory on 31+, `createSpeechRecognizer` below (runCatching).
  - `isAvailable()` in `AndroidSttEngine` now delegates to the compat object; the two direct
    API 31 calls and the `Build` import are gone.
  - Manifest: added the `android.speech.RecognitionService` `<queries>` entry for the legacy
    lookup on API 30 (targetSdk 37 package visibility). Still no INTERNET permission.
  - `./gradlew assembleDebug -q` and `./gradlew testDebugUnitTest -q` (72 tests) pass.
- Stage 3 fix (mic -> permissions crash):
  - `IllegalStateException: No ActivityResultRegistryOwner was provided via
    LocalActivityResultRegistryOwner` at `PermissionsScreen.kt` (`rememberLauncherForActivityResult`).
    Cause: `ProvideAppLanguage` replaces `LocalContext` with `withLocale()` ->
    `createConfigurationContext`, which is not a `ContextWrapper` around the Activity, so
    activity-compose's `findOwner(LocalContext)` fallback returns null.
  - `ui/Localization.kt`: capture the real `ComponentActivity` before overriding `LocalContext`
    and provide `LocalActivityResultRegistryOwner`, `LocalOnBackPressedDispatcherOwner` and
    `LocalActivity` explicitly. `LocalLifecycleOwner`, `LocalSavedStateRegistryOwner` and
    `LocalNavigationEventDispatcherOwner` come from the view tree and are unaffected.
  - No screen changes; `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` (72 tests, 0
    failures) pass. Device re-check of mic -> system permission dialog still pending.
- Stage 3b-1 (whisper.cpp on-device smoke test):
  - Submodule verified: `third_party/whisper.cpp` HEAD `96ec4d9823e9d0211944172da35f9f29134af990`,
    exact tag `v1.9.6`. Not modified.
  - Native build `app/src/main/cpp/CMakeLists.txt`: whisper.cpp + ggml as static libs, linked into
    `libashavaani_whisper.so`; arm64-v8a only; NDK 27.1.12297006, CMake 3.22.1; `-O3 -DNDEBUG`
    forced for whisper/ggml even in debug app builds (verified in `compile_commands.json`).
  - `app/src/main/cpp/whisper_jni.cpp` + `speech/whisper/WhisperJni.kt`: load file path,
    transcribe 16 kHz mono float PCM, forced language `mr`/`hi`/`en`, greedy (`best_of=1`,
    temperature 0, no fallback), threads 1..8 (default 4), return text, free. No auto-detect,
    no translate, no timestamps. JNI names protected for R8.
  - `speech/whisper/WavPcm.kt`: pure WAV reader -> 16 kHz mono float (8/16/24/32-bit PCM,
    32/64-bit float, any channels, linear resample). New `WavPcmTest` (5 tests).
  - Debug-only screen (`BuildConfig.DEBUG` route, entry in the existing debug STT screen):
    `ui/screens/DebugWhisperScreen.kt` + `ui/whisper/WhisperDebugViewModel.kt`; model from
    external files dir `models/ggml-base-q5_1.bin`, WAV list from `test/`, language/threads,
    shows text, audio length, load ms, transcribe ms, real-time factor. Load -> transcribe ->
    free in one pass (one model at a time). `SttController`, release UI and `data/` untouched.
  - `RECORD_AUDIO` only; merged debug manifest still has no INTERNET permission.
  - APK: 12,416,779 -> 15,425,045 bytes (+3,008,266 B / +2.87 MiB / +24.2%); the packaged
    `libashavaani_whisper.so` is 2,975,624 bytes uncompressed.
  - `./gradlew assembleDebug -q` passes; `./gradlew testDebugUnitTest -q` 77 tests, 0 failures.
  - Debug entry fix: intended path was Settings -> long-press the version line -> Debug STT screen ->
    "Whisper JNI smoke test (model + WAV) >" row. Added a visible Settings row
    "Whisper test (debug)" (bottom, `BuildConfig.DEBUG` only, hardcoded debug label like
    DebugSttScreen) that navigates to `debug_whisper`; route was already registered in AppNavHost.
    `assembleDebug -q` and `testDebugUnitTest -q` (77 tests) pass.
  - On-device run of the debug screen (model + WAV + actual transcription text) not done yet:
    no model/WAV on this machine, and models are deliberately git-ignored.

- Stage 3b-2 (audio recording + model validation):
  - `speech/AudioRecorder`: `AudioRecord` (VOICE_RECOGNITION), 16 kHz mono PCM16, max duration
    30 s (default, configurable), blocking `record()` meant for `Dispatchers.IO`, `stop()` safe
    from any thread. Results: `Success(pcm FloatArray, durationMs)` / `NoSpeech` /
    `PermissionRequired` / `Failure(message)`. `RECORD_AUDIO` is checked before starting;
    `AudioRecord` is released on every path (normal stop, read error, exception); nothing is
    written to disk (samples stay in memory).
  - `speech/SpeechEnergy` (pure JVM): PCM16 -> float conversion, RMS, energy silence gate
    (default 0.005 RMS = about -46 dBFS). Silence -> `NoSpeech`, never a risk result.
  - `speech/whisper/WhisperModelStore`: one configurable model directory; specs for
    `ggml-base-q5_1.bin` (59,707,625 B) and `ggml-small-q5_1.bin` (190,085,487 B) with the
    supplied SHA-256 values. Sizes/checksums were cross-checked against the Hugging Face LFS
    metadata of `ggerganov/whisper.cpp` and the HTTP `Content-Length` (no model files exist on
    this machine, so no local byte-level check was possible). States `Missing` /
    `Invalid(reason)` / `Ready(kind)`; `Ready` only when size and checksum match. Size is
    checked on every call; SHA-256 is computed at most once per (size, last-modified) and
    cached per model (in-memory, process lifetime); `clearCache()` available. Missing,
    unreadable and corrupt files map to `Missing`/`Invalid`, never a crash.
  - Debug Whisper screen: model selector (base/small) with validation state, file size and path;
    Record / Stop-and-transcribe (16 kHz, max 30 s); WAV smoke test preserved; result card shows
    source, recording duration, audio duration, model-load ms, transcribe ms, total elapsed ms
    and real-time factor. Hashing/recording/transcription run on IO/Default dispatchers.
  - `WhisperDebugViewModel`: model validation on open/refresh/selection, record-then-transcribe
    in one pass (load -> transcribe -> free), `onCleared` stops an active recording.
  - Wiring note: `onSelectModel` / `onRecord` / `onStopRecording` were added to
    `DebugWhisperScreen` and passed in the `debug_whisper` block of `ui/nav/AppNavHost.kt`
    (three-argument glue outside the stage's file scope; no release route changed).
  - New tests: `WhisperModelStoreTest` (10: missing, wrong size without hashing, checksum
    mismatch, ready, unreadable, SHA-256 vectors, cache reuse, invalidation on last-modified
    change, size re-check on a warm cache, `clearCache`) and `SpeechEnergyTest` (7).
  - `./gradlew assembleDebug -q` and `./gradlew testDebugUnitTest -q` (94 tests, 0 failures)
    pass. Merged debug manifest still has only `RECORD_AUDIO` (plus the generated receiver
    permission); no `INTERNET`.
  - Not verified on a device yet: real recording, the silence threshold, and validation of a
    real downloaded ggml file. Nothing in this stage is device-verified.

- Stage 3b-3 (Whisper is the default STT engine when a model is usable):
  - `speech/whisper/WhisperModelPolicy.kt` (pure JVM): one constant
    `WHISPER_LOW_RAM_THRESHOLD_BYTES = 4 GiB` (totalMem below it -> base, at/above -> small);
    `isLowRamDevice(totalMemBytes)` (0 = unknown counts as not low), `defaultWhisperModel(lowRam)`,
    `pickWhisperModel(lowRam, isUsable)` (default model first, else the other supported model,
    null when neither is usable), `whisperLanguageCode()` (mr/hi/en, forced, no auto-detect),
    `devanagariPrompt(language)` (mr/hi Devanagari initial prompt, en empty) and
    `transcriptionEvent(text)` (blank -> NoSpeech, else trimmed Final).
  - `speech/DeviceMemory.kt`: `ActivityManager.MemoryInfo.totalMem` -> `deviceIsLowRam(context)`.
  - `speech/whisper/WhisperSttEngine.kt`: `SttEngine` implementation. Record (AudioRecorder, 16 kHz
    mono, 30 s cap) -> `SttEvent.Processing` -> strict `WhisperModelStore.state(kind) == Ready` ->
    `WhisperJni.transcribeWithPrompt` -> model freed in `finally` (also on cancellation). Missing
    library/model -> EngineUnavailable, no permission -> PermissionDenied, silence -> NoSpeech,
    load/transcription failure -> Error. Recording on IO, validation + inference on Default.
  - `WhisperModelStore.hasExpectedSize(kind)`: stat-only check for engine selection, so no SHA-256
    runs on the UI thread; the checksum is still required before every model load.
  - `WhisperJni.transcribeWithPrompt(...)` + `whisper_jni.cpp`: shared implementation, sets
    `params.initial_prompt` (the v1.9.6 field name; `params.prompt` does not exist) when non-empty.
    The old 4-arg `transcribe` is unchanged and still used by the debug screen.
  - `SttController`: the `WhisperStt` stub is gone; `engineFor(Whisper)` returns the real engine and
    `release()` shuts both engines down. AUTO = Whisper when a model file is present, else
    SpeechRecognizer, else unavailable.
  - Listening: new `TRANSCRIBING` phase + `SttEvent.Processing`, card shown while Whisper works;
    no new buttons. Confirm screen unchanged. New string `transcribing` (en/hi/mr).
  - New tests `WhisperModelPolicyTest` (11): threshold boundary, low-RAM flag, default/fallback
    model, language codes, Devanagari prompt script, blank/final event mapping.
  - `./gradlew assembleDebug -q` and `./gradlew testDebugUnitTest -q` (105 tests, 0 failures) pass.
    Merged debug manifest still has `RECORD_AUDIO` only (plus the generated receiver permission).
  - Not verified on a device: no ggml model on this machine. RAM threshold, prompt effect
    (including prompt-echo), recording -> transcription latency and mr/hi accuracy are unverified.

## In progress
- (none)

## Next
- Stage 3b-3 device check (next step): push `ggml-small-q5_1.bin` (and base) to
  `/sdcard/Android/data/com.example.ashavaani/files/models/`, then mic -> Listening -> Stop on the
  POCO. Confirm the debug engine name says Whisper, the transcript lands on Confirm, small is
  chosen on the 6 GB phone, and mr/hi output is Devanagari. Record latency and RAM. Rename/remove
  the small model to confirm the base fallback, then remove both to confirm SpeechRecognizer.
  Check that a corrupt file (right size, wrong bytes) ends as the voice-error screen, not a risk.
- Stage 3b-2 device check (next step): push `ggml-base-q5_1.bin` and `ggml-small-q5_1.bin` to
  `/sdcard/Android/data/com.example.ashavaani/files/models/`, open Settings -> long-press version
  -> Whisper JNI smoke test. Confirm both models show `Ready`, then corrupt/truncate a copy to
  see `Invalid`, remove it to see `Missing`. Then record mr/hi/en phrases (Record -> Stop) and
  record text, recording ms, load ms, transcribe ms, total ms and RAM on the POCO. Tune the
  silence threshold if normal speech is rejected as `NoSpeech`.
- Stage 3b-1 device check: push `ggml-base-q5_1.bin` to
  `/sdcard/Android/data/com.example.ashavaani/files/models/` and a 16 kHz WAV to
  `/sdcard/Android/data/com.example.ashavaani/files/test/`, then Settings long-press version ->
  Whisper JNI smoke test -> Run. Record text, load ms, transcribe ms and RAM on the POCO.
- Device check Stage 3 STT: permission states (allow/deny/deny-forever/grant in settings), mr/hi/en
  on-device availability, transcript -> Confirm -> edit, back stack, airplane mode.
- Run the instrumented `BackStackTest` on the POCO after enabling installs (see Blockers).
- Device check the spoken result (Stage 2): mr/hi/en voices installed, auto-speak on open, tap-to-stop,
  speed slider live, "Test voice", VoiceMissing card + Install voice on a device without mr/hi.
- Device check on POCO (home/typed/checklist/risk/log/settings, language switch, typed chips
  changing app language live, kill/relaunch log persistence, airplane mode).
- Device check the button label fit in mr/hi (two-line, Devanagari) and the two retry variants.
- Stage 0 leftovers (you): verify app on POCO, repo visibility, stage tags.
- Demo note: showing Marathi voice input needs either an offline mr-IN recognizer pack on the POCO
  or the Stage 3b Whisper build; hi-IN or typed input is the fallback.

## Broken / blockers
- Instrumented tests could not run on the POCO: Gradle's test install uses the
  `INSTALL_GRANT_RUNTIME_PERMISSIONS` flag and the device rejects it
  (`SecurityException: You need the android.permission.INSTALL_GRANT_RUNTIME_PERMISSIONS permission`).
  A manual `adb install -r` also returned `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user`.
  Likely MIUI "Install via USB" / the on-device confirmation. Enable it and confirm on the phone,
  then run `BackStackTest` (3 cases). No code loop attempted.

## Known limitations
- Whisper is wired into `SttController` as of Stage 3b-3; before that it was debug-only.
- The debug WAV reader resamples linearly to 16 kHz; adequate to prove the bridge, not a quality
  claim. The model is only checked for existence/size before load (full validation in Stage 3b-2).
- Stage 3b-2 recorder: the silence gate is a fixed RMS threshold (0.005), not adaptive VAD, so a
  very quiet speaker can land on `NoSpeech`; the threshold still needs a device check. Recording
  duration is shown after stop only (no live timer), and the 30 s cap is a hard stop (no overlap
  or partial-save handling).
- Stage 3b-2 model checks: SHA-256 is cached per (size, last-modified) for the process lifetime; a
  file replaced with identical size and a preserved mtime would reuse the old digest
  (`clearCache()` exists for that case). Expected sizes/checksums were verified against the
  Hugging Face LFS metadata and `Content-Length`, not against local model bytes (none on this
  machine).
- Stage 3b-3 selection: the model is chosen from `totalMem` once, when the engine is built. Engine
  selection uses the model file's size only (a 60-190 MB SHA-256 must not run on the UI thread), so
  a corrupt file with the right size is selected and then fails as a recognition error; there is no
  silent switch to SpeechRecognizer mid-attempt. The first Whisper utterance after launch pays the
  checksum cost before loading.
- Stage 3b-3 prompt: the Devanagari initial prompt only nudges the script; whisper can echo or
  hallucinate prompt text, and it does not improve mr/hi accuracy. Whisper is batch, so there is no
  live partial transcript while speaking, and audio is capped at 30 s or by tapping Stop.
- Negation is not handled: "no bleeding" / "bleeding nahi" still matches the bleeding keyword.
- Roman spellings only cover the variants listed in `data/roman_keywords.json`; other
  spellings fall back to RETRY. The file needs native-speaker growth.
- The retry screen treats any non-empty text as the "No danger sign found" variant; there is
  no way to detect STT gibberish, so unintelligible speech also lands on that card.
- Roman matching is whole-word only, so English plurals/inflections ("headaches", "fits" vs
  "fit") do not match unless listed as a keyword.
- Vowel-tolerant matching (hi/mr Roman keywords of 5+ chars, exactly one vowel) can match an
  unintended word; review the keyword list before real use.
- Spoken output depends on an installed on-device voice; without one the result screen shows
  the VoiceMissing card and stays fully usable (no speech, no risk change).
- API 26-30 uses the stock `createSpeechRecognizer` (no on-device factory exists). It may
  route to a network-backed recognizer service even though this app has no INTERNET
  permission; `EXTRA_PREFER_OFFLINE` is only a hint. Typed input is still the offline fallback.

## Needs human review
- data/danger_signs.json: verify every rule against MoHFW guidelines (file itself says DRAFT).
- Hindi/Marathi labels in strings: verify with native speaker (UI_SPEC table + added keys
  `back`, `language`, `voice_speed`, `about`, `ambulance_note`, `version`, Stage 1C
  `no_sign_found`, `add_detail_hint`, `edit_text`, Stage 1D `select_signs`, `checklist_title`).
- mr/hi sign display names added in Stage 1D need native review (display only):
  `sign_heavy_bleeding` जास्त रक्तस्राव / भारी रक्तस्राव, `sign_convulsions` झटके / फिट /
  दौरे / झटके, `sign_severe_headache` तीव्र डोकेदुखी / तेज़ सिरदर्द, `sign_blurred_vision`
  धूसर दिसणे / धुंधला दिखना, `sign_reduced_fetal_movement` बाळाची हालचाल कमी / बच्चे की हलचल
  कम, `sign_severe_abdominal_pain` पोटात तीव्र वेदना / पेट में तेज़ दर्द, `sign_breathlessness`
  दम लागणे / सांस फूलना, `sign_water_leaking` पाणी जाणे / पानी निकलना, `sign_fever` ताप /
  बुखार, `sign_swelling` सूज / सूजन, `sign_headache_mild` डोकेदुखी / सिरदर्द, `sign_vomiting`
  उलट्या / उल्टी (mr / hi).
- Vowel-tolerant Roman matching (hi/mr, 5+ chars): confirm that one-vowel substitutions are
  acceptable for triage wording and cannot flip an unrelated word into a sign.
- `data/roman_keywords.json` (bundled copy included): Roman Hindi/Marathi spellings need a
  native speaker; only existing sign ids allowed, levels/actions still from `danger_signs.json`.
- UI_SPEC says English sub-label 16sp; Stage 1C made the button sub-label 14sp per the
  button-fit instruction. Confirm and update UI_SPEC if 14sp is the intended size.
- Rules JSON has no GREEN `actionKey`. Stage 1C: the action line uses `refer_if_worried`
  for GREEN. Confirm wording; change only with your approval.
- `defaults.explicitNoSymptomsPhrase` names a GREEN phrase but the JSON has no phrase list,
  so GREEN is only reachable via the explicit `no_danger` flag (`ExtractedCase.explicitNoSymptoms`),
  never from free text. Do not add phrases without human approval.
- `combination_rules` entry (headache_mild + swelling -> RED) is marked "PROPOSED, NEEDS VERIFICATION".
- Keyword coverage is sparse (e.g. English "temperature" does not match `fever`); grow with a native speaker.
- Deliberately deferred (Later stages): v2 UI redesign, whisper.cpp STT (Stage 3b),
  RED `referral` button hidden (screen 14 not built), CaseCard not tappable (screen 13 not built),
  notifications permission + reminders (with that stage). Mic now opens Listening (Stage 3).
- Stage 2 hi/mr strings need native review: `voice_missing` इस भाषा की आवाज़ इंस्टॉल नहीं है /
  या भाषेचा आवाज स्थापित नाही, `install_voice` आवाज़ इंस्टॉल करें / आवाज स्थापित करा,
  `auto_speak` परिणाम अपने आप बोलें / निकाल आपोआप बोला, `test_voice` आवाज़ जांचें / आवाज तपासा,
  `test_voice_sample` आवाज़ की जांच। आज ही रेफर करें। / आवाज तपासणी. आजच रेफर करा. (hi / mr).
- Spoken sentence order ("<risk word>. <action>. <signs>") is fixed by the Stage 2 instruction;
  confirm it reads naturally when spoken, mainly for GREEN ("Routine care. Refer if worried").
- Stage 3 hi/mr strings need native review: `permission_title`, `permission_rationale`,
  `permission_allow`, `permission_not_now`, `permission_denied_title`, `permission_denied_message`,
  `open_app_settings`, `try_microphone_again`, `voice_unavailable`, `voice_unavailable_hint`,
  `try_hindi`, `voice_input_settings`, `listening_hint`, `voice_error`, `try_again`.
- Stage 3 only removes/keeps the mic path: mr/hi on-device recognition quality is not yet tested on
  the POCO; the debug screen shows which engine was selected.
- Stage 3b-3 Devanagari prompt wording needs native review (encoder prompt, not a medical rule):
  mr "रुग्ण मराठीत बोलत आहे." / hi "मरीज़ हिंदी में बोल रहा है।". Confirm that output stays
  Devanagari and that the prompt is not echoed into transcripts.
- New string `transcribing` needs native review:
  hi आवाज़ को पाठ में बदला जा रहा है... / mr आवाजाचे मजकुरात रूपांतर होत आहे...
- API 26-30 fallback: confirm the stock recognizer may use network (Google app) even with
  `EXTRA_PREFER_OFFLINE`; decide whether that is acceptable for the offline/privacy promise or
  whether API < 31 should report "voice unavailable" and route to typing.

## Key facts for the next AI
- Package: com.example.ashavaani, minSdk 26.
- Test device: POCO M4 Pro, Android 13, assume ~6 GB RAM.
- Stage 3b-1: whisper.cpp v1.9.6 pinned at `96ec4d9823e9d0211944172da35f9f29134af990`
  (`third_party/whisper.cpp`, never edited). Native build `app/src/main/cpp/CMakeLists.txt`
  (NDK 27.1.12297006, CMake 3.22.1, arm64-v8a only, `-O3` even in debug) -> one
  `libashavaani_whisper.so`; bridge `speech/whisper/WhisperJni.kt` + `whisper_jni.cpp`;
  debug screen `ui/screens/DebugWhisperScreen.kt` + `ui/whisper/WhisperDebugViewModel.kt`
  (route `debug_whisper`, `BuildConfig.DEBUG` only). Model: external files dir
  `models/ggml-base-q5_1.bin`; WAVs: `test/`. `SttController` is still untouched (bridge is
  debug-only in this stage; Stage 3b-2 wires it into the selector).
- Stage 3b-2: `speech/AudioRecorder` (16 kHz mono, 30 s cap, results `Success`/`NoSpeech`/
  `PermissionRequired`/`Failure`) and `speech/SpeechEnergy` (pure RMS gate);
  `speech/whisper/WhisperModelStore` validates `ggml-base-q5_1.bin` (59,707,625 B) and
  `ggml-small-q5_1.bin` (190,085,487 B) by size + SHA-256 before every load, with an in-memory
  per-(size, mtime) checksum cache. `SttController` and `data/` are untouched.
- Stage 3b-3: `SttController.engineFor(Whisper)` = `speech/whisper/WhisperSttEngine`; model choice
  in `speech/whisper/WhisperModelPolicy` (`WHISPER_LOW_RAM_THRESHOLD_BYTES` = 4 GiB, small default,
  base on low RAM, fallback to the other model); RAM from
  `speech/DeviceMemory` (`ActivityManager.MemoryInfo.totalMem`). Prompt/language:
  `devanagariPrompt()` + `AppLanguage.whisperLanguageCode()` (mr/hi/en forced).
  `WhisperJni.transcribeWithPrompt` maps to `params.initial_prompt` in `whisper_jni.cpp`.
  First Whisper use after launch hashes the model (cached for the process).
- Fallbacks: KeywordExtractor (no LLM), WhisperSttEngine when a model file is present, else
  AndroidSttEngine (Stage 3b-3).
- Stage 3 STT: `AppContainer.sttController`; `speech/SttController` is the only selector;
  `speech/SttEngine` contract; `ui/listening/ListeningViewModel`; permissions in
  `ui/screens/PermissionsScreen` + `data/PermissionRepository`; debug override prefs
  `ashavaani_debug` (release builds ignore it).
- Speech recognition is on-device only on API 31+ (`createOnDeviceSpeechRecognizer`); on
  API 26-30 it uses the stock `createSpeechRecognizer` fallback via `speech/SpeechRecognizerCompat`
  (API 31 calls isolated in a `@RequiresApi(S)` object). No INTERNET permission, and
  `RECORD_AUDIO` is requested on mic tap only. Typed route stays available at all times.
- Stage tags: branch `stage-1-core` (no tag yet).
- TTS: `AppContainer.ttsSpeaker` (one engine), `speech/TtsSpeaker.kt`; spoken text built by
  `domain/SpokenText` + `ui/spokenTextFor` (localized context). `auto_speak` is in SharedPreferences.
- No JSON library added; `MiniJson` is intentional (keeps domain pure JVM-testable, no new deps).
- Unit tests locate repo files by walking up from Gradle's working dir (`app/`), see `TestFixtures.kt`.
- Room DB file `ashavaani.db`, version 1, `exportSchema = false`. Settings prefs `ashavaani_settings`.
- KSP must stay on 2.3.x: 2.2.10-2.0.2 fails with "Using kotlin.sourceSets DSL ... with built-in Kotlin"
  (AGP 9 built-in Kotlin). Room codegen runs through KSP, not kapt.
- `TriageViewModel` / `SettingsViewModel` / `LogViewModel` are activity-scoped (`AshaVaaniRoot`).
- Matching: Roman/English = whole-word on a Roman-folded, space-stripped string with word
  boundary checks; hi/mr Roman keywords of 5+ chars also allow one vowel substitution;
  Devanagari = substring. Assets: `danger_signs.json`, `roman_keywords.json`.
- Typed route is `typed?initial={initial}` so retry "Edit text" can pre-fill the field.
- Checklist signs come from `AppContainer.signs`; route `checklist`, evaluated via
  `domain/SignChecklist` (empty selection is not submittable).
