package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HelldeckColorScheme = darkColorScheme(
    primary = CrimsonBlood,
    onPrimary = BoneParchment,
    primaryContainer = CharcoalPanel,
    onPrimaryContainer = BoneParchment,
    secondary = SoulCyan,
    onSecondary = InkBlack,
    secondaryContainer = SoulCyanDeep,
    onSecondaryContainer = BoneParchment,
    tertiary = CovenantGold,
    onTertiary = InkBlack,
    background = ObsidianDark,
    onBackground = BoneParchment,
    surface = CharcoalPanel,
    onSurface = BoneParchment,
    surfaceVariant = StoneBorder,
    onSurfaceVariant = WarmVellum,
    outline = StoneBorder,
    error = CrimsonGlow,
    onError = VoidBlack
)

@Composable
fun HelldeckTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HelldeckColorScheme,
        typography = HelldeckTypography,
        content = content
    )
}
