<div align="center">

<img src="https://raw.githubusercontent.com/ajkumarnath/Nothing-Guard/main/assets/branding/nothing-guard-banner.png" alt="Nothing Guard | Intelligent Anti-Theft & Device Protection" width="90%">

---

### NOTHING GUARD
<img src="https://raw.githubusercontent.com/ajkumarnath/Nothing-Guard/main/assets/branding/nothing-guard-logo.png" alt="Nothing Guard Logo" width="180">

### Intelligent Anti-Theft &amp; Device Protection

[![Release](https://img.shields.io/badge/Release-3.4.42-202020.svg)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
[![Status](https://img.shields.io/badge/Status-Community%20Testing-orange.svg)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)
[![Android](https://img.shields.io/badge/Android-8.0%2B-brightgreen.svg)](https://developer.android.com)

**An independently developed Android device-protection application.**

<p align="center">
  <a href="https://github.com/ajkumarnath/Nothing-Guard/releases/download/v3.4.42/NothingGuard-v3.4.42-Community-PreRelease.apk">
    <img src="https://img.shields.io/badge/⬇%20DOWNLOAD%20THE%20APK-Community%20Testing-16A34A?style=for-the-badge&logo=android&logoColor=white" alt="Download Nothing Guard APK">
  </a>
  &nbsp;
  <a href="https://ajkumarnath.github.io/case-studies/nothing-guard.html">
    <img src="https://img.shields.io/badge/EXPLORE-Product%20Case%20Study-30363D?style=for-the-badge&logo=githubpages&logoColor=white" alt="Explore Nothing Guard case study">
  </a>
</p>

<p align="center">
  <a href="https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42">Release details</a>
  &nbsp; · &nbsp;
  <a href="DISCLAIMER.md">Read disclaimer</a>
</p>

</div>

---

## About

Nothing Guard brings user-controlled device-protection features into one Android application. This public repository is a product showcase and release-distribution page. Application source code and security-sensitive implementation remain private.

**Current release:** 3.4.42 · **Version code:** 83 · **Channel:** Community Testing Pre-release

This is a pre-release build for voluntary community testing, not a production release. No guarantee is made that the application will prevent theft, unauthorised access or recover a lost device.

## Highlights

- **Protection dashboard:** Review protection status and controls.
- **Pocket Snatch:** Movement-awareness protection.
- **Charging Guard:** Alerts associated with unexpected charging disconnection.
- **SIM tamper awareness:** Protection associated with SIM changes.
- **Intruder Selfie:** User-configured capture feature.
- **Safe Zone:** Location-aware protection preferences.
- **Remote SMS Control:** Trusted-number commands, with the notification-processing limitation explained below.

Feature availability depends on Android version, device hardware, manufacturer restrictions, permissions and user configuration.

## Important installation information

**Before installing Nothing Guard, read both documents carefully:**

- [Privacy Policy](PRIVACY_POLICY.md)
- [Permission and Special-Access Disclosures](PERMISSION_DISCLOSURES.md)

These documents describe information the app may process, the permissions and special access it uses, and important behaviour of the current release. In particular, the Notification Listener may inspect message notifications and evaluate potential remote-command text when Remote SMS Control is armed and Notification Listener access is enabled. Messaging notifications, potentially including RCS, may be considered.

**Google Play Protect notice:** Because this APK is distributed outside Google Play, Play Protect may warn about it or block the initial installation. First verify that the APK came from the official Nothing Guard release and check its published SHA-256 checksum. If you still decide to proceed and Play Protect is blocking installation, you may need to temporarily pause Play Protect app scanning through the Google Play Store's Play Protect settings. This reduces protection while paused. Re-enable Play Protect immediately after installation. Do not install the APK if its source or integrity cannot be verified.

[Read the Privacy Policy](PRIVACY_POLICY.md) · [Review Permission Disclosures](PERMISSION_DISCLOSURES.md) · [Explore the Nothing Guard case study](https://ajkumarnath.github.io/case-studies/nothing-guard.html)

## Download and install

1. Read [Privacy Policy](PRIVACY_POLICY.md), [Permission Disclosures](PERMISSION_DISCLOSURES.md), and [the product disclaimer](DISCLAIMER.md) before installation.
2. Download the APK from the [v3.4.42 Community Testing release](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42).
3. Verify the APK's SHA-256 checksum shown below against the published release information.
4. If Android requests it, allow installation from the source used to open the APK.
5. Install and follow the in-app setup instructions.
6. Grant only permissions needed for the features you choose.

**Compatibility:** Android 8.0 (API 26) or later. Target SDK 37. Some features require compatible hardware and additional permissions. Android may restrict background activity or device-control behaviours.

## Remote command and notification processing

The SMS receiver processes incoming SMS commands from trusted numbers when Remote SMS Control is armed. Separately, the current Notification Listener can inspect posted notification titles and message text, attempt to parse potential remote-command text, and pass a matching command to the handler if the displayed sender can be matched to a trusted contact. As a result, this version does **not** technically restrict remote-command processing to ordinary SMS broadcasts. Messaging notifications, potentially including RCS or notifications from other messaging apps, may be evaluated when the required access and feature state are enabled.

Review the [Privacy Policy](PRIVACY_POLICY.md) and [Permission Disclosures](PERMISSION_DISCLOSURES.md) for the complete explanation before enabling Notification Listener access or Remote SMS Control.

## Privacy and permissions

Depending on enabled features, Nothing Guard may request SMS, contacts, phone state, camera, location, notifications, Accessibility, Notification Listener, Device Administrator, display-over-other-apps, battery-optimisation exemption and other Android special access. Review each Android permission prompt and enable only what you understand and intend to use.

- [Privacy Policy](PRIVACY_POLICY.md)
- [Permission and Special-Access Disclosures](PERMISSION_DISCLOSURES.md)
- [Product Disclaimer](DISCLAIMER.md)
- [Nothing Guard Case Study](https://ajkumarnath.github.io/case-studies/nothing-guard.html)

## Release integrity

APK: `NothingGuard-v3.4.42-Community-PreRelease.apk`

SHA-256:
```text
6c833c3e77cc71de832fd5922c583231e82bd6b8584c1122e658d2c0ecec5b86
```

## Project boundaries

This repository provides public-facing product information, documentation and release distribution. It does not publish Android source code, project archives, signing keys, credentials or security-sensitive implementation details. Nothing Guard is independent and is not affiliated with or endorsed by Nothing Technology Limited, Google or Android.

Read [DISCLAIMER.md](DISCLAIMER.md) before installing.
