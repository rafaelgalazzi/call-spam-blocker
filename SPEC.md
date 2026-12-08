# Call Spam Blocker Specification

Status: Visible-number prototype implemented; full scope blocked by hidden-number API coverage  
Date: December 8, 2026  
Platform: Native Android  
Minimum version: Android 10 (API 29)

## 1. Product purpose

Build a lightweight Android application that automatically rejects incoming telephone calls from numbers outside the user's contacts, including hidden, private, restricted, unknown, and unavailable caller identities and keeps a small local history. Messages, alarms, and other application notifications must continue to behave according to the user's existing settings.

Built-in spam detection still allows unwanted business calls. Do Not Disturb is unsuitable for this use case because it can suppress notifications the user wants to receive. This application provides a strict contacts-only calling policy without changing global notification settings.

“Outside contacts” is a filtering rule, not proof of spam. Delivery drivers, medical offices, and other legitimate unsaved callers will also be blocked. Explain this clearly before activation.

## 2. MVP scope

- Enable or disable contacts-only call filtering.
- Reject incoming calls from unsaved numbers automatically.
- Block hidden, private, restricted, unknown, and unavailable caller identities as a mandatory release requirement.
- Leave calls from saved contacts unaffected by this app.
- Show a compact local history of rejection requests.
- Show whether protection is enabled and the required system role is held.
- Work offline without an account, backend, subscription, or spam database.

Excluded from the MVP: SMS filtering, WhatsApp or other third-party VoIP calls, call recording, reputation scoring, cloud synchronization, custom allowlists, schedules, and automatic callbacks.

## 3. Platform contract and limitations

