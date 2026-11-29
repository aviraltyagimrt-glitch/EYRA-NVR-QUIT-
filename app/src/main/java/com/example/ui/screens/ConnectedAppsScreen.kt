package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ingestion.NotificationPermissionHelper
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.LocalEyraStrings
import com.example.ui.theme.SoftViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectedAppsScreen(
    enabledSources: Set<String>,
    monitoringPaused: Boolean,
    onToggleSource: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalEyraStrings.current

    var listenerEnabled by remember {
        mutableStateOf(NotificationPermissionHelper.isNotificationListenerEnabled(context))
    }
    var calendarGranted by remember {
        mutableStateOf(NotificationPermissionHelper.isCalendarReadGranted(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = NotificationPermissionHelper.isNotificationListenerEnabled(context)
                calendarGranted = NotificationPermissionHelper.isCalendarReadGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val calendarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        calendarGranted = granted
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.connectedAppsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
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
                item {
                    Text(
                        text = "EYRA truthfully reflects each integration's active Android permissions and supported scope.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    IntegrationCard(
                        icon = Icons.Default.ChatBubble,
                        accent = EmeraldPulse,
                        title = "WhatsApp Personal",
                        method = "Android NotificationListenerService",
                        statusText = when {
                            monitoringPaused -> "Paused globally"
                            !listenerEnabled -> "Permission Required (Notification Access)"
                            "whatsapp" in enabledSources -> "Connected (Incoming notification previews)"
                            else -> "Disabled by user"
                        },
                        isConnected = !monitoringPaused && listenerEnabled && "whatsapp" in enabledSources,
                        description = "Captures incoming single & grouped WhatsApp notification previews. Does not access historical encrypted chat databases.",
                        toggleEnabled = "whatsapp" in enabledSources,
                        onToggle = { onToggleSource("whatsapp", it) },
                        actionLabel = if (!listenerEnabled) "Enable Notification Access" else "Review Android Settings",
                        onAction = { NotificationPermissionHelper.openNotificationListenerSettings(context) },
                        testTag = "connect_whatsapp_btn"
                    )
                }

                item {
                    IntegrationCard(
                        icon = Icons.Default.Email,
                        accent = Color(0xFFEF4444),
                        title = "Gmail",
                        method = "Notification Listener (Gmail REST OAuth optional)",
                        statusText = when {
                            monitoringPaused -> "Paused globally"
                            !listenerEnabled -> "Permission Required (Notification Access)"
                            "gmail" in enabledSources -> "Connected via Notification Previews"
                            else -> "Disabled by user"
                        },
                        isConnected = !monitoringPaused && listenerEnabled && "gmail" in enabledSources,
                        description = "Reads incoming Gmail notification headers & snippets. Full Gmail API OAuth inbox sync is not configured in this build.",
                        toggleEnabled = "gmail" in enabledSources,
                        onToggle = { onToggleSource("gmail", it) },
                        actionLabel = "Notification Settings",
                        onAction = { NotificationPermissionHelper.openNotificationListenerSettings(context) },
                        testTag = "connect_gmail_btn"
                    )
                }

                item {
                    IntegrationCard(
                        icon = Icons.Default.Sms,
                        accent = ElectricCyan,
                        title = "Android SMS",
                        method = "Play-Compliant NotificationListenerService",
                        statusText = when {
                            monitoringPaused -> "Paused globally"
                            !listenerEnabled -> "Permission Required (Notification Access)"
                            "sms" in enabledSources -> "Connected (Incoming SMS alerts)"
                            else -> "Disabled by user"
                        },
                        isConnected = !monitoringPaused && listenerEnabled && "sms" in enabledSources,
                        description = "Captures bank alerts, OTP deadlines, and appointment SMS via incoming notifications without requesting restricted READ_SMS permissions.",
                        toggleEnabled = "sms" in enabledSources,
                        onToggle = { onToggleSource("sms", it) },
                        actionLabel = "Notification Settings",
                        onAction = { NotificationPermissionHelper.openNotificationListenerSettings(context) },
                        testTag = "connect_sms_btn"
                    )
                }

                item {
                    IntegrationCard(
                        icon = Icons.Default.PhotoCamera,
                        accent = SoftViolet,
                        title = "Instagram",
                        method = "Notification Previews Only",
                        statusText = when {
                            monitoringPaused -> "Paused globally"
                            !listenerEnabled -> "Permission Required (Notification Access)"
                            "instagram" in enabledSources -> "Connected (Notification Previews Only)"
                            else -> "Disabled by user"
                        },
                        isConnected = !monitoringPaused && listenerEnabled && "instagram" in enabledSources,
                        description = "Processes public alert notifications and event/hackathon mentions when previewed. Private Instagram DMs are never scraped.",
                        toggleEnabled = "instagram" in enabledSources,
                        onToggle = { onToggleSource("instagram", it) },
                        actionLabel = "Notification Settings",
                        onAction = { NotificationPermissionHelper.openNotificationListenerSettings(context) },
                        testTag = "connect_instagram_btn"
                    )
                }

                item {
                    IntegrationCard(
                        icon = Icons.Default.CalendarMonth,
                        accent = AmberAlert,
                        title = "Google Calendar",
                        method = "Android Calendar Provider & Intent",
                        statusText = if (calendarGranted) "Connected (Read Permission Granted)" else "Not Configured (Tap to grant or export)",
                        isConnected = calendarGranted,
                        description = "Allows reading device calendar availability and exporting approved EYRA deadlines directly to your calendar.",
                        toggleEnabled = calendarGranted,
                        onToggle = {
                            if (!calendarGranted) calendarLauncher.launch(Manifest.permission.READ_CALENDAR)
                        },
                        actionLabel = if (!calendarGranted) "Grant Calendar Permission" else "Create Calendar Event",
                        onAction = {
                            if (!calendarGranted) {
                                calendarLauncher.launch(Manifest.permission.READ_CALENDAR)
                            } else {
                                val calIntent = Intent(Intent.ACTION_INSERT).apply {
                                    data = CalendarContract.Events.CONTENT_URI
                                    putExtra(CalendarContract.Events.TITLE, "EYRA Scheduled Task")
                                }
                                runCatching { context.startActivity(calIntent) }
                            }
                        },
                        testTag = "connect_calendar_btn"
                    )
                }
            }
        }
    }
}

@Composable
private fun IntegrationCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    method: String,
    statusText: String,
    isConnected: Boolean,
    description: String,
    toggleEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isConnected) EmeraldPulse.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(method, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(checked = toggleEnabled, onCheckedChange = onToggle)
            }

            Surface(
                color = (if (isConnected) EmeraldPulse else AmberAlert).copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isConnected) EmeraldPulse else AmberAlert,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onAction,
                modifier = Modifier.testTag(testTag)
            ) {
                Text(actionLabel)
            }
        }
    }
}
