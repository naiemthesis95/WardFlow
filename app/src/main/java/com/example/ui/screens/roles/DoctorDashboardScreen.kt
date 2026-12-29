package com.example.ui.screens.roles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
fun DoctorDashboardScreen(
    data: WardLiveData,
    onOpenPatient: (String, ChartTab) -> Unit,
    onAddPatient: () -> Unit,
    onAcknowledgeLab: (ClinicalDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = WardTheme.clinical
    val sortedPatients = remember(data.patients, data.vitals) {
        data.patients.sortedByDescending { it.latestNews2(data.vitals)?.total ?: -1 }
    }
    val pendingLabs = remember(data.labs) { data.labs.filter { it.status != "NORMAL" && !it.acknowledged } }
    val rxFlags = remember(data.orders) {
        data.orders.filter { it.status == "NEEDS_CLARIFICATION" || it.status == "FLAGGED_INTERACTION" }
    }
    val patientMap = remember(data.patients) { data.patients.associateBy { it.id } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Doctor / Resident Workspace", style = MaterialTheme.typography.headlineSmall)
                    Text("Ward round checklist, pending abnormal results & AI case summaries.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = onAddPatient, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Admit")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Patients", data.patients.size.toString(), c.doctorAccent, Icons.Rounded.Bed, Modifier.weight(1f))
                KpiTile("Crit/Abn Labs", pendingLabs.size.toString(), if (pendingLabs.isNotEmpty()) c.critical else c.stable, Icons.Rounded.Science, Modifier.weight(1f))
                KpiTile("Rx Flags", rxFlags.size.toString(), if (rxFlags.isNotEmpty()) c.urgent else c.stable, Icons.Rounded.Flag, Modifier.weight(1f))
            }
        }

        if (rxFlags.isNotEmpty()) {
            item { Text("Pharmacy Flags & Clarifications", style = MaterialTheme.typography.titleMedium, color = c.critical) }
            items(rxFlags, key = { it.id }) { order ->
                val pt = patientMap[order.patientId]
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = pt != null) { pt?.let { onOpenPatient(it.id, ChartTab.ORDERS) } },
                    shape = RoundedCornerShape(12.dp), color = c.criticalContainer.copy(alpha = 0.45f), border = BorderStroke(1.dp, c.critical.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${order.title} · ${pt?.let { "Bed ${it.bedNumber} ${it.fullName}" } ?: ""}", style = MaterialTheme.typography.titleSmall)
                        Text(order.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (pendingLabs.isNotEmpty()) {
            item { Text("Pending Abnormal / Critical Results", style = MaterialTheme.typography.titleMedium) }
            items(pendingLabs, key = { it.id }) { lab ->
                val pt = patientMap[lab.patientId]
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (lab.status == "CRITICAL") c.critical else c.urgent.copy(alpha = 0.5f))) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${lab.title}: ${lab.details} (${lab.status})", style = MaterialTheme.typography.titleSmall)
                            Text(pt?.let { "Bed ${it.bedNumber} · ${it.fullName}" } ?: lab.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { onAcknowledgeLab(lab) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Ack") }
                    }
                }
            }
        }

        item { Text("Ward Round List (Sorted by Acuity)", style = MaterialTheme.typography.titleMedium) }
        if (sortedPatients.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No active inpatients",
                    subtitle = "Add your first patient to start ward rounds, SOAP notes, CPOE orders, SBAR handovers, and AI case summaries.",
                    icon = Icons.Rounded.MedicalServices,
                    actionLabel = "Add New Patient",
                    onAction = onAddPatient
                )
            }
        } else {
            items(sortedPatients, key = { it.id }) { p ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Bed ${p.bedNumber} · ${p.fullName}", style = MaterialTheme.typography.titleSmall)
                                Text(p.primaryDiagnosis.ifBlank { "No diagnosis entered" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            News2Badge(p.latestNews2(data.vitals), compact = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(onClick = { onOpenPatient(p.id, ChartTab.OVERVIEW_AI) }, label = { Text("AI Sum") }, modifier = Modifier.heightIn(min = 48.dp))
                            AssistChip(onClick = { onOpenPatient(p.id, ChartTab.NOTES) }, label = { Text("SOAP") }, modifier = Modifier.heightIn(min = 48.dp))
                            AssistChip(onClick = { onOpenPatient(p.id, ChartTab.ORDERS) }, label = { Text("Orders") }, modifier = Modifier.heightIn(min = 48.dp))
                            AssistChip(onClick = { onOpenPatient(p.id, ChartTab.SBAR) }, label = { Text("SBAR") }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                }
            }
        }
    }
}
