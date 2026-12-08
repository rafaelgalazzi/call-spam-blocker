# Device validation

Use a test phone and consenting callers. Record model, Android/One UI version, carrier, SIM, APK version, and outcome. A successful build is not a successful telephony test. Do not test by calling real emergency services.

| Scenario | Expected result |
| --- | --- |
| First install and role prompt declined | Setup required; no claim of active filtering |
| Role granted, toggle enabled | Visible-number filter enabled; hidden-number notice still visible |
| Unsaved visible number, including a recognized business | Rejection without ringing/vibration; one local event under normal storage conditions |
| Saved contact, including +55 and locally formatted variants | App does not reject the call |
| Paused filter | Normal calling behavior; no new rejection event |
| Screen locked and UI removed from recents | Same filtering behavior as with UI visible |
| Reboot and first unlock | Saved toggle and role still effective |
| Role changed to another app | On returning, this app shows setup required |
| Force-stop then reopen | Check role/status and repeat incoming tests; no claim of coverage while force-stopped |
| Each SIM and call waiting | Validate independently on the target carrier/device |
| Notifications, messages, alarms | Existing behavior and settings unchanged |
| Repeated calls | Separate history rows, accurate local timestamps |
| Add caller to contacts | Subsequent calls pass once Android recognizes the contact |
| Clear or delete history | Only the app's chosen rows disappear; phone call log untouched |
| Hidden/private number | App cannot screen it; test Samsung's separate setting and document the missing app history |
| Offline operation | Works without app Internet connectivity; cellular calling still required |
| APK update signed with the same key | Installs over the previous version, preserving settings/history |

Also verify large fonts, light/dark mode, TalkBack labels, rotation, and role prompt cancellation. Capture call-screening latency on both cold and warm starts; target under 500 ms and require response within five seconds. Full-scope release remains blocked by hidden-number rejection and logging coverage.

## Recorded validation on December 8, 2026

The emulator results below were recorded before the application ID was changed to `com.callspamblocker.app`; they validate the same filtering implementation, not installation under the renamed ID.

- Six JVM tests passed for policy exclusions, response ordering, deadline races, and failure handling.
- Six instrumentation tests passed on the Android 16 Medium Phone emulator: four SQLite history tests and two UI/manifest tests.
- The optimized signed release APK installed and launched successfully; a subsequent APK update preserved the enabled setting and screening role.
- The normal system role-selection flow granted the screening role without a runtime permission prompt.
- With the UI in the background, a simulated call from `5550103` was rejected by `ContactScreeningService`. Telecom logged `SCREENING_COMPLETED` with `Reject`; the app displayed one local rejection entry for that number. The observed interval from service binding to response was approximately 10 ms in this single emulator run, not a device-wide latency guarantee.
- The Brazilian Portuguese interface was inspected on the release build. The APK signature was verified with Android SDK `apksigner`.

Not yet validated: real Samsung A57 telephony, physical saved-contact calls, carrier/dual-SIM behavior, reboot and OEM power restrictions, audible/vibration behavior on hardware, and hidden-number blocking/logging. Emulator results do not establish these properties.
