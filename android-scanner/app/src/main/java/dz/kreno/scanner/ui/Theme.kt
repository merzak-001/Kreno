package dz.kreno.scanner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val KrenoEmerald = Color(0xFF059669)
val KrenoEmeraldLight = Color(0xFFD1FAE5)
val KrenoSlate = Color(0xFF0F172A)
val KrenoMuted = Color(0xFF64748B)
val KrenoBg = Color(0xFFF8FAFC)
val KrenoSurface = Color(0xFFFFFFFF)
val KrenoIndigo = Color(0xFF4F46E5)
val KrenoAmber = Color(0xFFD97706)
val KrenoRose = Color(0xFFE11D48)

private val LightColors = lightColorScheme(
    primary = KrenoEmerald,
    onPrimary = Color.White,
    primaryContainer = KrenoEmeraldLight,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = KrenoIndigo,
    onSecondary = Color.White,
    background = KrenoBg,
    onBackground = KrenoSlate,
    surface = KrenoSurface,
    onSurface = KrenoSlate,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = KrenoMuted,
)

@Composable
fun KrenoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content,
    )
}
