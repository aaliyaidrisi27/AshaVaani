# PRD: ASHA Vaani

## One line
Offline, voice-first maternal health triage for ASHA/Anganwadi workers on budget Android phones.

## Problem
Frontline workers must spot danger signs (heavy bleeding, severe headache, swelling, reduced fetal movement) and decide on referral, often with no network and little typing comfort. Late referrals cause preventable deaths.

## Users
- Primary: ASHA / Anganwadi worker (Marathi or Hindi speaker, low typing comfort, budget phone).
- Secondary: ANMs, PHC staff reading the case log.

## Core flow
Speak symptoms -> text -> confirm -> symptoms extracted -> rule engine -> RED/YELLOW/GREEN card (or a retry prompt if nothing was understood) + spoken advice -> saved locally.

## Features
| ID | Feature | Tier |
|---|---|---|
| F1 | Typed input (debug and fallback) | Guaranteed |
| F2 | Keyword symptom matcher (Marathi, Hindi, English) | Guaranteed |
| F3 | Rule engine from `data/danger_signs.json` (no AI decides risk) | Guaranteed |
| F4 | Risk card: color + icon + word + action | Guaranteed |
| F5 | Local case log (Room) | Guaranteed |
| F6 | Spoken advice (Android TTS) | Guaranteed |
| F7 | Voice input (whisper.cpp) with confirm step | Likely |
| F8 | LLM symptom extraction (Qwen2.5-1.5B Q4) | Stretch |
| F9 | Guideline lookup (SQLite FTS) | Stretch |
| F10 | PHC sync | Out of scope today |

## Safety rules
- Decision support only, never diagnosis. Disclaimer visible in app.
- Risk comes only from verified rules JSON. AI never sets risk level.
- Unrecognized input never shows GREEN. The app shows a friendly retry prompt ("Didn't catch that, please speak again"), not a risk level. GREEN appears only when the worker taps "No danger signs" or the text clearly says none.
- Rules JSON must be verified against MoHFW guidelines by a health-literate person before any real use.

## Non-goals
Login, backend, cloud, iOS, payments, diagnosis, medication dosing.

## Success criteria
- Works fully in airplane mode.
- 30+ scripted Marathi/Hindi cases: every RED case flagged RED (no false GREEN).
- Measured RAM, load time, latency on POCO M4 Pro, reported in README.
