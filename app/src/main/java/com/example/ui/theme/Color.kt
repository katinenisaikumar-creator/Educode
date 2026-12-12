package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val BrandBlue = Color(0xFF2563EB)
val BrandBlueDark = Color(0xFF1D4ED8)
val BrandIndigo = Color(0xFF4F46E5)
val BrandBlueSoft = Color(0xFFEFF6FF)
val BrandBlueContainer = Color(0xFFDBEAFE)
val BrandBlueBorder = Color(0xFFBFDBFE)

val OuterBackground = Color(0xFFF1F5F9)
val CardSurface = Color(0xFFFFFFFF)
val InputFill = Color(0xFFF8FAFC)
val InputBorder = Color(0xFFE2E8F0)

val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF64748B)
val TextMuted = Color(0xFF94A3B8)

val SuccessGreen = Color(0xFF16A34A)
val SuccessBg = Color(0xFFDCFCE7)
val SuccessBorder = Color(0xFFBBF7D0)

val ErrorRed = Color(0xFFDC2626)
val ErrorBg = Color(0xFFFEF2F2)
val ErrorBorder = Color(0xFFFECACA)

val WarningAmber = Color(0xFFD97706)
val WarningBg = Color(0xFFFEF3C7)
val WarningBorder = Color(0xFFFDE68A)

val DarkBackground = Color(0xFF0F172A)
val DarkSurface = Color(0xFF1E293B)
val DarkSurfaceVariant = Color(0xFF334155)

data class ClassroomThemeColor(
    val name: String,
    val primaryHex: Long,
    val darkHex: Long
)

object ClassroomPalette {
    val colors = listOf(
        ClassroomThemeColor("Classic Blue", 0xFF1967D2L, 0xFF124B9CL),
        ClassroomThemeColor("Emerald Teal", 0xFF007B83L, 0xFF00555CL),
        ClassroomThemeColor("Forest Green", 0xFF1E8E3EL, 0xFF13682CL),
        ClassroomThemeColor("Royal Purple", 0xFF7B1FA2L, 0xFF561374L),
        ClassroomThemeColor("Coral Orange", 0xFFE65100L, 0xFFB03A00L),
        ClassroomThemeColor("Indigo Slate", 0xFF3949ABL, 0xFF26327BL),
        ClassroomThemeColor("Crimson Rose", 0xFFC2185BL, 0xFF8E1042L)
    )

    fun darkVariant(primaryHex: Long): Long {
        return colors.firstOrNull { it.primaryHex == primaryHex }?.darkHex ?: primaryHex
    }

    fun pickNextUnused(existingHexes: List<Long>): Long {
        val used = existingHexes.toSet()
        return colors.firstOrNull { it.primaryHex !in used }?.primaryHex
            ?: colors[existingHexes.size % colors.size].primaryHex
    }
}
