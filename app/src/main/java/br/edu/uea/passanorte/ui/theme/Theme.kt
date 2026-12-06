package br.edu.uea.passanorte.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEFE1),
    onPrimaryContainer = ForestDeep,
    secondary = Color(0xFF196F80),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDEFF1),
    onSecondaryContainer = Color(0xFF164D58),
    tertiary = Color(0xFFA0471C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE7D7),
    onTertiaryContainer = Color(0xFF743311),
    background = Color(0xFFF7FAF7),
    onBackground = Color(0xFF14201A),
    surface = Color.White,
    onSurface = Color(0xFF14201A),
    surfaceVariant = Color(0xFFEBF2EC),
    onSurfaceVariant = Color(0xFF405247),
    surfaceContainerLow = Color(0xFFF0F5F0),
    surfaceContainer = Color(0xFFEBF2EC),
    surfaceContainerHigh = Color(0xFFE5EDE6),
    outline = Color(0xFF607368),
    outlineVariant = Color(0xFFC7D7CC),
    error = Color(0xFF9B241C),
    onError = Color.White,
    errorContainer = Color(0xFFFFE3DE),
    onErrorContainer = Color(0xFF751A15),
)

private val DarkColorScheme = darkColorScheme(
    primary = ForestLogo,
    onPrimary = Color(0xFF0C2217),
    primaryContainer = Color(0xFF244532),
    onPrimaryContainer = Color(0xFFB6E4C3),
    secondary = Color(0xFF79C9D5),
    onSecondary = Color(0xFF082E36),
    secondaryContainer = Color(0xFF1B3941),
    onSecondaryContainer = Color(0xFFB5E4EA),
    tertiary = Color(0xFFF5AD79),
    onTertiary = Color(0xFF461F08),
    tertiaryContainer = Color(0xFF522D1C),
    onTertiaryContainer = Color(0xFFFFD6BA),
    background = Color(0xFF0D1511),
    onBackground = Color(0xFFE8F0EA),
    surface = Color(0xFF141F19),
    onSurface = Color(0xFFE8F0EA),
    surfaceVariant = Color(0xFF23332A),
    onSurfaceVariant = Color(0xFFBCCEC0),
    surfaceContainerLow = Color(0xFF17231C),
    surfaceContainer = Color(0xFF1B2820),
    surfaceContainerHigh = Color(0xFF23332A),
    outline = Color(0xFF8EA397),
    outlineVariant = Color(0xFF405349),
    error = Color(0xFFFFB4A8),
    onError = Color(0xFF5A1711),
    errorContainer = Color(0xFF5D2119),
    onErrorContainer = Color(0xFFFFDAD4),
)

@Composable
fun PassaNorteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = AmazoniaTypography,
        content = content
    )
}
