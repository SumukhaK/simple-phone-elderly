# HANDOFF — Simple Phone for Elderly Parents

| Field | Value |
| --- | --- |
| Date | 2026-12-28 |
| Session status | Stopped after Phase 1 at ~90% session usage |
| Repository | `https://github.com/SumukhaK/simple-phone-elderly` (private) |
| Working directory | `/mnt/d/Sarvam/App-ideas/elderly` |
| Active branch | `develop` |
| Phase 1 commit | `7bbd7fc` (`docs: add PRD and system design for Simple Phone (Phase 1)`) |
| Next phase | Phase 2 — `docs/UI_UX_DESIGN.md` |

---

## 1. Repository state

### New repository

- **Remote `simple-phone`:** `https://github.com/SumukhaK/simple-phone-elderly.git` (private).
- **`main`:** `938ac89` — baseline imported from `SumukhaK/freebuff-hourly` (`main`): benchmark reference app (`app/`), pure engine (`core/`), harness (`harness/`), `results.tsv`, `auto-wakeup-problem-statement.md`, `README.md`, `API_DOCS.md`.
- **`develop`:** `7bbd7fc` — merge of `origin/sdk` (`050c3b2`) into `develop`, with benchmark files restored, plus `docs/PRD.md` and `docs/SYSTEM_DESIGN.md`. `HANDOFF.md` is added on top of this commit.
- **`develop` Gradle settings:** `include(":core", ":hourly-sdk", ":sample")`. The `app/` directory is preserved for the benchmark but excluded from the `develop` build because AGP 9 rejects two modules sharing the `dev.sumukh.hourly` namespace (`app` and `hourly-sdk`).
- **Untracked user file:** `app-ideas.md` in the repo root. It is the source idea list; do not delete it.

### `freebuff-hourly` cleanup

- Remote `develop` branch was deleted from `SumukhaK/freebuff-hourly` (`git push origin --delete develop`).
- The local `freebuff-hourly` clone at `/mnt/d/Sarvam/FreeBuff-Auto` was restored to clean `main` (`938ac89`); local `sdk` was restored to `origin/sdk` (`050c3b2`).
- Do **not** push Simple Phone work to `freebuff-hourly`. The `origin` remote in `/mnt/d/Sarvam/App-ideas/elderly` remains as a read-only reference; use `simple-phone` for all pushes.

### Remotes in `/mnt/d/Sarvam/App-ideas/elderly`

```text
origin       https://github.com/SumukhaK/freebuff-hourly.git   (reference only)
simple-phone https://github.com/SumukhaK/simple-phone-elderly.git (primary)
```

---

## 2. Phase 1 completed

### Deliverables

- `docs/PRD.md` (589 lines):
  - Executive summary and problem statement.
  - Market/prior-art audit: BIG Launcher, BaldPhone, Oscar Senior, Snug Safety, Senior Launcher, Elder Launcher, with verified sources and what works/fails.
  - Personas: Elderly Parent (primary), Family Caregiver (secondary), anti-personas.
  - Eight user journeys: setup, daily use, manual check-in, automated hourly check-in, degraded/missed check-in, SOS, caregiver review, lost/force-stopped phone.
  - MVP scope, out-of-scope, explicit non-goals.
  - 24 functional requirements and 18 non-functional requirements.
  - Success metrics, assumptions/constraints, risks/mitigations, open questions, release criteria, references.
