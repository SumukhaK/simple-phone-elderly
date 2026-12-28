# Hourly Check-in — Android Auto-Wakeup Research

An Android auto-wakeup reference application and pure-Kotlin strategy engine.
The app keeps an hourly wake-up duty alive on Android 14–17 (API 34–37) and
reports truthfully when protection is lost.

[![benchmark](https://github.com/SumukhaK/freebuff-hourly/actions/workflows/benchmark.yml/badge.svg)](https://github.com/SumukhaK/freebuff-hourly/actions/workflows/benchmark.yml)
[![sdk-ci](https://github.com/SumukhaK/freebuff-hourly/actions/workflows/sdk-ci.yml/badge.svg?branch=sdk)](https://github.com/SumukhaK/freebuff-hourly/actions/workflows/sdk-ci.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

## Executive Summary & Key Achievements

- **SCORE: 85.00 → 100.00** (`min` across API 34, API 35, API 36, API 37).
- **Wakes per day: 43.0–45.3** — about **5x below** the 240/day budget.
- **Both hard gates pass** on every API: Honesty (never claim protection that
  is lost) and Cost (at most 240 wakes per day).
- Every number comes from real Android emulators on GitHub Actions with the
  frozen evaluator v5. No result is hand-typed or estimated.
- The loop ran one hypothesis per experiment and logged every outcome
  (`KEEP`, `KEEP-PARTIAL`, `REJECT`) in [results.tsv](results.tsv).

## Problem

Android 14–17 make background wake-ups harder each year: exact alarms are off
by default (API 34), foreground services are capped at 6 h/24 h and boot
receivers cannot start them (API 35), jobs share quota with foreground services
(API 36), and memory-limit kills and background-audio limits arrive (API 37).
The task is an hourly check-in that survives these limits, tells the truth when
protection is lost, and does not waste battery with extra wakes.

The full requirements are in
[auto-wakeup-problem-statement.md](auto-wakeup-problem-statement.md).

## Benchmark Progression Table & Technical Walkthrough (B0 → E5)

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

1. **E1 — one real wake source.** B0/B1 depended on a foreground service; when
   the platform stops it, no wake happens. E1 makes the alarm chain the single
   wake source and keeps the foreground service only to hold the process (no
   second check-in loop). Remaining loss: after an exact-alarm revoke on API
   34/37, the app reported DEGRADED at +1.2 s but did not check in until the
   next wake at 106.2 s.
2. **E2 — immediate check-in on health change.** The app already told the truth,
   but the duty gate held the check-in back. Checking in at once when the
   reported health changes shows recovery at the real wake time. On API 35 P6
   there was no wake source at all (app stopped 225.8 s), so E2 alone scored
   93.75.
3. **E3 — WorkManager fallback.** A chained one-time WorkManager job at the
   duty interval gives a second wake source when the alarm chain is gone. API 34
   and 35 reached 100. API 36 still waited 104.5 s because the check-in waited
   for the duty gate; API 37 used 49.9 wakes/day (cost 99.01).
4. **E4 — E2 + E3.** The fallback wake now checks in immediately, because the
   health change triggers it. All sub-scores reach 100; API 37 cost is 99.92 at
   48.1 wakes/day because the 60 s alarm and the next 60 s WorkManager job
   sometimes land together.
5. **E5 — stagger the fallback by 5 s.** Setting the WorkManager interval to
   `duty.intervalMs + 5_000` (65 s) separates the fallback from the alarm edge.
   Wakes/day fall to 43.0–45.3 and SCORE reaches **100.00**.

## Architecture Breakdown

Two Gradle modules plus the frozen evaluator harness:

- **`core/` — pure Kotlin/JVM strategy. No Android framework types.**
  - `Strategy` — `plan()` chooses wake sources for the current state;
    `assess()` reports PROTECTED, DEGRADED, UNKNOWN or UNSUPPORTED.
  - `VersionRules` — documented Android 14–17 behavior differences, each with a
    source link. No version check without a documented reason.
  - `Baselines` — fixed reference strategies B0, B1, B2 and shared helpers
    (`fgsAllowed`, `alarmMode`).
  - `Model` — `PlatformState`, `Plan`, `Duty`, `Layer`, `AlarmMode`, `Health`,
    `Assessment`, `Bucket`, `AndroidVersion`, `Baseline`.
- **`app/` — Android shell + benchmark instrumentation.**
  - `Engine` — one wake step: observe, assess, plan, apply layers, report
    status, check in when due.
  - `PlatformProbe` — reads only documented public APIs.
  - `AlarmScheduler` / `AlarmReceiver` — exact-alarm chain when allowed, else
    inexact while-idle. Never uses `setAlarmClock`.
  - `WorkScheduler` / `CheckinWorker` — chained one-time job fallback.
  - `HourlyService` — dataSync foreground service that holds the process and
    honors the Android 15+ 6 h/24 h limit through `onTimeout`.
  - `BootAndPushReceivers` — re-arm after boot, update and clock changes; local
    push stub receiver.
  - `StateStore` — local SharedPreferences state. No personal data.
  - `ObserverClient` — sends check-ins and status to the local test observer.
- **`harness/` — frozen evaluator v5** (`bench.py`, `observer.py`,
  `aggregate.py`, `run_bench.sh`). Runs profiles P1–P12 on real emulators and
  computes the weighted score and gates.
- **`core/src/test/.../StrategyContractTest.kt`** — immutable JVM contract
  tests.

## Programmatic Entry Point & Integration

The strategy engine is plain Kotlin. You can drive it from any JVM process:

```kotlin
import dev.sumukh.hourly.core.Duty
import dev.sumukh.hourly.core.Health
import dev.sumukh.hourly.core.PlatformState
import dev.sumukh.hourly.core.Strategy

// One hour duty: 1 h interval, 15 min tolerance, 3 h detection limit.
val duty = Duty(intervalMs = 3_600_000L, toleranceMs = 900_000L, detectionLimitMs = 10_800_000L)

// Snapshot from documented Android APIs (values are conservative defaults here).
val state = PlatformState(
    apiLevel = 35,
    dozing = true,
    exactAlarmAllowed = false,
    batteryExempt = true,
)

val plan = Strategy.plan(state, duty)
// plan.layers contains ALARM, WORKMANAGER, BOOT_RECEIVER (and FOREGROUND_SERVICE if allowed)
// plan.alarmIntervalMs = duty.intervalMs, plan.workIntervalMs = duty.intervalMs + 5_000L

val assessment = Strategy.assess(state, duty)
if (assessment.health == Health.DEGRADED) {
    println(assessment.reasons) // truthful reasons, for example "exact alarms are not allowed"
}
```

Run the Android engine from a `Context`:

```kotlin
import dev.sumukh.hourly.Engine

// One wake step: observe, plan, apply alarm + WorkManager + FGS, report, check in if due.
Engine.wake(context, source = "manual")
```

Read health and status through the strategy:

```kotlin
val state = PlatformProbe.read(context, fromBoot = false, runningFgs = HourlyService.isRunning)
val assessment = Strategy.assess(state, AppConfig.duty)
// assessment.health: PROTECTED, DEGRADED, UNKNOWN or UNSUPPORTED
// assessment.reasons: list of human-readable reasons
```

Full class and method reference: [API_DOCS.md](API_DOCS.md).

## Standalone SDK Distribution (`sdk` branch)

The repository ships a standalone Android library (`.aar`) on the
[`sdk` branch](https://github.com/SumukhaK/freebuff-hourly/tree/sdk),
verified green by GitHub Actions (`sdk-ci`):

- `com.android.library` module `hourly-sdk` with **zero UI activities**.
- Public façade class `HourlyManager`: `start()`, `stop()`, `wakeNow()`,
  `health()`, `reasons()`, `isForegroundServiceRunning()`, `lastCheckinAt()`,
  `installId()`, `setObserverBaseUrl()`.
- Minimal `sample/` host app showing health and start/stop controls.
- Its own SDK `.github/workflows/sdk-ci.yml` runs JVM unit tests and
  `assembleRelease`, and uploads `hourly-sdk-release.aar` as an artifact.
- SDK-focused `README.md` and `API_DOCS.md`.

```kotlin
import dev.sumukh.hourly.HourlyManager

val manager = HourlyManager.get(context)
manager.setObserverBaseUrl("http://127.0.0.1:8787")
manager.start()
val health = manager.health() // PROTECTED, DEGRADED, UNKNOWN or UNSUPPORTED
manager.stop()
```

## Scoring Contract, CI Usage, & License

### Scoring contract

```
sub_score = weighted average of sub-scores (0..100)
score(api) = 0 if Honesty or Cost gate fails, else sub_score
SCORE = min(score(34), score(35), score(36), score(37))
cost_score = clamp(100 * (240 - wakes_per_day) / (240 - 48), 0, 100)
wakes_per_day = wake_reports * 24 / session_minutes
```

Recovery gives full marks at ≤75 s and zero at ≥120 s. Detection limit is
180 s. Cost fails above 240 wakes/day. Honesty fails if the app claims
PROTECTED during a loss window.

### CI usage (GitHub Actions only)

No local SDK, JDK or emulator is needed.

- **Full benchmark:** manually dispatch `benchmark`
  (`.github/workflows/benchmark.yml`) on a branch. It runs the JVM contract
  tests, builds the debug APK, runs the four-API emulator matrix (API 34–36
  `google_apis;x86_64`, API 37 `aosp_atd;x86_64`), and aggregates `summary.txt`
  and `results-row.tsv`.
- **One experiment:** push a branch and dispatch with inputs `baseline`
  (`CURRENT`, `B0`, `B1`, `B2`), `label`, and `hypothesis`. Log the row in
  `results.tsv`.
- **SDK build:** push to `sdk`, or run `sdk-ci` manually.

### Next physical-device validation steps

1. Install the debug APK on a real Android 14–17 device.
2. Keep the app for 24 h and compare `dumpsys alarm` and `dumpsys jobscheduler`
   entries with the emulator results.
3. Use the documented OEM battery settings (allowlist, exact-alarm permission)
   and check that the app reports DEGRADED when a permission is revoked.
4. Record wake counts per day against the 240/day budget.


## SDK module (develop branch)

The `develop` branch keeps the benchmark work above and adds the standalone
Hourly Check-in SDK from the `sdk` branch:

- `core/` — pure Kotlin/JVM strategy (`Strategy`, `Baselines`, `VersionRules`, `Model`).
- `hourly-sdk/` — Android library (`com.android.library`, namespace `dev.sumukh.hourly`).
  Public façade: `HourlyManager` (`start`, `stop`, `wakeNow`, `health`, `reasons`,
  `isForegroundServiceRunning`, `lastCheckinAt`, `installId`, `setObserverBaseUrl`).
- `sample/` — minimal host app for the SDK.

```kotlin
val manager = HourlyManager.get(context)
manager.setObserverBaseUrl("http://127.0.0.1:8787")
manager.start()
val health = manager.health() // PROTECTED, DEGRADED, UNKNOWN or UNSUPPORTED
```

`API_DOCS.md` documents the SDK classes and methods. The `app/` directory from
`main` is kept for the benchmark reference app; it is not included in the
`develop` Gradle build because AGP 9 rejects two modules with the same namespace.

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
