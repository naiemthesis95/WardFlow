package com.example.ui.screens.chart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.ClinicalMonoStyle
import com.example.ui.theme.WardTheme

@Composable
fun ChartMarTab(
    marItems: List<ClinicalDoc>,
    onUpdateMar: (ClinicalDoc, MarStatus, String, String) -> Unit
) {
    val c = WardTheme.clinical
    var actionTarget by remember { mutableStateOf<Pair<ClinicalDoc, MarStatus>?>(null) }
    var actionReason by remember { mutableStateOf("") }
    var witnessName by remember { mutableStateOf("") }

    actionTarget?.let { (item, targetStatus) ->
        val needsDual = item.flagged && targetStatus == MarStatus.GIVEN
        val needsReason = targetStatus == MarStatus.HELD || targetStatus == MarStatus.REFUSED
        AlertDialog(
            onDismissRequest = { actionTarget = null; actionReason = ""; witnessName = "" },
            title = {
                Text(if (needsDual) "High-Alert Dual Sign-Off" else "Mark ${targetStatus.label}: ${item.title}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (needsDual) {
                        Text("This medication is flagged High-Alert. Enter the verifying second clinician's name/ID.", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(witnessName, { witnessName = it }, label = { Text("Second Clinician Sign-Off *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    if (needsReason) {
                        OutlinedTextField(actionReason, { actionReason = it }, label = { Text("Reason (${targetStatus.label}) *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMar(item, targetStatus, actionReason.trim(), witnessName.trim())
                        actionTarget = null; actionReason = ""; witnessName = ""
                    },
                    enabled = (!needsDual || witnessName.isNotBlank()) && (!needsReason || actionReason.isNotBlank())
                ) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { actionTarget = null; actionReason = ""; witnessName = "" }) { Text("Cancel") } }
        )
    }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Medication Administration Record (MAR)", style = MaterialTheme.typography.titleLarge)
            Text("Verified medication orders automatically appear here for bedside administration.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (marItems.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "MAR is blank",
                    subtitle = "Place a medication or IV fluid order and approve it as Pharmacist to populate the MAR.",
                    icon = Icons.Rounded.Medication
                )
            }
        } else {
            items(marItems, key = { it.id }) { item ->
                val status = MarStatus.entries.firstOrNull { it.name == item.status } ?: MarStatus.DUE
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (item.flagged) c.critical.copy(alpha = 0.5f) else c.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = status.label,
                                containerColor = when (status) {
                                    MarStatus.GIVEN -> c.stableContainer
                                    MarStatus.OVERDUE -> c.criticalContainer
                                    MarStatus.HELD, MarStatus.REFUSED -> c.urgentContainer
                                    MarStatus.DUE -> MaterialTheme.colorScheme.primaryContainer
                                },
                                contentColor = when (status) {
                                    MarStatus.GIVEN -> c.stable
                                    MarStatus.OVERDUE -> c.critical
                                    MarStatus.HELD, MarStatus.REFUSED -> c.urgent
                                    MarStatus.DUE -> MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                            if (item.flagged) {
                                StatusPill("HIGH-ALERT", c.criticalContainer, c.critical)
                            }
                            Spacer(Modifier.weight(1f))
                            PriorityTag(Priority.safeValueOf(item.priority))
                        }
                        Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        if (item.details.isNotBlank()) Text(item.details, style = MaterialTheme.typography.bodySmall)
                        if (item.body.isNotBlank()) Text("Note: ${item.body}", style = MaterialTheme.typography.bodySmall, color = c.urgent)
                        if (item.extraB.isNotBlank()) Text("Dual sign-off: ${item.extraB}", style = MaterialTheme.typography.bodySmall, color = c.stable)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (item.flagged) actionTarget = item to MarStatus.GIVEN
                                    else onUpdateMar(item, MarStatus.GIVEN, "", "")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Given") }
                            OutlinedButton(
                                onClick = { actionTarget = item to MarStatus.HELD },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Held") }
                            OutlinedButton(
                                onClick = { actionTarget = item to MarStatus.REFUSED },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Refused") }
                        }
                        AuditStampRow(item.signedBy, item.timestampLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun ChartVitalsAndIoTab(
    vitals: List<ClinicalDoc>,
    fluids: List<ClinicalDoc>,
    careLogs: List<ClinicalDoc>,
    onRecordVitals: (Int, Int, Int, Int, Int, Double, AvpuScale, Boolean, String) -> Unit,
    onAddFluid: (Boolean, String, Int, String) -> Unit,
    onAddCareLog: (String, String, String) -> Unit
) {
    val c = WardTheme.clinical
    // 100% blank bedside vitals inputs
    var hrStr by remember { mutableStateOf("") }
    var sbpStr by remember { mutableStateOf("") }
    var dbpStr by remember { mutableStateOf("") }
    var rrStr by remember { mutableStateOf("") }
    var spo2Str by remember { mutableStateOf("") }
    var tempStr by remember { mutableStateOf("") }
    var avpu by remember { mutableStateOf(AvpuScale.ALERT) }
    var onO2 by remember { mutableStateOf(false) }
    var o2Flow by remember { mutableStateOf("") }

    val hr = hrStr.toIntOrNull()
    val sbp = sbpStr.toIntOrNull()
    val dbp = dbpStr.toIntOrNull() ?: 0
    val rr = rrStr.toIntOrNull()
    val spo2 = spo2Str.toIntOrNull()
    val temp = tempStr.toDoubleOrNull()
    val livePreview = if (hr != null && sbp != null && rr != null && spo2 != null && temp != null) {
        calculateNews2(hr, sbp, rr, spo2, temp, avpu, onO2)
    } else null

    // Fluid state (blank)
    var isIntake by remember { mutableStateOf(true) }
    var fluidSource by remember { mutableStateOf("") }
    var fluidVolStr by remember { mutableStateOf("") }
    var fluidNote by remember { mutableStateOf("") }
    val totalIntake = remember(fluids) { fluids.filter { it.category == "INTAKE" }.sumOf { it.extraA.toIntOrNull() ?: 0 } }
    val totalOutput = remember(fluids) { fluids.filter { it.category == "OUTPUT" }.sumOf { it.extraA.toIntOrNull() ?: 0 } }

    // Care log state (blank)
    var careCategory by remember { mutableStateOf("IV Line") }
    var careSite by remember { mutableStateOf("") }
    var careAssessment by remember { mutableStateOf("") }

    // Trend series
    val hrSeries = remember(vitals) { vitals.reversed().mapNotNull { it.extraA.split("|").getOrNull(0)?.toDoubleOrNull() } }
    val spo2Series = remember(vitals) { vitals.reversed().mapNotNull { it.extraA.split("|").getOrNull(4)?.toDoubleOrNull() } }
    val news2Series = remember(vitals) { vitals.reversed().mapNotNull { it.extraD.toDoubleOrNull() } }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Bedside Vitals Entry
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, c.cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Record Bedside Vitals", style = MaterialTheme.typography.titleMedium)
                    Text("All inputs start blank. NEWS2 auto-calculates once HR, SBP, RR, SpO₂, and Temp are entered.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(hrStr, { hrStr = it.filter(Char::isDigit) }, label = { Text("HR (bpm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f).testTag("vitals_hr_input"))
                        OutlinedTextField(sbpStr, { sbpStr = it.filter(Char::isDigit) }, label = { Text("SBP") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(dbpStr, { dbpStr = it.filter(Char::isDigit) }, label = { Text("DBP") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(rrStr, { rrStr = it.filter(Char::isDigit) }, label = { Text("RR (/min)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(spo2Str, { spo2Str = it.filter(Char::isDigit) }, label = { Text("SpO₂ (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(tempStr, { tempStr = it }, label = { Text("Temp °C") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AvpuScale.entries) { scale ->
                            FilterChip(selected = avpu == scale, onClick = { avpu = scale }, label = { Text(scale.label, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = onO2, onCheckedChange = { onO2 = it })
                            Text("Supplemental O₂", style = MaterialTheme.typography.bodySmall)
                        }
                        if (onO2) {
                            OutlinedTextField(o2Flow, { o2Flow = it }, label = { Text("Flow (L/min)") }, singleLine = true, modifier = Modifier.width(120.dp))
                        }
                    }
                    if (livePreview != null) {
                        val (bg, fg) = acuityColors(livePreview.acuity)
                        Surface(color = bg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Live NEWS2 Preview: ${livePreview.total} (${livePreview.acuity.label})", style = MaterialTheme.typography.labelLarge, color = fg)
                                Text(livePreview.escalationAdvice, style = MaterialTheme.typography.bodySmall, color = fg)
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (hr != null && sbp != null && rr != null && spo2 != null && temp != null) {
                                onRecordVitals(hr, sbp, dbp, rr, spo2, temp, avpu, onO2, o2Flow.trim())
                                hrStr = ""; sbpStr = ""; dbpStr = ""; rrStr = ""; spo2Str = ""; tempStr = ""; o2Flow = ""; onO2 = false; avpu = AvpuScale.ALERT
                            }
                        },
                        enabled = livePreview != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_vitals_button")
                    ) { Text("Save Vitals & Compute NEWS2") }
                }
            }
        }

        // Sparklines
        if (vitals.size >= 2) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("NEWS2 Trend", style = MaterialTheme.typography.labelSmall)
                            TrendSparkline(news2Series, c.critical, Modifier.fillMaxWidth().height(46.dp))
                        }
                    }
                    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("HR Trend", style = MaterialTheme.typography.labelSmall)
                            TrendSparkline(hrSeries, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth().height(46.dp))
                        }
                    }
                    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("SpO₂ Trend", style = MaterialTheme.typography.labelSmall)
                            TrendSparkline(spo2Series, c.stable, Modifier.fillMaxWidth().height(46.dp))
                        }
                    }
                }
            }
        }

        // Recorded Vitals History
        items(vitals, key = { it.id }) { v ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (v.flagged) c.urgent.copy(alpha = 0.5f) else c.cardBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(v.title, style = MaterialTheme.typography.titleSmall)
                        News2Badge(v.toNews2OrNull(), compact = true)
                    }
                    Text(v.details, style = ClinicalMonoStyle.copy(fontSize = 12.sp))
                    AuditStampRow(v.signedBy, v.timestampLabel)
                }
            }
        }

        // Fluid Intake / Output Tracker
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fluid Balance (I/O)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StatusPill("In: +$totalIntake mL", c.stableContainer, c.stable)
                        StatusPill("Out: −$totalOutput mL", c.urgentContainer, c.urgent)
                        StatusPill("Net: ${totalIntake - totalOutput} mL", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isIntake, onClick = { isIntake = true }, label = { Text("Intake (+)") })
                        FilterChip(selected = !isIntake, onClick = { isIntake = false }, label = { Text("Output (−)") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(fluidSource, { fluidSource = it }, label = { Text("Source (e.g., PO / NS / Urine)") }, singleLine = true, modifier = Modifier.weight(1.4f))
                        OutlinedTextField(fluidVolStr, { fluidVolStr = it.filter(Char::isDigit) }, label = { Text("mL") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.8f))
                    }
                    OutlinedTextField(fluidNote, { fluidNote = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            val vol = fluidVolStr.toIntOrNull() ?: return@Button
                            onAddFluid(isIntake, fluidSource.trim(), vol, fluidNote.trim())
                            fluidSource = ""; fluidVolStr = ""; fluidNote = ""
                        },
                        enabled = (fluidVolStr.toIntOrNull() ?: 0) > 0,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Log Fluid Entry") }
                    fluids.forEach { f ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${f.title} (${f.timestampLabel})", style = MaterialTheme.typography.bodySmall)
                            Text(f.details, style = ClinicalMonoStyle.copy(fontWeight = FontWeight.Bold), color = if (f.category == "INTAKE") c.stable else c.urgent)
                        }
                    }
                }
            }
        }

        // IV Line / Wound / Nursing Care Logs
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("IV Line, Wound & Nursing Care Logs", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("IV Line", "Wound Care", "Drain", "Mobility", "Pain", "Shift Check")) { cat ->
                            FilterChip(selected = careCategory == cat, onClick = { careCategory = cat }, label = { Text(cat, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(careSite, { careSite = it }, label = { Text("Site / Item") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(careAssessment, { careAssessment = it }, label = { Text("Assessment / Intervention") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onAddCareLog(careCategory, careSite.trim(), careAssessment.trim())
                            careSite = ""; careAssessment = ""
                        },
                        enabled = careSite.isNotBlank() || careAssessment.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Save Care Log") }
                    careLogs.forEach { log ->
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text("${log.category} · ${log.title}", style = MaterialTheme.typography.labelLarge)
                            Text(log.body, style = MaterialTheme.typography.bodySmall)
                            AuditStampRow(log.signedBy, log.timestampLabel)
                        }
                    }
                }
            }
        }
    }
}
