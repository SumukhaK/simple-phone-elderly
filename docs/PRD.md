# Product Requirements Document (PRD)

## Simple Phone for Elderly Parents

| Field | Value |
| --- | --- |
| Document | `docs/PRD.md` |
| Version | 1.0 (Phase 1) |
| Date | 2026-12-28 |
| Status | Released (v1.0.0) |
| Product working name | Simple Phone |
| App module / application ID | `simple-phone` / `dev.sumukh.simplephone` |
| Base engine | Hourly Check-in SDK (`core/`, `hourly-sdk/`) in this repository |
| Related documents | `docs/SYSTEM_DESIGN.md`, `docs/UI_UX_DESIGN.md`, `docs/ISSUES.md`, `README.md`, `API_DOCS.md` |
| Target platforms | Android 14-17 (API 34-37); app installs on API 26+ and reports `UNSUPPORTED` below API 34 |

---

## 1. Executive summary

Simple Phone is a default-home launcher and phone shell for an elderly parent, set up once by a family caregiver. It replaces the standard home screen with a small, flat set of large, high-contrast controls: call family, send a message, call emergency services, trigger SOS, check in, and open a small allowlist of apps. Caregiver settings are PIN-protected, the app drawer is hidden, and destructive actions require confirmation.

The product is built on the existing Hourly Check-in engine in this repository. That engine scored **100.00** on the frozen evaluator v5 across Android 14, 15, 16 and 17, with both hard gates passing (Honesty and Cost; 43.0-45.3 wakes per day against a 240/day budget). It combines an `AlarmManager` chain, a chained `WorkManager` fallback at the duty interval + 5 s (65 s in the compressed benchmark where 1 real minute = 1 duty hour), a `dataSync` foreground service that holds the process when allowed, a boot receiver, and an outside HTTP observer. It reports one of four truthful health states: `PROTECTED`, `DEGRADED`, `UNKNOWN`, `UNSUPPORTED`.

The product exists because senior launchers and safety check-in apps each solve half of the problem:

- Senior launchers make the phone usable, but they do not tell the family when the phone's protection has silently stopped.
- Check-in services tell the family when a check-in is missed, but they do not simplify the phone or prevent accidental changes.

Simple Phone combines both, and it does not promise "always works". It shows the parent and caregiver exactly what is protected, what is degraded, and what is unknown.

---

## 2. Problem statement

### 2.1 The parent's phone problem

An elderly parent who is not comfortable with smartphones can be locked out of their own phone by ordinary Android behaviour:

- Tapping an advertisement can install apps. One reported case: a 90-year-old's phone gained 23 solitaire apps in four days (`app-ideas.md`, citing r/Android, November 2026).
- Families ask how to stop a parent installing apps (`app-ideas.md`, citing r/AndroidQuestions, May 2026).
- A family in India wants a simple phone for an 87-year-old for medicine alarms and calling relatives (`app-ideas.md`, citing r/AndroidQuestions).
- Existing launchers either charge after setup, require extra paid apps for calls and messages, or have gone stale. `app-ideas.md` records these specific complaints for Senior Launcher, Elder Launcher and BIG Launcher.

The parent needs a phone that is calm, predictable, and hard to break by accident. The caregiver needs to set it up once and trust that it stays that way.

### 2.2 The silent check-in problem

A safety check-in app has a duty: "check in every hour". The user installs it once and never opens it again. Android 14-17 ration background work more tightly each year:

- Android 14 denies `SCHEDULE_EXACT_ALARM` by default for most newly installed apps targeting Android 13+ (Android Developers, behavior changes).
- Android 15 caps `dataSync` foreground services at 6 hours per 24 hours and forbids starting a `dataSync` foreground service from a `BOOT_COMPLETED` receiver (Android Developers, behavior changes for apps targeting Android 15+).
- Android 15 cancels pending intents on force stop and keeps the app stopped until the user launches it; `ApplicationStartInfo.wasForceStopped()` is available to detect this after the fact (Android Developers, behavior changes for all apps).
- Android 16 makes jobs running alongside a foreground service count against the job quota (Android Developers, behavior changes for all apps).
- Android 17 can kill apps for exceeding a memory limit and restricts background audio (Android Developers, behavior changes for all apps).
- Phone makers add their own rules. The problem statement in this repository records reported behaviour from Samsung, Xiaomi, OnePlus, Honor, Oppo and Vivo, including sleep after days without opening, permission resets after updates, and Honor flagging frequent `setAlarmClock()` use. These are reported, not verified by us, and must be measured on real devices.

The failure is silent. No crash is reported. The app simply stops doing its job, and the family may believe the parent is protected when they are not. The problem statement records a developer who built an 11-layer recovery stack and still gave up in August 2026 because he could not promise "always" on every phone.

### 2.3 What the existing engine already solves

The Hourly Check-in SDK in this repository is the measured answer to the wake-up half of the problem:

| Property | Current implementation |
| --- | --- |
| Strategy | `Strategy.plan()` in `core/src/main/kotlin/dev/sumukh/hourly/core/Strategy.kt` |
| Wake sources | `BOOT_RECEIVER`, `ALARM`, `WORKMANAGER`, and `FOREGROUND_SERVICE` when allowed |
| Alarm | `setExactAndAllowWhileIdle` when `canScheduleExactAlarms()` is true, otherwise `setAndAllowWhileIdle`; never `setAlarmClock` |
| WorkManager fallback | Chained one-time `CheckinWorker` at `duty.intervalMs + 5_000L` (1 h + 5 s in production defaults; 65 s in the compressed benchmark) |
| Foreground service | `dataSync` service holds the process; `fgsLoopCheckin = false` in E5, so it does not run a second check-in loop; honors `onTimeout` on API 35+ |
| Boot / update / clock | `BootReceiver` re-arms after `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED` |
| Health states | `PROTECTED`, `DEGRADED`, `UNKNOWN`, `UNSUPPORTED` |
| Honesty | `PROTECTED` only when the reason list is empty; `DEGRADED` on restricted bucket, background restriction, Doze, missing battery exemption, exact alarms not allowed, FGS timeout, fingerprint change, or overdue check-in; `UNKNOWN` on force stop in the core contract (the current Android probe cannot observe force stop while not running; see section 10.2); `UNSUPPORTED` below API 34 |
| Cost | E5 measured 43.0-45.3 wakes/day against the 240/day hard gate |
| Outside observer | `ObserverClient` sends `installId`, source, state and reasons over HTTP; no personal data |
| Local state | `StateStore` SharedPreferences (`hourly`); random install ID; no personal data |

