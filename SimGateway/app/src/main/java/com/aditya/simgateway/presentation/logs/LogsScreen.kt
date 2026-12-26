package com.aditya.simgateway.presentation.logs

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

import org.json.JSONObject
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.rotate
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LogsScreen(viewModel: LogsViewModel = viewModel()) {
    val logs by viewModel.events.collectAsState()
    val filter by viewModel.activeFilter.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val visible = logs.filter { entry ->
        query.split(" ").all { term ->
            when {
                term.startsWith("source:", true) -> entry.source.contains(term.substringAfter(':'), true)
                term.startsWith("level:", true) -> entry.type.name.contains(term.substringAfter(':'), true)
                else -> entry.message.contains(term, true) || entry.source.contains(term, true)
            }
        }
    }
    val context = LocalContext.current
    fun entryJson(entry: com.aditya.simgateway.data.entity.EventLogEntity) = JSONObject()
        .put("level", entry.type.name.lowercase()).put("source", entry.source)
        .put("msg", entry.message).put("ts", java.time.Instant.ofEpochMilli(entry.createdAt).toString())
        .put("payload", entry.payload ?: JSONObject.NULL)
    val scope = rememberCoroutineScope()
    val export = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val snapshot = visible
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val success = runCatching {
                    requireNotNull(context.contentResolver.openOutputStream(uri)).bufferedWriter().use { writer ->
                        writer.write("[")
                        snapshot.forEachIndexed { i, entry ->
                            if (i > 0) writer.write(",")
                            writer.write(entryJson(entry).toString())
                        }
                        writer.write("]")
                    }
                }.isSuccess
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    android.widget.Toast.makeText(context, if (success) "Logs exported" else "Export failed", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(20.dp))
        Heading("Logs", "gateway diagnostics") {
            Action("Export", enabled = visible.isNotEmpty()) { export.launch("raven-logs.json") }
        }
        Search(query, ">_  source:… level:…") { query = it }
        Tabs(LogFilter.entries.map { it.label }, filter.ordinal) { viewModel.setFilter(LogFilter.entries[it]) }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 12.dp)) {
            if (visible.isEmpty()) item { Text("No matching events.", color = TextSecondary) }
            itemsIndexed(visible, key = { _, entry -> entry.id }) { index, entry ->
                val day = format(entry.createdAt, "dd MMM yyyy")
                if (index == 0 || day != format(visible[index - 1].createdAt, "dd MMM yyyy")) {
                    Text(day.uppercase(), fontFamily = mono, color = TextSecondary, fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clickable { selected = entry.id }) {
                    Text(format(entry.createdAt, "HH:mm:ss"), Modifier.padding(top = 20.dp), fontFamily = mono, fontSize = 11.sp, color = TextSecondary)
                    Box(Modifier.width(34.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.width(2.dp).fillMaxHeight().background(DarkCardBorder))
                        Box(Modifier.padding(top = 22.dp).size(10.dp).rotate(45f).background(
                            when (entry.type.name) {
                                "ERROR" -> ErrorRed
                                "WARNING" -> WarningAmber
                                else -> if (selected == entry.id) GatewayGreen else GatewayGreenDark
                            }))
                    }
                    Column(Modifier.weight(1f).padding(vertical = 5.dp).glass().padding(12.dp)) {
                        Text(entry.message, fontWeight = FontWeight.Bold)
                        Text("${entry.type} · ${entry.source}", color = TextSecondary, fontFamily = mono, fontSize = 10.sp)
                    }
                }
            }
            val current = visible.find { it.id == selected } ?: visible.firstOrNull()
            if (current != null) item {
                val json = entryJson(current).toString(2)
                Spacer(Modifier.height(12.dp))
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Selected entry", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        CopyValue("Copy JSON", json)
                    }
                    Text(json, fontFamily = mono, fontSize = 11.sp, color = TextPrimary)
                }
            }
        }
    }
}

private fun format(time: Long, pattern: String) = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(time))