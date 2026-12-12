package dz.kreno.scanner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Neutral slate ramp, high-contrast light surface system
val KrenoBg = Color(0xFFF1F5F9)
val KrenoSurface = Color(0xFFFFFFFF)
val KrenoRaised = Color(0xFFF8FAFC)
val KrenoHairline = Color(0xFFE2E8F0)
val KrenoSlate = Color(0xFF0F172A)
val KrenoSlateMid = Color(0xFF334155)
val KrenoMuted = Color(0xFF475569)
val KrenoOnDarkMuted = Color(0xFFCBD5E1)

// High-Contrast Light Sidebar tokens (guaranteed >= 7:1 text contrast)
val KrenoSidebarBg = Color(0xFFFFFFFF)
val KrenoSidebarSurface = Color(0xFFF8FAFC)
val KrenoSidebarBorder = Color(0xFFE2E8F0)
val KrenoSidebarText = Color(0xFF0F172A)
val KrenoSidebarMuted = Color(0xFF475569)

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

// Never hardcode `color` in Typography styles so LocalContentColor always applies cleanly
private val KrenoTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal),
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
