package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Brand — High-contrast Swiss-medical Teal-Cobalt
val MedTealPrimary = Color(0xFF0B5E7A)
val MedTealPrimaryDark = Color(0xFF56C2E3)
val MedTealOnPrimary = Color(0xFFFFFFFF)
val MedTealOnPrimaryDark = Color(0xFF002633)
val MedTealContainer = Color(0xFFD8F0F7)
val MedTealContainerDark = Color(0xFF0F3847)

val MedSlateSecondary = Color(0xFF475569)
val MedSlateSecondaryDark = Color(0xFF94A3B8)
val MedSlateContainer = Color(0xFFE2E8F0)
val MedSlateContainerDark = Color(0xFF1E293B)

val MedIndigoTertiary = Color(0xFF2563EB)
val MedIndigoTertiaryDark = Color(0xFF93C5FD)

// Surfaces — Crisp Light (default) & Deep Slate Night Shift (dark)
val LightBackground = Color(0xFFF4F7FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEAF0F6)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F0)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)

val DarkBackground = Color(0xFF0A101C)
val DarkSurface = Color(0xFF121B2B)
val DarkSurfaceVariant = Color(0xFF1A263A)
val DarkOutline = Color(0xFF334155)
val DarkOutlineVariant = Color(0xFF1E293B)
val DarkOnSurface = Color(0xFFE2E8F0)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)

// Semantic Clinical Acuity Tokens
@Immutable
data class ClinicalPalette(
    val critical: Color,
    val criticalContainer: Color,
    val onCriticalContainer: Color,
    val urgent: Color,
    val urgentContainer: Color,
    val onUrgentContainer: Color,
    val stable: Color,
    val stableContainer: Color,
    val onStableContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val doctorAccent: Color,
    val nurseAccent: Color,
    val pharmacistAccent: Color,
    val paramedicAccent: Color,
    val isDark: Boolean
)

val LightClinicalPalette = ClinicalPalette(
    critical = Color(0xFFC62828),
    criticalContainer = Color(0xFFFDECEC),
    onCriticalContainer = Color(0xFF7F1D1D),
    urgent = Color(0xFFB45309),
    urgentContainer = Color(0xFFFEF3C7),
    onUrgentContainer = Color(0xFF78350F),
    stable = Color(0xFF157347),
    stableContainer = Color(0xFFE6F5EE),
    onStableContainer = Color(0xFF0D4D2E),
    info = Color(0xFF1D4ED8),
    infoContainer = Color(0xFFE8F0FE),
    onInfoContainer = Color(0xFF1E3A8A),
    cardBorder = Color(0xFFD8E2EC),
    subtleSurface = Color(0xFFF8FAFC),
    doctorAccent = Color(0xFF0B5E7A),
    nurseAccent = Color(0xFF0F766E),
    pharmacistAccent = Color(0xFF6D28D9),
    paramedicAccent = Color(0xFFB45309),
    isDark = false
)

val DarkClinicalPalette = ClinicalPalette(
    critical = Color(0xFFF87171),
    criticalContainer = Color(0xFF45161A),
    onCriticalContainer = Color(0xFFFECACA),
    urgent = Color(0xFFFBBF24),
    urgentContainer = Color(0xFF3E280A),
    onUrgentContainer = Color(0xFFFDE68A),
    stable = Color(0xFF34D399),
    stableContainer = Color(0xFF0F3526),
    onStableContainer = Color(0xFFA7F3D0),
    info = Color(0xFF60A5FA),
    infoContainer = Color(0xFF162A4C),
    onInfoContainer = Color(0xFFBFDBFE),
    cardBorder = Color(0xFF263449),
    subtleSurface = Color(0xFF0F1726),
    doctorAccent = Color(0xFF56C2E3),
    nurseAccent = Color(0xFF2DD4BF),
    pharmacistAccent = Color(0xFFA78BFA),
    paramedicAccent = Color(0xFFFBBF24),
    isDark = true
)

val LocalClinicalPalette = staticCompositionLocalOf { LightClinicalPalette }