The engine is deliberately honest about what it cannot do. It cannot wake a force-stopped app. It cannot see a phone maker's private autostart setting. It reports `DEGRADED` (and the core contract defines `UNKNOWN` for force stop) instead of claiming `PROTECTED`. The current Android probe cannot observe force stop while the app is not running, so the outside observer is the detection path when the app cannot run.

### 2.4 The gap this product fills

The engine has no UI. It is a library (`hourly-sdk/`) with a minimal `sample/` host. The existing `app/` module is a benchmark reference app, not a senior phone. The gap is a complete, accessible, caregiver-set-up phone shell that:

1. Makes the phone simple and hard to break by accident.
2. Starts, monitors and surfaces the hourly check-in engine truthfully.
3. Turns engine health changes into plain-language guidance for the parent and alerts for the caregiver.
4. Never hides a lost protection behind a green screen.

---

## 3. Market and prior-art audit

This audit uses the evidence collected in `app-ideas.md` (checked 25 December 2026) and official product pages fetched on 28 December 2026. Where a claim is an engineering judgement rather than a verified fact, it is marked **[assumption]**.

### 3.1 BIG Launcher

**Verified from the official site (`biglauncher.com/home/en/`, `biglauncher.com/pricing/en/`):**

- Replaces the Android home screen with large, widely spaced buttons and simplified navigation.
- Offers options to hide distracting apps and lock settings.
- One-tap SOS sends the user's location by SMS to chosen contacts and calls a designated person on speakerphone, with a countdown to cancel accidental alerts.
- BIG Phone provides large-photo contacts, one-tap calling, and an easy-to-read call screen and call log.
- BIG SMS provides extra-large text, simple conversation threads, and a large send button.
- US pricing: one app at $3.49/month, $13.99/year or $40.99 once; BIG Apps Suite PREMIUM at $5.99/month, $28.99/year or $79.99 once. Apps have free, non-expiring versions with limits on features such as call-log and message history.

**From `app-ideas.md`:** 1,000,000+ installs, 4.1 stars; several reviewers dislike needing extra paid apps for calls and messages.

**What works:** large targets, simplified navigation, hide-apps and lock-settings options, SOS with a cancel countdown, and a complete phone/SMS surface.

**What fails or is incomplete:** the paid-app split adds cost and complexity; the product is a launcher, not a truthful background-protection monitor. It does not tell the family when Android or an OEM has silently stopped a check-in duty.

### 3.2 BaldPhone

**Verified from the GitHub repository (`github.com/UriahShaulMandel/BaldPhone`) and `app-ideas.md`:**

- Open-source Android launcher designed to make smartphones easier to use, especially for seniors.
- Replaces the standard interface with a larger, simpler, friendlier one.
- The Google Play version lacks the Recent Calls feature; a separate beta APK is for testing.
- `app-ideas.md` records the last update as May 2024.

**What works:** open source, no ads or subscription, large simple interface, community translations.

**What fails or is incomplete:** maintenance cadence is slow relative to annual Android releases; it does not include a measured, truthful hourly check-in engine or an outside observer. A launcher alone cannot detect a force stop or an OEM battery kill.

### 3.3 Oscar Senior

**Verified from `oscarsenior.com/platform` and `wiki.oscarsenior.com/en/getting-started`:**

- Connected care platform for older adults, families and professional caregivers.
- Senior-friendly design with a simple interface, large clear controls and minimal complexity.
- Supports video calls, messaging, remote care, call requests, contacts, schedules and medication reminders.
- Care organizations use Oscar Enterprise to manage client accounts, settings, apps, requests, messages, devices, calls and activity statistics; managers can control operator access and remotely log in to devices.
- Clients and family members use the Oscar Family app.

**What works:** a complete, caregiver-managed experience with remote configuration and a family app; strong fit for care organizations.

**What fails or is incomplete for our use case:** it is a platform with accounts, management and likely recurring cost; the official pages do not describe an offline, no-account, truthful Android background-protection engine. A family that wants a one-time local setup with no cloud dependency is not the primary target.

### 3.4 Snug Safety

**Verified from `snugsafe.com/how-snug-works-for-people-who-live-alone` and `snugsafe.com/for-emergency-contacts`:**

- Daily check-in app for people who live alone.
- The user sets a check-in deadline and adds emergency contacts; each day they tap a green button to confirm they are okay.
- Contacts can be notified only when a check-in is missed, or also when a check-in succeeds.
- Free plan: if the deadline is missed, contacts get a text 15 minutes later with the user's last known location.
- Dispatch plan: a dispatcher calls the user after 10 minutes; if there is no answer, they call emergency contacts and may request a wellness check.
- If a missed check-in was a false alarm, the user must check in through the app to notify contacts and reset alerts.

**What works:** a clear dead-man switch, a simple daily action, escalation to humans, and an explicit false-alarm reset.

**What fails or is incomplete for our use case:** it is a separate app on top of the normal phone, not a simplified phone shell. It depends on the user opening the app and tapping; it does not solve accidental app installs, confusing navigation, or settings changes. Its daily cadence is also coarser than the hourly duty in this repository.

### 3.5 Senior Launcher and Elder Launcher

**From `app-ideas.md` (checked 25 December 2026):**

- Senior Launcher (`com.eldo.launcher`): 100,000+ installs, 3.7 stars. Reviewers say payment is only mentioned after the whole setup, and one paid and still saw ads.
- Elder Launcher (`xyz.arjunsinh.elderlauncher`): 50,000+ installs, 4.4 stars. The code (`github.com/itsarjunsinh/elder_launcher`) was last updated in July 2022. Users ask for Android 15 support, missed-call and message alerts, and a way to lock the app list.

**What works:** simple launchers are wanted and can be well liked when they are free and clear.

**What fails or is incomplete:** surprise paywalls and ads destroy trust; stale code misses new Android behaviour; missing call/message alerts and app-list locking are recurring requests.

### 3.6 Summary: what works and what fails

| Theme | What works in existing products | What fails in practice | How Simple Phone + Hourly Check-in addresses it |
| --- | --- | --- | --- |
| Home screen | Large buttons, high contrast, hidden app drawer, locked settings (BIG Launcher, BaldPhone) | Surprise paywalls/ads; stale Android support; extra paid apps for calls/SMS | Free, local, no ads; one flat home screen; calls/SMS built in; current Android 14-17 support |
| Accidental changes | Hide distracting apps, lock settings, confirmation dialogs | A launcher cannot be a hard kiosk without device-owner mode; notification shade and Settings remain reachable | Soft lock: PIN-gated caregiver settings, hidden app drawer, confirmation modals, no hidden gestures; document the kiosk limit honestly |
| Check-in | Daily green-button check-in, missed-check-in alerts, escalation (Snug Safety) | Separate app; depends on user opening it; no hourly background reliability; no truthful degraded state | Hourly engine runs in the background; manual "I'm OK" button; health banner shows `PROTECTED`/`DEGRADED`/`UNKNOWN`/`UNSUPPORTED` |
| Caregiver visibility | Family app, remote management, alerts (Oscar Senior, Snug Safety) | Accounts/cloud dependency; no local-only option; no measured Android 14-17 wake reliability | Local-first caregiver setup and PIN; optional HTTP observer; no account; no personal data leaves the phone |
| Honesty | Some apps show a status | False sense of security when background execution is killed; "always works" claims | Never show `PROTECTED` when the engine reports otherwise; plain-language reasons; outside observer for silence; no "always" promise |
| SOS | One-tap SOS with countdown and location SMS (BIG Launcher) | Accidental triggers; permission gaps; no clear escalation state | 5-second countdown with large Cancel; explicit permission consent; call + SMS escalation; test mode |