- `docs/SYSTEM_DESIGN.md` (1103 lines):
  1. Requirements and problem scoping.
  2. Functional and non-functional requirements (accessibility, <= 240 wakes/day, offline resilience, latency, zero local heavy hardware dependency).
  3. High-level architecture: module boundaries (`core/`, `hourly-sdk/`, new `simple-phone-core/`, new `simple-phone/`), MVVM/MVI + Clean Architecture, dependency rule, navigation model, SDK integration, threading/lifecycle.
  4. Data and knowledge: domain models, persistence, verified Android 14-17 facts, explicit assumptions, engineering Do's and Don'ts.
  5. Tools, libraries and tech stack, with why chosen and alternatives rejected.
  6. Orchestration: hourly wake, manual check-in, health transitions, caregiver alerts, SOS, setup.
  7. Guardrails, safety and quality: truthful reporting, accidental-touch protection, SOS safeguards, privacy/permissions, quality gates.
  8. Scaling and maintainability: modularization, OEM quirk isolation, dependency inversion, versioning, localization.
  9. Monitoring, evaluation and iteration: extended GitHub Actions emulator harness, crash/health telemetry, acceptance gates, iteration plan.

### Key grounded engine facts

- `core/Strategy.kt`:
  - `plan()` uses `BOOT_RECEIVER`, `ALARM`, `WORKMANAGER`, and `FOREGROUND_SERVICE` when allowed.
  - Alarm mode is `EXACT_ALLOW_WHILE_IDLE` when `canScheduleExactAlarms()` is true, otherwise `INEXACT_ALLOW_WHILE_IDLE`; never `setAlarmClock`.
  - WorkManager fallback is at `duty.intervalMs + 5_000L` (1 h + 5 s in production defaults; 65 s in the compressed benchmark where 1 real minute = 1 duty hour).
  - `pushIntervalMs = 0`, `fgsLoopCheckin = false`.
  - `assess()` returns `UNSUPPORTED` below API 34, `DEGRADED` above API 37, `UNKNOWN` when `forceStopped`, `DEGRADED` for any lost-protection reason, and `PROTECTED` only when the reason list is empty.
- `core/Baselines.kt`: `fgsAllowed()` is false on force stop, false from boot on API 35+, and false on API 35+ when `fgsTimedOut` or `fgsHoursUsed24h >= 5.5`.
- `hourly-sdk/PlatformProbe.kt`: reads documented APIs only; maps standby bucket `<= 10` to `ACTIVE`, 20 to `WORKING_SET`, 30 to `FREQUENT`, 40 to `RARE`, else `RESTRICTED`; sets `forceStopped = false`.
- `hourly-sdk/Engine.kt`: synchronized wake; observes, assesses, plans, applies layers, reports status on change, checks in when due or when health changed.
- `hourly-sdk/HourlyManager.kt`: `start`, `stop`, `wakeNow`, `health`, `reasons`, `isForegroundServiceRunning`, `lastCheckinAt`, `installId`, `setObserverBaseUrl`.
- E5 result: 100.00 on API 34-37, Honesty and Cost gates pass, 43.0-45.3 wakes/day against the 240/day budget.

### Grounded gaps / proposed additive SDK extensions

1. **`STANDBY_BUCKET_EXEMPTED` (5) mapping:** `PlatformProbe` maps `<= 10` to `ACTIVE`, so `EXEMPTED` becomes `ACTIVE`. The sibling Autoresearch Wave 4 evidence says `EXEMPTED` should be treated as `RESTRICTED` on API 37. Verify with a contract test and fix if confirmed.
2. **`forceStopped` probe:** `PlatformProbe` sets `forceStopped = false` because it cannot observe force stop while not running. On API 35+, `ApplicationStartInfo.wasForceStopped()` can be checked at process start to report recovery/UNKNOWN. Add as an additive SDK extension.
3. **Manual check-in:** `HourlyManager.wakeNow()` checks in only when the duty gate is due or health changed. Add `HourlyManager.checkInNow(source)` for the manual "I'm OK" button.
4. **Health observation:** add `HourlyManager.observe()` or a listener so the app does not poll unnecessarily.

All extensions must keep the existing API stable and the E5 benchmark at 100.00.

### Verified external sources

See `docs/PRD.md` section 14 for the full list. Key sources fetched 28 December 2026:

