package com.minamowish.frontend.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// minamo ブランドカラー（モック v2：--bg #f2f7f1 / --brand #5fb37a / --brand-deep #3a8a57 / --brand-ink #2e6e46 / --band #e2f2e3）
val MintPrimary = Color(0xFF3A8A57)
val MintBright = Color(0xFF5FB37A)
val MintInk = Color(0xFF2E6E46)
val MintSoftContainer = Color(0xFFE5F4E8)
val MintBorder = Color(0xFF9FD1AC)
val BandGreen = Color(0xFFE2F2E3)
val DiagnosisGlowLight = Color(0xFFDFF0DF)
val CatPortraitBgLight = Color(0xFFDEF8F5)

val PaperBackground = Color(0xFFF2F7F1)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceSoft = Color(0xFFF7FAF6)
val ProgressTrackLight = Color(0xFFEDF4EF)

val DeepInk = Color(0xFF22302A)
val MutedInk = Color(0xFF56665D)
val SubtleInk = Color(0xFF8F9D95)
val SubtleOutline = Color(0xFFDDE8DC)
val CardBorderLight = Color(0xFFE3EBE2)

val WaterSecondary = Color(0xFF367788)
val WaterContainer = Color(0xFFEAF4F6)

val WarmAmber = Color(0xFF9A7428)
val WarmAmberContainer = Color(0xFFFFF8E8)
val MustardAccent = Color(0xFFF0C55E)

val BoughtBlue = Color(0xFF3F6EA1)
val BoughtBlueContainer = Color(0xFFECF4FD)

val DiscardRed = Color(0xFFC24C43)
val DiscardRedContainer = Color(0xFFFFF0EE)

// Dark Theme Colors
val DarkPrimary = Color(0xFF81CFA0)
val DarkOnPrimary = Color(0xFF0A3921)
val DarkPrimaryContainer = Color(0xFF1F5135)
val DarkBrandInk = Color(0xFFA7E3BE)
val DarkDiagnosisGlow = Color(0xFF1B3A2C)
val DarkCatPortraitBg = Color(0xFF183B37)
val DarkBackground = Color(0xFF0F1815)
val DarkSurface = Color(0xFF15221D)
val DarkSurfaceVariant = Color(0xFF1E3029)
val DarkOnBackground = Color(0xFFE0EDE6)
val DarkOnSurfaceVariant = Color(0xFFA8C0B4)
val DarkOutline = Color(0xFF354D42)
val DarkSelectedBorder = Color(0xFF5CA87B)
val DarkBoughtBlue = Color(0xFF9CC3F0)
val DarkBoughtBlueContainer = Color(0xFF1D3A5A)

private val ColorScheme.isDark: Boolean get() = background.luminance() < 0.5f

/** 「買った！」の色。ライト／ダークのどちらでも読めるように切り替える */
val ColorScheme.bought: Color get() = if (isDark) DarkBoughtBlue else BoughtBlue
val ColorScheme.boughtContainer: Color get() = if (isDark) DarkBoughtBlueContainer else BoughtBlueContainer

/** 診断画面の背景ラジアルグラデーション色 */
val ColorScheme.diagnosisGlow: Color get() = if (isDark) DarkDiagnosisGlow else DiagnosisGlowLight

/** 黒猫丸アイコンの背景色（モック v2：#def8f5） */
val ColorScheme.catPortraitContainer: Color get() = if (isDark) DarkCatPortraitBg else CatPortraitBgLight

/** 診断カード・強調ボタンのインク色（モック v2：--brand-ink） */
val ColorScheme.brandInk: Color get() = if (isDark) DarkBrandInk else MintInk

/** 選択された回答ボタンの枠線色（モック v2：#9fd1ac） */
val ColorScheme.selectedOptionBorder: Color get() = if (isDark) DarkSelectedBorder else MintBorder

/** カード外周の淡い枠線色（モック v2：#e3ebe2） */
val ColorScheme.cardBorder: Color get() = if (isDark) DarkOutline else CardBorderLight

/** 進捗バー背景色（モック v2：#edf4ef） */
val ColorScheme.progressTrack: Color get() = if (isDark) DarkSurfaceVariant else ProgressTrackLight
