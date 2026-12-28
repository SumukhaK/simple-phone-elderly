# UI/UX Design Specification

## Simple Phone for Elderly Parents

| Field | Value |
| --- | --- |
| Document | `docs/UI_UX_DESIGN.md` |
| Version | 1.0 (Phase 2) |
| Date | 2026-12-28 |
| Status | Released (v1.0.0) |
| Audience | Elderly Parent (primary user), Family Caregiver (setup and observer) |
| Standards | WCAG 2.2 AA/AAA, Android Material accessibility, Android 14-17 (API 34-37) |
| Related documents | `docs/PRD.md`, `docs/SYSTEM_DESIGN.md`, `docs/ISSUES.md`, `HANDOFF.md` |

---

## 1. Design principles

1. **Calm, not clever.** The parent sees one flat home screen with six large actions. No app drawer, no hidden gestures, no surprise navigation.
2. **Truth before reassurance.** The status card never shows `PROTECTED` unless the engine reports `PROTECTED` with no reasons. `DEGRADED`, `UNKNOWN` and `UNSUPPORTED` are shown plainly with a reason and a next step.
3. **Large by default.** Primary actions are at least 72dp tall, all controls are at least 48dp, and text is at least 16sp (primary copy 20-24sp). The layout survives 200% font scaling.
4. **Never color alone.** Every status has a distinct icon shape, a text label and a color. Every action has an icon and a text label.
5. **Tap over swipe.** Every action is a visible tap target. No swipe-only actions, no long-press-only actions, no double-tap shortcuts.
6. **Confirm what cannot be undone.** Destructive actions and emergency calls use a confirmation modal. SOS uses a 5-second countdown with a very large Cancel button.
7. **Soft lock, honest limits.** Caregiver settings are PIN-protected and the app drawer is hidden, but the app cannot block the notification shade or Settings without device-owner mode. The UI says so instead of pretending.
8. **Offline is normal.** Calls, SMS, contacts, SOS, manual check-in and the local health card work without network. The UI says "Saved on this phone" when the observer was not reached.
9. **Respect the person.** No ads, no upsells, no dark patterns, no fake urgency, no medical claims. The parent is addressed directly and respectfully.

---

## 2. Visual design system

### 2.1 Color tokens

All contrast ratios below were computed with the WCAG relative-luminance formula. Every text/background pair meets WCAG 2.2 AAA (>= 7:1 for normal text; >= 4.5:1 for large text; W3C SC 1.4.6).

#### Light theme

| Token | Hex | Foreground | Contrast | Use |
| --- | --- | --- | --- | --- |
| `background` | `#FFFFFF` | `#000000` | 21.00:1 | Screen background |
| `surface` | `#F2F2F2` | `#000000` | 18.76:1 | Cards, secondary panels |
| `onSurface` | `#000000` | `#FFFFFF` | 21.00:1 | Primary text |
| `onSurfaceMuted` | `#333333` | `#FFFFFF` | 12.63:1 | Secondary text |
| `primary` (Call Family) | `#0B3D91` | `#FFFFFF` | 10.04:1 | Call Family action |
| `secondary` (Messages) | `#005A5B` | `#FFFFFF` | 8.04:1 | Messages action |
| `emergency` | `#B00020` | `#FFFFFF` | 7.33:1 | Emergency call action |
| `sos` | `#8B0000` | `#FFFFFF` | 10.01:1 | SOS action |
| `checkIn` | `#0B5D1E` | `#FFFFFF` | 8.08:1 | I'm OK action |
| `apps` | `#4A148C` | `#FFFFFF` | 11.86:1 | Apps action |
| `caregiver` | `#333333` | `#FFFFFF` | 12.63:1 | Caregiver button |
| `outline` | `#595959` | `#FFFFFF` | 7.00:1 | 2dp borders and focus rings |

#### Status palette (light)

| State | Text/icon | Background | Contrast | Icon shape | Non-color channel |
| --- | --- | --- | --- | --- | --- |
| `PROTECTED` | `#0B5D1E` | `#E6F4EA` | 7.12:1 | Check circle | Label "Protected" + check icon |
| `DEGRADED` | `#5C3D00` | `#FFF4D6` | 9.03:1 | Warning triangle | Label "Needs attention" + triangle |
| `UNKNOWN` | `#0B3D91` | `#E3ECF9` | 8.43:1 | Question-mark circle | Label "Unknown" + question mark |
| `UNSUPPORTED` | `#3A3A3A` | `#EDEDED` | 9.72:1 | Slash/block circle | Label "Not supported" + slash |

#### Dark theme

| Token | Hex | Foreground | Contrast | Use |
| --- | --- | --- | --- | --- |
| `background` | `#121212` | `#FFFFFF` | 18.73:1 | Screen background |
| `surface` | `#1E1E1E` | `#FFFFFF` | 16.67:1 | Cards, secondary panels |
| `protectedTint` | `#121212` | `#A5D6A7` | 11.40:1 | Protected status text/icon |
| `degradedTint` | `#121212` | `#FFE082` | 14.48:1 | Degraded status text/icon |
| `unknownTint` | `#121212` | `#90CAF9` | 10.71:1 | Unknown status text/icon |
| `unsupportedTint` | `#121212` | `#E0E0E0` | 14.19:1 | Unsupported status text/icon |

#### Color-blind safety rules

- Status is never communicated by color alone. Each state has a unique icon shape, a text label, and a border pattern (solid for `PROTECTED`, dashed for `DEGRADED`, dotted for `UNKNOWN`, double for `UNSUPPORTED`).
- Action buttons use distinct icons and labels; color is secondary.
- Red and green are never the only difference between two states or actions.
- Focus rings use `outline` plus a 2dp offset; focus is visible in both themes.
- Text is never placed over a photo or gradient without a solid scrim that meets 7:1.

### 2.2 Typography scale

Use `sp` for all text. Never use `dp` for text. Support dynamic font scaling up to 200% (`LocalDensity.fontScale = 2.0f`); avoid fixed-height text containers; allow wrapping and scrolling.

| Role | Size | Line height | Weight | Use |
| --- | --- | --- | --- | --- |
| Display | 40sp | 48sp | Bold | SOS countdown, full-screen confirmation |
| Headline | 32sp | 40sp | Bold | Screen titles |
| Title | 28sp | 36sp | SemiBold | Card titles, contact names |
| Body Large | 24sp | 32sp | Regular | Primary buttons, main copy |
| Body | 20sp | 28sp | Regular | Secondary copy, list rows |
| Label | 18sp | 24sp | Medium | Button labels, chips, field labels |
| Caption | 16sp | 22sp | Regular | Minimum secondary text, helper text |

