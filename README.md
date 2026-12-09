# ASHA Vaani

Offline, voice-first maternal health triage for frontline workers, running on a low-cost Android phone. Speak symptoms in Marathi or Hindi, get a red/yellow/green risk level and a next action. No internet, no patient data leaves the phone.

> Decision support only. Not a diagnosis. Always follow official guidelines and refer when in doubt.

## How it works
Voice -> text -> confirm -> symptom extraction -> rule engine (MoHFW-based JSON) -> risk card + spoken advice -> local log.
Risk is decided by rules, never by the AI.

## Stack
Kotlin, Jetpack Compose, Room, Android TTS, whisper.cpp (STT), llama.cpp + Qwen2.5-1.5B (extraction).

## Status
See STATUS.md.

## Run it
See docs/SETUP.md.

## Docs
PRD.md, PLAN.md, AGENTS.md, STATUS.md, docs/ (DESIGN, UI_SPEC, ARCHITECTURE, DATABASE, TESTING, DECISIONS, WORKFLOW, SETUP).

## Benchmarks (POCO M4 Pro)
| Metric | Result |
|---|---|
| Whisper model / load time / RAM | TBD |
| Qwen load time / RAM / latency | TBD |
| Marathi/Hindi test accuracy | TBD |

## Screenshots
TBD
