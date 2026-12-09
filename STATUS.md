# STATUS (update after every task)

Last updated: 2026-12-09, Stage 1 PART B (theme, screens 1,3-11, Room, navigation)
Current stage: 1 (core, no AI) — PART A + PART B done, device check pending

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
- Stage 1 PART B:
  - Theme from DESIGN.md: brand + risk tokens (`ui/theme/Color.kt`), text styles (`Type.kt`),
    fixed light scheme with dynamic color/dark mode off (`Theme.kt`), sizes (`Dimens.kt`).
  - Strings: `values/strings.xml` (en default), `values-hi`, `values-mr` from the UI_SPEC table.
    In-app language switch overrides resources via `LocalContext` + `LocalResources` (no appcompat);
    mr/hi buttons show the English label as 16sp subtitle, en shows none.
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

## In progress
- (none)

## Next
- Device check on POCO (all 8 screens, language switch, kill/relaunch log persistence, airplane mode).
- Stage 0 leftovers (you): verify app on POCO, repo visibility, stage tags.

## Broken / blockers
- (none)

## Needs human review
- data/danger_signs.json: verify every rule against MoHFW guidelines (file itself says DRAFT).
- Hindi/Marathi labels in strings: verify with native speaker (UI_SPEC table + added keys
  `back`, `language`, `voice_speed`, `about`, `ambulance_note`, `version`).
- Sign display names exist in English only; mr/hi fall back to English on purpose (not guessed).
- Rules JSON has no GREEN `actionKey`. Decision in Stage 1: the action line shows `risk_green`
  ("Routine care") for GREEN. Change only with your approval.
- `defaults.explicitNoSymptomsPhrase` names a GREEN phrase but the JSON has no phrase list,
  so GREEN is only reachable via the explicit `no_danger` flag (`ExtractedCase.explicitNoSymptoms`),
  never from free text. Do not add phrases without human approval.
- `combination_rules` entry (headache_mild + swelling -> RED) is marked "PROPOSED, NEEDS VERIFICATION".
- Keyword coverage is sparse (e.g. English "temperature" does not match `fever`); grow with a native speaker.
- Deliberately deferred (Later stages): mic opens typed input (no STT), `listen_again` is disabled (TTS),
  RED `referral` button hidden (screen 14 not built), CaseCard not tappable (screen 13 not built).

## Key facts for the next AI
- Package: com.example.ashavaani, minSdk 26.
- Test device: POCO M4 Pro, Android 13, assume ~6 GB RAM.
- Fallbacks: KeywordExtractor (no LLM), AndroidSttEngine (no Whisper).
- Stage tags: branch `stage-1-core` (no tag yet).
- No JSON library added; `MiniJson` is intentional (keeps domain pure JVM-testable, no new deps).
- Unit tests locate repo files by walking up from Gradle's working dir (`app/`), see `TestFixtures.kt`.
- Room DB file `ashavaani.db`, version 1, `exportSchema = false`. Settings prefs `ashavaani_settings`.
- KSP must stay on 2.3.x: 2.2.10-2.0.2 fails with "Using kotlin.sourceSets DSL ... with built-in Kotlin"
  (AGP 9 built-in Kotlin). Room codegen runs through KSP, not kapt.
- `TriageViewModel` / `SettingsViewModel` / `LogViewModel` are activity-scoped (`AshaVaaniRoot`).