Use Android's `CallScreeningService`. Without `READ_CONTACTS`, Android passes eligible calls from numbers outside contacts to the service; the MVP relies on this platform classification. Only incoming `tel` calls are candidates for rejection. Respond within the platform's five-second deadline. Restricted, unknown, unavailable, and payphone presentations are not delivered for screening, so this service alone cannot meet the mandatory hidden-number blocking requirement. [CallScreeningService reference](https://developer.android.com/reference/android/telecom/CallScreeningService)

Android 10 provides call screening without requiring `READ_CALL_LOG`. The application maintains its own history rather than reading the phone application's call history. [Android call screening guide](https://developer.android.com/develop/connectivity/telecom/dialer-app/screen-calls)

Request `RoleManager.ROLE_CALL_SCREENING` through the system role selection flow. Check role availability and ownership before presenting protection as active. Explain that choosing this app can replace the current screening provider; do not promise simultaneous operation with another screening app. The user keeps their normal dialer. [RoleManager reference](https://developer.android.com/reference/android/app/role/RoleManager)

Carrier voicemail routing, caller-side tones, contact matching, emergency exceptions, and manufacturer behavior are outside the application's control. Do not claim that rejection prevents voicemail or authenticates a caller. A spoofed number matching a contact may pass the filter.

### Mandatory feasibility gate

Hidden-number blocking is required, not an optional enhancement or an accepted release limitation. The current screening-only architecture is incomplete until a supported mechanism is validated for both rejection before ringing or vibration and local event recording.

Investigate device/system blocking capabilities and whether a different integration, such as a default-dialer implementation, can satisfy the requirement. These are investigation paths, not confirmed solutions. Do not assume a dialer role alone solves the problem. Any selected approach must document required roles, permissions, supported devices, event visibility, and effects on the existing dialer; revise the architecture accordingly.

A device or carrier setting that rejects anonymous calls but provides no observable events does not by itself satisfy the local-history requirement. Never invent records for calls the application cannot observe. If no supported mechanism meets both requirements, mark full-scope delivery as blocked rather than silently reducing scope. Partial screening may be used for prototype validation only.

Hidden identity is sufficient for rejection under this product policy, but is not evidence of fraud. The application does not determine whether a caller is legally or technically legitimate.

## 4. User experience

### First launch

1. Explain: “Block calls from numbers not saved in your contacts. Keep your other notifications.”
2. Explain that legitimate unsaved callers will also be blocked and hidden or unavailable identities must also be blocked on supported devices. If that capability is unavailable or unverified, show setup as incomplete or the device as unsupported.
3. Let the user select “Enable protection” and complete Android's screening-role prompt.
4. Activate filtering only after the role is granted and the enabled setting is saved.
5. If the prompt is declined, keep the app usable with protection disabled and a retry action.

### Home screen

Show one of four states: Active, Paused, Setup required, or Unsupported device. Active requires the saved enabled setting, current required role ownership, and verified availability of hidden-number blocking and logging. Screening-only capability must not be labeled Active for the complete product. Show a single protection toggle, the count of today's recorded rejection requests, and a link to history.

Disabling protection must take effect for subsequent screening callbacks. Keep role ownership when paused so resuming does not normally require setup again. Refresh status whenever the application returns to the foreground.

### History screen

Display newest entries first with the phone number when available, local date and time, and the rejection reason. Use “Private number” or “Unknown number” for missing identities and disable “Add to contacts” for these entries. Describe the list as calls the app requested Android to block; it is not a carrier-confirmed record of call termination.

Include an empty state, individual deletion, and a clear-history action with confirmation. Do not initiate calls when a row is tapped. An explicit “Add to contacts” action may open the system contact editor with the number filled in, leaving the user to save it.

### Settings

Provide the protection toggle, system setup action, clear-history action, and a short explanation of filtering and local data storage. Use English source strings and Brazilian Portuguese translations for the initial release. Support dark mode, large text, and accessible screen-reader labels.

## 5. Filtering requirements

| Condition | Required app behavior |
| --- | --- |
| Filtering enabled, role held, eligible incoming non-contact call | Request rejection and record the request locally |
| Filtering paused | Allow any incoming call delivered to the service |
| Saved-contact call | Rely on Android contact exclusion; do not interfere |
| Outgoing call callback | Do not block or create a history entry |
| Role missing or unavailable | Show Setup required or Unsupported device; do not claim protection |
| Hidden or unavailable caller identity | Reject before ringing or vibration and record the observable event through the validated integration; if unavailable, full protection is unsupported |
| Settings cannot be loaded within the internal deadline | Allow the call; record a diagnostic without the phone number |
| History write fails | Preserve the screening decision; do not delay the response |

For rejection, build a response with `setDisallowCall(true)`, `setRejectCall(true)`, `setSkipNotification(true)`, and `setSkipCallLog(false)`. For an allowed incoming call, respond with disallow set to false. Keep Android's call log behavior separate from the app's own history. System or dialer notification behavior must be verified on supported devices. [CallResponse builder reference](https://developer.android.com/reference/android/telecom/CallScreeningService.CallResponse.Builder)

Do not modify Do Not Disturb, notification policy, ringer mode, media volume, or another application's notification settings. The MVP must not post a notification for each rejected call.

## 6. Technical design

The design below covers the visible-number screening path. Final architecture, role selection, permissions, and the promise to retain the existing dialer remain subject to the mandatory feasibility gate.

Implementation decision: use Kotlin, Android framework views, SharedPreferences, and SQLiteOpenHelper for a small APK and simple interface. Storage runs on idle-expiring workers; a separate screening worker and a main-thread deadline prevent slow history storage from blocking decisions. This replaces the original Compose/Room/DataStore proposal. Compile and target API 36; minimum API 29.

Keep a single application module initially, with separate UI, screening, and persistence packages. Make the decision policy independent of Android UI classes so it can be unit tested.

Declare the screening service with the `android.telecom.CallScreeningService` intent action, `android.permission.BIND_SCREENING_SERVICE` protection, and explicit exported configuration suitable for system binding. This is a service binding restriction, not a runtime permission prompt.

The screening prototype must not request contacts, call-log, microphone, location, accessibility, notification-policy, or notification-posting access. Any additional permission needed by the validated hidden-number integration must be justified and documented before implementation; do not treat extra permissions as a solution without evidence. No Internet permission is needed. If future functionality introduces contact access, redesign and test the screening policy because the platform may then deliver contact calls too.

### Callback processing

1. Determine the direction and ignore outgoing callbacks for blocking purposes.
2. Read the persisted enabled setting with a bounded wait; use disabled as the safe default on failure.
3. Make the local decision without network calls or UI dependencies.
4. Respond promptly, targeting under 500 ms on supported reference devices, including cold starts. Use an internal fallback budget of one second for settings and decision work.
5. After submitting a rejection response, persist the event using bounded service-owned work. Never make database availability a prerequisite for responding.

Do not keep a foreground service or poll continuously. Validate operation when the UI process has been removed from recents and after reboot and first unlock. Force-stop and device-specific restrictions must be documented if they prevent operation.

Android does not provide a transaction combining rejection and application storage. Process death or storage failure may cause a missing history entry; history is best effort and must never prevent filtering. Do not fabricate a history event when response submission throws an error.

## 7. Data and privacy

Store only the data needed to explain a rejection request:

| Field | Meaning |
| --- | --- |
| `id` | Locally generated unique event identifier |
| `phoneNumber` | Nullable number supplied by the validated integration; never fabricate a hidden number |
| `identityPresentation` | Visible, restricted, unknown, or unavailable, as reported by the integration |
| `observedAtUtc` | Time the screening callback was received |
| `reason` | `NOT_IN_CONTACTS`, `HIDDEN_IDENTITY`, or `UNAVAILABLE_IDENTITY` |
| `action` | `REJECTION_REQUESTED` |

Keep the most recent 30 days with a hard cap of 1,000 entries, whichever removes entries first. Enforce cleanup on insertion and history access. Counts describe retained recorded events, not lifetime totals. Repeated calls must remain distinct events.

Store records in app-private storage and exclude the database from cloud backup and device transfer. Do not collect analytics, upload contacts, or include phone numbers in diagnostic logs. History must be removable from the app and disappear when app data is cleared or the application is uninstalled. Clearing this history does not delete Android's separate call log.

Use platform contact classification rather than custom suffix matching or a copied address book. Test Brazilian numbers with country code, area code, spaces, and punctuation to identify platform-specific matching behavior.

## 8. Acceptance criteria

1. With protection active, an eligible call from an unsaved visible number is rejected without ringing or vibrating on each supported test device, and a history entry appears under normal storage conditions.
2. A saved-contact call is unaffected by this app and follows the phone's existing settings.
3. With protection paused, an unsaved-number call follows normal phone behavior and creates no blocked-history entry.
4. Messages, alarms, and third-party notifications behave identically before and after enabling protection; global notification and audio settings remain unchanged.
5. Declining or losing the screening role never leaves the home screen claiming protection is active after status refresh.
6. Screening works offline, with the screen locked, after removal from recents, and after reboot and first unlock on supported devices.
7. Incoming decisions meet the platform deadline under cold start and slow-storage conditions; failure to load settings results in an allow response.
8. A failed history write does not prevent rejection. A failed rejection submission does not produce a successful rejection entry.
9. History displays local timestamps correctly, preserves repeated calls, and respects deletion, age, and size limits.
10. Adding a number through the system contact editor allows a subsequent call once Android recognizes the saved contact.
11. Hidden, private, restricted, unknown, and unavailable identity test calls are rejected before ringing or vibration on every supported configuration, with a local entry under normal storage conditions. Missing coverage blocks release for that configuration.
12. The UI never reports full protection when hidden-number blocking or event recording is unavailable or unverified.
13. Outgoing and emergency calling remain under Android's control and are unaffected by the app. Validate emergency scenarios through approved test facilities, never by calling live emergency services for testing.

## 9. Validation and implementation sequence

First build a minimal screening prototype on physical devices to verify role selection, rejection, contact exclusion, and missed-call notification behavior. In parallel within the prototype work, resolve the mandatory hidden-number feasibility gate, including event recording. Do not proceed to a full-scope release on the strength of visible-number screening alone.

Then implement the persistent toggle, status checks, SQLite history, onboarding, and accessible native screens. Add unit tests for decision rules and failure defaults, database tests for retention, and instrumentation tests for setup and history flows.

Test at least one Pixel and one Samsung device, covering Android 10 and a current supported Android release across the device matrix. Include controlled hidden, restricted, unknown, and unavailable identity scenarios, dual-SIM calls on each SIM, call waiting, locally saved and synchronized contacts, Brazilian number formats, locked-screen operation, offline operation, role replacement, reboot, storage failure, and callback timing. Record device, OS, carrier, and outcomes; emulator tests alone do not establish telephony compatibility.

Before release, publish an explicit supported-device scope, verify backup exclusions and manifest permissions, and review applicable store distribution requirements. Document manufacturer-specific limitations discovered during validation.

## 10. Proposed defaults

The working name is Call Spam Blocker. Android 10 minimum, 30-day/1,000-entry retention, English and Brazilian Portuguese UI, and no custom allowlist are proposed MVP decisions. Future releases may add explicit trusted-number exceptions or temporary pauses without changing the basic contacts-only promise.

## 11. APK delivery and current scope

Deliver a signed APK for direct installation without the Play Store, with a reproducible build script and persistent local signing key for updates. The application must work through system-triggered background screening without keeping the UI open or running a permanent foreground service.

The implemented prototype covers visible non-contact calls, local rejection history, enable/pause, role setup, and guidance to Samsung's separate hidden-number blocking setting. It must label this limited capability explicitly. Unified hidden-number rejection and logging remain unimplemented and block a claim of full compliance. Real-device telephony and manufacturer behavior require validation as described in DEVICE_TESTS.md.
