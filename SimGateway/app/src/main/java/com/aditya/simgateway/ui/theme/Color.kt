package com.aditya.simgateway.ui.theme

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

val roseMode = mutableStateOf(false)
val GatewayGreen get() = if (roseMode.value) Color(0xFFBC5F7C) else Color(0xFF2F9E8C)
val GatewayGreenDark get() = if (roseMode.value) Color(0xFF8E2F4C) else Color(0xFF156F62)
val Alt get() = if (roseMode.value) Color(0xFF651F37) else Color(0xFF0B4A63)
val DarkSurface get() = if (roseMode.value) Color(0xFF1C040A) else Color(0xFF021418)
val DarkCard get() = if (roseMode.value) Color(0xFF1D0910) else Color(0xFF061B1E)
val DarkCardBorder get() = GatewayGreen.copy(alpha = .23f)
val DarkBackground = Color.Black
val WarningAmber = Color(0xFFF2C27B)
val ErrorRed = Color(0xFFFF8991)
val TextPrimary = Color(0xFFF5F7F8)
val TextSecondary = Color(0xFF9AA3A8)
val TextTertiary = TextSecondary