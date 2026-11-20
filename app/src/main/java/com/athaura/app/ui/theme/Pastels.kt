package com.athaura.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Pastel surfaces plus ink colours that adapt to the theme. The brand pastels are
 * cream-friendly by design, so dark mode needs darker fills and lighter ink instead
 * of the light-theme constants.
 */
@Immutable
data class AthauraPastels(
    val roseFaint: Color,
    val roseLight: Color,
    val lavenderLight: Color,
    val surfaceLavender: Color,
    val surfacePink: Color,
    val butter: Color,
    val sageSoft: Color,
    val cardBorder: Color,
    val hairline: Color,
    val roseSolid: Color,
    val onRoseSolid: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSoft: Color,
    val lavenderInk: Color,
    val roseInk: Color,
    val sageInk: Color,
    val amberSoft: Color,
    val amberInk: Color,
    /** Edge colour for inputs: solid, >= 3:1 against the background. */
    val fieldBorder: Color
)

val LightPastels = AthauraPastels(
    roseFaint = RoseFaint,
    roseLight = RoseLight,
    lavenderLight = LavenderLight,
    surfaceLavender = SurfaceLavender,
    surfacePink = SurfacePink,
    butter = Butter,
    sageSoft = Color(0xFFE8EFE6),
    cardBorder = CardBorder,
    hairline = Hairline,
    roseSolid = RoseInk,
    onRoseSolid = Color.White,
    ink = Plum,
    inkMuted = PlumMuted,
    inkSoft = PlumSoft,
    lavenderInk = LavenderInk,
    roseInk = RoseInk,
    sageInk = SageInk,
    amberSoft = Color(0xFFFBEFD9),
    amberInk = Color(0xFF8A5A15),
    fieldBorder = Color(0xFF93838B)
)

val DarkPastels = AthauraPastels(
    roseFaint = Color(0xFF3B2A2F),
    roseLight = Color(0xFF57333B),
    lavenderLight = Color(0xFF3A3050),
    surfaceLavender = Color(0xFF302939),
    surfacePink = Color(0xFF382A2D),
    butter = Color(0xFF3A3324),
    sageSoft = Color(0xFF25301F),
    cardBorder = Color(0xFF463A40),
    hairline = Color(0xFF3A2F34),
    roseSolid = RoseInk,
    onRoseSolid = Color.White,
    ink = Color(0xFFF3EAE9),
    inkMuted = Color(0xFFC5B6BC),
    inkSoft = Color(0xFFA7979E),
    lavenderInk = Color(0xFFD6C6F0),
    roseInk = Color(0xFFF0A9B7),
    sageInk = Color(0xFFBFD8C3),
    amberSoft = Color(0xFF3A3020),
    amberInk = Color(0xFFEBC98A),
    fieldBorder = Color(0xFF8A7A82)
)

val LocalPastels = staticCompositionLocalOf { LightPastels }

/** Theme-aware pastel + ink tokens. */
object Palette {
    @Composable
    fun roseFaint(): Color = LocalPastels.current.roseFaint

    @Composable
    fun roseLight(): Color = LocalPastels.current.roseLight

    @Composable
    fun lavenderLight(): Color = LocalPastels.current.lavenderLight

    @Composable
    fun surfaceLavender(): Color = LocalPastels.current.surfaceLavender

    @Composable
    fun surfacePink(): Color = LocalPastels.current.surfacePink

    @Composable
    fun butter(): Color = LocalPastels.current.butter

    @Composable
    fun sageSoft(): Color = LocalPastels.current.sageSoft

    @Composable
    fun cardBorder(): Color = LocalPastels.current.cardBorder

    @Composable
    fun hairline(): Color = LocalPastels.current.hairline

    @Composable
    fun roseSolid(): Color = LocalPastels.current.roseSolid

    @Composable
    fun onRoseSolid(): Color = LocalPastels.current.onRoseSolid

    @Composable
    fun ink(): Color = LocalPastels.current.ink

    @Composable
    fun inkMuted(): Color = LocalPastels.current.inkMuted

    @Composable
    fun inkSoft(): Color = LocalPastels.current.inkSoft

    @Composable
    fun lavenderInk(): Color = LocalPastels.current.lavenderInk

    @Composable
    fun roseInk(): Color = LocalPastels.current.roseInk

    @Composable
    fun sageInk(): Color = LocalPastels.current.sageInk

    @Composable
    fun amberSoft(): Color = LocalPastels.current.amberSoft

    @Composable
    fun amberInk(): Color = LocalPastels.current.amberInk

    @Composable
    fun fieldBorder(): Color = LocalPastels.current.fieldBorder

    fun isDark(): Boolean = ThemeController.darkOverride ?: false
}
