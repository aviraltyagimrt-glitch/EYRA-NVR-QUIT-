package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.IntelligenceMessage
import com.example.data.model.OpportunityItem
import com.example.data.model.SmartReminder
import com.example.data.model.UiState
import com.example.ui.components.CategoryPill
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.PriorityIndicatorDot
import com.example.ui.components.SourceBadge
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CrimsonUrgent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.LocalEyraStrings
import com.example.ui.theme.SoftViolet
import java.util.Calendar

@Composable
fun HomeDashboardScreen(
    displayName: String,
    isDemoMode: Boolean,
    unsyncedCount: Int,
    messages: List<IntelligenceMessage>,
    reminders: List<SmartReminder>,
    opportunities: List<OpportunityItem>,
    dailyBriefingState: UiState<String>,
    isProcessing: Boolean,
    onExitDemo: () -> Unit,
    onOpenIngestDialog: () -> Unit,
    onSyncCaptured: () -> Unit,
    onRefreshBriefing: () -> Unit,
    onOpenMessage: (IntelligenceMessage) -> Unit,
    onViewAllMessages: () -> Unit,
    onViewAllReminders: () -> Unit,
    onViewAllOpportunities: () -> Unit,
    onOpenConnectedApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onApproveReminder: (SmartReminder) -> Unit
) {
    val strings = LocalEyraStrings.current
    val greeting = remember(strings) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> strings.greetingMorning
            hour < 17 -> strings.greetingAfternoon
            else -> strings.greetingEvening
        }
    }

    val importantMessages = remember(messages) {
        messages.filter { !it.archived && (it.importance == "high" || it.urgency == "high" || it.starred) }
    }
    val urgentCount = remember(messages) {
        messages.count { !it.archived && it.urgency == "high" }
    }
    val pendingTasks = remember(messages) {
        messages.filter { !it.archived && it.extractedTasks.isNotEmpty() }
    }
    val upcomingDeadlines = remember(messages, reminders) {
        val msgDeadlines = messages.filter { !it.archived && !it.extractedDeadlineIso.isNullOrBlank() }
        val remDeadlines = reminders.filter { it.status in listOf("upcoming", "suggested", "snoozed") }
        msgDeadlines.size + remDeadlines.size
    }
    val pendingCommitments = remember(messages) {
        messages.filter { !it.archived && it.deadlineType in listOf("suggested", "uncertain") }
    }
    val suggestedReminders = remember(reminders) {
        reminders.filter { it.status == "suggested" }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_eyra_launcher),
                            contentDescription = "EYRA Logo",
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "$greeting, ${displayName.substringBefore(" ")}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "EYRA Executive Intelligence",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenConnectedApps,
                            modifier = Modifier.testTag("home_connected_apps_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = strings.connectedAppsTitle,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_profile_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = strings.settingsTitle,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (isDemoMode) {
                item { DemoModeBanner(onExitDemo = onExitDemo) }
            }

            // Main Intelligence Hero Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.intelligenceBriefing,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (isProcessing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricTile(
                                    value = importantMessages.size.toString(),
                                    label = strings.importantMsgsCount,
                                    accent = ElectricCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    value = pendingTasks.sumOf { it.extractedTasks.size }.toString(),
                                    label = strings.pendingTasksCount,
                                    accent = SoftViolet,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    value = upcomingDeadlines.toString(),
                                    label = strings.upcomingDeadlinesCount,
                                    accent = AmberAlert,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    value = urgentCount.toString(),
                                    label = strings.urgentAlertsCount,
                                    accent = CrimsonUrgent,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onOpenIngestDialog,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_analyze_msg_btn")
                                ) {
                                    Icon(
                                        Icons.Default.AddCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.analyzeNow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                FilledTonalButton(
                                    onClick = onSyncCaptured,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_sync_captured_btn")
                                ) {
                                    Icon(
                                        Icons.Default.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (unsyncedCount > 0) "${strings.syncNotifications} ($unsyncedCount)" else strings.syncNotifications,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Daily Summary Section
            item {
                SectionHeader(
                    title = strings.aiDailySummary,
                    actionLabel = strings.generateBriefing,
                    onAction = onRefreshBriefing
                )
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        when (dailyBriefingState) {
                            is UiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Synthesizing executive briefing with Gemini...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = dailyBriefingState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            is UiState.Success -> {
                                val text = dailyBriefingState.data
                                if (text.isBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Tap '${strings.generateBriefing}' to synthesize today's signals, tasks, and deadlines.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = onRefreshBriefing) {
                                            Icon(Icons.Default.Refresh, contentDescription = strings.generateBriefing)
                                        }
                                    }
                                } else {
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Suggested Reminders awaiting user approval
            if (suggestedReminders.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "AI Suggested Reminders (${suggestedReminders.size})",
                        actionLabel = strings.viewAll,
                        onAction = onViewAllReminders
                    )
                }
                items(suggestedReminders.take(2), key = { "sug_${it.id}" }) { reminder ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                        border = BorderStroke(1.dp, SoftViolet.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reminder.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Due: ${reminder.dueAtIso}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(onClick = { onApproveReminder(reminder) }) {
                                Text("Approve")
                            }
                        }
                    }
                }
            }

            // A. Important Messages
            item {
                SectionHeader(
                    title = strings.importantMessages,
                    actionLabel = strings.viewAll,
                    onAction = onViewAllMessages
                )
            }
            if (importantMessages.isEmpty()) {
                item {
                    EmptySectionCard("No high-priority messages yet.")
                }
            } else {
                items(importantMessages.take(3), key = { "imp_${it.id}" }) { msg ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMessage(msg) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PriorityIndicatorDot(msg.urgency)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = msg.sender,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                SourceBadge(msg.source)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = msg.aiSummary ?: msg.messageContent,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CategoryPill(msg.category)
                                if (!msg.extractedDeadlineIso.isNullOrBlank()) {
                                    Surface(
                                        color = AmberAlert.copy(alpha = 0.14f),
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = "DUE: ${msg.extractedDeadlineIso.take(16)}",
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
            }

            // B. Today's Tasks & C. Upcoming Deadlines
            item {
                SectionHeader(
                    title = "${strings.todaysTasks} & ${strings.upcomingDeadlines}",
                    actionLabel = strings.viewAll,
                    onAction = onViewAllReminders
                )
                val activeReminders = reminders.filter { it.status in listOf("upcoming", "snoozed") }
                if (activeReminders.isEmpty() && pendingTasks.isEmpty()) {
                    EmptySectionCard("No active tasks or deadlines scheduled.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeReminders.take(3).forEach { rem ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Event, contentDescription = null, tint = ElectricCyan)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rem.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${rem.category.uppercase()} • ${rem.dueAtIso.take(16)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    PriorityIndicatorDot(rem.priority)
                                }
                            }
                        }
                        pendingTasks.take(2).forEach { msg ->
                            msg.extractedTasks.take(1).forEach { taskText ->
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.clickable { onOpenMessage(msg) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircleOutline, contentDescription = null, tint = EmeraldPulse)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(taskText, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "From ${msg.sender} (${msg.source})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // D. Recent Opportunities
            item {
                SectionHeader(
                    title = strings.recentOpportunities,
                    actionLabel = strings.viewAll,
                    onAction = onViewAllOpportunities
                )
                val activeOpps = opportunities.filter { it.status != "dismissed" }
                if (activeOpps.isEmpty()) {
                    EmptySectionCard("No hackathons, internships, or scholarships detected yet.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeOpps.take(2).forEach { opp ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.dp, SoftViolet.copy(alpha = 0.45f)),
                                modifier = Modifier.clickable { onViewAllOpportunities() }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = SoftViolet)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(opp.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${opp.organization} • ${opp.opportunityType.uppercase()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // E. Pending Commitments (Uncertain / Tentative Dates)
            if (pendingCommitments.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.pendingCommitments,
                        actionLabel = strings.viewAll,
                        onAction = onViewAllMessages
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pendingCommitments.take(2).forEach { msg ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.clickable { onOpenMessage(msg) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AmberAlert)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(msg.sender, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = msg.aiSummary ?: msg.messageContent,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MetricTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun EmptySectionCard(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}
