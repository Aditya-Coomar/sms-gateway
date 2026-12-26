package com.aditya.simgateway.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import com.aditya.simgateway.presentation.components.*
import com.aditya.simgateway.ui.theme.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.platform.LocalContext
import com.aditya.simgateway.data.repository.DeviceRepository
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aditya.simgateway.presentation.components.InfoRow
import com.aditya.simgateway.presentation.components.StatusCard
import com.aditya.simgateway.ui.theme.GatewayGreen
import com.aditya.simgateway.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val saveMessage = state.saveMessage

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        Heading("Settings", "local gateway preferences")
        val context = LocalContext.current
        val device: com.aditya.simgateway.presentation.device.DeviceViewModel =
            androidx.lifecycle.viewmodel.compose.viewModel()
        val hardware by device.uiState.collectAsState()
        val sims = hardware.simCards
        Panel {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                listOf("Teal", "Rose").forEach { name ->
                    val rose = name == "Rose"
                    Action(name, Modifier.weight(1f), roseMode.value == rose) {
                        if (roseMode.value != rose) {
                            val manager = context.packageManager
                            fun setIcon(alias: String, enabled: Boolean) {
                                manager.setComponentEnabledSetting(
                                    android.content.ComponentName(context, context.packageName + "." + alias),
                                    if (enabled) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                    else android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                                    android.content.pm.PackageManager.DONT_KILL_APP
                                )
                            }
                            setIcon(name, true)
                            setIcon(if (rose) "Teal" else "Rose", false)
                            context.getSharedPreferences("appearance", 0).edit().putBoolean("rose", rose).apply()
                            roseMode.value = rose
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Panel {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Connection", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("PAIRING IN DEV", color = WarningAmber, fontFamily = mono, fontSize = 10.sp)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.serverUrl,
                onValueChange = viewModel::updateServerUrl,
                label = { Text("Server URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = state.deviceToken,
                onValueChange = viewModel::updateDeviceToken,
                label = { Text("Device token") },
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Saved on this phone.",
                color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(16.dp))
        Panel {
            Text("SMS", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Text("Preferred SIM", color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            sims.forEach { sim ->
                val slot = (sim.slotIndex + 1).toString()
                Action("SIM $slot · ${sim.carrierName}", Modifier.fillMaxWidth(), state.defaultSimSlot == slot) {
                    viewModel.updateDefaultSimSlot(slot)
                }
                Spacer(Modifier.height(6.dp))
            }
            if (state.defaultSimSlot.isNotBlank() && sims.none { (it.slotIndex + 1).toString() == state.defaultSimSlot }) {
                Text("Saved slot ${state.defaultSimSlot} unavailable", color = WarningAmber)
            }
            Action("Choose when sending", Modifier.fillMaxWidth(), state.defaultSimSlot.isBlank()) { viewModel.updateDefaultSimSlot("") }
            Spacer(Modifier.height(12.dp))
            val retries = state.retryCount.toIntOrNull() ?: 0
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Retries on failure", Modifier.weight(1f))
                Action("−", Modifier.width(48.dp), enabled = retries > 0) { viewModel.updateRetryCount((retries - 1).toString()) }
                Text(retries.toString(), Modifier.padding(horizontal = 14.dp), fontFamily = mono)
                Action("+", Modifier.width(48.dp), enabled = retries < DeviceRepository.DEFAULT_MAX_RETRY_COUNT) {
                    viewModel.updateRetryCount((retries + 1).toString())
                }
            }
            Spacer(Modifier.height(10.dp))
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text("Request delivery reports", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.deliveryReportsEnabled,
                    onCheckedChange = viewModel::updateDeliveryReportsEnabled
                )
            }
            Text("Reports depend on your carrier.", color = TextSecondary,
                style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(16.dp))
        Action(if (state.isSaving) "Saving…" else "Save changes", Modifier.fillMaxWidth(),
            primary = true, enabled = !state.isSaving, onClick = viewModel::saveConfig)
        if (!saveMessage.isNullOrBlank()) {
            Text(saveMessage, Modifier.padding(vertical = 10.dp),
                color = if (saveMessage == "Configuration saved locally") GatewayGreen else ErrorRed)
        }
    }
}