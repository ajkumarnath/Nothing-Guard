# Nothing Guard | Privacy Policy

<div align="center">

[![Application](https://img.shields.io/badge/Application-Nothing%20Guard-202020)](https://github.com/ajkumarnath/Nothing-Guard)
[![Version](https://img.shields.io/badge/Version-3.4.42-555555)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
[![Android](https://img.shields.io/badge/Platform-Android-brightgreen)](https://developer.android.com)

**Effective date:** 25 December 2026  
**Package:** `com.nothing.guard`

</div>

| Contact | Address |
|---|---|
| Developer / privacy | ajit.nath.00@gmail.com |
| Technical support | com.nothing.guard@gmail.com |

> [!IMPORTANT]
> This policy describes behaviour found in the Nothing Guard project source corresponding to version **3.4.42 (version code 83)**. It documents the inspected source/release and does not itself change application behaviour.

## Contents

1. [Scope and important implementation note](#1-scope-and-important-implementation-note)
2. [Information processed by the app](#2-information-processed-by-the-app)
3. [How information is used](#3-how-information-is-used)
4. [SMS and notification processing](#4-sms-and-notification-processing)
5. [Storage and sharing](#5-storage-and-sharing)
6. [Third-party services and recipients](#6-third-party-services-and-recipients)
7. [Permissions and user control](#7-permissions-and-user-control)
8. [Retention and deletion](#8-retention-and-deletion)
9. [Security](#9-security)
10. [Children's privacy](#10-childrens-privacy)
11. [Changes to this policy](#11-changes-to-this-policy)
12. [Contact](#12-contact)

---

## 1. Scope and important implementation note

This policy describes the behaviour found in the Nothing Guard project source corresponding to version **3.4.42 (version code 83)**. It is documentation for this source/release and does not itself change the application's behaviour.

> [!CAUTION]
> **Notification Listener disclosure:** If Remote SMS Control is armed and Notification Listener access is enabled, `NothingNotificationListenerService` reads notification title and message text, attempts to parse the text as a remote command, and may pass a matching command to the remote-command handler when the displayed sender can be matched to a trusted contact. For contact display names, the service may query the user's contacts for phone numbers.
>
> Consequently, this version does not technically restrict remote command execution to ordinary SMS broadcasts. Notification content from messaging applications, potentially including RCS or other message types, may be considered. Users should understand this behaviour before enabling Notification Listener access or Remote SMS Control.

## 2. Information processed by the app

Depending on which protections and permissions the user enables, Nothing Guard processes the following information on the device:

| Information category | What may be processed and why |
|---|---|
| **SMS content and sender details** | Incoming SMS payloads are examined when Remote SMS Control is armed. The app checks the sender against the trusted-contact list and parses the message for supported commands. The notification-listener path separately examines notification titles and message text. Diagnostic logging can include sender numbers, trusted-contact values, command text, notification titles and notification message text. |
| **Contacts** | Contact phone numbers may be read to resolve a sender display name appearing in a notification and compare the resolved number with trusted contacts. Contact access is requested for the contact-name notification setup action. |
| **Phone and SIM state** | Phone state and SIM/subscription information are used for SIM-tamper protection and related device status checks. The app may send an SMS alert to a configured backup contact when a SIM change is detected. |
| **Location** | Location is used for Safe Zones/geofencing and remote location requests. A remote location command can cause the app to obtain a device location and send a map link by SMS to the requesting sender. Location permission may include background access for geofence monitoring. |
| **Camera and evidence** | When Intruder Selfie is enabled and its trigger conditions occur, the app can use the camera to capture evidence. The project describes timestamped evidence stored locally under `DCIM/NothingGuard` and queued for Google Drive backup. |
| **Device and protection settings** | The app stores configuration such as trusted contacts, protection states, Safe Zone settings and the selected Google Drive account/scope state in app preferences. |
| **Diagnostic logs** | The app writes diagnostic log entries to an app-private file named `nothingguard_debug_logs.txt`. The logger keeps a bounded in-memory log and trims the file after it exceeds approximately 2 MB. Some security and command-related log calls are forced, independent of the optional debug-logging preference. Logs can be shared by the user through Android's share sheet. |
| **Google account and Drive data** | If the user connects Google Drive, the app uses Google sign-in authorization and the `drive.file` scope. The implementation creates or uses a `NothingGuard` Drive folder and supports uploading evidence and settings-backup files. Settings backup files are encrypted by the app before upload. Google processes account authentication and Drive storage under Google's own terms and privacy policy. |

## 3. How information is used

Information is used to provide the features the user enables, including theft-response alerts, trusted-contact command authorization, SIM-tamper alerts, location responses, Safe Zone transitions, evidence capture, diagnostics and optional cloud backup.

The app's source contains no app-operated account-registration service or remote tracking-server workflow. However, Google services are contacted when Google sign-in or Drive features are used, and SMS messages are sent through the device's mobile network when the relevant feature is used.

## 4. SMS and notification processing

When Remote SMS Control is armed, the SMS receiver obtains the SMS payload delivered by Android's `SMS_RECEIVED` broadcast, checks the sender against trusted contacts and processes supported command text. Some commands may cause the app to lock the device, activate or silence an alarm, activate Lost Protocol, or obtain and return location information. The app may send SMS responses to the requesting trusted number.

Separately, the current Notification Listener can inspect posted notification title and text and attempt to interpret message text as a remote command. This means notification-originated content is not guaranteed to be excluded from command processing in this version.

> [!WARNING]
> Notification access should not be treated as passive in this release. Depending on the messaging app and what it exposes in notifications, content from messaging notifications, potentially including RCS, may be evaluated when the required access and feature state are enabled.

This disclosure is provided rather than implying that only ordinary SMS can trigger commands.

## 5. Storage and sharing

App preferences and diagnostic logs are stored in the app's private storage area. Evidence files are stored locally as described above. The app can upload selected evidence and settings-backup files to the user's connected Google Drive account.

Diagnostic logs are not automatically described by the reviewed implementation as being uploaded to the developer; the app provides a user-initiated Android share action for logs. A user who shares logs chooses the destination in Android's share interface and should review their contents first.

## 6. Third-party services and recipients

| Recipient / service | When information is shared |
|---|---|
| **Google Sign-In / Google Drive** | Used when the user connects an account and chooses cloud backup or related Drive features. Google receives the information required to authenticate and perform the requested Drive operations. |
| **Mobile network operators and SMS recipients** | SMS alerts, command responses and location replies are transmitted through the user's carrier to the configured or requesting phone number. |
| **Other apps chosen through Android sharing** | Diagnostic logs may be shared when the user invokes the share action and selects a destination. |

The reviewed project code does not establish that the developer receives a copy of the user's SMS, contacts, location or camera evidence through a developer-operated backend.

## 7. Permissions and user control

Android permissions and special access are requested for specific features. Users can decline permissions or revoke them later in Android Settings. A feature that depends on revoked permission or special access may stop working or become limited.

See [Permission and Special-Access Disclosures](PERMISSION_DISCLOSURES.md) for the declared permissions and special access in this version.

## 8. Retention and deletion

- App-private preferences and diagnostic files remain on the device until cleared by the app, removed through available app controls, or deleted when the app's data is cleared/uninstalled, subject to Android behaviour and backup settings.
- The diagnostic log file is bounded by the implementation.
- Evidence stored locally remains until the user deletes it or clears app data.
- Files uploaded to Google Drive remain subject to the user's Drive storage and deletion controls.
- Users should separately delete cloud copies from Drive if they no longer want them retained there.

This source review does not establish a universal automatic retention period for every evidence file or cloud backup. Users should manage local and Drive copies directly.

## 9. Security

Nothing Guard uses Android's app-private storage for its internal preferences and diagnostic file, Android permission and special-access controls, trusted-contact checks for remote commands, and Google OAuth authorization for Drive access.

No software can guarantee absolute security. Users should keep Android and the app updated, protect their device lock credential, configure trusted contacts carefully, and review diagnostic logs before sharing them.

## 10. Children's privacy

Nothing Guard is a device-security utility and is not designed as a service for children to provide personal information to the developer. The project does not establish a separate child-directed data collection service.

## 11. Changes to this policy

This document may be updated when the app's data practices or implementation change. The effective date at the top should be checked when reviewing a copy of this policy.

## 12. Contact

For privacy questions or requests: **ajit.nath.00@gmail.com**  
For technical support: **com.nothing.guard@gmail.com**

---

> [!NOTE]
> **Documentation limitation:** This policy was prepared from inspection of the version 3.4.42/code 83 project source. It is not a legal opinion, independent security certification, or confirmation of Google Play policy eligibility. The Notification Listener behaviour described above remains present in the source and has not been altered by this documentation-only update.
