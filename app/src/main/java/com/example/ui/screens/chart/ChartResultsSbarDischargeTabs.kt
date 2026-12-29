package com.example.ui.screens.chart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.screens.ChatMessageBubble
import com.example.ui.theme.ClinicalMonoStyle
import com.example.ui.theme.WardTheme
import com.example.viewmodel.WardLiveData

@Composable
fun ChartResultsTab(
    labs: List<ClinicalDoc>,
    onAddResult: (String, String, String, String, String, LabFlag) -> Unit,
    onAcknowledge: (ClinicalDoc) -> Unit
) {
    val c = WardTheme.clinical
    var showForm by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf("") }
    var testName by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var refRange by remember { mutableStateOf("") }
    var flag by remember { mutableStateOf(LabFlag.NORMAL) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Labs & Imaging Results", style = MaterialTheme.typography.titleLarge)
                Button(onClick = { showForm = !showForm }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(if (showForm) Icons.Rounded.Close else Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showForm) "Close" else "Add Result")
                }
            }
        }
        if (showForm) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(panel, { panel = it }, label = { Text("Panel / Modality (e.g., CBC, BMP, CT, ECG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(testName, { testName = it }, label = { Text("Test / Study Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value, { value = it }, label = { Text("Value / Finding *") }, singleLine = true, modifier = Modifier.weight(1.2f))
                            OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(0.8f))
                            OutlinedTextField(refRange, { refRange = it }, label = { Text("Ref Range") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(LabFlag.entries) { f ->
                                FilterChip(selected = flag == f, onClick = { flag = f }, label = { Text(f.label, style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                        Button(
                            onClick = {
                                onAddResult(panel.trim(), testName.trim(), value.trim(), unit.trim(), refRange.trim(), flag)
                                panel = ""; testName = ""; value = ""; unit = ""; refRange = ""; flag = LabFlag.NORMAL
                                showForm = false
                            },
                            enabled = testName.isNotBlank() && value.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Save Result") }
                    }
                }
            }
        }
        if (labs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No results entered yet",
                    subtitle = "Add laboratory values, blood gases, microbiology, ECG interpretations, or imaging findings.",
                    icon = Icons.Rounded.Science
                )
            }
        } else {
            items(labs, key = { it.id }) { lab ->
                val labFlag = LabFlag.entries.firstOrNull { it.name == lab.status } ?: LabFlag.NORMAL
                val (bg, fg) = when (labFlag) {
                    LabFlag.CRITICAL -> c.criticalContainer to c.critical
                    LabFlag.HIGH, LabFlag.LOW -> c.urgentContainer to c.urgent
                    LabFlag.NORMAL -> c.stableContainer to c.stable
                }
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (labFlag == LabFlag.CRITICAL && !lab.acknowledged) c.critical else c.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(labFlag.label.uppercase(), bg, fg)
                            Text(lab.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(lab.timestampLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(lab.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(lab.details, style = ClinicalMonoStyle.copy(fontWeight = FontWeight.Bold), color = fg)
                        }
                        if (lab.extraC.isNotBlank()) Text("Reference: ${lab.extraC}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (labFlag != LabFlag.NORMAL && !lab.acknowledged) {
                            OutlinedButton(onClick = { onAcknowledge(lab) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Acknowledge Result")
                            }
                        }
                        AuditStampRow(lab.signedBy, lab.timestampLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun ChartTeamChatTab(
    patient: PatientRecord,
    data: WardLiveData,
    messages: List<ClinicalDoc>,
    onSend: (String, Priority, String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var prio by remember { mutableStateOf(Priority.ROUTINE) }
    var targetRole by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (messages.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No messages for Bed ${patient.bedNumber}",
                        subtitle = "Start a patient-linked thread for Doctors, Nurses, Pharmacists, or Technicians.",
                        icon = Icons.Rounded.Forum
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        msg = msg,
                        patient = null,
                        isSelf = msg.senderName == data.staffName && msg.senderRole == data.activeRole.name,
                        onOpenPatient = {}
                    )
                }
            }
        }
        HorizontalDivider(color = WardTheme.clinical.cardBorder)
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Priority.entries) { p ->
                        FilterChip(selected = prio == p, onClick = { prio = p }, label = { Text(p.label, style = MaterialTheme.typography.labelSmall) })
                    }
                    items(UserRole.entries) { r ->
                        FilterChip(
                            selected = targetRole == r.name,
                            onClick = { targetRole = if (targetRole == r.name) "" else r.name },
                            label = { Text("@${r.shortLabel}", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(draft, { draft = it }, placeholder = { Text("Update team on ${patient.fullName}…") }, modifier = Modifier.weight(1f), maxLines = 3)
                    FilledIconButton(
                        onClick = { onSend(draft, prio, targetRole); draft = ""; prio = Priority.ROUTINE },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.size(48.dp)
                    ) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send") }
                }
            }
        }
    }
}

@Composable
fun ChartSbarTab(
    patient: PatientRecord,
    vitals: List<ClinicalDoc>,
    labs: List<ClinicalDoc>,
    orders: List<ClinicalDoc>,
    savedSummaries: List<ClinicalDoc>,
    onSaveSbar: (String, String) -> Unit
) {
    val autoDraft = remember(patient, vitals, labs, orders) {
        val latestV = vitals.firstOrNull()
        val abnLabs = labs.filter { it.status != "NORMAL" }.take(5).joinToString("; ") { "${it.title}: ${it.details} (${it.status})" }
        val activeMeds = orders.filter { it.status == "ACTIVE" || it.status == "PENDING_PHARMACY" }.take(6).joinToString("; ") { it.title }
        buildString {
            appendLine("S — SITUATION")
            appendLine("${patient.fullName} (Bed ${patient.bedNumber}${if (patient.mrn.isNotBlank()) ", MRN ${patient.mrn}" else ""}). Diagnosis: ${patient.primaryDiagnosis.ifBlank { "Not yet documented" }}.")
            appendLine("\nB — BACKGROUND")
            appendLine("Allergies: ${patient.allergies.ifBlank { "Not documented" }} | Code Status: ${patient.codeStatus.ifBlank { "Not documented" }} | eGFR: ${patient.egfr.ifBlank { "Not entered" }}.")
            if (patient.pmh.isNotBlank()) appendLine("PMH: ${patient.pmh}")
            appendLine("\nA — ASSESSMENT")
            appendLine(if (latestV != null) "Latest Vitals: ${latestV.details} (${latestV.category})." else "Latest Vitals: None recorded yet.")
            if (abnLabs.isNotBlank()) appendLine("Abnormal/Pending Results: $abnLabs")
            appendLine("\nR — RECOMMENDATION")
            if (activeMeds.isNotBlank()) appendLine("Active/Pending Orders: $activeMeds")
            append("Next review / handover action: ")
        }
    }
    var draft by remember(autoDraft) { mutableStateOf(autoDraft) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("SBAR Shift Handover", style = MaterialTheme.typography.titleLarge)
            Text("Auto-populated exclusively from data you entered in this patient's chart.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            OutlinedTextField(draft, { draft = it }, label = { Text("Editable SBAR Handover") }, modifier = Modifier.fillMaxWidth(), minLines = 10)
        }
        item {
            Button(
                onClick = { onSaveSbar("SBAR Handover — Bed ${patient.bedNumber}", draft) },
                enabled = draft.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Sign & Save SBAR Handover") }
        }
        items(savedSummaries, key = { it.id }) { s ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, WardTheme.clinical.cardBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.title, style = MaterialTheme.typography.titleSmall)
                    Text(s.body, style = MaterialTheme.typography.bodySmall)
                    AuditStampRow(s.signedBy, s.timestampLabel)
                }
            }
        }
    }
}

@Composable
fun ChartDischargeTab(
    patient: PatientRecord,
    orders: List<ClinicalDoc>,
    notes: List<ClinicalDoc>,
    savedSummaries: List<ClinicalDoc>,
    onSaveDischarge: (String, String, Boolean) -> Unit
) {
    val autoDraft = remember(patient, orders, notes) {
        buildString {
            appendLine("DISCHARGE SUMMARY — ${patient.fullName} (Bed ${patient.bedNumber})")
            appendLine("Primary Diagnosis: ${patient.primaryDiagnosis.ifBlank { "Not documented" }}")
            appendLine("Allergies: ${patient.allergies.ifBlank { "Not documented" }}")
            appendLine("\nHOSPITAL COURSE:")
            if (patient.hpi.isNotBlank()) appendLine(patient.hpi)
            if (notes.isNotEmpty()) appendLine("Key notes count: ${notes.size}. Latest: ${notes.first().title}")
            appendLine("\nMEDICATIONS TO RECONCILE:")
            if (patient.homeMedications.isNotBlank()) appendLine("Home Meds: ${patient.homeMedications}")
            val activeMeds = orders.filter { it.category == "MEDICATION" && it.status == "ACTIVE" }
            if (activeMeds.isNotEmpty()) {
                activeMeds.forEach { appendLine("- ${it.title} (${it.details})") }
            } else {
                appendLine("- None entered yet")
            }
            appendLine("\nFOLLOW-UP & SAFETY NETTING:")
            append("Follow-up appointment / return precautions: ")
        }
    }
    var draft by remember(autoDraft) { mutableStateOf(autoDraft) }
    var markReady by remember(patient.dischargeReady) { mutableStateOf(patient.dischargeReady) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Discharge Summary Builder", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(draft, { draft = it }, label = { Text("Hospital Course, Meds & Follow-Up") }, modifier = Modifier.fillMaxWidth(), minLines = 10)
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = markReady, onCheckedChange = { markReady = it })
                Text("Mark patient as Discharge Ready on Ward Census", style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            Button(
                onClick = { onSaveDischarge("Discharge Summary — Bed ${patient.bedNumber}", draft, markReady) },
                enabled = draft.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Sign & Save Discharge Summary") }
        }
        items(savedSummaries, key = { it.id }) { s ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, WardTheme.clinical.cardBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.title, style = MaterialTheme.typography.titleSmall)
                    Text(s.body, style = MaterialTheme.typography.bodySmall)
                    AuditStampRow(s.signedBy, s.timestampLabel)
                }
            }
        }
    }
}
