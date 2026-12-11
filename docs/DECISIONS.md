# Decisions (one line each)

- Native Kotlin/Compose over React Native: on-device C++ models, low RAM, Android-only users.
- No Firebase/backend/INTERNET permission: matches offline + privacy pitch.
- Room (SQLite) for local cases; FTS keyword search instead of embeddings for RAG.
- Rules engine is plain Kotlin + JSON; AI never sets risk.
- No UNCLEAR risk level. Nothing understood -> retry prompt; GREEN only via explicit "No danger signs"/clear no-symptom text.
- Keyword extractor is permanent fallback; LLM is an upgrade.
- Roman-script support via `roman_keywords.json`: spelling variants of existing sign ids only; levels/actions stay in `danger_signs.json`.
- One model in memory at a time.
- Android SpeechRecognizer is an allowed temporary STT fallback if Whisper fails.
- Brand palette: rose/blush/cream; risk colors separate and fixed.
- DeepSeek edits code; Gemini advisory only.
- Navigation-Compose 2.10.2: single-activity screen graph per UI_SPEC.
- Room 2.8.5 + KSP 2.3.15 (com.google.devtools.ksp): local `cases` table; KSP 2.3.x is required by AGP 9 built-in Kotlin.
- Lifecycle-Viewmodel-Compose 2.11.1: activity-scoped ViewModels shared across destinations.
- Compose material-icons-core (BOM): back/warning/check/list icons; mic + speaker are local vector drawables.
- Settings in SharedPreferences, not DataStore: one dependency less; values are language, voice speed, ambulance number.
- Stage 2 voice: Android system TextToSpeech (offline, device voices only); no cloud TTS, no new dependency.
