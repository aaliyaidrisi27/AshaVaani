# ASHA Vaani – UI Specification (v1)

Source of truth: the Round 2 clickable prototype (24 screens) plus the project handover. This document is written for Kotlin + Jetpack Compose implementation. Clinical content (signs, thresholds, actions, follow-up questions) is **not** defined here; it must come from the approved rules file.

---

## 1. Product rules the UI must respect

- Decision support only, not a diagnosis. The line "Decision support only, not a diagnosis." appears on every result screen and on the referral summary.
- Offline-first. No login or logout. Optional app PIN and a worker profile instead.
- Unrecognised input never becomes GREEN. It goes to the Retry state.
- GREEN is shown only when the user explicitly confirms "No danger signs".
- Follow-up answers may raise or confirm risk, never lower it. A woman's stored risk can only go up when a new case is saved.
- Do not force creating a woman's profile before a check. Saving a case without a profile is allowed.
- Languages: Marathi (default), Hindi, English. Marathi is the primary line, English is the small secondary line.
- No sample, demo or prototype wording anywhere in the shipped UI.

---

## 2. Design tokens ("Clinical Calm")

### Colour
| Token | Hex | Use |
|---|---|---|
| bg | `#FDF5ED` | Screen background (about 60%, with white) |
| surface | `#FFFFFF` | Inputs, sheets, document card |
| hairline | `#EADFD8` | Dividers, input borders |
| heading | `#8E1523` | Titles, key text, icons (about 30%) |
| body | `#3A2A2D` | Body text |
| secondary | `#7A4A52` | Sub-labels |
| primary | `#B5546F` | Single primary action and active states only (about 10%) |
| tint | `#FFD6DC` | Selected-row background |
| risk red | `#C62828` (text `#FFFFFF`) | RED |
| risk yellow | `#F9A825` (text `#3A2A2D`) | YELLOW |
| risk green | `#2E7D32` (text `#FFFFFF`) | GREEN |

- Minimum contrast 4.5:1 for text.
- High-contrast mode: body `#000000`, secondary `#2B1215`, hairline `#7A4A52`, primary `#8E1523`.
- Risk is never shown by colour alone: always icon plus word (RED ▲, YELLOW ●, GREEN ✓ as outline/filled icons, plus the label).

### Typography
- Body and UI: **Mukta** (Latin and Devanagari).
- Screen titles and large headings: **Noto Serif Devanagari** 700, with Mukta as fallback.
- Brand wordmark only (splash, PIN): **Cormorant Garamond** 600 for "ASHA", Noto Serif Devanagari 700 for "वाणी". Bundle these fonts; do not load them from the network.
- At most three text sizes per screen: title (1.5×), body (1×), secondary (0.875×).
- User text-size setting scales the base: Normal 16sp, Large 19sp, Extra large 22sp.

### Spacing and shape
- Strict 8dp grid. Screen side padding 24dp. One left edge per screen.
- Group with spacing and 1dp hairline dividers, not boxes. Use boxed surfaces only for: inputs, the bottom sheet, the dialog, the referral document card, and the selected language card.
- Buttons: min height 56dp, radius 16dp. All touch targets at least 56dp (bottom navigation bar 72dp).
- Primary button: filled rose, white text. Secondary: white with 1dp neutral border, maroon text. Text button: no border, maroon text.
- Only one primary button per screen.

### Icons
Single outline icon set, 1.5dp stroke, 24dp default, round caps and joins. Needed: back, chevron, mic, records, bell, more (three dots), check, plus, search, backspace, phone. Use maroon or white; rose only when active.

### Mascot
Use the existing ASHA Vaani images selectively, always centred:
- Welcome/success pose: Language.
- Thinking pose: Listening, Processing, Retry.
- Avatar circle (44dp): Home header.
- Concern pose: empty states (Records, Reminders).
- **Never** on: Splash, Permissions, Result (RED/YELLOW/GREEN), Referral summary, Settings, PIN, Save sheet.

---

## 3. Navigation

Bottom navigation with four tabs, shown only on top-level screens (Home, Records, Reminders, More):

1. Check (mic icon) → Home
2. Records (file icon)
3. Reminders (bell icon)
4. More (three dots)

More lists exactly two items: **Danger-sign guide** and **Settings**.

All other screens are pushed on the back stack with a back arrow. Result screens replace Processing in the back stack, so Back from a result returns to Confirm.

Header pattern: back arrow row, then title (serif, 1.5×) with optional English sub-label, then a hairline. Screens that carry their own heading in the body have no header text; the header collapses to the back-arrow row only (or nothing if there is no back).

---

## 4. Core flow

```
Splash → Language → Permissions → Home
Home → (mic) Listening → Confirm → Processing → Result → Save sheet → Records
Home → Type / select signs → Confirm → Processing → Result → Save sheet → Records
Result RED/YELLOW → Referral summary
Records → Woman detail → Case detail → Result (read-only)
```

