package com.nothing.guard.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ColorFilter
import com.nothing.guard.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nothing.guard.SecurityPreferences

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PocketSettingsScreen(
    onNavigateToRingtone: () -> Unit,
    onNavigateToDebugLogs: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var armingDelay by remember { mutableIntStateOf(SecurityPreferences.getPocketArmingDelay(context)) }
    var gracePeriod by remember { mutableIntStateOf(SecurityPreferences.getPocketGracePeriod(context)) }
    var pocketSensitivity by remember { mutableStateOf(SecurityPreferences.getPocketSensitivity(context)) }
    var useStrobe by remember { mutableStateOf(SecurityPreferences.isPocketUseStrobe(context)) }
    var forceVolume by remember { mutableStateOf(SecurityPreferences.isPocketForceVolume(context)) }
    
    var showDialogFor by remember { mutableStateOf<String?>(null) }
    
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                useStrobe = true
                SecurityPreferences.setPocketUseStrobe(context, true)
            } else {
                useStrobe = false
                SecurityPreferences.setPocketUseStrobe(context, false)
            }
        }
    )

    if (showDialogFor != null) {
        val title = when (showDialogFor) {
            "activating" -> "Alert Delay"
            "grace" -> "Grace Period"
            "strobe" -> "Flashlight Strobe"
            "volume" -> "Force Max Volume"
            else -> ""
        }
        val text = when (showDialogFor) {
            "activating" -> "Wait time before turning on the alert, giving you time to put the phone in your pocket safely."
            "grace" -> "Wait time before the alert goes off after taking the phone out of your pocket. The phone vibrates silently to warn you to unlock it."
            "strobe" -> "Quickly flashes the phone flashlight when the alert triggers. (Needs Camera permission)"
            "volume" -> "Forces the volume to maximum when the alert triggers, even if your phone is on silent."
            else -> ""
        }
        AlertDialog(
            onDismissRequest = { showDialogFor = null },
            title = { Text(title) },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = { showDialogFor = null }) {
                    Text("Got it")
                }
            }
        )
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        topBar = {
            SettingsCollapsingTopBar("Pocket Snatch Settings", onBack, scrollBehavior)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Hint text
            Text(
                text = "Tip: Long-press any setting to learn more about what it does.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            com.nothing.guard.ui.components.RoundedCardContainer {
                SettingsRowItem(
                    title = "Alert Sound",
                    subtitle = "Choose loud built-in or custom alerts",
                    icon = Icons.Default.VolumeUp,
                    onClick = onNavigateToRingtone
                )
            }

            // Timing controls grouped in one theme-aware card.
            com.nothing.guard.ui.components.RoundedCardContainer {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = { }, onLongClick = { showDialogFor = "activating" }
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Alert Delay", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("0s")
                            Text("${armingDelay}s", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("15s")
                        }
                        Slider(value = armingDelay.toFloat(), onValueChange = {
                            armingDelay = it.toInt()
                            SecurityPreferences.setPocketArmingDelay(context, armingDelay)
                        }, valueRange = 0f..15f, steps = 14)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = { }, onLongClick = { showDialogFor = "grace" }
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Grace Period (Warning)", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("0s")
                            Text("${gracePeriod}s", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("10s")
                        }
                        Slider(value = gracePeriod.toFloat(), onValueChange = {
                            gracePeriod = it.toInt()
                            SecurityPreferences.setPocketGracePeriod(context, gracePeriod)
                        }, valueRange = 0f..10f, steps = 9)
                    }
                }
            }

            // Sensitivity choices share one card, with circular selectable controls.
            com.nothing.guard.ui.components.RoundedCardContainer {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Pocket Snatch Sensitivity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Choose how much movement is required to trigger protection.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "LOW" to "Low",
                            "MEDIUM" to "Medium",
                            "HIGH" to "High"
                        ).forEach { (value, label) ->
                            val selected = pocketSensitivity == value
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable {
                                            pocketSensitivity = value
                                            SecurityPreferences.setPocketSensitivity(context, value)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val iconTint = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                    when (value) {
                                        "LOW" -> Icon(
                                            painter = painterResource(R.drawable.ic_sensitivity_feather),
                                            contentDescription = "$label sensitivity",
                                            tint = iconTint,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        "MEDIUM" -> Icon(
                                            painter = painterResource(R.drawable.ic_sensitivity_medium_accelerometer),
                                            contentDescription = "$label sensitivity",
                                            tint = iconTint,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        else -> Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = "$label sensitivity",
                                            tint = iconTint,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when (value) { "LOW" -> "1.0 g"; "MEDIUM" -> "0.75 g"; else -> "0.5 g" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Flashlight and volume controls grouped in a second theme-aware card.
            com.nothing.guard.ui.components.RoundedCardContainer {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = {
                                val newStrobe = !useStrobe
                                if (newStrobe && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    useStrobe = newStrobe
                                    SecurityPreferences.setPocketUseStrobe(context, newStrobe)
                                }
                            }, onLongClick = { showDialogFor = "strobe" }
                        ).padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(painter = painterResource(R.drawable.ng_ic_flashlight_strobe), contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface)
                            Text("Flashlight Strobe", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                        Switch(checked = useStrobe, onCheckedChange = null)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = {
                                val newVol = !forceVolume
                                forceVolume = newVol
                                SecurityPreferences.setPocketForceVolume(context, newVol)
                            }, onLongClick = { showDialogFor = "volume" }
                        ).padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(imageVector = Icons.Default.Speaker, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface)
                            Text("Force Max Volume", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                        Switch(checked = forceVolume, onCheckedChange = null)
                    }
                }
            }

            // Debug & Diagnostics Section for Pocket Snatch
            com.nothing.guard.ui.components.RoundedCardContainer {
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
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Pocket Snatch Diagnostics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Debug pocket sensor responses, proximity triggers, and acceleration threshold logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                val sensorManager = context.getSystemService(android.hardware.SensorManager::class.java)
                                val proximity = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_PROXIMITY)
                                val accel = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
                                com.nothing.guard.utils.DebugLogger.log(
                                    context,
                                    "PocketDiagnostics",
                                    "Proximity Sensor: ${proximity?.name ?: "NOT FOUND"} (Max range: ${proximity?.maximumRange ?: 0}cm) | Accelerometer: ${accel?.name ?: "NOT FOUND"}"
                                )
                                android.widget.Toast.makeText(context, "Pocket sensor diagnostic recorded in logs!", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Sensor", style = MaterialTheme.typography.bodySmall)
                        }

                        if (onNavigateToDebugLogs != null) {
                            androidx.compose.material3.Button(
                                onClick = onNavigateToDebugLogs,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("View Logs", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
