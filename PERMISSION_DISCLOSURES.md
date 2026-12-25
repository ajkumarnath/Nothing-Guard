# Nothing Guard | Permission & Special-Access Disclosures

<div align="center">

[![Version](https://img.shields.io/badge/Version-3.4.42-202020)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
[![Version Code](https://img.shields.io/badge/Version%20Code-83-555555)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
[![Platform](https://img.shields.io/badge/Platform-Android-brightgreen)](https://developer.android.com)

**Package:** `com.nothing.guard`

</div>

> [!IMPORTANT]
> This document describes permissions and special access declared or used by the inspected project. A declaration does not mean that every feature is active at all times. Android controls runtime permission prompts and special-access screens. Enable only features and access that you understand and intend to use.

## Contents

- [Runtime permissions](#runtime-permissions)
- [Special access and system capabilities](#android-special-access-and-system-level-capabilities)
- [Critical Notification Listener disclosure](#critical-notification-listener-disclosure)
- [Diagnostics and log sharing](#diagnostic-logging-and-user-initiated-sharing)
- [Denial and revocation](#permission-denial-and-revocation)
- [Contacts](#contacts)

## Runtime permissions

| Permission | Why it is used | Feature / user impact |
|---|---|---|
| `RECEIVE_SMS` | Receives Android-delivered SMS messages for the remote-command receiver. | When Remote SMS Control is armed, incoming SMS sender and body are checked against configured trusted contacts and supported commands. The Notification Listener also provides a separate notification-text command path. |
| `SEND_SMS` | Sends security alerts and replies to remote commands. | Used for SIM-change alerts, command responses and location replies. SMS charges or carrier limits may apply. |
| `READ_CONTACTS` | Resolves a contact display name shown as a notification sender to a phone number. | Used by the Notification Listener when it attempts to match notification senders with trusted contacts. |
| `READ_PHONE_STATE` | Reads phone/SIM-related state. | Used by SIM-tamper protection and related phone-state checks. |
| `READ_PHONE_NUMBERS` | Declared for access to the device's phone-number information on supported Android versions. | The reviewed feature setup flow does not request this permission directly; it remains declared in the manifest. Its necessity should be re-evaluated separately before any removal. |
| `ACCESS_FINE_LOCATION` | Obtains precise device location. | Used for location responses and Safe Zone/geofence features that need an accurate location. |
| `ACCESS_COARSE_LOCATION` | Obtains approximate device location. | Used as a location permission option; the setup flow accepts either coarse or fine location for its location-access action. |
| `ACCESS_BACKGROUND_LOCATION` | Allows location-based Safe Zone/geofence monitoring when the app is not in the foreground. | Background location is sensitive. The manifest declares it; the inspected setup flow requests foreground location first and does not itself request background location in the shown flow. |
| `CAMERA` | Accesses the camera for evidence capture and camera-flash effects. | Intruder Selfie and camera-based alert effects require camera access. Evidence capture is triggered by the configured security feature, not ordinary browsing. |
| `POST_NOTIFICATIONS` | Allows Nothing Guard to post protection and status notifications on Android versions that require runtime notification permission. | Used for user-visible protection and foreground-service notifications. |
| `WRITE_EXTERNAL_STORAGE` | Legacy storage permission for older Android versions. | The inspected permission flow requests it for camera/evidence setup only on Android 9 and earlier. Modern Android storage access follows scoped-storage rules. |

## Android special access and system-level capabilities

| Access / declaration | Why it is used | Feature / user impact |
|---|---|---|
| Notification Listener (`BIND_NOTIFICATION_LISTENER_SERVICE`) | Receives callbacks about posted and removed notifications and can inspect notification extras. | **Sensitive access.** The service reads notification title and text, parses potential remote-command text, checks trusted contacts (including resolving contact names), and may invoke the remote-command handler. Messaging notifications, potentially including RCS, may be considered when Remote SMS Control is armed. |
| Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`) | Requests accessibility events, access to interactive windows and key-event filtering. | `PowerButtonAccessibilityService` uses accessibility to detect/intercept the system power-menu interaction and show Nothing Guard's decoy power menu. This is broad system-level access. |
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Allows the app to display alert/overlay UI above other apps. | Used by Intruder Selfie / Lost Protocol overlay effects. Granted separately in Android special app access settings. |
| Device Administrator (`BIND_DEVICE_ADMIN` receiver) | Requests the `watch-login` and `force-lock` device-admin policies. | Used to detect failed lock-screen authentication attempts for Intruder Selfie and request a device lock for supported remote security actions. Android displays the specific policy powers. |
| Ignore battery optimisations (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) | Requests exemption from Doze/battery optimisation restrictions. | The Pocket Snatch setup flow requests this so background monitoring can remain active more reliably. It can increase battery consumption. |
| Modify system settings (`WRITE_SECURE_SETTINGS`) | Declared as a protected permission. | The README describes an optional manual ADB grant for remote location actions that enable location/mobile-data settings. This is not an ordinary runtime permission and is not granted through a standard permission dialog. |
| Do Not Disturb (`ACCESS_NOTIFICATION_POLICY`) | Declares access to notification policy. | Relevant to app behaviour that interacts with notification/audio policy. Manage special access through Android where required. |
| Foreground service permissions | Declares foreground service and special-use/media-playback service types. | Supports user-visible ongoing protection monitoring and alarm playback. Android displays foreground-service notifications as applicable. |
| Boot completed (`RECEIVE_BOOT_COMPLETED`) | Receives the system boot-completed event. | Allows the boot-resilience receiver to restore supported protection behaviour after device restart. |
| Wake lock (`WAKE_LOCK`) | Keeps the CPU awake during selected active security operations. | Used by monitoring and alert operations; can affect battery use. |
| Internet / network state (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`) | Provides network access and network-state checks. | Used for Google Drive operations and Safe Zone Wi-Fi-related behaviour. |
| Vibration / audio (`VIBRATE`, `MODIFY_AUDIO_SETTINGS`) | Supports haptic alerts and audio behaviour. | Used for vibration and alarm/audio effects. |

## Critical Notification Listener disclosure

> [!CAUTION]
> **Notification Listener access is not merely a notification-display feature in this release.** The version 3.4.42/code 83 source contains an active notification-to-command route.

When Remote SMS Control is armed:

1. The Notification Listener receives a posted notification.
2. It reads the notification title, text and expanded text.
3. It attempts to parse the message text as a supported remote command.
4. It checks the displayed sender against trusted contacts. If the title is a contact name, it can query Contacts for matching phone numbers.
5. If the sender is matched, it calls the same remote-command handler used by SMS control.

As a result, this version does **not** enforce an ordinary-SMS-only command rule. Messaging notifications, potentially including RCS notifications or notifications from other messaging apps, may be evaluated. The app's notification-listener source, manifest declaration and runtime behaviour have not been changed by this documentation update.

Do not describe this version as technically excluding RCS or all notification-originated commands. Review the [Privacy Policy](PRIVACY_POLICY.md) before enabling Notification Listener access.

## Diagnostic logging and user-initiated sharing

The source logger writes diagnostic entries to app-private storage and keeps a bounded in-memory history. The log file is trimmed when it exceeds approximately 2 MB.

Some forced log entries include:

- SMS sender numbers
- Trusted-contact values
- Command text
- Notification titles
- Notification message text

The app exposes a user-initiated share action for diagnostic logs. Review the log before choosing a recipient or destination in Android's share sheet.

## Permission denial and revocation

Users can deny runtime permissions and revoke permissions or special access later in Android Settings. Features that depend on denied or revoked access may be unavailable, partially functional or unable to operate in the background.

Nothing Guard should not be assumed to provide full protection when required permissions or special access are disabled.

## Contacts

| Purpose | Contact |
|---|---|
| Privacy and developer enquiries | **ajit.nath.00@gmail.com** |
| Technical support | **com.nothing.guard@gmail.com** |

---

<details>
<summary><strong>Source and interpretation note</strong></summary>

This document is based on the version 3.4.42/code 83 Android manifest, `FeaturePermissionFlow`, `NothingNotificationListenerService`, `SmsCommandReceiver`, accessibility-service configuration, device-admin policy declaration and project README.

A manifest declaration alone is not proof that a permission is actively used by every feature. Any future change to permission declarations or notification-command behaviour requires this disclosure to be reviewed again.

</details>
