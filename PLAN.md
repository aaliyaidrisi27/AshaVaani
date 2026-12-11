# PLAN

Each stage = one branch, one agent session, one checklist, one tag.

## Stage 0: Setup (you, not the agent)
- Android Studio + SDK, NDK, CMake. Git, OpenCode. USB debugging on POCO (incl. Install via USB, USB debugging security settings).
- Create Compose project `com.example.ashavaani`, run on phone.
- Add these docs, .gitignore, push to GitHub.
- [ ] App opens on POCO  [ ] Repo on GitHub

## Stage 1: Core, no AI (guaranteed)
Tasks: theme from DESIGN.md; screens 1,3,4,5,6,7,8,9,10,11 from UI_SPEC.md (skip 2 Listening, 12-15) with navigation; strings en/hi/mr; load `danger_signs.json`; KeywordExtractor; RuleEngine; Room `cases`; typed input -> Confirm -> Risk card -> saved -> Case log.
Tests: unit tests from `data/test_cases.json`.
- [ ] Typed Marathi/Hindi/English sentences give correct level
- [ ] Unknown text shows the retry prompt, never GREEN
- [ ] Case appears in log after restart
- [ ] Works in airplane mode

## Stage 2: Voice output (guaranteed)
Tasks: TtsSpeaker, speak risk word + action in selected language; handle missing voice pack (show message, link to install voice data).
- [ ] Marathi/Hindi advice spoken offline  [ ] Speak-again button works

## Stage 3: Speech to text (SpeechRecognizer first)
Goal: spoken symptoms become the editable transcript on Confirm. Risk logic and `data/` stay untouched.
Tasks:
- `speech/SttEngine` interface + one selector (`speech/SttSelection`). The UI asks the selector; it never picks an engine. Whisper can become the default later without UI changes.
- `speech/AndroidSttEngine` first: `createOnDeviceSpeechRecognizer` + `EXTRA_PREFER_OFFLINE`, on-device only. Never network recognition. Unavailable language -> explicit "voice not available" state.
- Mic permission (`RECORD_AUDIO`) requested only when the mic is tapped. Permissions screen is mic-only: rationale, denied, permanently denied ("Open app settings"), granted-later on return. Do not request `POST_NOTIFICATIONS` here.
- Listening + Permissions + Confirm changes in the Stage 1 visual language, using shared components/tokens so the v2 restyle can repaint them.
- Debug-only engine override (Auto / Whisper / SpeechRecognizer) behind `BuildConfig.DEBUG`; no release setting, no release strings. Active engine shown on Listening/Confirm only in debug.
- Back stack: Result Back -> Confirm (Checklist for the checklist path); Confirm Back -> previous entry; Listening Back cancels recognition and releases the mic/engine.
- Typed input always stays usable when STT is denied or unavailable.
- Tests: selection + permission mapping (unit), back stack (instrumented).
Acceptance:
- mr-IN on-device available -> Listening -> Confirm.
- mr-IN unavailable but hi-IN available -> clear message, "Try Hindi" or typing; never switch language silently.
- Neither available -> "voice not available" + typed input + voice-input settings action where possible.
- Never network recognition, never crash, typed input always works.
- [ ] Spoken sentence appears as text  [ ] Confirm/edit works  [ ] Back stack correct
Note: notifications permission is added with the reminders stage, not in Stage 3.

## Stage 3b: Whisper STT (later, shipping default)
Tasks: whisper.cpp bridge (NDK/CMake, JNI), ggml small q5_1 default and base q5_1 for low-spec (never tiny), sideloaded model in one configurable path, size/checksum validation before load, model-missing / invalid state, one model loaded at a time and freed after use. Selection stays in `SttController`: Whisper when the model is valid, else SpeechRecognizer, else unavailable. Record APK-size impact, RAM and latency. Benchmark small q5_1 vs base q5_1 on real mr and hi phrases on the POCO (accuracy + latency) before finalising. Bundling / Play Asset Delivery stays a later stage.
- [ ] mr/hi transcription offline  [ ] model validation + missing state  [ ] RAM/latency/accuracy table in TESTING.md

## Stage 4: LLM extraction (stretch)
Tasks: llama.cpp bridge, Qwen2.5-1.5B-Instruct Q4 from private storage, JSON-only prompt, validate output sign IDs, fall back to KeywordExtractor on any failure or timeout.
- [ ] Typed text extracted  [ ] Never crashes on bad output  [ ] RAM/latency recorded

## Stage 5: RAG + polish (stretch)
Tasks: guideline chunks in SQLite FTS, show source line on Risk card, demo mode (scripted cases), benchmark table in README.
- [ ] Guideline snippet shown  [ ] Demo mode works in airplane mode

## Finish (you)
README screenshots, benchmark table, update slides (remove Node/Termux), release APK in GitHub Releases.
