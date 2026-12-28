# Issue Plan — Simple Phone for Elderly Parents

| Field | Value |
| --- | --- |
| Document | `docs/ISSUES.md` |
| Version | 1.1 (Final) |
| Date | 2026-12-28 |
| Repository | `https://github.com/SumukhaK/simple-phone-elderly` |
| Branch | `develop` |
| Issue count | 24 |
| Status | All 24 issues merged; release PR to `main` |

Every issue below is mirrored as a GitHub issue in `SumukhaK/simple-phone-elderly`. Each issue has an Objective, Context & Architectural References, Strict Scope, Out of Scope, Definition of Done, Dependencies, and a suggested branch name.

## Summary

| # | Issue | Branch | Blocked by |
| --- | --- | --- | --- |
| #1 | [[Foundation] Create simple-phone-core module and pure domain models](https://github.com/SumukhaK/simple-phone-elderly/issues/1) | `feature/1-simple-phone-core-models` | None (first issue). |
| #2 | [[Domain] Implement ProtectionStateMapper and plain-language reason mapping](https://github.com/SumukhaK/simple-phone-elderly/issues/2) | `feature/2-protection-state-mapper` | Blocked by: #1. |
| #3 | [[Domain] Implement AlertPolicy with transition, debounce and cooldown](https://github.com/SumukhaK/simple-phone-elderly/issues/3) | `feature/3-alert-policy` | Blocked by: #1, #2. |
| #4 | [[Domain] Implement SosStateMachine](https://github.com/SumukhaK/simple-phone-elderly/issues/4) | `feature/4-sos-state-machine` | Blocked by: #1. |
| #5 | [[Domain] Implement SetupValidator, CheckInPolicy and Pbkdf2PinHasher](https://github.com/SumukhaK/simple-phone-elderly/issues/5) | `feature/5-setup-checkin-pin` | Blocked by: #1. |
| #6 | [[SDK] Add HourlyManager.checkInNow() and pure CheckInPolicy](https://github.com/SumukhaK/simple-phone-elderly/issues/6) | `feature/6-sdk-check-in-now` | Blocked by: #5 (CheckInPolicy contract). |
| #7 | [[SDK] Add HourlyManager health listener](https://github.com/SumukhaK/simple-phone-elderly/issues/7) | `feature/7-sdk-health-listener` | Blocked by: #6 (same SDK area). |
| #8 | [[SDK] Add wasForceStopped probe and EXEMPTED bucket mapping](https://github.com/SumukhaK/simple-phone-elderly/issues/8) | `feature/8-sdk-force-stop-bucket` | Blocked by: #6, #7 (same SDK area). |
| #9 | [[App] Scaffold simple-phone module, Compose theme, flat navigation and AppContainer](https://github.com/SumukhaK/simple-phone-elderly/issues/9) | `feature/9-app-scaffold` | Blocked by: #1, #2, #6, #7, #8. |
| #10 | [[Data] Implement DataStore settings and JSON local stores](https://github.com/SumukhaK/simple-phone-elderly/issues/10) | `feature/10-data-store` | Blocked by: #9. |
| #11 | [[Platform] Implement HourlyManagerAdapter and platform gateways](https://github.com/SumukhaK/simple-phone-elderly/issues/11) | `feature/11-platform-gateways` | Blocked by: #6, #7, #8, #10. |
| #12 | [[Feature] Home screen with status card and six actions](https://github.com/SumukhaK/simple-phone-elderly/issues/12) | `feature/12-home-screen` | Blocked by: #2, #9, #10, #11. |
| #13 | [[Feature] Call Family and contacts](https://github.com/SumukhaK/simple-phone-elderly/issues/13) | `feature/13-call-family` | Blocked by: #11, #12. |
| #14 | [[Feature] Messages and compose](https://github.com/SumukhaK/simple-phone-elderly/issues/14) | `feature/14-messages` | Blocked by: #11, #12. |
| #15 | [[Feature] Emergency confirmation](https://github.com/SumukhaK/simple-phone-elderly/issues/15) | `feature/15-emergency` | Blocked by: #11, #12. |
| #16 | [[Feature] SOS countdown, result and Test SOS](https://github.com/SumukhaK/simple-phone-elderly/issues/16) | `feature/16-sos` | Blocked by: #4, #11, #12. |
| #17 | [[Feature] Manual check-in and observer delivery status](https://github.com/SumukhaK/simple-phone-elderly/issues/17) | `feature/17-manual-checkin` | Blocked by: #6, #11, #12. |
| #18 | [[Feature] Apps allowlist via <queries> launcher intent](https://github.com/SumukhaK/simple-phone-elderly/issues/18) | `feature/18-apps` | Blocked by: #11, #12. |
| #19 | [[Feature] Caregiver PIN gate, caregiver home and permission checklist](https://github.com/SumukhaK/simple-phone-elderly/issues/19) | `feature/19-caregiver` | Blocked by: #5, #10, #11, #12. |
| #20 | [[Feature] Setup wizard](https://github.com/SumukhaK/simple-phone-elderly/issues/20) | `feature/20-setup-wizard` | Blocked by: #5, #10, #11, #12, #19. |
| #21 | [[Feature] Caregiver alerts (local notification + optional SMS)](https://github.com/SumukhaK/simple-phone-elderly/issues/21) | `feature/21-caregiver-alerts` | Blocked by: #3, #11, #19. |
| #22 | [[Quality] Accessibility pass and localization (English + Kannada)](https://github.com/SumukhaK/simple-phone-elderly/issues/22) | `feature/22-accessibility-localization` | Blocked by: #12, #13, #14, #15, #16, #17, #18, #19, #20, #21. |
| #23 | [[CI] Add simple-phone-ci.yml and benchmark regression](https://github.com/SumukhaK/simple-phone-elderly/issues/23) | `upkeep/23-ci` | Blocked by: #9, #12, #22. |
| #24 | [[Release] Update README, API_DOCS, release notes and open release PR](https://github.com/SumukhaK/simple-phone-elderly/issues/24) | `release/24-final` | Blocked by: #23 and all feature issues. |

## Execution order

1. Foundation: #1, #2, #3, #4, #5.
2. SDK additive extensions: #6, #7, #8.
3. App scaffold and data/platform: #9, #10, #11.
4. Features: #12, #13, #14, #15, #16, #17, #18, #19, #20, #21.
5. Quality and CI: #22, #23.
6. Release: #24.

## Final status

All 24 issues are implemented and merged into `develop` through PRs #25-#48:

