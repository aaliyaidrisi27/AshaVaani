# Decisions (one line each)

- Native Kotlin/Compose over React Native: on-device C++ models, low RAM, Android-only users.
- No Firebase/backend/INTERNET permission: matches offline + privacy pitch.
- Room (SQLite) for local cases; FTS keyword search instead of embeddings for RAG.
- Rules engine is plain Kotlin + JSON; AI never sets risk.
- No UNCLEAR risk level. Nothing understood -> retry prompt; GREEN only via explicit "No danger signs"/clear no-symptom text.
- Keyword extractor is permanent fallback; LLM is an upgrade.
- One model in memory at a time.
- Android SpeechRecognizer is an allowed temporary STT fallback if Whisper fails.
- Brand palette: rose/blush/cream; risk colors separate and fixed.
- DeepSeek edits code; Gemini advisory only.
