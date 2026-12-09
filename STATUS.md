# STATUS (update after every task)

Last updated: 2026-12-09, Stage 1 PART A (domain layer, no UI)
Current stage: 1 (core, no AI) — PART A done, UI screens pending

## Done
- Planning docs created.
- UI_SPEC.md written (15 screens; Figma file has the first 8).
- Stage 1 PART A (domain only):
  - Copied `data/danger_signs.json` -> `app/src/main/assets/danger_signs.json` (byte-identical).
  - `domain/`: models (RiskLevel, Symptom, CombinationRule, RulesConfig, ExtractedCase, TriageResult),
    `TextNormalizer` (Devanagari nukta fold, whitespace/punctuation), `MiniJson` (dependency-free parser),
    `SymptomExtractor` + `KeywordExtractor` (longest keyword first, matched span masked),
    `RuleEngine` (highest level wins, combination rules, retry/Green-only-when-explicit).
  - `data/RulesRepository` (asset loader + pure `parseRules(json)`).
  - Unit tests: all 11 cases in `data/test_cases.json`, every keyword of every RED sign,
    RuleEngine, KeywordExtractor, TextNormalizer. 27 tests, 0 failures.
  - `./gradlew testDebugUnitTest -q` and `./gradlew assembleDebug -q` pass.

## In progress
- Stage 1 PART B: theme, screens 1,3-11, strings en/hi/mr, Room `cases`, navigation.

## Next
- Stage 0 leftovers (you): verify app on POCO, repo visibility, stage tags.

## Broken / blockers
- (none)

## Needs human review
- data/danger_signs.json: verify every rule against MoHFW guidelines (file itself says DRAFT).
- Hindi/Marathi labels in strings: verify with native speaker.
- Rules JSON has no GREEN `actionKey`: RuleEngine returns `actionKey = null` for the
  explicit "No danger signs" path. UI needs a decision on what to show.
- `defaults.explicitNoSymptomsPhrase` names a GREEN phrase but the JSON has no phrase list,
  so GREEN is only reachable via the explicit `no_danger` flag (`ExtractedCase.explicitNoSymptoms`),
  never from free text. Do not add phrases without human approval.
- `combination_rules` entry (headache_mild + swelling -> RED) is marked "PROPOSED, NEEDS VERIFICATION".
- Keyword coverage is sparse (e.g. English "temperature" does not match `fever`); grow with a native speaker.

## Key facts for the next AI
- Package: com.example.ashavaani, minSdk 26.
- Test device: POCO M4 Pro, Android 13, assume ~6 GB RAM.
- Fallbacks: KeywordExtractor (no LLM), AndroidSttEngine (no Whisper).
- Stage tags: branch `stage-1-core` (no tag yet).
- No JSON library added; `MiniJson` is intentional (keeps domain pure JVM-testable, no new deps).
- Unit tests locate repo files by walking up from Gradle's working dir (`app/`), see `TestFixtures.kt`.
