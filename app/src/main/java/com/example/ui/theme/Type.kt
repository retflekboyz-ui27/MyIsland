package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.IslandFontFamily
import com.example.core.model.IslandFontWeight

val PlusJakartaSansFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val InterFontFamily = FontFamily(
  Font(R.font.inter, FontWeight.Normal),
  Font(R.font.inter, FontWeight.Medium),
  Font(R.font.inter, FontWeight.SemiBold),
  Font(R.font.inter, FontWeight.Bold),
  Font(R.font.inter, FontWeight.Black),
)

val JetBrainsMonoFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
)

fun resolveIslandFontFamily(family: IslandFontFamily): FontFamily =
  when (family) {
    // FontFamily.SansSerif maps to Android's native multi-weight sans-serif family,
    // giving distinct Medium (500), Bold (700), and Black (900) glyphs with SF-style tracking.
    IslandFontFamily.SF_PRO_STYLE -> FontFamily.SansSerif
    IslandFontFamily.INTER -> InterFontFamily
    IslandFontFamily.PLUS_JAKARTA -> PlusJakartaSansFamily
    IslandFontFamily.MONO -> JetBrainsMonoFamily
  }

fun resolveIslandFontWeight(weight: IslandFontWeight): FontWeight =
  when (weight) {
    IslandFontWeight.MEDIUM -> FontWeight.Medium
    IslandFontWeight.BOLD -> FontWeight.Bold
    IslandFontWeight.BLACK -> FontWeight.Black
  }

fun resolveIslandLetterSpacing(
  family: IslandFontFamily,
  weight: IslandFontWeight,
): TextUnit =
  when (family) {
    IslandFontFamily.SF_PRO_STYLE ->
      when (weight) {
        IslandFontWeight.MEDIUM -> (-0.25).sp
        IslandFontWeight.BOLD -> (-0.35).sp
        IslandFontWeight.BLACK -> (-0.5).sp
      }
    IslandFontFamily.INTER -> (-0.25).sp
    IslandFontFamily.PLUS_JAKARTA -> (-0.15).sp
    IslandFontFamily.MONO -> 0.sp
  }

val DynamicMotionTypography = Typography(
  displaySmall = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.5).sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 26.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.3).sp,
  ),
  titleLarge = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 26.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = JetBrainsMonoFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.4.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = JetBrainsMonoFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.3.sp,
  ),
)
