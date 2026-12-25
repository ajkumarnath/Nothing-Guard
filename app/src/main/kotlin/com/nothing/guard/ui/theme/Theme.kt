package com.nothing.guard.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

enum class DarkModeOption {
    System,
    Light,
    Dark
}

@Composable
fun NothingGuardTheme(
    appTheme: AppTheme = AppTheme.Default,
    darkMode: DarkModeOption = DarkModeOption.System,
    amoledMode: Boolean = false,
    useSystemFont: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (darkMode) {
        DarkModeOption.System -> systemDark
        DarkModeOption.Light -> false
        DarkModeOption.Dark -> true
    }

    val context = LocalContext.current
    val nothingGuardDarkScheme = androidx.compose.material3.darkColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFFF5283C),
        onPrimary = androidx.compose.ui.graphics.Color.White,
        secondary = androidx.compose.ui.graphics.Color(0xFFF5F5F5),
        onSecondary = androidx.compose.ui.graphics.Color.Black,
        background = androidx.compose.ui.graphics.Color(0xFF000000),
        onBackground = androidx.compose.ui.graphics.Color(0xFFF5F5F5),
        surface = androidx.compose.ui.graphics.Color(0xFF000000),
        onSurface = androidx.compose.ui.graphics.Color(0xFFF5F5F5),
        surfaceVariant = androidx.compose.ui.graphics.Color(0xFF242424),
        onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFA7A7A7),
        outline = androidx.compose.ui.graphics.Color(0xFF3A3A3A),
        outlineVariant = androidx.compose.ui.graphics.Color(0xFF3A3A3A),
        surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFF000000),
        surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF111111),
        surfaceContainer = androidx.compose.ui.graphics.Color(0xFF1A1A1A),
        surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF1A1A1A),
        surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF242424),
        error = androidx.compose.ui.graphics.Color(0xFFF5283C)
    )
    val colorScheme = when {
        appTheme == AppTheme.Default && isDark -> nothingGuardDarkScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamicScheme = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            dynamicScheme
        }
        isDark -> appTheme.getDarkColorScheme()
        else -> appTheme.getLightColorScheme()
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = AppShapes,
        typography = AppTypography,
        content = content
    )
}
