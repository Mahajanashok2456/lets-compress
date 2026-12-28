package com.formready.kb.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Modern Material 3 Expressive palette derived strictly from logo.png:
 * - Crisp warm ivory canvas (#FBF9F2) & pure white elevated cards (#FFFFFF)
 * - Deep forest teal hero & primary actions (#015951 -> #013B35)
 * - Golden yellow & amber highlights (#FBC617 / #E5890A)
 * - Pine charcoal ink (#0B1F1D)
 */
object RetroPalette {
    val Background = Color(0xFFFBF9F2)
    val Surface = Color(0xFFFBF9F2)
    val SurfaceDim = Color(0xFFE7E1CE)
    val SurfaceLowest = Color(0xFFFFFFFF)
    val SurfaceLow = Color(0xFFF3EFE2)
    val SurfaceHigh = Color(0xFFEAE3D0)
    val SurfaceHighest = Color(0xFFE0D6BE)

    val Outline = Color(0xFFE2DCCB)
    val OutlineStrong = Color(0xFF015951)
    val OutlineVariant = Color(0xFFECE6D8)

    // Primary Brand Accent: Deep Forest Teal from logo.png
    val ActionOrange = Color(0xFF015951)
    val ActionOrangeDeep = Color(0xFF013B35)
    val ActionOrangeHover = Color(0xFF01443E)
    val ActionOrangeSoft = Color(0xFFE5F3F0)
    val OnActionOrange = Color(0xFFFFFFFF)

    // Logo Gold & Amber accents
    val LogoGold = Color(0xFFFBC617)
    val LogoAmber = Color(0xFFE5890A)
    val LogoGoldSoft = Color(0xFFFFF4CC)
    val LogoGoldInk = Color(0xFF072420)
    val LogoSky = Color(0xFF63D7FD)

    val Navy = Color(0xFF014343)
    val NavyHover = Color(0xFF025E5A)
    val OnNavy = Color(0xFFFFFFFF)

    val Teal = Color(0xFF02765F)
    val TealContainer = Color(0xFFE2F2EE)
    val OnTeal = Color(0xFFFFFFFF)

    val Ink = Color(0xFF0B1F1D)
    val InkSecondary = Color(0xFF536966)
    val InverseInk = Color(0xFFFFFFFF)

    val Error = Color(0xFFB33B17)
    val ErrorContainer = Color(0xFFFCEDE5)

    val ShadowTint = Color(0xFF013B35)
}

private val RetroColorScheme = lightColorScheme(
    primary = RetroPalette.ActionOrange,
    onPrimary = RetroPalette.OnActionOrange,
    primaryContainer = RetroPalette.ActionOrangeSoft,
    onPrimaryContainer = RetroPalette.ActionOrangeHover,
    secondary = RetroPalette.Teal,
    onSecondary = RetroPalette.OnTeal,
    secondaryContainer = RetroPalette.TealContainer,
    onSecondaryContainer = RetroPalette.Teal,
    tertiary = RetroPalette.LogoAmber,
    onTertiary = RetroPalette.InverseInk,
    tertiaryContainer = RetroPalette.LogoGoldSoft,
    onTertiaryContainer = RetroPalette.Ink,
    error = RetroPalette.Error,
    onError = RetroPalette.InverseInk,
    errorContainer = RetroPalette.ErrorContainer,
    background = RetroPalette.Background,
    onBackground = RetroPalette.Ink,
    surface = RetroPalette.SurfaceLowest,
    onSurface = RetroPalette.Ink,
    surfaceVariant = RetroPalette.SurfaceLow,
    onSurfaceVariant = RetroPalette.InkSecondary,
    outline = RetroPalette.Outline,
    outlineVariant = RetroPalette.OutlineVariant,
    inverseSurface = RetroPalette.Ink,
    inverseOnSurface = RetroPalette.InverseInk
)

private val RetroTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.35).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
)

private val RetroShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FormReadyTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RetroColorScheme,
        typography = RetroTypography,
        shapes = RetroShapes,
        content = content
    )
}
