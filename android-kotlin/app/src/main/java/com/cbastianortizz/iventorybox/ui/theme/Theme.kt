package com.cbastianortizz.iventorybox.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Teal600 = Color(0xFF0D9488)
val Teal700 = Color(0xFF0F766E)
val Teal50 = Color(0xFFF0FDFA)
val Teal100 = Color(0xFFCCFBF1)
val Teal200 = Color(0xFF99F6E4)

val Sky600 = Color(0xFF0284C7)
val Sky50 = Color(0xFFF0F9FF)
val Sky200 = Color(0xFFBAE6FD)

val Slate50 = Color(0xFFF8FAFC)
val Slate100 = Color(0xFFF1F5F9)
val Slate200 = Color(0xFFE2E8F0)
val Slate400 = Color(0xFF94A3B8)
val Slate500 = Color(0xFF64748B)
val Slate700 = Color(0xFF334155)
val Slate900 = Color(0xFF0F172A)

val Amber50 = Color(0xFFFFFBEB)
val Amber200 = Color(0xFFFDE68A)
val Amber600 = Color(0xFFD97706)
val Amber800 = Color(0xFF92400E)

val Red50 = Color(0xFFFEF2F2)
val Red200 = Color(0xFFFECACA)
val Red600 = Color(0xFFDC2626)

private val LightColors = lightColorScheme(
    primary = Teal600,
    onPrimary = Color.White,
    primaryContainer = Teal50,
    onPrimaryContainer = Teal700,
    secondary = Sky600,
    onSecondary = Color.White,
    secondaryContainer = Sky50,
    onSecondaryContainer = Sky600,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate500,
    outline = Slate200,
    error = Red600,
    onError = Color.White
)

@Composable
fun IventoryBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
