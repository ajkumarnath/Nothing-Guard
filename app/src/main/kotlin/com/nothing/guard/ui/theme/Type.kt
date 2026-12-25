package com.nothing.guard.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nothing.guard.R

/** Font families extracted from the user-supplied Nothing resource package. */
val NType82Headline = FontFamily(Font(R.font.ntype82_headline, FontWeight.Normal))
val NType82Regular = FontFamily(Font(R.font.ntype82_regular, FontWeight.Normal))
val ManropeRegular = FontFamily(Font(R.font.manrope_regular, FontWeight.Normal))
val ManropeMedium = FontFamily(Font(R.font.manrope_medium, FontWeight.Medium))
val ManropeSemiBold = FontFamily(Font(R.font.manrope_semi_bold, FontWeight.SemiBold))
val LetteraMono = FontFamily(Font(R.font.lettera_monoll_regular, FontWeight.Normal))

val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

/** Typography scoped to Settings destinations; About body copy deliberately keeps its existing styles. */
val SettingsTypography = Typography().copy(
    headlineLarge = TextStyle(fontFamily = NType82Headline, fontWeight = FontWeight.Normal, fontSize = 40.sp, lineHeight = 48.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontFamily = NType82Regular, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = NType82Regular, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = ManropeSemiBold, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = ManropeSemiBold, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = ManropeRegular, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = ManropeRegular, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = ManropeRegular, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = ManropeMedium, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontFamily = LetteraMono, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = LetteraMono, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)
)

/** Typography for Control Center, separate from the rest of the app. */
val ControlCenterTypography = Typography().copy(
    headlineSmall = TextStyle(fontFamily = ManropeSemiBold, fontWeight = FontWeight.SemiBold, fontSize = 27.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = NType82Regular, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = ManropeSemiBold, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp),
    titleSmall = TextStyle(fontFamily = ManropeSemiBold, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp),
    bodyLarge = TextStyle(fontFamily = ManropeRegular, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = ManropeRegular, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = ManropeRegular, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontFamily = ManropeMedium, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = ManropeSemiBold, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 22.sp),
    labelSmall = TextStyle(fontFamily = ManropeRegular, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp)
)
