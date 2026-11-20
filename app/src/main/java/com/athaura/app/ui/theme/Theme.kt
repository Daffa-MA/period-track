package com.athaura.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

object Elevation {
    val card = 0.dp
    val cardElevated = 7.dp
    val button = 8.dp
}

val AthauraShapes = Shapes(
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg)
)

private val LightColorScheme = lightColorScheme(
    primary = Rose,
    onPrimary = Color.White,
    primaryContainer = SurfaceLavender,
    onPrimaryContainer = LavenderInk,
    secondary = Sage,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EFE6),
    onSecondaryContainer = SageInk,
    tertiary = Lavender,
    onTertiary = Plum,
    tertiaryContainer = LavenderLight,
    onTertiaryContainer = LavenderInk,
    error = Error,
    onError = Color.White,
    errorContainer = Color(0xFFF8E3E0),
    onErrorContainer = Error,
    background = CreamBg,
    onBackground = Plum,
    surface = SurfaceCream,
    onSurface = Plum,
    surfaceVariant = Color(0xFFF3ECE6),
    onSurfaceVariant = PlumMuted,
    outline = CardBorder,
    outlineVariant = Hairline,
    surfaceTint = Rose
)

private val DarkColorScheme = darkColorScheme(
    primary = Rose,
    onPrimary = Color(0xFF2A1A20),
    primaryContainer = Color(0xFF4A2E38),
    onPrimaryContainer = RoseLight,
    secondary = Sage,
    onSecondary = Color(0xFF1B241C),
    secondaryContainer = Color(0xFF35443A),
    onSecondaryContainer = Color(0xFFD6E4D8),
    tertiary = Lavender,
    onTertiary = Color(0xFF241C33),
    tertiaryContainer = Color(0xFF3B3053),
    onTertiaryContainer = LavenderLight,
    error = Color(0xFFF0A7A2),
    onError = Color(0xFF3B1512),
    errorContainer = Color(0xFF55201C),
    onErrorContainer = Color(0xFFF8D6D2),
    background = Color(0xFF1D171B),
    onBackground = Color(0xFFF3EAE9),
    surface = Color(0xFF272024),
    onSurface = Color(0xFFF3EAE9),
    surfaceVariant = Color(0xFF352C31),
    onSurfaceVariant = Color(0xFFC5B6BC),
    outline = Color(0xFF4A3D43),
    outlineVariant = Color(0xFF3A2F34),
    surfaceTint = Rose
)

@Composable
fun AthauraTheme(
    darkTheme: Boolean = ThemeController.darkOverride ?: isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalContext.current
    if (view is Activity) {
        val window = view.window
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
        }
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalPastels provides if (darkTheme) DarkPastels else LightPastels
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AthauraTypography,
            shapes = AthauraShapes,
            content = content
        )
    }
}
