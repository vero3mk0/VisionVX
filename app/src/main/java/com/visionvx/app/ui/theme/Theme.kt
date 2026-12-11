package com.visionvx.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Neon = Color(0xFF39FF14)
val NeonDim = Color(0xFF1F8A0B)
val VxBlack = Color(0xFF0A0A0B)
val VxCharcoal = Color(0xFF16181B)
val VxCharcoalLight = Color(0xFF23262B)
val VxMuted = Color(0xFF9AA3AD)

private val VxTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = 1.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 0.5.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.5.sp),
)

/** Black by default, with an optional charcoal background. Neon green is the only accent. */
@Composable
fun VisionVxTheme(charcoal: Boolean, content: @Composable () -> Unit) {
    val background = if (charcoal) VxCharcoal else VxBlack
    val scheme = darkColorScheme(
        primary = Neon,
        onPrimary = VxBlack,
        secondary = Neon,
        onSecondary = VxBlack,
        background = background,
        onBackground = Color.White,
        surface = VxCharcoal,
        onSurface = Color.White,
        surfaceVariant = VxCharcoalLight,
        onSurfaceVariant = VxMuted,
        outline = NeonDim,
    )
    MaterialTheme(colorScheme = scheme, typography = VxTypography, content = content)
}
