package com.nothing.guard.ui.screens

import com.nothing.guard.ui.theme.SettingsTypography
import com.nothing.guard.ui.theme.NType82Regular
import com.nothing.guard.ui.theme.ManropeSemiBold
import com.nothing.guard.ui.theme.ManropeRegular

import androidx.compose.foundation.background
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PermDeviceInformation
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothing.guard.DeviceUtils
import com.nothing.guard.ui.components.DeviceHeroCard
import com.nothing.guard.ui.components.FeatureCard
import com.nothing.guard.ui.components.RoundedCardContainer
import com.nothing.guard.ui.components.ThemePicker
import com.nothing.guard.ui.theme.AppTheme
import com.nothing.guard.ui.theme.DarkModeOption
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.aspectRatio


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    hasPhonePermission: Boolean,
    hasNotificationPermission: Boolean,
    hasLocationPermission: Boolean,
    hasSmsPermission: Boolean,
    hasAccessibilityAccess: Boolean,
    hasNotificationListenerAccess: Boolean,
    hasDndAccess: Boolean,
    hasBatteryExemption: Boolean,
    hasCameraPermission: Boolean,
    hasOverlayPermission: Boolean,
    hasDeviceAdmin: Boolean,
    onRequestAppPermissions: (String) -> Unit,
    onRequestLocationPermissions: () -> Unit,
    onRequestCameraPermissions: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onRequestGoogleDriveConnect: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    highlightId: String? = null
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        topBar = {
            SettingsCollapsingTopBar(
                if (highlightId == null) "Manage Permissions" else "Permission needed",
                onBack ?: {},
                scrollBehavior
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Device Security & Protection
            if (highlightId == null || highlightId in setOf("phone", "device_admin", "accessibility")) {
                Text(
                    text = "Device Security & Protection",
                    style = SettingsTypography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                RoundedCardContainer(
                    spacing = 1.dp,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    if (highlightId == null || highlightId == "phone") FeatureCard(
                        title = "Phone State",
                        description = "Required to detect SIM removal and changes.",
                        icon = Icons.Default.PermDeviceInformation,
                        isChecked = hasPhonePermission,
                        onCheckedChange = { onRequestAppPermissions("phone") },
                        isHighlighted = highlightId == "phone",
                        grouped = true
                    )
                    if (highlightId == null || highlightId == "device_admin") FeatureCard(
                        title = "Device Admin",
                        description = if (hasDeviceAdmin) "Device admin active" else "Required to detect incorrect lock screen password attempts",
                        icon = Icons.Default.AdminPanelSettings,
                        iconColor = if (hasDeviceAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        isChecked = hasDeviceAdmin,
                        onCheckedChange = { onRequestDeviceAdmin() },
                        isHighlighted = highlightId == "device_admin",
                        grouped = true
                    )
                    if (highlightId == null || highlightId == "accessibility") FeatureCard(
                        title = "Accessibility Service",
                        description = if (hasAccessibilityAccess) "Fake Shutdown functionality enabled" else "Required to show the decoy when the system power menu opens",
                        iconRes = com.nothing.guard.R.drawable.ic_feature_decoy_power,
                        isChecked = hasAccessibilityAccess,
                        onCheckedChange = { onOpenAccessibilitySettings() },
                        isHighlighted = highlightId == "accessibility",
                        grouped = true
                    )
                }
            }

            // Location & Evidence Capture
            if (highlightId == null || highlightId in setOf("location", "camera", "overlay")) {
                Text(
                    text = "Location & Evidence Capture",
                    style = SettingsTypography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                RoundedCardContainer(
                    spacing = 1.dp,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    if (highlightId == null || highlightId == "location") FeatureCard(
                        title = "Location Access",
                        description = if (hasLocationPermission) "Location tracking is enabled" else "Required for device tracking during theft",
                        icon = Icons.Default.LocationOn,
                        iconColor = if (hasLocationPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        isChecked = hasLocationPermission,
                        onCheckedChange = { onRequestLocationPermissions() },
                        isHighlighted = highlightId == "location",
                        grouped = true
                    )
                    if (highlightId == null || highlightId == "camera") FeatureCard(
                        title = "Camera Access",
                        description = if (hasCameraPermission) "Camera access granted" else "Required to take Intruder Selfies",
                        icon = Icons.Default.CameraAlt,
                        iconColor = if (hasCameraPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        isChecked = hasCameraPermission,
                        onCheckedChange = { onRequestCameraPermissions() },
                        isHighlighted = highlightId == "camera",
                        grouped = true
                    )
                    if (highlightId == null || highlightId == "overlay") FeatureCard(
                        title = "Display Over Other Apps",
                        description = if (hasOverlayPermission) "Overlay permission granted" else "Required to launch invisible capture on lock screen",
                        icon = Icons.Default.Layers,
                        iconColor = if (hasOverlayPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        isChecked = hasOverlayPermission,
                        onCheckedChange = { onRequestOverlayPermission() },
                        isHighlighted = highlightId == "overlay",
                        grouped = true
                    )
                }
            }

            // Remote Access & Communication
            if (highlightId == null || highlightId in setOf("sms", "notification_listener")) {
                Text(
                    text = "Remote Access & Communication",
                    style = SettingsTypography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                RoundedCardContainer(
                    spacing = 1.dp,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    if (highlightId == null || highlightId == "sms") FeatureCard(
                        title = "Send & Receive SMS",
                        description = if (hasSmsPermission) "SMS access granted" else "Receive commands and send replies to trusted numbers",
                        iconRes = com.nothing.guard.R.drawable.ic_feature_remote_sms,
                        isChecked = hasSmsPermission,
                        onCheckedChange = { onRequestSmsPermission() },
                        isHighlighted = highlightId == "sms",
                        grouped = true
                    )
                    if (highlightId == null || highlightId == "notification_listener") FeatureCard(
                        title = "Read Notification",
                        description = if (hasNotificationListenerAccess) "Remote control enabled" else "Control your phone remotely via notifications",
                        icon = Icons.Default.NotificationsActive,
                        iconColor = if (hasNotificationListenerAccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        isChecked = hasNotificationListenerAccess,
                        onCheckedChange = { onOpenNotificationListenerSettings() },
                        isHighlighted = highlightId == "notification_listener",
                        grouped = true
                    )
                }
            }

            // Background Operation & Alerts
            if (highlightId == null || highlightId in setOf("notification", "battery", "dnd")) {
                Text(
                    text = "Background Operation & Alerts",
                    style = SettingsTypography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                RoundedCardContainer(
                    spacing = 1.dp,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    if (highlightId == null || highlightId == "notification") FeatureCard(
                        title = "Notifications",
                        description = "Show protection status and alert controls.",
                        icon = Icons.Default.NotificationsActive,
                        isChecked = hasNotificationPermission,
                        onCheckedChange = { onRequestAppPermissions("notification") },
                        isHighlighted = highlightId == "notification",
                        grouped = true
                    )
                    if (highlightId == null || highlightId == "battery") FeatureCard(
                        title = "Background Battery / Autostart",
                        description = if (hasBatteryExemption) "Unrestricted battery usage allowed" else "Allow unrestricted battery and Autostart to prevent the OS from killing the alert.",
                        icon = Icons.Default.BatteryFull,
                        iconColor = MaterialTheme.colorScheme.primary,
                        isChecked = hasBatteryExemption,
                        onCheckedChange = { onRequestBatteryExemption() },
                        isHighlighted = highlightId == "battery",
                        grouped = true
                    )
                    if (highlightId == null || highlightId == "dnd") FeatureCard(
                        title = "Do Not Disturb Access",
                        description = if (hasDndAccess) "Access granted for ringer control" else "Grant DND policy access to restore alert volume",
                        icon = Icons.Default.DoNotDisturbOn,
                        iconColor = MaterialTheme.colorScheme.secondary,
                        isChecked = hasDndAccess,
                        onCheckedChange = { onOpenDndSettings() },
                        isHighlighted = highlightId == "dnd",
                        grouped = true
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(
    appTheme: AppTheme,
    darkMode: DarkModeOption,
    amoledMode: Boolean,
    useSystemFont: Boolean,
    onThemeChange: (AppTheme) -> Unit,
    onDarkModeChange: (DarkModeOption) -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onSystemFontChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val isDark = when (darkMode) {
        DarkModeOption.System -> androidx.compose.foundation.isSystemInDarkTheme()
        DarkModeOption.Light -> false
        DarkModeOption.Dark -> true
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(topBar = { SettingsCollapsingTopBar("Theme", onBack, scrollBehavior) }, containerColor = MaterialTheme.colorScheme.background) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                RoundedCardContainer(
                    spacing = 1.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Mode Selector",
                            style = SettingsTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DarkModeOption.entries.forEach { option ->
                                val isSelected = darkMode == option
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onDarkModeChange(option) },
                                    label = {
                                        Text(
                                            text = option.name,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Color Gamut",
                            style = SettingsTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ThemePicker(
                            currentTheme = appTheme,
                            isDarkMode = isDark,
                            onThemeSelected = onThemeChange
                        )
                    }


                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceInfoScreen(
    isArmed: Boolean,
    isPocketArmed: Boolean,
    lastAlert: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val deviceInfo = remember { DeviceUtils.getDeviceInfo(context) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(topBar = { SettingsCollapsingTopBar("Device Info", onBack, scrollBehavior) }, containerColor = MaterialTheme.colorScheme.background) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DeviceHeroCard(
                    deviceInfo = deviceInfo
                )
            }
        }
    }
}

data class FaqEntry(val question: String, val answer: String)
data class FaqGroup(val title: String, val entries: List<FaqEntry>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaqScreen(onBack: () -> Unit) {
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var searchQuery by remember { mutableStateOf("") }
    var expandedQuestion by remember { mutableStateOf<String?>(null) }

    val groups = remember {
        listOf(
            FaqGroup("Getting Started", listOf(
                FaqEntry("What is Nothing Guard?", "Nothing Guard is an Android security and anti-theft application specially developed for Nothing Phone (4a). It combines configurable protection features, emergency alerts, remote SMS commands and evidence capture."),
                FaqEntry("How do I activate Lost Protocol?", "Enable Remote SMS Control and configure your Trusted Contacts. A Trusted Contact must send the exact command as an ordinary SMS text message: ACTIVATE Lost Protocol. RCS chats and other internet-based messaging formats are not supported and will not activate the response. The command is case-insensitive, but the three words must be the complete message."),
                FaqEntry("What happens when Lost Protocol is activated?", "Nothing Guard requests its emergency alert actions, which can include a siren, spoken warning, a pulsing red screen, camera torch flashing, Glyph Bar effects on supported Nothing Phone hardware, device locking and location retrieval. Individual actions depend on permissions, device settings and hardware availability.")
            )),
            FaqGroup("Lost Protocol & Remote Control", listOf(
                FaqEntry("Can remote commands work without internet?", "Remote SMS Control works through ordinary carrier SMS and does not require mobile data or an internet connection. Commands must be sent as SMS text messages. RCS chats and other internet-based messaging formats are not supported and will not activate a response. SMS delivery still depends on mobile-network availability. Features that share information online may need connectivity."),
                FaqEntry("Who can send remote commands?", "Only phone numbers configured as Trusted Contacts can send Remote SMS commands while Remote SMS Control is enabled. The sender number must match a saved trusted number, and the command must arrive as an ordinary SMS text message. RCS chats and other messaging formats will not activate the response."),
                FaqEntry("Which SMS commands are supported?", "Supported command actions include ACTIVATE Lost Protocol, LOCK (also LOCKDOWN, LOST or SECURE), SIREN (also ALERT, SOUND, RING or BUZZ), STOP SIREN (also STOP, SILENCE, DISARM, OFF, CANCEL, MUTE or QUIET), LOCATION (also TRACK, GPS, LOCATE, WHERE, FIND, COORDINATES or MAP), and HELP (also COMMANDS, STATUS or INFO). Lost Protocol activation requires the exact complete phrase ACTIVATE Lost Protocol."),
                FaqEntry("Why might device locking not work?", "Remote locking depends on Android Device Admin being enabled for Nothing Guard. Android system settings, device policy or permissions may still prevent an action. Check Device Admin status and the app's required permissions.")
            )),
            FaqGroup("Protection & Privacy", listOf(
                FaqEntry("What is Safe Zone?", "Safe Zone lets you define trusted geographical areas, such as home, using geofence boundaries and optional home Wi-Fi identification. Selected protection features can change their behaviour when the device enters or leaves a configured area, according to your Safe Zone rules."),
                FaqEntry("How does Intruder Detection work?", "When Intruder Selfie is configured and enabled, Nothing Guard checks for failed lock-screen authentication attempts and can capture a front-camera photo or short video. Camera access, overlay access, device configuration and other required permissions affect availability."),
                FaqEntry("How long are captured photos and videos kept?", "Captured evidence remains available until you delete it. Nothing Guard does not automatically remove evidence as part of the reviewed capture workflow."),
                FaqEntry("Where is captured evidence stored?", "Evidence is saved locally in the phone's DCIM/NothingGuard folder. Nothing Guard can also queue evidence for backup to your personal Google Drive account. Uploads depend on account connection, network availability and successful processing."),
                FaqEntry("How does Encryption & Backup work?", "Settings Backup protects supported app configuration using password-based encryption. The implementation uses AES-256-GCM encryption and PBKDF2-HMAC-SHA256 key derivation. It supports backup listing, restore previews and selective restoration. Evidence photos and videos are handled separately from Settings Backup."),
                FaqEntry("Does Nothing Guard guarantee that my phone cannot be stolen or switched off?", "No. Nothing Guard adds security and detection features, but it cannot guarantee theft prevention, device recovery or uninterrupted operation. Android restrictions, device settings, hardware, permissions and network availability can affect protection features.")
            )),
            FaqGroup("Support & Compatibility", listOf(
                FaqEntry("How can I contact the support team?", "For assistance, questions or to report an issue, email com.nothing.guard@gmail.com. Include your phone model, Android version and a brief description of the issue."),
                FaqEntry("Does Nothing Guard support other phones?", "Nothing Guard is specially designed for Nothing Phone (4a), including integration with its Glyph Bar. It may run on other Android devices, but compatibility has not been verified for every phone model. Nothing-specific features such as Glyph effects require compatible Nothing Phone hardware and software.")
            ))
        )
    }

    val filteredGroups = groups.map { group ->
        group.copy(entries = group.entries.filter { entry ->
            searchQuery.isBlank() || entry.question.contains(searchQuery, ignoreCase = true) || entry.answer.contains(searchQuery, ignoreCase = true)
        })
    }.filter { it.entries.isNotEmpty() }

    Scaffold(
        topBar = { SettingsCollapsingTopBar("FAQs", onBack, scrollBehavior, useSettingsHeadingScale = true) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Find answers about protection, Lost Protocol, privacy and device compatibility.",
                style = SettingsTypography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search frequently asked questions") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search FAQs") }
            )
            if (filteredGroups.isEmpty()) {
                Text("No matching questions. Try a different search term.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = SettingsTypography.bodyMedium)
            }
            filteredGroups.forEach { group ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = group.title.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 0.dp
                    ) {
                        Column {
                            group.entries.forEachIndexed { index, entry ->
                                val key = group.title + ":" + entry.question
                                val isExpanded = expandedQuestion == key
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedQuestion = if (isExpanded) null else key }
                                        .padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = entry.question,
                                            modifier = Modifier.weight(1f),
                                            style = SettingsTypography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse answer" else "Expand answer",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isExpanded) {
                                        Text(
                                            text = entry.answer,
                                            style = SettingsTypography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (index < group.entries.lastIndex) {
                                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.background, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Still need help?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Contact the Nothing Guard support team:", style = SettingsTypography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    androidx.compose.material3.HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = "Email",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "com.nothing.guard@gmail.com",
                            style = SettingsTypography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clickable { uriHandler.openUri("mailto:com.nothing.guard@gmail.com") }
                        )
                        IconButton(onClick = {
                            clipboardManager.setText(AnnotatedString("com.nothing.guard@gmail.com"))
                        }) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy com.nothing.guard@gmail.com",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutDeveloperLink(
    label: String,
    url: String,
    icon: @Composable () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { uriHandler.openUri(url) }
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = ManropeSemiBold,
                textDecoration = TextDecoration.Underline
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val versionName = remember {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "3.4.42"
        } catch (e: Exception) {
            "3.4.42"
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(topBar = { SettingsCollapsingTopBar("About", onBack, scrollBehavior, useSettingsHeadingScale = true) }, containerColor = MaterialTheme.colorScheme.background) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Text(
                text = "NOTHING GUARD",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ManropeSemiBold),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = com.nothing.guard.R.drawable.nothing_guard_launcher_icon),
                contentDescription = "Nothing Guard Logo",
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 8.dp)
                    .size(148.dp)
            )
            Text(
                text = "INTELLIGENT ANTI-THEFT & DEVICE PROTECTION",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = ManropeSemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                text = "VERSION $versionName | GITHUB COMMUNITY TESTING PRE-RELEASE",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = ManropeSemiBold),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { uriHandler.openUri("https://github.com/ajkumarnath/Nothing-Guard") }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.nothing.guard.R.drawable.ng_brand_icon_monochrome),
                    contentDescription = "Nothing Guard monochrome icon",
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "  View Nothing Guard on GitHub",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = ManropeSemiBold,
                        textDecoration = TextDecoration.Underline
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "Developed by Ajit Nath",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = ManropeRegular),
                fontWeight = FontWeight.Normal,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            AboutStaticSection {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Information",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "  About Nothing Guard",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = NType82Regular, fontSize = 22.sp, lineHeight = 28.sp),
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                Text(
                    text = "Nothing Guard is a dedicated Android security and anti-theft application designed to help protect your smartphone against common theft situations, unauthorised access and unexpected physical interference. Specially developed for the Nothing Phone (4a), it combines Android security capabilities with Nothing's distinctive Glyph interface. The application brings together intelligent protection, configurable security triggers, emergency alerts, remote SMS commands and evidence capture in one centralised security solution. Its development draws inspiration from anti-theft and device-protection capabilities found in Samsung Galaxy smartphones and the security concepts of Sentinel Shield. These inspirations helped shape an independent application with its own identity and Nothing-focused experience. Nothing Guard is independently developed and is not affiliated with Samsung, Nothing or Sentinel Shield.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AboutStaticSection {
                Text(
                    text = "Designed for Nothing Phone (4a) and Glyph Integration",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = NType82Regular, fontSize = 22.sp, lineHeight = 28.sp),
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(
                        id = com.nothing.guard.R.drawable.nothing_phone4a_glyph_reference
                    ),
                    contentDescription = "Nothing Phone (4a) rear design showing the six-segment Glyph Bar",
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        // Shift the image's visual centre slightly left to balance the right-side callout.
                        .offset(x = (-10).dp)
                        // Trim approximately one line of vertical whitespace while retaining the image ratio.
                        .aspectRatio(1006f / 1133f)
                        .heightIn(max = 340.dp)
                )
                Text(
                    text = "Nothing Guard has been specially developed to complement the Nothing Phone (4a). Its integration with the Nothing Glyph SDK allows supported Glyph Bar segments to participate in visual security alerts. During supported emergency and charging alerts, the application can use the six-segment Glyph Bar to produce flashing patterns and visual notifications alongside the phone's camera torch, siren and on-screen alerts. Glyph behaviour depends on compatible hardware, Nothing OS, Android version, SDK availability, permissions and device operating conditions.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            AboutExpandableSection(
                title = "Important Notice",
                titleColor = androidx.compose.ui.graphics.Color(0xFFFF5252)
            ) {
                Text(
                    text = "Nothing Guard is an additional device-protection tool. It does not guarantee prevention of theft, recovery of a lost device or uninterrupted operation under every Android system condition. For best results, configure the required permissions, trusted contacts, device authentication and protection settings before relying on the application.",
                    color = androidx.compose.ui.graphics.Color(0xFFFF5252)
                )
            }

            Text(
                text = "KEY FEATURES",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = NType82Regular, fontSize = 22.sp, lineHeight = 28.sp),
                fontWeight = FontWeight.Normal,
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.background),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
            AboutGroupedExpandableSection("1. SIM Tamper Protection") {
                Text("Protect against changes to the SIM card and subscription configuration. When SIM removal or replacement is detected, Nothing Guard can notify a designated trusted contact through an SMS alert.")
            }
            AboutGroupedExpandableSection("2. Pocket Snatch Protection") {
                Text("Use the phone's proximity and motion sensors to detect suspicious removal from a pocket or bag. When enabled, the feature can activate an audible security alert to draw attention to the incident.")
            }
            AboutGroupedExpandableSection("3. Charging Guard") {
                Text("Protect USB and wireless charging connections. If the charging connection is interrupted while protection is enabled, the application can trigger an alert. On supported Nothing hardware, charging alerts can also use Glyph lighting effects.")
            }
            AboutGroupedExpandableSection("4. Remote SMS Control") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Control selected security functions through SMS commands sent from authorised trusted contacts. Depending on the command and configured permissions, supported actions include:")
                    Text("• Remotely locking the device.\n• Activating the emergency siren.\n• Silencing an active alert.\n• Requesting device location information.")
                    Text("Remote SMS Control is designed to remain useful even when mobile data or an internet connection is unavailable. Commands must be sent as ordinary SMS text messages. RCS chats and other internet-based messaging formats are not supported and will not activate a response. SMS delivery and network availability depend on the mobile operator.")
                }
            }
            AboutGroupedExpandableSection("5. Nothing Guard Lost Protocol") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Lost Protocol is an emergency alert mode that can be activated through the exact trusted-contact SMS command:")
                    Text("ACTIVATE Lost Protocol", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("When successfully activated, the emergency alert system can combine:")
                    Text("• A loud emergency siren.\n• A spoken Lost Protocol warning.\n• A rapidly pulsing red and near-black screen overlay.\n• Camera torch flashing.\n• Nothing Phone (4a) Glyph Bar flashing across its six segments.")
                    Text("The screen overlay, camera torch and Glyph effects depend on their respective permissions and hardware availability.")
                }
            }
            AboutGroupedExpandableSection("6. Intruder Detection and Evidence Capture") {
                Text("Nothing Guard can detect failed lock-screen authentication attempts and, when configured and supported, capture a front-camera photograph or short video. Evidence is timestamped and stored locally. It can also be queued for backup to the user's personal Google Drive account.")
            }
            AboutGroupedExpandableSection("7. Safe Zone") {
                Text("Create trusted geographical areas, such as home, where selected protection features can automatically pause or change their behaviour. Safe Zone can use geographical boundaries and optional home Wi-Fi identification. When the device leaves a configured area, selected protection features can automatically become active again. The user retains control over individual protection settings and Safe Zone rules.")
            }
            AboutGroupedExpandableSection("8. Decoy Shutdown Screen") {
                Text("Nothing Guard includes a decoy power-menu experience designed to make the screen appear to have switched off when a supported power-menu action is selected. A pitch-black full-screen display can remain visible while configured background security protection continues operating. This is a decoy interface, not a guarantee that Android cannot physically power down the device.")
            }
            AboutGroupedExpandableSection("9. Encryption & Backup") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Protect application configuration with Encryption & Backup, storing protected backups in the user's personal Google Drive account. The backup and recovery system includes:")
                    Text("• Password-protected encrypted backups.\n• Recovery-password setup and management.\n• Backup listing and download.\n• Restore previews and selective restoration.\n• Device authentication before restoration.\n• Transactional restoration with rollback handling.")
                    Text("Existing evidence-photo and video uploads remain separate from the encrypted settings-backup workflow.")
                }
            }
            }

            AboutExpandableSection("Designed for Practical Everyday Use") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Nothing Guard brings several security tools together in a single application instead of requiring users to manage separate protection and alert applications. Users can:")
                    Text("• Enable or disable individual protection features.\n• Configure trusted contacts for remote commands and notifications.\n• Create Safe Zone for familiar locations.\n• Configure available alert and evidence-capture options.\n• Activate emergency protection through authorised SMS commands.\n• Back up and restore application settings.")
                    Text("The application is intended to provide additional protection and awareness while allowing users to retain control over how and when individual security features operate.")
                }
            }

            AboutExpandableSection("Privacy and Security") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Nothing Guard is designed around user-controlled security and personal data.")
                    Text("• Security settings are maintained locally on the device.\n• Captured evidence is stored locally and can be uploaded to the user's personal Google Drive.\n• Cloud settings backups are encrypted before upload.\n• Recovery passwords are not stored as readable passwords.\n• Remote SMS commands are restricted through configured trusted contacts.\n• Device authentication is used for protected actions where implemented.")
                    Text("Certain features require Android permissions, including SMS, location, camera, notifications, accessibility or display-over-other-apps access, depending on the functionality being used. Specific security actions are also subject to Android platform restrictions, device firmware and hardware support.")
                }
            }

            AboutExpandableSection("Developer") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val developerProfileUrl = "https://github.com/ajkumarnath"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { uriHandler.openUri(developerProfileUrl) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Developer profile",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            "AJIT NATH",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ManropeSemiBold,
                                textDecoration = TextDecoration.Underline
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text("Creator and developer of Nothing Guard. Developed with a focus on practical smartphone security, Android automation, device-specific hardware integration and a distinctive Nothing Phone experience.", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ManropeRegular))
                    Spacer(modifier = Modifier.height(8.dp))
                    AboutDeveloperLink(
                        "Developer Profile",
                        "https://ajkumarnath.github.io/",
                        icon = {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.nothing.guard.R.drawable.ng_ic_github),
                                contentDescription = "GitHub",
                                modifier = Modifier.size(20.dp),
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
                            )
                        }
                    )
                    AboutDeveloperLink(
                        "Nothing Guard Case Study",
                        "https://ajkumarnath.github.io/case-studies/nothing-guard.html",
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Case study",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    androidx.compose.material3.HorizontalDivider()
                    Text("Developed On: 2026-11-28", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ManropeRegular))
                    androidx.compose.material3.HorizontalDivider()
                    Text("Developed Using: Code Assist", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ManropeRegular))
                }
            }

            AboutExpandableSection("Version History") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AboutVersionEntry("v3.4.42 | GitHub Community Testing Pre-release", "Prepared Nothing Guard for community testing through its GitHub repository. Added developer profile, application repository, developer portfolio and product case-study links to the About section.")
                    AboutVersionEntry("v3.4.41 | Pocket Snatch Sensitivity Controls", "Corrected proximity-only false triggers and added Low, Medium, and High movement sensitivity controls.")
                    AboutVersionEntry("v3.4.40 | Morse Code Camera Flash Alerts", "Updated camera flashlight signalling for all three security alerts: Charging Guard transmits CHARGER DISCONNECTED in Morse code; Pocket Snatch transmits PHONE SNATCHED; and Lost Protocol transmits SOS followed by HELP. Standard Morse timing is used while preserving the existing Glyph alert behaviour.")
                    AboutVersionEntry("v3.4.39 | Pocket Snatch Random Glyph Alert", "Pocket Snatch Protection now activates the same random Glyph Bar flashing pattern used by Charger Disconnect alerts, while preserving the optional camera strobe setting.")
                    AboutVersionEntry("v3.4.38 | First-Install Disclaimer", "Added a mandatory first-install disclaimer with a 15-second acknowledgement countdown. The acknowledgement is retained across app updates and device restarts; the disclaimer fades into Home after confirmation.")
                    AboutVersionEntry("v3.4.37 | Shield Status Widget", "Added a minimalist 2×2 Protection Status widget with a single live shield indicator and automatic light/dark appearance.")
                    AboutVersionEntry("v3.4.36 | Launcher Icon Refinement", "Refined the app drawer icon scale and corrected the Android themed monochrome launcher emblem. In-app logos, notification icons and widget branding remain unchanged.")
                    AboutVersionEntry("v3.4.35 | Monochrome Logo Refresh", "Updated the monochrome Nothing Guard emblem across themed launcher assets and notification status icons while preserving the existing coloured branding.")
                    AboutVersionEntry("v3.4.34 | Minor Bug Fixes", "Applied minor bug fixes and general stability refinements while preserving existing features and behaviour.")
                    AboutVersionEntry("v3.4.30 | Pocket Snatch Protection & Notification Updates", "Pocket Snatch can now only be disabled after device authentication. Authenticated alert dismissal no longer switches off Pocket Snatch. Safe Zone status messages and charging notification actions have also been refined.")
                    AboutVersionEntry("v3.4.29 | Nothing Widgets", "Introduced Protection Centre and Safe Zone widgets for a quick glance at your device’s protection status and security settings, right from your home screen. Designed with the clean, minimal Nothing UI experience, bringing essential security information together without unnecessary clutter.")
                    AboutVersionEntry("v3.4.8 | Standalone Nothing Guard Edition", "Massive UI overhaul to match the Nothing UI experience. Removed the complete Wear OS module and associated phone-side integrations. Standardised application branding and established the standalone Android phone application structure.")
                    AboutVersionEntry("v3.4.7 | Branding Cleanup", "Reorganised application-owned branding resources, updated naming references and improved legacy diagnostic-log migration.")
                    AboutVersionEntry("v3.4.6 | Backup Interface Improvement", "Repositioned the incorrect recovery-password alert within the Unlock Backup dialog for better visibility when the keyboard is open.")
                    AboutVersionEntry("v3.4.5 | Backup Feedback Improvements", "Added clear backup success and failure confirmations and temporary incorrect-password feedback.")
                    AboutVersionEntry("v3.4.4 | Backup & Recovery Security Hardening", "Strengthened encrypted backup validation, file-size limits, restore validation and recovery safeguards.")
                    AboutVersionEntry("v3.4.3 | Restore Result Confirmation", "Added explicit restore success and failure dialogs, including rollback-result information.")
                    AboutVersionEntry("v3.4.2 | Backup & Restore Interface", "Introduced backup-management, recovery-password controls, backup preview, selective restoration and authentication before disabling Remote SMS Control.")
                    AboutVersionEntry("v3.4.1 | Google Drive Backup Transport", "Added Google Drive upload, listing and download support for encrypted settings backups while preserving existing evidence uploads.")
                    AboutVersionEntry("v3.4.0 | Encrypted Settings Backup Engine", "Introduced the encrypted settings-backup foundation, recovery-password protection and cross-device recovery support.")
                    AboutVersionEntry("v3.3.2 | Google Drive Authentication Compatibility", "Corrected Google Drive authentication compatibility issues affecting backup and evidence-upload workflows.")
                    AboutVersionEntry("v3.3.1 | Google Drive Authentication Fix", "Applied additional Google Drive authentication and compilation compatibility corrections.")
                    AboutVersionEntry("v3.3.0 | Modern Google Drive Authentication", "Updated the Google Drive authentication workflow to use modern Android authentication handling.")
                    AboutVersionEntry("v3.2.8 | Lost Protocol Enhancement", "Extended Lost Protocol with additional lock and location actions while preserving the existing emergency alert behaviour.")
                    AboutVersionEntry("v3.2.7 | Video Display Correction", "Corrected the first-launch video aspect ratio.")
                    AboutVersionEntry("v3.2.6 | Development and Refinement", "Internal development and refinement release.")
                    AboutVersionEntry("v3.2.5 | First-Launch Video Splash Fix", "Corrected first-launch video playback and lifecycle handling.")
                    AboutVersionEntry("v3.2.4 | Introductory Video Splash", "Added the introductory video experience to application startup.")
                    AboutVersionEntry("v3.2.3 | Development and Refinement", "Internal development and refinement release.")
                    AboutVersionEntry("v3.2.2 | Notification Icon Update", "Updated application notification icon assets.")
                    AboutVersionEntry("v3.2.1 | Charging Glyph Effects", "Introduced random individual Glyph-channel blinking for charging-disconnect alerts.")
                    AboutVersionEntry("v3.2.0 | Launcher Icon Finalisation", "Finalised the application launcher icon.")
                    AboutVersionEntry("v3.1.9 | Colour and Icon Refinement", "Updated the application colour palette and monochrome icon treatment.")
                    AboutVersionEntry("v3.1.8 | Branding and Icon Replacement", "Applied the updated application icon and branding assets.")
                    AboutVersionEntry("v3.1.7 | Icon Kit and Version Update", "Integrated the updated icon kit and synchronised application version metadata.")
                    AboutVersionEntry("v3.1.0–v3.1.6 | Android and Glyph Compatibility", "Fixed bugs and refined application behaviour for newer Android operating-system versions. Improved Nothing Glyph compatibility and corrected device-specific integration issues.")
                    AboutVersionEntry("v3.0.0–v3.0.9 | Third-Generation Development", "Continued development and refinement following the introduction of the third-generation architecture.")
                    AboutVersionEntry("v2.0–v2.9 | Fully Functional Alert and Monitoring System", "Evolved the basic device-control architecture into a functional security, alert and monitoring system, developing core protection triggers and emergency alert workflows.")
                    AboutVersionEntry("v1.0–v1.9 | Foundational Architecture and Device Controls", "Established the foundational application architecture, device-control mechanisms and initial security-feature framework.")
                }
            }

            AboutStaticSection {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Contact Developer",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = NType82Regular, fontSize = 22.sp, lineHeight = 28.sp),
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    androidx.compose.material3.HorizontalDivider()
                    var contactEmailWidthPx by remember { androidx.compose.runtime.mutableIntStateOf(0) }
                    val density = LocalDensity.current
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Measure the email at its natural text width, not the full card width.
                        Text(
                            text = "ajit.nath.00@gmail.com",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ManropeRegular),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clickable { uriHandler.openUri("mailto:ajit.nath.00@gmail.com") },
                            onTextLayout = { contactEmailWidthPx = it.size.width }
                        )
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = "Email",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(x = with(density) { -contactEmailWidthPx.toDp() / 2 - 18.dp })
                                .size(20.dp)
                                .clickable { uriHandler.openUri("mailto:ajit.nath.00@gmail.com") }
                        )
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy ajit.nath.00@gmail.com",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(x = with(density) { contactEmailWidthPx.toDp() / 2 + 18.dp })
                                .size(20.dp)
                                .clickable {
                                    clipboardManager.setText(AnnotatedString("ajit.nath.00@gmail.com"))
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun aboutSectionContainerColor(): androidx.compose.ui.graphics.Color {
    val scheme = MaterialTheme.colorScheme
    val isMonochromeDark = scheme.primary == androidx.compose.ui.graphics.Color(0xFFE0E0E0) &&
        scheme.background == androidx.compose.ui.graphics.Color(0xFF0A0A0A)
    return if (isMonochromeDark) scheme.surfaceContainerHigh else scheme.surfaceVariant
}

@Composable
private fun AboutStaticSection(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = aboutSectionContainerColor(),
        tonalElevation = 1.dp
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides MaterialTheme.typography.bodyMedium.copy(fontFamily = ManropeRegular)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content
            )
        }
    }
}