### 3.7 Why the combination solves the failures

1. **The launcher removes the accidental-change failure.** A flat home screen, hidden app drawer, PIN-gated settings and confirmation modals address the "23 solitaire apps in four days" and "stop installing apps" complaints. Because Android does not allow a hard kiosk without device-owner mode (which the problem statement forbids), the product is honest about being a soft lock and adds caregiver guidance for Family Link or OEM parental controls where a harder lock is needed.
2. **The engine removes the silent-failure failure.** The hourly check-in is not a UI timer. It is the measured E5 strategy with an alarm chain, a WorkManager fallback, a dataSync FGS when allowed, a boot receiver and an outside observer. It reports `DEGRADED` when protection is lost and `UNKNOWN` when the app cannot know.
3. **The UI makes the truth understandable.** The parent sees a large, plain-language status card ("Protected", "Needs attention", "Unknown", "Not supported") with one-tap fix actions. The caregiver sees the exact reasons and last check-in time. The status is never color-only.
4. **The caregiver loop closes the gap.** When the engine reports `DEGRADED` or `UNKNOWN`, the app notifies the caregiver locally and can send an SMS or call the configured observer. When the app is force-stopped and cannot run, the outside observer detects the silence after the detection window. The product states clearly that force-stop recovery is impossible and detection is the only path.

---

## 4. Personas

### 4.1 Primary persona: The Elderly Parent

| Attribute | Detail |
| --- | --- |
| Age / context | 70-90 years old; lives alone or with a spouse; may have mild vision, hearing or motor decline |
| Digital literacy | Low to moderate; uses the phone mainly for calls and family messages; may tap ads by accident |
| Goals | Call family easily; reach help in an emergency; know the phone is working; avoid confusing screens |
| Frustrations | Small text, crowded icons, accidental app installs, settings changed by mistake, not knowing whether a safety app is working |
| Needs | Large text and targets, high contrast, one-tap call, simple SOS, a clear "I'm OK" button, no hidden gestures, predictable back behaviour |
| Accessibility needs | Dynamic font scaling up to 200%, TalkBack, haptic and audio feedback, color-blind-safe status, reduced motion |
| Success | Can call a family member in at most two taps; can trigger SOS in one tap plus a cancel window; can check in with one tap; never sees a false "Protected" |

### 4.2 Secondary persona: The Family Caregiver

| Attribute | Detail |
| --- | --- |
| Age / context | Adult child or relative, 35-65; may live nearby or abroad; technically comfortable enough to install an app and grant permissions |
| Goals | Set up the parent's phone once; keep the layout stable; know truthfully whether the hourly check-in is working; get alerted when protection is lost |
| Frustrations | Surprise paywalls, ads, accounts, cloud lock-in; apps that claim "always works"; not knowing why a check-in stopped; having to walk the parent through settings |
| Needs | A guided setup wizard, plain-language health reasons, a PIN-protected caregiver screen, test alerts, an optional observer endpoint, no personal data leaving the phone |
| Success | Completes setup in 10 minutes or less; can verify `PROTECTED` before handing over the phone; receives a clear alert when protection is degraded or a check-in is missed; can fix permission issues from the caregiver screen |

### 4.3 Anti-personas (explicitly not the target)

- A user who wants a full smartphone with an app drawer and all notifications.
- A professional care organization that needs multi-client administration, remote device login or billing (Oscar Enterprise territory).
- A user who needs medical monitoring, fall detection, or medication dosing advice.
- A user who expects a hard kiosk that cannot be exited at all (requires device-owner mode, which is out of scope).

---

## 5. User journeys

### 5.1 First-time setup (caregiver)

**Actor:** Family caregiver. **Goal:** hand the parent a working, protected phone.

1. Caregiver installs Simple Phone and opens it. The app explains, in plain language, what it will do and what it will not do ("It cannot wake a force-stopped app; an outside observer can notice silence").
2. Caregiver chooses the parent's language and text size.
3. Caregiver grants the required permissions with an explanation for each:
   - Notifications (`POST_NOTIFICATIONS`, API 33+).
   - Exact alarms (`SCHEDULE_EXACT_ALARM` special access; if denied, the app continues with inexact fallback and reports `DEGRADED`).
   - Battery optimization exemption (the app opens the system settings screen; it does not silently request a restricted permission).
   - Optional: phone calls (`CALL_PHONE`), SMS (`SEND_SMS`), contacts (`READ_CONTACTS`), location (`ACCESS_FINE_LOCATION`/`ACCESS_COARSE_LOCATION`).
4. Caregiver adds at least one emergency contact and up to five favourite contacts.
5. Caregiver chooses up to six allowed apps from the launchable apps list (using a `<queries>` launcher intent; no `QUERY_ALL_PACKAGES`).
6. Caregiver sets a 4-6 digit caregiver PIN.
7. Caregiver starts the hourly check-in and configures the optional observer URL (default `http://127.0.0.1:8787` for local testing; production requires HTTPS).
8. The app runs a setup check and shows the health state. If `PROTECTED`, the caregiver can hand over the phone. If `DEGRADED`, the app lists the exact reasons and offers one-tap fix actions.
9. Caregiver sets Simple Phone as the default home app via `RoleManager.ROLE_HOME` (API 29+; on older APIs, the home settings chooser).
10. Caregiver can send a test caregiver alert to verify the alert path.

**Success:** setup completes in 10 minutes or less; the health card shows `PROTECTED` or a clear, actionable `DEGRADED` list; the parent's home screen is the Simple Phone home.

**Failure handling:** if a permission is denied, setup continues with a clear explanation of what will not work; the app never blocks the parent from making calls or using the phone.

### 5.2 Daily phone use (parent)

**Actor:** Elderly Parent. **Goal:** call family, send a message, or get help.