First launch only shows Language and Permissions. After that the app opens to Home (after PIN, if enabled).

---

## 5. Screens (24)

### 1. Splash
Warm radial gradient (`#F4E9DA` centre to `#E1BFAD` edge). A maroon serif "AV" fades in, spreads and fades out as "ASHA" over "वाणी" settles, centred. Small sparkle near the bottom at the end. About 3s, then Language (first launch) or Home. No mascot.

### 2. Language
Centred welcome mascot, title "स्वागत आहे" with "Welcome · Choose language". Three selectable cards: मराठी, हिंदी, English (selected card: tint background, rose border, check). Primary: Next.

### 3. Permissions
One screen. Title "ॲपला दोन परवानग्या हव्यात", one instruction line, then two blocks (outline icon, name, one-line reason): Microphone, Notifications. Primary: "परवानग्या द्या" (requests both). Text link: "आता नको" (continue without; Home then shows a mic-off hint and the mic button opens Type/select).

> **Stage 3 note (current implementation):** the permissions screen is **mic-only**. `RECORD_AUDIO` is requested only when the user taps the mic. The notifications row and `POST_NOTIFICATIONS` are deferred to the reminders stage; do not add them before that (docs/DECISIONS.md, PLAN.md). The screen is built with the Stage 1 components/tokens so the v2 restyle can repaint it later.

### 4. Home
Header: avatar circle, "नमस्कार", PHC name, language chip (opens Settings → Language). Focal point: large rose mic button (128dp, outline mic icon) with "बोला / Tap and speak". Below: two secondary buttons "लिहा" and "निवडा" (both open Type / select). Section "आज करायचे": today's due reminders (dot coloured by the woman's risk) plus a row to the Danger-sign guide. No statistics widgets.

### 5. Type / select signs
One screen: multi-line text field, "बोलून सांगा" button to Listening, then a checklist of signs (checkbox rows, min 56dp) plus an exclusive row "धोक्याची लक्षणे नाहीत". Selecting a sign clears "none"; selecting "none" clears signs. Primary: Next → Confirm.

### 6. Listening
Header "ऐकत आहे". Centred thinking mascot, animated waveform, live transcript under "तुम्ही सांगितले". Primary: Stop → Confirm. Text button: "लिहा / निवडा".

### 7. Confirm
Editable transcript field plus "Detected signs" as check rows. If nothing was recognised, show a neutral line instead of rows. Primary: "तपासा" (Check). Text button: "बदला" (back to Type / select). If the transcript was edited, detection is re-run from the text before checking; otherwise the existing detection is kept.

### 8. Processing
Thinking mascot, three bouncing dots, indeterminate bar, line "इंटरनेटशिवाय तपासणी चालू आहे". Text button: Cancel. Auto-advances to the result (the real engine is local and near-instant; keep a minimum display of about 1s to avoid flicker).

### 9–11. Result RED / YELLOW / GREEN
Header "निकाल / Result". Structure (same for all three):
1. Result banner: white icon disc, risk headline (1.5×), English line. RED `#C62828`, YELLOW `#F9A825` with dark text, GREEN `#2E7D32`.
2. Action headline (1.5×) with English sub-line.
3. "आढळलेली लक्षणे": rows with icon, name, English name (RED ▲ red, YELLOW ● amber-dark).
4. RED: buttons "PHC ला फोन" and "रुग्णवाहिका" (side by side). YELLOW: "PHC ला फोन". GREEN: none.
5. RED/YELLOW: text button "रेफरल सारांश" → Referral summary.
6. Footer: "ऐका" (secondary, reads the result aloud) and **"जतन करा" (the only primary)**; disclaimer line below.

Headline and action wording come from the approved rules, not from the prototype. When opened from Case detail, the Save button becomes "मागे" (Back).

### 12. Retry (not understood)
Centred thinking mascot, "समजले नाही / Didn't catch that", one explanation line. Not a risk result: no risk colour, no Save. Buttons: primary "पुन्हा बोला", secondary "लिहा / निवडा", text "धोक्याची लक्षणे नाहीत" (goes to Confirm with the explicit none choice).

### 13. Save-to-record (bottom sheet over a result)
Opened by Save. Contents: title, search field (name or village, filters live), "अलीकडील" list of up to three recent women, a "+ नवीन महिला" row (opens Add/Edit woman), and a text button "वगळा" which saves the case without a profile. Choosing a woman saves the case, raises her risk if the new level is higher, shows a toast and opens Records (Checks tab).

### 14. Records
Tabs: महिला / तपासण्या. Search field (women tab), risk filter chips (सर्व, लाल, पिवळे, हिरवे), grouped list (day headers). Rows are flat: left risk bar, name and age or time, summary, risk label. Primary on the women tab: "+ नवीन महिला". Empty state: concern mascot plus one line.

