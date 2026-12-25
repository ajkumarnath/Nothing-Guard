package com.nothing.guard.ui.screens

import com.nothing.guard.R
import com.nothing.guard.ui.theme.SettingsTypography
import com.nothing.guard.ui.theme.NType82Headline

import androidx.compose.foundation.Image
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMenuScreen(
    onNavigateToPermissions: () -> Unit,
    onNavigateToTheme: () -> Unit,
    onNavigateToDeviceInfo: () -> Unit,
    onNavigateToDebugLogs: () -> Unit,
    onNavigateToGoogleDrive: (() -> Unit)? = null,
    onNavigateToSafeZones: (() -> Unit)? = null,
    onNavigateToFaq: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = {
                    val collapse = scrollBehavior.state.collapsedFraction.coerceIn(0f, 1f)
                    val headingSize = 40f - (12f * collapse)
                    Text("Settings", fontFamily = NType82Headline, fontWeight = FontWeight.Normal, fontSize = headingSize.sp)
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(paddingValues)
                .padding(horizontal = 24.dp),
            contentPadding = PaddingValues(bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                Text(
                    text = "Manage your protection and app preferences",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = SettingsTypography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp, bottom = 48.dp)
                )
            }
            item {
                NgSettingsSection("App Preferences") {
                    NgSettingsRow("Theme", "Dark mode, colors, and font", R.drawable.ng_ic_paintbrush, onNavigateToTheme)
                    if (onNavigateToGoogleDrive != null) NgSettingsRow("Backup & Restore", "Back up your data and restore it when needed", R.drawable.ng_ic_cloud, onNavigateToGoogleDrive)
                }
            }
            item { Spacer(modifier = Modifier.height(56.dp)) }
            item {
                NgSettingsSection("Data & Privacy") {
                    NgSettingsRow("Manage Permissions", "Control app permissions and background access", R.drawable.ng_ic_guard_check, onNavigateToPermissions)
                    if (onNavigateToSafeZones != null) NgSettingsRow("Safe Zone", "Relax alerts at home and enable them when you leave", R.drawable.ng_ic_safe_zone, onNavigateToSafeZones)
                }
            }
            item { Spacer(modifier = Modifier.height(56.dp)) }
            item {
                NgSettingsSection("Support") {
                    NgSettingsRow("Diagnostics", "View logs and troubleshooting options", R.drawable.ng_ic_terminal, onNavigateToDebugLogs)
                    NgSettingsRow("Device Info", "View current device specifications", R.drawable.ng_ic_smartphone, onNavigateToDeviceInfo)
                    NgSettingsRow("FAQs", "Answers about features and support", R.drawable.ng_ic_book_search, onNavigateToFaq)
                    NgSettingsRow("About", "Version info and about the app", R.drawable.ng_ic_info, onNavigateToAbout)
                }
            }
        }
    }
}

@Composable
private fun NgSettingsSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, style = SettingsTypography.titleLarge, fontWeight = FontWeight.Normal)
        // One grouped card: charcoal rows are divided by a 1dp AMOLED-black separator.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun NgSettingsRow(title: String, subtitle: String, iconRes: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(29.dp), colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, style = SettingsTypography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = SettingsTypography.bodyMedium)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = "Navigate", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(23.dp))
    }
}

/** Large serif title that collapses into the compact toolbar title while the page scrolls. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsCollapsingTopBar(
    title: String,
    onBack: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    useSettingsHeadingScale: Boolean = true,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {}
) {
    val collapse = scrollBehavior.state.collapsedFraction.coerceIn(0f, 1f)
    val headingSize = if (useSettingsHeadingScale) 40f - (12f * collapse) else 24f
    LargeTopAppBar(
        title = { Text(title, fontFamily = NType82Headline, fontWeight = FontWeight.Normal, fontSize = headingSize.sp) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.largeTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

/** Shared title treatment for settings destinations: the page name and matching menu icon. */
@Composable
fun SettingsPageTitle(title: String, @androidx.annotation.DrawableRes iconRes: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(25.dp),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
        )
        Text(title)
    }
}

// Shared settings rows retained for all existing settings sub-screens.
@Composable
fun SettingsRowItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color? = null,
    rowBackground: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (rowBackground != null) Modifier.background(rowBackground) else Modifier)
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint ?: MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = SettingsTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = SettingsTypography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Navigate",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    @androidx.annotation.DrawableRes iconRes: Int? = null,
    isChecked: Boolean,
    rowBackground: androidx.compose.ui.graphics.Color? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (rowBackground != null) Modifier.background(rowBackground) else Modifier)
            .clickable { onCheckedChange(!isChecked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 16.dp)
                    .size(36.dp)
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = SettingsTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = SettingsTypography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        androidx.compose.material3.Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange
        )
    }
}
