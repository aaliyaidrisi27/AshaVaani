# Testing and debugging

## Unit tests (domain/)
Run all cases in `data/test_cases.json` through KeywordExtractor + RuleEngine. Rule: no RED case may return GREEN. Grow to 30+ Marathi/Hindi cases.

## Manual device checklist
Per stage, see PLAN.md. Always also test: airplane mode, rotate screen, app killed and reopened, no mic permission.

## Benchmarks (record on POCO)
Model load time, peak RAM (Android Studio Profiler), time per transcription, time per extraction, accuracy on test cases (typed vs spoken).

## Debugging
- Logcat tag: `AshaVaani`. Filter by it.
- Build fails: paste the first error and 10 lines around it.
- Native crash: capture the tombstone/logcat lines with `SIGSEGV`/`OOM`; first suspect is loading two models at once or a model too large.
- Out of memory: use smaller model, free models after use, close other apps.
- Gemini in Android Studio can explain errors; DeepSeek makes the fix.