Rules:

- Minimum text size anywhere is 16sp. Primary actions use at least 24sp.
- Line length is capped at about 40-50 characters for body copy.
- No all-caps sentences; short labels may use sentence case.
- Text alignment is start-aligned; centered text is reserved for full-screen confirmations and the SOS countdown.
- At 200% font scale, primary actions remain fully visible and tappable; secondary content scrolls.
- Use `TextOverflow.Visible` or wrapping for primary actions; never ellipsize a primary action label.

### 2.3 Spacing and layout grid

- Base unit: 4dp. Spacing scale: 4, 8, 12, 16, 24, 32, 48dp.
- Screen margins: 24dp horizontal on phones; 16dp on very small screens.
- Primary action grid: 2 columns on phones >= 360dp wide; 1 column below 360dp or at 200% font scale if labels do not fit.
- Gap between primary actions: 16dp.
- Minimum gap between any two interactive targets: 8dp.
- Vertical rhythm: 24dp between sections; 16dp between cards; 12dp between rows.
- Safe areas: respect system bars and display cutouts; never place a primary action under the gesture bar.
- Baseline viewport: 360 x 640dp; also test 320 x 568dp (small) and 412 x 915dp (large).

### 2.4 Touch targets

| Control | Minimum size | Spacing |
| --- | --- | --- |
| Primary home action | 72dp height, >= 160dp width (2-column grid) | 16dp gap |
| Secondary button | 64dp height, >= 160dp width | 12dp gap |
| Standard control (row, chip, icon button) | 48 x 48dp | 8dp gap |
| SOS Cancel | 72dp height, full width | 16dp from countdown |
| Caregiver PIN keypad key | 72 x 72dp | 12dp gap |
| Contact button | 72dp height, full width | 12dp gap |
| App tile | 96dp height, >= 140dp width | 16dp gap |
| Confirmation dialog button | 64dp height | 12dp gap |

- The touch target includes the full hit area, not just the visible icon.
- Use `Modifier.minimumInteractiveComponentSize()` and explicit `sizeIn` for custom controls.
- Never place two destructive actions next to each other without a gap and a confirmation.

### 2.5 Iconography

