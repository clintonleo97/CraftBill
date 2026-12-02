package com.craftbill.invoice.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val IndigoPrimary = Color(0xFF0F172A)
val IndigoDark = Color(0xFF1E293B)
val NavyDeep = Color(0xFF0F172A)
val IndigoContainer = Color(0xFFE2E8F0)
val SlateDark = Color(0xFF0F172A)
val SlateMuted = Color(0xFF64748B)
val SurfaceLight = Color(0xFFF8FAFC)
val CardWhite = Color(0xFFFFFFFF)
val AmberPending = Color(0xFFB45309)
val AmberBg = Color(0xFFFEF3C7)
val EmeraldPaid = Color(0xFF047857)
val EmeraldBg = Color(0xFFD1FAE5)
val RoseOverdue = Color(0xFFB91C1C)
val RoseBg = Color(0xFFFEE2E2)

private val LightColors = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = SlateDark,
    secondary = Color(0xFF334155),
    onSecondary = Color.White,
    background = SurfaceLight,
    onBackground = SlateDark,
    surface = CardWhite,
    onSurface = SlateDark,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = SlateMuted,
    outlineVariant = Color(0xFFE2E8F0)
)

@Composable
fun CraftBillTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
