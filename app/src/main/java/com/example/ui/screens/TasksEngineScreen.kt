package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.WardTheme
import com.example.viewmodel.ChartTab
import com.example.viewmodel.WardLiveData

@Composable
fun TasksEngineScreen(
    data: WardLiveData,
    onOpenPatient: (String, ChartTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = WardTheme.clinical
    val rxPending = remember(data.orders) { data.orders.filter { it.status == "PENDING_PHARMACY" } }
    val marDue = remember(data.mar) { data.mar.filter { it.status == "DUE" || it.status == "OVERDUE" } }
    val techOpen = remember(data.tasks) { data.tasks.filter { it.status != "COMPLETED" } }
    val critLabs = remember(data.labs) { data.labs.filter { it.status != "NORMAL" && !it.acknowledged } }
    val patientMap = remember(data.patients) { data.patients.associateBy { it.id } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Closed-Loop Task & Alert Queues", style = MaterialTheme.typography.headlineSmall)
            Text("Every order routes live between Doctors, Pharmacy, Nursing, and Paramedic/Tech teams.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Rx Queue", rxPending.size.toString(), c.pharmacistAccent, Icons.Rounded.Medication, Modifier.weight(1f))
                KpiTile("MAR Due", marDue.size.toString(), c.nurseAccent, Icons.Rounded.HealthAndSafety, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Tech Queue", techOpen.size.toString(), c.paramedicAccent, Icons.Rounded.LocalShipping, Modifier.weight(1f))
                KpiTile("Lab Alerts", critLabs.size.toString(), if (critLabs.isNotEmpty()) c.critical else c.stable, Icons.Rounded.Science, Modifier.weight(1f))
            }
        }

        if (rxPending.isEmpty() && marDue.isEmpty() && techOpen.isEmpty() && critLabs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "All queues are clear",
                    subtitle = "No pending medication verifications, due MAR items, dispatch tasks, or unacknowledged lab alerts.",
                    icon = Icons.Rounded.TaskAlt
                )
            }
        } else {
            items(rxPending, key = { "rx_${it.id}" }) { o ->
                val pt = patientMap[o.patientId]
                QueueRow("Pharmacy Review", o.title, pt?.let { "Bed ${it.bedNumber} · ${it.fullName}" } ?: o.details, Priority.safeValueOf(o.priority)) {
                    pt?.let { onOpenPatient(it.id, ChartTab.ORDERS) }
                }
            }
            items(marDue, key = { "mar_${it.id}" }) { m ->
                val pt = patientMap[m.patientId]
                QueueRow("Nurse MAR", m.title, pt?.let { "Bed ${it.bedNumber} · ${it.fullName}" } ?: m.details, Priority.safeValueOf(m.priority)) {
                    pt?.let { onOpenPatient(it.id, ChartTab.MAR) }
                }
            }
            items(techOpen, key = { "t_${it.id}" }) { t ->
                val pt = patientMap[t.patientId]
                QueueRow("Dispatch (${t.category})", t.title, t.details, Priority.safeValueOf(t.priority)) {
                    pt?.let { onOpenPatient(it.id, ChartTab.OVERVIEW_AI) }
                }
            }
            items(critLabs, key = { "l_${it.id}" }) { l ->
                val pt = patientMap[l.patientId]
                QueueRow("Lab ${l.status}", "${l.title}: ${l.details}", pt?.let { "Bed ${it.bedNumber} · ${it.fullName}" } ?: l.category, if (l.status == "CRITICAL") Priority.STAT else Priority.URGENT) {
                    pt?.let { onOpenPatient(it.id, ChartTab.RESULTS) }
                }
            }
        }
    }
}

@Composable
private fun QueueRow(queueLabel: String, title: String, subtitle: String, priority: Priority, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WardTheme.clinical.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PriorityTag(priority)
            Column(modifier = Modifier.weight(1f)) {
                Text(queueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Open")
        }
    }
}
