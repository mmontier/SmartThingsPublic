package com.montierth.classroompicker.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.sp
import com.montierth.classroompicker.R

// Palette — mirrors the web app's CSS variables
val Bg = Color(0xFFF1E8D5)
val SurfaceC = Color(0xFFFBF5E5)
val Ink = Color(0xFF1F1B16)
val Muted = Color(0xFF8B8275)
val Soft = Color(0xFFE8DEC4)
val Accent = Color(0xFFE8743C)
val RedC = Color(0xFFE0322C)
val GreenC = Color(0xFF5C7A3A)

@OptIn(ExperimentalTextApi::class)
private fun variableFont(resId: Int, weight: FontWeight) = Font(
    resId = resId,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

// Bricolage Grotesque — display face
val Display = FontFamily(
    variableFont(R.font.bricolage_grotesque, FontWeight.Medium),
    variableFont(R.font.bricolage_grotesque, FontWeight.SemiBold),
    variableFont(R.font.bricolage_grotesque, FontWeight.Bold),
    variableFont(R.font.bricolage_grotesque, FontWeight.ExtraBold),
)

// JetBrains Mono — labels, timers, chips
val Mono = FontFamily(
    variableFont(R.font.jetbrains_mono, FontWeight.Medium),
    variableFont(R.font.jetbrains_mono, FontWeight.SemiBold),
    variableFont(R.font.jetbrains_mono, FontWeight.Bold),
)

val LabelMonoStyle = TextStyle(
    fontFamily = Mono,
    fontSize = 11.sp,
    letterSpacing = 2.sp,
    fontWeight = FontWeight.SemiBold,
    color = Muted,
)

val HLarge = TextStyle(
    fontFamily = Display,
    fontSize = 44.sp,
    fontWeight = FontWeight.ExtraBold,
    lineHeight = 42.sp,
    letterSpacing = (-1.5).sp,
    color = Ink,
)

val HMed = TextStyle(
    fontFamily = Display,
    fontSize = 36.sp,
    fontWeight = FontWeight.ExtraBold,
    lineHeight = 36.sp,
    letterSpacing = (-1).sp,
    color = Ink,
)

val HSmall = TextStyle(
    fontFamily = Display,
    fontSize = 32.sp,
    fontWeight = FontWeight.ExtraBold,
    lineHeight = 32.sp,
    letterSpacing = (-1).sp,
    color = Ink,
)
