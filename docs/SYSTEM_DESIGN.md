# System Design

## Simple Phone for Elderly Parents

| Field | Value |
| --- | --- |
| Document | `docs/SYSTEM_DESIGN.md` |
| Version | 1.0 (Phase 1) |
| Date | 2026-12-28 |
| Status | Released (v1.0.0) |
| Related documents | `docs/PRD.md`, `docs/UI_UX_DESIGN.md`, `docs/ISSUES.md`, `README.md`, `API_DOCS.md` |
| Base engine | Hourly Check-in SDK (`core/`, `hourly-sdk/`) |
| Target platforms | Android 14-17 (API 34-37); installs on API 26+; `UNSUPPORTED` below API 34 |

---

## 1. Requirements and problem scoping

### 1.1 Problem statement

Two failures meet in the same phone:

1. **The phone is too easy to break by accident.** An elderly parent taps an ad, installs apps, changes settings, or gets lost in a navigation stack. Existing senior launchers solve parts of this, but some charge after setup, require extra paid apps for calls and messages, or have gone stale (`app-ideas.md`; BIG Launcher pricing page; BaldPhone repository).
2. **The safety check-in fails silently.** Android 14-17 ration background work, and OEM battery policies add more limits. A check-in app can stop without a crash, leaving the family believing the parent is protected when they are not. The problem statement in this repository records a developer who built an 11-layer recovery stack and still gave up in August 2026 because he could not promise "always" on every phone.

The existing Hourly Check-in engine solves the measured wake-up and honesty half of problem 2: it scored **100.00** on the frozen evaluator v5 across API 34-37, with Honesty and Cost gates passing and 43.0-45.3 wakes/day against a 240/day budget. It has no UI. The existing `app/` module is a benchmark reference app, not a senior phone.

### 1.2 Scope

**In scope (MVP):**

- A default-home launcher with a flat, large-target home screen and no app drawer.
- Calls, simple SMS, emergency call, SOS, manual check-in, and a caregiver-approved app list.
- Integration with the existing `HourlyManager` SDK: start/stop, health, reasons, last check-in, FGS state, manual wake/check-in.
- Truthful health presentation for `PROTECTED`, `DEGRADED`, `UNKNOWN`, `UNSUPPORTED`.
- Caregiver setup wizard, PIN-protected caregiver screen, local caregiver alerts, optional HTTP observer.
- Accessibility (WCAG AAA contrast, 48dp/64dp targets, TalkBack, 200% font scale), English + Kannada, offline-first.
- CI on GitHub Actions: JVM tests, Compose UI tests, detekt/ktlint/Lint, headless emulator instrumentation on API 34-37, and the existing engine benchmark.

**Out of scope (MVP):**