| Issue | PR | Status |
| --- | --- | --- |
| #1 | #26 | Merged |
| #2 | #27 | Merged |
| #3 | #28 | Merged |
| #4 | #30 | Merged |
| #5 | #29 | Merged |
| #6 | #31 | Merged |
| #7 | #32 | Merged |
| #8 | #34 | Merged |
| #9 | #33, #35 | Merged |
| #10 | #36 | Merged |
| #11 | #37 | Merged |
| #12 | #38 | Merged |
| #13 | #39 | Merged |
| #14 | #40 | Merged |
| #15 | #41 | Merged |
| #16 | #42 | Merged |
| #17 | #43 | Merged |
| #18 | #44 | Merged |
| #19 | #45 | Merged |
| #20 | #46 | Merged |
| #21 | #47 | Merged |
| #22 | #48 | Merged |
| #23 | #25 | Merged |
| #24 | release PR | README, API docs, final status and release PR to `main` |

`simple-phone-ci.yml` runs `jvm`, `build` and `instrumented` (API 34-37) jobs;
all jobs pass on the release PR. The engine benchmark remains SCORE 100.00 on
API 34-37 with Honesty and Cost gates passing (43.0-45.3 wakes/day).

## Engineering rules

- Strict TDD: write a failing test first (Red), implement the minimum to pass (Green), then refactor.
- Karpathy's 4 skills: think before coding; simplicity first; surgical changes; goal-driven execution.
- Lauren Tan's inverted trust pyramid: maximum weight on static types, compile-time guarantees, contract tests, and fast deterministic JVM tests; emulator tests are the final check, not the first.
- SOLID and Clean Architecture: `simple-phone` UI -> domain/use cases -> `simple-phone-core`/`core` interfaces; `core` and `simple-phone-core` have zero Android imports.
- One issue per PR; branch naming `feature/<issue>-<short-name>`, `bugfix/<issue>-<short-name>`, `upkeep/<issue>-<short-name>`.
- Worker implements and runs local JVM tasks only; Reviewer checks SOLID, Karpathy's 4 skills, `SYSTEM_DESIGN.md`, `UI_UX_DESIGN.md`, and TDD coverage; merge only after GitHub Actions CI passes.
- Never run local Android emulators; CI runs API 34-37 headless emulators.

## Architecture decision: no Room/KSP in MVP

KSP 2.3.16 (the latest available) depends on Kotlin 2.3.20, while this repository uses Kotlin 2.4.21. There is no KSP release for Kotlin 2.4.21. To keep the build reproducible and avoid a toolchain mismatch, the MVP uses DataStore Preferences + `kotlinx.serialization` JSON for local persistence instead of Room. The pure domain remains in `simple-phone-core`; the data layer is behind repository interfaces so Room can be introduced later without changing the domain or UI. This decision is recorded as ADR-011 in `docs/SYSTEM_DESIGN.md`.

## Full issue descriptions

### #1 — [Foundation] Create simple-phone-core module and pure domain models

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/1

## Objective

Add the `simple-phone-core/` Kotlin/JVM module with immutable domain models and zero Android imports, and include it in `settings.gradle.kts`.

## Context & Architectural References

- `docs/PRD.md` section 6 (MVP scope), section 7 (FR-01..FR-24), section 8 (NFR-13, NFR-14)
- `docs/SYSTEM_DESIGN.md` section 3.1-3.2 (module boundaries, dependency rule), section 4.1 (domain models)
- `docs/UI_UX_DESIGN.md` section 3 (status mapping), section 4 (screen inventory)

## Strict Scope

- Create `simple-phone-core/build.gradle.kts`: Kotlin/JVM, JDK 17, `implementation(project(":core"))`, `kotlinx-serialization-json:1.13.0`, `kotlinx-coroutines-core:1.11.0`, JUnit 4, `kotlinx-coroutines-test:1.11.0`, `turbine:1.2.1`.
- Create `src/main/kotlin/dev/sumukh/simplephone/core/Model.kt` with: `ProtectionState`, `ProtectionSnapshot`, `Contact`, `AllowedApp`, `CaregiverSettings`, `CheckInRecord`, `CheckInSource`, `SosState` (sealed interface), `AlertKind`, `AlertEvent`, `AlertDecision`, `SetupStep`, `SetupState`, `OemStep`, `DeviceProfile`.
- Annotate models that cross the DataStore boundary with `@Serializable`; keep `ProtectionState` and `SosState` serializable or provide DTOs in the data layer.
- Add `include(":simple-phone-core")` to `settings.gradle.kts`.
- Add `ModelTest.kt` covering defaults, invariants, and serialization round-trips.

## Out of Scope

- No Android imports in `simple-phone-core`.
- No UI, no SDK changes, no Room/KSP.
- Do not modify `core/` or `hourly-sdk/`.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone-core:test` passes.
- [ ] `./gradlew :simple-phone-core:detekt :simple-phone-core:ktlintCheck` passes.
- [ ] No Android framework imports in `simple-phone-core` (verify with `grep`).
- [ ] GitHub Actions CI is green.

## Dependencies

- None (first issue).

## Suggested branch

`feature/1-simple-phone-core-models`

---

### #2 — [Domain] Implement ProtectionStateMapper and plain-language reason mapping

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/2

## Objective

Implement the pure mapping from engine `Health` and reasons to `ProtectionSnapshot`, enforcing that `PROTECTED` is shown only when `health == PROTECTED` and the reason list is empty, and map engine reasons to parent/caregiver copy with fix actions.

## Context & Architectural References

- `docs/PRD.md` section 7 (FR-11, FR-12), section 8 (NFR-06)
- `docs/SYSTEM_DESIGN.md` section 4.1 (domain models), section 6.4 (health state transitions), section 7.1 (truthful reporting)
- `docs/UI_UX_DESIGN.md` section 3 (status mapping and copy), section 3.1 (plain-language reason mapping)

## Strict Scope

- Create `ProtectionStateMapper.kt` in `simple-phone-core` with `map(health: Health, reasons: List<String>, lastCheckInAt: Long?, nextExpectedAt: Long?, foregroundServiceRunning: Boolean, observedAt: Long): ProtectionSnapshot`.
- Enforce: `PROTECTED` only when `health == Health.PROTECTED && reasons.isEmpty()`; otherwise map to `DEGRADED`/`UNKNOWN`/`UNSUPPORTED` truthfully.
- Create `ReasonCopy.kt` with `ReasonCopy(parentText, caregiverText, fixAction)` and `FixAction` enum (`OPEN_BATTERY_SETTINGS`, `OPEN_EXACT_ALARM_SETTINGS`, `OPEN_APP_INFO`, `OPEN_APP`, `RE_RUN_PERMISSIONS`, `CHECK_AGAIN`, `LEARN_MORE`, `NONE`).
- Map every reason produced by `core/Strategy.assess` (see `docs/UI_UX_DESIGN.md` section 3.1) and provide a safe fallback for unknown reasons.
- Add `ProtectionStateMapperTest.kt` covering all `Strategy.assess` outputs for API 34-37, all reasons, empty reasons, and the no-false-PROTECTED invariant.

## Out of Scope

- No UI, no Android imports, no SDK changes.
- Do not change `core/Strategy.kt`.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone-core:test` passes.
- [ ] Contract test proves no false `PROTECTED` for any degraded/unknown/unsupported input.
- [ ] `./gradlew :simple-phone-core:detekt :simple-phone-core:ktlintCheck` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #1.

