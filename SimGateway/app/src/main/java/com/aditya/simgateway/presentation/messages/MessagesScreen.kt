package com.aditya.simgateway.presentation.messages

import androidx.compose.foundation.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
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

import com.aditya.simgateway.data.entity.MessageStatus
import com.aditya.simgateway.data.entity.MessageEntity
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessagesScreen(
    onOpenMessageDetails: (String) -> Unit,
    onOpenTestSms: () -> Unit,
    viewModel: MessagesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val history = androidx.lifecycle.viewmodel.compose.viewModel<MessagesViewModel>(key = "history")
    val all by history.messages.collectAsState()
    val messages by viewModel.messages.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    val visible = messages.filter { it.recipient.contains(query.trim()) || it.status.name.contains(query.trim(), true) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(20.dp))
        Heading("Messages", "outgoing / delivery reports")
        Search(query, "Search number or status") { query = it }
        Spacer(Modifier.height(12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MessageFilter.entries.forEach { filter ->
                val count = all.count { message ->
                    when (filter) {
                        MessageFilter.ALL -> true
                        MessageFilter.QUEUED -> message.status in listOf(MessageStatus.QUEUED, MessageStatus.CREATED, MessageStatus.SENDING, MessageStatus.RETRYING)
                        else -> message.status.name == filter.name
                    }
                }
                val selected = state.filter == filter
                val shape = RoundedCornerShape(8.dp)
                val fill = if (selected) GatewayGreen.copy(alpha = .18f) else DarkSurface
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(shape).background(fill)
                        .border(1.dp, if (selected) GatewayGreen else DarkCardBorder, shape)
                        .selectable(selected, role = Role.Tab) { viewModel.setFilter(filter) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    Text(filter.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        color = if (selected) TextPrimary else TextSecondary)
                    Text(count.toString(), fontFamily = mono, fontSize = 11.sp,
                        color = if (selected) GatewayGreen else TextSecondary)
                }
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 14.dp)) {
            if (visible.isEmpty()) item { Text(if (all.isEmpty()) "No outgoing messages yet." else "No matching messages.", color = TextSecondary) }
            itemsIndexed(visible, key = { _, item -> item.id }) { index, message ->
                val day = stamp(message.createdAt, "dd MMM yyyy").uppercase()
                if (index == 0 || stamp(visible[index - 1].createdAt, "dd MMM yyyy").uppercase() != day) {
                    Text(day, fontFamily = mono, fontSize = 11.sp, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                }
                MessageCard(message) { onOpenMessageDetails(message.id) }
            }
        }
        Action("+ Compose test SMS", Modifier.fillMaxWidth().padding(bottom = 18.dp), true, onClick = onOpenTestSms)
    }
}

@Composable
private fun MessageCard(message: MessageEntity, open: () -> Unit) {
    val failed = message.status == MessageStatus.FAILED
    val number = message.recipient
    Panel {
        Column(Modifier.fillMaxWidth().clickable(onClick = open)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (number.length > 7) number.take(5) + " •••" + number.takeLast(2) else number,
                    Modifier.weight(1f), fontFamily = mono, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text(message.status.name.lowercase().replaceFirstChar { it.uppercase() },
                    color = if (failed) ErrorRed else GatewayGreen, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(Alt, if (failed) ErrorRed else if (message.sentAt != null) GatewayGreen else Color.DarkGray,
                    if (message.deliveredAt != null) GatewayGreen else Color.DarkGray).forEach {
                    Box(Modifier.weight(1f).height(5.dp).background(it))
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(stamp(message.createdAt, "HH:mm:ss"), message.sentAt?.let { "sent" } ?: message.status.name.lowercase(),
                    if (message.deliveredAt != null) "delivered" else "no report").forEach {
                    Text(it, fontFamily = mono, fontSize = 10.sp, color = TextSecondary)
                }
            }
            InfoRow("SIM slot", (message.simSlot + 1).toString())
            HorizontalDivider(color = DarkCardBorder)
            InfoRow("Retries", message.retryCount.toString())
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) { CopyValue("Copy number", number) }
            Action("View details", Modifier.weight(1f), onClick = open)
        }
    }
}

private fun stamp(time: Long, pattern: String) = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(time))