# UI_SPEC (build screens from this)

Kotlin, Jetpack Compose, Material3. Sizes in dp (Figma frames are 360x800, 1px = 1dp). Colors/tokens: docs/DESIGN.md. All text via `strings.xml` keys (table at end), never hardcoded. Font: Noto Sans Devanagari for mr/hi. Figma file: "ASHA Vaani UI" (first 8 screens exist; this spec is the source of truth).

## Global
- Screen bg `background` #FFF1E4. Horizontal padding 16. Vertical gap between blocks 16. Corner radius: buttons 20, cards 16, chips 12.
- Touch targets >= 56. Main buttons 72 tall, full width.
- Every button: bold label (22sp) with English-subtitle style only in mr/hi modes (16sp below label, the second language is the English string). In en mode show no subtitle.
- Footer on all main screens: `disclaimer`, 14sp, centered, maroon at 70% alpha.
- Risk screens always: color + icon + word.
- Status/nav bars: edge-to-edge, content respects insets.

## Components (composables)
| Name | Spec |
|---|---|
| `AppTopBar(title, showBack, showLangSwitch)` | 56 tall, bg primary #CB7087, white bold 22sp title. Back arrow 24 icon in 48 target. Lang switch: 3-segment pill (मराठी / हिंदी / EN), selected segment white bg + maroon text, others transparent + white text. |
| `PrimaryButton(label, subtitle?, icon?, onClick)` | 72 tall, radius 20, bg #CB7087, white bold 22sp, optional icon 24 left, soft shadow 2dp. |
| `SecondaryButton(...)` | 72 tall (56 for minor actions like "Type instead"), bg #EDBECA, maroon #8E1523 text. |
| `RiskBanner(level)` | Full width, 80 tall, radius 20 (top corners only when under top bar), left white circle 40 with colored icon (RED warning, YELLOW alert, GREEN check), word 32sp bold. RED #C62828 white text; YELLOW #F9A825 dark text #3E2723; GREEN #2E7D32 white text. |
| `SignChip(text, icon)` | height 40, radius 12, bg #EDBECA, maroon 16sp text, 20 icon. |
| `RiskChip(level)` | height 32, radius 16, level color bg, icon 16 + word 14sp bold. |
| `InfoCard(content)` | bg #FFD6DC, radius 16, padding 16. |
| `CaseCard(date, level, summary)` | InfoCard; row 1: date 16sp bold left, RiskChip right; row 2: summary 16sp, max 2 lines. Tappable (to screen 13). |
| `MicButton(state)` | Circle 200, bg #CB7087, white mic icon 80; 2 concentric halo rings (#EDBECA at 40% and 20% alpha, +24 each). Listening state: icon pulses, side sound-wave bars. |
| `DisclaimerFooter()` | see Global. |

## Screens (route: name)
Stage 1 = build now. Later = skip until PLAN says.

### 1 `home` (Stage 1)
TopBar(title app_name, lang switch). Illustration (simple pregnant woman + health worker, 120 tall, centered; may be vector placeholder). MicButton centered (tap -> `listening` if STT available else `typed`). Label `speak` 28sp bold + English subtitle. SecondaryButton(56) `type_instead` -> `typed`. SecondaryButton(72) `select_signs` -> `checklist`. Bottom row two SecondaryButtons (equal width): `case_log` -> `log`, `settings` -> `settings`. Footer.

### 2 `listening` (Stage 3)
Same as Home but MicButton active, text `listening` 28sp, PrimaryButton `stop` (square icon) -> `processing`.

