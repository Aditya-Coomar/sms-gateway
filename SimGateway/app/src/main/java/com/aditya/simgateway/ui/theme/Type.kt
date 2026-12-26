package com.aditya.simgateway.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val syne = FontFamily(
    androidx.compose.ui.text.font.Font(com.aditya.simgateway.R.font.syne, FontWeight.Bold,
        variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(700))),
    androidx.compose.ui.text.font.Font(com.aditya.simgateway.R.font.syne, FontWeight.SemiBold,
        variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(600)))
)
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val figtree = FontFamily(*listOf(400, 600, 700).map {
    androidx.compose.ui.text.font.Font(com.aditya.simgateway.R.font.figtree, FontWeight(it),
        variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(it)))
}.toTypedArray())
val mono = FontFamily(
    androidx.compose.ui.text.font.Font(com.aditya.simgateway.R.font.spacemono_regular),
    androidx.compose.ui.text.font.Font(com.aditya.simgateway.R.font.spacemono_bold, FontWeight.Bold)
)
val ravenType = Typography.copy(
    headlineLarge = TextStyle(fontFamily = syne, fontWeight = FontWeight.Bold, fontSize = 29.sp, lineHeight = 34.sp),
    titleMedium = TextStyle(fontFamily = figtree, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    bodyLarge = Typography.bodyLarge.copy(fontFamily = figtree),
    bodyMedium = Typography.bodyMedium.copy(fontFamily = figtree),
    bodySmall = Typography.bodySmall.copy(fontFamily = mono),
    labelLarge = Typography.labelLarge.copy(fontFamily = figtree, fontWeight = FontWeight.Bold)
)
