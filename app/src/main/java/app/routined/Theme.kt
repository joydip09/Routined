package app.routined

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.lerp

data class AppearanceSettings(val mode: String = "System", val accent: String = "System")

internal fun palette(context: Context, settings: AppearanceSettings, night: Boolean =
    context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES): ColorScheme {
    val dark = when (settings.mode) { "Light" -> false; "Dark" -> true; else -> night }
    if (settings.accent == "System" && Build.VERSION.SDK_INT >= 31)
        return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    val (ink, tint) = when (settings.accent) {
        "Violet" -> Color(0xFF593DB1) to Color(0xFFCBB9FF)
        "Forest" -> Color(0xFF126144) to Color(0xFF84E4B5)
        "Coral" -> Color(0xFFA0392F) to Color(0xFFFFB4A4)
        else -> Color(0xFF07566E) to Color(0xFF78E2E0)
    }
    val p = if (dark) tint else ink
    val fg = if (dark) Color(0xFFF2F5FA) else Color(0xFF141C28)
    val bg = if (dark) Color(0xFF0F1218) else Color(0xFFF4F6FA)
    val card = if (dark) Color(0xFF1B2029) else Color.White
    val soft = lerp(bg, p, if (dark) .18f else .11f)
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary=p, onPrimary=if(dark) Color(0xFF101A21) else Color.White,
        primaryContainer=soft, onPrimaryContainer=fg, secondary=p, onSecondary=bg,
        secondaryContainer=soft, onSecondaryContainer=p, background=bg, onBackground=fg,
        surface=bg, onSurface=fg, surfaceContainer=card, surfaceContainerLow=card,
        surfaceContainerHigh=lerp(card,p,.05f), surfaceContainerHighest=lerp(card,p,.1f),
        onSurfaceVariant=lerp(fg,bg,.27f), surfaceVariant=soft, outline=lerp(fg,bg,.48f),
        outlineVariant=lerp(fg,bg,.85f), surfaceTint=p)
}

@Composable
fun RoutinedTheme(settings: AppearanceSettings, content: @Composable (Boolean) -> Unit) {
    val night = isSystemInDarkTheme()
    val dark = when(settings.mode) { "Light" -> false; "Dark" -> true; else -> night }
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val colors = androidx.compose.runtime.remember(settings, config, night) { palette(context, settings, night) }
    MaterialTheme(colorScheme=colors) { content(dark) }
}
