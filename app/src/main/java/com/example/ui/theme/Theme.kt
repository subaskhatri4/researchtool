package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class SysPulseStatusColors(
    val optimal: Color,
    val optimalContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val critical: Color,
    val criticalContainer: Color
)

val LocalStatusColors = staticCompositionLocalOf {
    SysPulseStatusColors(
        optimal = EmeraldMint,
        optimalContainer = Color(0xFF0A2E23),
        warning = AmberWarn,
        warningContainer = Color(0xFF332308),
        critical = CoralCritical,
        criticalContainer = Color(0xFF361214)
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = CyanBright,
    onPrimary = SlateVoid,
    primaryContainer = Color(0xFF0B3B56),
    onPrimaryContainer = Color(0xFFBBE9FF),
    secondary = EmeraldBright,
    onSecondary = SlateVoid,
    secondaryContainer = Color(0xFF0B3B2B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = AmberWarn,
    onTertiary = SlateVoid,
    background = SlateVoid,
    onBackground = SlateTextPrimary,
    surface = SlateSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = SlateContainer,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateContainer,
    surfaceContainerHigh = SlateContainerHigh,
    outline = SlateBorder,
    outlineVariant = Color(0xFF1D344C),
    error = CoralCritical,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = CyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F1FF),
    onPrimaryContainer = Color(0xFF00344D),
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF023E2B),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = LabWhite,
    onBackground = LabTextPrimary,
    surface = LabSurface,
    onSurface = LabTextPrimary,
    surfaceVariant = LabContainer,
    onSurfaceVariant = LabTextSecondary,
    surfaceContainerLow = LabSurface,
    surfaceContainer = LabContainer,
    surfaceContainerHigh = LabContainerHigh,
    outline = LabBorder,
    outlineVariant = Color(0xFFD7E4F0),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val SysPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SysPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val statusColors = if (darkTheme) {
        SysPulseStatusColors(
            optimal = EmeraldBright,
            optimalContainer = Color(0xFF0D3326),
            warning = AmberWarn,
            warningContainer = Color(0xFF382606),
            critical = CoralCritical,
            criticalContainer = Color(0xFF3B1315)
        )
    } else {
        SysPulseStatusColors(
            optimal = Color(0xFF059669),
            optimalContainer = Color(0xFFD1FAE5),
            warning = Color(0xFFD97706),
            warningContainer = Color(0xFFFEF3C7),
            critical = Color(0xFFDC2626),
            criticalContainer = Color(0xFFFEE2E2)
        )
    }

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SysPulseTypography,
            shapes = SysPulseShapes,
            content = content
        )
    }
}
