package com.youssef.kora.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

val KoraBackground = Color(0xFF0A0C0F)
val KoraSurface = Color(0xFF14181E)
val KoraSurfaceHigh = Color(0xFF1B2129)
val KoraAccent = Color(0xFF2BE07A)
val KoraOnAccent = Color(0xFF04140A)
val KoraLive = Color(0xFFFF3B4E)
val KoraText = Color(0xFFF2F5F7)
val KoraTextDim = Color(0xFF8B98A5)
val KoraOutline = Color(0xFF232C35)
val KoraLine = Color(0xFF1E2227)
val KoraBar = Color(0xFF101215)

private val KoraColors = darkColorScheme(
    primary = KoraAccent,
    onPrimary = KoraOnAccent,
    secondary = KoraAccent,
    onSecondary = KoraOnAccent,
    background = KoraBackground,
    onBackground = KoraText,
    surface = KoraSurface,
    onSurface = KoraText,
    surfaceVariant = KoraSurfaceHigh,
    onSurfaceVariant = KoraTextDim,
    outline = KoraOutline,
    error = KoraLive,
    onError = Color.White,
)

private val KoraTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun KoraTheme(content: @Composable () -> Unit) {
    // The app is Arabic only: the layout direction is fixed instead of following the device locale,
    // so the interface is right-to-left even on a phone set to English.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = KoraColors, typography = KoraTypography, content = content)
    }
}