- BIG Launcher: `https://biglauncher.com/home/en/`, `https://biglauncher.com/pricing/en/`
- BaldPhone: `https://github.com/UriahShaulMandel/BaldPhone`
- Oscar Senior: `https://www.oscarsenior.com/platform`, `https://wiki.oscarsenior.com/en/getting-started`
- Snug Safety: `https://www.snugsafe.com/how-snug-works-for-people-who-live-alone`, `https://www.snugsafe.com/for-emergency-contacts`
- WCAG 2.2 SC 1.4.6, 2.5.5, 2.5.8: `https://www.w3.org/WAI/WCAG22/Understanding/contrast-enhanced.html`, `.../target-size-enhanced.html`, `.../target-size-minimum.html`
- Android touch targets: `https://support.google.com/accessibility/android/answer/7101858`
- Android 14-17 behavior changes, alarms, FGS types, notifications, package visibility, `RoleManager`, `UsageStatsManager`
- Google Play policies: `QUERY_ALL_PACKAGES` (`answer/10158779`), sensitive permissions (`answer/16558241`)

---

## 3. Resume Phase 2 — exact instructions

### Goal

Create `docs/UI_UX_DESIGN.md` as a Senior UI/UX Designer specializing in gerontechnology, WCAG AAA accessibility and Android Material accessibility standards. Do not write application code yet; Phases 1, 2 and 3 must be committed to `develop` before Phase 4.

### Required contents of `docs/UI_UX_DESIGN.md`

1. **Visual design system**
   - Typography scale with minimum `sp` sizes and dynamic font scaling (support up to 200%; no clipped primary actions).
   - WCAG AAA contrast ratios: >= 7:1 normal text, >= 4.5:1 large text (W3C SC 1.4.6).
   - Color-blind-safe semantic palette mapping clearly to `PROTECTED`, `DEGRADED`, `UNKNOWN`, `UNSUPPORTED`; status must never be color-only (icon shape + text + color).
   - Minimum touch target sizes: >= 48dp everywhere, >= 64dp secondary, >= 72dp primary home actions, >= 8dp spacing (16dp between primary actions).
