package com.nothing.guard.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.nothing.guard.R
import com.nothing.guard.ui.theme.ControlCenterTypography
import com.nothing.guard.ui.theme.AppTypography
import com.nothing.guard.ui.theme.NType82Regular
import com.nothing.guard.ui.theme.ManropeRegular
import com.nothing.guard.ui.theme.ManropeSemiBold

private val NgOutline = Color(0xFF3A3A3A)
private val NgRed = Color(0xFFF5283C)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    isArmed: Boolean,
    isPocketArmed: Boolean,
    isChargingArmed: Boolean,
    isIntruderSelfieArmed: Boolean,
    isSmsControlArmed: Boolean,
    onToggleSimArm: (Boolean) -> Unit,
    onTogglePocketArm: (Boolean) -> Unit,
    onToggleChargingArm: (Boolean) -> Unit,
    onToggleIntruderSelfie: (Boolean) -> Unit,
    onToggleSmsControl: (Boolean) -> Unit,
    onRestoreRinger: () -> Unit,
    onOpenScreenGuard: () -> Unit,
    isFakeShutdownEnabled: Boolean,
    onToggleFakeShutdown: (Boolean) -> Unit,
    navController: NavController
) {
    var showSmsInfoDialog by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleTrigger = rememberLifecycleTrigger()
    val safeZoneVersion = rememberSafeZoneVersion()
    val effective = remember(safeZoneVersion, lifecycleTrigger, isPocketArmed, isChargingArmed) {
        com.nothing.guard.ProtectionController.effective(context)
    }
    val zoneStatus = remember(safeZoneVersion, lifecycleTrigger) { safeZoneUiStatus(context) }
    val activeCount = listOf(isArmed, isPocketArmed, isChargingArmed, isSmsControlArmed,
        isFakeShutdownEnabled, isIntruderSelfieArmed).count { it }

    androidx.compose.material3.MaterialTheme(typography = ControlCenterTypography) {
    val homeListState = rememberLazyListState()
    val density = LocalDensity.current
    val collapseDistancePx = with(density) { 156.dp.toPx() }
    val scrollProgress by remember {
        derivedStateOf {
            if (homeListState.firstVisibleItemIndex > 0) 1f
            else (homeListState.firstVisibleItemScrollOffset / collapseDistancePx).coerceIn(0f, 1f)
        }
    }
    val headerLogoSize by androidx.compose.animation.core.animateDpAsState(
        targetValue = 44.dp * scrollProgress,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 180),
        label = "homeHeaderLogoSize"
    )
    val headerLogoGap by androidx.compose.animation.core.animateDpAsState(
        targetValue = 14.dp * scrollProgress,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 180),
        label = "homeHeaderLogoGap"
    )
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(paddingValues)
        ) {
            // Locked brand bar. The compact logo joins the centred brand lockup as the hero logo scrolls away.
            Box(
                modifier = Modifier.fillMaxWidth().height(88.dp).background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.ng_logo_icon),
                        contentDescription = "Nothing Guard logo",
                        modifier = Modifier.size(headerLogoSize).graphicsLayer { alpha = scrollProgress }
                    )
                    Spacer(modifier = Modifier.width(headerLogoGap))
                    Text(
                        "Nothing Guard",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ManropeSemiBold),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (36f - 4f * scrollProgress).sp,
                        maxLines = 1,
                        letterSpacing = (-0.35).sp
                    )
                }
            }

            LazyColumn(
                state = homeListState,
                modifier = Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
            item(key = "home_brand_hero") {
                Box(
                    modifier = Modifier.fillMaxWidth().height(216.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.ng_logo_icon),
                        contentDescription = "Nothing Guard",
                        modifier = Modifier.size(160.dp).graphicsLayer {
                            val scale = 1f - (0.58f * scrollProgress)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - scrollProgress
                        }
                    )
                }
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                val protectionStatusColor = when {
                                    activeCount >= 3 -> Color(0xFF35C76F)
                                    activeCount == 0 -> NgRed
                                    else -> Color(0xFFFFB020)
                                }
                                Box(Modifier.size(8.dp).background(protectionStatusColor, CircleShape))
                                Text(
                                    when { activeCount >= 3 -> "Protection Active"; activeCount == 0 -> "Protection Inactive"; else -> "Protection Partially Active" },
                                    color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, fontSize = 21.sp
                                )
                            }
                            Text(
                                "$activeCount of 6 protection features enabled",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall
                            )
                        }
                        val protectionShieldIcon = when {
                            activeCount == 0 -> R.drawable.ng_ic_widget_shield_inactive
                            activeCount < 3 -> R.drawable.ng_ic_widget_shield_partial
                            else -> R.drawable.ng_ic_widget_shield_check
                        }
                        Image(painter = painterResource(protectionShieldIcon), contentDescription = null, modifier = Modifier.size(42.dp), colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface))
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(56.dp)) }
            item { NgSectionTitle("Device Actions") }
            item { Spacer(modifier = Modifier.height(10.dp)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NgFeatureTile(
                        title = "SIM Protection",
                        iconRes = R.drawable.ng_ic_sim_card,
                        checked = isArmed,
                        onChecked = onToggleSimArm,
                        onClick = { navController.navigate(Screen.SimTamperSettings.route) },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    NgFeatureTile(
                        title = "Pocket Snatch Protection",
                        iconRes = R.drawable.ng_ic_pocket_snatch,
                        checked = isPocketArmed,
                        status = when { effective.pocketPausedByZone -> "Paused at home"; effective.pocketArmedByZone -> "Enabled by Safe Zone"; else -> null },
                        onChecked = onTogglePocketArm,
                        onClick = { navController.navigate(Screen.PocketSettings.route) },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NgFeatureTile(
                        title = "Charging Guard",
                        iconRes = R.drawable.ng_ic_battery_charging,
                        checked = isChargingArmed,
                        status = when { effective.chargingPausedByZone -> "Paused at home"; effective.chargingArmedByZone -> "Enabled by Safe Zone"; else -> null },
                        onChecked = onToggleChargingArm,
                        onClick = { navController.navigate(Screen.ChargingSettings.route) },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    NgFeatureTile(
                        title = "Remote SMS Control",
                        iconRes = R.drawable.ng_ic_terminal,
                        checked = isSmsControlArmed,
                        onChecked = onToggleSmsControl,
                        onClick = { navController.navigate(Screen.RemoteSmsSettings.route) },
                        onLongClick = { showSmsInfoDialog = true },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(56.dp))
                NgSectionTitle("Privacy Actions")
                Spacer(modifier = Modifier.height(10.dp))
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NgFeatureTile(
                        title = "Decoy Power Off",
                        iconRes = R.drawable.ng_ic_power,
                        checked = isFakeShutdownEnabled,
                        onChecked = onToggleFakeShutdown,
                        onClick = onOpenScreenGuard,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    NgFeatureTile(
                        title = "Intruder Selfie",
                        iconRes = R.drawable.ng_ic_camera,
                        checked = isIntruderSelfieArmed,
                        onChecked = onToggleIntruderSelfie,
                        onClick = { navController.navigate(Screen.IntruderSettings.route) },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(56.dp))
                NgSectionTitle("Smart Detection")
                Spacer(modifier = Modifier.height(10.dp))
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { navController.navigate(Screen.SafeZones.route) })
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        NgIconContainer { Image(painter = painterResource(R.drawable.ng_ic_safe_zone), contentDescription = null, modifier = Modifier.size(34.dp), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.onSurface)) }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Safe Zone", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall, fontSize = 21.sp)
                            Text(zoneStatus.badge, color = safeZoneToneColor(zoneStatus.tone), style = MaterialTheme.typography.labelSmall, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Image(painter = painterResource(R.drawable.ng_ic_chevron_right), contentDescription = "Open Safe Zone", modifier = Modifier.size(20.dp), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(42.dp))
                Text(
                    "INTELLIGENT ANTI-THEFT & DEVICE PROTECTION",
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = AppTypography.labelMedium,
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    letterSpacing = 0.15.sp
                )
            }
            }
        }
    }

    if (showSmsInfoDialog) {
        AlertDialog(
            onDismissRequest = { showSmsInfoDialog = false },
            title = { Text("Remote SMS Commands", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Authorized trusted contacts must send these commands as ordinary SMS text messages. RCS chats and other internet-based messaging formats are not supported and will not activate a response:", style = MaterialTheme.typography.bodyMedium)
                    Text("• ACTIVATE LOST PROTOCOL\n  Starts the emergency siren, rapid red screen pulse, camera flashlight strobe and Nothing Phone (4a) Glyph Bar flash.", style = MaterialTheme.typography.bodySmall)
                    Text("• LOCK (or LOCKDOWN / LOST)\n  Instantly locks the device screen.", style = MaterialTheme.typography.bodySmall)
                    Text("• SIREN (or ALERT / SOUND / RING)\n  Triggers anti-theft siren at max volume.", style = MaterialTheme.typography.bodySmall)
                    Text("• LOCATION (or TRACK / GPS / LOCATE / WHERE)\n  Enables location & mobile data and sends back the live Google Maps pin.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showSmsInfoDialog = false }) { Text("Got it") } }
        )
    }
    }
}

@Composable
private fun NgSectionTitle(title: String) {
    Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge.copy(fontFamily = NType82Regular, fontSize = 22.sp), fontWeight = FontWeight.Normal)
}

@Composable
private fun NgIconContainer(content: @Composable () -> Unit) {
    Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) { content() }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun NgFeatureTile(
    title: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    status: String? = null,
    onLongClick: (() -> Unit)? = null,
    compact: Boolean = false
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(if (compact) 22.dp else 20.dp),
        modifier = modifier
            .then(if (compact) Modifier.aspectRatio(0.96f) else Modifier.fillMaxWidth().height(142.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        if (compact) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium.copy(fontFamily = ManropeSemiBold, fontSize = 21.sp), fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text(
                    if (checked) "On" else "Off",
                    color = if (checked) Color(0xFF35C76F) else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = ManropeSemiBold, fontSize = 18.sp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                if (status != null) {
                    Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                Spacer(modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = checked, onCheckedChange = onChecked)
                    Spacer(modifier = Modifier.weight(1f))
                    Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                        if (iconRes != null) Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(34.dp), colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface))
                        else if (icon != null) Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(32.dp))
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NgIconContainer {
                        if (iconRes != null) Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(25.dp), colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface))
                        else if (icon != null) Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(23.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium.copy(fontFamily = ManropeSemiBold, fontSize = 21.sp), fontWeight = FontWeight.SemiBold)
                        Text(if (checked) "On" else "Off", color = if (checked) Color(0xFF35C76F) else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium.copy(fontFamily = ManropeSemiBold, fontSize = 18.sp), fontWeight = FontWeight.SemiBold, maxLines = 1)
                        if (status != null) Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.weight(1f))
                    Switch(checked = checked, onCheckedChange = onChecked)
                }
            }
        }
    }
}
