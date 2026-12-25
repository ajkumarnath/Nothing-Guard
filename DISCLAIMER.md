# Nothing Guard | Product Disclaimer

<div align="center">

**INTELLIGENT ANTI-THEFT & DEVICE PROTECTION**

[![Independent Project](https://img.shields.io/badge/Project-Independent-30363D)](#brand-independence-and-design-inspiration)
[![Testing](https://img.shields.io/badge/Status-Community%20Testing-orange)](https://github.com/ajkumarnath/Nothing-Guard/releases/tag/v3.4.42)

</div>

> [!NOTE]
> This document preserves the original first-install disclaimer wording from the Nothing Guard development archive identified below. The operational disclosures following it clarify the current public release documentation.

## Contents

- [First-install disclaimer](#first-install-disclaimer)
- [Brand independence and design inspiration](#brand-independence-and-design-inspiration)
- [Permissions and device access](#permissions-and-device-access)
- [Privacy and data handling](#privacy-and-data-handling)
- [Remote SMS Control and notification processing](#remote-sms-control-and-notification-processing)
- [Version references](#version-references)

---

## First-install disclaimer

### NOTHING GUARD

**INTELLIGENT ANTI-THEFT & DEVICE PROTECTION**

### DISCLAIMER

Nothing Guard is designed to provide an additional layer of device security and protection. It is intended to complement, not replace, the security features and safeguards provided by Android and your device manufacturer.

Nothing Guard cannot guarantee the prevention of theft, unauthorised access or loss of your device. Remaining vigilant and taking appropriate precautions are the most effective ways to reduce the risk of device theft.

The availability, compatibility and performance of individual features depend on your device's hardware, software, Android version, manufacturer-specific restrictions and system permissions. Although Nothing Guard has been specifically designed with support for the Nothing Phone (4a) in mind, certain features may not be available or may function differently on other devices.

By selecting I Understand and proceeding to use Nothing Guard, you acknowledge these limitations and agree that the developer shall not be held liable for device theft, loss, unauthorised access or feature limitations arising from device compatibility or system restrictions.

For assistance, feedback or support, contact the Nothing Guard team using the contact details provided in the About section of the app.

### Brand independence and design inspiration

Nothing Guard is an independently developed application and is not affiliated with, endorsed by, sponsored by, or officially associated with Nothing Technology Limited, Google LLC, or the Android platform. It does not represent itself as an official product or service of these entities. Its visual presentation draws inspiration from the distinctive design language and user-interface experience of Nothing OS. This is an independent creative choice intended solely as a design reference and does not imply any official partnership, endorsement, or commercial relationship.

### Permissions and device access

Depending on the features you choose to activate, Nothing Guard may request access to device and SIM information, SMS, contacts, location (including background location), camera, notifications and certain specialised Android settings or services, including Accessibility, Device Administrator, display-over-other-apps and battery-optimisation access. These permissions and access privileges support related functions such as SIM-change alerts, trusted-contact SMS commands, location assistance, Safe Zone monitoring, Intruder Selfie and protection notifications. Some features may be unavailable or operate with limitations if access is denied, revoked, restricted by Android, or limited by your device manufacturer. You can review or revoke permissions through Android settings.

### Privacy and data handling

Nothing Guard stores application settings and security configurations locally on your device. Information accessed by individual features is used to provide their associated functions. When Intruder Selfie is activated, captured photographs and videos are saved locally and may also be queued for upload to your personal Google Drive account if it is connected. Settings backups are encrypted before upload and are initiated by you. Location information may be accessed for location-related security functions and shared with configured trusted contacts through supported SMS responses when the relevant remote command is used. SMS and contact information support the application's associated alert and remote-control functions. Google Drive authentication and cloud transfers are handled through Google's services. Information stored in your Google Drive is also subject to Google's applicable terms and privacy policies.

---

## Remote SMS Control and notification processing

> [!CAUTION]
> **The public release documentation must not be interpreted as an ordinary-SMS-only restriction.** In version 3.4.42 (version code 83), the Notification Listener can inspect notification titles and message text when Notification Listener access is enabled. When Remote SMS Control is armed, it can attempt to parse notification text as a remote command and pass matching content to the remote-command handler if the displayed sender can be matched to a trusted contact.

The app also has an SMS receiver that processes incoming SMS commands. The notification-based path is separate from the SMS broadcast path. Depending on the messaging app and the content exposed in its notifications, notifications from messaging applications, potentially including RCS, may be evaluated.

This disclosure corrects older public wording that described remote command processing as ordinary-SMS-only. It documents the current behaviour and does not modify or disable it.

For implementation and data-handling detail, see:

- [Privacy Policy](PRIVACY_POLICY.md)
- [Permission and Special-Access Disclosures](PERMISSION_DISCLOSURES.md)

Remote-command operation remains dependent on trusted-contact configuration, feature state, Android access, device state and the availability of the relevant messaging or mobile-network service.

## Version references

| Reference | Value |
|---|---|
| First-install disclaimer source | Version 3.4.41 |
| First-install disclaimer version code | 82 |
| Public release documented by the companion disclosures | Version 3.4.42 |
| Public release version code | 83 |
| Platform | Android |

The version references are intentionally distinguished: the first-install wording is reproduced from the identified earlier archive, while the operational notification-processing disclosure reflects the public 3.4.42/code 83 documentation.

This document is not a guarantee of protection, a legal opinion, or a replacement for the applicable terms and privacy policies of Android, Google or mobile-network providers.
