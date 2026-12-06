package br.edu.uea.passanorte.ui.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import br.edu.uea.passanorte.R

@OptIn(ExperimentalTextApi::class)
internal val Bricolage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(listOf(400, 500, 600, 700, 800).map { weight ->
        Font(
            resId = R.font.bricolage_grotesque,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    })
} else {
    FontFamily(Font(R.font.bricolage_grotesque))
}

private fun style(size: Int, height: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = Bricolage,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = height.sp,
    letterSpacing = tracking.sp,
)

internal val AmazoniaTypography = Typography(
    displayLarge = style(56, 62, FontWeight.ExtraBold, -1.25),
    displayMedium = style(44, 50, FontWeight.ExtraBold, -1.0),
    displaySmall = style(36, 42, FontWeight.ExtraBold, -0.75),
    headlineLarge = style(32, 38, FontWeight.ExtraBold, -0.6),
    headlineMedium = style(28, 34, FontWeight.Bold, -0.5),
    headlineSmall = style(24, 30, FontWeight.Bold, -0.4),
    titleLarge = style(22, 28, FontWeight.Bold, -0.3),
    titleMedium = style(18, 24, FontWeight.Bold, -0.2),
    titleSmall = style(16, 22, FontWeight.Bold, -0.1),
    bodyLarge = style(17, 25, FontWeight.Normal),
    bodyMedium = style(16, 24, FontWeight.Normal),
    bodySmall = style(16, 24, FontWeight.Normal),
    labelLarge = style(16, 22, FontWeight.SemiBold),
    labelMedium = style(14, 20, FontWeight.SemiBold),
    labelSmall = style(12, 16, FontWeight.SemiBold),
)
