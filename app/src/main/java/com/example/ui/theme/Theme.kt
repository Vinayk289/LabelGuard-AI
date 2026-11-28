package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LabelGuardDarkColorScheme = darkColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealBright,
    secondary = EmeraldAccent,
    onSecondary = TealOnPrimary,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldBright,
    tertiary = StatusReview,
    onTertiary = NavyVoid,
    tertiaryContainer = StatusReviewBg,
    onTertiaryContainer = StatusReview,
    error = StatusFail,
    onError = CrispWhite,
    errorContainer = StatusFailBg,
    onErrorContainer = StatusFail,
    background = NavyDeep,
    onBackground = CrispWhite,
    surface = NavySurface,
    onSurface = CrispWhite,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = SlateMuted,
    outline = NavyBorder,
    outlineVariant = NavyBorderSubtle
)

val LabelGuardShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LabelGuardTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LabelGuardDarkColorScheme,
        typography = LabelGuardTypography,
        shapes = LabelGuardShapes,
        content = content
    )
}