2. **ASCII wireframes** for the key screens (Home, Call Family, SOS countdown, SOS result, I'm OK confirmation, Caregiver PIN, Caregiver home, Setup permissions, Health details, Apps, Messages).
3. **Screen inventory** with purpose, primary actions, back behavior and accessibility notes.
4. **Navigation graph**: flat, zero-backstack-trap hierarchy; Home is root; back from any secondary screen returns Home; caregiver sub-screens return to Caregiver home.
5. **Interaction rules**: no hidden gestures, tap over swipe, confirmation modals for destructive actions, back behavior, PIN lockout, caregiver auto-lock, offline/error states.
6. **Haptic/audio feedback specs**: event, haptic type, audio cue, duration, respect system settings.

### Verified palette and contrast ratios (computed in this session)

Use these tokens or re-verify any replacement with the WCAG contrast formula.

**Light theme**

| Token | Hex | Text on token | Contrast |
| --- | --- | --- | --- |
| Background | `#FFFFFF` | `#000000` | 21.00:1 |
| Secondary surface | `#F2F2F2` | `#000000` | 18.76:1 |
| Primary action (Call Family) | `#0B3D91` | `#FFFFFF` | 10.04:1 |
| Secondary action (Messages) | `#005A5B` | `#FFFFFF` | 8.04:1 |
| Emergency | `#B00020` | `#FFFFFF` | 7.33:1 |
| SOS | `#8B0000` | `#FFFFFF` | 10.01:1 |
| Check-in (I'm OK) | `#0B5D1E` | `#FFFFFF` | 8.08:1 |
| Apps | `#4A148C` | `#FFFFFF` | 11.86:1 |
| Caregiver | `#333333` | `#FFFFFF` | 12.63:1 |

**Status palette (light)**

| State | Text/icon | Background | Contrast | Icon shape |
| --- | --- | --- | --- | --- |
| `PROTECTED` | `#0B5D1E` | `#E6F4EA` | 7.12:1 | Check circle |
| `DEGRADED` | `#5C3D00` | `#FFF4D6` | 9.03:1 | Warning triangle |
| `UNKNOWN` | `#0B3D91` | `#E3ECF9` | 8.43:1 | Question-mark circle |
| `UNSUPPORTED` | `#3A3A3A` | `#EDEDED` | 9.72:1 | Slash/block circle |

**Dark theme**

| Token | Hex | Text on token | Contrast |
| --- | --- | --- | --- |
| Background | `#121212` | `#FFFFFF` | 18.73:1 |
| Surface | `#1E1E1E` | `#FFFFFF` | 16.67:1 |
| Protected tint | `#121212` | `#A5D6A7` | 11.40:1 |
| Degraded tint | `#121212` | `#FFE082` | 14.48:1 |
| Unknown tint | `#121212` | `#90CAF9` | 10.71:1 |
| Unsupported tint | `#121212` | `#E0E0E0` | 14.19:1 |

**Typography proposal**

| Role | Size | Line height | Weight | Notes |
| --- | --- | --- | --- | --- |
| Display | 40sp | 48sp | Bold | SOS countdown, confirmation |
| Headline | 32sp | 40sp | Bold | Screen titles |
| Title | 28sp | 36sp | SemiBold | Card titles |
| Body Large | 24sp | 32sp | Regular | Primary buttons, main copy |
| Body | 20sp | 28sp | Regular | Secondary copy |
| Label | 18sp | 24sp | Medium | Button labels, chips |
| Caption | 16sp | 22sp | Regular | Minimum secondary text |

Use `sp` everywhere; support font scale up to 200%; avoid fixed heights on text containers; test with `LocalDensity` fontScale = 2.0.

**Touch targets**

- Primary home actions: >= 72dp height, full-width or 2-column grid, 16dp gap.
- Secondary buttons: >= 64dp height.
- All interactive controls: >= 48dp x 48dp (Android minimum).
- Minimum spacing between targets: 8dp; primary actions 16dp.
- SOS Cancel: >= 72dp height, full width.
- Caregiver PIN keypad: >= 72dp keys.

### Screen inventory to cover

- Setup wizard: Welcome, Language, Permissions, Contacts, Apps, PIN, Check-in, Verify, Done.
- Home.
- Call Family (favourite contacts).
- Messages (conversation list) and Compose message.
- Emergency confirmation.
- SOS countdown and SOS result.
- I'm OK confirmation.
- Apps (allowlist grid).
- Caregiver PIN gate.
- Caregiver home (health details).
- Caregiver permissions, contacts, allowed apps, alerts/observer.
- Test alert / Test SOS.
- Stop check-in confirmation.
- Health details (parent-friendly explanation).
- Offline/error states.

### Interaction rules to cover

- Tap over swipe; no swipe-only actions.
- No hidden gestures (no long-press-only, no double-tap, no edge swipe).
- Confirmation modals for destructive actions: stop check-in, remove contact, change PIN, disable protection, clear data, emergency call.
- SOS: 5-second countdown with large Cancel; no silent calls; Test SOS never contacts real numbers.
- Back: returns to previous screen or Home; on Home does nothing or shows a brief "Press home" message; never exits to a confusing stack.
- Caregiver PIN: 3 failed attempts -> 30-second wait; auto-lock after 2 minutes or on background.
- Status card: `liveRegion = Polite`; never color-only; plain-language reasons with one-tap fix actions.
- Offline: local check-in saved; UI says "Saved on this phone" and does not claim the family received it.
- Reduced motion: respect system animation scale; no flashing.

### Haptic/audio feedback to cover

| Event | Haptic | Audio |
| --- | --- | --- |
| Primary button tap | Light tick | Optional soft click |
| Check-in confirmed | Medium confirmation | Short positive tone |
| SOS countdown tick | Light tick each second | Short tick; announce 5, 3, 1 |
| SOS cancelled | Medium | Short neutral tone |
| SOS dispatched | Long confirmation | Distinct alert tone |
| Error / permission denied | Double tick | Short low tone |
| Caregiver alert | Long pattern | High-importance notification sound |

Respect system haptics/audio settings; provide a caregiver toggle; never rely on audio alone.

### Exact resume commands

```bash
cd /mnt/d/Sarvam/App-ideas/elderly
git checkout develop
git pull simple-phone develop
# Read docs/PRD.md and docs/SYSTEM_DESIGN.md, then write docs/UI_UX_DESIGN.md
git add docs/UI_UX_DESIGN.md
git commit -m "docs: add UI/UX design specification (Phase 2)"
git push simple-phone develop
```

### Phase 2 verification checklist

- [ ] `docs/UI_UX_DESIGN.md` exists and covers all six required areas.
- [ ] Every status state has a non-color channel (icon shape + text).
- [ ] Contrast ratios are stated and meet WCAG AAA (>= 7:1 normal, >= 4.5:1 large).
- [ ] Touch targets meet >= 48dp / 64dp / 72dp and spacing >= 8dp.
- [ ] Font scale up to 200% is addressed.
- [ ] Navigation graph is flat with no back-stack traps.
- [ ] Confirmation modals and SOS safeguards are specified.
- [ ] Haptic/audio specs are specified and respect system settings.
- [ ] Commit is pushed to `simple-phone/develop`.

---

## 4. Phase 3 preview (after Phase 2)

1. Ensure `develop` exists from `main` (already done).
2. Create `docs/ISSUES.md` and GitHub issues in `SumukhaK/simple-phone-elderly` using:

```bash
"/mnt/c/Program Files/GitHub CLI/gh.exe" issue create \
  --repo SumukhaK/simple-phone-elderly \
  --title "..." \
  --body-file /tmp/issue-XX.md
```

3. Every issue must contain:
   - **Objective** (what it does).
   - **Context & Architectural References** (links to sections in `docs/PRD.md`, `docs/SYSTEM_DESIGN.md`, `docs/UI_UX_DESIGN.md`).
   - **Strict Scope & Out-of-Scope**.
   - **Definition of Done (DoD)**: unit tests, Compose UI/contract tests, detekt/ktlint pass, CI green.
4. Write issues so any AI agent can execute them identically without ambiguity.

Suggested issue sequence (to refine in Phase 3):

1. `simple-phone-core` module scaffold + pure domain models.
2. `ProtectionStateMapper` + contract tests against `Strategy.assess`.
3. `AlertPolicy` + tests (debounce/cooldown/transitions).
4. `SosStateMachine` + tests (countdown/cancel/call/SMS/escalation).
5. `SetupValidator` + PIN hashing contract + tests.
6. Additive SDK: `HourlyManager.checkInNow()` + tests.
7. Additive SDK: `HourlyManager.observe()` / listener + tests.
8. Additive SDK: `wasForceStopped()` probe (API 35+) + tests.
9. Additive SDK: verify/fix `STANDBY_BUCKET_EXEMPTED` mapping + contract test.
10. `simple-phone` app scaffold: Compose theme, navigation, `AppContainer`.
11. Room + DataStore persistence + repositories.
12. Home screen + status card + six actions.
13. Call Family + contacts + telephony fallback.
14. Messages + SMS fallback.
15. Emergency confirmation.
16. SOS countdown + result + Test SOS.
17. Manual check-in + observer delivery status.
18. Apps allowlist via `<queries>` launcher intent.
19. Caregiver PIN gate + caregiver home + permission checklist.
20. Setup wizard.
21. Caregiver alerts (local notification + optional SMS).
22. Accessibility pass (TalkBack, 200% font, contrast, targets).
23. Localization (English + Kannada).
24. CI workflow `simple-phone-ci.yml` (JVM, build, API 34-37 instrumented, benchmark regression).
25. README + release notes + final release PR `develop` -> `main`.

---

## 5. Phase 4 and 5 preview

- **Phase 4:** TDD (Red/Green/Refactor), parallel git worktrees from `develop`, branch naming `feature/<issue>-<short-name>`, `bugfix/<issue>-<short-name>`, `upkeep/<issue>-<short-name>`. One issue per PR. Worker implements and runs local JVM tasks only (`./gradlew test detekt ktlintCheck`); never run local Android emulators. Reviewer checks SOLID, Karpathy's 4 skills, `SYSTEM_DESIGN.md`, `UI_UX_DESIGN.md`, TDD coverage. Merge only after GitHub Actions CI passes.
- **Phase 5:** final release PR `develop` -> `main`; update `README.md` with architecture diagrams, setup, accessibility overview, benchmark results and release notes; merge only when all checks pass.

---

## 6. Environment notes

- **No Linux JDK/Gradle/adb in PATH.** Windows JDK 19 and Android Studio JBR exist; Android SDK is at `/mnt/c/Users/sumuk/AppData/Local/Android/Sdk` (platforms up to 36; platform 37 is installed by CI). Use GitHub Actions for builds and emulators.
- **GitHub CLI:** `/mnt/c/Program Files/GitHub CLI/gh.exe`, authenticated as `SumukhaK` with `repo` and `workflow` scopes.
- **Git credential helper:** `!"/mnt/c/Program Files/GitHub CLI/gh.exe" auth git-credential` (configured in `/mnt/d/Sarvam/App-ideas/elderly`).
- **Remotes:** `simple-phone` = new repo (primary); `origin` = `freebuff-hourly` (reference only; do not push).
- **Do not modify** `/mnt/d/Sarvam/FreeBuff-Auto` (restored to clean `main`) or push Simple Phone work to `freebuff-hourly`.
- **Do not delete** `app-ideas.md` (untracked user source file).

---

## 7. Open questions from `docs/PRD.md` section 12

1. Check-in cadence: keep 1 hour, or allow caregiver to choose 1/2/4 hours? (SDK `Duty` is build-time today.)
2. Observer in MVP: local caregiver SMS/notification only, or also a reference HTTP observer?
3. Language set: English + Kannada for MVP; which additional Indian languages are required?
4. Emergency number: device default or caregiver-configured? (Proposed: caregiver-configurable with local default.)
5. SMS/contacts permissions: direct `SEND_SMS`/`READ_CONTACTS` with intent fallbacks, or default-app intents only?
6. PIN recovery: proposed device unlock + re-run setup; no backdoor.
7. Distribution: direct APK, F-Droid, or Google Play closed testing first?
8. Real-device matrix: which non-Pixel phones (Samsung, Xiaomi, Honor, Oppo, Vivo) are available for the 14-day slow loop?

---

## 8. Phase 1 verification already performed

- Docs grounded against `core/Strategy.kt`, `core/Baselines.kt`, `core/VersionRules.kt`, `core/Model.kt`, `hourly-sdk/Engine.kt`, `HourlyManager.kt`, `AlarmScheduler.kt`, `WorkScheduler.kt`, `PlatformProbe.kt`, `StateStore.kt`, `ObserverClient.kt`, `HourlyService.kt`, `BootAndPushReceivers.kt`, `harness/bench.py`, `harness/observer.py`, `results.tsv`, `README.md`, `API_DOCS.md`, and `auto-wakeup-problem-statement.md`.
- External claims verified against official product pages, W3C WCAG 2.2 pages, Android Developers documentation, and Google Play policy pages (fetched 28 December 2026).
- Contrast ratios computed with the WCAG relative-luminance formula; all listed pairs meet >= 7:1.
- `develop` pushed to `simple-phone`; `develop` deleted from `freebuff-hourly`; local `freebuff-hourly` restored to clean `main`.
