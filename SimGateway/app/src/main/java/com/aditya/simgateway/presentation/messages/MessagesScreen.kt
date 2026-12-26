package com.aditya.simgateway.presentation.messages

import androidx.compose.foundation.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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

@Composable
fun MessagesScreen(
    onOpenMessageDetails: (String) -> Unit,
    onOpenTestSms: () -> Unit,
    viewModel: MessagesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val history = androidx.lifecycle.viewmodel.compose.viewModel<MessagesViewModel>(key = "history")
    val all by history.messages.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(all, query) {
        val term = query.trim()
        all.filter { it.recipient.contains(term) || it.status.name.contains(term, true) }
    }
    val visible = remember(matches, state.filter) { matches.filter { state.filter.includes(it) } }
    val listState = rememberLazyListState()
    LaunchedEffect(query, state.filter) { listState.scrollToItem(0) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(20.dp))
        Heading("Messages", "outgoing / delivery reports")
        Search(query, "Search number or status") { query = it }
        Spacer(Modifier.height(12.dp))
        StatusPicker(state.filter, matches, viewModel::setFilter)
        LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(12.dp),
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
private fun MessageFilter.includes(message: MessageEntity): Boolean = when (this) {
    MessageFilter.ALL -> true
    MessageFilter.QUEUED -> when (message.status) {
        MessageStatus.CREATED, MessageStatus.QUEUED, MessageStatus.SENDING, MessageStatus.RETRYING -> true
        else -> false
    }
    MessageFilter.SENT -> message.status == MessageStatus.SENT
    MessageFilter.DELIVERED -> message.status == MessageStatus.DELIVERED
    MessageFilter.FAILED -> message.status == MessageStatus.FAILED
}

@Composable
private fun StatusPicker(selected: MessageFilter, matches: List<MessageEntity>, select: (MessageFilter) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val counts = remember(matches) {
        MessageFilter.entries.associateWith { filter -> matches.count { filter.includes(it) } }
    }
    val label = if (selected == MessageFilter.ALL) "All statuses" else selected.label
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).glass()
                .semantics { stateDescription = label }
                .clickable(onClickLabel = "Filter by status") { expanded = true }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(counts.getValue(selected).toString(), Modifier.background(GatewayGreen.copy(alpha = .18f),
                RoundedCornerShape(6.dp)).padding(horizontal = 9.dp, vertical = 3.dp),
                fontFamily = mono, fontSize = 12.sp, color = TextPrimary)
            Icon(Icons.Default.ArrowDropDown, null, tint = GatewayGreen)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 232.dp).background(DarkSurface)) {
            MessageFilter.entries.forEach { filter ->
                val active = selected == filter
                DropdownMenuItem(
                    modifier = Modifier.heightIn(min = 48.dp).background(
                        if (active) GatewayGreen.copy(alpha = .16f) else Color.Transparent
                    ),
                    text = { Text(filter.label, color = TextPrimary) },
                    leadingIcon = {
                        if (active) Icon(Icons.Default.Check, "Selected", tint = GatewayGreen)
                        else Spacer(Modifier.size(24.dp))
                    },
                    trailingIcon = { Text(counts.getValue(filter).toString(), fontFamily = mono, color = TextSecondary) },
                    onClick = {
                        expanded = false
                        select(filter)
                    }
                )
            }
        }
    }
}
