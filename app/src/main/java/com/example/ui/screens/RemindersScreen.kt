package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.SmartReminder
import com.example.ui.components.CategoryPill
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.PriorityIndicatorDot
import com.example.ui.theme.LocalEyraStrings
import com.example.ui.theme.SoftViolet

@Composable
fun RemindersScreen(
    isDemoMode: Boolean,
    reminders: List<SmartReminder>,
    initialTitleForCreate: String? = null,
    initialMessageIdForCreate: String? = null,
    onClearCreateSeed: () -> Unit = {},
    onExitDemo: () -> Unit,
    onCreateReminder: (title: String, desc: String, category: String, priority: String, dueAtMillis: Long, recurrence: String, messageId: String?) -> Unit,
    onApproveSuggested: (SmartReminder) -> Unit,
    onComplete: (SmartReminder) -> Unit,
    onSnooze: (SmartReminder, Long) -> Unit,
    onDismiss: (SmartReminder) -> Unit,
    onDelete: (String) -> Unit
) {
    val strings = LocalEyraStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember(initialTitleForCreate) {
        mutableStateOf(!initialTitleForCreate.isNullOrBlank())
    }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val now = System.currentTimeMillis()
    val upcoming = remember(reminders, now) {
        reminders.filter { it.status in listOf("upcoming", "snoozed") && it.dueAtMillis >= now }
    }
    val suggested = remember(reminders) {
        reminders.filter { it.status == "suggested" }
    }
    val overdue = remember(reminders, now) {
        reminders.filter { it.status in listOf("upcoming", "snoozed") && it.dueAtMillis < now }
    }
    val completed = remember(reminders) {
        reminders.filter { it.status in listOf("completed", "dismissed") }
    }

    val displayed = when (selectedTab) {
        0 -> upcoming
        1 -> suggested
        2 -> overdue
        else -> completed
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("reminders_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.newReminder)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
            ) {
                if (isDemoMode) {
                    DemoModeBanner(
                        onExitDemo = onExitDemo,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("${strings.upcomingTab} (${upcoming.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${strings.suggestedTab} (${suggested.size})") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("${strings.overdueTab} (${overdue.size})") })
                    Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(strings.completedTab) })
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (displayed.isEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.emptyReminders,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(displayed, key = { it.id }) { reminder ->
                            ReminderCard(
                                reminder = reminder,
                                onApprove = { onApproveSuggested(reminder) },
                                onComplete = { onComplete(reminder) },
                                onSnoozeHour = { onSnooze(reminder, 3600_000L) },
                                onDismiss = { onDismiss(reminder) },
                                onRequestDelete = { pendingDeleteId = reminder.id }
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateReminderDialog(
            initialTitle = initialTitleForCreate.orEmpty(),
            onDismiss = {
                showCreateDialog = false
                onClearCreateSeed()
            },
            onConfirm = { title, desc, cat, prio, dueMillis, rec ->
                onCreateReminder(title, desc, cat, prio, dueMillis, rec, initialMessageIdForCreate)
                showCreateDialog = false
                onClearCreateSeed()
            }
        )
    }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete Reminder?") },
            text = { Text("This will cancel the scheduled alarm and remove this reminder.") },
            confirmButton = {
                Button(onClick = {
                    onDelete(pendingDeleteId!!)
                    pendingDeleteId = null
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ReminderCard(
    reminder: SmartReminder,
    onApprove: () -> Unit,
    onComplete: () -> Unit,
    onSnoozeHour: () -> Unit,
    onDismiss: () -> Unit,
    onRequestDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            1.dp,
            if (reminder.status == "suggested") SoftViolet.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    PriorityIndicatorDot(reminder.priority)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(reminder.title, style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = onRequestDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete reminder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (!reminder.description.isNullOrBlank()) {
                Text(
                    text = reminder.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryPill(reminder.category)
                Text(
                    text = "Due: ${reminder.dueAtIso.take(16)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (reminder.recurrence != "none") {
                    Text(
                        text = "• ${reminder.recurrence.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftViolet
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (reminder.status == "suggested") {
                    Button(onClick = onApprove, modifier = Modifier.testTag("approve_reminder_${reminder.id}")) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Approve & Schedule")
                    }
                    OutlinedButton(onClick = onDismiss) {
                        Text("Dismiss")
                    }
                } else if (reminder.status in listOf("upcoming", "snoozed")) {
                    Button(onClick = onComplete, modifier = Modifier.testTag("complete_reminder_${reminder.id}")) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Done")
                    }
                    OutlinedButton(onClick = onSnoozeHour) {
                        Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Snooze 1h")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateReminderDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, category: String, priority: String, dueMillis: Long, recurrence: String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("academic") }
    var priority by remember { mutableStateOf("high") }
    var recurrence by remember { mutableStateOf("none") }
    var delayHours by remember { mutableLongStateOf(2L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Smart Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_reminder_title")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmartReminder.VALID_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Text("Priority & Schedule", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("high", "medium", "low").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.uppercase()) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1L to "In 1h", 2L to "In 2h", 24L to "Tomorrow", 72L to "In 3 days").forEach { (hrs, lbl) ->
                        FilterChip(selected = delayHours == hrs, onClick = { delayHours = hrs }, label = { Text(lbl) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmartReminder.VALID_RECURRENCE.forEach { rec ->
                        FilterChip(selected = recurrence == rec, onClick = { recurrence = rec }, label = { Text("Repeat: $rec") })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val due = System.currentTimeMillis() + delayHours * 3600_000L
                    onConfirm(title, description, category, priority, due, recurrence)
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("create_reminder_save_btn")
            ) {
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
