package com.example.ui.screens.roles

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
fun PharmacistDashboardScreen(
    data: WardLiveData,
    onApproveRx: (ClinicalDoc) -> Unit,
    onFlagRx: (ClinicalDoc, OrderStatus, String) -> Unit,
    onOpenPatient: (String, ChartTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = WardTheme.clinical
    val patientMap = remember(data.patients) { data.patients.associateBy { it.id } }
    val pendingQueue = remember(data.orders) { data.orders.filter { it.status == "PENDING_PHARMACY" } }
    val renalPatients = remember(data.patients) { data.patients.filter { (it.egfr.toIntOrNull() ?: 999) < 50 } }
    val antibiotics = remember(data.orders) { data.orders.filter { it.extraD.contains("ANTIBIOTIC") && it.status != "DISCONTINUED" } }
    val dischargePatients = remember(data.patients) { data.patients.filter { it.dischargeReady } }

    var flagTarget by remember { mutableStateOf<Pair<ClinicalDoc, OrderStatus>?>(null) }
    var reason by remember { mutableStateOf("") }

    flagTarget?.let { (order, status) ->
        AlertDialog(
            onDismissRequest = { flagTarget = null; reason = "" },
            title = { Text(status.label) },
            text = { OutlinedTextField(reason, { reason = it }, label = { Text("Pharmacist clinical note *") }, minLines = 2, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = { onFlagRx(order, status, reason.trim()); flagTarget = null; reason = "" }, enabled = reason.isNotBlank()) { Text("Send Alert") }
            },
            dismissButton = { TextButton(onClick = { flagTarget = null; reason = "" }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Clinical Pharmacy Workspace", style = MaterialTheme.typography.headlineSmall)
            Text("Prescription verification queue, renal/eGFR dosing review, antimicrobial stewardship & discharge med rec.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Rx Queue", pendingQueue.size.toString(), c.pharmacistAccent, Icons.Rounded.FactCheck, Modifier.weight(1f))
                KpiTile("eGFR < 50", renalPatients.size.toString(), if (renalPatients.isNotEmpty()) c.urgent else c.stable, Icons.Rounded.WaterDrop, Modifier.weight(1f))
                KpiTile("Antibiotics", antibiotics.size.toString(), MaterialTheme.colorScheme.primary, Icons.Rounded.Biotech, Modifier.weight(1f))
            }
        }

        item { Text("Prescription Verification Queue", style = MaterialTheme.typography.titleMedium) }
        if (pendingQueue.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Verification queue is empty",
                    subtitle = "New medication and IV fluid orders placed in any patient chart route here automatically for approval.",
                    icon = Icons.Rounded.Medication
                )
            }
        } else {
            items(pendingQueue, key = { it.id }) { order ->
                val pt = patientMap[order.patientId]
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (order.flagged) c.urgent else c.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PriorityTag(Priority.safeValueOf(order.priority))
                            Text(pt?.let { "Bed ${it.bedNumber} · ${it.fullName}" } ?: "Patient", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            if (pt != null && pt.egfr.isNotBlank()) StatusPill("eGFR ${pt.egfr}", c.urgentContainer, c.urgent)
                        }
                        Text("${order.title} — ${order.details}", style = MaterialTheme.typography.bodyMedium)
                        if (pt != null && pt.allergies.isNotBlank()) AllergyBannerText(pt.allergies, compact = true)
                        if (order.body.isNotBlank()) Text(order.body, style = MaterialTheme.typography.bodySmall, color = c.critical)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { onApproveRx(order) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Approve") }
                            OutlinedButton(onClick = { flagTarget = order to OrderStatus.NEEDS_CLARIFICATION }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Clarify") }
                            OutlinedButton(onClick = { flagTarget = order to OrderStatus.FLAGGED_INTERACTION }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Flag") }
                        }
                    }
                }
            }
        }

        if (renalPatients.isNotEmpty()) {
            item { Text("Renal / eGFR Dose Adjustment Flags", style = MaterialTheme.typography.titleMedium) }
            items(renalPatients, key = { "r_${it.id}" }) { p ->
                Surface(shape = RoundedCornerShape(12.dp), color = c.urgentContainer.copy(alpha = 0.4f), border = BorderStroke(1.dp, c.urgent.copy(alpha = 0.5f))) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bed ${p.bedNumber} · ${p.fullName}", style = MaterialTheme.typography.titleSmall)
                            Text("eGFR ${p.egfr} — Review renally cleared doses", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { onOpenPatient(p.id, ChartTab.ORDERS) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Review") }
                    }
                }
            }
        }

        if (antibiotics.isNotEmpty()) {
            item { Text("Antimicrobial Stewardship Tracker", style = MaterialTheme.typography.titleMedium) }
            items(antibiotics, key = { "abx_${it.id}" }) { order ->
                val pt = patientMap[order.patientId]
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${order.title} (${order.details})", style = MaterialTheme.typography.titleSmall)
                            Text("${pt?.let { "Bed ${it.bedNumber} · ${it.fullName}" } ?: ""} · Review IV-to-PO switch criteria", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (dischargePatients.isNotEmpty()) {
            item { Text("Discharge Medication Reconciliation", style = MaterialTheme.typography.titleMedium) }
            items(dischargePatients, key = { "dc_${it.id}" }) { p ->
                Surface(shape = RoundedCornerShape(12.dp), color = c.stableContainer.copy(alpha = 0.45f), border = BorderStroke(1.dp, c.stable.copy(alpha = 0.5f))) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Bed ${p.bedNumber} · ${p.fullName}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onOpenPatient(p.id, ChartTab.DISCHARGE) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Reconcile") }
                    }
                }
            }
        }
    }
}