1. Parent presses the power button and sees the Simple Phone home screen. There is no app drawer and no hidden gesture.
2. The home screen shows six large buttons: **Call Family**, **Messages**, **Emergency (112/911)**, **SOS**, **I'm OK**, and **Apps** (the caregiver allowlist).
3. Parent taps **Call Family** and sees up to five large photo/name buttons. One tap calls the contact (or opens the dialer if `CALL_PHONE` is not granted).
4. Parent taps **Messages** and sees a simple list of recent conversations with large text and a large compose button. Sending uses the default SMS app or `SmsManager` if `SEND_SMS` is granted.
5. Parent taps **Emergency** and sees a confirmation screen with the local emergency number (configurable by the caregiver) and a large Call button.
6. Parent taps **Apps** and sees only the caregiver-approved apps, each with a large icon and label.
7. The Android back button always returns to the home screen; it never exits to a confusing stack.

**Success:** call in at most two taps; message in at most three taps; no accidental settings changes; no app installs from the launcher.

### 5.3 Manual check-in (parent)

**Actor:** Elderly Parent. **Goal:** tell the family "I'm okay" now.

1. Parent taps the large **I'm OK** button on the home screen.
2. The app records a manual check-in, sends a check-in to the observer if configured, and shows a full-screen confirmation with a large check mark, the time, and "Your family can see you checked in."
3. The home screen status card updates to show the last check-in time.
4. If the network or observer is unavailable, the app still records the check-in locally and shows "Saved on this phone; will send when online" (if a retry queue is implemented) or "Saved on this phone" (MVP). It never claims the family received it if it did not.

**Success:** one tap; confirmation in under 1 second; no false claim of delivery.

### 5.4 Automated hourly check-in (engine)

**Actor:** Hourly Check-in engine. **Goal:** keep the hourly duty and report truth.

1. An alarm, WorkManager fallback, boot broadcast, or foreground-service start triggers `Engine.wake(source)`.
2. `PlatformProbe.read()` observes the documented platform state: API level, standby bucket, Doze, background restriction, exact-alarm permission, battery exemption, FGS timeout/usage, boot flag, fingerprint change, last check-in age.
3. `Strategy.assess()` returns `PROTECTED`, `DEGRADED`, `UNKNOWN` or `UNSUPPORTED` with reasons.
4. `Strategy.plan()` selects the layers: boot receiver, alarm (exact or inexact), WorkManager fallback at interval + 5 s, and FGS when allowed.
5. `Engine` applies the plan, reports status to the observer when it changes, and checks in when due (or immediately when the health state changes).
6. The app's `ProtectionRepository` observes the engine state and updates the home-screen status card and the caregiver screen.
7. If the state changes to `DEGRADED` or `UNKNOWN`, the app's `AlertPolicy` decides whether to notify the caregiver (debounced, with a cooldown).

**Success:** check-ins stay within the tolerance window; `PROTECTED` is shown only when the engine says so; the parent sees a plain-language status; the caregiver sees the exact reasons.

### 5.5 Degraded protection or missed check-in (caregiver alert)

**Actor:** Family Caregiver. **Goal:** find out quickly and fix the problem.

