package com.minamowish.frontend.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.minamowish.R

val ZenMaruGothic = FontFamily(
  Font(R.font.zen_maru_gothic, FontWeight.Normal),
  Font(R.font.zen_maru_gothic, FontWeight.Medium),
  Font(R.font.zen_maru_gothic, FontWeight.Bold),
)

val OverpassFont = FontFamily(
  Font(R.font.overpass, FontWeight.SemiBold),
  Font(R.font.overpass, FontWeight.Bold),
)

val MinamoTypography = Typography(
  displaySmall = TextStyle(
    fontFamily = ZenMaruGothic,
    fontWeight = FontWeight.Bold,
    fontSize = 26.sp,
    lineHeight = 36.sp,
    letterSpacing = 0.2.sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = ZenMaruGothic,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 32.sp,
    letterSpacing = 0.3.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = ZenMaruGothic,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 26.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = ZenMaruGothic,
    fontWeight = FontWeight.Bold,
    fontSize = 15.sp,
    lineHeight = 22.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = ZenMaruGothic,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 23.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = ZenMaruGothic,
    fontWeight = FontWeight.Normal,
    fontSize = 13.5.sp,
    lineHeight = 20.sp,
  ),
  bodySmall = TextStyle(
    fontFamily = ZenMaruGothic,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 17.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = ZenMaruGothic,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = OverpassFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 1.2.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = ZenMaruGothic,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 15.sp,
  ),
)