## Suggested branch

`feature/2-protection-state-mapper`

---

### #3 — [Domain] Implement AlertPolicy with transition, debounce and cooldown

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/3

## Objective

Implement the pure caregiver alert policy that decides when a health transition, reason change, missed check-in, SOS, or test event should notify the caregiver, with cooldown/debounce and no false alerts.

## Context & Architectural References

- `docs/PRD.md` section 7 (FR-15), section 8 (NFR-06, NFR-10)
- `docs/SYSTEM_DESIGN.md` section 6.5 (caregiver alert policy), section 7.1 (truthful reporting)
- `docs/UI_UX_DESIGN.md` section 3 (status mapping), section 7.7 (offline and error states)

## Strict Scope

- Create `AlertPolicy.kt` in `simple-phone-core` with `evaluate(previous: ProtectionSnapshot?, current: ProtectionSnapshot, lastAlert: AlertEvent?, now: Long, cooldownMinutes: Int, notifyOnRecovery: Boolean): AlertDecision`.
- Notify on transition into `DEGRADED` or `UNKNOWN` from `PROTECTED` or from a different reason set; notify on missed check-in; notify on SOS; notify on TEST; respect cooldown for unchanged states.
- Never notify on `PROTECTED` unless `notifyOnRecovery` is true; never notify on `UNSUPPORTED` unless explicitly requested.
- Add `AlertPolicyTest.kt` covering: PROTECTED->DEGRADED, DEGRADED reason change, unchanged state within cooldown, cooldown expiry, UNKNOWN, missed check-in, SOS, TEST, recovery opt-in, no alert on PROTECTED.

## Out of Scope

- No notification/SMS delivery, no Android imports, no UI.
- Do not implement retry queues or backend push.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone-core:test` passes.
- [ ] `./gradlew :simple-phone-core:detekt :simple-phone-core:ktlintCheck` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #1, #2.

## Suggested branch

`feature/3-alert-policy`

---

### #4 — [Domain] Implement SosStateMachine

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/4

## Objective

Implement the pure SOS state machine covering the 5-second countdown, cancel, call, SMS, completion, failure, test mode, and process-death resume.

## Context & Architectural References

- `docs/PRD.md` section 5.6 (SOS journey), section 7 (FR-07, FR-08, FR-21)
- `docs/SYSTEM_DESIGN.md` section 4.1 (`SosState`), section 6.6 (SOS sequence), section 7.3 (SOS safeguards)
- `docs/UI_UX_DESIGN.md` section 6.6-6.7 (SOS wireframes), section 7.6 (SOS interaction), section 8 (haptics/audio)

## Strict Scope

- Create `SosStateMachine.kt` in `simple-phone-core` with transitions: `start(testMode)`, `tick(state)`, `cancel(state)`, `onCallStarted(contact)`, `onCallFailed(reason)`, `onSmsSent(contacts, locationIncluded)`, `onCompleted(callAttempted, smsAttempted)`, `onFailed(reason)`, `resume(state)`.
- Countdown starts at 5 seconds and decrements to 0; cancel at any point produces `Cancelled` and no dispatch; test mode never dispatches real actions.
- Add `SosStateMachineTest.kt` covering countdown 5->0, cancel at each step, test mode, completion, call/SMS failure, and resume after process death.

## Out of Scope

- No actual call/SMS/location, no Android imports, no UI.
- No automatic escalation to multiple contacts without user visibility.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone-core:test` passes.
- [ ] `./gradlew :simple-phone-core:detekt :simple-phone-core:ktlintCheck` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #1.

## Suggested branch

`feature/4-sos-state-machine`

---

### #5 — [Domain] Implement SetupValidator, CheckInPolicy and Pbkdf2PinHasher

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/5

## Objective

Implement pure validation for setup inputs, the check-in due/manual policy, and a PBKDF2WithHmacSHA256 PIN hasher with salted hashes and constant-time verification.

## Context & Architectural References

- `docs/PRD.md` section 5.1 (setup journey), section 7 (FR-09, FR-13, FR-14)
- `docs/SYSTEM_DESIGN.md` section 4.1 (domain models), section 6.3 (manual check-in), section 6.7 (setup orchestration), section 7.4 (privacy/permissions)
- `docs/UI_UX_DESIGN.md` section 6.10 (PIN gate), section 7.5 (PIN and caregiver session)

## Strict Scope

