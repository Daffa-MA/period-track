package com.athaura.app.ui.theme

import androidx.compose.ui.graphics.Color

// LunaFlow palette — warm cream, plum ink, muted rose, soft lavender
val CreamBg = Color(0xFFFCF9F3)
val CreamDeep = Color(0xFFF5EEE5)
val SurfaceCream = Color(0xFFFFFDF9)
val SurfacePink = Color(0xFFFFF2F3)
val SurfaceLavender = Color(0xFFF3EFFA)

val Plum = Color(0xFF493742)
val PlumMuted = Color(0xFF665761)   // 6.4:1 on cream, 5.7:1 on rose cards
val PlumSoft = Color(0xFF7F7078)    // placeholders still read: 4.4:1 on cream

val Rose = Color(0xFFDD778A)        // brand fill
val RoseInk = Color(0xFF9A3D54)     // text/icon on light (6.3:1 on cream, 5.6:1 on rose cards)
val RoseLight = Color(0xFFF5C9D1)
val RoseFaint = Color(0xFFFBE7EA)

val Lavender = Color(0xFFB7A1DD)
val LavenderInk = Color(0xFF6B5396)  // text on lavender-light (4.7:1)
val LavenderLight = Color(0xFFE4DAF3)

val Sage = Color(0xFF9BB8A0)
val SageInk = Color(0xFF4E6B53)

val CardBorder = Color(0xFFEEE5E3)
val Hairline = Color(0xFFE7DCD9)

val Error = Color(0xFFAE3F3F)
val Success = Color(0xFF4E7A57)

// Backwards-compatible aliases used across feature screens
val Primary = Rose
val PrimaryDark = RoseInk
val Background = CreamBg
val Surface = SurfaceCream
val TextPrimary = Plum
val TextSecondary = PlumMuted
val Border = CardBorder
val Mint = Sage
val Butter = Color(0xFFF6E2B8)
