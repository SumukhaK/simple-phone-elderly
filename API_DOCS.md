# API Documentation (SDK)

Reference for all public classes, interfaces, and methods on the `sdk` branch.

## Module `hourly-sdk` — public façade (`dev.sumukh.hourly.HourlyManager`)

```kotlin
val manager = HourlyManager.get(context)
```

`class HourlyManager private constructor(context: Context)`

| Method | Returns | Description |
|---|---|---|
| `HourlyManager.get(context: Context)` | `HourlyManager` | Get a manager bound to the application context |
| `start()` | `Unit` | Start the hourly check-in. Safe to call more than once |
| `stop()` | `Unit` | Stop the foreground service and all wake sources |
| `wakeNow(source: String = "manual")` | `Unit` | Run one wake step now |
| `checkInNow(source: String = "manual")` | `Boolean` | Force a check-in now regardless of the duty gate; true when the observer accepted it |
| `addHealthListener(listener: HealthListener)` | `Unit` | Register a listener for health and check-in changes |
| `removeHealthListener(listener: HealthListener)` | `Unit` | Remove a previously registered health listener |
| `wasForceStopped()` | `Boolean` | True when the platform reports the last process start was a force-stop (API 35+); false below API 35 or on error |
| `health()` | `Health` | Current reported health: PROTECTED, DEGRADED, UNKNOWN, UNSUPPORTED |
| `reasons()` | `List<String>` | Reasons for the current health. Empty when PROTECTED |
| `isForegroundServiceRunning()` | `Boolean` | True when the dataSync FGS is running |
| `lastCheckinAt()` | `Long` | Epoch ms of the last successful check-in; 0 means never |
| `installId()` | `String` | Random install id. No personal data is stored |
| `setObserverBaseUrl(url: String)` | `Unit` | Set the observer base URL |

## Module `hourly-sdk` — internals (`dev.sumukh.hourly`)

### `object AppConfig`

- `duty: Duty` — from BuildConfig: `DUTY_INTERVAL_MS` (default 1 h),
  `DUTY_TOLERANCE_MS` (default 15 min), `DUTY_DETECTION_MS` (default 3 h).
- `PACKAGE`, `PUSH_ACTION` — constants.
- `observerBase: String` — mutable observer base URL (default
  `http://127.0.0.1:8787`).

### `object Engine`

- `fgsLoopCheckin: Boolean` — whether the FGS loop does periodic check-ins.
- `wake(context: Context, source: String, fromBoot: Boolean = false)` — observe,
  assess, plan, apply layers, report status, check in if due. Never throws.
- `forceCheckIn(context: Context, source: String): Boolean` — force a check-in
  now regardless of the duty gate, updating `lastCheckinAt` on success. Never throws.

### `fun interface HealthListener`

- `onHealthChanged(health: Health, reasons: List<String>, lastCheckinAt: Long, fgsRunning: Boolean)`
  — called after status reporting and after a successful check-in. Listener exceptions are caught.

### `object HealthListeners`

- `add(listener)`, `remove(listener)`, `clear()` — thread-safe registry.
- `notifyChanged(health, reasons, lastCheckinAt, fgsRunning)` — notify all listeners.

### `object BucketMapping` (`dev.sumukh.hourly.core`)

- `fromValue(value: Int): Bucket` — maps 10 to `ACTIVE`, 20 to `WORKING_SET`,
  30 to `FREQUENT`, 40 to `RARE`; 5 (`EXEMPTED`) and all other values map
  conservatively to `RESTRICTED`.

### `object CheckInPolicy` (`dev.sumukh.hourly.core`)

- `shouldCheckIn(lastCheckInAt: Long, now: Long, intervalMs: Long, toleranceMs: Long, statusChanged: Boolean): Boolean`
  — pure due-check gate: never checked in, at `intervalMs - toleranceMs`, or when status changed.

### `class StateStore`

Local SharedPreferences store. No personal data.

Properties: `installId`, `lastCheckinAt`, `lastStatus`, `fingerprint`, `pushMs`,
`alarmModeStored`, `workScheduled`, `fgsTimeoutAt`, `lastInteractionAt`.

Methods: `ensureInitialized()`, `markFgsTimeout(now)`, `fgsTimedOutNow(now)`,
`fgsStarted(now)`, `fgsStopped(now)`, `fgsHoursUsed24h(now, running)`,
`StateStore.get(ctx)`.

### `object PlatformProbe`

- `read(ctx: Context, fromBoot: Boolean, runningFgs: Boolean): PlatformState` —
  reads only documented public APIs.

### `object ObserverClient`

HTTP client for the status observer.

- `checkin(installId: String, source: String): Boolean`
- `wake(source: String): Boolean`
- `status(state: String, reasons: List<String>): Boolean`
- `configurePush(ms: Long): Boolean`

### `object AlarmScheduler` and `class AlarmReceiver`

- `ensure(ctx, mode: AlarmMode, intervalMs: Long)` — schedules one exact or
  inexact wake. Never uses `setAlarmClock`.
