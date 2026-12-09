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

## Stage 3: Speech to text (likely)
Tasks: SttEngine interface; AndroidSttEngine first (quick win); then WhisperEngine via whisper.cpp Android example, tiny/base ggml model from app-private storage; mic permission; transcript shown on Confirm screen; free model after use.
- [ ] Spoken sentence appears as text  [ ] Confirm/edit works  [ ] Record RAM + time in docs/TESTING.md

## Stage 4: LLM extraction (stretch)
Tasks: llama.cpp bridge, Qwen2.5-1.5B-Instruct Q4 from private storage, JSON-only prompt, validate output sign IDs, fall back to KeywordExtractor on any failure or timeout.
- [ ] Typed text extracted  [ ] Never crashes on bad output  [ ] RAM/latency recorded

## Stage 5: RAG + polish (stretch)
Tasks: guideline chunks in SQLite FTS, show source line on Risk card, demo mode (scripted cases), benchmark table in README.
- [ ] Guideline snippet shown  [ ] Demo mode works in airplane mode

## Finish (you)
README screenshots, benchmark table, update slides (remove Node/Termux), release APK in GitHub Releases.