@Composable
private fun AboutGroupedExpandableSection(
    title: String,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit
) {
    val expanded = remember { androidx.compose.runtime.mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded.value = !expanded.value }
                .padding(horizontal = 18.dp, vertical = 19.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = NType82Regular, fontSize = 22.sp, lineHeight = 28.sp),
                fontWeight = FontWeight.Normal,
                color = titleColor,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded.value) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded.value) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        if (expanded.value) {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.bodyMedium.copy(fontFamily = ManropeRegular)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun AboutExpandableSection(
    title: String,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit
) {
    val expanded = remember { androidx.compose.runtime.mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = aboutSectionContainerColor(),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded.value = !expanded.value }
                    .padding(horizontal = 18.dp, vertical = 19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = NType82Regular, fontSize = 22.sp, lineHeight = 28.sp),
                    fontWeight = FontWeight.Normal,
                    color = titleColor,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded.value) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded.value) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            if (expanded.value) {
                CompositionLocalProvider(
                    LocalTextStyle provides MaterialTheme.typography.bodyMedium.copy(fontFamily = ManropeRegular)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutVersionEntry(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = ManropeSemiBold, fontSize = 18.sp), fontWeight = FontWeight.SemiBold)
        Text(description, style = MaterialTheme.typography.bodySmall.copy(fontFamily = ManropeRegular), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun resolvePhoneNumberFromUri(context: android.content.Context, uri: android.net.Uri): String? {
    return runCatching {
        var resultNumber: String? = null
        
        context.contentResolver.query(
            uri,
            arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (idx != -1) {
                    resultNumber = cursor.getString(idx)
                }
            }
        }

        if (!resultNumber.isNullOrBlank()) return@runCatching resultNumber

        context.contentResolver.query(
            uri,
            arrayOf(android.provider.ContactsContract.Contacts._ID),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idIdx = cursor.getColumnIndex(android.provider.ContactsContract.Contacts._ID)
                if (idIdx != -1) {
                    val contactId = cursor.getString(idIdx)
                    context.contentResolver.query(
                        android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
                        "${android.provider.ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                        arrayOf(contactId),
                        null
                    )?.use { phoneCursor ->
                        if (phoneCursor.moveToFirst()) {
                            val numIdx = phoneCursor.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER)
                            if (numIdx != -1) {
                                resultNumber = phoneCursor.getString(numIdx)
                            }
                        }
                    }
                }
            }
        }
        resultNumber
    }.getOrElse { e ->
        com.nothing.guard.utils.DebugLogger.log(context, "ContactPicker", "Permission or query error: ${e.message}")
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteSmsSettingsScreen(
    onRequestContactsPermission: () -> Unit,
    permissionRevision: Int,
    isSmsControlArmed: Boolean,
    onToggleSmsControl: (Boolean) -> Unit,
    onNavigateToTrustedContacts: () -> Unit,
    onNavigateToDebugLogs: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val refresh = rememberLifecycleTrigger()
    val hasContactsPermission = remember(refresh, permissionRevision) {
        context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    val isAutoEnableEnabled = remember { androidx.compose.runtime.mutableStateOf(com.nothing.guard.SecurityPreferences.isAutoEnableLocationDataEnabled(context)) }
    val showAdbDialog = remember { androidx.compose.runtime.mutableStateOf(false) }

    val adbCommandText = "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"
    val remoteSmsScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        topBar = {
            SettingsCollapsingTopBar("Remote SMS Control", onBack, remoteSmsScrollBehavior)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .nestedScroll(remoteSmsScrollBehavior.nestedScrollConnection)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Control your device remotely via SMS commands sent from authorized trusted numbers. Commands must be sent as ordinary SMS text messages. RCS chats and other internet-based messaging formats are not supported and will not activate a response.",
                style = SettingsTypography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.padding(bottom = 16.dp))

            RoundedCardContainer(
                spacing = 1.dp,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                // Option 1: Arm/Disarm Remote SMS Control
                SettingsSwitchItem(
                    title = "Remote SMS Protection",
                    subtitle = "Master switch to enable processing incoming SMS commands",
                    iconRes = com.nothing.guard.R.drawable.ic_feature_remote_sms,
                    isChecked = isSmsControlArmed,
                    rowBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                    onCheckedChange = { checked ->
                        onToggleSmsControl(checked)
                    }
                )

                // Option 2: Trusted Contacts Option Row
                SettingsRowItem(
                    title = "Trusted Contacts",
                    subtitle = "Manage phone numbers authorized to execute SMS commands",
                    icon = Icons.Default.People,
                    rowBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                    onClick = onNavigateToTrustedContacts
                )

                SettingsRowItem(
                    title = "Contact names in notifications (optional)",
                    subtitle = if (hasContactsPermission) "Contacts access is allowed for notification sender names."
                        else "Allow Contacts access for notification sender names. Direct SMS commands work without it.",
                    icon = Icons.Default.People,
                    rowBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                    onClick = onRequestContactsPermission
                )

                // Option 3: Auto Turn ON Location & Mobile Data Toggle
                SettingsSwitchItem(
                    title = "Auto-Turn ON Location & Data",
                    subtitle = "Automatically turn on Location & Data when a location command arrives",
                    icon = Icons.Default.LocationOn,
                    isChecked = isAutoEnableEnabled.value,
                    rowBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                    onCheckedChange = { checked ->
                        if (checked) {
                            val hasSecureSettings = context.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == android.content.pm.PackageManager.PERMISSION_GRANTED
                            if (hasSecureSettings) {
                                isAutoEnableEnabled.value = true
                                com.nothing.guard.SecurityPreferences.setAutoEnableLocationDataEnabled(context, true)
                                android.widget.Toast.makeText(context, "Auto Location & Data toggle enabled!", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                showAdbDialog.value = true
                            }
                        } else {
                            isAutoEnableEnabled.value = false
                            com.nothing.guard.SecurityPreferences.setAutoEnableLocationDataEnabled(context, false)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.padding(bottom = 24.dp))

            // Remote SMS Diagnostics Section
            RoundedCardContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Remote SMS Diagnostics",
                            style = SettingsTypography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Verify SMS permissions, WRITE_SECURE_SETTINGS status, and test command configuration.",
                        style = SettingsTypography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val isArmed = com.nothing.guard.SecurityPreferences.isSmsControlArmed(context)
                                val hasSecureSettings = context.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val savedContacts = com.nothing.guard.SecurityPreferences.getTrustedContacts(context)

                                com.nothing.guard.utils.DebugLogger.log(
                                    context,
                                    "RemoteSmsDiagnostics",
                                    "SMS Control Active: $isArmed | WRITE_SECURE_SETTINGS: $hasSecureSettings | AutoEnable: ${isAutoEnableEnabled.value} | Trusted Contacts (${savedContacts.size}): $savedContacts",
                                    force = true
                                )
                                android.widget.Toast.makeText(context, "SMS Diagnostics logged! (Secure Settings: $hasSecureSettings)", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Config", style = SettingsTypography.bodySmall)
                        }

                        if (onNavigateToDebugLogs != null) {
                            Button(
                                onClick = onNavigateToDebugLogs,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("View Logs", style = SettingsTypography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdbDialog.value) {
        AlertDialog(
            onDismissRequest = { showAdbDialog.value = false },
            icon = { Icon(Icons.Default.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("ADB System Permission Required", style = SettingsTypography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "To allow Nothing Guard to automatically turn on Location & Mobile Data when a remote location command arrives, grant the WRITE_SECURE_SETTINGS permission via ADB.",
                        style = SettingsTypography.bodyMedium
                    )
                    Text(
                        text = "Run this command on your computer via ADB terminal:",
                        style = SettingsTypography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = adbCommandText,
                            style = SettingsTypography.bodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val clip = android.content.ClipData.newPlainText("ADB Command", adbCommandText)
                        clipboard.setPrimaryClip(clip)
                        android.widget.Toast.makeText(context, "ADB Command copied to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Copy ADB Command")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdbDialog.value = false }) {
                    Text("Dismiss")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrustedContactsScreen(
    context: android.content.Context,
    onNavigateToDebugLogs: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val initialContacts = remember { com.nothing.guard.SecurityPreferences.getTrustedContacts(context).toList() }
    val (contacts, setContacts) = remember { androidx.compose.runtime.mutableStateOf(initialContacts) }
    val (newContact, setNewContact) = remember { androidx.compose.runtime.mutableStateOf("") }
    
    fun updateContacts(newList: List<String>) {
        setContacts(newList)
        val currentSaved = com.nothing.guard.SecurityPreferences.getTrustedContacts(context)
        currentSaved.forEach { com.nothing.guard.SecurityPreferences.removeTrustedContact(context, it) }
        newList.forEach { com.nothing.guard.SecurityPreferences.addTrustedContact(context, it) }
    }

    val trustedContactsScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val contactPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        runCatching {
            if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
                val uri = result.data?.data
                if (uri != null) {
                    val number = resolvePhoneNumberFromUri(context, uri)
                    if (!number.isNullOrBlank()) {
                        val clean = number.trim()
                        if (!contacts.contains(clean)) {
                            updateContacts(contacts + clean)
                        }
                    } else {
                        android.widget.Toast.makeText(context, "Selected contact has no phone number.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }.onFailure { e ->
            com.nothing.guard.utils.DebugLogger.log(context, "TrustedContacts", "Contact selection error: ${e.message}")
            android.widget.Toast.makeText(context, "Could not add contact.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            SettingsCollapsingTopBar(
                "Trusted Contacts (SMS Control)", onBack, trustedContactsScrollBehavior,
                actions = {
                    if (onNavigateToDebugLogs != null) {
                        IconButton(onClick = onNavigateToDebugLogs) {
                            Icon(Icons.Default.BugReport, contentDescription = "Diagnostic Logs")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .nestedScroll(trustedContactsScrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("These contacts can send Remote SMS commands as ordinary SMS text messages only. RCS chats and other internet-based messaging formats are not supported and will not activate a response.\n• ACTIVATE LOST PROTOCOL (rapid red screen, camera flash and Nothing Phone (4a) Glyph Bar alert)\n• LOCK (or LOCKDOWN / LOST)\n• SIREN (or ALERT / SOUND / RING)\n• LOCATION (or TRACK / GPS / LOCATE / WHERE)", 
                 style = SettingsTypography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.padding(bottom = 16.dp))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.OutlinedTextField(
                    value = newContact,
                    onValueChange = { setNewContact(it) },
                    label = { Text("Phone Number") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone)
                )
                Spacer(modifier = Modifier.padding(end = 8.dp))
                androidx.compose.material3.Button(
                    onClick = {
                        runCatching {
                            val intent = android.content.Intent(
                                android.content.Intent.ACTION_PICK,
                                android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                            )
                            contactPickerLauncher.launch(intent)
                        }.onFailure { e ->
                            android.widget.Toast.makeText(context, "Could not open contacts app: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Pick")
                }
                Spacer(modifier = Modifier.padding(end = 8.dp))
                androidx.compose.material3.Button(onClick = {
                    if (newContact.isNotBlank() && !contacts.contains(newContact.trim())) {
                        updateContacts(contacts + newContact.trim())
                        setNewContact("")
                    }
                }) {
                    Text("Add")
                }
            }
            
            Spacer(modifier = Modifier.padding(bottom = 16.dp))
            
            // Remote SMS Diagnostics Section
            RoundedCardContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Remote SMS Diagnostics",
                            style = SettingsTypography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Verify SMS permissions, active status, Device Admin policy, and simulate command matching.",
                        style = SettingsTypography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                val isArmed = com.nothing.guard.SecurityPreferences.isSmsControlArmed(context)
                                val hasReceiveSms = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECEIVE_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val hasSendSms = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.SEND_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val dpm = context.getSystemService(android.app.admin.DevicePolicyManager::class.java)
                                val adminComponent = android.content.ComponentName(context, com.nothing.guard.LockScreenAdminReceiver::class.java)
                                val isAdminActive = dpm?.isAdminActive(adminComponent) ?: false
                                val savedContacts = com.nothing.guard.SecurityPreferences.getTrustedContacts(context)

                                com.nothing.guard.utils.DebugLogger.log(
                                    context,
                                    "RemoteSmsDiagnostics",
                                    "SMS Control Active: $isArmed | RECEIVE_SMS: $hasReceiveSms | SEND_SMS: $hasSendSms | DeviceAdmin: $isAdminActive | Trusted Contacts (${savedContacts.size}): $savedContacts",
                                    force = true
                                )
                                android.widget.Toast.makeText(context, "SMS Diagnostics logged! (${savedContacts.size} contact(s))", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test SMS Config", style = SettingsTypography.bodySmall)
                        }

                        if (onNavigateToDebugLogs != null) {
                            androidx.compose.material3.Button(
                                onClick = onNavigateToDebugLogs,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("View Logs", style = SettingsTypography.bodySmall)
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.padding(bottom = 16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                contacts.forEach { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(contact, modifier = Modifier.weight(1f), style = SettingsTypography.titleMedium)
                        IconButton(onClick = { updateContacts(contacts.filter { it != contact }) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Contact", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimTamperSettingsScreen(
    initialContact: String,
    onSave: (String) -> Unit,
    onNavigateToRingtone: () -> Unit,
    onNavigateToDebugLogs: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val (contact, setContact) = remember { androidx.compose.runtime.mutableStateOf(initialContact) }

    val simTamperScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val contactPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        runCatching {
            if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
                val uri = result.data?.data
                if (uri != null) {
                    val number = resolvePhoneNumberFromUri(context, uri)
                    if (!number.isNullOrBlank()) {
                        setContact(number.trim())
                    } else {
                        android.widget.Toast.makeText(context, "Selected contact has no phone number.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }.onFailure { e ->
            com.nothing.guard.utils.DebugLogger.log(context, "ContactPicker", "SIM Tamper Contact pick error: ${e.message}")
        }
    }

    Scaffold(
        topBar = {
            SettingsCollapsingTopBar("SIM Tamper Settings", onBack, simTamperScrollBehavior)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .nestedScroll(simTamperScrollBehavior.nestedScrollConnection)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Set an emergency contact to receive an SMS alert if your SIM card is removed or changed.", 
                 style = SettingsTypography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.padding(bottom = 16.dp))
            
            com.nothing.guard.ui.components.RoundedCardContainer {
                SettingsRowItem(
                    title = "Alert Sound",
                    subtitle = "Choose loud built-in or custom alerts",
                    icon = androidx.compose.material.icons.Icons.Default.VolumeUp,
                    onClick = onNavigateToRingtone
                )
            }
            Spacer(modifier = Modifier.padding(bottom = 16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.OutlinedTextField(
                    value = contact,
                    onValueChange = { setContact(it) },
                    label = { Text("Emergency Phone Number") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone)
                )
                Spacer(modifier = Modifier.padding(end = 8.dp))
                androidx.compose.material3.Button(onClick = {
                    runCatching {
                        val intent = android.content.Intent(android.content.Intent.ACTION_PICK, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                        contactPickerLauncher.launch(intent)
                    }.onFailure { e ->
                        com.nothing.guard.utils.DebugLogger.log(context, "ContactPicker", "Failed to launch contact picker: ${e.message}")
                    }
                }) {
                    Text("Pick")
                }
            }
            
            Spacer(modifier = Modifier.padding(top = 24.dp))
            androidx.compose.material3.Button(
                onClick = {
                    try {
                        val subManager = context.getSystemService(android.telephony.SubscriptionManager::class.java)
                        val activeSubs = subManager?.activeSubscriptionInfoList
                        val currentIds = activeSubs?.map { "slot${it.simSlotIndex}_sub${it.subscriptionId}" }?.toSet() ?: emptySet()
                        com.nothing.guard.SecurityPreferences.setSavedSubscriptionIds(context, currentIds)
                        android.widget.Toast.makeText(context, "Registered ${currentIds.size} current SIM(s) as trusted.", android.widget.Toast.LENGTH_SHORT).show()
                    } catch (e: SecurityException) {
                        android.widget.Toast.makeText(context, "Permission denied.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Register Current SIMs as Trusted")
            }
            
            Spacer(modifier = Modifier.padding(top = 16.dp))
            androidx.compose.material3.Button(
                onClick = { onSave(contact) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Settings")
            }

            Spacer(modifier = Modifier.padding(top = 24.dp))

            // SIM Tamper Diagnostics Section
            RoundedCardContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "SIM Tamper Diagnostics",
                            style = SettingsTypography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Query active physical/eSIM subscriptions, examine registered SIM snapshots, and verify state change listeners.",
                        style = SettingsTypography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                try {
                                    val subManager = context.getSystemService(android.telephony.SubscriptionManager::class.java)
                                    val activeSubs = subManager?.activeSubscriptionInfoList
                                    val currentIds = activeSubs?.map { "slot${it.simSlotIndex}_sub${it.subscriptionId}" }?.toSet() ?: emptySet()
                                    val saved = com.nothing.guard.SecurityPreferences.getSavedSubscriptionIds(context)
                                    com.nothing.guard.utils.DebugLogger.log(
                                        context,
                                        "SimTamperDiagnostics",
                                        "Detected Active SIMs: $currentIds | Trusted Snapshot: $saved | Emergency Contact: ${if (contact.isNotBlank()) contact else "NONE"}"
                                    )
                                    android.widget.Toast.makeText(context, "SIM diagnostic logged! Found ${currentIds.size} active slot(s).", android.widget.Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    com.nothing.guard.utils.DebugLogger.log(context, "SimTamperDiagnostics", "Failed: ${e.message}")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test SIMs", style = SettingsTypography.bodySmall)
                        }

                        if (onNavigateToDebugLogs != null) {
                            androidx.compose.material3.Button(
                                onClick = onNavigateToDebugLogs,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("View Logs", style = SettingsTypography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugLogsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isDebugEnabled = remember { androidx.compose.runtime.mutableStateOf(com.nothing.guard.SecurityPreferences.isDebugLoggingEnabled(context)) }
    val logsText = remember { androidx.compose.runtime.mutableStateOf(com.nothing.guard.utils.DebugLogger.getLogs(context)) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        topBar = {
            SettingsCollapsingTopBar("Diagnostics", onBack, scrollBehavior) {
                IconButton(onClick = { logsText.value = com.nothing.guard.utils.DebugLogger.getLogs(context) }) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                IconButton(onClick = { com.nothing.guard.utils.DebugLogger.shareLogs(context) }) { Icon(Icons.Default.Share, contentDescription = "Share") }
                IconButton(onClick = {
                    com.nothing.guard.utils.DebugLogger.clearLogs(context)
                    logsText.value = com.nothing.guard.utils.DebugLogger.getLogs(context)
                    android.widget.Toast.makeText(context, "Logs cleared", android.widget.Toast.LENGTH_SHORT).show()
                }) { Icon(Icons.Default.Delete, contentDescription = "Clear") }
            }
        }, containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            RoundedCardContainer {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Diagnostic Logging",
                            style = SettingsTypography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Record low-overhead events to diagnose device issues",
                            style = SettingsTypography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isDebugEnabled.value,
                        onCheckedChange = { enabled ->
                            isDebugEnabled.value = enabled
                            com.nothing.guard.SecurityPreferences.setDebugLoggingEnabled(context, enabled)
                            if (enabled) {
                                com.nothing.guard.utils.DebugLogger.log(context, "DebugLogsScreen", "Diagnostic logging enabled by user")
                            }
                            logsText.value = com.nothing.guard.utils.DebugLogger.getLogs(context)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.padding(top = 16.dp))

            RoundedCardContainer {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Feature Diagnostic Simulations",
                        style = SettingsTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                if (!isDebugEnabled.value) {
                                    isDebugEnabled.value = true
                                    com.nothing.guard.SecurityPreferences.setDebugLoggingEnabled(context, true)
                                }
                                com.nothing.guard.utils.DebugLogger.log(context, "SimTamperTest", "Manual SIM Diagnostic Triggered", force = true)
                                try {
                                    val subManager = context.getSystemService(android.telephony.SubscriptionManager::class.java)
                                    val activeSubs = subManager?.activeSubscriptionInfoList
                                    val currentIds = activeSubs?.map { "slot${it.simSlotIndex}_sub${it.subscriptionId}" }?.toSet() ?: emptySet()
                                    val saved = com.nothing.guard.SecurityPreferences.getSavedSubscriptionIds(context)
                                    com.nothing.guard.utils.DebugLogger.log(context, "SimTamperTest", "Current SIMs: $currentIds | Saved Trusted SIMs: $saved", force = true)
                                } catch (e: Exception) {
                                    com.nothing.guard.utils.DebugLogger.log(context, "SimTamperTest", "SIM query failed: ${e.message}", force = true)
                                }
                                logsText.value = com.nothing.guard.utils.DebugLogger.getLogs(context)
                                android.widget.Toast.makeText(context, "SIM Diagnostic Executed & Logged Below!", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test SIM", style = SettingsTypography.bodySmall)
                        }

                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                if (!isDebugEnabled.value) {
                                    isDebugEnabled.value = true
                                    com.nothing.guard.SecurityPreferences.setDebugLoggingEnabled(context, true)
                                }
                                com.nothing.guard.utils.DebugLogger.log(context, "ChargingTest", "Manual Charger Unplug Test Alert Triggered", force = true)
                                com.nothing.guard.SecurityAlertService.start(context, "Charger Unplug Test Alert")
                                try {
                                    val disarmIntent = android.content.Intent(context, com.nothing.guard.DisarmActivity::class.java).apply {
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(disarmIntent)
                                } catch (_: Exception) {}
                                logsText.value = com.nothing.guard.utils.DebugLogger.getLogs(context)
                                android.widget.Toast.makeText(context, "🚨 Charger Unplug Test Alert Ringing!", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Charger", style = SettingsTypography.bodySmall)
                        }
                    }

                    Spacer(modifier = Modifier.padding(top = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                if (!isDebugEnabled.value) {
                                    isDebugEnabled.value = true
                                    com.nothing.guard.SecurityPreferences.setDebugLoggingEnabled(context, true)
                                }
                                com.nothing.guard.utils.DebugLogger.log(context, "PocketTest", "Manual Pocket Snatch Test Alert Triggered", force = true)
                                com.nothing.guard.SecurityAlertService.start(context, "Pocket Snatch Test Alert")
                                try {
                                    val disarmIntent = android.content.Intent(context, com.nothing.guard.DisarmActivity::class.java).apply {
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(disarmIntent)
                                } catch (_: Exception) {}
                                logsText.value = com.nothing.guard.utils.DebugLogger.getLogs(context)
                                android.widget.Toast.makeText(context, "🚨 Pocket Snatch Test Alert Ringing!", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Pocket", style = SettingsTypography.bodySmall)
                        }

                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                if (!isDebugEnabled.value) {
                                    isDebugEnabled.value = true
                                    com.nothing.guard.SecurityPreferences.setDebugLoggingEnabled(context, true)
                                }
                                com.nothing.guard.utils.DebugLogger.log(context, "IntruderTest", "Manual Intruder Selfie Diagnostic Triggered", force = true)
                                val hasCam = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (!hasCam) {
                                    android.widget.Toast.makeText(context, "⚠️ Camera Permission Required! Please grant Camera permission.", android.widget.Toast.LENGTH_LONG).show()
                                    com.nothing.guard.utils.DebugLogger.log(context, "IntruderTest", "Camera permission missing during test trigger", force = true)
                                } else {
                                    try {
                                        val intent = android.content.Intent(context, com.nothing.guard.IntruderActivity::class.java).apply {
                                            putExtra("IS_TEST_MODE", true)
                                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                        android.widget.Toast.makeText(context, "📸 Capturing test selfie/video in background...", android.widget.Toast.LENGTH_LONG).show()
                                    } catch (e: Exception) {
                                        com.nothing.guard.utils.DebugLogger.log(context, "IntruderTest", "Intruder launch failed: ${e.message}", force = true)
                                    }
                                }
                                logsText.value = com.nothing.guard.utils.DebugLogger.getLogs(context)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Intruder", style = SettingsTypography.bodySmall)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.padding(top = 16.dp))

            Text(
                text = "Diagnostic Log Viewer",
                style = SettingsTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            androidx.compose.material3.Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = logsText.value,
                        style = SettingsTypography.bodySmall,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
