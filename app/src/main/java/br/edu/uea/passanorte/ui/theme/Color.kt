package br.edu.uea.passanorte.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

internal val Forest = Color(0xFF2F7D4E)
internal val ForestDeep = Color(0xFF25643F)
internal val ForestLogo = Color(0xFF52A66F)
internal val River = Color(0xFF1F7A8C)
internal val Sun = Color(0xFFE8772E)
internal val OnSun = Color(0xFF23160E)
internal val HeroBrush = Brush.linearGradient(listOf(Color(0xFF153825), Color(0xFF104552)))

val GreenPrimary @Composable get() = MaterialTheme.colorScheme.primary
val OnGreenPrimary @Composable get() = MaterialTheme.colorScheme.onPrimary
val GreenDeep @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer
val Mint @Composable get() = MaterialTheme.colorScheme.primaryContainer
val NavyText @Composable get() = MaterialTheme.colorScheme.onSurface
val BodyText @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val MutedText @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val AppBackground @Composable get() = MaterialTheme.colorScheme.background
val AppSurface @Composable get() = MaterialTheme.colorScheme.surface
val FieldBlue @Composable get() = MaterialTheme.colorScheme.surfaceVariant
val DividerBlue @Composable get() = MaterialTheme.colorScheme.outlineVariant
val LogoRing @Composable get() = MaterialTheme.colorScheme.secondaryContainer
val CompassBrown @Composable get() = MaterialTheme.colorScheme.tertiary
val RiverText @Composable get() = MaterialTheme.colorScheme.secondary
val AppError @Composable get() = MaterialTheme.colorScheme.error
