# Simple Phone for Elderly Parents

A senior-friendly Android launcher and phone shell built on the Hourly Check-in
auto-wakeup engine. Simple Phone gives an elderly parent one flat home screen
with large, high-contrast actions, and gives the family caregiver a
PIN-protected control panel, truthful protection status, and optional local or
SMS alerts.

[![simple-phone-ci](https://github.com/SumukhaK/simple-phone-elderly/actions/workflows/simple-phone-ci.yml/badge.svg?branch=develop)](https://github.com/SumukhaK/simple-phone-elderly/actions/workflows/simple-phone-ci.yml)
[![benchmark](https://github.com/SumukhaK/freebuff-hourly/actions/workflows/benchmark.yml/badge.svg)](https://github.com/SumukhaK/freebuff-hourly/actions/workflows/benchmark.yml)
[![sdk-ci](https://github.com/SumukhaK/freebuff-hourly/actions/workflows/sdk-ci.yml/badge.svg?branch=sdk)](https://github.com/SumukhaK/freebuff-hourly/actions/workflows/sdk-ci.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

## Executive Summary & Key Achievements

- **Simple Phone v1.0.0** (`simple-phone`, application ID
  `dev.sumukh.simplephone`) targets Android 14-17 (API 34-37) and installs on
  API 26+; below API 34 the engine reports `UNSUPPORTED`.
- **Engine benchmark: SCORE 100.00** (`min` across API 34, API 35, API 36,
  API 37) with both hard gates passing (Honesty and Cost).
- **Wakes per day: 43.0-45.3** - about **5x below** the 240/day budget.
- **24 issues implemented and merged** into `develop`; GitHub Actions runs JVM
  tests, detekt, ktlint, Android Lint, APK/AAR builds, and Compose instrumented
  tests on API 34-37.
- **Accessibility by default:** 7:1 contrast tokens, 72dp primary actions,
  64dp secondary buttons, 48dp minimum targets, 200% font-scale support,
  TalkBack labels, live-region status announcements, and English + Kannada
  strings (177 keys each).
- Every benchmark number comes from real Android emulators on GitHub Actions
  with the frozen evaluator v5. No result is hand-typed or estimated.

## What Simple Phone Does

Simple Phone combines a simplified phone shell with the truthful hourly
check-in engine:

- **Home screen:** a status card that shows `PROTECTED`, `DEGRADED`, `UNKNOWN`
  or `UNSUPPORTED` with plain-language reasons and a Fix action, plus six large
  actions: Call Family, Messages, Emergency, SOS, I'm OK, and Apps.
- **Call Family:** up to 5 contacts with at most 1 emergency contact; one-tap
  calling with a dialer fallback when `CALL_PHONE` is denied.
- **Messages:** conversation list, compose screen, local sent history, and SMS
  with an `ACTION_SENDTO` fallback when `SEND_SMS` is denied.
- **Emergency:** confirmation dialog and a configurable emergency number.
- **SOS:** 5-second countdown with a large Cancel button, primary-contact call,
  SMS to other contacts, optional one-shot location, Test SOS mode that never
  contacts real numbers, and process-death resume.
- **Manual check-in:** the "I'm OK" button forces
  `HourlyManager.checkInNow("manual")`, persists a `CheckInRecord`, and shows
  truthful observer delivery status.
- **Apps:** caregiver-approved allowlist (up to 6 apps) discovered through a
  `<queries>` launcher intent; no `QUERY_ALL_PACKAGES`.
- **Caregiver:** PIN gate (4-6 digits, PBKDF2 salted hash, 3 failed attempts
  trigger a 30-second lockout, 2-minute auto-lock), health details, permission
  checklist with Fix actions, contacts, allowed apps, alert settings, Test
  Alert, Test SOS, and Stop check-in confirmation.
- **Caregiver alerts:** local notification and optional SMS for `DEGRADED`,
  `UNKNOWN`, `MISSED_CHECK_IN`, `SOS`, `TEST` and `RECOVERY`, with cooldown and
  persisted `AlertEvent` history.
- **Setup wizard:** nine linear steps (Welcome, Language, Permissions,
  Contacts, Apps, PIN, Check-in, Verify, Done) with validation and a final
  health check.
- **Localization:** English and Kannada, with a JVM parity test that enforces
  identical string keys and no blank values.

## Architecture

```
+---------------------------------------------------------------------+
|                        simple-phone (Android app)                   |
|  Compose UI --> ViewModel (MVI/MVVM) --> UseCases --> Repository    |
|  interfaces (domain) <-- Data implementations (DataStore/JSON/      |
|  Telephony/SMS/Contacts/Location/HourlyManager/Observer)            |
+---------------+-------------------------------+---------------------+
                |                               |
                v                               v
+-------------------------------+   +---------------------------------+
| simple-phone-core (pure JVM)  |   | hourly-sdk (Android library)    |
| ProtectionStateMapper         |   | HourlyManager                   |
| CheckInPolicy                 |   | Engine / AlarmScheduler /       |
| SosStateMachine               |   | WorkScheduler / PlatformProbe / |
| AlertPolicy                   |   | StateStore / ObserverClient /   |
| SetupValidator / PinHasher    |   | HourlyService / Receivers       |
| ContactUseCases / SetupFlow   |   |                                 |
+---------------+---------------+   +---------------+-----------------+
                |                                   |
                +---------------+-------------------+
                                v
                    +-----------------------+
                    | core (pure Kotlin)    |
                    | Strategy / Baselines  |
                    | VersionRules / Model  |
                    +-----------------------+
```

### Modules

| Module | Type | Responsibility |
| --- | --- | --- |
| `core/` | Pure Kotlin/JVM | `Strategy.plan()` and `Strategy.assess()`, `Baselines`, `VersionRules`, `Model` |
| `hourly-sdk/` | Android library | `HourlyManager` facade, `Engine`, `AlarmScheduler`, `WorkScheduler`, `PlatformProbe`, `StateStore`, `ObserverClient`, `HourlyService`, receivers |
| `simple-phone-core/` | Pure Kotlin/JVM | Domain models, `ProtectionStateMapper`, `AlertPolicy`, `SosStateMachine`, `SetupValidator`, `CheckInPolicy`, `PinHasher`, `ContactUseCases`, `SetupFlow`, repository and gateway interfaces |
| `simple-phone/` | Android app | Compose UI, ViewModels, `AppContainer`, DataStore/JSON repositories, platform gateways, `AlertDispatcher`, flat navigation |
| `sample/` | Android app | Minimal host app for the SDK |
| `app/` and `harness/` | Benchmark reference | Original benchmark app and frozen evaluator v5; kept for benchmark reproduction |

Rules:

1. `core/` and `simple-phone-core/` have zero Android framework imports and are
   tested on the JVM.
2. `simple-phone-core/` may import `dev.sumukh.hourly.core` types but not
   `hourly-sdk` or Android types.
3. `hourly-sdk/` wraps `core/` and owns all Android engine plumbing. It does not
   depend on `simple-phone-core/` or `simple-phone/`.
4. `simple-phone/` depends on `simple-phone-core/` and `hourly-sdk/`. UI depends
   on ViewModels and domain interfaces, never directly on Android gateways.
5. Manual dependency injection lives in `AppContainer`; there is no Hilt/KSP.
6. Persistence uses DataStore Preferences for settings, PIN material and setup
   state, and `kotlinx.serialization` JSON for contacts, allowed apps,
   check-ins, alert events, health events, sent messages and SOS sessions
   (ADR-011). Room can be added later behind the same repository interfaces.

## Setup Instructions

### Prerequisites

- JDK 17
- Android SDK platform 37 (`platforms;android-37.0`) and build-tools 36.0.0
- Gradle 9.6.0 (the CI workflow generates the wrapper with
  `gradle wrapper --gradle-version 9.6.0`)

### Build and test locally

Run the lightweight JVM checks locally:

```bash
./gradlew :core:test :simple-phone-core:test :simple-phone:testDebugUnitTest
./gradlew :simple-phone-core:detekt :simple-phone:detekt \
  :simple-phone-core:ktlintCheck :simple-phone:ktlintCheck \
  :simple-phone:lintDebug
./gradlew :simple-phone:assembleDebug :simple-phone:assembleRelease \
  :hourly-sdk:assembleRelease
```

Do not run Android emulators on a laptop. The `simple-phone-ci` workflow runs
`:simple-phone:connectedDebugAndroidTest` on headless API 34, 35, 36 and 37
emulators.

### Install and first-run setup

1. Install `simple-phone/build/outputs/apk/debug/simple-phone-debug.apk` on an
   Android 14-17 device.
2. Launch Simple Phone. The Home screen opens with the status card and six
   actions.
3. Tap **Caregiver**, enter the caregiver PIN, and open **Setup** to run the
   nine-step wizard:
   - Welcome and language (English or Kannada).
   - Permissions: notifications, exact alarms, battery optimization, and
     optional call, SMS, contacts and location permissions.
   - Contacts: add up to 5 contacts and mark one as the emergency contact.
   - Apps: choose up to 6 launchable apps for the allowlist.
   - PIN: choose a 4-6 digit caregiver PIN.
   - Check-in: set the emergency number and optional observer URL.
   - Verify: review engine health, acknowledge a `DEGRADED` state if needed,
     and optionally request default-home role.
   - Done: return to Home.
4. In **Caregiver > Alerts**, configure the observer URL, optional caregiver
   SMS number and cooldown, then send a **Test alert** to verify delivery.
5. Keep the app installed and check the status card regularly. Android and OEM
   battery policies can stop background work; the status card and the optional
   outside observer are the truthful way to detect that.

### Permissions

The app manifest declares `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`,
`RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`,
`FOREGROUND_SERVICE_DATA_SYNC`, `INTERNET`, `ACCESS_NETWORK_STATE`,
`CALL_PHONE`, `SEND_SMS`, `READ_CONTACTS`, `ACCESS_FINE_LOCATION` and
`ACCESS_COARSE_LOCATION`. Optional permissions degrade gracefully with dialer,
SMS-intent and "location unavailable" fallbacks.

## Accessibility Overview

- **Contrast:** every text/background token pair is checked by
  `ThemeContrastTest` against WCAG 2.2 AAA (>= 7:1).
- **Touch targets:** primary home actions are 72dp tall, secondary buttons are
  64dp, and the minimum target is 48dp. Compose tests assert the 64dp and 72dp
  targets on caregiver, alerts, setup and SOS controls.
- **Font scaling:** layouts are tested at 200% font scale on Home, Caregiver,
  Setup and SOS screens.
- **TalkBack:** interactive controls have content descriptions and roles;
  status is never color-only. `StatusCard` and the SOS countdown expose polite
  live regions so state changes are announced.
- **Navigation:** one flat single-activity navigation model; Back from any
  secondary screen returns to Home or the caregiver parent, and Back from Home
  never exits to a confusing stack.
- **Confirmations:** emergency calls, SOS, stop check-in, contact removal and
  other destructive actions require explicit confirmation.
- **Localization:** English and Kannada resources have identical keys, enforced
  by `StringResourceParityTest`; `lintDebug` reports zero `MissingTranslation`
  warnings.

## Benchmark Results

Evaluator v5, frozen. Weights: Continuity 30, Recovery 25, Detection 25,
Honesty 10, Cost 10. Honesty and Cost are hard gates. A failed gate gives score
0 for that API. `SCORE = min(API 34, API 35, API 36, API 37)`.

| Run | Change | SCORE | API 34 | API 35 | API 36 | API 37 | Gates |
|---|---|---|---|---|---|---|---|
| B0 | Foreground service (START_STICKY) + boot receiver | 85.00 | 100.00 | 87.50 | 93.75 | 85.00 | PASS |
| B1 | B0 + WorkManager check | 93.75 | 100.00 | 100.00 | 93.75 | 94.44 | PASS |
| B2 | 11-layer approach (FGS + alarm + WorkManager + push stub) | 96.88 | 99.06 | 99.25 | 99.10 | 96.88 | PASS |
| E1 | Alarm chain as the single wake source; FGS holds process | 94.22 | 94.22 | 100.00 | 100.00 | 96.53 | PASS |
| E2 | Check in at once when reported health changes | 93.75 | 100.00 | 93.75 | 100.00 | 100.00 | PASS |
| E3 | Add chained WorkManager fallback at the duty interval | 95.91 | 100.00 | 100.00 | 95.91 | 97.51 | PASS |
| E4 | E2 + E3 combined | 99.99 | 100.00 | 100.00 | 100.00 | 99.99 | PASS |
| **E5** | **WorkManager fallback at 65 s (duty interval + 5 s)** | **100.00** | **100.00** | **100.00** | **100.00** | **100.00** | **PASS** |

### Why each wave improved reliability

1. **E1 - one real wake source.** B0/B1 depended on a foreground service; when
   the platform stops it, no wake happens. E1 makes the alarm chain the single
   wake source and keeps the foreground service only to hold the process (no
   second check-in loop).
2. **E2 - immediate check-in on health change.** The app already told the truth,
   but the duty gate held the check-in back. Checking in at once when the
   reported health changes shows recovery at the real wake time.
3. **E3 - WorkManager fallback.** A chained one-time WorkManager job at the
   duty interval gives a second wake source when the alarm chain is gone.
4. **E4 - E2 + E3.** The fallback wake now checks in immediately, because the
   health change triggers it.
5. **E5 - stagger the fallback by 5 s.** Setting the WorkManager interval to
   `duty.intervalMs + 5_000` (65 s) separates the fallback from the alarm edge.
   Wakes/day fall to 43.0-45.3 and SCORE reaches **100.00**.

### Scoring contract

```
sub_score = weighted average of sub-scores (0..100)
score(api) = 0 if Honesty or Cost gate fails, else sub_score
SCORE = min(score(34), score(35), score(36), score(37))
cost_score = clamp(100 * (240 - wakes_per_day) / (240 - 48), 0, 100)
wakes_per_day = wake_reports * 24 / session_minutes
```

Recovery gives full marks at <= 75 s and zero at >= 120 s. Detection limit is
180 s. Cost fails above 240 wakes/day. Honesty fails if the app claims
`PROTECTED` during a loss window.

## CI and Verification

- **`simple-phone-ci.yml`** runs on pushes to `develop` and PRs to
  `develop`/`main`:
  - `jvm`: `:core:test`, `:simple-phone-core:test`, `:simple-phone:testDebugUnitTest`,
    detekt, ktlintCheck and `:simple-phone:lintDebug`.
  - `build`: `:hourly-sdk:assembleRelease`, `:simple-phone:assembleDebug`,
    `:simple-phone:assembleRelease`; uploads the debug APK.
  - `instrumented`: API 34, 35, 36 (`google_apis;x86_64`) and API 37
    (`aosp_atd;x86_64`) emulators running
    `:simple-phone:connectedDebugAndroidTest`; uploads test reports.
- **`benchmark.yml`** manually dispatches the full engine benchmark on API
  34-37 and aggregates `summary.txt` and `results-row.tsv`.
- **`sdk-ci.yml`** builds the standalone SDK AAR on the `sdk` branch.

## Release Notes - v1.0.0 (2026-12-28)

### Highlights

- First complete Simple Phone release: senior home screen, call family,
  messages, emergency, SOS, manual check-in, apps allowlist, caregiver PIN gate,
  caregiver alerts, setup wizard, accessibility pass and English/Kannada
  localization.
- Built on the Hourly Check-in engine that keeps SCORE 100.00 on API 34-37 with
  Honesty and Cost gates passing.
- Added additive SDK APIs: `HourlyManager.checkInNow()`,
  `HourlyManager.addHealthListener()`, `HourlyManager.removeHealthListener()`,
  `HourlyManager.wasForceStopped()`, and conservative `BucketMapping`
  (`EXEMPTED` maps to `RESTRICTED`).

### Issues and PRs

| Issue | PR | Summary |
| --- | --- | --- |
| #1 | #26 | `simple-phone-core` module and pure domain models |
| #2 | #27 | `ProtectionStateMapper` and plain-language reason copy |
| #3 | #28 | `AlertPolicy` with transition, debounce and cooldown |
| #4 | #30 | `SosStateMachine` |
| #5 | #29 | `SetupValidator`, `CheckInPolicy` and `Pbkdf2PinHasher` |
| #6 | #31 | `HourlyManager.checkInNow()` and pure `CheckInPolicy` |
| #7 | #32 | `HourlyManager` health listener API |
| #8 | #34 | `wasForceStopped()` probe and conservative bucket mapping |
| #9 | #33, #35 | App scaffold, Compose theme, flat navigation, Espresso API 37 fix |
| #10 | #36 | DataStore settings, JSON local stores and repositories |
| #11 | #37 | `HourlyManagerAdapter` and platform gateways |
| #12 | #38 | Home status card, six actions and Health details |
| #13 | #39 | Call Family screen and contact use cases |
| #14 | #40 | Messages and Compose message screens with local sent history |
| #15 | #41 | Emergency confirmation screen with configurable number |
| #16 | #42 | SOS countdown, result, Test SOS and process-death resume |
| #17 | #43 | Manual "I'm OK" check-in with truthful delivery status |
| #18 | #44 | Caregiver-approved Apps grid and allowlist editor |
| #19 | #45 | Caregiver PIN gate, caregiver home and permission checklist |
| #20 | #46 | Linear setup wizard with validation and final health check |
| #21 | #47 | Caregiver alert dispatcher, alerts settings and test alert |
| #22 | #48 | Accessibility, font-scale, touch-target and localization parity checks |
| #23 | #25 | `simple-phone-ci.yml` workflow |
| #24 | release PR | README, API docs, final status and release PR to `main` |

### Known limitations and next steps

- Real-device validation on non-Pixel OEMs (for example Samsung One UI and
  Xiaomi HyperOS) is still required before making OEM battery claims.
- The usability test with 3 caregivers and 3 elderly participants described in
  `docs/UI_UX_DESIGN.md` section 13 has not been run yet.
- The outside HTTP observer is optional and must be supplied by the caregiver;
  no reference observer server ships in this repository.
- Google Play policy review for `SCHEDULE_EXACT_ALARM` and
  `FOREGROUND_SERVICE_DATA_SYNC` is still pending.
- The app is a soft lock, not a kiosk; it cannot block the notification shade
  or Settings without device-owner mode.

## Hourly Check-in Engine Reference

The original research and benchmark details remain in this repository:

- **`core/`** - pure Kotlin/JVM strategy (`Strategy`, `Baselines`,
  `VersionRules`, `Model`).
- **`hourly-sdk/`** - Android library (`com.android.library`, namespace
  `dev.sumukh.hourly`). Public facade: `HourlyManager` (`start`, `stop`,
  `wakeNow`, `checkInNow`, `addHealthListener`, `removeHealthListener`,
  `wasForceStopped`, `health`, `reasons`, `isForegroundServiceRunning`,
  `lastCheckinAt`, `installId`, `setObserverBaseUrl`).
- **`sample/`** - minimal host app for the SDK.
- **`app/` and `harness/`** - benchmark reference app and frozen evaluator v5.
  `app/` is kept for benchmark reproduction and is not included in the
  `develop` Gradle build because AGP 9 rejects two modules with the same
  namespace.

```kotlin
import dev.sumukh.hourly.HourlyManager

val manager = HourlyManager.get(context)
manager.setObserverBaseUrl("http://127.0.0.1:8787")
manager.start()
val health = manager.health() // PROTECTED, DEGRADED, UNKNOWN or UNSUPPORTED
manager.checkInNow("manual")
manager.stop()
```

Full class and method reference: [API_DOCS.md](API_DOCS.md).

## Documentation

- [docs/PRD.md](docs/PRD.md) - personas, journeys, MVP scope, requirements and
  release criteria.
- [docs/SYSTEM_DESIGN.md](docs/SYSTEM_DESIGN.md) - architecture, data model,
  orchestration, guardrails and acceptance gates.
- [docs/UI_UX_DESIGN.md](docs/UI_UX_DESIGN.md) - screens, tokens, accessibility
  and usability test plan.
- [docs/ISSUES.md](docs/ISSUES.md) - issue plan and final status.
- [API_DOCS.md](API_DOCS.md) - SDK and Simple Phone module reference.

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
