# Architecture

## Stack
Kotlin, Jetpack Compose (Material3), Room, Android TTS, Coroutines/Flow. minSdk 26, targetSdk latest stable. Single module `app`. Native later: whisper.cpp, llama.cpp via their Android example bridges (pinned commits). No Firebase, no server, no network permission.

## Packages (`com.example.ashavaani`)
```
ui/        screens, theme, components (Compose)
domain/    SymptomMatcher, RuleEngine, models (RiskLevel, Symptom, TriageResult)
data/      Room (CaseEntity, CaseDao, AppDb), RulesRepository (reads assets JSON)
speech/    SttEngine (interface), WhisperEngine, AndroidSttEngine, TtsSpeaker
llm/       SymptomExtractor (interface), KeywordExtractor, QwenExtractor
rag/       GuidelineSearch (SQLite FTS)
```
Assets: `assets/danger_signs.json` (copied from `data/`).

## Module contracts (each is independent and unit-testable)
| Module | Input | Output |
|---|---|---|
| SttEngine | audio / mic | `String` transcript |
| SymptomExtractor | transcript, lang | `ExtractedCase(age?, trimester?, signs: List<SignId>)` |
| RuleEngine | `ExtractedCase` | `TriageResult`: `Risk(level RED/YELLOW/GREEN, matchedSigns, actionKey)` or `Retry` (nothing understood) |
| GuidelineSearch | signs | `List<GuidelineChunk>` |
| TtsSpeaker | text, lang | speech |

## Rules
- Pipeline: STT -> Extractor -> RuleEngine -> UI/TTS. RuleEngine is pure Kotlin, no Android, no AI.
- Extractor interface has two implementations; KeywordExtractor always works and is the fallback.
- Extractor output may only contain sign IDs that exist in rules JSON.
- Only one heavy model loaded at a time: load, run, free.
- Typed-input debug mode bypasses STT.
- Models live in app-private storage, downloaded/pushed manually, never in git.

## Privacy
All data stays on device. No INTERNET permission. Optional DB encryption and PHC sync are later stretch goals.
