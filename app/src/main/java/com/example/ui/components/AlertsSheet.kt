package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.ClinicalDoc
import com.example.model.Priority
import com.example.ui.theme.WardTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsSheet(
    alerts: List<ClinicalDoc>,
    onDismiss: () -> Unit,
    onAcknowledge: (String) -> Unit,
    onAcknowledgeAll: () -> Unit,
    onOpenPatient: (String) -> Unit
) {
    val c = WardTheme.clinical
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .heightIn(max = 520.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Critical Alerts & Notifications", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (alerts.any { !it.acknowledged }) {
                    TextButton(onClick = onAcknowledgeAll) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ack All")
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
            Spacer(Modifier.height(8.dp))
            if (alerts.isEmpty()) {
                EmptyStateCard(
                    title = "No alerts yet",
                    subtitle = "Critical labs, STAT orders, NEWS2 ≥ 5 escalations, and STAT messages appear here in real time.",
                    icon = Icons.Rounded.NotificationsOff,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    items(alerts, key = { it.id }) { alert ->
                        val prio = Priority.safeValueOf(alert.priority)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = alert.patientId.isNotBlank()) { onOpenPatient(alert.patientId) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (!alert.acknowledged && prio == Priority.STAT) c.critical.copy(alpha = 0.55f) else c.cardBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PriorityTag(prio)
                                    Text(alert.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                    Text(alert.timestampLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(alert.title, style = MaterialTheme.typography.titleSmall)
                                if (alert.body.isNotBlank()) Text(alert.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    if (alert.acknowledged) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.stable, modifier = Modifier.size(15.dp))
                                            Text("Acknowledged", style = MaterialTheme.typography.labelSmall, color = c.stable)
                                        }
                                    } else {
                                        Button(onClick = { onAcknowledge(alert.id) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                                            Text("Acknowledge")
                                        }
                                    }
                                    if (alert.patientId.isNotBlank()) {
                                        TextButton(onClick = { onOpenPatient(alert.patientId) }) { Text("Open Chart") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
