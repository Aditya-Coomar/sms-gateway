package com.aditya.simgateway.presentation.device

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

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone

@Composable
fun DeviceScreen(
    viewModel: DeviceViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycle = (context as androidx.activity.ComponentActivity).lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) viewModel.loadDeviceInfo()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading("Device", "hardware / radio / network")
        if (state.simCards.isEmpty()) {
            Panel { Text("No visible SIMs. Check phone permission and active subscriptions.", color = TextSecondary) }
        }
        state.simCards.forEach { sim ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(GatewayGreenDark, DarkSurface, Alt)))
                .border(1.dp, DarkCardBorder, RoundedCornerShape(10.dp)).padding(17.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(sim.carrierName, Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge, fontSize = 21.sp)
                    Text("SLOT ${sim.slotIndex + 1} · ACTIVE", fontFamily = mono, fontSize = 11.sp)
                }
                Canvas(Modifier.padding(vertical = 35.dp).size(46.dp, 34.dp)) {
                    val stroke = 1.5.dp.toPx()
                    drawRoundRect(Color.White, cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    for (x in listOf(.33f, .67f)) {
                        drawLine(Color.White, androidx.compose.ui.geometry.Offset(x * size.width, 0f),
                            androidx.compose.ui.geometry.Offset(x * size.width, size.height), stroke)
                    }
                    for (y in listOf(.33f, .67f)) {
                        for (x in listOf(0f, .67f)) drawLine(Color.White,
                            androidx.compose.ui.geometry.Offset(x * size.width, y * size.height),
                            androidx.compose.ui.geometry.Offset((x + .33f) * size.width, y * size.height), stroke)
                    }
                }
                Row {
                    Text("SUB ID ${sim.subscriptionId}", Modifier.weight(1f), fontFamily = mono, fontSize = 11.sp)
                    Text("COUNTRY " + sim.countryIso.uppercase().ifBlank { "—" }, fontFamily = mono, fontSize = 11.sp)
                }
            }
        }
        Panel {
            InfoRow("Manufacturer", state.device.manufacturer)
            HorizontalDivider(color = DarkCardBorder)
            InfoRow("Model", state.device.model)
            HorizontalDivider(color = DarkCardBorder)
            InfoRow("Android", state.device.androidVersion)
        }
        Panel {
            Text("Device ID", color = TextSecondary, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.device.deviceId, Modifier.weight(1f), fontFamily = mono, fontSize = 12.sp)
                if (state.device.deviceId.isNotBlank()) CopyValue("Copy", state.device.deviceId)
            }
        }
        Panel {
            InfoRow("Connected", if (state.network.connected) "yes" else "no", GatewayGreen)
            HorizontalDivider(color = DarkCardBorder)
            InfoRow("Type", state.network.networkType)
            HorizontalDivider(color = DarkCardBorder)
            InfoRow("Metered", if (state.network.metered) "yes" else "no")
        }
    }
}