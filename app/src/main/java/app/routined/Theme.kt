package app.routined

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Persisted names are also used by future widget rendering. */
data class AppearanceSettings(val mode: String = "System", val accent: String = "Ocean")

@Composable
fun RoutinedTheme(settings: AppearanceSettings, content: @Composable (Boolean) -> Unit) {
    val dark = when (settings.mode) { "Light" -> false; "Dark" -> true; else -> isSystemInDarkTheme() }
    val palette = when (settings.accent) {
        "Violet" -> listOf(Color(0xFF6750A4), Color(0xFFEADDFF), Color(0xFFD0BCFF), Color(0xFF4F378B))
        "Forest" -> listOf(Color(0xFF246B52), Color(0xFFBAEED4), Color(0xFF8CD4B4), Color(0xFF00513A))
        "Coral" -> listOf(Color(0xFF984A45), Color(0xFFFFDAD5), Color(0xFFFFB4A8), Color(0xFF78332F))
        else -> listOf(Color(0xFF155E75), Color(0xFFB5EAFB), Color(0xFF80D4EE), Color(0xFF004D61))
    }
    val scheme = if (dark) darkColorScheme(primary = palette[2], onPrimary = Color(0xFF122023),
        primaryContainer = palette[3], onPrimaryContainer = palette[1], secondary = palette[2],
        secondaryContainer = palette[3], onSecondaryContainer = palette[1],
        background = Color(0xFF111416), surface = Color(0xFF111416), surfaceContainer = Color(0xFF1D2224))
    else lightColorScheme(primary = palette[0], onPrimary = Color.White, primaryContainer = palette[1],
        onPrimaryContainer = Color(0xFF002D38), secondary = palette[0], secondaryContainer = palette[1],
        onSecondaryContainer = Color(0xFF002D38), background = Color(0xFFF8FAFB),
        surface = Color(0xFFF8FAFB), surfaceContainer = Color(0xFFEEF2F4))
    MaterialTheme(colorScheme = scheme) { content(dark) }
}
