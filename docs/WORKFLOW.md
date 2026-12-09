# Workflow (human guide)

Who does what:
- **You**: decisions, testing on phone, git pushes, reviewing medical rules.
- **DeepSeek (OpenCode)**: the only thing that edits code in the repo.
- **Gemini**: advisory only (screen designs, screenshot-to-spec, explaining errors). Never edits the repo.
- **Claude (this chat)**: planning, docs, reviewing specs.

## Day plan (order matters)
1. **Setup (Stage 0)**: install Android Studio (+ NDK, CMake), Git, OpenCode. Enable USB debugging on POCO. Run blank app on phone. Push repo to GitHub with these docs.
2. **Design**: generate 5 screens in Stitch/Figma AI using Palette 1. Save to `design/`. `docs/UI_SPEC.md` is already written; if the Figma design changes, update it (Gemini or Claude can help).
3. **Rules**: you review `data/danger_signs.json` against MoHFW text.
4. **Stage 1 -> Stage 2** (guaranteed). Test on phone. Tag.
5. **Stage 3** (voice). Tag.
6. **Stage 4, 5** only if time remains.
7. **Final hour**: benchmarks, README screenshots, slide update (remove Node/Termux).

## Per-stage loop (repeat for each stage)
1. `git checkout -b stage-N-name`
2. New OpenCode session. Paste the stage prompt (below).
3. Agent builds, runs tests, updates STATUS.md, then proposes a commit. You review the file list and diff, approve, then approve the push.
4. You install on POCO, run the stage checklist in PLAN.md.
5. Pass: merge to main, `git tag v0.N`, `git push --all --tags`. Fail: paste only the first error + a few lines to the agent.

## Stage prompt (never changes except N)
> Read AGENTS.md, STATUS.md and the Stage N section of PLAN.md only. Execute Stage N completely. Run `./gradlew assembleDebug -q` and `./gradlew testDebugUnitTest -q` before stopping. Update STATUS.md. Then follow the Git rules in AGENTS.md: propose a commit and wait for my approval.

## Token savers
Fresh session per stage. Short docs. Paste only first error. Quiet builds. Stop after 2 failed attempts on the same error.

## When stuck
- Whisper/llama build fails twice: switch to the fallback (Android SpeechRecognizer / keyword matcher only) and note it in DECISIONS.md. Demo still works.
- Ask Gemini in Android Studio to explain a Gradle error, then hand the explanation to DeepSeek.

## GitHub
```
git init
git add .
git commit -m "docs: initial planning"
git branch -M main
git remote add origin <repo-url>
git push -u origin main
```
Then branch per stage, merge, tag, push. Never commit model files.