### 15. Woman detail
Name header. Age, village, phone and risk label; pregnancy-week progress bar (`weeks / 40`) when known. Primary "नवीन तपासणी", secondary "बदला". Tabs: तपासण्या, आठवण, टिपा. Notes tab has a text field and "टीप जोडा". A woman saved without a profile shows no age, phone or pregnancy bar.

### 16. Add / Edit woman
Fields (all start empty on Add; never show "undefined"): name (required), age, village, phone, pregnancy weeks. Primary: Save. Validation message: "नाव आवश्यक आहे".

### 17. Case detail
Header: woman name, date and time. Risk label and sign summary beside a risk-coloured bar. "पाठपुरावा स्थिती": single-choice rows (रेफर केले, PHC ला भेट दिली, पूर्ण). Primary "निकाल पहा" (opens the stored result), text button "आठवण जोडा" (prefills the woman).

### 18. Referral summary
Document-style white card (not a risk screen, no mascot): worker, PHC, woman, date, signs, risk label, action, disclaimer. Buttons: **Share (primary)**, "PDF जतन" (Save as PDF), "रुग्णवाहिका" (calls the ambulance number from Settings). The same content is rendered to an A4 PDF.

### 19. Reminders
Tabs: आज, येणारे, पूर्ण. Flat rows: woman, reason, date and time, "झाले" button (or "पूर्ण"). Primary: "+ नवीन आठवण". Empty state with concern mascot.

### 20. Add reminder
Woman (picker), reason chips (पाठपुरावा, तपासणी भेट, लसीकरण, PHC भेट), date, time, repeat (एकदाच, रोज, दर आठवड्याला), note. Primary: Save, then back to Reminders with a toast. A saved reminder schedules a local notification with actions "उघडा" and "नंतर" (snooze 10 min).

### 21. More
Two rows: Danger-sign guide, Settings.

### 22. Danger-sign guide
List of signs: name, English name, risk label, and an "ऐका" button that speaks the sign's description. Descriptions and audio text come from the approved source.

### 23. Settings
One scrollable page, hairline-separated sections (no cards), each with its own anchor so entry points can scroll to it:
1. **भाषा आणि आवाज** – language (radio rows), speaking speed slider (0.5–1.5×), auto-speak switch, voice-pack status (with Download button when missing), "आवाज तपासा".
2. **अक्षरांचा आकार आणि कॉन्ट्रास्ट** – three size buttons, high-contrast switch. Applies instantly.
3. **कार्यकर्ता आणि PHC प्रोफाइल** – name, ASHA ID, PHC, village, PHC phone, ambulance number.
4. **गोपनीयता** – App PIN switch, Change PIN, Lock now.
5. **डेटा** – export referral PDF, export CSV, backup, restore.
6. **माहिती** – version, one-line disclaimer, sources, Demo mode switch.

The Home language chip opens this page scrolled to section 1.

### 24. PIN lock
Stacked "ASHA / वाणी" wordmark, "PIN टाका" with English sub-line, four dots, 3×4 keypad (backspace as outline icon). Used for unlock, and for set/change PIN ("नवीन PIN टाका"). Shown at launch when the PIN switch is on. No mascot.

---

## 6. Data model (UI view)

- **Woman**: id, name, age, village, phone, pregnancyWeeks, risk (highest seen), notes[]. `isUnlinked` is not needed: a case may have no woman.
- **Case**: id, womanId (nullable), createdAt, risk, detectedSigns[], transcript, followUpStatus (referred, visited, done).
- **Reminder**: id, womanId or name, reason, date, time, repeat, note, done.
- **Profile/settings**: language, speechRate, autoSpeak, textSize, highContrast, pinEnabled, workerName, ashaId, phc, village, phcPhone, ambulanceNumber, demoMode.

---

## 7. Behaviour details

- Detection from text is done by the local rules engine, not by the UI. The prototype's keyword matching is a stand-in.
- A saved case's risk is stored; opening it never recomputes it.
- Case ordering: newest first, grouped by day.
- Back from a result goes to Confirm; a result must never offer Save twice for the same check.
- Text and voice input accept Marathi, Hindi, English, and Roman-script text.
- Every user-facing toast is plain wording with no "sample" or "demo" text.

---

## 8. Accessibility

- 56dp minimum touch targets; 4.5:1 contrast; text scales to 22sp without clipping.
- Risk conveyed by icon and word, not only colour.
- All icons have content descriptions. The mic button is announced as "बोला".
- Results can be read aloud with "ऐका".
- Respect the system font scale on top of the in-app size setting.

---

## 9. Out of scope for the UI prototype (for implementation)

- Approved clinical content: signs, risk rules, result and action wording, follow-up questions, danger-sign guide text.
- Speech-to-text, text-to-speech, voice-pack management.
- Runtime permission handling and notification scheduling.
- PIN storage (hashed, local), delete-data policy, and backup/restore files.
- PDF generation, CSV export, share intent.
- Making `womanId` optional on a case.
- Bundling Mukta, Noto Serif Devanagari and Cormorant Garamond.
- Follow-up question screen: not designed; add only when approved content exists.
