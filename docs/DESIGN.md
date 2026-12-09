# Design

Status: colors/rules final. Screen specs: fill from AI-generated mockups in `design/` (placeholder layouts below).

## Principles
Big touch targets (min 56dp, main buttons 72dp). One main action per screen. Icon + word + color for risk. Readable in sunlight and one-handed. Marathi/Hindi/English labels from `strings.xml`.

## Brand tokens (Palette 1)
| Token | Hex | Use |
|---|---|---|
| primary | #CB7087 | main buttons, top bar (white bold text, 20sp+) |
| primaryContainer | #EDBECA | secondary buttons, chips |
| surface | #FFD6DC | cards |
| background | #FFF1E4 | screen background |
| onBackground | #8E1523 | headings, body text (maroon, high contrast) |

## Risk tokens (fixed, never brand-colored)
| Level | Color | Icon | Word (en / hi / mr) |
|---|---|---|---|
| RED | #C62828, white text | warning | Refer today / आज रेफर करें / आजच रेफर करा |
| YELLOW | #F9A825, dark text | alert | Visit PHC soon / जल्द PHC जाएं / लवकर PHC ला जा |
| GREEN | #2E7D32, white text | check | Routine care / सामान्य देखभाल / नियमित काळजी |

Labels above are drafts: have a native speaker verify.

**Retry prompt (not a risk level):** soft rose card with mic icon, "Didn't catch that, please speak again" + big Speak again button + "No danger signs" button. Never gray, never green.

## Typography
Title 28sp bold, body 20sp, button 22sp bold, risk word 32sp bold. Font: system default with Devanagari support (Noto Sans Devanagari).

## Screens
1. **Home**: large mic button (center), "type instead" link, language switch, log shortcut.
2. **Confirm**: transcript in large text, editable; buttons "Correct / Speak again".
3. **Risk card**: full-width risk banner (color+icon+word), matched danger signs list, action line, "Speak again" button, "Save and finish". Disclaimer footer.
4. **Case log**: list of past cases (date, risk chip, symptoms summary).
5. **Settings**: language (mr/hi/en), voice speed, about/disclaimer.

## Flow
Home -> (mic or type) -> Confirm -> Risk card -> auto-saved -> Home.

## States to design
Listening, processing, retry prompt, no-mic-permission, empty log, model-missing.
