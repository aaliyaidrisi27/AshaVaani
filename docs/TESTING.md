# Testing and debugging

## Unit tests (domain/)
Run all cases in `data/test_cases.json` through KeywordExtractor + RuleEngine. Rule: no RED case may return GREEN. Grow to 30+ Marathi/Hindi cases.

## Manual device checklist
Per stage, see PLAN.md. Always also test: airplane mode, rotate screen, app killed and reopened, no mic permission.

## Stage 3 STT checks (POCO)
- Mic tap with no permission -> Permissions screen (rationale). Allow -> system dialog -> Listening.
- Deny once -> denied state with Type instead; deny permanently -> Open app settings; grant in settings and return -> Listening opens automatically.
- mr-IN on-device available -> speak -> transcript on Confirm -> edit -> Check.
- mr-IN unavailable, hi-IN available -> message + Try Hindi (explicit only; never silent).
- Neither language -> voice not available + Type instead + voice input settings action.
- Back from Listening cancels and the mic indicator disappears. Back from Result -> Confirm. Back from Confirm -> Typed or Listening. Checklist result Back -> Checklist.
- Airplane mode: recognition behavior is unchanged and no network prompt appears.
- Debug only: long-press the version line in Settings -> engine override (Auto/Whisper/SpeechRecognizer); release builds have no such entry.


## Benchmarks (record on POCO)
Model load time, peak RAM (Android Studio Profiler), time per transcription, time per extraction, accuracy on test cases (typed vs spoken).

## Debugging
- Logcat tag: `AshaVaani`. Filter by it.
- Build fails: paste the first error and 10 lines around it.
- Native crash: capture the tombstone/logcat lines with `SIGSEGV`/`OOM`; first suspect is loading two models at once or a model too large.
- Out of memory: use smaller model, free models after use, close other apps.
- Gemini in Android Studio can explain errors; DeepSeek makes the fix.