- `cancel(ctx)`, `onFired(ctx)`
- `AlarmReceiver.onReceive(context, intent)` — wakes Engine with source `alarm`.

### `object WorkScheduler` and `class CheckinWorker`

- `ensure(ctx: Context, intervalMs: Long)` — enqueues one chained one-time job.
- `cancel(ctx)`, `reset(ctx)`
- `CheckinWorker.doWork(): Result` — wakes Engine with source `work`.

### `class HourlyService : Service`

dataSync foreground service. Holds the process. Honors the Android 15+ 6 h/24 h
limit through `onTimeout`.

- Lifecycle: `onCreate()`, `onStartCommand(intent, flags, startId)`,
  `onBind(intent)`, `onTimeout(startId, fgsType)`, `onDestroy()`
- Companion: `CHANNEL_ID`, `NOTIF_ID`, `ACTION_STOP`, `isRunning`, `stop(ctx)`.

### `class BootReceiver : BroadcastReceiver`

Re-arms after boot, app update, and clock changes. Wakes Engine with source `boot`.

### `class PushStubReceiver : BroadcastReceiver`

Local stand-in for a push wake. Wakes Engine with source `push`.

## Module `core` (`dev.sumukh.hourly.core`)

Pure Kotlin/JVM. No Android framework types.

### `enum class AndroidVersion(val api: Int)`

`V14(34)`, `V15(35)`, `V16(36)`, `V17(37)`.

- `AndroidVersion.supportedApis: List<Int>`
- `AndroidVersion.fromApi(api: Int): AndroidVersion?`

### `enum class Bucket`

`ACTIVE`, `WORKING_SET`, `FREQUENT`, `RARE`, `RESTRICTED`.

### `enum class Layer`

`FOREGROUND_SERVICE`, `ALARM`, `WORKMANAGER`, `PUSH_STUB`, `BOOT_RECEIVER`.

### `enum class AlarmMode`

`EXACT_ALLOW_WHILE_IDLE`, `INEXACT_ALLOW_WHILE_IDLE`, `NONE`.

### `data class Duty(intervalMs, toleranceMs, detectionLimitMs)`

Defaults: 1 hour, 15 minutes, 3 hours.

### `data class PlatformState(...)`

`apiLevel`, `bucket`, `dozing`, `backgroundRestricted`, `exactAlarmAllowed`,
`batteryExempt`, `forceStopped`, `fgsTimedOut`, `fgsHoursUsed24h`,
`startedFromBoot`, `fingerprintChanged`, `lastCheckinAgeMs`.

### `data class Plan(...)`

`layers: Set<Layer>`, `alarmMode`, `alarmIntervalMs`, `workIntervalMs`,
`fgsAllowed`, `pushIntervalMs`, `fgsLoopCheckin`, `reason: String`.

### `enum class Health`

`PROTECTED`, `DEGRADED`, `UNKNOWN`, `UNSUPPORTED`.

### `data class Assessment(health: Health, reasons: List<String>)`

`status: String` returns `health.name`.

### `enum class Baseline`

`B0`, `B1`, `B2`.

### `object Strategy`

- `plan(state: PlatformState, duty: Duty): Plan` — alarm at the duty interval,
  WorkManager fallback at the duty interval + 5 s, boot receiver, FGS when
  allowed (holds process, no loop check-in), no push.
- `assess(state: PlatformState, duty: Duty): Assessment` — reports the truth.
  PROTECTED only when no protection is lost. UNKNOWN on force stop. UNSUPPORTED
  below API 34.

### `object Baselines`

- `FGS_CAP_SAFETY_HOURS: Double` (5.5), `fgsAllowed(state): Boolean`,
  `alarmMode(state): AlarmMode`
- `b0(state, duty)`, `b1(state, duty)`, `b2(state, duty)`, `plan(baseline, state, duty)`

### `object VersionRules`

- `isSupportedApi(api): Boolean`
- `exactAlarmOffByDefault(api): Boolean`
- `forceStopCancelsPendingIntents(api): Boolean`
- `dataSyncFgsCapped(api): Boolean`
- `DATA_SYNC_FGS_LIMIT_HOURS: Double` (6.0)
- `bootReceiverCannotStartDataSyncFgs(api): Boolean`
- `jobsShareQuotaWithFgs(api): Boolean`
- `memoryLimitKillPossible(api): Boolean`
- `backgroundAudioRestricted(api): Boolean`

## Module `sample` (`dev.sumukh.hourly.sample`)

### `class SampleActivity : Activity`

Minimal host app. Shows health, reasons, FGS state and last check-in time.
Has "Start hourly check-in" and "Stop" buttons that call `HourlyManager`.

## Simple Phone modules (`develop` branch)

The `develop` branch adds the Simple Phone app on top of the SDK. The SDK
public API above is unchanged; `hourly-sdk` exposes `:core` as an `api`
dependency so `dev.sumukh.hourly.core.Health` is available to consumers.

