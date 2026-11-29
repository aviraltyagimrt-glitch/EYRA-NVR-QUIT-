package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CrimsonUrgent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.LocalEyraStrings
import com.example.ui.theme.SoftViolet

@Composable
fun DemoModeBanner(
    onExitDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalEyraStrings.current
    Surface(
        color = AmberAlert.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, AmberAlert.copy(alpha = 0.55f)),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("demo_mode_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Science,
                    contentDescription = strings.demoModeLabel,
                    tint = AmberAlert,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.demoModeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberAlert,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.demoBannerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            TextButton(
                onClick = onExitDemo,
                modifier = Modifier.testTag("exit_demo_button")
            ) {
                Text(strings.exitDemo, color = AmberAlert)
            }
        }
    }
}

@Composable
fun SourceBadge(source: String, modifier: Modifier = Modifier) {
    val (label, tint, icon) = sourceVisuals(source)
    Surface(
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}

@Composable
fun CategoryPill(category: String, modifier: Modifier = Modifier) {
    val color = categoryColor(category)
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Text(
            text = category.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PriorityIndicatorDot(level: String) {
    val color = when (level.lowercase()) {
        "high" -> CrimsonUrgent
        "medium" -> AmberAlert
        else -> EmeraldPulse
    }
    Box(
        modifier = Modifier
            .size(9.dp)
            .background(color, CircleShape)
    )
}

fun sourceVisuals(source: String): Triple<String, Color, ImageVector> {
    return when (source.lowercase()) {
        "whatsapp" -> Triple("WhatsApp", EmeraldPulse, Icons.Default.ChatBubble)
        "gmail" -> Triple("Gmail", CrimsonUrgent, Icons.Default.Email)
        "sms" -> Triple("SMS", ElectricCyan, Icons.Default.Sms)
        "instagram" -> Triple("Instagram", SoftViolet, Icons.Default.PhotoCamera)
        else -> Triple(source.replaceFirstChar { it.uppercase() }, ElectricCyan, Icons.Default.AutoAwesome)
    }
}

fun categoryColor(category: String): Color {
    return when (category.lowercase()) {
        "urgent" -> CrimsonUrgent
        "academic" -> ElectricCyan
        "opportunity" -> SoftViolet
        "financial" -> EmeraldPulse
        "professional" -> Color(0xFF38BDF8)
        "spam" -> Color(0xFF64748B)
        else -> AmberAlert
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IngestMessageDialog(
    onDismiss: () -> Unit,
    onAnalyze: (source: String, sender: String, content: String) -> Unit
) {
    var selectedSource by remember { mutableStateOf("whatsapp") }
    var sender by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Analyze Incoming Communication") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste or enter a message from any platform to run EYRA's Gemini AI classification, deadline extraction, and opportunity detector.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("whatsapp", "gmail", "sms", "instagram").forEach { src ->
                        FilterChip(
                            selected = selectedSource == src,
                            onClick = { selectedSource = src },
                            label = { Text(src.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                OutlinedTextField(
                    value = sender,
                    onValueChange = { sender = it },
                    label = { Text("Sender (e.g., Prof. Mehta)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ingest_sender_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Message Content") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ingest_content_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAnalyze(selectedSource, sender, content)
                    onDismiss()
                },
                enabled = sender.isNotBlank() && content.isNotBlank(),
                modifier = Modifier.testTag("ingest_submit_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Analyze with AI")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