- Cloud accounts, sync, remote management, multi-parent profiles, hosted backend.
- Hard kiosk / device-owner mode / MDM / root / Shizuku / hidden APIs (forbidden by the problem statement's rules).
- Medication reminders, fall detection, medical advice, continuous location tracking.
- Ads, in-app purchases, subscriptions, analytics SDKs.
- Full WhatsApp/Telegram clients, iOS/tablet/Wear OS/TV.

### 1.3 Constraints

| Constraint | Source | Design consequence |
| --- | --- | --- |
| No root, Shizuku, hidden APIs, device-owner mode or adb setup on the user's phone | `auto-wakeup-problem-statement.md` rule 1 | Soft lock only; no hard kiosk; no `DevicePolicyManager`; no `AccessibilityService` for locking |
| No disguise (fake wake-lock names, silent audio, fake calls, fake VPN, fake media sessions) | Rule 2 | No silent audio keep-alive; no fake foreground services |
| Every permission and FGS type must match what the app really does | Rule 3 | `dataSync` FGS only for the check-in duty; `FOREGROUND_SERVICE_DATA_SYNC` declared; no `USE_EXACT_ALARM` |
| Never claim protected when it is not; unknown is "unknown" | Rule 4 | `PROTECTED` only when `Strategy.assess` returns `PROTECTED` with empty reasons |
| Never count waking from a force stop as a success | Rule 5 | Force stop is `UNKNOWN`/outside detection; no recovery claim |
| Little or no backend; anything outside the phone must be small and replaceable | Rule 6 | Optional HTTP observer; no hosted backend in MVP |
| No personal data leaves the phone beyond "this install last checked in at this time" | Rule 7 | Observer receives install ID, source, state, reasons, timestamps only |
| One app build for all four versions, targeting API 37 | Rule 8 | `compileSdk = 37`, `targetSdk = 37`, `minSdk = 26` |
| Never describe a result as "always works" | Rule 9 | Measured rates and honest limitations in UI and docs |
| Version checks must cite a documented difference; unknown is not a guess | Rule 10 | `VersionRules` and `PlatformProbe` use documented APIs only |
| Android 14-17 target | Problem statement | `UNSUPPORTED` below API 34; `DEGRADED` on untested API 38+ |
| No local heavy hardware dependency | PRD NFR-09 | No ML/LLM/continuous sensors; platform APIs only; no Play Services dependency |

### 1.4 Prior-art audit summary

The full audit is in `docs/PRD.md` section 3. The key findings:

| Product | What works | What fails or is incomplete |
| --- | --- | --- |
| BIG Launcher | Large buttons, simplified navigation, hide apps, lock settings, SOS with countdown and location SMS, BIG Phone/SMS | Paid-app split; launcher only; no truthful background-protection monitor |
| BaldPhone | Open source, no ads, large simple interface | Slow maintenance relative to Android releases; no hourly check-in engine or outside observer |
| Oscar Senior | Caregiver-managed platform, remote care, video/messaging, reminders | Account/platform dependency; not an offline, no-account, truthful wake engine |
| Snug Safety | Clear daily dead-man switch, escalation, false-alarm reset | Separate app; depends on user opening it; daily cadence; does not simplify the phone |
| Senior Launcher / Elder Launcher | Simple launchers are wanted | Surprise paywalls/ads; stale code; missing call/message alerts and app-list lock |

### 1.5 How the combination solves the failures

1. **Accidental-change failure:** flat home screen, hidden app drawer, PIN-gated caregiver settings, confirmation modals, no hidden gestures. The product is honest that this is a soft lock; a hard kiosk needs device-owner mode, which is out of scope.
2. **Silent-failure failure:** the measured E5 engine runs the hourly duty with an alarm chain, WorkManager fallback, dataSync FGS when allowed, boot receiver, and outside observer. It reports `DEGRADED`/`UNKNOWN` instead of a false `PROTECTED`.
3. **Understanding failure:** the parent sees a large, plain-language status card with one-tap fix actions; the caregiver sees exact reasons, last check-in, and next expected time.
4. **Detection failure:** when the app cannot run (force stop, OEM kill, power off), the outside observer detects silence after the detection window. The product states clearly that force-stop recovery is impossible and detection is the only path.

---

## 2. Functional and non-functional requirements

### 2.1 Functional requirements (summary)

The full FR table is in `docs/PRD.md` section 7. The architecture must support:

| Area | Requirements |
| --- | --- |
| Launcher | Default home role (`RoleManager.ROLE_HOME`), flat home screen, hidden app drawer, allowlisted apps only |
| Calls / SMS | Favourite contacts (up to 5), one-tap call with dialer fallback, simple SMS compose with default-app/`SmsManager` fallback, no `READ_SMS` |
| Emergency / SOS | Configurable emergency number with confirmation; SOS 5-second countdown with large Cancel; call primary contact; SMS to emergency contacts; optional one-shot location; Test SOS |
| Check-in | Manual "I'm OK" (local record + observer check-in); start/stop hourly check-in; health, reasons, last check-in, next expected, FGS state |
| Caregiver | Setup wizard; PIN-protected caregiver screen; auto-lock; permission checklist with fix actions; contacts/allowlist/observer/alert settings; test alert; test SOS |
| Alerts | Local notification and optional SMS on `DEGRADED`/`UNKNOWN` or missed check-in; debounce/cooldown; optional HTTP observer |
| Accessibility | WCAG AAA contrast, 48dp/64dp targets, TalkBack labels, 200% font scale, haptics/audio, reduced motion, no color-only status |
| Localization | English + Kannada in MVP; all strings in resources; RTL-ready |
| Offline | Calls, SMS, contacts, SOS, manual check-in, local health display work without network; observer failures are truthful |
| Platform | API 34-37 supported; API 26-33 phone-only with `UNSUPPORTED`; API 38+ `DEGRADED` |

### 2.2 Non-functional requirements

| ID | Requirement | Target | Design mechanism |
| --- | --- | --- | --- |
| NFR-01 | Accessibility: contrast | WCAG 2.2 AAA: >= 7:1 normal text, >= 4.5:1 large text | Color tokens audited; status uses icon + text + color; high-contrast theme |
| NFR-02 | Accessibility: touch targets | >= 48x48 dp everywhere; >= 64x64 dp primary home actions; >= 8 dp spacing | Compose `minimumInteractiveComponentSize`, explicit `Modifier.sizeIn`, layout grid |
| NFR-03 | Accessibility: screen reader | Every interactive control has label, role, state; status not color-only | Compose `semantics`, `contentDescription`, `stateDescription`, `liveRegion` |
| NFR-04 | Accessibility: font scaling | Usable at 200% font scale without clipping primary actions | `sp` typography, `FlowRow`/scroll, `maxLines` avoided on primary actions |
| NFR-05 | Battery budget | <= 240 wakes/day hard gate; target 43-46 | Reuse E5 engine unchanged; no extra polling; no duplicate WorkManager jobs; no continuous location |
| NFR-06 | Honesty | Zero false `PROTECTED` | `ProtectionState` mapping is a pure function tested against `Strategy.assess`; UI never overrides engine truth |
| NFR-07 | Offline resilience | Core phone/check-in works offline; observer failures are silent and truthful | Local Room/DataStore; `ObserverClient` returns boolean; UI shows "saved on phone" vs "sent" |
| NFR-08 | Latency | Home ready < 1 s; manual check-in confirmation < 1 s; SOS countdown starts immediately | Lightweight Compose home; no blocking I/O on main; preloaded contacts; local-first writes |
| NFR-09 | Zero local heavy hardware dependency | No ML/LLM/continuous sensors/Play Services | Platform APIs only (`LocationManager`, `Telephony`, `SmsManager`, `ContactsContract`); AOSP API 37 test |
| NFR-10 | Privacy | No personal data leaves phone; observer gets install ID/source/state/reasons/timestamps only | Domain boundary; `ObserverClient` payload audit; no analytics SDK; `allowBackup=false` |
| NFR-11 | Security | PIN salted hash; auto-lock; minimal exported components; cleartext only localhost/debug | PBKDF2WithHmacSHA256; DataStore; network security config; manifest audit |
| NFR-12 | Reliability | No crash on process death, boot, permission revoke, Doze, restricted bucket, FGS timeout, observer outage | Defensive SDK wrappers; persisted state; fault-injection tests; emulator matrix |
| NFR-13 | Maintainability | Pure Kotlin domain; dependency rule; detekt/ktlint/Lint clean | Module DAG; no Android imports in `core`/`simple-phone-core`; CI static analysis |
| NFR-14 | Testability | Fast JVM tests for domain; Compose tests for UI; engine contract tests unchanged | Fakes for gateways; `kotlinx-coroutines-test`; Compose UI test; emulator instrumentation |
| NFR-15 | Play policy compliance | No `QUERY_ALL_PACKAGES`, no `USE_EXACT_ALARM`, no `READ_SMS`, no silent battery-exemption request | `<queries>` launcher intent; `SCHEDULE_EXACT_ALARM`; settings-intent guidance; manifest audit |
| NFR-16 | Build reproducibility | JDK 17, Gradle 9.6.0, AGP 9.5.3, Kotlin 2.4.21, compileSdk/targetSdk 37 | Version catalog; CI setup; wrapper generation |
| NFR-17 | Localization readiness | All strings in resources; RTL-safe | `strings.xml` per locale; lint `MissingTranslation`; pseudo-locale test |
| NFR-18 | Documentation | PRD, system design, UI/UX, issues, README, API docs updated | Release checklist |

### 2.3 Acceptance gates

1. `:core:test` and `:simple-phone-core:test` pass.
2. `detekt`, `ktlintCheck`, `lintDebug` pass with no new violations.
3. Compose UI tests pass on API 34-37 emulators.
4. Engine benchmark remains 100.00 on all four APIs with Honesty and Cost gates passing.
5. Accessibility checklist passes (contrast, targets, TalkBack, 200% font).
6. No P0/P1 defects open.

---

## 3. High-level architecture

### 3.1 Module boundaries

The repository keeps the existing benchmark and SDK work intact and adds two modules for the elderly phone:

| Module | Type | Package | Role | Depends on |
| --- | --- | --- | --- | --- |
| `core/` | Kotlin/JVM library | `dev.sumukh.hourly.core` | Existing pure decision engine (`Strategy`, `Baselines`, `VersionRules`, `Model`). No Android imports. | none |
| `hourly-sdk/` | Android library (`com.android.library`) | `dev.sumukh.hourly` | Existing Android integration (`HourlyManager`, `Engine`, `AlarmScheduler`, `WorkScheduler`, `PlatformProbe`, `StateStore`, `ObserverClient`, `HourlyService`, receivers). | `:core` |
| `simple-phone-core/` | Kotlin/JVM library | `dev.sumukh.simplephone.core` | New pure domain: protection-state mapping, check-in policy, SOS state machine, alert policy, contact/allowlist validation, PIN hashing contract, setup state. No Android imports. | `:core` |
| `simple-phone/` | Android application (`com.android.application`) | `dev.sumukh.simplephone` | New Compose UI, ViewModels, use cases, Room/DataStore, platform gateways (Telephony/SMS/Contacts/Location), `HourlyManager` adapter, caregiver alerts. | `:simple-phone-core`, `:hourly-sdk` |
| `sample/` | Android application | `dev.sumukh.hourly.sample` | Existing minimal SDK sample. Kept intact. | `:hourly-sdk` |
| `app/` | Android application | `dev.sumukh.hourly` | Existing benchmark reference app from `main`. Kept intact for the benchmark; not included in the `develop` Gradle build because AGP 9 rejects duplicate namespaces (`app` and `hourly-sdk` both use `dev.sumukh.hourly`). | `:core` |

**Why not put the new app in `app/`?** `app/` is the benchmark reference app with `applicationId = "dev.sumukh.hourly"` and is used by `.github/workflows/benchmark.yml`. Replacing it would break the benchmark and violate "preserve existing benchmark/SDK work intact". A new `simple-phone/` module with a unique namespace avoids the AGP 9 duplicate-namespace failure and keeps the benchmark reproducible on `main`.

**Why not consume the SDK as a prebuilt `.aar`?** The repository already has `hourly-sdk/` as a Gradle module. Depending on `project(":hourly-sdk")` gives compile-time type safety, shared tests, and atomic changes. The release `.aar` remains available for external hosts.

### 3.2 Dependency rule

```
┌─────────────────────────────────────────────────────────────────────┐
│                        simple-phone (Android app)                   │
│  Compose UI ──> ViewModel (MVI/MVVM) ──> UseCases ──> Repository    │
│  interfaces (domain) <── Data implementations (Room/DataStore/      │
│  Telephony/SMS/Contacts/Location/HourlyManager/Observer)            │
└───────────────┬───────────────────────────────┬─────────────────────┘
                │                               │
                ▼                               ▼
┌───────────────────────────────┐   ┌─────────────────────────────────┐
│ simple-phone-core (pure JVM)  │   │ hourly-sdk (Android library)    │
│ ProtectionStateMapper         │   │ HourlyManager                   │
│ CheckInPolicy                 │   │ Engine / AlarmScheduler /       │
│ SosStateMachine               │   │ WorkScheduler / PlatformProbe / │
│ AlertPolicy                   │   │ StateStore / ObserverClient /   │
│ SetupValidator / PinHasher    │   │ HourlyService / Receivers       │
└───────────────┬───────────────┘   └───────────────┬─────────────────┘
                │                                   │
                └───────────────┬───────────────────┘
                                ▼
                    ┌───────────────────────┐
                    │ core (pure Kotlin)    │
                    │ Strategy / Baselines  │
                    │ VersionRules / Model  │
                    └───────────────────────┘
```

Rules:

1. `core/` and `simple-phone-core/` have **zero Android framework imports**. They are tested on the JVM.
2. `simple-phone-core/` may import `dev.sumukh.hourly.core` types (`Health`, `Duty`, `PlatformState`) but not `hourly-sdk` or Android types.
3. `hourly-sdk/` wraps `core/` and owns all Android engine plumbing. It does not depend on `simple-phone-core/` or `simple-phone/`.
4. `simple-phone/` depends on `simple-phone-core/` and `hourly-sdk/`. UI depends on ViewModels and domain interfaces, never directly on Android framework gateways.
5. No cycles. `simple-phone-core` never imports `simple-phone`; `core` never imports `hourly-sdk`.

### 3.3 MVVM + MVI + Clean Architecture in `simple-phone/`

```
┌──────────────────────────────────────────────────────────────────────┐
│ UI (Jetpack Compose)                                                 │
│  HomeScreen, ContactsScreen, MessagesScreen, EmergencyScreen,        │
│  SosScreen, CheckInScreen, AppsScreen, CaregiverScreen, SetupScreen  │
│  - renders immutable UiState                                         │
│  - sends user intents (sealed interface) to ViewModel                │
└───────────────────────────────┬──────────────────────────────────────┘
                                │ StateFlow<UiState> / onIntent(Intent)
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│ ViewModel (androidx.lifecycle.ViewModel)                             │
│  HomeViewModel, SosViewModel, CaregiverViewModel, SetupViewModel     │
│  - holds StateFlow<UiState>                                          │
│  - maps intents to use cases                                         │
│  - survives configuration changes; no Android Context in domain      │
└───────────────────────────────┬──────────────────────────────────────┘
                                │ suspend / Flow
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│ Use cases (simple-phone-core + app orchestration)                    │
│  ObserveProtectionUseCase, ManualCheckInUseCase, StartCheckInUseCase │
│  StopCheckInUseCase, TriggerSosUseCase, CancelSosUseCase,            │
│  EvaluateAlertUseCase, ValidateSetupUseCase, VerifyPinUseCase        │
└───────────────────────────────┬──────────────────────────────────────┘
                                │ interfaces
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│ Repository interfaces (domain)                                       │
│  ContactRepository, AllowedAppRepository, CheckInRepository,         │
│  ProtectionRepository, SettingsRepository, AlertRepository,          │
│  SosRepository, CallGateway, SmsGateway, LocationGateway,            │
│  Clock, ObserverGateway                                              │
└───────────────────────────────┬──────────────────────────────────────┘
                                │ implementations
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│ Data / platform layer (app)                                          │
│  Room (contacts, allowed apps, check-ins, alert/health events)       │
│  DataStore (settings, PIN hash, observer URL, setup state)           │
│  HourlyManagerAdapter (wraps hourly-sdk)                             │
│  TelephonyGateway, SmsGateway, ContactsGateway, LocationGateway      │
│  NotificationAlertSender, SmsAlertSender, HttpObserverGateway        │
└──────────────────────────────────────────────────────────────────────┘
```

**Why MVVM + MVI?** Compose is state-driven. A single immutable `UiState` per screen plus a sealed `Intent` makes the UI deterministic and testable. ViewModels own coroutine scopes and expose `StateFlow`; use cases are pure/suspend functions; repositories are interfaces so JVM tests use fakes.

**Why not a full MVI framework?** The app has a small number of screens and a flat navigation model. A lightweight sealed `Intent` + `StateFlow` avoids a framework dependency and keeps the code readable for a small team.

### 3.4 Navigation model

The launcher is intentionally flat:

```
Home
 ├── Call Family ──> Contact list ──> Call (dialer/telephony)
 ├── Messages ─────> Conversation list ──> Compose
 ├── Emergency ────> Confirmation ──> Call
 ├── SOS ──────────> Countdown (5 s) ──> Calling / SMS sent / Cancelled
 ├── I'm OK ───────> Confirmation
 ├── Apps ─────────> Allowlisted app grid ──> Launch app
 └── Caregiver ────> PIN gate ──> Caregiver home
                                    ├── Health details
                                    ├── Permissions
                                    ├── Contacts
                                    ├── Allowed apps
                                    ├── Alerts / observer
                                    ├── Test alert / Test SOS
                                    └── Stop check-in (confirm)
```

- Back from any secondary screen returns to Home.
- Back from Home does nothing (or shows a brief "Press home" toast); it never exits to a confusing stack.
- No hidden gestures (no long-press-only actions, no swipe-only actions).
- The caregiver entry is a visible button; it opens a PIN gate.
- Setup is a linear wizard with explicit Back/Next and a final health check.

### 3.5 SDK integration and additive extensions

The app uses the existing public façade:

```kotlin
val manager = HourlyManager.get(context)
manager.setObserverBaseUrl(observerUrl)
manager.start()
val health = manager.health()          // PROTECTED, DEGRADED, UNKNOWN, UNSUPPORTED
val reasons = manager.reasons()        // empty when PROTECTED
val last = manager.lastCheckinAt()     // epoch ms, 0 = never
val fgs = manager.isForegroundServiceRunning()
manager.wakeNow("manual")
manager.stop()
```

The existing SDK is sufficient for the MVP's start/stop/health display. Three additive extensions are proposed as separate issues (they must not break the existing API or the benchmark):

1. **`HourlyManager.checkInNow(source: String = "manual"): Boolean`** — force a check-in regardless of the duty gate, for the manual "I'm OK" button. The current `wakeNow()` checks in only when `now - last >= interval - tolerance` or the health changed (`Engine.kt`). A manual check-in should always send.
2. **`HourlyManager.observe(): Flow<ProtectionSnapshot>` or a listener** — push health/check-in changes to the app instead of polling. The app can poll on resume in MVP, but a listener avoids stale UI and duplicate work.
3. **Force-stop and bucket honesty probes** —
   - On API 35+, check `ApplicationStartInfo.wasForceStopped()` at process start and expose it so the app can show "The phone was force-stopped; protection was lost until now" instead of silently claiming recovery. The current `PlatformProbe` sets `forceStopped = false` because it cannot observe force stop while not running.
   - Verify `STANDBY_BUCKET_EXEMPTED` (5) mapping. The current `PlatformProbe` maps `bucketValue <= 10` to `ACTIVE`, so `EXEMPTED` (5) becomes `ACTIVE`. The sibling Autoresearch Wave 4 evidence says `EXEMPTED` should be treated as `RESTRICTED` on API 37. Add a contract test and fix if confirmed.

All three are additive: existing `HourlyManager` methods and `Strategy` behaviour stay unchanged, and the E5 benchmark must remain 100.00.

### 3.6 Threading and lifecycle

- **UI:** Compose on the main thread; no disk/network/telephony on main.
- **ViewModels:** `viewModelScope`; use cases run on `Dispatchers.Default`/`IO` via injected dispatchers.
- **Engine:** `Engine.wake` is `@Synchronized` and runs on background threads from `AlarmReceiver`, `BootReceiver`, `CheckinWorker`, `HourlyService`, or `HourlyManager.wakeNow`. The app must not call it on the main thread.
- **Persistence:** Room/DataStore operations are suspend/Flow; writes are transactional where needed.
- **Process death:** the launcher activity restores from Room/DataStore; the SDK restores from `StateStore`; alarms and WorkManager are re-armed by the SDK's `BootReceiver`/`AlarmScheduler`.
- **Configuration changes:** ViewModels survive; Compose state is derived from `StateFlow`; no Activity-held mutable state.

---

## 4. Data and knowledge

### 4.1 Domain models (`simple-phone-core`)

All models are immutable Kotlin data classes/sealed interfaces with no Android imports.

```kotlin
// Protection
enum class ProtectionState { PROTECTED, DEGRADED, UNKNOWN, UNSUPPORTED }

data class ProtectionSnapshot(
    val state: ProtectionState,
    val reasons: List<String>,          // raw engine reasons
    val lastCheckInAt: Long?,           // epoch ms, null = never
    val nextExpectedAt: Long?,          // epoch ms, null = unknown
    val foregroundServiceRunning: Boolean,
    val observedAt: Long,
)

// Contacts
data class Contact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val photoUri: String? = null,
    val isEmergency: Boolean = false,
    val priority: Int = 0,              // 0 = primary emergency contact
)

// Allowed apps
data class AllowedApp(
    val packageName: String,
    val label: String,
    val order: Int,
)

// Settings
data class CaregiverSettings(
    val languageTag: String = "en",
    val fontScale: Float = 1.0f,
    val emergencyNumber: String = "112",
    val observerUrl: String? = null,
    val caregiverAlertSmsEnabled: Boolean = false,
    val caregiverPhoneNumber: String? = null,
    val alertCooldownMinutes: Int = 60,
    val setupCompleted: Boolean = false,
)

// Check-in
data class CheckInRecord(
    val id: Long = 0,
    val at: Long,
    val source: CheckInSource,          // MANUAL, ENGINE, BOOT, ALARM, WORK, FGS
    val deliveredToObserver: Boolean,
)

enum class CheckInSource { MANUAL, ENGINE, BOOT, ALARM, WORK, FGS }

// SOS
sealed interface SosState {
    data object Idle : SosState
    data class Countdown(val secondsRemaining: Int) : SosState
    data class Calling(val contact: Contact) : SosState
    data class SmsSent(val contacts: List<Contact>, val locationIncluded: Boolean) : SosState
    data class Completed(val callAttempted: Boolean, val smsAttempted: Boolean) : SosState
    data object Cancelled : SosState
    data class Failed(val reason: String) : SosState
}

// Alerts
enum class AlertKind { DEGRADED, UNKNOWN, MISSED_CHECK_IN, SOS, TEST }

data class AlertEvent(
    val id: Long = 0,
    val at: Long,
    val kind: AlertKind,
    val state: ProtectionState?,
    val reasons: List<String>,
    val delivered: Boolean,
)

data class AlertDecision(
    val shouldNotify: Boolean,
    val kind: AlertKind?,
    val reason: String,
)

// Setup
enum class SetupStep { WELCOME, LANGUAGE, PERMISSIONS, CONTACTS, APPS, PIN, CHECK_IN, VERIFY, DONE }

data class SetupState(
    val step: SetupStep = SetupStep.WELCOME,
    val completedSteps: Set<SetupStep> = emptySet(),
)
```

### 4.2 Persistence

| Store | Technology | Data | Notes |
| --- | --- | --- | --- |
| `simple_phone.db` | Room | `contacts`, `allowed_apps`, `check_ins`, `alert_events`, `health_events` | Local only; no cloud sync; migrations tested |
| `simple_phone_settings` | DataStore Preferences | language, font scale, emergency number, observer URL, alert preferences, setup state, PIN salt + hash | PIN never stored in plaintext; observer URL validated |
| `hourly` SharedPreferences | Existing SDK `StateStore` | install ID, last check-in, last status, fingerprint, alarm mode, work scheduled, FGS usage, last interaction | Owned by `hourly-sdk`; no personal data; app does not write directly |
| `filesDir` | Optional JSON export | User-initiated backup of contacts/settings (post-MVP) | Excludes PIN and secrets; SAF file picker |

**Data ownership:** the SDK owns engine state; the app owns user data. The app reads engine state through `HourlyManager`/`ProtectionRepository` and never edits the SDK's SharedPreferences directly.

### 4.3 Strict verified Android 14-17 facts

Every version check in the code must cite a documented difference (problem statement rule 10). The following facts are verified from Android Developers documentation (fetched 28 December 2026); the version-specific rules are encoded in `core/VersionRules.kt`:

| Fact | Version | Source | Implementation (current / planned) |
| --- | --- | --- | --- |
| `SCHEDULE_EXACT_ALARM` is denied by default for most newly installed apps targeting Android 13+ | Android 14 (API 34) | https://developer.android.com/about/versions/14/behavior-changes-all | `VersionRules.exactAlarmOffByDefault(api) = api >= 34`; `AlarmScheduler` checks `canScheduleExactAlarms()` and falls back to `setAndAllowWhileIdle` |
| `dataSync` foreground services share a 6-hour limit per 24 hours; `onTimeout` is called; starting another fails once exhausted | Android 15 (API 35), apps targeting 15+ | https://developer.android.com/about/versions/15/behavior-changes-15 | `VersionRules.dataSyncFgsCapped(api) = api >= 35`; `DATA_SYNC_FGS_LIMIT_HOURS = 6.0`; `Baselines.FGS_CAP_SAFETY_HOURS = 5.5`; `HourlyService.onTimeout` marks timeout and stops |
| A `BOOT_COMPLETED` receiver cannot start a `dataSync` foreground service | Android 15 (API 35), apps targeting 15+ | https://developer.android.com/about/versions/15/behavior-changes-15 | `VersionRules.bootReceiverCannotStartDataSyncFgs(api) = api >= 35`; `Baselines.fgsAllowed` returns false when `startedFromBoot` |
| Force stop cancels pending intents; the app stays stopped until user action; `ApplicationStartInfo.wasForceStopped()` is available | Android 15 (API 35), all apps | https://developer.android.com/about/versions/15/behavior-changes-all | `VersionRules.forceStopCancelsPendingIntents(api) = api >= 35`; `Strategy.assess` returns `UNKNOWN` when `forceStopped`; `PlatformProbe` currently sets `forceStopped = false` (proposed extension) |
| Jobs running alongside a foreground service count against the job quota; Active bucket gets a quota | Android 16 (API 36), all apps | https://developer.android.com/about/versions/16/behavior-changes-all | `VersionRules.jobsShareQuotaWithFgs(api) = api >= 36`; E5 keeps one WorkManager fallback and one FGS, no extra jobs |
| Apps can be killed for exceeding a memory limit; background audio is restricted | Android 17 (API 37), all apps | https://developer.android.com/about/versions/17/behavior-changes-all | `VersionRules.memoryLimitKillPossible(api) = api >= 37`; `VersionRules.backgroundAudioRestricted(api) = api >= 37`; no audio keep-alive |
| Standby buckets: `EXEMPTED` (5), `ACTIVE` (10), `WORKING_SET` (20), `FREQUENT` (30), `RARE` (40), `RESTRICTED` (45), `NEVER` (50) | API 28+ | https://developer.android.com/reference/android/app/usage/UsageStatsManager | `PlatformProbe` maps `<= 10` to `ACTIVE`, 20 to `WORKING_SET`, 30 to `FREQUENT`, 40 to `RARE`, else `RESTRICTED`; `EXEMPTED` mapping is a known gap to verify |
| `POST_NOTIFICATIONS` is a runtime permission; notifications are off by default until granted | Android 13+ (API 33+) | https://developer.android.com/develop/ui/views/notifications/notification-permission | App requests at setup; FGS notification still required even if denied |
| `RoleManager.ROLE_HOME` requests the default home role; check `isRoleAvailable` first | API 29+ | https://developer.android.com/reference/android/app/role/RoleManager | App requests home role in setup; fallback to home settings on API 26-28 |
| `FOREGROUND_SERVICE_DATA_SYNC` permission and `foregroundServiceType="dataSync"` required on API 34+ | API 34+ | https://developer.android.com/develop/background-work/services/fgs/service-types | Declared in `hourly-sdk` manifest; merges into app |
| `USE_EXACT_ALARM` is restricted by Play policy to alarm/timer and calendar apps | Play policy | https://support.google.com/googleplay/android-developer/answer/16558241 | App uses `SCHEDULE_EXACT_ALARM` only; never `USE_EXACT_ALARM` |
| `QUERY_ALL_PACKAGES` requires a core-purpose justification; `<queries>` with launcher intent is narrower | Play policy / package visibility | https://support.google.com/googleplay/android-developer/answer/10158779, https://developer.android.com/training/package-visibility/declaring | App uses `<queries>` with `MAIN`/`LAUNCHER`; no `QUERY_ALL_PACKAGES` |
| WCAG 2.2 AAA contrast: 7:1 normal text, 4.5:1 large text; SC 2.5.5 AAA target 44x44 CSS px; SC 2.5.8 AA 24x24 CSS px | WCAG 2.2 | https://www.w3.org/WAI/WCAG22/Understanding/contrast-enhanced.html, https://www.w3.org/WAI/WCAG22/Understanding/target-size-enhanced.html, https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html | Design tokens and Compose tests enforce stricter Android 48dp/64dp targets and 7:1 contrast |
| Android recommends 48x48 dp touch targets and about 8 dp spacing | Android accessibility | https://support.google.com/accessibility/android/answer/7101858, https://developer.android.com/guide/topics/ui/accessibility/apps | Primary home actions >= 64dp; all controls >= 48dp; spacing >= 8dp |

### 4.4 Explicit engineering assumptions

These are assumptions, not verified facts. They must be validated or clearly labelled in the UI/docs:

1. **Soft lock, not kiosk.** A launcher cannot block the notification shade, quick settings, or Settings without device-owner mode, which the problem statement forbids. The app uses PIN-gated settings, a hidden app drawer, and confirmation modals; it does not claim to be an unbreakable kiosk.
2. **Force stop is unrecoverable.** The app cannot wake itself after a force stop. The outside observer detects silence. On API 35+, `ApplicationStartInfo.wasForceStopped()` can tell the app after the user relaunches it; the current SDK does not use it yet.
3. **`UNKNOWN` is not currently surfaced by `PlatformProbe`.** `PlatformProbe` sets `forceStopped = false`, so `HourlyManager.health()` returns `PROTECTED`/`DEGRADED`/`UNSUPPORTED` in normal operation. The app must not claim it can detect force stop from `health()` alone.
4. **`EXEMPTED` bucket mapping.** The current `PlatformProbe` maps `<= 10` to `ACTIVE`, so `STANDBY_BUCKET_EXEMPTED` (5) becomes `ACTIVE`. The sibling Autoresearch Wave 4 evidence says `EXEMPTED` should be `RESTRICTED` on API 37. Verify with a contract test and fix if confirmed before claiming API 37 bucket honesty.
5. **OEM behaviour is reported, not verified.** Samsung, Xiaomi, Honor, Oppo, Vivo and OnePlus policies in the problem statement come from a developer's report. No OEM-specific claim is made until the 14-day real-device slow loop runs.
6. **Observer availability.** The outside observer is optional in MVP and supplied by the caregiver. The default `http://127.0.0.1:8787` is for local testing only; production requires HTTPS.
7. **SMS/call delivery.** The app can report what it attempted, not guarantee carrier delivery or that the contact answered.
8. **Location.** Location may be denied or unavailable; SOS must work without it.
9. **Language.** English + Kannada are the MVP languages; additional languages are post-MVP.
10. **Distribution.** Direct APK or closed testing first; Google Play's 12-tester/14-day rule for new personal accounts (`app-ideas.md`) applies before public release.

### 4.5 Engineering Do's and Don'ts

**Do:**

- Report the engine's truth: `PROTECTED` only when `Strategy.assess` returns `PROTECTED` with empty reasons.
- Keep pure logic in `core/` and `simple-phone-core/`; test it on the JVM.
- Use documented public APIs only; cite the version rule for every version check.
- Check permissions on every wake; show actionable reasons.
- Use `SCHEDULE_EXACT_ALARM` (user-granted) and fall back to inexact alarms.
- Use `<queries>` with `MAIN`/`LAUNCHER` to discover launchable apps.
- Request `POST_NOTIFICATIONS` at runtime and explain why.
- Keep the parent's data on the phone; send only install ID, source, state, reasons and timestamps to the observer.
- Use confirmation modals for destructive actions and a 5-second cancel window for SOS.
- Test at 200% font scale and with TalkBack.
- Keep the E5 engine unchanged unless a benchmarked improvement is proven.

**Don't:**

- Don't claim "always works" or show `PROTECTED` when degraded/unknown.
- Don't use root, Shizuku, hidden APIs, device-owner mode, or adb setup on the user's phone.
- Don't use silent audio, fake wake-lock names, fake calls, fake VPN, or fake media sessions.
- Don't use `setAlarmClock` (Honor flags frequent use; the SDK uses exact/inexact while-idle alarms).
- Don't use `USE_EXACT_ALARM` (Play policy restricts it to alarm/timer/calendar apps).
- Don't use `QUERY_ALL_PACKAGES` when `<queries>` suffices.
- Don't request `READ_SMS` or read message content.
- Don't silently request `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`; guide the user to the settings screen.
- Don't store personal data in the SDK's `StateStore` or send contacts/messages/location to the observer.
- Don't block the main thread with disk, network, telephony, or engine calls.
- Don't add duplicate WorkManager jobs or polling loops that break the 240 wakes/day budget.
- Don't hide actions behind long-press or swipe-only gestures.
- Don't use color alone to communicate status.

---

## 5. Tools, libraries and tech stack

### 5.1 Build and language

| Tool | Version | Why chosen | Alternatives rejected |
| --- | --- | --- | --- |
| Kotlin | 2.4.21 | Matches the existing repository; coroutines, sealed types, Compose | Java (more boilerplate, no coroutines/sealed types) |
| Android Gradle Plugin | 9.5.3 | Matches the existing repository; compileSdk 37 support | Older AGP (no API 37 support) |
| Gradle | 9.6.0 | Matches CI (`sdk-ci.yml`, `benchmark.yml`); required by AGP 9.5.3 | Gradle 8.x (incompatible with AGP 9.5.3) |
| JDK | 17 | Matches existing `jvmToolchain(17)` and CI | JDK 21 (not needed; CI uses 17) |
| compileSdk / targetSdk | 37 | Problem statement rule 8: one build for API 34-37, target 37 | Lower target (forbidden by rule 8) |
| minSdk | 26 | Matches `hourly-sdk`; app works as a phone on API 26-33 and reports `UNSUPPORTED` | minSdk 34 (would exclude older phones that can still make calls) |

### 5.2 UI

| Library | Why chosen | Alternatives rejected |
| --- | --- | --- |
| Jetpack Compose + Material 3 | Declarative state-driven UI; built-in semantics for TalkBack; easy large-target layouts; testable with Compose UI Test; dynamic type | XML Views (more boilerplate, harder state), WebView (accessibility/performance/security issues), Flutter/React Native (extra runtime, not needed) |
| Compose Foundation `FlowRow`/`LazyColumn` | Responsive layout at 200% font scale; scrollable lists | Fixed `LinearLayout` (clips at large fonts) |
| Single-activity Compose app with a small sealed `Screen` state machine | Flat navigation, zero back-stack traps, easy to test | Navigation Compose (adds back-stack complexity for a flat launcher; can be added later for settings), Fragments (legacy) |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | ViewModel + `StateFlow` integration | Plain Activity state (lost on rotation/process death) |

### 5.3 Data and background

| Library | Why chosen | Alternatives rejected |
| --- | --- | --- |
| Room | Structured local storage for contacts, allowed apps, check-ins, alert/health events; migrations; Flow queries | Raw SQLite (boilerplate), SQLDelight (KMP not needed), DataStore only (not for lists/queries) |
| DataStore Preferences | Async, type-safe settings; Flow; replaces SharedPreferences for app settings | SharedPreferences (synchronous, no Flow), EncryptedSharedPreferences (extra dependency; PIN is hashed, not stored in plaintext) |
| WorkManager (already in `hourly-sdk`) | Existing SDK fallback; no new dependency; AndroidX handles reboot persistence | JobScheduler directly (SDK already uses WorkManager), AlarmManager-only (no fallback) |
| Kotlin Coroutines + Flow | Structured concurrency; `StateFlow` for UI; suspend use cases | RxJava (heavier), LiveData (Android-only, less composable) |
| Manual DI (`AppContainer`) | Small app; constructor injection; no KSP/Hilt overhead; easy fakes in tests | Hilt (KSP + build time), Koin (runtime lookup) |

### 5.4 Platform APIs

| Capability | API | Why chosen | Alternatives rejected |
| --- | --- | --- | --- |
| Default home | `RoleManager.ROLE_HOME` (API 29+), `Intent.CATEGORY_HOME` fallback | Documented, user-consented role request | `DevicePolicyManager` (forbidden), hidden APIs (forbidden) |
| Calls | `Intent.ACTION_CALL` with `CALL_PHONE`; fallback `Intent.ACTION_DIAL` | One-tap call with graceful fallback | Third-party VoIP SDK (not needed) |
| SMS | `SmsManager` with `SEND_SMS`; fallback `Intent.ACTION_SENDTO` | One-tap SOS SMS; no `READ_SMS` | Default SMS app only (extra taps), `READ_SMS` (Play-restricted) |
| Contacts | `ContactsContract` with `READ_CONTACTS`; manual entry fallback | Pick family contacts; no cloud | `QUERY_ALL_PACKAGES` (not needed) |
| Location | `LocationManager` one-shot (platform) | Works on AOSP/ATD API 37 without Play Services | FusedLocationProvider (requires Google Play Services, absent on AOSP ATD) |
| Notifications | `NotificationManager` + `POST_NOTIFICATIONS` runtime request | Caregiver alerts and FGS notification | Firebase Cloud Messaging (adds backend/Play Services) |
| Observer HTTP | `HttpURLConnection` (existing `ObserverClient`) | No extra dependency; 2 s timeouts; 4 GET endpoints | OkHttp/Retrofit (unnecessary size for 4 calls) |
| App discovery | `<queries>` with `MAIN`/`LAUNCHER` + `PackageManager.queryIntentActivities` | Narrow package visibility; no `QUERY_ALL_PACKAGES` | `QUERY_ALL_PACKAGES` (Play-restricted) |
| PIN hashing | `PBKDF2WithHmacSHA256` (platform) + random salt | No extra dependency; standard KDF | Plaintext (insecure), MD5/SHA-1 (weak) |

### 5.5 Testing and static analysis

| Tool | Why chosen | Alternatives rejected |
| --- | --- | --- |
| JUnit 4 | Matches existing `core` tests; simple JVM tests | JUnit 5 (extra config, no need) |
| `kotlinx-coroutines-test` | Deterministic coroutine tests | Thread.sleep (flaky) |
| Turbine | Flow/StateFlow testing | Manual collectors (boilerplate) |
| Compose UI Test (`ui-test-junit4`) | UI semantics, click, text, touch-target tests | Espresso Views (not applicable to Compose) |
| AndroidX Test Runner/Rules | Instrumented tests on emulator | Manual testing only |
| Detekt | Complexity, style, potential bugs | None |
| ktlint | Formatting | None |
| Android Lint | Manifest, accessibility, API-level checks | None |
| GitHub Actions + `reactivecircus/android-emulator-runner` | Headless API 34-37 emulator tests; no local emulator | Local emulator (forbidden by prompt; heavy) |

### 5.6 CI/CD

- **Existing `sdk-ci.yml`:** runs on push to `sdk` and PRs to `main`/`sdk`; `:core:test`, `:hourly-sdk:assembleRelease`.
- **Existing `benchmark.yml`:** manual dispatch; builds `:app:assembleDebug` with compressed duty (60 s/15 s/180 s); runs `harness/run_bench.sh` on API 34-37; aggregates SCORE.
- **New `simple-phone-ci.yml` (Phase 4):**
  - `jvm`: `./gradlew :core:test :simple-phone-core:test detekt ktlintCheck lintDebug`.
  - `build`: `./gradlew :simple-phone:assembleDebug :simple-phone:assembleRelease :hourly-sdk:assembleRelease`.
  - `instrumented`: matrix API 34, 35, 36 (`google_apis;x86_64`) and 37 (`aosp_atd;x86_64`); `connectedDebugAndroidTest`; upload reports.
  - `benchmark-regression`: run the existing engine benchmark or a fast subset; fail if SCORE < 100.00 or gates fail.
  - `accessibility`: Compose semantics tests + Lint accessibility checks; optional Accessibility Test Framework in `androidTest`.

---

## 6. Orchestration

### 6.1 Component responsibilities

| Component | Responsibility | Owns |
| --- | --- | --- |
| `HomeViewModel` | Home `UiState`, intents for Call/Messages/Emergency/SOS/Check-in/Apps/Caregiver | UI state only |
| `ProtectionRepository` | Reads `HourlyManager` health/reasons/lastCheckIn/FGS; maps to `ProtectionSnapshot`; exposes `Flow` | Engine snapshot cache |
| `CheckInUseCase` | Manual check-in: force check-in via SDK, persist `CheckInRecord`, update UI | Check-in policy |
| `AlertPolicy` (pure) | Decides whether a state change warrants a caregiver alert; debounce/cooldown | Alert decision |
| `AlertDispatcher` | Sends local notification and optional SMS; records `AlertEvent` | Delivery attempts |
| `SosStateMachine` (pure) | Countdown, cancel, call, SMS, escalation, completion | SOS transitions |
| `SosOrchestrator` | Executes `SosStateMachine` side effects via `CallGateway`, `SmsGateway`, `LocationGateway` | SOS session |
| `HourlyManagerAdapter` | Wraps `HourlyManager`; start/stop/wakeNow/health/reasons/lastCheckIn/FGS; proposed `checkInNow`/`observe` | SDK boundary |
| `SetupViewModel` | Linear setup wizard; validates permissions/contacts/PIN; runs final health check | Setup state |
| `CaregiverViewModel` | PIN gate, health details, permission checklist, contacts/allowlist/observer/alerts, test alert/SOS, stop check-in | Caregiver state |

### 6.2 Hourly wake sequence

```
Alarm / WorkManager / Boot / FGS / Manual
                │
                ▼
        Engine.wake(source)
                │
                ├── ObserverClient.wake(source)          (best effort, 2 s timeout)
                ├── PlatformProbe.read(...)              (documented APIs only)
                ├── Strategy.assess(state, duty)         (PROTECTED/DEGRADED/UNKNOWN/UNSUPPORTED)
                ├── Strategy.plan(state, duty)           (alarm + WorkManager + FGS + boot)
                ├── applyPlan(...)                       (AlarmScheduler, WorkScheduler, FGS)
                ├── reportStatus(...)                    (only when state/reasons changed)
                └── if due or statusChanged:
                        ObserverClient.checkin(installId, source)
                        StateStore.lastCheckinAt = now
                │
                ▼
        ProtectionRepository observes HourlyManager
                │
                ├── HomeViewModel updates status card
                ├── CaregiverViewModel updates health details
                └── AlertPolicy evaluates transition
                        ├── no change / cooldown -> no alert
                        └── DEGRADED/UNKNOWN -> AlertDispatcher
                                ├── local notification
                                ├── optional SMS to caregiver
                                └── AlertEvent persisted
```

Key points:

- The engine is the single source of truth for protection. The app never computes `PROTECTED` from its own timers.
- `Engine.wake` checks in immediately when the reported health changes (E2 behaviour), so recovery is visible at the real wake time.
- The app's `ProtectionRepository` can poll on `onResume` and on a short foreground refresh (for example, every 30 s while visible) without adding background wakes. Polling stops when the app is not visible.
- The app does not schedule its own hourly alarm or WorkManager job; the SDK owns the duty. This avoids duplicate wakes and protects the 240/day budget.

### 6.3 Manual check-in sequence

```
Parent taps "I'm OK"
        │
        ▼
HomeViewModel.onIntent(CheckIn)
        │
        ▼
CheckInUseCase.run()
        ├── HourlyManagerAdapter.checkInNow("manual")   (proposed additive SDK method)
        │       └── if unavailable: wakeNow("manual") + local record
        ├── CheckInRepository.insert(CheckInRecord(at=now, source=MANUAL, delivered=...))
        └── ProtectionRepository.refresh()
        │
        ▼
UiState: CheckInConfirmed(time, delivered)
        │
        ▼
Home status card updates; TalkBack announces "Checked in at 10:42"
```

If the observer is unreachable, `deliveredToObserver = false`; the UI says "Saved on this phone" and does not claim the family received it. A retry queue is post-MVP.

### 6.4 Health state transitions

```
                 ┌──────────────────────────────────────────────┐
                 │             ProtectionState                  │
                 │                                              │
   API < 34 ────>│ UNSUPPORTED                                  │
                 │                                              │
   force stop ──>│ UNKNOWN  (when observable; outside observer    │
                 │           detects silence)                    │
                 │                                              │
   any reason ──>│ DEGRADED (reasons non-empty)                 │
                 │                                              │
   no reasons ──>│ PROTECTED                                    │
                 └──────────────────────────────────────────────┘
```

Mapping rules (pure function in `simple-phone-core`):

| Engine `Health` | App `ProtectionState` | Parent label | Caregiver label | Color token |
| --- | --- | --- | --- | --- |
| `PROTECTED` | `PROTECTED` | "Protected" | "Protected" | Green (AAA contrast) |
| `DEGRADED` | `DEGRADED` | "Needs attention" | "Degraded" + reasons | Amber (AAA contrast) |
| `UNKNOWN` | `UNKNOWN` | "Unknown" | "Unknown" + explanation | Blue/gray (AAA contrast) |
| `UNSUPPORTED` | `UNSUPPORTED` | "Not supported" | "Unsupported Android version" | Gray (AAA contrast) |

The mapping is tested against `Strategy.assess` outputs. The app never upgrades a state; it may only add a local "last check-in overdue" warning if the engine has not refreshed, and that warning must be shown as `DEGRADED`/`UNKNOWN`, not `PROTECTED`.

### 6.5 Caregiver alert policy

`AlertPolicy` (pure Kotlin) takes the previous and current `ProtectionSnapshot`, the last `AlertEvent`, and the current time:

- Notify on transition into `DEGRADED` or `UNKNOWN` from `PROTECTED` (or from a different degraded reason set).
- Do not notify on every wake while the state is unchanged; respect `alertCooldownMinutes` (default 60).
- Notify immediately on a missed check-in (last check-in older than interval + tolerance + detection window, if the engine reports it).
- Notify on SOS completion (optional; caregiver should know).
- Never notify on `PROTECTED` unless the caregiver opted into "recovery" notifications.
- Persist every decision and delivery attempt in `alert_events` for caregiver review.

Delivery channels:

1. **Local notification** (always, if `POST_NOTIFICATIONS` granted): high-importance channel for caregiver alerts; visible on the phone.
2. **SMS to caregiver** (optional, if `SEND_SMS` granted and caregiver phone configured): short message with state and reason; no personal data beyond what the caregiver already knows.
3. **HTTP observer** (existing SDK): `/status` and `/checkin`; the observer is responsible for its own caregiver alerting. The app does not assume the observer is reachable.

### 6.6 SOS sequence

```
Parent taps SOS
      │
      ▼
SosState.Countdown(5)
      ├── Parent taps Cancel ──> SosState.Cancelled (no call/SMS)
      └── 5 s elapsed
              │
              ▼
      SosState.Calling(primaryContact)
              ├── CALL_PHONE granted -> ACTION_CALL
              └── denied -> ACTION_DIAL (parent taps call)
              │
              ▼
      SosState.SmsSent(emergencyContacts, locationIncluded)
              ├── SEND_SMS granted -> SmsManager.sendTextMessage
              ├── denied -> ACTION_SENDTO (prefilled)
              └── location: one-shot LocationManager if granted; else "location unavailable"
              │
              ▼
      SosState.Completed(callAttempted, smsAttempted)
              │
              ▼
      AlertEvent(kind=SOS) persisted; caregiver notified if configured
```

Safeguards:

- 5-second countdown with a very large Cancel button and haptic/audio cues.
- No silent calls; the parent sees what happened.
- Test SOS simulates the flow without calling/texting real numbers.
- If the process dies during SOS, on restart the app shows "SOS was started" with Retry/Cancel and logs the event.
- The MVP does not auto-dial multiple contacts without showing the parent; escalation is explicit.

### 6.7 Setup orchestration

```
Welcome -> Language -> Permissions -> Contacts -> Apps -> PIN -> Check-in -> Verify -> Done
             │             │            │          │        │         │
             │             │            │          │        │         └─ start HourlyManager, run health check
             │             │            │          │        └─ set observer URL, test alert
             │             │            │          └─ 4-6 digit PIN (salted hash)
             │             │            └─ up to 6 launchable apps via <queries>
             │             └─ emergency contact + favourites
             └─ POST_NOTIFICATIONS, SCHEDULE_EXACT_ALARM, battery settings, optional CALL/SMS/CONTACTS/LOCATION
```

Each step validates its inputs in `simple-phone-core` (`SetupValidator`). The wizard can be resumed after process death from `SetupState` in DataStore. The final Verify step shows the engine health and blocks "Done" only if the caregiver explicitly acknowledges a `DEGRADED` state; it never hides the reasons.

---

## 7. Guardrails, safety and quality

### 7.1 Truthful reporting when protection is lost

- **Single source of truth:** `ProtectionState` is derived from `HourlyManager.health()` and `reasons()`. The UI cannot set `PROTECTED` directly.
- **No green when degraded:** `PROTECTED` requires `health == PROTECTED` and `reasons.isEmpty()`. Any non-empty reason list shows `DEGRADED` (or `UNKNOWN`/`UNSUPPORTED`).
- **Plain-language reasons:** map engine reasons to parent-friendly text and caregiver technical text. Examples:
  - "exact alarms are not allowed; inexact fallback only" -> Parent: "Reminders may be late. Ask your family to fix this." Caregiver: "Exact alarms are off. Tap Fix to open the exact-alarm setting."
  - "battery optimization exemption is missing" -> Parent: "The phone may pause check-ins. Ask your family to fix this." Caregiver: "Battery optimization is on. Tap Fix to allow background activity."
  - "restricted standby bucket" -> Parent: "The phone is limiting check-ins." Caregiver: "The app is in the restricted standby bucket. Open the app and keep it active."
  - "last check-in is overdue" -> Parent: "Check-in is late." Caregiver: "Last check-in is overdue by X minutes."
- **No "always works" claim:** the setup and caregiver screens state that Android and phone makers can stop background work, and that an outside observer is the only way to detect a force stop.
- **Test alert in setup:** the caregiver can verify the alert path before handing over the phone.
- **Outside observer:** the SDK's `ObserverClient` sends `/checkin`, `/wake`, `/status`, `/push`; the observer detects silence after the detection window. The app documents that the observer is optional and must be supplied by the caregiver.

### 7.2 Accidental-touch protection

- **Large targets:** primary home actions >= 64x64 dp; all interactive controls >= 48x48 dp; >= 8 dp spacing.
- **Confirmation modals:** stop check-in, remove contact, change PIN, disable protection, clear data, and emergency call all require confirmation.
- **SOS countdown:** 5 seconds with a large Cancel button; haptic/audio feedback.
- **No hidden gestures:** no long-press-only actions, no swipe-only actions, no double-tap shortcuts.
- **Flat navigation:** back always returns Home; no deep stack traps.
- **PIN gate:** caregiver settings require a 4-6 digit PIN; 3 failed attempts trigger a 30-second wait; auto-lock after 2 minutes or on background.
- **Hidden app drawer:** only caregiver-approved apps are visible; the launcher does not expose the system app drawer.
- **No accidental installs from the launcher:** the launcher does not open Play Store or browser unless the caregiver explicitly allows them; it does not install apps.
- **Soft-lock honesty:** the app cannot block notification shade/quick settings/Settings without device-owner mode; the caregiver screen explains this and points to Family Link/OEM controls for a harder lock.

### 7.3 SOS safeguards

- Explicit permission consent for `CALL_PHONE`, `SEND_SMS`, and location; the app explains what each is for.
- Fallback to `ACTION_DIAL`/`ACTION_SENDTO` when permissions are denied; SOS still works with extra taps.
- No silent calls; the parent sees the call/SMS state.
- Test SOS mode never contacts real numbers.
- Location is one-shot and optional; if unavailable, the SMS says so.
- Cooldown prevents repeated accidental SOS spam; the parent can still call again from the confirmation screen.
- Persist SOS state across process death; show "SOS was started" on restart.
- Log SOS events locally for caregiver review; no location stored beyond the SOS event unless the caregiver opts in.

### 7.4 Privacy and permissions

**Manifest permissions (app + SDK merge):**

| Permission | Why | Runtime / special | Fallback if denied |
| --- | --- | --- | --- |
| `POST_NOTIFICATIONS` | Caregiver alerts, FGS notification | Runtime (API 33+) | FGS notification still required; alerts limited |
| `SCHEDULE_EXACT_ALARM` | Exact hourly alarm when allowed | Special access (API 31+) | Inexact `setAndAllowWhileIdle`; `DEGRADED` |
| `RECEIVE_BOOT_COMPLETED` | Re-arm after reboot | Normal | No boot re-arm; `DEGRADED` |
| `FOREGROUND_SERVICE` | Hold process for check-in | Normal | No FGS; alarm/WorkManager still run |
| `FOREGROUND_SERVICE_DATA_SYNC` | `dataSync` FGS type (API 34+) | Normal | No FGS |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Observer HTTP | Normal | Local-only; observer not sent |
| `CALL_PHONE` | One-tap call | Runtime | `ACTION_DIAL` |
| `SEND_SMS` | SOS SMS | Runtime | `ACTION_SENDTO` |
| `READ_CONTACTS` | Pick family contacts | Runtime | Manual number entry |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | One-shot SOS location | Runtime | SOS without location |

**Explicitly not requested:**

- `READ_SMS` (Play-restricted; not needed).
- `QUERY_ALL_PACKAGES` (use `<queries>` with `MAIN`/`LAUNCHER`).
- `USE_EXACT_ALARM` (Play policy restricts to alarm/timer/calendar apps).
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (guide the user to `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` instead).
- `SYSTEM_ALERT_WINDOW` (not needed; no overlay).
- `BIND_ACCESSIBILITY_SERVICE` (not needed; no accessibility-based kiosk).
- `BIND_DEVICE_ADMIN` (forbidden by problem statement rule 1).

**Data minimization:**

- Observer payload: install ID (random UUID), source, state, reasons, timestamps. No name, phone number, contact, message, location, or app list.
- Local data: contacts, allowed apps, check-ins, alert/health events, settings. Stored in Room/DataStore; `android:allowBackup="false"`.
- Network security: cleartext allowed only for `127.0.0.1`/`localhost` in debug; production observer must be HTTPS.
- No third-party analytics, ads, or crash SDKs in MVP.

### 7.5 Quality gates

- **Static:** detekt, ktlint, Android Lint (including accessibility and manifest checks).
- **Unit/contract:** `core` contract tests unchanged; `simple-phone-core` tests for state mapping, alert policy, SOS state machine, setup validation, PIN hashing.
- **UI:** Compose UI tests for home actions, touch targets, SOS countdown/cancel, health banner states, caregiver PIN gate, setup wizard, 200% font scale.
- **Instrumented:** API 34-37 emulator matrix; launcher role; offline; permission revoke; observer outage; process death.
- **Benchmark:** existing engine benchmark must remain 100.00 with Honesty and Cost gates passing.
- **Accessibility:** contrast audit, TalkBack checklist, Accessibility Scanner, 200% font scale.
- **Security:** manifest audit, exported components, PIN hashing, no cleartext in release, no personal data in observer payload.

---

## 8. Scaling and maintainability

### 8.1 Modularization

The MVP keeps the app in one `simple-phone/` module with package-by-feature:

```
simple-phone/src/main/java/dev/sumukh/simplephone/
├── SimplePhoneApp.kt
├── MainActivity.kt
├── di/AppContainer.kt
├── ui/
│   ├── theme/            (colors, typography, dimensions)
│   ├── home/             (HomeScreen, HomeViewModel, HomeUiState, HomeIntent)
│   ├── contacts/         (ContactsScreen, ContactsViewModel)
│   ├── messages/         (MessagesScreen, MessagesViewModel)
│   ├── emergency/        (EmergencyScreen)
│   ├── sos/              (SosScreen, SosViewModel)
│   ├── checkin/          (CheckInScreen)
│   ├── apps/             (AppsScreen)
│   ├── caregiver/        (CaregiverScreen, CaregiverViewModel, PinGate)
│   └── setup/            (SetupScreen, SetupViewModel)
├── data/
│   ├── local/            (Room database, DAOs, entities, DataStore)
│   ├── repository/       (ContactRepositoryImpl, CheckInRepositoryImpl, ...)
│   └── platform/         (TelephonyGateway, SmsGateway, ContactsGateway, LocationGateway, HourlyManagerAdapter, AlertDispatcher)
└── domain/               (thin app-level use cases that wire core + repositories)
```

If the app grows, split into Gradle modules by feature (`:feature-home`, `:feature-sos`, `:feature-caregiver`, `:data-local`, `:platform-telephony`) without changing the dependency rule. The pure domain stays in `:simple-phone-core`.

### 8.2 OEM quirk isolation

OEM battery and autostart behaviour is the biggest source of silent failure. Isolate it behind a data-driven `OemGuidance` table and a `DeviceProfile` interface:

```kotlin
interface DeviceProfile {
    val manufacturer: String
    val model: String
    val androidApi: Int
    val oemGuidance: List<OemStep>
}

data class OemStep(
    val title: String,
    val description: String,
    val settingsAction: String?,   // e.g., Settings.ACTION_APPLICATION_DETAILS_SETTINGS
)
```

- `OemGuidance` entries for Samsung, Xiaomi, Honor, Oppo, Vivo, OnePlus are **guidance only**, based on reported behaviour in the problem statement and official OEM help pages when verified. They never change the engine's truth.
- The app opens the relevant system settings screen; it does not silently change settings.
- `PlatformProbe` remains the only place that reads platform state; OEM-specific code does not leak into `core/` or `simple-phone-core/`.
- Real-device validation (14 days on at least two non-Pixel phones) is the only basis for an OEM-specific claim.

### 8.3 Dependency inversion

- Domain interfaces live in `simple-phone-core` (or `simple-phone/domain`), implementations live in `simple-phone/data`.
- Gateways (`CallGateway`, `SmsGateway`, `LocationGateway`, `Clock`, `ObserverGateway`) are interfaces; JVM tests use fakes; instrumented tests use real platform implementations.
- `HourlyManagerAdapter` isolates the SDK; if the SDK API changes, only the adapter changes.
- `ProtectionStateMapper` is a pure function; it can be tested exhaustively against `Strategy.assess` outputs.

### 8.4 Versioning and migration

- **SDK:** additive changes only; keep `HourlyManager` methods stable; document new methods in `API_DOCS.md`; bump the SDK version when publishing an `.aar`.
- **App:** `versionCode`/`versionName`; Room migrations tested; DataStore keys versioned; backup/restore (post-MVP) includes a schema version.
- **Engine:** `core/` contract tests are immutable; any strategy change must go through the benchmark and keep SCORE 100.00.
- **Docs:** update `README.md`, `API_DOCS.md`, `docs/PRD.md`, `docs/SYSTEM_DESIGN.md`, `docs/UI_UX_DESIGN.md`, `docs/ISSUES.md` in the same PR as the change.

### 8.5 Localization and accessibility maintenance

- All strings in `res/values/strings.xml` and `res/values-kn/strings.xml`; no hardcoded user-facing text.
- Use `stringResource` and `pluralStringResource`; avoid concatenating sentences.
- RTL-safe layouts (`start`/`end`, no hardcoded left/right).
- Accessibility semantics are part of the component API; new components must include labels and touch-target tests.
- A pseudo-locale build catches truncation and missing translations.

---

## 9. Monitoring, evaluation and iteration

### 9.1 Extending the GitHub Actions emulator harness

The repository already has:

- `.github/workflows/benchmark.yml`: manual dispatch; builds the benchmark APK with compressed duty (60 s/15 s/180 s); runs `harness/run_bench.sh` on API 34-37; aggregates SCORE.
- `.github/workflows/sdk-ci.yml`: `:core:test` and `:hourly-sdk:assembleRelease` on push to `sdk` and PRs.

Add `.github/workflows/simple-phone-ci.yml`:

```yaml
name: simple-phone-ci

on:
  push:
    branches: [develop]
  pull_request:
    branches: [develop, main]
  workflow_dispatch:

permissions:
  contents: read

jobs:
  jvm:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "17" }
      - uses: android-actions/setup-android@v4.0.4
      - run: sdkmanager --install "platforms;android-37.0" "build-tools;36.0.0"
      - uses: gradle/actions/setup-gradle@v4
        with: { gradle-version: "9.6.0" }
      - run: gradle wrapper --gradle-version 9.6.0 --no-daemon --console=plain
      - run: ./gradlew :core:test :simple-phone-core:test detekt ktlintCheck lintDebug --no-daemon --console=plain

  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "17" }
      - uses: android-actions/setup-android@v4.0.4
      - run: sdkmanager --install "platforms;android-37.0" "build-tools;36.0.0"
      - uses: gradle/actions/setup-gradle@v4
        with: { gradle-version: "9.6.0" }
      - run: gradle wrapper --gradle-version 9.6.0 --no-daemon --console=plain
      - run: ./gradlew :simple-phone:assembleDebug :simple-phone:assembleRelease :hourly-sdk:assembleRelease --no-daemon --console=plain
      - uses: actions/upload-artifact@v4
        with:
          name: simple-phone-debug-apk
          path: simple-phone/build/outputs/apk/debug/simple-phone-debug.apk

  instrumented:
    needs: build
    runs-on: ubuntu-latest
    strategy:
      fail-fast: false
      matrix:
        include:
          - api: 34
            avd_api: "34"
            target: google_apis
          - api: 35
            avd_api: "35"
            target: google_apis
          - api: 36
            avd_api: "36"
            target: google_apis
          - api: 37
            avd_api: "37.0"
            target: aosp_atd
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "17" }
      - uses: android-actions/setup-android@v4.0.4
      - run: sdkmanager --install "platforms;android-37.0" "build-tools;36.0.0"
      - uses: gradle/actions/setup-gradle@v4
        with: { gradle-version: "9.6.0" }
      - run: gradle wrapper --gradle-version 9.6.0 --no-daemon --console=plain
      - name: Enable KVM
        run: |
          echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules
          sudo udevadm control --reload-rules
          sudo udevadm trigger --name-match=kvm
      - uses: reactivecircus/android-emulator-runner@v2.38.0
        with:
          api-level: ${{ matrix.avd_api }}
          system-image-api-level: ${{ matrix.avd_api }}
          target: ${{ matrix.target }}
          arch: x86_64
          profile: pixel_6
          disable-animations: true
          emulator-boot-timeout: 600
          emulator-options: >-
            -no-window -gpu swiftshader_indirect -no-snapshot -no-audio
            -no-boot-anim -camera-back none -camera-front none -memory 3072
          script: ./gradlew :simple-phone:connectedDebugAndroidTest --no-daemon --console=plain
```

**Benchmark regression:** keep `benchmark.yml` as the source of truth for the engine. Add a required check (or a scheduled workflow) that runs the fast loop on API 34-37 and fails if SCORE < 100.00 or either hard gate fails. The app must not change `core/` or the E5 plan; if an SDK extension touches `PlatformProbe` or `Engine`, the benchmark must be re-run.

### 9.2 Crash and health telemetry

- **No third-party analytics or crash SDKs in MVP.** Privacy is a core requirement.
- **Local health event log:** `health_events` table records state transitions, reasons, and timestamps; `alert_events` records alert decisions and delivery attempts. The caregiver screen shows the recent history.
- **Optional export:** the caregiver can export a JSON diagnostic file (state transitions, reasons, wake sources, alert attempts) via SAF. It excludes contacts, phone numbers, messages, location, and PIN.
- **Observer telemetry:** the existing `ObserverClient` sends `/wake`, `/status`, `/checkin`; the observer can compute continuity, detection, recovery, honesty and cost exactly as the benchmark does.
- **Crash handling:** a top-level `Thread.setDefaultUncaughtExceptionHandler` writes a minimal local crash marker (timestamp + exception class, no personal data) and lets the system handle the crash; the next launch shows "The app closed unexpectedly; check protection" if the marker exists. No remote crash upload in MVP.
- **Debug builds:** verbose logs only in debug; release builds do not log personal data.

### 9.3 Acceptance gates

| Gate | Command / check | Pass condition |
| --- | --- | --- |
| Engine contract | `./gradlew :core:test` | All tests pass; no changes to immutable contract tests |
| Domain contract | `./gradlew :simple-phone-core:test` | All tests pass; pure JVM; no Android imports |
| Static analysis | `./gradlew detekt ktlintCheck lintDebug` | No new violations; no lint errors |
| Build | `./gradlew :simple-phone:assembleDebug :simple-phone:assembleRelease :hourly-sdk:assembleRelease` | APK and AAR produced |
| Compose UI | `./gradlew :simple-phone:connectedDebugAndroidTest` on API 34-37 | All tests pass |
| Engine benchmark | `benchmark.yml` / `harness/run_bench.sh` | SCORE 100.00 on API 34-37; Honesty and Cost gates pass |
| Accessibility | Compose semantics tests + manual checklist | 7:1 contrast, 48dp/64dp targets, TalkBack labels, 200% font |
| Privacy | Manifest audit + network capture | No personal data in observer payload; no forbidden permissions |
| Release | PR `develop` -> `main` | All above green; docs updated; no P0/P1 |

### 9.4 Iteration plan

1. **MVP build and emulator validation:** implement the issues in `docs/ISSUES.md`; run CI on API 34-37; fix failures.
2. **Usability test:** 3 caregivers set up the app on a test phone; measure setup time, confusion points, and whether they understand "degraded" and "unknown".
3. **Accessibility audit:** TalkBack walkthrough, 200% font scale, contrast audit, Accessibility Scanner.
4. **Real-device slow loop:** 14 days on at least two non-Pixel phones (for example, Samsung One UI and Xiaomi HyperOS/Honor MagicOS) on different Android versions; record model, Android version, OEM software version, wake counts, missed check-ins, and detected stops. Do not make OEM claims before this.
5. **Observer evaluation:** test the HTTP observer with a local server and a remote HTTPS endpoint; measure detection latency and false alerts.
6. **Feedback loop:** collect caregiver feedback on alert wording, fix actions, and SOS flow; prioritize the top 3 issues.
7. **Post-MVP candidates:** remote caregiver configuration, backup/restore, additional languages, read-aloud, medication reminders, deep links to messaging apps, a reference observer server.

### 9.5 Open risks to monitor

- `STANDBY_BUCKET_EXEMPTED` mapping on API 37 (verify and fix in SDK).
- `wasForceStopped()` not yet used by `PlatformProbe` (additive SDK extension).
- `HourlyManager.checkInNow()` not yet available (additive SDK extension for manual check-in).
- OEM battery policies on real devices (slow loop).
- Play policy review for `SCHEDULE_EXACT_ALARM`, `FOREGROUND_SERVICE_DATA_SYNC`, and `QUERY_ALL_PACKAGES` avoidance.
- Accessibility at 200% font scale on small screens.
- SMS/call permission denial and fallback behaviour.
- Observer availability and HTTPS configuration.

### 9.6 Final status (v1.0.0)

- All 24 issues are merged into `develop` through PRs #25-#48.
- `simple-phone-ci.yml` runs `jvm`, `build` and `instrumented` (API 34-37)
  jobs; all jobs pass on the release PR.
- The engine benchmark remains SCORE 100.00 on API 34-37 with Honesty and Cost
  gates passing (43.0-45.3 wakes/day).
- Resolved SDK extensions: `HourlyManager.checkInNow()`,
  `addHealthListener()`, `removeHealthListener()`, `wasForceStopped()`, and
  conservative `BucketMapping` (`EXEMPTED` maps to `RESTRICTED`).
- Persistence uses DataStore Preferences + `kotlinx.serialization` JSON
  (ADR-011) instead of Room; repository interfaces keep Room available later.
- Accessibility checks pass: 7:1 contrast tokens, 64dp/72dp targets, 200%
  font-scale tests, TalkBack labels and live regions, and English/Kannada
  string parity (177 keys each).
- Remaining post-release work: real-device OEM validation, the usability test,
  an optional reference observer server, and Google Play policy review.

---

## Appendix A: Architecture decision records (summary)

| ADR | Decision | Rationale |
| --- | --- | --- |
| ADR-001 | Keep `core/` and `hourly-sdk/` intact; add `simple-phone-core/` and `simple-phone/` | Preserve the 100.00 benchmark and SDK API; isolate new domain and UI |
| ADR-002 | Use Jetpack Compose + Material 3 | Accessibility semantics, state-driven UI, testability, large-target layouts |
| ADR-003 | Use a flat single-activity navigation model | Avoid back-stack traps for elderly users |
| ADR-004 | Use Room + DataStore; no cloud | Offline-first, privacy, no backend |
| ADR-005 | Manual DI (`AppContainer`) | Small app; avoid Hilt/KSP overhead; easy fakes |
| ADR-006 | Use `<queries>` launcher intent, not `QUERY_ALL_PACKAGES` | Narrow package visibility; Play policy compliance |
| ADR-007 | Use `SCHEDULE_EXACT_ALARM`, not `USE_EXACT_ALARM` | Play policy; user-granted; fallback to inexact |
| ADR-008 | Use platform `LocationManager`, not Play Services | Works on AOSP/ATD API 37; no Google Play Services dependency |
| ADR-009 | Soft lock, not kiosk | Device-owner mode is forbidden by the problem statement; be honest |
| ADR-010 | No third-party analytics/crash SDKs in MVP | Privacy; local health/alert logs and optional export |
| ADR-011 | Use DataStore Preferences + `kotlinx.serialization` JSON instead of Room for MVP persistence | KSP 2.3.16 targets Kotlin 2.3.20 and no KSP release matches Kotlin 2.4.21; DataStore + JSON keeps the build reproducible and the domain behind repository interfaces so Room can be added later |

## Appendix B: Glossary

| Term | Meaning |
| --- | --- |
| E5 | The measured Hourly Check-in strategy in `core/Strategy.kt` that scored 100.00 on API 34-37 |
| Duty | The check-in interval (default 1 hour), tolerance (15 minutes), and detection limit (3 hours) |
| `PROTECTED` | Engine reports no lost protection (empty reason list) |
| `DEGRADED` | Engine reports at least one lost protection reason |
| `UNKNOWN` | Engine cannot know (force stop / untested state); defined in the core contract, while the current Android probe cannot observe force stop while not running |
| `UNSUPPORTED` | Android version below API 34 |
| Observer | Optional HTTP endpoint that receives check-ins/status and detects silence |
| Soft lock | PIN-gated settings + hidden app drawer + confirmations; not a hard kiosk |
| Force stop | Android user/system action that cancels pending intents and keeps the app stopped until user action |
| Standby bucket | Android app standby classification (`EXEMPTED`, `ACTIVE`, `WORKING_SET`, `FREQUENT`, `RARE`, `RESTRICTED`, `NEVER`) |
| FGS | Foreground service; here `dataSync` type, capped at 6 h/24 h on Android 15+ |

## Appendix C: References

See `docs/PRD.md` section 14 for the full reference list. Key repository files:

- `core/src/main/kotlin/dev/sumukh/hourly/core/Strategy.kt`
- `core/src/main/kotlin/dev/sumukh/hourly/core/Baselines.kt`
- `core/src/main/kotlin/dev/sumukh/hourly/core/VersionRules.kt`
- `core/src/main/kotlin/dev/sumukh/hourly/core/Model.kt`
- `hourly-sdk/src/main/java/dev/sumukh/hourly/Engine.kt`
- `hourly-sdk/src/main/java/dev/sumukh/hourly/HourlyManager.kt`
- `hourly-sdk/src/main/java/dev/sumukh/hourly/AlarmScheduler.kt`
- `hourly-sdk/src/main/java/dev/sumukh/hourly/WorkScheduler.kt`
- `hourly-sdk/src/main/java/dev/sumukh/hourly/PlatformProbe.kt`
- `hourly-sdk/src/main/java/dev/sumukh/hourly/StateStore.kt`
- `hourly-sdk/src/main/java/dev/sumukh/hourly/ObserverClient.kt`
- `hourly-sdk/src/main/java/dev/sumukh/hourly/HourlyService.kt`
- `hourly-sdk/src/main/java/dev/sumukh/hourly/BootAndPushReceivers.kt`
- `harness/bench.py`, `harness/observer.py`, `results.tsv`
- `auto-wakeup-problem-statement.md`
- `API_DOCS.md`
