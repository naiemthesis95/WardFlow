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
fun NurseDashboardScreen(
    data: WardLiveData,
    onOpenPatient: (String, ChartTab) -> Unit,
    onUpdateMar: (ClinicalDoc, MarStatus, String, String) -> Unit,
    onAddPatient: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = WardTheme.clinical
    val patientMap = remember(data.patients) { data.patients.associateBy { it.id } }
    val highNews = remember(data.patients, data.vitals) {
        data.patients.filter { (it.latestNews2(data.vitals)?.total ?: 0) >= 5 }
    }
    val dueMar = remember(data.mar) {
        data.mar.filter { it.status == "DUE" || it.status == "OVERDUE" }
    }

    var dualTarget by remember { mutableStateOf<ClinicalDoc?>(null) }
    var witness by remember { mutableStateOf("") }

    dualTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { dualTarget = null; witness = "" },
            title = { Text("High-Alert Dual Sign-Off") },
            text = { OutlinedTextField(witness, { witness = it }, label = { Text("Second Clinician Sign-Off *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = { onUpdateMar(item, MarStatus.GIVEN, "", witness.trim()); dualTarget = null; witness = "" }, enabled = witness.isNotBlank()) { Text("Sign & Give") }
            },
            dismissButton = { TextButton(onClick = { dualTarget = null; witness = "" }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Nursing Workspace", style = MaterialTheme.typography.headlineSmall)
            Text("Bedside vitals & NEWS2 watchlist, Medication Administration Record (MAR), and I/O care logs.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("Patients", data.patients.size.toString(), c.nurseAccent, Icons.Rounded.Bed, Modifier.weight(1f))
                KpiTile("NEWS2 ≥ 5", highNews.size.toString(), if (highNews.isNotEmpty()) c.critical else c.stable, Icons.Rounded.Warning, Modifier.weight(1f))
                KpiTile("MAR Due", dueMar.size.toString(), c.nurseAccent, Icons.Rounded.Medication, Modifier.weight(1f))
            }
        }

        if (highNews.isNotEmpty()) {
            item { Text("Escalation Watchlist (NEWS2 ≥ 5)", style = MaterialTheme.typography.titleMedium, color = c.critical) }
            items(highNews, key = { it.id }) { p ->
                Surface(shape = RoundedCornerShape(12.dp), color = c.criticalContainer.copy(alpha = 0.45f), border = BorderStroke(1.dp, c.critical.copy(alpha = 0.5f))) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bed ${p.bedNumber} · ${p.fullName}", style = MaterialTheme.typography.titleSmall)
                            News2Badge(p.latestNews2(data.vitals), compact = true)
                        }
                        Button(onClick = { onOpenPatient(p.id, ChartTab.VITALS_IO) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Vitals") }
                    }
                }
            }
        }

        item { Text("Due Medications (MAR)", style = MaterialTheme.typography.titleMedium) }
        if (dueMar.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No medications due right now",
                    subtitle = "Verified medication orders appear here automatically for bedside administration.",
                    icon = Icons.Rounded.HealthAndSafety,
                    actionLabel = if (data.patients.isEmpty()) "Add New Patient" else null,
                    onAction = if (data.patients.isEmpty()) onAddPatient else null
                )
            }
        } else {
            items(dueMar, key = { it.id }) { item ->
                val pt = patientMap[item.patientId]
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (item.flagged) c.critical.copy(alpha = 0.5f) else c.cardBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(pt?.let { "Bed ${it.bedNumber} · ${it.fullName}" } ?: "Patient", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            if (item.flagged) StatusPill("HIGH-ALERT", c.criticalContainer, c.critical)
                        }
                        Text("${item.title} · ${item.details}", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { if (item.flagged) dualTarget = item else onUpdateMar(item, MarStatus.GIVEN, "", "") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Give") }
                            OutlinedButton(onClick = { onUpdateMar(item, MarStatus.HELD, "Held at bedside", "") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Hold") }
                            TextButton(onClick = { pt?.let { onOpenPatient(it.id, ChartTab.MAR) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Chart") }
                        }
                    }
                }
            }
        }

        if (data.patients.isNotEmpty()) {
            item { Text("Quick Bedside Actions", style = MaterialTheme.typography.titleMedium) }
            items(data.patients, key = { "n_${it.id}" }) { p ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bed ${p.bedNumber} · ${p.fullName}", style = MaterialTheme.typography.titleSmall)
                            News2Badge(p.latestNews2(data.vitals), compact = true)
                        }
                        AssistChip(onClick = { onOpenPatient(p.id, ChartTab.VITALS_IO) }, label = { Text("Vitals / I/O") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
        }
    }
}
