package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.OpportunityItem
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.SourceBadge
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.LocalEyraStrings
import com.example.ui.theme.SoftViolet

@Composable
fun OpportunitiesScreen(
    isDemoMode: Boolean,
    opportunities: List<OpportunityItem>,
    onExitDemo: () -> Unit,
    onUpdateStatus: (id: String, status: String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalEyraStrings.current
    var typeFilter by remember { mutableStateOf("all") }

    val filtered = remember(opportunities, typeFilter) {
        opportunities
            .filter { it.status != "dismissed" }
            .filter { typeFilter == "all" || it.opportunityType == typeFilter }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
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
                Text(
                    text = "Opportunity Radar",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Hackathons, internships, scholarships, and career signals extracted strictly from your messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                val filters = listOf(
                    "all" to "All",
                    "internship" to "Internships",
                    "hackathon" to "Hackathons",
                    "scholarship" to "Scholarships",
                    "job" to "Jobs",
                    "competition" to "Competitions",
                    "workshop" to "Workshops"
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { (key, label) ->
                        FilterChip(
                            selected = typeFilter == key,
                            onClick = { typeFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.emptyOpportunities,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { opp ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, SoftViolet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = SoftViolet.copy(alpha = 0.16f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = SoftViolet, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = opp.opportunityType.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoftViolet
                                        )
                                    }
                                }
                                SourceBadge(opp.sourceApp)
                            }

                            Text(opp.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = opp.organization,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (!opp.description.isNullOrBlank()) {
                                Text(
                                    text = opp.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!opp.eligibility.isNullOrBlank()) {
                                Text(
                                    text = "Eligibility: ${opp.eligibility}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (!opp.deadlineIso.isNullOrBlank()) {
                                Text(
                                    text = "Application Deadline: ${opp.deadlineIso}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberAlert
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!opp.applicationLink.isNullOrBlank()) {
                                    Button(onClick = {
                                        runCatching {
                                            val uri = Uri.parse(opp.applicationLink)
                                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        }
                                    }) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Apply")
                                    }
                                }

                                OutlinedButton(onClick = {
                                    val next = if (opp.status == "saved") "applied" else "saved"
                                    onUpdateStatus(opp.id, next)
                                }) {
                                    Icon(
                                        imageVector = if (opp.status == "applied") Icons.Default.CheckCircle else Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = if (opp.status == "applied") EmeraldPulse else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        when (opp.status) {
                                            "saved" -> "Mark Applied"
                                            "applied" -> "Applied"
                                            else -> "Save"
                                        }
                                    )
                                }

                                TextButton(onClick = { onUpdateStatus(opp.id, "dismissed") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
