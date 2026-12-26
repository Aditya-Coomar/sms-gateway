package com.aditya.simgateway.presentation.dashboard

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

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.res.painterResource
import com.aditya.simgateway.services.GatewayForegroundService
import com.aditya.simgateway.presentation.messages.MessagesViewModel
import com.aditya.simgateway.data.entity.MessageStatus
import com.aditya.simgateway.R

@Composable
fun DashboardScreen(
    onCompose: () -> Unit,
    viewModel: DashboardViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(viewModel) {
        (context as androidx.activity.ComponentActivity).lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                viewModel.refreshData()
                kotlinx.coroutines.delay(2_000)
            }
        }
    }
    val service = androidx.compose.runtime.remember(context) { Intent(context, GatewayForegroundService::class.java) }
    fun startService() {
        ContextCompat.startForegroundService(context, service)
    }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        startService()
    }
    val phoneAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.refreshData()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        val history: MessagesViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
        val messages by history.messages.collectAsState()
        val running = state.health.serviceRunning
        val sim = state.simCards.firstOrNull()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(if (roseMode.value) R.drawable.ic_logo_rose else R.drawable.ic_logo_teal),
                null, Modifier.size(48.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Raven", style = MaterialTheme.typography.headlineLarge)
                Text("${Build.MODEL} / android ${Build.VERSION.RELEASE}", fontFamily = mono,
                    fontSize = 11.sp, color = TextSecondary)
            }
            Text("OFFLINE", color = WarningAmber, fontFamily = mono, fontSize = 11.sp,
                modifier = Modifier.border(1.dp, WarningAmber, RoundedCornerShape(6.dp)).padding(8.dp, 4.dp))
        }
        Spacer(Modifier.height(14.dp))
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Gateway service", color = TextSecondary, fontSize = 13.sp)
                    Text(if (running) "Running" else "Stopped", style = MaterialTheme.typography.headlineLarge,
                        fontSize = 32.sp, lineHeight = 40.sp)
                    Text(if (running) "Uptime " + formatUptime(state.health.uptimeSeconds) else "Start to monitor this phone",
                        color = TextSecondary, fontSize = 13.sp)
                }
                Ribbon()
            }
            Spacer(Modifier.height(16.dp))
            ServiceSlide(running) {
                if (state.health.serviceRunning) {
                    context.stopService(service)
                } else if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    startService()
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Panel {
            Row {
                Text("Message pipeline", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("${messages.count { it.status == MessageStatus.FAILED }} failed", color = GatewayGreen, fontFamily = mono, fontSize = 12.sp)
            }
            Spacer(Modifier.height(10.dp))
            val counts = listOf(
                messages.count { it.status in listOf(MessageStatus.QUEUED, MessageStatus.CREATED, MessageStatus.SENDING, MessageStatus.RETRYING) },
                messages.count { it.status == MessageStatus.SENT },
                messages.count { it.status == MessageStatus.DELIVERED }
            )
            Box(Modifier.fillMaxWidth()) {
                Box(Modifier.padding(horizontal = 21.dp).padding(top = 21.dp).fillMaxWidth().height(2.dp)
                    .background(Brush.horizontalGradient(listOf(Alt, GatewayGreen))))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    counts.forEachIndexed { index, count ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black)
                                .border(1.dp, GatewayGreenDark, RoundedCornerShape(8.dp))
                                .then(if (count > 0) Modifier.background(gloss) else Modifier),
                                contentAlignment = Alignment.Center) {
                                Text(count.toString(), fontFamily = mono, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Text(listOf("queued", "sent", "delivered")[index], color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile("battery", if (state.battery.level < 0) "—" else "${state.battery.level}%",
                if (state.battery.charging) state.battery.powerSource else "unplugged")
            Tile("network", if (state.network.connected) state.network.networkType.replace("WIFI", "Wi-Fi") else "Offline",
                if (state.network.metered) "metered" else "unmetered")
            Tile(if (sim == null) "SIM" else "SIM ${sim.slotIndex + 1}", sim?.carrierName ?: "—",
                sim?.countryIso?.uppercase().orEmpty())
        }
        Spacer(Modifier.height(12.dp))
        Action("Send test SMS", Modifier.fillMaxWidth(), onClick = onCompose)
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            TextButton(onClick = { phoneAccess.launch(Manifest.permission.READ_PHONE_STATE) }) { Text("Allow SIM detection") }
        }
    }
}

@Composable
private fun RowScope.Tile(label: String, value: String, detail: String) {
    Column(Modifier.weight(1f).fillMaxHeight().glass().padding(10.dp)) {
        Text(label, fontSize = 11.sp, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, fontSize = 17.sp,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(detail, fontSize = 10.sp, color = GatewayGreen, fontFamily = mono)
    }
}

@Composable
private fun Ribbon() {
    val accent = GatewayGreen
    val mid = GatewayGreenDark
    val alt = Alt
    Canvas(Modifier.size(108.dp, 145.dp)) {
        val path = Path().apply {
            moveTo(.5f * size.width, 0f)
            cubicTo(.32f * size.width, .27f * size.height, -.05f * size.width, .28f * size.height, .1f * size.width, .53f * size.height)
            cubicTo(.03f * size.width, .75f * size.height, .41f * size.width, .81f * size.height, .5f * size.width, size.height)
            cubicTo(.68f * size.width, .72f * size.height, 1.06f * size.width, .67f * size.height, .89f * size.width, .38f * size.height)
            cubicTo(.96f * size.width, .23f * size.height, .65f * size.width, .19f * size.height, .5f * size.width, 0f)
            close()
        }
        drawContext.canvas.save()
        drawContext.canvas.clipPath(path)
        for (i in 0..12) {
            val y = size.height * i / 11f
            val band = Path().apply {
                moveTo(0f, y)
                cubicTo(size.width * .3f, y - 10.dp.toPx(), size.width * .7f, y - 44.dp.toPx(), size.width, y - 46.dp.toPx())
            }
            drawPath(band, Brush.horizontalGradient(listOf(alt, mid, accent)), alpha = 1f - kotlin.math.abs(i - 7) * .11f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(if (i % 3 == 0) 10.dp.toPx() else 5.dp.toPx()))
        }
        drawContext.canvas.restore()
    }
}

@Composable
private fun ServiceSlide(running: Boolean, toggle: () -> Unit) {
    val label = if (running) "Slide to stop service" else "Slide to start service"
    var offset by remember(running) { mutableFloatStateOf(0f) }
    BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(gloss)
        .semantics { onClick(label) { toggle(); true } }.padding(4.dp)) {
        val trackWidth = maxWidth
        val travel = with(androidx.compose.ui.platform.LocalDensity.current) { (trackWidth - 48.dp).toPx().coerceAtLeast(1f) }
        Box(Modifier.fillMaxWidth().draggable(
            state = rememberDraggableState { offset = (offset + it).coerceIn(0f, travel) },
            orientation = Orientation.Horizontal,
            onDragStopped = {
                val complete = offset >= travel * .9f
                offset = 0f
                if (complete) toggle()
            }
        )) {
            Text(label, Modifier.align(Alignment.Center).padding(horizontal = 48.dp), fontWeight = FontWeight.Bold,
                fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = Color.White)
            Box(Modifier.offset { IntOffset(offset.toInt(), 0) }.size(48.dp)
                .background(Color.Black, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                Text("»", color = GatewayGreen, fontSize = 20.sp)
            }
        }
    }
}

private fun formatUptime(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return when {
        hours > 0 -> "${hours}h ${minutes}m ${secs}s"
        minutes > 0 -> "${minutes}m ${secs}s"
        else -> "${secs}s"
    }
}
