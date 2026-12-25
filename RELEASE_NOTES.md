# Nothing Guard 3.4.42

<div align="center">

[![Community Testing](https://img.shields.io/badge/Channel-Community%20Testing-orange)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
[![Version](https://img.shields.io/badge/Version-3.4.42-202020)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
[![Version Code](https://img.shields.io/badge/Version%20Code-83-555555)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)

**Community Testing Pre-release**

[![Download APK](https://img.shields.io/badge/DOWNLOAD-Community%20Testing-16A34A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/ajkumarnath/Nothing-Guard/releases/download/v3.4.42/NothingGuard-v3.4.42-Community-PreRelease.apk)

</div>

> [!IMPORTANT]
> This build is for voluntary community testing. It is not a production release. No guarantee is made that the application will prevent theft, unauthorised access or recover a device.

## Release information

| Item | Value |
|---|---|
| Version name | **3.4.42** |
| Version code | **83** |
| Release channel | Community Testing Pre-release |
| Minimum Android | Android 8.0 (API 26) |
| Target SDK | 37 |
| Package ID | `com.nothing.guard` |

## Download

- [Download APK](https://github.com/ajkumarnath/Nothing-Guard/releases/download/v3.4.42/NothingGuard-v3.4.42-Community-PreRelease.apk)
- [GitHub release page](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
- [Product disclaimer](DISCLAIMER.md)
- [Privacy Policy](PRIVACY_POLICY.md)
- [Permission Disclosures](PERMISSION_DISCLOSURES.md)

## Compatibility

Feature availability depends on Android version, device hardware, manufacturer restrictions, permissions, network availability and user configuration. Some features require additional Android permissions or special access.

## Remote command and notification processing

Remote SMS Control includes an SMS receiver that processes supported commands from trusted numbers.

**Important implementation detail:** Version 3.4.42 also contains a Notification Listener command path. When Remote SMS Control is armed and Notification Listener access is enabled, the service can inspect notification titles and message text, attempt to parse potential remote-command content, and pass matching content to the remote-command handler when the sender can be matched to a trusted contact.

Therefore, this release must **not** be described as technically limited to ordinary SMS. Depending on the messaging app and notification content, messaging notifications, potentially including RCS, may be evaluated.

See [Permission Disclosures](PERMISSION_DISCLOSURES.md) and the [Privacy Policy](PRIVACY_POLICY.md) before enabling these features.

## Permissions

Depending on enabled features, Android may request SMS, contacts, phone state, camera, location, notifications, Accessibility, Notification Listener, Device Admin, display-over-other-apps and other special access. Review each permission request and grant only what is needed.

## APK integrity

**File:** `NothingGuard-v3.4.42-Community-PreRelease.apk`

**SHA-256**
```text
6c833c3e77cc71de832fd5922c583231e82bd6b8584c1122e658d2c0ecec5b86
```

Verify the downloaded APK against this checksum before installation.

## Project boundaries

The public repository is a showcase and release-distribution repository. Application source code, project archives, signing materials, credentials and security-sensitive implementation details remain private.
