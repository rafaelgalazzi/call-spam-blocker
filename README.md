# Call Spam Blocker

[Documentação em português brasileiro](README.pt-BR.md)

Native Android app that rejects eligible incoming calls from visible numbers outside the device's contacts. It does not depend on spam reputation, so a recognized business is still rejected when its number is not a saved contact. Android 10 or newer is required.

## Install an APK

1. Build the signed APK below, or use `artifacts/call-spam-blocker-release.apk` from this workspace after a successful build.
2. Copy **only the APK** to the phone, open it in Files, and allow that application to install unknown apps if Android asks. No Play Store account or computer connection is required for installation.
3. Open Call Spam Blocker and tap **Enable filtering / Ativar filtro**. Accept the system prompt selecting it for caller ID and call screening.
4. Return to the app and check **Visible-number filter enabled / Filtro de números visíveis ativado**. The normal Phone application remains your dialer.
5. Make controlled test calls from a saved contact and an unsaved number, then repeat with the screen locked and after removing the app from recents.

Updates must use the same application ID and signing key. Android will reject updates signed with a different key. Debug and local release APKs use different keys; switching between them requires uninstalling first, which deletes local history.

The application ID is `com.callspamblocker.app`. This generic ID replaces the initial development identifier. If you installed an APK from before this change, Android treats this APK as a separate app: enable its screening role again, then remove the old app if no longer needed. Previous app history and settings are not migrated.

## Build

Install JDK 17, Android SDK Platform 36, and SDK Build Tools 36.0.0. Set `JAVA_HOME` and `ANDROID_HOME` (or configure `sdk.dir` in an untracked `local.properties`). The Gradle wrapper downloads Gradle 9.3.1; dependencies require Internet access on the build computer. The app itself has no Internet permission.

On Windows PowerShell:

```powershell
.\scripts\Build-Apk.ps1
```

This builds an optimized, non-debuggable release APK, signs it with a locally generated RSA key, and copies it to `artifacts/call-spam-blocker-release.apk`, alongside its SHA-256 checksum. No Play Store publishing is involved.

The script stores the private signing key and its generated password in `.local/signing`, excluded from Git. **Keep a private backup of that directory for future updates. Never send it with the APK.** Do not delete or regenerate the key for an existing installation.

For a development APK:

```powershell
.\scripts\Build-Apk.ps1 -Configuration Debug
```

Android Studio can also open the root folder. `assembleDebug` produces a signed development APK; a direct `assembleRelease` without the script or signing environment variables produces an unsigned artifact. For release signing outside PowerShell, provide `BLOCKER_KEYSTORE`, `BLOCKER_STORE_PASSWORD`, and `BLOCKER_KEY_PASSWORD` with alias `local-app`.

## Behavior and limits

History shows up to 10 calls per page, newest first. Use **Previous** and **Next** below the list. Today's count and **Clear history** apply across all pages.

- Android binds the screening service when needed, including when the UI is closed. No permanent service, polling, wake lock, boot receiver, or notification is required. Idle worker threads time out after ten seconds.
- The manifest requests no runtime permissions. In particular, it deliberately omits `READ_CONTACTS`: Android excludes contact calls before invoking the service. Do not add that permission without redesigning the policy.
- Settings are read off the main thread. A one-second fallback allows the call if the setting cannot be read in time. Android's own deadline is five seconds. This favors not losing calls on internal failures rather than claiming infallible blocking.
- The filter does not alter Do Not Disturb, notification policy, ringer settings, or other apps' notifications. Manufacturer dialer behavior still needs physical-device validation.
- Rejection requests are stored locally in SQLite, newest first, for up to 30 days / 1,000 entries. History failure never delays a screening response. Process termination between rejection and storage can leave a missing event.
- Pausing persists across process restarts. The role is checked when returning to the UI. Force-stop, disabling the app, selecting another screening provider, and device restrictions can interrupt coverage. Test reboot after first unlock on the target device.
- Unsaved legitimate callers are also rejected. Contact matching and caller identity are supplied by Android, not authenticated by this app.

### Hidden numbers remain an unmet release requirement

The public `CallScreeningService` API does not deliver restricted, unknown, unavailable, or payphone presentations. This implementation therefore **does not claim full protection**. It explicitly labels the visible-number filter and explains the remaining gap.

On Samsung Phone, the user can separately enable unknown/private caller blocking in Phone → Settings → Block numbers. This app can open general call settings but cannot verify that switch or obtain a reliable history of calls blocked there. That combination requires device testing; it does not meet the spec's mandatory unified hidden-number blocking/history requirement. No hidden-number events are fabricated. The full-scope product remains a prototype until that requirement is resolved.

## Implementation

Kotlin with Android framework views, `SharedPreferences`, and `SQLiteOpenHelper`. This deliberately replaces the spec's original Compose/Room/DataStore proposal to keep the simple interface and APK small. There are no third-party runtime frameworks other than Kotlin's standard library. English and Brazilian Portuguese, system dark mode, scalable text, and virtualized history rows are included.

## Checks

```powershell
.\gradlew.bat --gradle-user-home .gradle-user-home testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
# With an emulator or test device connected:
.\gradlew.bat --gradle-user-home .gradle-user-home connectedDebugAndroidTest
```

Unit tests cover response ordering, timeout races, policy exclusions, and storage/submission failures. Instrumentation tests cover retention, repeated calls, deletion, and persistence. Physical telephony tests are required before relying on the filter; JVM tests cannot establish device call-routing behavior. See [DEVICE_TESTS.md](DEVICE_TESTS.md).

Platform references: [CallScreeningService](https://developer.android.com/reference/android/telecom/CallScreeningService), [screen calls](https://developer.android.com/develop/connectivity/telecom/dialer-app/screen-calls), [role selection](https://developer.android.com/reference/android/app/role/RoleManager).