### 3 `confirm` (Stage 1)
TopBar(back). Title `confirm_title` 28sp bold centered. InfoCard (dashed 1.5dp border #CB7087) with label `you_said` 14sp, transcript 22sp in an editable text field (multi-line, min 5 lines), hint `tap_to_edit`. Buttons stacked: PrimaryButton `correct` -> run extraction -> `processing` -> result; SecondaryButton `speak_again` -> `home`/`listening`; SecondaryButton `no_danger` -> `risk` with GREEN (explicit, no matching). Footer.

### 4/5/6 `risk` RED / YELLOW / GREEN (Stage 1)
TopBar(back, title `result`). RiskBanner(level). InfoCard: heading `danger_signs_found` (RED) / `warning_signs_found` (YELLOW) / `check_result` (GREEN) 16sp bold; FlowRow of SignChips (matched signs; GREEN shows one green-outlined chip `no_danger`); divider; action line 22sp bold maroon from rules actionKey (`refer_today_action` "Go to PHC now" / `visit_phc_soon_action` / `refer_if_worried`). Buttons: SecondaryButton `listen_again` (speaker icon; calls TTS, Stage 2); PrimaryButton `save_finish` -> save case, -> `home`. RED only: extra PrimaryButton-style outline button `referral` -> `referral` (Later). Text of signs/actions comes from rules JSON keys, never invented. Footer.

### 7 `retry` (Stage 1)
TopBar. InfoCard(centered): mic icon in 64 circle (#EDBECA), `retry_msg` 22sp bold centered, English subtitle. PrimaryButton `speak_again`; SecondaryButton `no_danger` (-> GREEN). Friendly, not red/gray. Not saved.

### 8 `log` (Stage 1)
TopBar(back, title `case_log`). LazyColumn of CaseCards newest first. Empty state: dashed-border InfoCard `log_empty` with icon. Bottom SecondaryButton `home`. Data from Room.

### 9 `typed` (Stage 1)
TopBar(back). Title `type_title` 28sp. Large multiline text field (min 6 lines, 22sp, radius 16, white bg, 2dp border #CB7087). Language chips (mr/hi/en) labelled `language` change the app language (same setting as the top-bar switch and Settings); extraction uses that language plus English. PrimaryButton `check` -> `confirm` (or straight to result). Keyboard-safe (imePadding).

### 10 `processing` (Stage 1, shown briefly even for keyword path)
Centered CircularProgressIndicator 72 (color primary), `processing` 28sp, subtitle English. No buttons; back cancels.

### 11 `settings` (Stage 1)
TopBar(back, title `settings`). Sections as InfoCards: Language (3 radio rows mr/hi/en), Voice speed (Slider 0.5x-1.5x, default 1.0), Ambulance number (text field, numeric, default empty; label `ambulance_number`; note: set per state, verify), About (disclaimer text + version). Persist with DataStore or SharedPreferences.

### 12 `first_launch` (Later)
Step 1: language chooser, three large PrimaryButtons (मराठी, हिंदी, English). Step 2: mic permission explainer (icon, `mic_why` text) + PrimaryButton `allow` -> system permission. Step 3 (Stage 3+): model-missing notice with path.

### 13 `case_detail` (Later)
TopBar(back). RiskBanner, InfoCard transcript, FlowRow SignChips, date/time, SecondaryButton `listen_again`, `referral` button.

### 14 `referral` (Later)
TopBar(back, `referral`). Large InfoCard summary for PHC doctor: date, signs, risk, action, 22sp. PrimaryButton `call_ambulance` (phone icon) -> dial intent to Settings number (disabled with hint if empty). SecondaryButton share-as-text.

### 15 `signs_guide` (Later)
TopBar(back, `signs_guide`). Scrollable list grouped RED / YELLOW (section headers with RiskChip), each row: icon, sign name 20sp; generated from danger_signs.json. Reachable from Home via small link or Settings.

### 16 `checklist` (Stage 1)
TopBar(back, title `checklist_title`). Scrollable list with one tile per sign in danger_signs.json: min 64 tall, radius 16, name 22sp. Unselected: bg #FFD6DC, maroon text. Selected: bg #CB7087, white text + check icon. No risk colors on tiles. Fixed bottom: PrimaryButton `check` (disabled until at least one tile is selected), SecondaryButton `no_danger`. `check` sends the selected sign ids straight to the RuleEngine (no text extraction); the saved transcript is the selected sign names joined by `, `. `no_danger` -> GREEN as on the Confirm screen. Reachable from Home via SecondaryButton `select_signs`.

## Navigation (Navigation-Compose)
home -> typed | listening | checklist | log | settings; typed -> confirm; listening -> processing -> confirm; checklist -> risk; confirm -> processing -> risk | retry; risk -> home (after save) | referral; retry -> listening/home | risk(GREEN); log -> case_detail -> referral.

## Strings (keys; drafts, native speaker must verify)
| key | mr | hi | en |
|---|---|---|---|
| app_name | आशा वाणी | आशा वाणी | ASHA Vaani |
| speak | बोला | बोलें | Tap and speak |
| type_instead | लिहून सांगा | लिखकर बताएं | Type instead |
| case_log | नोंदी | रिकॉर्ड | Case log |
| settings | सेटिंग्ज | सेटिंग्स | Settings |
| home | मुख्य पान | होम | Home |
| disclaimer | केवळ निर्णय सहाय्य, निदान नाही. | केवल निर्णय सहायता, निदान नहीं। | Decision support only, not a diagnosis. |
| listening | ऐकत आहे... | सुन रहे हैं... | Listening... |
| stop | थांबवा | रोकें | Stop |
| confirm_title | हे बरोबर आहे का? | क्या यह सही है? | Is this correct? |
| you_said | तुम्ही सांगितले | आपने कहा | You said |
| tap_to_edit | बदलण्यासाठी स्पर्श करा | बदलने के लिए छुएं | Tap to edit |
| correct | बरोबर आहे | सही है | Correct |
| speak_again | पुन्हा बोला | फिर से बोलें | Speak again |
| no_danger | लक्षणे नाहीत | कोई लक्षण नहीं | No danger signs |
| result | निकाल | परिणाम | Result |
| risk_red | आजच रेफर करा | आज ही रेफर करें | Refer today |
| risk_yellow | लवकर PHC ला जा | जल्द PHC जाएं | Visit PHC soon |
| risk_green | नियमित काळजी | सामान्य देखभाल | Routine care |
| danger_signs_found | आढळलेली धोक्याची लक्षणे | पाए गए खतरे के लक्षण | Danger signs found |
| warning_signs_found | आढळलेली लक्षणे | पाए गए लक्षण | Warning signs found |
| check_result | तपासणी निकाल | जांच परिणाम | Check result |
| refer_today_action | आता PHC ला जा | अभी PHC जाएं | Go to PHC now |
| visit_phc_soon_action | लवकर PHC ला भेट द्या | जल्द PHC में दिखाएं | Visit PHC soon |
| refer_if_worried | काळजी वाटल्यास रेफर करा | चिंता हो तो रेफर करें | Refer if worried |
| listen_again | ऐका | सुनें | Listen again |
| save_finish | जतन करा | सहेजें | Save and finish |
| retry_msg | नीट ऐकू आले नाही, कृपया पुन्हा बोला | ठीक से सुनाई नहीं दिया, कृपया फिर से बोलें | Didn't catch that, please speak again |
| processing | तपासत आहे... | जांच रहे हैं... | Analyzing... |
| type_title | लक्षणे लिहा | लक्षण लिखें | Type the symptoms |
| checklist_title | दिसणारी लक्षणे निवडा | दिसणारे लक्षण चुनें | Tap the signs you see |
| select_signs | लक्षणे निवडा | लक्षण चुनें | Select signs |
| check | तपासा | जांचें | Check |
| log_empty | अजून नोंदी नाहीत | अभी कोई रिकॉर्ड नहीं | No cases yet |
| ambulance_number | रुग्णवाहिका क्रमांक | एम्बुलेंस नंबर | Ambulance number |
| call_ambulance | रुग्णवाहिका बोलवा | एम्बुलेंस बुलाएं | Call ambulance |
| referral | रेफरल | रेफरल | Referral |
| signs_guide | धोक्याची लक्षणे | खतरे के लक्षण | Danger signs |

Sign display names (`sign_<id>`): English names from danger_signs.json IDs. mr/hi display names exist (Stage 1D) and are listed in STATUS.md "Needs human review"; they never change risk levels.
