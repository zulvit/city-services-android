package ru.course.cityservices.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Brand = Color(0xFF2354DA)
val Ink = Color(0xFF152643)
val Mist = Color(0xFFE6EEFF)

private val LightColors = lightColorScheme(
    primary = Brand, onPrimary = Color.White, secondary = Color(0xFF126956),
    background = Color(0xFFF4F6FC), surface = Color.White,
    onSurface = Ink, onBackground = Ink, onSurfaceVariant = Color(0xFF556581),
    surfaceVariant = Color(0xFFEEF2FA), outline = Color(0xFF8191AD),
    outlineVariant = Color(0xFFDFE5F0), primaryContainer = Mist, onPrimaryContainer = Brand,
    error = Color(0xFFAD2C32),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA8C6FF), onPrimary = Color(0xFF0A265B), secondary = Color(0xFF7BE1C6),
    background = Color(0xFF101826), surface = Color(0xFF1B273B),
    onSurface = Color(0xFFF1F5FF), onBackground = Color(0xFFF1F5FF),
    onSurfaceVariant = Color(0xFFBCCAE2), surfaceVariant = Color(0xFF293752),
    outline = Color(0xFF93A3C1), outlineVariant = Color(0xFF354460),
    primaryContainer = Color(0xFF253F74), onPrimaryContainer = Color(0xFFBCD2FF)
)

@Composable
fun CityServicesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
