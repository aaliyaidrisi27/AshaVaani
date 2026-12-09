# AGENTS.md (read first, every session)

Project: ASHA Vaani, offline Android maternal triage app. Kotlin + Compose + Room. See docs/ARCHITECTURE.md only when needed.

## Session routine
1. Read this file, STATUS.md, and the current stage section of PLAN.md. Nothing else unless required.
2. Work on that stage only. Do not touch later stages.
3. Before saying done: `./gradlew assembleDebug -q` and `./gradlew testDebugUnitTest -q` must pass.
4. Update STATUS.md. Commit with a clear message.

## Hard rules
- NEVER invent or edit medical rules. Risk logic comes only from `data/danger_signs.json`. If a rule seems wrong or missing, add a note to STATUS.md "Needs human review" and continue.
- AI/LLM output must never set the risk level. Unknown input -> retry prompt (not a risk level), never GREEN.
- No INTERNET permission, no Firebase, no backend, no analytics.
- One heavy model loaded at a time (load, run, free).
- Keep typed-input debug mode working.
- All user-visible text in `strings.xml` (en, hi, mr). No hardcoded strings.
- UI: build screens from docs/UI_SPEC.md (layout, sizes, strings). Colors/sizes from docs/DESIGN.md tokens only. Do not read other docs unless needed.
- New dependency or native lib: add one line to docs/DECISIONS.md (name, version, why).
- Never commit models (*.gguf, *.bin), keystores, local.properties.
- Same error after 2 attempts: STOP, write the exact error and what you tried in STATUS.md, report. Do not loop.
- Keep changes small and files focused. Keep output concise to save tokens.

## Style
Kotlin official style, ViewModel + StateFlow, pure functions in domain/, unit tests for domain/.
