<div align="center">

<img src="https://raw.githubusercontent.com/ajkumarnath/Nothing-Guard/main/assets/branding/nothing-guard-banner.png" alt="Nothing Guard | Intelligent Anti-Theft & Device Protection" width="90%">

<img src="https://raw.githubusercontent.com/ajkumarnath/Nothing-Guard/main/assets/branding/nothing-guard-logo.png" alt="Nothing Guard logo" width="170">

# NOTHING GUARD

### Intelligent Anti-Theft &amp; Device Protection

[![Release](https://img.shields.io/badge/Release-3.4.42-202020.svg)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
[![Status](https://img.shields.io/badge/Status-Community%20Testing-orange.svg)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
[![Android](https://img.shields.io/badge/Android-8.0%2B-brightgreen.svg)](https://developer.android.com)

**An independently developed Android device-protection application.**

[![Download APK](https://img.shields.io/badge/DOWNLOAD-Community%20Testing-16A34A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/ajkumarnath/Nothing-Guard/releases/download/v3.4.42/NothingGuard-v3.4.42-Community-PreRelease.apk)
[![Case Study](https://img.shields.io/badge/EXPLORE-Product%20Case%20Study-30363D?style=for-the-badge&logo=githubpages&logoColor=white)](https://ajkumarnath.github.io/case-studies/nothing-guard.html)

[Release details](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42) · [Disclaimer](DISCLAIMER.md) · [Privacy Policy](PRIVACY_POLICY.md) · [Permission Disclosures](PERMISSION_DISCLOSURES.md)

</div>

---

> [!IMPORTANT]
> **Community Testing Pre-release**
>
> Version **3.4.42 (version code 83)** is a voluntary testing build, not a production release. Nothing Guard cannot guarantee theft prevention, prevention of unauthorised access, or device recovery. Review the documentation below before installing or enabling protection features.

## Contents

- [About](#about)
- [Protection features](#protection-features)
- [Download and installation](#download-and-installation)
- [Important notification-processing disclosure](#important-notification-processing-disclosure)
- [Privacy and permissions](#privacy-and-permissions)
- [Release integrity](#release-integrity)
- [Repository boundaries](#repository-boundaries)

## About

Nothing Guard brings user-controlled device-protection features into one Android application. This public repository is a product showcase, documentation and release-distribution page. Application source code and security-sensitive implementation remain private.

| Release detail | Value |
|---|---|
| Application version | **3.4.42** |
| Version code | **83** |
| Release channel | Community Testing Pre-release |
| Minimum Android | Android 8.0 (API 26) |
| Target SDK | 37 |
| Package ID | `com.nothing.guard` |

## Protection features

| Feature | Purpose |
|---|---|
| **Protection dashboard** | Review protection status and available controls. |
| **Pocket Snatch** | Movement-awareness protection. |
| **Charging Guard** | Alerts associated with unexpected charging disconnection. |
| **SIM tamper awareness** | Protection associated with SIM changes. |
| **Intruder Selfie** | User-configured evidence capture feature. |
| **Safe Zone** | Location-aware protection preferences. |
| **Remote SMS Control** | Trusted-contact remote commands. See the important notification-processing disclosure below. |
| **Protection widgets** | At-a-glance status information on the home screen. |

Feature availability depends on Android version, device hardware, manufacturer restrictions, permissions, network availability and user configuration.

## Download and installation

1. Read the [Privacy Policy](PRIVACY_POLICY.md), [Permission and Special-Access Disclosures](PERMISSION_DISCLOSURES.md), and [Product Disclaimer](DISCLAIMER.md).
2. Open the [v3.4.42 Community Testing release](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42).
3. Download `NothingGuard-v3.4.42-Community-PreRelease.apk`.
4. Verify the APK's SHA-256 checksum against the value in [Release Integrity](#release-integrity).
5. If Android requests it, allow installation from the source used to open the APK.
6. Install the app and follow its in-app setup instructions.
7. Grant only the permissions and special access required by features you choose to use.

> [!WARNING]
> **Google Play Protect**
>
> Because this APK is distributed outside Google Play, Play Protect may warn about it or block the initial installation. First verify that the APK came from the official Nothing Guard release and check its published SHA-256 checksum. If you independently decide to proceed and Play Protect is blocking installation, you may need to temporarily pause Play Protect app scanning through Google Play Store settings. This reduces protection while paused. Re-enable Play Protect immediately after installation. Do not install the APK if its source or integrity cannot be verified.

## Important notification-processing disclosure

> [!CAUTION]
> **Notification Listener access is sensitive.** In version 3.4.42, when Remote SMS Control is armed and Notification Listener access is enabled, the service can inspect posted notification titles and message text, attempt to parse potential remote-command content, and pass a matching command to the handler when the sender can be matched to a trusted contact.

The SMS receiver processes incoming SMS commands from trusted numbers. Separately, the current Notification Listener provides a notification-text command path. Consequently, this version does **not** technically restrict remote-command processing to ordinary SMS broadcasts. Messaging notifications, potentially including RCS or notifications from other messaging apps, may be evaluated depending on the app, notification content, access and feature state.

Review the [Privacy Policy](PRIVACY_POLICY.md) and [Permission Disclosures](PERMISSION_DISCLOSURES.md) before enabling Notification Listener access or Remote SMS Control. This documentation describes the current implementation; it does not change it.

## Privacy and permissions

Depending on enabled features, Nothing Guard may request access to SMS, contacts, phone state, camera, location, notifications, Accessibility, Notification Listener, Device Administrator, display-over-other-apps, battery-optimisation exemption and other Android special access.

- [Privacy Policy](PRIVACY_POLICY.md)
- [Permission and Special-Access Disclosures](PERMISSION_DISCLOSURES.md)
- [Product Disclaimer](DISCLAIMER.md)

Review Android's permission prompts carefully. You can deny or later revoke permissions and special access, but dependent features may become unavailable or limited.

## Release integrity

**APK:** `NothingGuard-v3.4.42-Community-PreRelease.apk`

**SHA-256**
```text
6c833c3e77cc71de832fd5922c583231e82bd6b8584c1122e658d2c0ecec5b86
```

Always compare the checksum of the downloaded APK with the published value before installation.

## Repository boundaries

This repository provides public-facing product information, documentation and release distribution. It does not publish Android source code, project archives, signing keys, credentials or security-sensitive implementation details.

Nothing Guard is independent and is not affiliated with or endorsed by Nothing Technology Limited, Google LLC or Android.
