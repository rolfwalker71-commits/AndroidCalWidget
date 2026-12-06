package ch.rolfwalker.calwidget.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val light = lightColorScheme(
    primary = Color(0xFF2F5BEA), onPrimary = Color.White, primaryContainer = Color(0xFFDDE4FF), onPrimaryContainer = Color(0xFF001A62),
    background = Color(0xFFFAF9FD), surface = Color(0xFFFAF9FD),
)
private val dark = darkColorScheme(
    primary = Color(0xFFB4C4FF), onPrimary = Color(0xFF002A78), primaryContainer = Color(0xFF1B3FB5), onPrimaryContainer = Color(0xFFDDE4FF),
    background = Color(0xFF121318), surface = Color(0xFF121318),
)

@Composable
fun CalTheme(content: @Composable () -> Unit) {
    val darkTheme = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= 31 -> if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        darkTheme -> dark
        else -> light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