### Module `simple-phone-core` (`dev.sumukh.simplephone.core`)

Pure Kotlin/JVM domain. No Android framework types.

- `ProtectionState` (`PROTECTED`, `DEGRADED`, `UNKNOWN`, `UNSUPPORTED`) and
  `ProtectionSnapshot`.
- `ProtectionStateMapper.map(health, reasons, lastCheckInAt, nextExpectedAt,
  foregroundServiceRunning, observedAt)` and the `ProtectionState` overload;
  `statusCopy(state)` returns parent and caregiver copy. The mapper never
  upgrades a state: `PROTECTED` requires `Health.PROTECTED` and an empty reason
  list.
- `AlertPolicy.evaluate(previous, current, lastAlert, now, cooldownMinutes,
  notifyOnRecovery)`, `forSos(now)`, `forTest(now)`; `AlertKind` includes
  `DEGRADED`, `UNKNOWN`, `MISSED_CHECK_IN`, `SOS`, `TEST` and `RECOVERY`.
- `SosStateMachine` (`start`, `tick`, `cancel`, `onCallStarted`, `onCallFailed`,
  `onSmsSent`, `onCompleted`, `onFailed`, `resume`, `isInProgress`,
  `isTerminal`, `isTestMode`, `shouldDispatch`); `COUNTDOWN_SECONDS = 5`.
- `SetupValidator` (`validateContact`, `validateContacts`, `validateAllowedApps`,
  `validatePin`, `validateObserverUrl`, `validateEmergencyNumber`,
  `validateLanguageTag`); limits: 5 contacts, 6 allowed apps, 4-6 digit PIN.
- `CheckInPolicy` (`isDue`, `manualCheckInSource`, `deliveryStatus`).
- `PinHasher` / `Pbkdf2PinHasher` and `PinHash`.
- `ContactUseCases` (`contacts`, `add`, `remove`, `replaceAll`) with
  `ContactResult`.
- `SetupFlow` (`steps`, `next`, `previous`, `progress`, `total`).
- `PlatformFallbackPolicy` and `PlatformIntentFactory` for call/SMS fallback
  intent specs.
- Repository interfaces: `SettingsRepository`, `ContactRepository`,
  `SentMessageRepository`, `SosSessionRepository`, `SetupStateRepository`,
  `AllowedAppRepository`, `CheckInRepository`, `AlertRepository`,
  `HealthEventRepository`.
- Gateway interfaces: `EngineGateway`, `CallGateway`, `SmsGateway`,
  `ContactsGateway`, `LocationGateway`, `AppLauncher`, `PermissionGateway`,
  `RoleGateway`, `NotificationAlertSender`, `SmsAlertSender`.
- Models: `Contact`, `SentMessage`, `AllowedApp`, `CaregiverSettings`,
  `CheckInSource`, `CheckInRecord`, `SosState`, `SosPhase`, `SosSession`,
  `AlertEvent`, `AlertDecision`, `SetupStep`, `SetupState`, `OemStep`,
  `DeviceProfile`, `HealthEvent`, `ReasonCopy`, `FixAction`, `StatusCopy`.

### Module `simple-phone` (`dev.sumukh.simplephone`)

Android app (`minSdk 26`, `targetSdk 37`, `compileSdk 37`).

- `MainActivity` and `SimplePhoneApp` host `SimplePhoneNavHost` with the flat
  `Screen` / `FlatNavigator` model.
- `AppContainer` wires repositories, gateways and `AlertDispatcher`.
- Data layer: `SettingsStore` and `LocalStore` (DataStore Preferences +
  `kotlinx.serialization` JSON), repository implementations, and platform
  gateways (`HourlyManagerAdapter`, `AndroidCallGateway`, `AndroidSmsGateway`,
  `AndroidContactsGateway`, `AndroidLocationGateway`, `AndroidAppLauncher`,
  `AndroidPermissionGateway`, `AndroidRoleGateway`,
  `AndroidNotificationAlertSender`, `AndroidSmsAlertSender`).
- `AlertDispatcher` evaluates health transitions, sends notifications and
  optional SMS, and persists `AlertEvent` only when `decision.shouldNotify`.
- ViewModels and screens: Home, Health details, Call Family, Messages,
  Compose message, Emergency, SOS, Check-in, Apps, Caregiver PIN/home/
  permissions/contacts/apps/alerts/test SOS/stop check-in, and Setup.
- `SetupViewModel` runs the nine-step wizard (`SetupStep` entries) with
  `SetupStepValidator` validation and persistence.

## Tests (`core/src/test`)

`StrategyContractTest` - immutable contract tests for `Strategy`: alarm and boot
layers present, WorkManager needs a positive interval, FGS only when allowed,
boot restrictions respected, never PROTECTED on loss of protection, unsupported
API levels reported.

`simple-phone-core` and `simple-phone` add JVM unit tests for the domain,
repositories, ViewModels, `AlertDispatcher`, theme contrast and string parity,
plus Compose instrumented tests for every screen on API 34-37.
