package com.aditya.simgateway.ui.theme

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import com.aditya.simgateway.ui.theme.*
import com.aditya.simgateway.presentation.components.*
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SimGatewayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = GatewayGreen, onPrimary = Color.White, secondary = GatewayGreenDark,
            background = Color.Black, surface = DarkSurface, onBackground = TextPrimary,
            onSurface = TextPrimary, onSurfaceVariant = TextSecondary, surfaceVariant = DarkCard,
            primaryContainer = DarkSurface, onPrimaryContainer = GatewayGreen,
            outline = TextSecondary, outlineVariant = DarkCardBorder, error = ErrorRed
        ),
        typography = ravenType,
        shapes = Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(8.dp)),
        content = content
    )
}