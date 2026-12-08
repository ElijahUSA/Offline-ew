package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ArchivalSemanticColors(
    val needsDataText: Color,
    val needsDataContainer: Color,
    val completeText: Color,
    val completeContainer: Color,
    val editedText: Color,
    val editedContainer: Color,
)

val LocalArchivalColors = staticCompositionLocalOf {
    ArchivalSemanticColors(
        needsDataText = NeedsAmber,
        needsDataContainer = NeedsAmberContainer,
        completeText = CompleteEmerald,
        completeContainer = CompleteEmeraldContainer,
        editedText = MuseumBrass,
        editedContainer = MuseumBrassContainer,
    )
}

private val ArchivalDarkColorScheme = darkColorScheme(
    primary = MuseumBrass,
    onPrimary = OnMuseumBrass,
    primaryContainer = MuseumBrassContainer,
    onPrimaryContainer = GalleryParchment,
    secondary = ArchivalStone,
    onSecondary = ObsidianCanvas,
    secondaryContainer = CharcoalSurfaceHighest,
    onSecondaryContainer = GalleryParchment,
    tertiary = NeedsAmber,
    onTertiary = ObsidianCanvas,
    background = ObsidianCanvas,
    onBackground = GalleryParchment,
    surface = CharcoalSurface,
    onSurface = GalleryParchment,
    surfaceVariant = CharcoalSurfaceHigh,
    onSurfaceVariant = ArchivalStone,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceHigh,
    surfaceContainerHigh = CharcoalSurfaceHighest,
    surfaceContainerHighest = Color(0xFF302C27),
    outline = ArchivalOutline,
    outlineVariant = ArchivalOutlineVariant,
    error = ArchivalCrimson,
    onError = ObsidianCanvas,
    errorContainer = ArchivalCrimsonContainer,
    onErrorContainer = Color(0xFFFECACA),
)

private val ArchivalLightColorScheme = lightColorScheme(
    primary = DeepBronze,
    onPrimary = PaperSurface,
    primaryContainer = DeepBronzeContainer,
    onPrimaryContainer = CharcoalInk,
    secondary = WarmSlate,
    onSecondary = PaperSurface,
    secondaryContainer = PaperSurfaceHigh,
    onSecondaryContainer = CharcoalInk,
    tertiary = LightAmber,
    onTertiary = PaperSurface,
    background = PaperCanvas,
    onBackground = CharcoalInk,
    surface = PaperSurface,
    onSurface = CharcoalInk,
    surfaceVariant = PaperSurfaceHigh,
    onSurfaceVariant = WarmSlate,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = PaperCanvas,
    surfaceContainer = PaperSurfaceHigh,
    surfaceContainerHigh = PaperSurfaceHighest,
    surfaceContainerHighest = Color(0xFFDCD6C9),
    outline = PaperOutline,
    outlineVariant = PaperOutlineVariant,
    error = Color(0xFFB91C1C),
    onError = PaperSurface,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

@Composable
fun WeissCatalogueTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ArchivalDarkColorScheme else ArchivalLightColorScheme
    val semanticColors = if (darkTheme) {
        ArchivalSemanticColors(
            needsDataText = NeedsAmber,
            needsDataContainer = NeedsAmberContainer,
            completeText = CompleteEmerald,
            completeContainer = CompleteEmeraldContainer,
            editedText = MuseumBrass,
            editedContainer = MuseumBrassContainer,
        )
    } else {
        ArchivalSemanticColors(
            needsDataText = LightAmber,
            needsDataContainer = LightAmberContainer,
            completeText = LightEmerald,
            completeContainer = LightEmeraldContainer,
            editedText = DeepBronze,
            editedContainer = DeepBronzeContainer,
        )
    }

    CompositionLocalProvider(LocalArchivalColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WeissTypography,
            content = content,
        )
    }
}
