package com.eigenbytes.contextwindow.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Ink {
    val base = Color(0xFF0F1115)
    val surface = Color(0xFF151920)
    val raised = Color(0xFF1A1E26)
    val line = Color(0xFF262B33)
    val lineStrong = Color(0xFF3A3F47)
    val text = Color(0xFFECE8E1)
    val soft = Color(0xFFD6D1C9)
    val muted = Color(0xFFABA59C)
    val amber = Color(0xFFE3A548)
    val amberDim = Color(0x2EE3A548)
    val info = Color(0xFFA8BED5)
    val success = Color(0xFF98C7A5)
    val danger = Color(0xFFF39B91)
    val violet = Color(0xFFC8A9D6)
}

val Mono = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 13.sp,
    letterSpacing = 0.4.sp,
)

private val scheme = darkColorScheme(
    primary = Ink.amber,
    onPrimary = Color(0xFF15120C),
    secondary = Ink.info,
    background = Ink.base,
    onBackground = Ink.text,
    surface = Ink.surface,
    onSurface = Ink.text,
    surfaceVariant = Ink.raised,
    onSurfaceVariant = Ink.muted,
    outline = Ink.line,
    error = Ink.danger,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(
            headlineLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                letterSpacing = (-0.8).sp,
            ),
            headlineSmall = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 27.sp,
                letterSpacing = (-0.4).sp,
            ),
            titleMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 21.sp,
            ),
            bodyMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
            ),
            labelSmall = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 1.4.sp,
            ),
        ),
        content = content,
    )
}
