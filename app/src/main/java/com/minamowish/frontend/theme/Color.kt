package com.minamowish.frontend.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// minamo ブランドカラー（Webモックの優しいミント×オフホワイト＋水辺ブルー）
val MintPrimary = Color(0xFF3A8A57)
val MintBright = Color(0xFF5FB37A)
val MintSoftContainer = Color(0xFFE5F4E8)
val MintBorder = Color(0xFFC8E4CF)

val PaperBackground = Color(0xFFF7FCFA)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceSoft = Color(0xFFEDF6F0)

val DeepInk = Color(0xFF263B36)
val MutedInk = Color(0xFF587266)
val SubtleOutline = Color(0xFFD5E5DC)

val WaterSecondary = Color(0xFF367788)
val WaterContainer = Color(0xFFE3F2F6)

val WarmAmber = Color(0xFF936F1E)
val WarmAmberContainer = Color(0xFFFFF6DC)

val BoughtBlue = Color(0xFF3F6EA1)
val BoughtBlueContainer = Color(0xFFECF4FD)

val DiscardRed = Color(0xFFC24C43)
val DiscardRedContainer = Color(0xFFFFF0EE)

// Dark Theme Colors
val DarkPrimary = Color(0xFF81CFA0)
val DarkOnPrimary = Color(0xFF0A3921)
val DarkPrimaryContainer = Color(0xFF1F5135)
val DarkBackground = Color(0xFF0F1815)
val DarkSurface = Color(0xFF15221D)
val DarkSurfaceVariant = Color(0xFF1E3029)
val DarkOnBackground = Color(0xFFE0EDE6)
val DarkOnSurfaceVariant = Color(0xFFA8C0B4)
val DarkOutline = Color(0xFF354D42)
val DarkBoughtBlue = Color(0xFF9CC3F0)
val DarkBoughtBlueContainer = Color(0xFF1D3A5A)

private val ColorScheme.isDark: Boolean get() = background.luminance() < 0.5f

/** 「買った！」の色。ライト／ダークのどちらでも読めるように切り替える */
val ColorScheme.bought: Color get() = if (isDark) DarkBoughtBlue else BoughtBlue
val ColorScheme.boughtContainer: Color get() = if (isDark) DarkBoughtBlueContainer else BoughtBlueContainer
