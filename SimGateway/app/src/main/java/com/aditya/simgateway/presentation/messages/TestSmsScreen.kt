package com.aditya.simgateway.presentation.messages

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.provider.Settings
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aditya.simgateway.presentation.components.Action
import com.aditya.simgateway.presentation.components.StatusCard
import com.aditya.simgateway.ui.theme.GatewayGreen
import com.aditya.simgateway.ui.theme.TextSecondary

@Composable
fun TestSmsScreen(
    onBack: () -> Unit,
    onSubmitted: (String) -> Unit,
    viewModel: MessagesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val required = remember { arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.SEND_SMS) }
    fun canSend() = required.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    var granted by remember { mutableStateOf(canSend()) }
    var requested by rememberSaveable { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = canSend()
        viewModel.refreshSimOptions()
    }
    val lifecycle = (context as androidx.activity.ComponentActivity).lifecycle
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                granted = canSend()
                viewModel.refreshSimOptions()
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                confirm = false
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(state.submittedId) { state.submittedId?.let(onSubmitted) }
    val sim = state.simOptions.find { it.slotIndex == state.selectedSimSlot }
    val parts = remember(state.body) { android.telephony.SmsMessage.calculateLength(state.body, false)[0] }
    val validation = remember(state.recipient, state.body) {
        com.aditya.simgateway.core.sms.SmsValidator().validate(state.recipient, state.body)
    }
    val invalidNumber = state.recipient.isNotBlank() &&
        validation is com.aditya.simgateway.core.sms.SmsValidationResult.Invalid &&
        validation.reason.contains("number")
    val ready = granted && sim != null && state.body.isNotBlank() &&
        state.body.length <= com.aditya.simgateway.core.sms.SmsConstants.MAX_MESSAGE_LENGTH && parts == 1 && validation is com.aditya.simgateway.core.sms.SmsValidationResult.Valid && !state.isSending
    if (confirm && ready) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Send this SMS?") },
            text = { Text("To ${state.recipient} via SIM ${sim.slotIndex + 1} · ${sim.carrierName}\n\n${state.body}\n\nCarrier charges may apply.") },
            confirmButton = {
                Button(onClick = {
                    confirm = false
                    viewModel.sendTestSms()
                }) { Text("Send SMS") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Edit") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back"
            )
        }

        Text(
            text = "Send test SMS",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(16.dp))

        StatusCard(
            title = "New message",
            icon = Icons.AutoMirrored.Filled.Send,
            iconTint = GatewayGreen
        ) {
            OutlinedTextField(
                value = state.recipient,
                onValueChange = viewModel::updateRecipient,
                label = { Text("Phone number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = invalidNumber,
                supportingText = { Text("10–15 digits, optionally starting with +") },
                enabled = !state.isSending,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = state.body,
                onValueChange = viewModel::updateBody,
                label = { Text("Message") },
                minLines = 3,
                enabled = !state.isSending,
                supportingText = { Text(if (parts > 1) "Shorten this message to one SMS." else "${state.body.length} / 160") },
                isError = parts > 1 || state.body.length > 160,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Send from", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            if (!granted) {
                Text("Allow phone access to list your SIMs and SMS access to send.", color = TextSecondary)
                TextButton(onClick = {
                    if (requested) {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName)))
                    } else {
                        requested = true
                        launcher.launch(required)
                    }
                }) { Text(if (requested) "Open app settings" else "Allow access") }
            } else if (state.simOptions.isEmpty()) {
                Text("No active SIM found. Check your phone’s SIM settings.", color = TextSecondary)
                TextButton(onClick = viewModel::refreshSimOptions) { Text("Check again") }
            } else {
                state.simOptions.forEach { option ->
                    FilterChip(
                        selected = option.slotIndex == state.selectedSimSlot,
                        enabled = !state.isSending,
                        onClick = { viewModel.selectSim(option.slotIndex) },
                        label = { Text("SIM ${option.slotIndex + 1} · ${option.carrierName}") }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Action(if (state.isSending) "Submitting…" else "Review SMS", Modifier.fillMaxWidth(),
                primary = true, enabled = ready) {
                keyboard?.hide()
                confirm = true
            }
            if (!state.sendResultMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.sendResultMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
