package com.fatihz.work.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgBlack = Color(0xFF06070B)
val CardDark = Color(0xFF10131C)
val CardBorder = Color(0xFF1F2638)
val NeonBlue = Color(0xFF00E5FF)
val NeonPurple = Color(0xFF8B5CF6)
val TextPrimary = Color(0xFFF3F6FC)
val TextMuted = Color(0xFF94A3B8)
val SuccessGreen = Color(0xFF22C55E)
val DangerRed = Color(0xFFEF4444)

private val FatihzDarkScheme = darkColorScheme(
    primary = NeonBlue,
    onPrimary = Color.Black,
    secondary = NeonPurple,
    onSecondary = Color.White,
    background = BgBlack,
    onBackground = TextPrimary,
    surface = CardDark,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF161B29),
    error = DangerRed
)

@Composable
fun FatihzWorkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FatihzDarkScheme,
        content = content
    )
}