- Create `SetupValidator.kt`: validate contacts (at least 1 emergency contact, at most 5 favourites, non-empty phone number), allowed apps (at most 6, unique package names), PIN (4-6 digits), observer URL (https:// or http://127.0.0.1/localhost only), emergency number (non-empty, digits/+), language tag.
- Create `CheckInPolicy.kt`: `isDue(lastCheckInAt, now, intervalMs, toleranceMs, statusChanged): Boolean`; `manualCheckInSource()`; `deliveryStatus(observerReached: Boolean)`.
- Create `PinHasher.kt`: `interface PinHasher { fun hash(pin: String): PinHash; fun verify(pin: String, hash: PinHash): Boolean }` and `Pbkdf2PinHasher(iterations = 120_000, keyLength = 256)` using `PBKDF2WithHmacSHA256`, random 16-byte salt, constant-time comparison.
- Add `SetupValidatorTest.kt`, `CheckInPolicyTest.kt`, `PinHasherTest.kt` covering valid/invalid inputs, hash/verify, wrong PIN, different salts, invalid PIN, and timing-safe comparison.

## Out of Scope

- No Android imports, no DataStore, no UI.
- Do not use plaintext PIN storage or weak hashes (MD5/SHA-1).

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone-core:test` passes.
- [ ] `./gradlew :simple-phone-core:detekt :simple-phone-core:ktlintCheck` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #1.

## Suggested branch

`feature/5-setup-checkin-pin`

---

### #6 — [SDK] Add HourlyManager.checkInNow() and pure CheckInPolicy

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/6

## Objective

Add an additive `HourlyManager.checkInNow(source)` method that forces a manual check-in regardless of the duty gate, and extract the due-check logic into a pure `core` policy with tests. Preserve E5 behavior and the existing API.

## Context & Architectural References

- `docs/PRD.md` section 7 (FR-09, FR-10), section 10.2 (manual check-in assumption)
- `docs/SYSTEM_DESIGN.md` section 3.5 (SDK integration and additive extensions), section 6.3 (manual check-in sequence)
- `docs/UI_UX_DESIGN.md` section 6.8 (I'm OK confirmation), section 7.7 (offline states)

## Strict Scope

- Add `core/src/main/kotlin/dev/sumukh/hourly/core/CheckInPolicy.kt` with `shouldCheckIn(lastCheckInAt, now, intervalMs, toleranceMs, statusChanged): Boolean` matching the current `Engine` due gate.
- Add `core/src/test/kotlin/dev/sumukh/hourly/core/CheckInPolicyTest.kt` covering never checked in, due, not due, status changed, and tolerance boundary.
- Update `hourly-sdk/.../Engine.kt` to use `CheckInPolicy.shouldCheckIn` for the existing due gate (no behavior change) and add `forceCheckIn(context, source): Boolean` that calls `ObserverClient.checkin` and updates `StateStore.lastCheckinAt` on success; never throws.
- Add `HourlyManager.checkInNow(source: String = "manual"): Boolean`.
- Document `checkInNow` in `API_DOCS.md`.
- Do not modify `Strategy.kt`, `Baselines.kt`, `VersionRules.kt`, `Model.kt`, or `StrategyContractTest.kt`.

## Out of Scope

- No UI, no app changes, no E5 strategy changes.
- Do not change the existing `wakeNow` behavior.

## Definition of Done (DoD)

- [ ] `./gradlew :core:test` passes (existing + new tests).
- [ ] `./gradlew :hourly-sdk:assembleRelease` passes.
- [ ] `./gradlew :hourly-sdk:testDebugUnitTest` passes if unit tests are added.
- [ ] GitHub Actions CI is green; E5 benchmark unchanged.

## Dependencies

- Blocked by: #5 (CheckInPolicy contract).

## Suggested branch

`feature/6-sdk-check-in-now`

---

### #7 — [SDK] Add HourlyManager health listener

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/7

## Objective

Add an additive listener API so the app can observe health and check-in changes without polling, while keeping the SDK free of coroutines/Flow dependencies.

## Context & Architectural References

- `docs/PRD.md` section 7 (FR-11, FR-12)
- `docs/SYSTEM_DESIGN.md` section 3.5 (SDK integration and additive extensions), section 6.2 (hourly wake sequence)
- `docs/UI_UX_DESIGN.md` section 3 (status mapping), section 7.8 (focus and reading order)

## Strict Scope

- Add `hourly-sdk/.../HealthListener.kt`: `fun interface HealthListener { fun onHealthChanged(health: Health, reasons: List<String>, lastCheckinAt: Long, fgsRunning: Boolean) }`.
- Add a thread-safe listener registry (for example `CopyOnWriteArrayList`) in `Engine` or a small `HealthListeners` object; notify after `reportStatus` and after a check-in; catch listener exceptions.
- Add `HourlyManager.addHealthListener(listener)` and `HourlyManager.removeHealthListener(listener)`.
- Document the listener API in `API_DOCS.md`.
- Add a JVM unit test for the listener registry (no Android dependencies) and ensure `:hourly-sdk:testDebugUnitTest` runs it.

## Out of Scope

- No Flow/coroutines dependency in `hourly-sdk`.
- No app changes, no E5 strategy changes.

## Definition of Done (DoD)

- [ ] `./gradlew :hourly-sdk:testDebugUnitTest` passes.
- [ ] `./gradlew :hourly-sdk:assembleRelease` passes.
- [ ] `./gradlew :core:test` passes unchanged.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #6 (same SDK area).

## Suggested branch

`feature/7-sdk-health-listener`

---

### #8 — [SDK] Add wasForceStopped probe and EXEMPTED bucket mapping

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/8

## Objective

Expose a truthful force-stop recovery probe on API 35+ and fix the `STANDBY_BUCKET_EXEMPTED` mapping conservatively, without changing the E5 strategy or `PlatformState.forceStopped`.

## Context & Architectural References

- `docs/PRD.md` section 10.2 (force-stop and EXEMPTED assumptions), section 11 (risks)
- `docs/SYSTEM_DESIGN.md` section 3.5 (additive extensions), section 4.3 (verified Android 14-17 facts), section 4.4 (assumptions)
- `docs/UI_UX_DESIGN.md` section 3 (status mapping), section 7.7 (offline and error states)

## Strict Scope

- Add `core/src/main/kotlin/dev/sumukh/hourly/core/BucketMapping.kt` with `fromValue(value: Int): Bucket`: 5 (`EXEMPTED`) -> `RESTRICTED` (conservative honesty), 10 -> `ACTIVE`, 20 -> `WORKING_SET`, 30 -> `FREQUENT`, 40 -> `RARE`, else -> `RESTRICTED`.
- Add `core/src/test/kotlin/dev/sumukh/hourly/core/BucketMappingTest.kt` covering 5, 10, 20, 30, 40, 45, 50, and unknown values.
- Update `hourly-sdk/.../PlatformProbe.kt` to use `BucketMapping.fromValue(bucketValue)`; keep `forceStopped = false` (do not change engine truth).
- Add `HourlyManager.wasForceStopped(): Boolean`: API 35+ only, uses `ActivityManager.getHistoricalProcessStartReasons(0).firstOrNull()?.wasForceStopped() == true`; returns false below API 35 or on any exception; no new permission.
- Document `wasForceStopped` and the bucket mapping in `API_DOCS.md`.

## Out of Scope

- Do not change `Strategy.assess`, `Baselines`, or `PlatformState.forceStopped`.
- No app UI changes in this issue.

## Definition of Done (DoD)

- [ ] `./gradlew :core:test` passes (existing + `BucketMappingTest`).
- [ ] `./gradlew :hourly-sdk:assembleRelease` passes.
- [ ] GitHub Actions CI is green; E5 benchmark unchanged.

## Dependencies

- Blocked by: #6, #7 (same SDK area).

## Suggested branch

`feature/8-sdk-force-stop-bucket`

---

### #9 — [App] Scaffold simple-phone module, Compose theme, flat navigation and AppContainer

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/9

## Objective

Create the `simple-phone/` Android application module with Jetpack Compose, the UI/UX theme tokens, flat navigation, manual DI, manifest permissions, and a smoke test.

## Context & Architectural References

- `docs/PRD.md` section 6 (MVP scope), section 8 (NFR-01..NFR-04, NFR-15)
- `docs/SYSTEM_DESIGN.md` section 3.1-3.4 (module boundaries, dependency rule, MVVM/MVI, navigation), section 5 (tech stack), section 7.4 (privacy/permissions)
- `docs/UI_UX_DESIGN.md` section 2 (visual design system), section 5 (navigation graph), section 12 (Compose design tokens)

## Strict Scope

- Create `simple-phone/build.gradle.kts`: AGP application, Compose plugin 2.4.21, serialization plugin 2.4.21, compileSdk/targetSdk 37, minSdk 26, applicationId `dev.sumukh.simplephone`, Compose BOM 2026.12.00, Material3, Activity Compose 1.13.1, Lifecycle 2.11.1, DataStore 1.3.0, Coroutines 1.11.0, Serialization 1.13.0, `:simple-phone-core`, `:hourly-sdk`, JUnit 4, coroutines-test, turbine, Compose UI test, AndroidX test runner/rules 1.7.0, ext junit 1.3.0.
- Create `simple-phone/src/main/AndroidManifest.xml`: permissions `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `INTERNET`, `ACCESS_NETWORK_STATE`, `CALL_PHONE`, `SEND_SMS`, `READ_CONTACTS`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`; `<queries>` with `MAIN`/`LAUNCHER`; `allowBackup=false`; network security config allowing cleartext only for localhost/debug; no `QUERY_ALL_PACKAGES`, `READ_SMS`, `USE_EXACT_ALARM`, or `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- Create `SimplePhoneApp.kt`, `MainActivity.kt`, `di/AppContainer.kt`, `ui/theme/{Color,Type,Dimens,Theme}.kt`, `ui/navigation/Screen.kt`, `ui/navigation/SimplePhoneNavHost.kt`.
- Create initial `res/values/strings.xml`, `res/values-kn/strings.xml`, `res/xml/network_security_config.xml`, and a simple launcher icon.
- Add `include(":simple-phone")` to `settings.gradle.kts`.
- Add `ThemeContrastTest.kt` (WCAG formula, all token pairs >= 7:1), `NavigationTest.kt` (flat back behavior), and a Compose smoke test.

## Out of Scope

- No feature screens beyond a placeholder Home; no data layer; no SDK adapter.
- Do not add Room/KSP or Play Services.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:assembleDebug` passes.
- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose smoke test passes.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #1, #2, #6, #7, #8.

## Suggested branch

`feature/9-app-scaffold`

---

### #10 — [Data] Implement DataStore settings and JSON local stores

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/10

## Objective

Persist settings, PIN hash, contacts, allowed apps, check-ins, alert events and health events locally using DataStore Preferences + kotlinx.serialization. Do not use Room/KSP because KSP 2.3.16 targets Kotlin 2.3.20 and does not match Kotlin 2.4.21.

## Context & Architectural References

- `docs/PRD.md` section 7 (FR-09, FR-13, FR-14, FR-22), section 8 (NFR-07, NFR-10, NFR-11)
- `docs/SYSTEM_DESIGN.md` section 4.2 (persistence), section 5.3 (data stack), section 8.3 (dependency inversion)
- `docs/UI_UX_DESIGN.md` section 7.7 (offline and error states)

## Strict Scope

- Create `data/local/SettingsStore.kt` using DataStore Preferences: languageTag, fontScale, emergencyNumber, observerUrl, caregiverAlertSmsEnabled, caregiverPhoneNumber, alertCooldownMinutes, setupCompleted, pinSalt, pinHash, pinIterations, caregiverLockoutUntil, lastForceStopNoticeAt; Flow + suspend setters.
- Create `data/local/LocalStore.kt` using DataStore Preferences with JSON strings for contacts, allowedApps, checkIns, alertEvents, healthEvents; `@Serializable` DTOs; Flow + suspend.
- Create repository interfaces in `simple-phone-core` (or `simple-phone/domain`) and implementations in `simple-phone/data/repository`: `SettingsRepository`, `ContactRepository`, `AllowedAppRepository`, `CheckInRepository`, `AlertRepository`, `HealthEventRepository`.
- Add JVM tests for serialization round-trips and settings defaults; use `PreferenceDataStoreFactory` with a temp file where possible.
- Document the Room/KSP trade-off in `docs/SYSTEM_DESIGN.md` (ADR-011) and `docs/ISSUES.md`.

## Out of Scope

- No UI, no Room/KSP, no cloud sync.
- Do not store PIN in plaintext; store salt + hash + iterations only.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #9.

## Suggested branch

`feature/10-data-store`

---

### #11 — [Platform] Implement HourlyManagerAdapter and platform gateways

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/11

## Objective

Wrap the Hourly Check-in SDK and Android platform APIs behind testable interfaces: calls, SMS, contacts, one-shot location, app launching, notifications and caregiver SMS alerts.

## Context & Architectural References

- `docs/PRD.md` section 7 (FR-04, FR-05, FR-07, FR-08, FR-09, FR-10, FR-15, FR-16)
- `docs/SYSTEM_DESIGN.md` section 3.5 (SDK integration), section 6.1 (component responsibilities), section 7.4 (privacy/permissions), section 8.3 (dependency inversion)
- `docs/UI_UX_DESIGN.md` section 7.7 (offline and error states), section 8 (haptics/audio)

## Strict Scope

- Create `data/platform/HourlyManagerAdapter.kt` wrapping `HourlyManager`: start, stop, wakeNow, checkInNow, health, reasons, lastCheckinAt, isForegroundServiceRunning, setObserverBaseUrl, addHealthListener, removeHealthListener, wasForceStopped.
- Create `CallGateway` (`ACTION_CALL` with `CALL_PHONE`; fallback `ACTION_DIAL`), `SmsGateway` (`SmsManager` with `SEND_SMS`; fallback `ACTION_SENDTO`), `ContactsGateway` (`ContactsContract` with `READ_CONTACTS`; manual fallback), `LocationGateway` (one-shot `LocationManager`; timeout; optional), `AppLauncher` (`PackageManager.queryIntentActivities` with MAIN/LAUNCHER; launch), `NotificationAlertSender`, `SmsAlertSender`.
- Define gateway interfaces in `simple-phone-core` or `simple-phone/domain`; implementations in `simple-phone/data/platform`.
- Add unit tests with fakes for intent construction, permission fallbacks, and adapter delegation.

## Out of Scope

- No UI, no alert policy changes, no `READ_SMS`, no `QUERY_ALL_PACKAGES`.
- Do not use Play Services or FusedLocationProvider.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #6, #7, #8, #10.

## Suggested branch

`feature/11-platform-gateways`

---

### #12 — [Feature] Home screen with status card and six actions

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/12

## Objective

Implement the Home screen with the truthful status card, six 72dp primary actions, a visible Caregiver button, and the Health details screen.

## Context & Architectural References

- `docs/PRD.md` section 5.2 (daily use), section 5.5 (degraded protection), section 7 (FR-02, FR-11, FR-12)
- `docs/SYSTEM_DESIGN.md` section 3.4 (navigation), section 6.4 (health state transitions), section 7.1 (truthful reporting)
- `docs/UI_UX_DESIGN.md` section 2 (visual system), section 3 (status mapping), section 6.1 (Home wireframe), section 6.13 (Health details), section 11.1-11.2 (components)

## Strict Scope

- Create `ui/home/HomeScreen.kt`, `HomeViewModel.kt`, `HomeUiState.kt`, `HomeIntent.kt`.
- Create `ui/components/StatusCard.kt` and `PrimaryActionButton.kt` using the UI/UX tokens: all four states with icon + text + color + border pattern; `liveRegion = Polite`; `PROTECTED` only when `health == PROTECTED && reasons.isEmpty()`.
- Create `ui/health/HealthDetailsScreen.kt` with plain-language reasons and one-tap Fix actions.
- Add `HomeViewModelTest` (JVM with fakes) and Compose UI tests for all four states, six actions, 72dp touch targets, 200% font scale, and TalkBack semantics.

## Out of Scope

- No contacts/messages/SOS implementation; navigation placeholders only.
- No new SDK behavior.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass on the emulator matrix.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #2, #9, #10, #11.

## Suggested branch

`feature/12-home-screen`

---

### #13 — [Feature] Call Family and contacts

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/13

## Objective

Implement the Call Family screen with up to five favourite contacts, one-tap calling with dialer fallback, and caregiver add/remove with confirmation.

## Context & Architectural References

- `docs/PRD.md` section 5.2 (daily use), section 7 (FR-04)
- `docs/SYSTEM_DESIGN.md` section 6.1 (component responsibilities), section 7.2 (accidental-touch protection)
- `docs/UI_UX_DESIGN.md` section 6.2 (Call Family wireframe), section 7.3 (confirmation modals), section 11.5 (ContactButton)

## Strict Scope

- Create `ui/contacts/CallFamilyScreen.kt`, `ContactsViewModel.kt`, and `ContactButton.kt`.
- Implement `ContactUseCases` (list, add, remove, max 5 favourites, 1 emergency contact) using `ContactRepository` and `SetupValidator`.
- Integrate `CallGateway`: `ACTION_CALL` when `CALL_PHONE` is granted, otherwise `ACTION_DIAL`; show a clear fallback label.
- Add ViewModel tests and Compose UI tests for the contact list, call fallback, remove confirmation, and 72dp targets.

## Out of Scope

- No contact sync/cloud, no `READ_SMS`, no contact editing beyond caregiver mode.
- No automatic call escalation.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #11, #12.

## Suggested branch

`feature/13-call-family`

---

### #14 — [Feature] Messages and compose

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/14

## Objective

Implement the Messages screen with recent conversations and a simple compose screen using SMS with a default-app fallback. Do not request `READ_SMS`.

## Context & Architectural References

- `docs/PRD.md` section 5.2 (daily use), section 7 (FR-05)
- `docs/SYSTEM_DESIGN.md` section 7.4 (privacy/permissions)
- `docs/UI_UX_DESIGN.md` section 6.3-6.4 (Messages and Compose wireframes), section 7.1 (tap over swipe)

## Strict Scope

- Create `ui/messages/MessagesScreen.kt`, `ComposeMessageScreen.kt`, `MessagesViewModel.kt`.
- Store recent sent-message history locally (no SMS inbox reading).
- Integrate `SmsGateway`: `SmsManager` when `SEND_SMS` is granted, otherwise `ACTION_SENDTO`; show a clear fallback.
- Add ViewModel tests and Compose UI tests for compose, send fallback, and large text.

## Out of Scope

- No `READ_SMS`, no MMS, no WhatsApp/Telegram client.
- No cloud sync.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #11, #12.

## Suggested branch

`feature/14-messages`

---

### #15 — [Feature] Emergency confirmation

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/15

## Objective

Implement the Emergency screen with a configurable emergency number, a confirmation modal, and a large Call button. No accidental one-tap emergency calls.

## Context & Architectural References

- `docs/PRD.md` section 5.2 (daily use), section 7 (FR-06)
- `docs/SYSTEM_DESIGN.md` section 7.2 (accidental-touch protection)
- `docs/UI_UX_DESIGN.md` section 6.5 (Emergency wireframe), section 7.3 (confirmation modals)

## Strict Scope

- Create `ui/emergency/EmergencyScreen.kt` and `EmergencyViewModel.kt`.
- Read the emergency number from settings (default 112); show a confirmation modal with the number and a large Call button; Cancel returns Home.
- Integrate `CallGateway` with `ACTION_CALL`/`ACTION_DIAL` fallback.
- Add ViewModel tests and Compose UI tests for confirmation, cancel, and call intent.

## Out of Scope

- No automatic emergency detection or fall detection.
- No silent calls.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #11, #12.

## Suggested branch

`feature/15-emergency`

---

### #16 — [Feature] SOS countdown, result and Test SOS

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/16

## Objective

Implement the 5-second SOS countdown with a large Cancel button, call/SMS/location orchestration, result screen, Test SOS, and process-death resume.

## Context & Architectural References

- `docs/PRD.md` section 5.6 (SOS journey), section 7 (FR-07, FR-08, FR-21)
- `docs/SYSTEM_DESIGN.md` section 6.6 (SOS sequence), section 7.3 (SOS safeguards)
- `docs/UI_UX_DESIGN.md` section 6.6-6.7 (SOS wireframes), section 7.6 (SOS interaction), section 8 (haptics/audio), section 11.7 (SosCountdown)

## Strict Scope

- Create `ui/sos/SosScreen.kt`, `SosViewModel.kt`, `SosOrchestrator.kt`, and `ui/components/SosCountdown.kt`.
- Use `SosStateMachine`: 5-second countdown, large Cancel, call primary contact, SMS emergency contacts, optional one-shot location, result screen, Test SOS (no real calls/SMS), persist SOS state and resume on restart.
- Add `SosOrchestratorTest` (fakes), `SosViewModelTest`, and Compose UI tests for countdown, cancel, completion, test mode, and 200% font scale.

## Out of Scope

- No automatic escalation to multiple contacts without user visibility.
- No continuous location tracking.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #4, #11, #12.

## Suggested branch

`feature/16-sos`

---

### #17 — [Feature] Manual check-in and observer delivery status

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/17

## Objective

Implement the one-tap I'm OK manual check-in with a local record and truthful observer delivery status.

## Context & Architectural References

- `docs/PRD.md` section 5.3 (manual check-in), section 7 (FR-09)
- `docs/SYSTEM_DESIGN.md` section 6.3 (manual check-in sequence), section 7.1 (truthful reporting)
- `docs/UI_UX_DESIGN.md` section 6.8 (I'm OK confirmation), section 7.7 (offline and error states)

## Strict Scope

- Create `ui/checkin/CheckInScreen.kt`, `CheckInViewModel.kt`, and `ManualCheckInUseCase.kt`.
- Call `HourlyManagerAdapter.checkInNow("manual")`; persist a `CheckInRecord`; show "Saved on this phone" when the observer is unreachable; update the Home status card.
- Add use-case tests, ViewModel tests, and Compose UI tests for confirmation, offline state, and no false delivery claim.

## Out of Scope

- No retry queue (post-MVP).
- Do not claim the family received a check-in when the observer call failed.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #6, #11, #12.

## Suggested branch

`feature/17-manual-checkin`

---

### #18 — [Feature] Apps allowlist via <queries> launcher intent

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/18

## Objective

Implement the caregiver-approved app grid and allowlist editor using `<queries>` with the launcher intent. Do not use `QUERY_ALL_PACKAGES`.

## Context & Architectural References

- `docs/PRD.md` section 5.2 (daily use), section 7 (FR-03)
- `docs/SYSTEM_DESIGN.md` section 5.4 (app discovery), section 7.4 (privacy/permissions)
- `docs/UI_UX_DESIGN.md` section 6.9 (Apps wireframe), section 11.6 (AppTile)

## Strict Scope

- Create `ui/apps/AppsScreen.kt`, `AppsViewModel.kt`, and `ui/components/AppTile.kt`.
- Use `AppLauncher` (`PackageManager.queryIntentActivities` with MAIN/LAUNCHER) to list launchable apps; allowlist max 6; launch app.
- Add ViewModel tests and Compose UI tests for the grid, launch intent, and manifest check that `QUERY_ALL_PACKAGES` is absent.

## Out of Scope

- No app drawer, no app installation, no `QUERY_ALL_PACKAGES`.
- No app usage analytics.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #11, #12.

## Suggested branch

`feature/18-apps`

---

### #19 — [Feature] Caregiver PIN gate, caregiver home and permission checklist

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/19

## Objective

Implement the PIN-protected caregiver area: PIN gate with lockout and auto-lock, caregiver home with health details, permission checklist with fix actions, and stop check-in confirmation.

## Context & Architectural References

- `docs/PRD.md` section 5.7 (caregiver review), section 7 (FR-10, FR-13, FR-14, FR-21)
- `docs/SYSTEM_DESIGN.md` section 6.1 (component responsibilities), section 7.2 (accidental-touch protection)
- `docs/UI_UX_DESIGN.md` section 6.10-6.11 (PIN gate and caregiver home), section 7.3 (confirmation modals), section 7.5 (PIN and caregiver session), section 11.4 (PinKeypad), section 11.9 (PermissionRow)

## Strict Scope

- Create `ui/caregiver/CaregiverPinScreen.kt`, `CaregiverHomeScreen.kt`, `CaregiverViewModel.kt`, `ui/components/PinKeypad.kt`, and `PermissionRow.kt`.
- PIN gate: 4-6 digits, PBKDF2 verify, 3 failed attempts -> 30-second lockout, auto-lock after 2 minutes or on background.
- Caregiver home: health state and exact reasons, last check-in, next expected, FGS state, permission checklist with Fix actions, contacts/apps/alerts navigation, Test alert, Test SOS, Stop check-in (confirmation).
- Add ViewModel tests and Compose UI tests for PIN success/failure/lockout, auto-lock, stop confirmation, and permission fix actions.

## Out of Scope

- No remote caregiver management, no cloud account.
- No plaintext PIN storage.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #5, #10, #11, #12.

## Suggested branch

`feature/19-caregiver`

---

### #20 — [Feature] Setup wizard

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/20

## Objective

Implement the linear caregiver setup wizard from Welcome to Done, including language, permissions, contacts, allowed apps, PIN, check-in, verify, and default home role.

## Context & Architectural References

- `docs/PRD.md` section 5.1 (first-time setup), section 7 (FR-01, FR-13)
- `docs/SYSTEM_DESIGN.md` section 6.7 (setup orchestration), section 7.2 (accidental-touch protection)
- `docs/UI_UX_DESIGN.md` section 6.12 (Setup permissions wireframe), section 7.4 (back behavior)

## Strict Scope

- Create `ui/setup/SetupScreen.kt`, `SetupViewModel.kt`, and the `SetupStep` state machine.
- Steps: Welcome, Language, Permissions, Contacts, Apps, PIN, Check-in, Verify, Done.
- Request permissions via `rememberLauncherForActivityResult`; request `RoleManager.ROLE_HOME` on API 29+; run a final health check; require explicit acknowledgement for `DEGRADED`.
- Add `SetupViewModelTest` and Compose UI tests for step navigation, validation, final health check, and 200% font scale.

## Out of Scope

- No backup/restore, no remote setup.
- Do not hide a `DEGRADED` state behind a Done button.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #5, #10, #11, #12, #19.

## Suggested branch

`feature/20-setup-wizard`

---

### #21 — [Feature] Caregiver alerts (local notification + optional SMS)

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/21

## Objective

Implement caregiver alerts on health degradation, unknown state, missed check-in, SOS, and test events, with debounce/cooldown, local notification, optional SMS, and a test alert.

## Context & Architectural References

- `docs/PRD.md` section 5.5 (degraded protection), section 7 (FR-15, FR-16, FR-21)
- `docs/SYSTEM_DESIGN.md` section 6.5 (caregiver alert policy), section 7.1 (truthful reporting)
- `docs/UI_UX_DESIGN.md` section 7.7 (offline and error states), section 8 (haptics/audio)

## Strict Scope

- Create `data/platform/NotificationAlertSender.kt`, `SmsAlertSender.kt`, and `AlertDispatcher.kt`.
- Create the high-importance `caregiver_alerts` notification channel; optional SMS to the caregiver; integrate `AlertPolicy`; persist `AlertEvent`; implement Test alert.
- Add `AlertDispatcherTest` with fakes and a Compose UI test for the test alert.

## Out of Scope

- No FCM/push, no backend, no analytics.
- Do not send personal data in alerts beyond state and reason.

## Definition of Done (DoD)

- [ ] `./gradlew :simple-phone:testDebugUnitTest` passes.
- [ ] Compose UI tests pass.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck :simple-phone:lintDebug` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #3, #11, #19.

## Suggested branch

`feature/21-caregiver-alerts`

---

### #22 — [Quality] Accessibility pass and localization (English + Kannada)

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/22

## Objective

Complete the accessibility and localization pass for the MVP: TalkBack semantics, 200% font scale, contrast and touch-target tests, and English + Kannada strings.

## Context & Architectural References

- `docs/PRD.md` section 7 (FR-18, FR-19, FR-20), section 8 (NFR-01..NFR-04, NFR-17)
- `docs/SYSTEM_DESIGN.md` section 8.5 (localization and accessibility maintenance)
- `docs/UI_UX_DESIGN.md` section 9 (accessibility checklist), section 10 (localization and copy guidelines)

## Strict Scope

- Audit every screen for TalkBack labels, roles, states, focus order, and live regions.
- Add 200% font-scale Compose tests for Home, SOS countdown, Caregiver home, and Setup permissions.
- Add contrast token tests and touch-target tests (>= 48dp, primary >= 72dp).
- Move all user-facing strings to `res/values/strings.xml` and add `res/values-kn/strings.xml` (Kannada drafts, flagged for native review).
- Run Android Lint `MissingTranslation` and a pseudo-locale build.

## Out of Scope

- No additional languages beyond English + Kannada.
- No read-aloud/TTS.

## Definition of Done (DoD)

- [ ] Accessibility Compose tests pass.
- [ ] `./gradlew :simple-phone:lintDebug` has no missing-translation errors.
- [ ] `./gradlew :simple-phone:detekt :simple-phone:ktlintCheck` passes.
- [ ] GitHub Actions CI is green.

## Dependencies

- Blocked by: #12, #13, #14, #15, #16, #17, #18, #19, #20, #21.

## Suggested branch

`feature/22-accessibility-localization`

---

### #23 — [CI] Add simple-phone-ci.yml and benchmark regression

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/23

## Objective

Add GitHub Actions CI for the new modules and keep the existing engine benchmark at 100.00 with Honesty and Cost gates passing.

## Context & Architectural References

- `docs/PRD.md` section 8 (NFR-05, NFR-16), section 13 (release criteria)
- `docs/SYSTEM_DESIGN.md` section 5.6 (CI/CD), section 9.1 (extending the emulator harness), section 9.3 (acceptance gates)
- `docs/UI_UX_DESIGN.md` section 9.4 (accessibility test plan)

## Strict Scope

- Create `.github/workflows/simple-phone-ci.yml` with jobs: `jvm` (`:core:test`, `:simple-phone-core:test`, `:simple-phone:testDebugUnitTest`, `detekt`, `ktlintCheck`, `lintDebug`), `build` (`:simple-phone:assembleDebug`, `:simple-phone:assembleRelease`, `:hourly-sdk:assembleRelease`), `instrumented` (API 34-37 matrix with `reactivecircus/android-emulator-runner`, `connectedDebugAndroidTest`), and `benchmark-regression` (run the existing engine benchmark or fast subset; fail if SCORE < 100.00 or gates fail).
- Upload test reports and APKs as artifacts.
- Run on push to `develop` and PRs to `develop`/`main`.
- Ensure the workflow generates the Gradle wrapper (9.6.0) and installs platform 37 + build-tools 36.0.0.

## Out of Scope

- No local emulator runs.
- Do not change the existing `benchmark.yml` or `sdk-ci.yml` behavior.

## Definition of Done (DoD)

- [ ] Workflow is green on `develop`.
- [ ] PR checks are required for `develop`.
- [ ] Benchmark regression reports SCORE 100.00 and gates PASS.

## Dependencies

- Blocked by: #9, #12, #22.

## Suggested branch

`upkeep/23-ci`

---

### #24 — [Release] Update README, API_DOCS, release notes and open release PR

**GitHub:** https://github.com/SumukhaK/simple-phone-elderly/issues/24

## Objective

Finalize documentation and open the release PR from `develop` to `main` after all checks pass.

## Context & Architectural References

- `docs/PRD.md` section 13 (release criteria)
- `docs/SYSTEM_DESIGN.md` section 9.3 (acceptance gates)
- `docs/UI_UX_DESIGN.md` section 13 (usability test plan)

## Strict Scope

- Update `README.md` with architecture diagrams, setup instructions, accessibility overview, benchmark results, and release notes.
- Update `API_DOCS.md` with additive SDK methods: `checkInNow`, `addHealthListener`, `removeHealthListener`, `wasForceStopped`, and the `BucketMapping` behavior.
- Update `docs/PRD.md`, `docs/SYSTEM_DESIGN.md`, `docs/UI_UX_DESIGN.md`, and `docs/ISSUES.md` with final status.
- Open the release PR `develop` -> `main`; merge only when all checks pass.

## Out of Scope

- No new features.
- Do not merge with failing checks or open P0/P1 defects.

## Definition of Done (DoD)

- [ ] All CI checks green.
- [ ] Release PR reviewed and merged into `main`.
- [ ] README and API docs updated.

## Dependencies

- Blocked by: #23 and all feature issues.

## Suggested branch

`release/24-final`

---