- Icon size: 40dp for primary actions, 32dp for secondary actions, 24dp for inline status.
- Icons are simple, filled, high-contrast shapes with a text label beside or below them.
- Status icons: check circle (`PROTECTED`), warning triangle (`DEGRADED`), question-mark circle (`UNKNOWN`), slash/block circle (`UNSUPPORTED`).
- Action icons: phone handset (Call Family), speech bubble (Messages), emergency cross/phone (Emergency), SOS/alert (SOS), check mark (I'm OK), grid (Apps), shield/person (Caregiver).
- Every icon has a `contentDescription` or is marked decorative when paired with a visible label.
- Never use an icon without a label for a primary action.

### 2.6 Shape, elevation and borders

- Corner radius: 16dp for cards and primary buttons; 12dp for dialogs; 8dp for chips.
- Borders: 2dp `outline` on cards and buttons; 3dp on focused controls.
- Elevation: minimal; use borders and surface contrast instead of shadows for clarity.
- Status cards use a 2dp border in the status color plus a 12dp tinted background.
- Dialogs use a solid surface with a 2dp outline and a dimmed scrim (60% black) that still leaves the dialog text at >= 7:1.

### 2.7 Motion and reduced motion

- Motion is minimal and functional: 150-200ms fade/slide for screen transitions, 100ms press feedback.
- No flashing, bouncing, parallax or auto-playing animation.
- Respect system animation scale (`Settings.Global.ANIMATOR_DURATION_SCALE`); when animations are off, use instant transitions.
- SOS countdown uses a numeric countdown and a progress ring; the ring is not the only indicator.
- Loading states use a static "Loading..." label plus a progress indicator; no skeleton shimmer.

---

## 3. Status mapping and copy

The status card is the most important element on the home screen. It must be readable at a glance and truthful.

| Engine state | Parent label | Parent explanation | Caregiver label | Caregiver explanation | Primary action |
| --- | --- | --- | --- | --- | --- |
| `PROTECTED` | "Protected" | "Your phone checks in every hour." | "Protected" | "Engine reports no lost protection." | "View details" |
| `DEGRADED` | "Needs attention" | "Some protection is off. Ask your family to help." | "Degraded" | Exact engine reasons, one per row | "Fix" (opens the relevant setting) |
| `UNKNOWN` | "Unknown" | "The phone cannot confirm protection right now." | "Unknown" | "The app cannot confirm protection. An outside observer can notice silence." | "Check again" |
| `UNSUPPORTED` | "Not supported" | "This Android version is not supported for hourly check-ins. Calls still work." | "Unsupported" | "Hourly check-in needs Android 14 (API 34) or newer." | "Learn more" |

Rules:

- `PROTECTED` is shown only when `health == PROTECTED` and `reasons.isEmpty()`.
- `DEGRADED` always shows at least one plain-language reason and a "Fix" action.
- `UNKNOWN` never shows a green check; it uses the question-mark icon and blue/gray tint.
- `UNSUPPORTED` still allows calls, SMS, contacts and SOS; only the hourly check-in is unavailable.
- The status card uses `liveRegion = Polite` so TalkBack announces changes without interrupting.
- The status card is not tappable as a whole; the "View details" / "Fix" button is the explicit target.

### 3.1 Plain-language reason mapping

| Engine reason (from `Strategy.assess`) | Parent copy | Caregiver copy | Fix action |
| --- | --- | --- | --- |
| `background restricted by user` | "The phone is limiting this app." | "Background activity is restricted for this app." | Open app info / battery settings |
| `restricted standby bucket` | "The phone is limiting check-ins." | "The app is in the restricted standby bucket." | Open app; keep it active; show OEM guidance |
| `device is in Doze` | "The phone is resting. Check-ins may be late." | "Device is in Doze; while-idle alarms are limited." | Explain; no destructive action |
| `battery optimization exemption is missing` | "The phone may pause check-ins." | "Battery optimization is on for this app." | Open battery optimization settings |
| `exact alarms are not allowed; inexact fallback only` | "Reminders may be late." | "Exact alarms are off; inexact fallback only." | Open exact-alarm settings |
| `dataSync foreground-service time limit reached` | "The phone paused background check-ins." | "dataSync FGS 6h/24h limit reached." | Explain; wait for reset or open app |
| `system update detected (Build.FINGERPRINT changed)` | "The phone was updated. Check-ins were rechecked." | "Build.FINGERPRINT changed; permissions may have reset." | Re-run permission checklist |
| `last check-in is overdue` | "Check-in is late." | "Last check-in is overdue by X minutes." | "Check again" / "Send check-in" |
| `force stopped: the app cannot recover; only outside detection can report it` | "The app was stopped. Ask your family to open it." | "Force stop detected; only outside detection can report it." | Open app; explain outside observer |
| `untested Android version (API N)` | "This Android version is not tested yet." | "Untested Android version (API N); reporting degraded." | "Learn more" |

---

## 4. Screen inventory

| # | Screen | Purpose | Primary actions | Back behavior | Accessibility notes |
| --- | --- | --- | --- | --- | --- |
| 1 | Setup: Welcome | Explain what the app does and does not do | "Start setup", "Learn more" | Exit setup | Headline 32sp; body 20sp; no hidden gestures |
| 2 | Setup: Language | Choose English or Kannada; preview text size | Language radio list, "Next" | Previous step | Radio buttons >= 64dp; TalkBack announces selected |
| 3 | Setup: Permissions | Explain and request notifications, exact alarms, battery, optional call/SMS/contacts/location | "Allow" per permission, "Next" | Previous step | Each permission has a plain-language reason; denied state is visible |
| 4 | Setup: Contacts | Add emergency contact and up to five favourites | "Add contact", "Pick from contacts", "Next" | Previous step | Large rows; delete requires confirmation |
| 5 | Setup: Apps | Choose up to six allowed apps | App checkboxes, "Next" | Previous step | Uses `<queries>` launcher intent; no `QUERY_ALL_PACKAGES` |
| 6 | Setup: PIN | Set a 4-6 digit caregiver PIN | PIN keypad, "Next" | Previous step | 72dp keys; PIN never shown in plaintext; salted hash |
| 7 | Setup: Check-in | Start hourly check-in; set observer URL; test alert | "Start check-in", "Test alert", "Next" | Previous step | Shows health result; no false `PROTECTED` |
| 8 | Setup: Verify | Show final health and permission checklist | "Fix" per issue, "Finish" | Previous step | `DEGRADED` requires explicit acknowledgement |
| 9 | Setup: Done | Confirm handover; set default home | "Set as home", "Done" | Home | `RoleManager.ROLE_HOME` on API 29+; fallback instructions |
| 10 | Home | Six large actions + status card + Caregiver button | Call Family, Messages, Emergency, SOS, I'm OK, Apps, Caregiver | Does nothing or brief "Press home" | Status card `liveRegion`; all targets >= 72dp; no app drawer |
| 11 | Call Family | Favourite contacts with large photo/name buttons | Tap contact to call; "Add" in caregiver mode | Home | Contact button >= 72dp; TalkBack reads name and number |
| 12 | Messages | Recent conversations and compose entry | Open conversation, "New message" | Home | No `READ_SMS`; large text; send button >= 64dp |
| 13 | Compose message | Write and send a simple SMS | Text field, "Send", "Cancel" | Messages | Large text field; send button >= 64dp; no hidden send gesture |
| 14 | Emergency | Confirm the emergency number before calling | "Call <number>", "Cancel" | Home | Confirmation modal; number >= 32sp; no accidental one-tap call |
| 15 | SOS countdown | 5-second countdown with large Cancel | "Cancel" (full width, >= 72dp) | Cancel returns Home | Display 40sp; haptic/audio tick; announce 5, 3, 1 |
| 16 | SOS result | Show call/SMS outcome and next steps | "Call again", "Done" | Home | Plain-language outcome; no silent failure |
| 17 | I'm OK confirmation | Confirm manual check-in and delivery status | "Done" | Home | Shows time; says "Saved on this phone" if observer not reached |
| 18 | Apps | Caregiver-approved apps only | Tap app to launch | Home | Grid of >= 96dp tiles; no system app drawer |
| 19 | Caregiver PIN gate | Verify caregiver before settings | PIN keypad, "Cancel" | Home | 72dp keys; 3 failures -> 30s wait; auto-lock |
| 20 | Caregiver home | Health details, last check-in, next expected, FGS state | "Permissions", "Contacts", "Apps", "Alerts", "Test alert", "Test SOS", "Stop check-in" | Home | Exact reasons; no personal data in logs |
| 21 | Caregiver permissions | Permission checklist with fix actions | "Fix" per permission | Caregiver home | Each row shows granted/denied and why |
| 22 | Caregiver contacts | Add/edit/remove contacts and emergency contacts | "Add", "Edit", "Remove" | Caregiver home | Remove requires confirmation |
| 23 | Caregiver allowed apps | Edit the allowlist | Toggle apps, "Save" | Caregiver home | Max 6 apps; no `QUERY_ALL_PACKAGES` |
| 24 | Caregiver alerts | Observer URL, caregiver SMS, cooldown, test alert | "Save", "Test alert" | Caregiver home | URL validation; HTTPS required outside localhost |
| 25 | Caregiver test SOS | Simulate SOS without contacting real numbers | "Run test", "Done" | Caregiver home | Clearly labelled "Test only"; no real call/SMS |
| 26 | Stop check-in confirmation | Confirm stopping the hourly duty | "Stop check-in", "Cancel" | Caregiver home | Destructive action; explains what stops |
| 27 | Health details | Parent-friendly explanation of the current state | "Fix" / "Check again" | Home | Large text; icon + label + reason |
| 28 | Offline/error state | Explain that the observer was not reached or a permission is missing | "Try again", "Ask family" | Home | Never claims delivery; no crash |

---

## 5. Navigation graph

The navigation graph is flat. Home is the root. There are no deep stacks and no hidden gestures.

```text
                              ┌──────────────────────────────┐
                              │            Home              │
                              │  status card + 6 actions     │
                              │  + visible Caregiver button  │
                              └───┬───────┬───────┬───────┬──┘
                                  │       │       │       │
          ┌───────────────────────┘       │       │       └───────────────────────┐
          ▼                               ▼       ▼                               ▼
   ┌─────────────┐                 ┌───────────┐ ┌───────────┐             ┌─────────────┐
   │ Call Family │                 │ Messages  │ │ Emergency │             │    Apps     │
   │  (contacts) │                 │ (list)    │ │ (confirm) │             │ (allowlist) │
   └──────┬──────┘                 └─────┬─────┘ └─────┬─────┘             └──────┬──────┘
          │                              │             │                          │
          ▼                              ▼             ▼                          ▼
     Call / Dialer                 Compose SMS     Call emergency              Launch app
          │                              │             │                          │
          └──────────────┬───────────────┴─────────────┴──────────────────────────┘
                         │  Back returns to Home
                         ▼
                      ┌──────┐
                      │ Home │
                      └──────┘

   Home ──> SOS ──> Countdown (5 s) ──> Calling / SMS sent / Completed
                └──> Cancel ──> Home

   Home ──> I'm OK ──> Confirmation ──> Home

   Home ──> Caregiver ──> PIN gate ──> Caregiver home
                                         ├── Permissions ──> back to Caregiver home
                                         ├── Contacts ──> back to Caregiver home
                                         ├── Allowed apps ──> back to Caregiver home
                                         ├── Alerts / observer ──> back to Caregiver home
                                         ├── Test alert / Test SOS ──> back to Caregiver home
                                         └── Stop check-in (confirm) ──> back to Caregiver home

   Setup (linear wizard):
   Welcome -> Language -> Permissions -> Contacts -> Apps -> PIN -> Check-in -> Verify -> Done -> Home
```

Navigation rules:

1. **Home is the root.** Back from any secondary screen returns to Home.
2. **Caregiver sub-screens** return to Caregiver home, not to Home, so the caregiver can move between settings without re-entering the PIN.
3. **Back on Home** does nothing or shows a brief "Press home" message; it never exits to a confusing stack.
4. **No hidden gestures.** No long-press-only actions, no swipe-only actions, no double-tap shortcuts, no edge-swipe navigation.
5. **No app drawer.** The Apps screen shows only the caregiver allowlist.
6. **Setup is linear.** Back goes to the previous step; the wizard can resume after process death.
7. **Caregiver auto-lock.** Leaving the app or 2 minutes of inactivity locks caregiver mode and returns to Home.
8. **SOS is modal.** While the countdown is active, the only action is Cancel; the system back button also cancels.

---

## 6. ASCII wireframes

### 6.1 Home (360 x 640dp baseline)

```text
┌──────────────────────────────────────────────┐
│  Simple Phone                        10:42   │
├──────────────────────────────────────────────┤
│  ┌────────────────────────────────────────┐  │
│  │  ✓  Protected                          │  │
│  │  Your phone checks in every hour.      │  │
│  │  Last check-in: 10:42                  │  │
│  │  [ View details ]                      │  │
│  └────────────────────────────────────────┘  │
│                                              │
│  ┌──────────────────┐  ┌──────────────────┐  │
│  │  📞              │  │  💬              │  │
│  │  Call Family     │  │  Messages        │  │
│  │  (72dp+)         │  │  (72dp+)         │  │
│  └──────────────────┘  └──────────────────┘  │
│  ┌──────────────────┐  ┌──────────────────┐  │
│  │  🚑              │  │  🆘              │  │
│  │  Emergency       │  │  SOS             │  │
│  └──────────────────┘  └──────────────────┘  │
│  ┌──────────────────┐  ┌──────────────────┐  │
│  │  ✓               │  │  ▦               │  │
│  │  I'm OK          │  │  Apps            │  │
│  └──────────────────┘  └──────────────────┘  │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Caregiver                             │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

Notes:

- The status card is at the top, full width, with a 2dp status border and a 12dp tinted background.
- The six actions are a 2-column grid with 16dp gaps; each is at least 72dp tall.
- The Caregiver button is visible, not hidden behind a gesture; it opens the PIN gate.
- At 200% font scale, the grid switches to one column and scrolls.

### 6.2 Call Family

```text
┌──────────────────────────────────────────────┐
│  ←  Call Family                              │
├──────────────────────────────────────────────┤
│  ┌────────────────────────────────────────┐  │
│  │  [photo]  Meera (Daughter)             │  │
│  │           +91 98xxx xxxxx              │  │
│  │           [ Call ]                     │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  [photo]  Ravi (Son)                   │  │
│  │           +91 99xxx xxxxx              │  │
│  │           [ Call ]                     │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  [photo]  Dr. Rao                      │  │
│  │           +91 80xxx xxxxx              │  │
│  │           [ Call ]                     │  │
│  └────────────────────────────────────────┘  │
│                                              │
│  [ + Add contact ]  (caregiver mode only)    │
└──────────────────────────────────────────────┘
```

### 6.3 Messages

```text
┌──────────────────────────────────────────────┐
│  ←  Messages                                 │
├──────────────────────────────────────────────┤
│  ┌────────────────────────────────────────┐  │
│  │  Meera (Daughter)                      │  │
│  │  "Are you okay? Call me."    10:30     │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Ravi (Son)                            │  │
│  │  "I will visit at 6."        09:15     │  │
│  └────────────────────────────────────────┘  │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  New message                           │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

### 6.4 Compose message

```text
┌──────────────────────────────────────────────┐
│  ←  New message                              │
├──────────────────────────────────────────────┤
│  To: [ Meera (Daughter) ▼ ]                  │
│  ┌────────────────────────────────────────┐  │
│  │  Type your message...                  │  │
│  │                                        │  │
│  │                                        │  │
│  └────────────────────────────────────────┘  │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Send                                  │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Cancel                                │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

### 6.5 Emergency confirmation

```text
┌──────────────────────────────────────────────┐
│  ←  Emergency                                │
├──────────────────────────────────────────────┤
│                                              │
│          Call emergency number?              │
│                                              │
│                 112                          │
│                                              │
│  This will call the emergency services.      │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Call 112                              │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Cancel                                │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

### 6.6 SOS countdown

```text
┌──────────────────────────────────────────────┐
│  SOS                                         │
├──────────────────────────────────────────────┤
│                                              │
│                 5                            │
│                                              │
│        Calling Meera (Daughter) in 5 s       │
│        and sending an SMS to Ravi            │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │                                        │  │
│  │              CANCEL                    │  │
│  │                                        │  │
│  └────────────────────────────────────────┘  │
│                                              │
│  (72dp+ height, full width, high contrast)   │
└──────────────────────────────────────────────┘
```

### 6.7 SOS result

```text
┌──────────────────────────────────────────────┐
│  SOS sent                                    │
├──────────────────────────────────────────────┤
│  ✓  Calling Meera (Daughter)                 │
│  ✓  SMS sent to Ravi                         │
│  !  Location not available                   │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Call again                            │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Done                                  │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

### 6.8 I'm OK confirmation

```text
┌──────────────────────────────────────────────┐
│  ✓  Checked in                               │
├──────────────────────────────────────────────┤
│                                              │
│  You checked in at 10:42.                    │
│  Your family can see you checked in.         │
│                                              │
│  (If the observer was not reached:)          │
│  Saved on this phone. Not sent yet.          │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Done                                  │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

### 6.9 Apps

```text
┌──────────────────────────────────────────────┐
│  ←  Apps                                     │
├──────────────────────────────────────────────┤
│  ┌──────────────┐  ┌──────────────┐          │
│  │  [icon]      │  │  [icon]      │          │
│  │  Phone       │  │  WhatsApp    │          │
│  └──────────────┘  └──────────────┘          │
│  ┌──────────────┐  ┌──────────────┐          │
│  │  [icon]      │  │  [icon]      │          │
│  │  Camera      │  │  Clock       │          │
│  └──────────────┘  └──────────────┘          │
│                                              │
│  Only apps approved by your family appear.   │
└──────────────────────────────────────────────┘
```

### 6.10 Caregiver PIN gate

```text
┌──────────────────────────────────────────────┐
│  ←  Caregiver                                │
├──────────────────────────────────────────────┤
│  Enter your caregiver PIN                    │
│                                              │
│  ● ● ● ●                                     │
│                                              │
│  ┌──────┐  ┌──────┐  ┌──────┐                │
│  │  1   │  │  2   │  │  3   │                │
│  └──────┘  └──────┘  └──────┘                │
│  ┌──────┐  ┌──────┐  ┌──────┐                │
│  │  4   │  │  5   │  │  6   │                │
│  └──────┘  └──────┘  └──────┘                │
│  ┌──────┐  ┌──────┐  ┌──────┐                │
│  │  7   │  │  8   │  │  9   │                │
│  └──────┘  └──────┘  └──────┘                │
│  ┌──────┐  ┌──────┐  ┌──────┐                │
│  │  ⌫   │  │  0   │  │  OK  │                │
│  └──────┘  └──────┘  └──────┘                │
│                                              │
│  Too many attempts. Try again in 30 s.       │
└──────────────────────────────────────────────┘
```

### 6.11 Caregiver home

```text
┌──────────────────────────────────────────────┐
│  ←  Caregiver                                │
├──────────────────────────────────────────────┤
│  ┌────────────────────────────────────────┐  │
│  │  ⚠  Degraded                           │  │
│  │  Exact alarms are off.                 │  │
│  │  Battery optimization is on.           │  │
│  │  [ Fix ]                               │  │
│  └────────────────────────────────────────┘  │
│  Last check-in: 10:42                        │
│  Next expected: 11:42                        │
│  Foreground service: running                 │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Permissions                           │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Contacts                              │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Allowed apps                          │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Alerts and observer                   │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Test alert                            │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Test SOS                              │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Stop check-in                         │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

### 6.12 Setup: permissions

```text
┌──────────────────────────────────────────────┐
│  Setup 2 of 8                                │
├──────────────────────────────────────────────┤
│  Allow Simple Phone to work                  │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Notifications             [ Allow ]   │  │
│  │  Needed for caregiver alerts and the   │  │
│  │  check-in notification.                │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Exact alarms              [ Allow ]   │  │
│  │  Helps check-ins happen on time.       │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Battery optimization      [ Open ]    │  │
│  │  Stops the phone pausing check-ins.    │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Phone calls               [ Allow ]   │  │
│  │  For one-tap calling. Optional.        │  │
│  └────────────────────────────────────────┘  │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Next                                  │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

### 6.13 Health details

```text
┌──────────────────────────────────────────────┐
│  ←  Protection details                       │
├──────────────────────────────────────────────┤
│  ┌────────────────────────────────────────┐  │
│  │  ⚠  Needs attention                    │  │
│  │  Some protection is off.               │  │
│  └────────────────────────────────────────┘  │
│                                              │
│  What is wrong:                              │
│  1. Exact alarms are off.                    │
│     Reminders may be late.                   │
│     [ Fix ]                                  │
│  2. Battery optimization is on.              │
│     The phone may pause check-ins.           │
│     [ Fix ]                                  │
│                                              │
│  Last check-in: 10:42                        │
│  Next expected: 11:42                        │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Check again                           │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

### 6.14 Offline/error state

```text
┌──────────────────────────────────────────────┐
│  ←  Check-in                                 │
├──────────────────────────────────────────────┤
│  ✓  Saved on this phone                      │
│                                              │
│  Your check-in was saved at 10:42.           │
│  It was not sent to your family's observer   │
│  because the phone is offline.               │
│                                              │
│  ┌────────────────────────────────────────┐  │
│  │  Try again                             │  │
│  └────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────┐  │
│  │  Done                                  │  │
│  └────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

---

## 7. Interaction rules

### 7.1 Tap over swipe

- Every action is a visible tap target. Swipe gestures are never the only way to do something.
- Lists scroll vertically; no horizontal swipe-to-delete. Delete is an explicit button plus a confirmation modal.
- No pull-to-refresh; use an explicit "Check again" button.
- No edge-swipe navigation; the system back gesture/button is supported.

### 7.2 No hidden gestures

- No long-press-only actions.
- No double-tap shortcuts.
- No hidden corners or secret taps.
- The Caregiver entry is a visible button.
- The app drawer is not exposed; the Apps screen is a visible button.

### 7.3 Confirmation modals

Destructive or high-impact actions require a modal with a clear title, a short explanation, a primary action and a Cancel button:

| Action | Modal title | Primary button | Cancel |
| --- | --- | --- | --- |
| Stop hourly check-in | "Stop hourly check-in?" | "Stop check-in" | "Cancel" |
| Remove contact | "Remove <name>?" | "Remove" | "Cancel" |
| Change PIN | "Change caregiver PIN?" | "Change PIN" | "Cancel" |
| Disable protection | "Turn off protection?" | "Turn off" | "Cancel" |
| Clear local data | "Clear all data?" | "Clear data" | "Cancel" |
| Emergency call | "Call emergency number?" | "Call <number>" | "Cancel" |
| Test SOS | "Run a test SOS?" | "Run test" | "Cancel" |

Rules:

- The destructive button is never the default focused button; focus starts on Cancel.
- The modal explains the consequence in plain language.
- The modal is dismissible with Back, which acts as Cancel.
- The modal buttons are at least 64dp tall.

### 7.4 Back behavior

- Back from any secondary screen returns to Home (or to Caregiver home for caregiver sub-screens).
- Back on Home does nothing or shows a brief "Press home" message; it never exits to a confusing stack.
- Back during the SOS countdown cancels the SOS.
- Back in a confirmation modal acts as Cancel.
- Back in the setup wizard goes to the previous step; Back on the first step asks "Exit setup?".

### 7.5 PIN and caregiver session

- PIN is 4-6 digits, stored as a salted PBKDF2 hash; never stored in plaintext.
- 3 failed attempts trigger a 30-second wait with a visible countdown.
- Caregiver mode auto-locks after 2 minutes of inactivity or when the app goes to the background.
- The PIN keypad has 72dp keys and a large OK/backspace.
- The PIN is never shown in notifications, logs or screenshots (use `FLAG_SECURE` on caregiver screens if needed).

### 7.6 SOS interaction

- One tap on SOS opens the 5-second countdown; the countdown starts immediately.
- The Cancel button is full width, at least 72dp tall, and visually dominant.
- The countdown announces 5, 3 and 1 via TalkBack and haptic ticks; it does not announce every second.
- When the countdown completes, the app calls the primary contact and sends an SMS to emergency contacts.
- The result screen shows exactly what was attempted and what succeeded.
- Test SOS never calls or texts real numbers; it shows the same flow with a "Test only" banner.
- If the process dies during SOS, the next launch shows "SOS was started" with Retry and Cancel.

### 7.7 Offline and error states

- Local check-in is saved immediately; the UI says "Saved on this phone" and does not claim the family received it.
- Observer failure is silent to the parent; the caregiver screen shows "Observer not reachable" with the last attempt time.
- Permission denial is explained in plain language with a "Fix" action that opens the relevant system screen.
- No raw exception text, no stack traces, no technical jargon in parent-facing copy.
- Every error screen has a "Try again" and a "Done" or "Ask family" action.

### 7.8 Focus and reading order

- TalkBack focus order follows the visual order: status card, then the six actions in reading order, then Caregiver.
- The status card is a single focusable group with a combined description ("Protected. Your phone checks in every hour. Last check-in 10:42.").
- The SOS countdown is a live region; Cancel is the first focusable action.
- Dialogs trap focus and restore it to the trigger when dismissed.
- Decorative icons are excluded from the accessibility tree.

---

## 8. Haptic and audio feedback

All feedback respects the system haptics and audio settings. The caregiver can disable app feedback in caregiver settings. Audio is never the only channel; visual and haptic feedback always accompany it.

| Event | Haptic | Audio | Duration | Notes |
| --- | --- | --- | --- | --- |
| Primary button tap | Light tick (`HapticFeedbackType.TextHandleMove` or `LongPress` light) | Optional soft click | 20-30ms | Respect system touch sounds |
| Check-in confirmed | Medium confirmation (`HapticFeedbackType.LongPress`) | Short positive tone | 100ms | Also announce via TalkBack |
| SOS countdown tick | Light tick each second | Short tick | 30ms | Announce 5, 3, 1; not every second |
| SOS cancelled | Medium | Short neutral tone | 100ms | Visual confirmation "Cancelled" |
| SOS dispatched | Long confirmation | Distinct alert tone | 300ms | Also show the result screen |
| Error / permission denied | Double tick | Short low tone | 2 x 50ms | Pair with plain-language error |
| Caregiver alert | Long pattern | High-importance notification sound | 500ms | Uses the caregiver alert channel |
| PIN failure | Double tick | Short low tone | 2 x 50ms | Show remaining attempts |
| PIN lockout | Long pattern | Short low tone | 300ms | Show 30-second countdown |

Implementation notes:

- Use `LocalHapticFeedback` in Compose and `Vibrator`/`VibratorManager` only where a longer pattern is needed.
- Use `RingtoneManager`/`ToneGenerator` or a short bundled sound for audio cues; do not use loud alarms.
- Respect `Settings.System.HAPTIC_FEEDBACK_ENABLED` and `Settings.System.SOUND_EFFECTS_ENABLED`.
- Never vibrate or beep repeatedly without a visible reason.
- Do not use audio as a keep-alive (Android 17 restricts background audio; the problem statement forbids fake audio keep-alives).

---

## 9. Accessibility checklist

### 9.1 WCAG 2.2

| Criterion | Level | Requirement | How we meet it |
| --- | --- | --- | --- |
| 1.4.6 Contrast (Enhanced) | AAA | >= 7:1 normal text, >= 4.5:1 large text | All tokens verified; see section 2.1 |
| 1.4.3 Contrast (Minimum) | AA | >= 4.5:1 normal, >= 3:1 large | Exceeded by AAA tokens |
| 1.4.1 Use of Color | A | Color is not the only means | Icon shape + text label + border pattern |
| 1.4.4 Resize Text | AA | Text resizes to 200% without loss | `sp` typography; wrapping; scroll; tested at 200% |
| 2.5.5 Target Size (Enhanced) | AAA | >= 44 x 44 CSS px | Android targets >= 48dp; primary >= 72dp |
| 2.5.8 Target Size (Minimum) | AA | >= 24 x 24 CSS px | Exceeded |
| 2.4.7 Focus Visible | AA | Visible focus | 3dp focus ring with 2dp offset |
| 2.4.3 Focus Order | A | Logical focus order | Visual order; dialogs trap focus |
| 3.3.1 Error Identification | A | Errors described in text | Plain-language error screens |
| 3.3.3 Error Suggestion | AA | Suggest a fix | "Fix" actions and "Try again" |
| 3.2.2 On Input | A | No unexpected context change | No auto-submit; explicit buttons |
| 2.2.1 Timing Adjustable | A | Time limits can be extended | SOS countdown is intentional; PIN lockout shows countdown |
| 2.3.1 Three Flashes | A | No flashing | No flashing animations |

### 9.2 Android accessibility

- Every interactive control has a `contentDescription` or a visible text label; decorative icons use `contentDescription = null`.
- Use `Modifier.semantics { role = Role.Button; stateDescription = ... }` for custom controls.
- Use `liveRegion = LiveRegionMode.Polite` for the status card and check-in confirmation; `Assertive` only for SOS dispatch.
- Minimum touch target 48 x 48dp; primary home actions 72dp; spacing >= 8dp.
- Support TalkBack, Switch Access, and keyboard/D-pad focus.
- Test at 200% font scale and with the largest display size.
- Use `LocalDensity` override in Compose UI tests to verify 200% font scale.
- Do not use `clickable` on a container without a visible label; use `Button`/`Surface` with `onClick` and semantics.
- Respect `Settings.Global.ANIMATOR_DURATION_SCALE` and `Settings.Secure.ACCESSIBILITY_DISPLAY_DALTONIZER_ENABLED` where applicable.

### 9.3 Color-blind safety

- Status uses four distinct shapes: check circle, warning triangle, question-mark circle, slash/block circle.
- Status uses four distinct border patterns: solid, dashed, dotted, double.
- Action buttons use distinct icons and labels; red/green are never the only distinction.
- Test with deuteranopia, protanopia and tritanopia simulations; the icon + label remains unambiguous.

### 9.4 Accessibility test plan

1. Compose semantics tests: every primary action has a label, role and minimum size; status card has a live region; SOS Cancel is focusable.
2. Font-scale tests: render Home, SOS countdown, Caregiver home and Setup permissions at 200% font scale; assert no clipped primary actions.
3. Contrast tests: unit-test the color tokens against the WCAG formula; assert >= 7:1 for all text pairs.
4. TalkBack manual checklist: Home, Call Family, SOS countdown/cancel, Caregiver PIN, Setup permissions, Health details.
5. Accessibility Scanner on the emulator: no critical touch-target or contrast issues.
6. Switch Access / keyboard: all actions reachable in visual order.

---

## 10. Localization and copy guidelines

- MVP languages: English (`en`) and Kannada (`kn`). All user-facing strings live in `res/values/strings.xml` and `res/values-kn/strings.xml`.
- Use `stringResource` and `pluralStringResource`; never concatenate sentences in code.
- Use sentence case; avoid all-caps and abbreviations.
- Keep parent copy short: one idea per sentence, at most two sentences per card.
- Use "you" and "your family"; avoid technical terms such as "standby bucket", "FGS", "Doze" in parent-facing copy. Caregiver copy may use technical terms with a plain-language explanation.
- Numbers, dates and times use the device locale; show 12-hour or 24-hour time according to the system setting.
- Support RTL layouts with `start`/`end`; do not hardcode left/right.
- Do not embed text in images; all text is real text for TalkBack and scaling.
- Provide content descriptions for icons in both languages.
- Run Android Lint `MissingTranslation` and a pseudo-locale build.

### 10.1 Copy examples

| Context | English | Kannada (draft; review with a native speaker) |
| --- | --- | --- |
| Home status protected | "Protected" | "ರಕ್ಷಿತವಾಗಿದೆ" |
| Home status degraded | "Needs attention" | "ಗಮನ ಬೇಕು" |
| Home status unknown | "Unknown" | "ತಿಳಿದಿಲ್ಲ" |
| Home status unsupported | "Not supported" | "ಬೆಂಬಲಿತವಲ್ಲ" |
| I'm OK | "I'm OK" | "ನಾನು ಚೆನ್ನಾಗಿದ್ದೇನೆ" |
| SOS | "SOS" | "SOS" |
| SOS cancel | "Cancel" | "ರದ್ದುಮಾಡಿ" |
| Check-in saved offline | "Saved on this phone. Not sent yet." | "ಈ ಫೋನ್‌ನಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ. ಇನ್ನೂ ಕಳುಹಿಸಿಲ್ಲ." |
| Caregiver PIN prompt | "Enter your caregiver PIN" | "ನಿಮ್ಮ ಆರೈಕೆದಾರರ PIN ನಮೂದಿಸಿ" |

Kannada strings are drafts for the MVP and must be reviewed by a native speaker before release.

---

## 11. Component specifications

### 11.1 `PrimaryActionButton`

- Height: >= 72dp; width: fill available column; 2-column grid on phones >= 360dp.
- Content: 40dp icon + 24sp label, stacked vertically or side by side depending on width.
- Background: action color; foreground: white; 2dp outline in a darker shade for focus.
- Corner radius: 16dp.
- Semantics: `Role.Button`, label = action name, `contentDescription` includes the action and a short hint (for example, "Call Family. Opens your favourite contacts.").
- Pressed state: 8% white overlay; disabled state: 40% opacity with a visible reason.
- Minimum touch target: 72dp height, full column width.

### 11.2 `StatusCard`

- Full width; 16dp corner radius; 2dp status border; 12dp status tint background.
- Content: 32dp status icon + 28sp status label + 20sp explanation + optional "View details"/"Fix" button.
- Semantics: one focusable group; `liveRegion = Polite`; combined description includes state, explanation and last check-in.
- Never color-only: icon shape + label + border pattern.
- `PROTECTED` shows a check circle; `DEGRADED` a warning triangle; `UNKNOWN` a question-mark circle; `UNSUPPORTED` a slash/block circle.

### 11.3 `ConfirmationDialog`

- Title: 28sp; body: 20sp; buttons: 64dp tall.
- Primary action is destructive (red) or neutral; Cancel is always present and initially focused.
- Dismissible with Back (acts as Cancel).
- Semantics: modal dialog; focus trapped; restores focus to the trigger.
- Never auto-confirms; no countdown on destructive dialogs.

### 11.4 `PinKeypad`

- 3 x 4 grid; keys 72 x 72dp; 12dp gaps.
- Digits 0-9, backspace, OK.
- PIN dots show progress; never show the digits.
- 3 failed attempts -> 30-second lockout with a visible countdown; keys disabled during lockout.
- Semantics: each key has a label ("1", "Backspace", "OK"); the PIN field announces the number of digits entered, not the digits.

### 11.5 `ContactButton`

- Full width; >= 72dp height; 16dp radius.
- Content: 56dp photo/avatar + 28sp name + 20sp number + 64dp "Call" button.
- If `CALL_PHONE` is denied, the button says "Open dialer" and uses `ACTION_DIAL`.
- Semantics: "Call <name> at <number>".

### 11.6 `AppTile`

- >= 96dp height; >= 140dp width; 16dp radius.
- Content: 48dp app icon + 20sp label; truncate long labels with a visible full label on focus.
- Semantics: "Open <app>".
- Only caregiver-approved apps are shown.

### 11.7 `SosCountdown`

- Full-screen; 40sp countdown number; 24sp explanation of who will be called/texted.
- Cancel button: full width, >= 72dp height, high contrast, first focusable.
- Progress ring is decorative; the number and text are the primary indicators.
- Haptic tick each second; audio tick; TalkBack announces 5, 3, 1.
- Back cancels.

### 11.8 `HealthReasonRow`

- 20sp reason text + 18sp fix hint + 64dp "Fix" button.
- Each row is a single focusable group; the Fix button is a separate target.
- Never truncate the reason; wrap to multiple lines.

### 11.9 `PermissionRow`

- 20sp permission name + 18sp explanation + 64dp "Allow"/"Open"/"Fix" button.
- Shows granted/denied state with an icon and text, not color alone.
- Denied state explains what will not work and how to fix it.

---

## 12. Compose design tokens

```kotlin
// ui/theme/Color.kt (light theme; dark theme mirrors with the tokens in section 2.1)
object SimplePhoneColors {
    val background = Color(0xFFFFFFFF)
    val surface = Color(0xFFF2F2F2)
    val onSurface = Color(0xFF000000)
    val onSurfaceMuted = Color(0xFF333333)
    val outline = Color(0xFF595959)

    val primary = Color(0xFF0B3D91)      // Call Family
    val secondary = Color(0xFF005A5B)    // Messages
    val emergency = Color(0xFFB00020)    // Emergency
    val sos = Color(0xFF8B0000)          // SOS
    val checkIn = Color(0xFF0B5D1E)      // I'm OK
    val apps = Color(0xFF4A148C)         // Apps
    val caregiver = Color(0xFF333333)    // Caregiver

    val protectedText = Color(0xFF0B5D1E)
    val protectedBg = Color(0xFFE6F4EA)
    val degradedText = Color(0xFF5C3D00)
    val degradedBg = Color(0xFFFFF4D6)
    val unknownText = Color(0xFF0B3D91)
    val unknownBg = Color(0xFFE3ECF9)
    val unsupportedText = Color(0xFF3A3A3A)
    val unsupportedBg = Color(0xFFEDEDED)
}

// ui/theme/Type.kt
val SimplePhoneTypography = Typography(
    displayLarge = TextStyle(fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    bodySmall = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
)

// ui/theme/Dimens.kt
object SimplePhoneDimens {
    val screenMargin = 24.dp
    val primaryActionHeight = 72.dp
    val secondaryButtonHeight = 64.dp
    val minTouchTarget = 48.dp
    val primaryGap = 16.dp
    val minGap = 8.dp
    val cardRadius = 16.dp
    val dialogRadius = 12.dp
    val borderWidth = 2.dp
    val focusRingWidth = 3.dp
}
```

Rules:

- Use `MaterialTheme.typography` tokens; do not hardcode `sp` in screens.
- Use `SimplePhoneDimens` tokens; do not hardcode `dp` in screens.
- Use `Color` tokens; do not hardcode hex values in screens.
- Add a unit test that computes WCAG contrast for every text/background token pair and asserts >= 7:1.

---

## 13. Usability test plan

### 13.1 Participants

- 3 caregivers (adult children) who set up a phone for an elderly parent.
- 3 elderly participants (65+) with low-to-moderate smartphone experience, including at least one with mild vision impairment.
- At least one Kannada speaker for the Kannada copy review.

### 13.2 Tasks and success criteria

| Task | Success criterion |
| --- | --- |
| Set up the app from install to `PROTECTED` | Completes in <= 10 minutes without developer tools |
| Call a family member from Home | <= 2 taps; no confusion about which button to press |
| Trigger and cancel SOS | 1 tap + Cancel within 5 seconds; no accidental call |
| Check in manually | 1 tap; understands whether the family received it |
| Understand a `DEGRADED` state | Can explain what is wrong and tap Fix |
| Enter caregiver mode | Finds the visible Caregiver button; enters PIN; understands auto-lock |
| Use the phone at 200% font scale | All primary actions visible and tappable |
| Use with TalkBack | Completes Home -> Call Family -> SOS cancel without sight |

### 13.3 Questions to ask

- "What does this green/amber/blue/gray card mean to you?"
- "What would you do if you saw 'Needs attention'?"
- "Did you ever feel unsure where the Back button would take you?"
- "Was any text too small or cut off?"
- "Did you understand whether your check-in reached your family?"

### 13.4 Iteration

- Record confusion points and task times.
- Fix any task that fewer than 2 of 3 participants complete.
- Re-test the changed screens with at least one participant.
- Do not claim accessibility or usability success without the test notes.

### 13.5 Final status (v1.0.0)

Automated accessibility and localization checks pass:

- `ThemeContrastTest` verifies every text/background token pair at >= 7:1.
- Compose tests verify 64dp secondary targets and 72dp primary targets on
  caregiver, alerts, setup and SOS controls.
- Compose tests verify 200% font scale on Home, Caregiver, Setup and SOS
  screens.
- `StatusCard` and the SOS countdown expose polite live regions.
- `StringResourceParityTest` verifies identical English/Kannada keys (177 each),
  no duplicates and no blank values; `lintDebug` reports zero
  `MissingTranslation` warnings.

The manual usability test in section 13.1-13.4 has not been run yet and remains
post-release work; no usability success is claimed without participant notes.

---

## 14. References

### Repository

- `docs/PRD.md` sections 4-9 (personas, journeys, MVP scope, FR/NFR, success metrics).
- `docs/SYSTEM_DESIGN.md` sections 3, 4, 6, 7 (architecture, data, orchestration, guardrails).
- `HANDOFF.md` section 3 (Phase 2 requirements and verified palette).

### External (verified 28 December 2026)

- WCAG 2.2 SC 1.4.6 Contrast (Enhanced): https://www.w3.org/WAI/WCAG22/Understanding/contrast-enhanced.html
- WCAG 2.2 SC 2.5.5 Target Size (Enhanced): https://www.w3.org/WAI/WCAG22/Understanding/target-size-enhanced.html
- WCAG 2.2 SC 2.5.8 Target Size (Minimum): https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html
- Android touch target size: https://support.google.com/accessibility/android/answer/7101858
- Android accessibility guidance: https://developer.android.com/guide/topics/ui/accessibility/apps
- Android `RoleManager`: https://developer.android.com/reference/android/app/role/RoleManager
- Android notification runtime permission: https://developer.android.com/develop/ui/views/notifications/notification-permission
- Android 14-17 behavior changes: https://developer.android.com/about/versions/14/behavior-changes-all, https://developer.android.com/about/versions/15/behavior-changes-15, https://developer.android.com/about/versions/15/behavior-changes-all, https://developer.android.com/about/versions/16/behavior-changes-all, https://developer.android.com/about/versions/17/behavior-changes-all
- Android package visibility: https://developer.android.com/training/package-visibility/declaring
- Google Play `QUERY_ALL_PACKAGES` policy: https://support.google.com/googleplay/android-developer/answer/10158779
- Google Play sensitive permissions policy: https://support.google.com/googleplay/android-developer/answer/16558241
