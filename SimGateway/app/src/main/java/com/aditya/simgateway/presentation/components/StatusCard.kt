package com.aditya.simgateway.presentation.components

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

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector

val gloss: Brush
    get() {
        val colors = if (roseMode.value) listOf(0xFF9C3B58, 0xFF8E2F4C, 0xFF7C2841, 0xFF651F37)
            else listOf(0xFF1E7F70, 0xFF19766A, 0xFF12665A, 0xFF0D5248)
        return Brush.verticalGradient(0f to Color(colors[0]), .49f to Color(colors[1]),
            .51f to Color(colors[2]), 1f to Color(colors[3]))
    }

fun Modifier.glass(): Modifier {
    val shape = RoundedCornerShape(10.dp)
    val middle = if (roseMode.value) Color(0xFF0D0408) else Color(0xFF030C0E)
    val bottom = if (roseMode.value) Color(0xFF050103) else Color(0xFF010405)
    return clip(shape).background(Brush.linearGradient(listOf(DarkCard, middle, bottom),
        start = androidx.compose.ui.geometry.Offset(0f, 0f),
        end = androidx.compose.ui.geometry.Offset(340f, 935f)))
        .border(1.dp, DarkCardBorder, shape)
        .background(Brush.verticalGradient(listOf(Color.White.copy(.09f), Color.Transparent), endY = 4f))
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().glass().padding(16.dp), content = content)
}

@Composable
fun StatusCard(title: String, icon: ImageVector, iconTint: Color = GatewayGreen,
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Panel(modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(9.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
fun Heading(title: String, subtitle: String, action: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            Text(subtitle, fontFamily = mono, color = TextSecondary, fontSize = 11.sp)
        }
        action()
    }
    Spacer(Modifier.height(14.dp))
}

@Composable
fun Action(text: String, modifier: Modifier = Modifier, primary: Boolean = false,
           enabled: Boolean = true, onClick: () -> Unit) {
    val surface = if (primary) Modifier.clip(RoundedCornerShape(8.dp)).background(gloss) else Modifier.glass()
    Box(modifier.heightIn(min = 48.dp).then(surface).clickable(enabled = enabled, onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (enabled) Color.White else TextSecondary, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, fontSize = 14.sp)
    }
}

@Composable
fun Search(value: String, hint: String, change: (String) -> Unit) {
    androidx.compose.foundation.text.BasicTextField(value, change,
        modifier = Modifier.fillMaxWidth().glass().heightIn(min = 50.dp).padding(14.dp),
        singleLine = true, cursorBrush = SolidColor(GatewayGreen),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
        decorationBox = { field ->
            Box {
                if (value.isEmpty()) Text(hint, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                field()
            }
        })
}

@Composable
fun Tabs(labels: List<String>, selected: Int, select: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        labels.forEachIndexed { i, label ->
            Column(Modifier.widthIn(min = 48.dp).clickable { select(i) }) {
                Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
                    Text(label, color = if (selected == i) GatewayGreen else TextSecondary, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.size(32.dp, 2.dp).background(if (i == selected) GatewayGreen else Color.Transparent))
            }
        }
    }
}

@Composable
fun CopyValue(label: String, value: String) {
    val context = LocalContext.current
    Action(label) {
        context.getSystemService(android.content.ClipboardManager::class.java)
            .setPrimaryClip(android.content.ClipData.newPlainText(label, value))
        if (android.os.Build.VERSION.SDK_INT < 33)
            android.widget.Toast.makeText(context, "Copied", android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.43f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(0.57f),
            textAlign = TextAlign.End,
            color = valueColor
        )
    }
}
