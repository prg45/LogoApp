package de.logoapp.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Calm, warm colours; strong colours only for feedback. */
object LogoColors {
    val Background = Color(0xFFFFF8EC)
    val Surface = Color(0xFFFFFFFF)
    val Primary = Color(0xFF3D7DCA)
    val Secondary = Color(0xFFF4A340)
    val Correct = Color(0xFF4CAF50)
    val Retry = Color(0xFFFFB74D)
    val Text = Color(0xFF3A3A3A)
    val Muted = Color(0xFF9E9E9E)
    val TilePalette = listOf(
        Color(0xFFBFE3FF), Color(0xFFFFD9A8), Color(0xFFC8EBC0), Color(0xFFF7C6D9), Color(0xFFE0D4FA),
    )
}

private val colors = lightColorScheme(
    primary = LogoColors.Primary,
    secondary = LogoColors.Secondary,
    background = LogoColors.Background,
    surface = LogoColors.Surface,
    onBackground = LogoColors.Text,
    onSurface = LogoColors.Text,
)

private val typography = Typography(
    displayMedium = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 20.sp),
    bodyMedium = TextStyle(fontSize = 18.sp),
    labelLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium),
)

private val shapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(36.dp),
)

@Composable
fun LogoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}
