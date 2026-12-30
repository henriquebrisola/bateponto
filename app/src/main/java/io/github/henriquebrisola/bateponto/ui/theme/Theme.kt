package io.github.henriquebrisola.bateponto.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val BatePontoColorScheme = lightColorScheme(
    primary = SwissInk,
    onPrimary = SwissSurface,
    primaryContainer = SwissSurfaceVariant,
    onPrimaryContainer = SwissInk,
    secondary = BrandCobalt,
    onSecondary = SwissSurface,
    tertiary = BrandEmerald,
    onTertiary = SwissSurface,
    background = SwissCanvas,
    onBackground = SwissInk,
    surface = SwissSurface,
    onSurface = SwissInk,
    surfaceVariant = SwissSurfaceVariant,
    onSurfaceVariant = SwissInkMuted,
    outline = SwissOutline,
    error = BrandCoral,
    onError = SwissSurface,
)

@Composable
fun BatePontoTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BatePontoColorScheme,
        typography = BatePontoTypography,
        content = content,
    )
}
