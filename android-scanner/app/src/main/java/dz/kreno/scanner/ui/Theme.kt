package dz.kreno.scanner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Neutral slate ramp, aligned with the Kreno web design system
val KrenoBg = Color(0xFFF8FAFC)
val KrenoSurface = Color(0xFFFFFFFF)
val KrenoRaised = Color(0xFFF1F5F9)
val KrenoHairline = Color(0xFFE2E8F0)
val KrenoSlate = Color(0xFF0F172A)
val KrenoSlateMid = Color(0xFF334155)
val KrenoMuted = Color(0xFF64748B)
val KrenoOnDarkMuted = Color(0xFFCBD5E1)

// Executive Deep Navy Sidebar tokens (matching web sidebar)
val KrenoSidebarBg = Color(0xFF0F172A)
val KrenoSidebarSurface = Color(0xFF1E293B)
val KrenoSidebarBorder = Color(0xFF1E293B)
val KrenoSidebarMuted = Color(0xFF94A3B8)

// Primary interactive accent: Cobalt Royal
val KrenoAccent = Color(0xFF2563EB)
val KrenoAccentHover = Color(0xFF1D4ED8)
val KrenoAccentSoft = Color(0xFFEFF6FF)
val KrenoOnAccentSoft = Color(0xFF1E40AF)

// Semantic colors & soft surfaces
val KrenoPositive = Color(0xFF059669)
val KrenoPositiveSoft = Color(0xFFECFDF5)
val KrenoAmber = Color(0xFFD97706)
val KrenoAmberSoft = Color(0xFFFFFBEB)
val KrenoRose = Color(0xFFDC2626)
val KrenoRoseSoft = Color(0xFFFEF2F2)

private val LightColors = lightColorScheme(
    primary = KrenoAccent,
    onPrimary = Color.White,
    primaryContainer = KrenoAccentSoft,
    onPrimaryContainer = KrenoOnAccentSoft,
    secondary = KrenoSlateMid,
    onSecondary = Color.White,
    background = KrenoBg,
    onBackground = KrenoSlate,
    surface = KrenoSurface,
    onSurface = KrenoSlate,
    surfaceVariant = KrenoRaised,
    onSurfaceVariant = KrenoMuted,
    outline = KrenoHairline,
    error = KrenoRose,
)

private val KrenoTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, color = KrenoSlate),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = KrenoSlate),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = KrenoSlate),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal, color = KrenoSlate),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, color = KrenoSlate),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, color = KrenoMuted),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun KrenoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = KrenoTypography,
        content = content,
    )
}