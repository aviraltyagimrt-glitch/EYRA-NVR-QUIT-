package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.IntelligenceMessage
import com.example.ui.components.CategoryPill
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.PriorityIndicatorDot
import com.example.ui.components.SourceBadge
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalEyraStrings
import kotlin.math.roundToInt

@Composable
fun MessagesScreen(
    isDemoMode: Boolean,
    messages: List<IntelligenceMessage>,
    selectedMessage: IntelligenceMessage?,
    onSelectMessage: (IntelligenceMessage?) -> Unit,
    onExitDemo: () -> Unit,
    onOpenIngestDialog: () -> Unit,
    onToggleStar: (IntelligenceMessage) -> Unit,
    onArchive: (IntelligenceMessage) -> Unit,
    onUpdateMessageDetails: (id: String, category: String, importance: String, note: String) -> Unit,
    onCreateReminderFromMessage: (IntelligenceMessage) -> Unit,
    onDismissSuggestion: (IntelligenceMessage) -> Unit,
    onDeleteMessage: (String) -> Unit
) {
    val strings = LocalEyraStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("all") }
    var selectedSourceFilter by remember { mutableStateOf("all") }
    var sortUrgencyFirst by remember { mutableStateOf(false) }

    val filteredMessages = remember(messages, searchQuery, selectedCategoryFilter, selectedSourceFilter, sortUrgencyFirst) {
        messages
            .filter { !it.archived }
            .filter { msg ->
                when (selectedCategoryFilter) {
                    "all" -> true
                    "important" -> msg.importance == "high" || msg.starred
                    else -> msg.category == selectedCategoryFilter
                }
            }
            .filter { msg ->
                selectedSourceFilter == "all" || msg.source == selectedSourceFilter
            }
            .filter { msg ->
                if (searchQuery.isBlank()) true
                else {
                    val q = searchQuery.lowercase()
                    msg.sender.lowercase().contains(q) ||
                        msg.messageContent.lowercase().contains(q) ||
                        (msg.aiSummary?.lowercase()?.contains(q) == true) ||
                        msg.extractedTasks.any { it.lowercase().contains(q) }
                }
            }
            .let { list ->
                if (sortUrgencyFirst) {
                    list.sortedByDescending {
                        (if (it.urgency == "high") 3 else if (it.urgency == "medium") 2 else 1) +
                            (if (it.importance == "high") 2 else 0)
                    }
                } else list
            }
    }

    val groupedByDate = remember(filteredMessages) {
        filteredMessages.groupBy { it.receivedAtIso.take(10).ifBlank { "Recent" } }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenIngestDialog,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("messages_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addMessagePrompt)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isDemoMode) {
                    item { DemoModeBanner(onExitDemo = onExitDemo) }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Message Intelligence",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        FilterChip(
                            selected = sortUrgencyFirst,
                            onClick = { sortUrgencyFirst = !sortUrgencyFirst },
                            label = { Text(if (sortUrgencyFirst) "Priority Sort" else "Recent First") }
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchMessagesHint) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("messages_search_input")
                    )
                }

                // Category filters
                item {
                    val categoryChips = listOf(
                        "all" to strings.allFilter,
                        "important" to strings.importantFilter,
                        "urgent" to strings.urgentFilter,
                        "academic" to strings.academicFilter,
                        "professional" to strings.professionalFilter,
                        "personal" to strings.personalFilter,
                        "opportunity" to strings.opportunityFilter,
                        "financial" to "Financial",
                        "spam" to strings.spamFilter
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categoryChips.forEach { (key, label) ->
                            FilterChip(
                                selected = selectedCategoryFilter == key,
                                onClick = { selectedCategoryFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                // Source app filters
                item {
                    val sources = listOf("all" to "All Apps", "whatsapp" to "WhatsApp", "gmail" to "Gmail", "sms" to "SMS", "instagram" to "Instagram")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sources.forEach { (key, label) ->
                            FilterChip(
                                selected = selectedSourceFilter == key,
                                onClick = { selectedSourceFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (filteredMessages.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.emptyMessages,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    groupedByDate.forEach { (dateLabel, dateMessages) ->
                        item(key = "hdr_$dateLabel") {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(dateMessages, key = { it.id }) { msg ->
                            MessageIntelligenceCard(
                                msg = msg,
                                onClick = { onSelectMessage(msg) },
                                onToggleStar = { onToggleStar(msg) }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (selectedMessage != null) {
        MessageDetailBottomSheet(
            message = selectedMessage,
            onDismiss = { onSelectMessage(null) },
            onToggleStar = { onToggleStar(selectedMessage) },
            onArchive = {
                onArchive(selectedMessage)
                onSelectMessage(null)
            },
            onSaveEdits = { cat, imp, note ->
                onUpdateMessageDetails(selectedMessage.id, cat, imp, note)
                onSelectMessage(null)
            },
            onCreateReminder = {
                onCreateReminderFromMessage(selectedMessage)
                onSelectMessage(null)
            },
            onDismissSuggestion = {
                onDismissSuggestion(selectedMessage)
                onSelectMessage(null)
            },
            onDelete = {
                onDeleteMessage(selectedMessage.id)
                onSelectMessage(null)
            }
        )
    }
}

@Composable
private fun MessageIntelligenceCard(
    msg: IntelligenceMessage,
    onClick: () -> Unit,
    onToggleStar: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("message_card_${msg.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    PriorityIndicatorDot(msg.urgency)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = msg.sender,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SourceBadge(msg.source)
                    IconButton(onClick = onToggleStar, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (msg.starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Mark important",
                            tint = if (msg.starred) AmberAlert else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = msg.aiSummary ?: msg.messageContent,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryPill(msg.category)
                if (msg.extractedTasks.isNotEmpty()) {
                    Surface(
                        color = ElectricCyan.copy(alpha = 0.12f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "${msg.extractedTasks.size} TASK(S)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (!msg.extractedDeadlineIso.isNullOrBlank()) {
                    Surface(
                        color = AmberAlert.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = msg.extractedDeadlineIso.take(10),
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberAlert,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageDetailBottomSheet(
    message: IntelligenceMessage,
    onDismiss: () -> Unit,
    onToggleStar: () -> Unit,
    onArchive: () -> Unit,
    onSaveEdits: (category: String, importance: String, note: String) -> Unit,
    onCreateReminder: () -> Unit,
    onDismissSuggestion: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember(message.id) { mutableStateOf(message.category) }
    var importance by remember(message.id) { mutableStateOf(message.importance) }
    var note by remember(message.id) { mutableStateOf(message.personalNote.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(message.sender, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${message.source.uppercase()} • ${message.receivedAtIso}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleStar) {
                    Icon(
                        imageVector = if (message.starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Mark important",
                        tint = if (message.starred) AmberAlert else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Original Message", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(message.messageContent, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (!message.aiSummary.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("AI Executive Summary", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(message.aiSummary, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        val pct = (message.aiConfidence * 100).roundToInt()
                        Text("AI Confidence: $pct% • Deadline: ${message.deadlineType}", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { message.aiConfidence.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (message.extractedTasks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Extracted Tasks", style = MaterialTheme.typography.titleSmall)
                    message.extractedTasks.forEach { task ->
                        Text("• $task", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (!message.extractedDeadlineIso.isNullOrBlank()) {
                Text(
                    text = "Extracted Deadline: ${message.extractedDeadlineIso} (${message.deadlineType})",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberAlert
                )
            }

            Text("Correct AI Classification", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IntelligenceMessage.VALID_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IntelligenceMessage.VALID_LEVELS.forEach { lvl ->
                    FilterChip(
                        selected = importance == lvl,
                        onClick = { importance = lvl },
                        label = { Text("Imp: $lvl") }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Personal Note") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCreateReminder,
                    modifier = Modifier.weight(1f).testTag("detail_create_reminder_btn")
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create Reminder")
                }
                OutlinedButton(
                    onClick = { onSaveEdits(category, importance, note) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Changes")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onArchive) {
                    Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Archive")
                }
                if (message.requiresReminder && !message.dismissedSuggestion) {
                    TextButton(onClick = onDismissSuggestion) {
                        Text("Dismiss AI Suggestion")
                    }
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