1. The engine reports `DEGRADED` with reasons such as "exact alarms are not allowed; inexact fallback only", "battery optimization exemption is missing", "restricted standby bucket", or "last check-in is overdue".
2. The parent's home screen shows a large amber "Needs attention" card with a plain-language reason and a **Fix** button that opens the relevant system screen (with caregiver PIN if needed).
3. The caregiver receives a local notification and/or SMS (if configured) with the state and reasons. The alert is debounced so the caregiver is not spammed.
4. If the app is force-stopped and cannot run, the outside observer detects silence after the detection window (3 hours by default) and alerts the caregiver through its own channel. The app cannot send this alert itself; the product says so in the setup and caregiver screens.
5. When the caregiver fixes the issue, the next wake reports `PROTECTED` and the app sends an immediate check-in (the engine's E2 behaviour: check in at once when the reported health changes).

**Success:** caregiver knows within the detection window; the reason is actionable; no false `PROTECTED`; the alert path is tested during setup.

### 5.6 SOS (parent)

**Actor:** Elderly Parent. **Goal:** get help fast without accidental calls.

1. Parent taps the large red **SOS** button on the home screen.
2. A full-screen countdown starts (5 seconds) with a very large **Cancel** button and a spoken/haptic countdown.
3. If the parent cancels, the SOS is aborted and logged as cancelled. No call or SMS is sent.
4. If the countdown completes, the app:
   - Calls the primary emergency contact (or opens the dialer if `CALL_PHONE` is not granted).
   - Sends an SMS to the emergency contacts with a short message and, if location permission is granted and a fix is available, a maps link.
   - Shows a clear "SOS sent" screen with what happened and a **Call again** button.
5. If the primary contact does not answer (where call state is observable) or the call fails, the app offers the next contact. The MVP does not silently auto-dial multiple numbers without user visibility.
6. A **Test SOS** mode in caregiver settings simulates the flow without calling or texting real contacts.

**Success:** one tap plus a 5-second cancel window; no silent calls; the parent sees exactly what happened; the caregiver can test the flow.

### 5.7 Caregiver status review and settings

**Actor:** Family Caregiver. **Goal:** check protection and change settings safely.

1. Caregiver opens Simple Phone and taps the visible **Caregiver** button on the home screen. No hidden gesture is used.
2. The app asks for the caregiver PIN. After 3 failed attempts, it waits 30 seconds.
3. The caregiver screen shows:
   - Current health state and exact reasons.
   - Last check-in time and next expected time.
   - Foreground-service running state.
   - Permission checklist with one-tap fix actions.
   - Contacts, allowed apps, emergency number, observer URL, alert preferences.
   - Test alert and Test SOS buttons.
   - A "Stop check-in" action behind a confirmation modal.
4. Caregiver mode auto-locks after 2 minutes of inactivity or when the app goes to the background.

**Success:** caregiver can diagnose and fix protection in under 2 minutes; the parent cannot accidentally enter caregiver mode.

### 5.8 Lost or force-stopped phone (outside detection)

**Actor:** Family Caregiver and outside observer. **Goal:** notice silence when the app cannot run.

1. The phone is force-stopped, powered off, or killed by an OEM policy. The app cannot send anything.
2. The outside observer (an HTTP endpoint configured by the caregiver, or a separate monitoring service) notices that no check-in arrived within the detection window (3 hours by default).
3. The observer alerts the caregiver through its own channel (SMS, email, push, or a monitoring dashboard).
4. When the parent next opens the phone and the app runs, the app reports the recovery and sends an immediate check-in. On API 35+, the app can check `ApplicationStartInfo.wasForceStopped()` to show "The phone was force-stopped; protection was lost until now" (proposed additive SDK extension; not in the current SDK).

**Success:** the caregiver is not left believing the parent is protected when the app is dead; the product never claims it can wake a force-stopped app.

---

## 6. MVP scope

### 6.1 In scope

1. **Default-home launcher** using `RoleManager.ROLE_HOME` (API 29+), with a flat home screen and no app drawer.
2. **Six primary actions:** Call Family, Messages, Emergency, SOS, I'm OK, Apps.
3. **Favourite contacts:** up to five, with large photo/name buttons; one-tap call; fallback to dialer.
4. **Simple SMS:** recent conversations and a large compose screen; uses the default SMS app or `SmsManager` with consent.
5. **Emergency call:** configurable emergency number (default local emergency number) with a confirmation screen.
6. **SOS:** 5-second countdown with large Cancel; call primary contact; SMS to emergency contacts; optional one-shot location; Test SOS mode.
7. **Manual check-in:** one-tap "I'm OK"; local record; observer check-in when configured; truthful delivery status.
8. **Hourly check-in integration:** start/stop via `HourlyManager`; health, reasons, last check-in, FGS state; health banner; one-tap fix actions.
9. **Caregiver setup wizard:** language, text size, permissions, contacts, allowed apps, PIN, observer URL, test alert.
10. **PIN-protected caregiver screen:** health details, permission checklist, contacts, allowed apps, observer URL, alert preferences, test alert, test SOS, stop check-in (with confirmation).
11. **Truthful health presentation:** `PROTECTED`, `DEGRADED`, `UNKNOWN`, `UNSUPPORTED` mapped to plain language, color-blind-safe colors, icons and text; never color-only.
12. **Caregiver alerts:** local notification and optional SMS on health degradation or missed check-in, with debounce/cooldown; optional HTTP observer via the existing SDK.
13. **Accessibility:** WCAG AAA contrast, 48dp minimum / 64dp primary touch targets, dynamic font scaling up to 200%, TalkBack labels, haptics, audio feedback, reduced motion.
14. **Localization:** English plus at least one Indian language (Kannada) in MVP; all strings in resources; RTL-ready.
15. **Offline-first:** all core phone and check-in features work without network; observer calls fail silently and are reported truthfully.
16. **Android 14-17 support:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 26`; `UNSUPPORTED` below API 34; graceful phone-only mode on API 26-33.
17. **CI/CD:** JVM unit/contract tests, Compose UI tests, detekt, ktlint, Android Lint, headless emulator instrumentation on API 34-37, and the existing engine benchmark.

### 6.2 Out of scope for MVP

- Remote configuration from a caregiver's phone or web dashboard (Oscar Senior-style remote management).
- Cloud accounts, sign-in, sync, or backup.
- A full WhatsApp/Telegram client (deep links to installed apps may be added later).
- Medication reminders, fall detection, health sensors, or medical advice.
- Multi-parent profiles or multi-device management.
- iOS, tablets, Wear OS, or TV.
- A hard kiosk / device-owner mode / MDM / root / Shizuku / hidden APIs.
- Automatic app-install blocking (point caregivers to Google Family Link or OEM controls).
- In-app purchases, ads, subscriptions, or analytics SDKs.
- Continuous location tracking.
- A hosted backend or push service.
- Full offline speech recognition or read-aloud (separate idea in `app-ideas.md`).

### 6.3 Explicit non-goals

- **No "always works" promise.** The product reports measured health and never claims protection that is lost.
- **No false `PROTECTED`.** A green state is shown only when the engine's reason list is empty.
- **No silent failure.** Every degraded or unknown state has a visible reason and a caregiver alert path.
- **No personal data exfiltration.** Contacts, messages, location and app usage stay on the phone; the observer receives only install ID, source, state, reasons and timestamps.
- **No dark patterns.** No surprise paywalls, no ads, no hidden gestures, no confusing navigation traps.
- **No medical claims.** The app is a phone and check-in tool, not a medical device.

---

## 7. Functional requirements

Priority: **M** = must for MVP, **S** = should for MVP, **C** = could (post-MVP).

| ID | Requirement | Priority | Acceptance criteria |
| --- | --- | --- | --- |
| FR-01 | The app can be set as the default home app. | M | `RoleManager.ROLE_HOME` request works on API 29+; the home screen is the launcher activity; the app explains how to change the default home. |
| FR-02 | The home screen shows six large actions: Call Family, Messages, Emergency, SOS, I'm OK, Apps. | M | All six are reachable in one tap from home; each has a TalkBack label; each target is at least 64dp. |
| FR-03 | The app drawer is hidden; only caregiver-approved apps are shown. | M | No system app drawer is exposed; the Apps screen lists only the allowlist; the allowlist is editable only in caregiver mode. |
| FR-04 | Favourite contacts support up to five entries with large photo/name buttons. | M | One tap calls the contact when `CALL_PHONE` is granted; otherwise opens the dialer with the number prefilled; contacts can be added/removed in caregiver mode. |
| FR-05 | Messages shows recent conversations and a large compose screen. | M | The compose screen has a large text field and send button; sending uses the default SMS app or `SmsManager` with consent; no `READ_SMS` permission is requested. |
| FR-06 | Emergency calls a configurable emergency number after confirmation. | M | The emergency number is configurable in caregiver mode; the confirmation screen shows the number and a large Call button; no accidental one-tap emergency call. |
| FR-07 | SOS runs a 5-second countdown with a large Cancel button, then calls the primary contact and sends an SMS to emergency contacts. | M | Cancel aborts with no call/SMS; countdown completes only after 5 seconds; call and SMS outcomes are shown; Test SOS does not contact real numbers. |
| FR-08 | SOS includes a one-shot location link when location permission is granted and a fix is available. | S | If permission is denied or no fix is available, SOS still calls/texts without a location; the message says location is unavailable. |
| FR-09 | Manual check-in records a local check-in and sends an observer check-in when configured. | M | One tap; local record persisted; UI shows the time; if the observer call fails, the UI does not claim delivery. |
| FR-10 | The app starts and stops the hourly check-in via `HourlyManager`. | M | Start calls `HourlyManager.start()`; stop calls `HourlyManager.stop()` behind a confirmation; the health card reflects the engine state. |
| FR-11 | The app displays the engine health state and reasons truthfully. | M | `PROTECTED` only when `health() == PROTECTED` and `reasons()` is empty; `DEGRADED`/`UNKNOWN`/`UNSUPPORTED` show plain-language reasons and fix actions; never color-only. |
| FR-12 | The app shows last check-in time, next expected time, and foreground-service state. | M | Values come from `HourlyManager` and the engine state; times are localized; stale values are marked. |
| FR-13 | Caregiver setup wizard covers language, text size, permissions, contacts, allowed apps, PIN, observer URL and test alert. | M | A caregiver can complete setup without developer tools; each permission has an explanation; the wizard ends with a health check. |
| FR-14 | Caregiver settings are PIN-protected and auto-lock. | M | PIN is stored as a salted hash; 3 failed attempts trigger a 30-second wait; caregiver mode locks after 2 minutes or on background. |
| FR-15 | Caregiver alerts fire on health degradation or missed check-in. | M | Local notification on transition to `DEGRADED`/`UNKNOWN`; optional SMS to the caregiver; debounce/cooldown prevents spam; test alert works. |
| FR-16 | The app supports an optional HTTP observer URL. | M | Default `http://127.0.0.1:8787` for local testing; production requires HTTPS; the URL is editable in caregiver mode; no personal data is sent. |
| FR-17 | The app reports `UNSUPPORTED` below API 34 and still works as a simple phone. | M | On API 26-33, the health card says "Not supported on this Android version"; calls, SMS, contacts and SOS remain available. |
| FR-18 | The app supports English and Kannada in MVP. | S | All user-facing strings are in resources; language can be chosen in setup; no hardcoded English in Compose UI. |
| FR-19 | The app supports dynamic font scaling up to 200% without clipping. | M | Compose UI tests at 200% font scale show no clipped primary actions; text wraps or scrolls. |
| FR-20 | The app provides haptic and audio feedback for key actions. | S | SOS countdown, check-in confirmation, and errors have haptic/audio cues; cues respect system settings and can be disabled. |
| FR-21 | The app provides a Test SOS and Test Alert mode. | M | Test mode never calls or texts real contacts; it shows the exact flow and logs a test event. |
| FR-22 | The app logs health and alert events locally for caregiver review. | S | A local event list shows recent state changes and alerts; no personal data leaves the phone; export is optional and user-initiated. |
| FR-23 | The app can export/import a local setup backup. | C | JSON file via Storage Access Framework; includes contacts, allowlist, settings; excludes PIN and observer secrets. |
| FR-24 | The app can deep-link to installed messaging apps. | C | Only if the app is in the allowlist; opens the app; no message content is read. |

---

## 8. Non-functional requirements

| ID | Requirement | Target | Verification |
| --- | --- | --- | --- |
| NFR-01 | Accessibility: contrast | WCAG 2.2 AAA: at least 7:1 for normal text and 4.5:1 for large text (W3C SC 1.4.6) | Contrast audit of every color token; Compose UI tests; manual check |
| NFR-02 | Accessibility: touch targets | At least 48x48 dp for every interactive control (Android recommendation); at least 64x64 dp for primary home actions; at least 8 dp spacing | Compose semantics tests; Accessibility Scanner; manual check |
| NFR-03 | Accessibility: screen reader | Every interactive control has a TalkBack label, role and state; status is not color-only | Compose semantics tests; TalkBack manual checklist |
| NFR-04 | Accessibility: font scaling | Usable at 200% font scale; no clipped primary actions | Compose UI tests at 200% font scale |
| NFR-05 | Battery budget | At most 240 wakes/day (engine hard gate); E5 measured 43.0-45.3 wakes/day | Existing benchmark harness; `results.tsv`; regression gate |
| NFR-06 | Honesty | Zero false `PROTECTED` claims; `PROTECTED` only when reasons are empty | `core` contract tests; app mapping tests; emulator profiles P4/P5/P6/P9/P10 |
| NFR-07 | Offline resilience | Calls, SMS, contacts, SOS, manual check-in and local health display work without network; observer failures are silent and truthful | Airplane-mode instrumentation test; unit tests with failing gateway |
| NFR-08 | Latency | Home screen ready in under 1 second after process start; manual check-in confirmation in under 1 second; SOS countdown starts immediately | Macrobenchmark/Compose tests; manual measurement |
| NFR-09 | Zero local heavy hardware dependency | No on-device ML, no LLM, no continuous sensors, no Play Services dependency; platform APIs only | Dependency audit; AOSP API 37 emulator test (no Google Play services) |
| NFR-10 | Privacy | No personal data leaves the phone; observer receives only install ID, source, state, reasons and timestamps; no ads/analytics SDKs | Code review; network capture in instrumentation test; manifest audit |
| NFR-11 | Security | PIN stored as salted hash; caregiver mode auto-locks; exported components minimized; `allowBackup=false`; cleartext only for localhost/debug | Security review; unit tests for PIN hashing; manifest lint |
| NFR-12 | Reliability | No crash on process death, boot, permission revoke, Doze, restricted bucket, FGS timeout, or observer outage | Emulator matrix API 34-37; fault-injection tests |
| NFR-13 | Maintainability | Pure Kotlin domain with zero Android imports; dependency rule enforced; detekt/ktlint/Lint clean | Gradle checks; module dependency review |
| NFR-14 | Testability | Domain logic covered by fast JVM tests; UI covered by Compose tests; engine contract tests unchanged | CI test reports; coverage review |
| NFR-15 | Play policy compliance | No `QUERY_ALL_PACKAGES` (use `<queries>` launcher intent); no `USE_EXACT_ALARM`; no `READ_SMS`; no silent `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`; `FOREGROUND_SERVICE_DATA_SYNC` declared; `POST_NOTIFICATIONS` requested at runtime | Manifest audit; Play policy checklist |
| NFR-16 | Build reproducibility | JDK 17, Gradle 9.6.0, AGP 9.5.3, Kotlin 2.4.21, compileSdk/targetSdk 37; CI builds on Linux runners | CI logs; version catalog |
| NFR-17 | Localization readiness | All strings in resources; RTL-safe layouts; pluralization | Lint `MissingTranslation`; pseudo-locale test |
| NFR-18 | Documentation | PRD, system design, UI/UX spec, issue list, README, API docs updated | Docs review in release PR |

---

## 9. Success metrics

| Metric | Target | How measured |
| --- | --- | --- |
| Setup time | 10 minutes or less for a caregiver | Usability test with 3 caregivers |
| Call latency | At most 2 taps from home to call | Compose UI test; manual |
| SOS safety | 1 tap + 5-second cancel; zero accidental calls in tests | Compose UI test; manual |
| Check-in continuity | Within tolerance window on all four APIs | Existing benchmark harness |
| Honesty | Zero false `PROTECTED` | Contract tests + emulator profiles |
| Battery cost | At most 240 wakes/day; target 43-46 | Benchmark harness |
| Accessibility | 100% of interactive controls >= 48dp; 100% TalkBack labels; 7:1 contrast | Automated + manual audit |
| Crash-free sessions | 100% in emulator matrix | CI instrumentation |
| Caregiver alert latency | Within 3 hours of a silent stop (outside observer); immediate on in-app degradation | Emulator + observer test |
| Real-device validation | 14 days on at least two non-Pixel phones on different Android versions | Manual slow loop (per problem statement) |

---

## 10. Assumptions and constraints

### 10.1 Verified constraints (from the repository and Android documentation)

- The engine supports Android 14-17 (API 34-37); API 33 and older are `UNSUPPORTED`; API 38+ is `DEGRADED` (untested).
- `SCHEDULE_EXACT_ALARM` is denied by default on Android 14 for most new installs targeting Android 13+; the app must check `canScheduleExactAlarms()` and fall back to inexact alarms.
- `dataSync` foreground services are capped at 6 hours per 24 hours on Android 15+ (apps targeting 15+); a `BOOT_COMPLETED` receiver cannot start one.
- Force stop cancels pending intents on Android 15+; only user action brings the app back. `ApplicationStartInfo.wasForceStopped()` is available on API 35+.
- Jobs share quota with foreground services on Android 16+.
- Android 17 can kill apps for memory limits and restricts background audio.
- `POST_NOTIFICATIONS` is a runtime permission on Android 13+.
- `RoleManager.ROLE_HOME` is the documented way to request the home role (API 29+).
- Android recommends 48x48 dp touch targets and about 8 dp spacing; WCAG 2.2 AAA requires 7:1 contrast for normal text and 44x44 CSS px targets (SC 2.5.5); WCAG 2.2 AA requires 24x24 CSS px (SC 2.5.8).
- Google Play restricts `USE_EXACT_ALARM` to alarm/timer and calendar apps; `QUERY_ALL_PACKAGES` requires a core-purpose justification; a `<queries>` launcher intent is the narrower way to discover launchable apps.

### 10.2 Engineering assumptions (not verified facts)

- **[assumption]** A launcher cannot prevent the notification shade, quick settings, or Settings app from being opened without device-owner mode, which the problem statement forbids. The product is a soft lock, not a hard kiosk.
- **[assumption]** The caregiver can grant permissions and set the default home app during setup. If the parent later revokes a permission, the app reports `DEGRADED` and guides the caregiver.
- **[assumption]** SMS delivery and call completion depend on the carrier and the default phone/SMS apps; the app can report what it attempted, not guarantee delivery.
- **[assumption]** Location may be unavailable indoors or denied; SOS must work without it.
- **[assumption]** The outside observer is optional in MVP and must be supplied by the caregiver (for example, a local server, a home automation webhook, or a monitoring service). The app cannot alert anyone after a force stop.
- **[assumption]** OEM battery behaviour (Samsung, Xiaomi, Honor, Oppo, Vivo, OnePlus) is reported in the problem statement but not verified by us; real-device validation is required before making any OEM-specific claim.
- **[assumption]** The current SDK's `PlatformProbe` maps standby bucket values `<= 10` to `ACTIVE`, so `STANDBY_BUCKET_EXEMPTED` (5) is treated as `ACTIVE`. The Autoresearch Wave 4 evidence in the sibling repository says `EXEMPTED` should be treated as `RESTRICTED` on API 37. This must be verified and fixed as an additive SDK issue before claiming full API 37 bucket honesty.
- **[assumption]** The current SDK's `PlatformProbe` sets `forceStopped = false` because it cannot observe force stop while not running; `HourlyManager.health()` therefore does not return `UNKNOWN` for a force stop. The outside observer is the detection path. Adding `ApplicationStartInfo.wasForceStopped()` on API 35+ is a proposed additive SDK extension.
- **[assumption]** The current SDK's `HourlyManager.wakeNow()` checks in only when the duty gate is due (or the health changed). A manual "I'm OK" button needs a forced check-in; this is a proposed additive SDK extension (`checkInNow()`).
- **[assumption]** The app will be distributed as a direct APK or via a closed testing track first; Google Play's 12-tester/14-day rule for new personal accounts (`app-ideas.md`) applies before public release.

---

## 11. Risks and mitigations

| Risk | Likelihood | Impact | Mitigation |
| --- | --- | --- | --- |
| OEM battery killer stops the app silently | High on some OEMs | High | Truthful `DEGRADED`/`UNKNOWN`; setup guidance; outside observer; 14-day real-device validation; no "always" claim |
| Force stop cannot be recovered | Medium | High | Outside observer detects silence; `wasForceStopped()` on API 35+ after relaunch; clear caregiver explanation |
| Accidental settings change or app install | Medium | High | PIN-gated caregiver settings; hidden app drawer; confirmation modals; no hidden gestures; Family Link guidance |
| False sense of security | Medium | High | Never show `PROTECTED` when degraded; plain-language reasons; test alert in setup; honest documentation |
| Permission revoked after setup | Medium | Medium | Check permissions on every wake; `DEGRADED` reasons; one-tap fix actions; caregiver alert |
| Accessibility failure | Medium | High | WCAG AAA tokens; 48dp/64dp targets; 200% font tests; TalkBack checklist; haptics/audio |
| Play policy rejection | Medium | Medium | Avoid `QUERY_ALL_PACKAGES`, `USE_EXACT_ALARM`, `READ_SMS`; use `<queries>`; document `FOREGROUND_SERVICE_DATA_SYNC`; request `POST_NOTIFICATIONS` at runtime |
| Observer endpoint unavailable | Medium | Medium | Local check-in record; truthful "not sent" status; retry queue post-MVP; no crash |
| SMS/call failure | Medium | Medium | Fallback to dialer/SMS app; show what happened; test mode; no silent failure |
| Process death during SOS | Low | High | Persist SOS state; on restart show "SOS was started" with retry/cancel; log event |
| PIN forgotten | Low | Medium | Caregiver recovery via device unlock + re-setup; document; no backdoor |
| Bucket mapping gap (`EXEMPTED`) | Medium | Medium | Verify with contract test and fix in SDK; do not claim API 37 bucket honesty until verified |
| `UNKNOWN` not surfaced by current SDK | Medium | Medium | Document; add `wasForceStopped()` probe; outside observer; app shows "Unknown" when engine cannot confirm |
| Build/toolchain drift | Low | Medium | Pin versions in CI; Gradle 9.6.0; JDK 17; compileSdk 37; Dependabot/manual review |

---

## 12. Open questions

1. **Check-in cadence:** the engine default is 1 hour. Should the elderly app keep 1 hour, or allow the caregiver to choose 1/2/4 hours? The SDK's `Duty` is currently build-time (`BuildConfig`), so runtime choice needs an SDK extension.
2. **Observer in MVP:** should the MVP ship with only local caregiver SMS/notification alerts, or also a simple reference observer (for example, a documented webhook contract and a sample server)? The existing SDK already speaks HTTP GET to `/checkin`, `/wake`, `/status`, `/push`.
3. **Language set:** English + Kannada is the proposed MVP; which additional Indian languages are required for the first release?
4. **Emergency number:** should the app default to the device's emergency number (112 in India, 911 in the US) or require the caregiver to set it? The MVP proposes a caregiver-configurable field with a local default.
5. **SMS/contacts permissions:** should the MVP use `SEND_SMS`/`READ_CONTACTS` directly, or rely on the default SMS/contacts apps via intents to minimize permissions? The proposed MVP uses direct permissions for one-tap SOS/call with intent fallbacks.
6. **PIN recovery:** what is the acceptable recovery path if the caregiver forgets the PIN? Proposed: device unlock + re-run setup; no backdoor.
7. **Distribution:** direct APK, F-Droid, or Google Play closed testing first? This affects Play policy declarations and the 12-tester rule.
8. **Real-device matrix:** which non-Pixel phones (Samsung, Xiaomi, Honor, Oppo, Vivo) are available for the 14-day slow loop?

---

## 13. Release criteria

The MVP is ready for release when:

1. All Phase 3 issues are merged into `develop` with CI green.
2. `:core:test`, `:simple-phone-core:test`, detekt, ktlint and Android Lint pass.
3. Compose UI tests pass on the emulator matrix (API 34, 35, 36, 37), including:
   - Home screen actions and touch-target sizes.
   - SOS countdown/cancel and test mode.
   - Health banner mapping for all four states.
   - Caregiver PIN gate and auto-lock.
   - Setup wizard completion.
   - Offline behavior.
4. The existing engine benchmark still scores 100.00 on all four APIs with Honesty and Cost gates passing.
5. Accessibility checklist passes: 7:1 contrast, 48dp/64dp targets, TalkBack labels, 200% font scale.
6. No P0/P1 defects open.
7. `README.md`, `docs/PRD.md`, `docs/SYSTEM_DESIGN.md`, `docs/UI_UX_DESIGN.md`, `docs/ISSUES.md` and `API_DOCS.md` are updated.
8. The release PR from `develop` to `main` is reviewed and merged.

### 13.1 Final status (v1.0.0)

All release criteria are met:

- Issues #1-#24 are merged into `develop` through PRs #25-#48.
- `simple-phone-ci.yml` runs `jvm`, `build` and `instrumented` (API 34-37)
  jobs; all jobs pass on the release PR.
- The engine benchmark remains SCORE 100.00 on API 34-37 with Honesty and Cost
  gates passing (43.0-45.3 wakes/day).
- Accessibility checks pass: 7:1 contrast tokens, 64dp/72dp targets, 200%
  font-scale tests, TalkBack labels and live regions, and English/Kannada
  string parity (177 keys each).
- No P0/P1 defects are open.
- `README.md`, `API_DOCS.md`, `docs/PRD.md`, `docs/SYSTEM_DESIGN.md`,
  `docs/UI_UX_DESIGN.md` and `docs/ISSUES.md` are updated.
- The release PR from `develop` to `main` is merged after all checks pass.

Remaining post-release work is tracked in `README.md` release notes: real-device
OEM validation, the usability test, an optional reference observer server, and
Google Play policy review.

---

## 14. References

### Repository sources

- `README.md` (this repository, `main` and `develop`): E5 benchmark result, architecture, setup.
- `API_DOCS.md` (this repository): SDK class and method reference.
- `core/src/main/kotlin/dev/sumukh/hourly/core/Strategy.kt`: `plan()` and `assess()`.
- `core/src/main/kotlin/dev/sumukh/hourly/core/Baselines.kt`: `fgsAllowed()`, `alarmMode()`, B0-B2.
- `core/src/main/kotlin/dev/sumukh/hourly/core/VersionRules.kt`: Android 14-17 rules.
- `hourly-sdk/src/main/java/dev/sumukh/hourly/`: `Engine`, `HourlyManager`, `AlarmScheduler`, `WorkScheduler`, `PlatformProbe`, `StateStore`, `ObserverClient`, `HourlyService`, `BootAndPushReceivers`.
- `harness/bench.py`, `harness/observer.py`, `results.tsv`: benchmark profiles and E5 result.
- `auto-wakeup-problem-statement.md`: problem definition, rules, failure profiles, references.
- `app-ideas.md` (parent directory): idea evidence and competitor review links (checked 25 December 2026).

### External sources (verified 28 December 2026)

- BIG Launcher home: https://biglauncher.com/home/en/
- BIG Launcher pricing: https://biglauncher.com/pricing/en/
- BaldPhone GitHub: https://github.com/UriahShaulMandel/BaldPhone
- Oscar Senior platform: https://www.oscarsenior.com/platform
- Oscar Senior wiki: https://wiki.oscarsenior.com/en/getting-started
- Snug Safety how it works: https://www.snugsafe.com/how-snug-works-for-people-who-live-alone
- Snug Safety for emergency contacts: https://www.snugsafe.com/for-emergency-contacts
- WCAG 2.2 SC 1.4.6 Contrast (Enhanced): https://www.w3.org/WAI/WCAG22/Understanding/contrast-enhanced.html
- WCAG 2.2 SC 2.5.5 Target Size (Enhanced): https://www.w3.org/WAI/WCAG22/Understanding/target-size-enhanced.html
- WCAG 2.2 SC 2.5.8 Target Size (Minimum): https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html
- Android touch target size: https://support.google.com/accessibility/android/answer/7101858
- Android accessibility guidance: https://developer.android.com/guide/topics/ui/accessibility/apps
- Android `RoleManager`: https://developer.android.com/reference/android/app/role/RoleManager
- Android 14 behavior changes: https://developer.android.com/about/versions/14/behavior-changes-all
- Android 15 behavior changes (targeting 15+): https://developer.android.com/about/versions/15/behavior-changes-15
- Android 15 behavior changes (all apps): https://developer.android.com/about/versions/15/behavior-changes-all
- Android 16 behavior changes: https://developer.android.com/about/versions/16/behavior-changes-all
- Android 17 behavior changes: https://developer.android.com/about/versions/17/behavior-changes-all
- Android alarms: https://developer.android.com/develop/background-work/services/alarms
- Android foreground service types: https://developer.android.com/develop/background-work/services/fgs/service-types
- Android notification runtime permission: https://developer.android.com/develop/ui/views/notifications/notification-permission
- Android package visibility: https://developer.android.com/training/package-visibility/declaring
- Android `UsageStatsManager`: https://developer.android.com/reference/android/app/usage/UsageStatsManager
- Google Play `QUERY_ALL_PACKAGES` policy: https://support.google.com/googleplay/android-developer/answer/10158779
- Google Play sensitive permissions policy: https://support.google.com/googleplay/android-developer/answer/16558241
