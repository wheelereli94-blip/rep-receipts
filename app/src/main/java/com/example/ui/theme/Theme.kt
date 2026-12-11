package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RepReceiptsDarkColorScheme = darkColorScheme(
    primary = SafetyOrange,
    onPrimary = OffWhiteText,
    primaryContainer = SafetyOrangeContainer,
    onPrimaryContainer = SafetyOrangeLight,
    secondary = EmeraldMatch,
    onSecondary = ObsidianBg,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldMatch,
    tertiary = PartyDemocrat,
    onTertiary = OffWhiteText,
    error = CrimsonMismatch,
    onError = OffWhiteText,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonMismatch,
    background = ObsidianBg,
    onBackground = OffWhiteText,
    surface = ElevatedCard,
    onSurface = OffWhiteText,
    surfaceVariant = ElevatedCardHigh,
    onSurfaceVariant = MutedSlateText,
    outline = CrispBorder,
    outlineVariant = SubtleBorder
)

private val RepReceiptsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun RepReceiptsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RepReceiptsDarkColorScheme,
        typography = RepReceiptsTypography,
        shapes = RepReceiptsShapes,
        content = content
    )
}
