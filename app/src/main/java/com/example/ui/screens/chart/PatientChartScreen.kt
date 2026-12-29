package com.example.ui.screens.chart

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.firebase.AiGenerationState
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.ClinicalMonoStyle
import com.example.ui.theme.WardTheme
import com.example.viewmodel.ChartTab
import com.example.viewmodel.WardLiveData
import com.example.viewmodel.WardViewModel

@Composable
fun PatientChartScreen(
    patient: PatientRecord,
    data: WardLiveData,
    activeTab: ChartTab,
    aiState: AiGenerationState,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSelectTab: (ChartTab) -> Unit,
    viewModel: WardViewModel,
    modifier: Modifier = Modifier
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val ptVitals = remember(data.vitals, patient.id) {
        data.vitals.filter { it.patientId == patient.id }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val ptNotes = remember(data.notes, patient.id) {
        data.notes.filter { it.patientId == patient.id }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val ptOrders = remember(data.orders, patient.id) {
        data.orders.filter { it.patientId == patient.id }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val ptMar = remember(data.mar, patient.id) {
        data.mar.filter { it.patientId == patient.id }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val ptLabs = remember(data.labs, patient.id) {
        data.labs.filter { it.patientId == patient.id }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val ptFluids = remember(data.fluids, patient.id) {
        data.fluids.filter { it.patientId == patient.id }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val ptCare = remember(data.careLogs, patient.id) {
        data.careLogs.filter { it.patientId == patient.id }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val ptMessages = remember(data.messages, patient.id) {
        data.messages.filter { it.patientId == patient.id || it.channel == "patient-${patient.id}" }
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
    }
    val ptSummaries = remember(data.summaries, patient.id) {
        data.summaries.filter { it.patientId == patient.id }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val latestNews2 = ptVitals.firstOrNull()?.toNews2OrNull()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Patient Chart?") },
            text = { Text("This permanently removes ${patient.fullName}'s chart from Bed ${patient.bedNumber}. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = { showDeleteConfirm = false; viewModel.deletePatient(patient.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = WardTheme.clinical.critical)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Sticky Patient Header
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chart_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to ward")
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "B%02d".format(patient.bedNumber),
                            style = ClinicalMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            patient.fullName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val info = listOfNotNull(
                            patient.age.takeIf { it.isNotBlank() }?.let { "${it}y" },
                            patient.sex.takeIf { it.isNotBlank() },
                            patient.mrn.takeIf { it.isNotBlank() }?.let { "MRN $it" },
                            patient.weightKg.takeIf { it.isNotBlank() }?.let { "${it} kg" },
                            patient.egfr.takeIf { it.isNotBlank() }?.let { "eGFR $it" }
                        ).joinToString(" · ")
                        Text(
                            info.ifBlank { "Complete demographics in Admission & Hx" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    News2Badge(latestNews2, compact = true)
                }

                AllergyBannerText(patient.allergies)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (patient.codeStatus.isNotBlank()) {
                        StatusPill(patient.codeStatus, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    if (patient.attendingName.isNotBlank()) {
                        StatusPill("Att: ${patient.attendingName}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (patient.isolationPrecaution.isNotBlank()) {
                        StatusPill(patient.isolationPrecaution, WardTheme.clinical.urgentContainer, WardTheme.clinical.urgent)
                    }
                    if (patient.dischargeReady) {
                        StatusPill("D/C Ready", WardTheme.clinical.stableContainer, WardTheme.clinical.stable)
                    }
                }

                // 10-tab Horizontal Switcher
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ChartTab.entries) { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { onSelectTab(tab) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("chart_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = WardTheme.clinical.cardBorder)

        // Tab Body
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                ChartTab.OVERVIEW_AI -> OverviewAndAiTab(
                    patient = patient,
                    latestNews2 = latestNews2,
                    notesCount = ptNotes.size,
                    ordersCount = ptOrders.size,
                    marCount = ptMar.size,
                    vitalsCount = ptVitals.size,
                    labsCount = ptLabs.size,
                    messagesCount = ptMessages.size,
                    aiState = aiState,
                    onGenerateAi = { viewModel.generateAiCaseSummary(patient) },
                    onNavigateTab = onSelectTab,
                    onToggleRounded = {
                        viewModel.updatePatient(
                            patient.id,
                            mapOf("roundedToday" to !patient.roundedToday),
                            if (!patient.roundedToday) "Marked rounded today" else "Round status cleared"
                        )
                    }
                )
                ChartTab.ADMISSION_HX -> AdmissionHistoryTab(
                    patient = patient,
                    onSave = { updates -> viewModel.updatePatient(patient.id, updates, "Admission & History saved") },
                    onDeleteRequest = { showDeleteConfirm = true }
                )
                ChartTab.NOTES -> ChartNotesTab(
                    notes = ptNotes,
                    onAddNote = { type, title, s, o, a, p, body ->
                        viewModel.addNote(patient.id, type, title, s, o, a, p, body)
                    }
                )
                ChartTab.ORDERS -> ChartOrdersTab(
                    patient = patient,
                    orders = ptOrders,
                    activeRole = data.activeRole,
                    onPlaceOrder = { type, title, dose, route, freq, prio, highAlert, abx ->
                        viewModel.placeOrder(patient, type, title, dose, route, freq, prio, highAlert, abx)
                    },
                    onApproveRx = { viewModel.approvePharmacyOrder(it) },
                    onFlagRx = { order, status, reason -> viewModel.flagPharmacyOrder(order, status, reason) }
                )
                ChartTab.MAR -> ChartMarTab(
                    marItems = ptMar,
                    onUpdateMar = { item, status, reason, dual -> viewModel.updateMarStatus(item, status, reason, dual) }
                )
                ChartTab.VITALS_IO -> ChartVitalsAndIoTab(
                    vitals = ptVitals,
                    fluids = ptFluids,
                    careLogs = ptCare,
                    onRecordVitals = { hr, sbp, dbp, rr, spo2, temp, avpu, o2, flow ->
                        viewModel.recordVitals(patient, hr, sbp, dbp, rr, spo2, temp, avpu, o2, flow)
                    },
                    onAddFluid = { isIn, src, vol, note -> viewModel.addFluid(patient.id, isIn, src, vol, note) },
                    onAddCareLog = { cat, site, assess -> viewModel.addCareLog(patient.id, cat, site, assess) }
                )
                ChartTab.RESULTS -> ChartResultsTab(
                    labs = ptLabs,
                    onAddResult = { panel, test, value, unit, ref, flag ->
                        viewModel.addLabResult(patient, panel, test, value, unit, ref, flag)
                    },
                    onAcknowledge = { viewModel.acknowledgeLab(it) }
                )
                ChartTab.TEAM_CHAT -> ChartTeamChatTab(
                    patient = patient,
                    data = data,
                    messages = ptMessages,
                    onSend = { text, prio, target ->
                        viewModel.sendMessage("patient-${patient.id}", text, prio, patientId = patient.id, targetRole = target)
                    }
                )
                ChartTab.SBAR -> ChartSbarTab(
                    patient = patient,
                    vitals = ptVitals,
                    labs = ptLabs,
                    orders = ptOrders,
                    savedSummaries = ptSummaries.filter { it.category == "SBAR" },
                    onSaveSbar = { title, body -> viewModel.saveSummary(patient.id, "SBAR", title, body) }
                )
                ChartTab.DISCHARGE -> ChartDischargeTab(
                    patient = patient,
                    orders = ptOrders,
                    notes = ptNotes,
                    savedSummaries = ptSummaries.filter { it.category == "DISCHARGE" },
                    onSaveDischarge = { title, body, ready ->
                        viewModel.saveSummary(patient.id, "DISCHARGE", title, body, markDischargeReady = ready)
                    }
                )
            }
        }
    }
}

@Composable
private fun OverviewAndAiTab(
    patient: PatientRecord,
    latestNews2: News2Result?,
    notesCount: Int,
    ordersCount: Int,
    marCount: Int,
    vitalsCount: Int,
    labsCount: Int,
    messagesCount: Int,
    aiState: AiGenerationState,
    onGenerateAi: () -> Unit,
    onNavigateTab: (ChartTab) -> Unit,
    onToggleRounded: () -> Unit
) {
    val c = WardTheme.clinical
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Case Summary & Management Support Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Case Summary & Management Guidance", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Synthesizes entered history, vitals, labs, orders, MAR, fluids, and notes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onGenerateAi,
                        enabled = aiState !is AiGenerationState.Loading && aiState !is AiGenerationState.Streaming,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_ai_summary_button")
                    ) {
                        if (aiState is AiGenerationState.Loading || aiState is AiGenerationState.Streaming) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(if (aiState is AiGenerationState.Loading) "Analyzing Chart…" else "Streaming Summary…")
                        } else {
                            Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (patient.aiSummary.isBlank()) "Summarize Case & Suggest Management" else "Regenerate Case Summary & Plan")
                        }
                    }

                    when (aiState) {
                        is AiGenerationState.Streaming -> {
                            Surface(color = c.subtleSurface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(aiState.text, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is AiGenerationState.Success -> {
                            Surface(color = c.subtleSurface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(aiState.text, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is AiGenerationState.Error -> {
                            Surface(color = c.criticalContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(aiState.message, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = c.critical)
                            }
                        }
                        else -> {
                            if (patient.aiSummary.isNotBlank()) {
                                Surface(color = c.subtleSurface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(patient.aiSummary, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                                }
                            } else {
                                Text(
                                    "No case summary generated yet. Enter any clinical details in Admission & Hx, Vitals, Labs, or Notes, then tap above for a structured multidisciplinary summary and management plan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // NEWS2 Escalation Advice
        if (latestNews2 != null) {
            item {
                val (bg, fg) = acuityColors(latestNews2.acuity)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = bg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("NEWS2 Score: ${latestNews2.total} (${latestNews2.acuity.label})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = fg)
                        Text(latestNews2.escalationAdvice, style = MaterialTheme.typography.bodySmall, color = fg)
                        Text(
                            latestNews2.breakdown.joinToString(" · ") { "${it.first}: ${it.second}" },
                            style = ClinicalMonoStyle.copy(fontSize = 11.sp),
                            color = fg.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Chart Completeness Grid
        item {
            Text("Chart Sections", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            val quickCards = listOf(
                Triple("Notes", "$notesCount entries", ChartTab.NOTES),
                Triple("Orders", "$ordersCount active/pending", ChartTab.ORDERS),
                Triple("MAR", "$marCount meds", ChartTab.MAR),
                Triple("Vitals & I/O", "$vitalsCount readings", ChartTab.VITALS_IO),
                Triple("Results", "$labsCount results", ChartTab.RESULTS),
                Triple("Team Chat", "$messagesCount messages", ChartTab.TEAM_CHAT)
            )
            quickCards.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (title, sub, tab) ->
                        Surface(
                            onClick = { onNavigateTab(tab) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall)
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Rounding Checklist Toggle
        item {
            OutlinedButton(onClick = onToggleRounded, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(
                    if (patient.roundedToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (patient.roundedToday) c.stable else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(if (patient.roundedToday) "Ward Round Completed Today" else "Mark Ward Round Completed")
            }
        }

        item { DisclaimerStrip() }
    }
}

@Composable
private fun AdmissionHistoryTab(
    patient: PatientRecord,
    onSave: (Map<String, Any>) -> Unit,
    onDeleteRequest: () -> Unit
) {
    var fullName by remember(patient.id) { mutableStateOf(patient.fullName) }
    var bedStr by remember(patient.id) { mutableStateOf(patient.bedNumber.toString()) }
    var mrn by remember(patient.id) { mutableStateOf(patient.mrn) }
    var age by remember(patient.id) { mutableStateOf(patient.age) }
    var sex by remember(patient.id) { mutableStateOf(patient.sex) }
    var weightKg by remember(patient.id) { mutableStateOf(patient.weightKg) }
    var heightCm by remember(patient.id) { mutableStateOf(patient.heightCm) }
    var egfr by remember(patient.id) { mutableStateOf(patient.egfr) }
    var bloodGroup by remember(patient.id) { mutableStateOf(patient.bloodGroup) }
    var admissionDate by remember(patient.id) { mutableStateOf(patient.admissionDate) }
    var primaryDx by remember(patient.id) { mutableStateOf(patient.primaryDiagnosis) }
    var secondaryProblems by remember(patient.id) { mutableStateOf(patient.secondaryProblems) }
    var hpi by remember(patient.id) { mutableStateOf(patient.hpi) }
    var pmh by remember(patient.id) { mutableStateOf(patient.pmh) }
    var surgicalHx by remember(patient.id) { mutableStateOf(patient.surgicalHistory) }
    var familyHx by remember(patient.id) { mutableStateOf(patient.familyHistory) }
    var socialHx by remember(patient.id) { mutableStateOf(patient.socialHistory) }
    var homeMeds by remember(patient.id) { mutableStateOf(patient.homeMedications) }
    var allergies by remember(patient.id) { mutableStateOf(patient.allergies) }
    var codeStatus by remember(patient.id) { mutableStateOf(patient.codeStatus) }
    var diet by remember(patient.id) { mutableStateOf(patient.dietStatus) }
    var mobility by remember(patient.id) { mutableStateOf(patient.mobilityStatus) }
    var isolation by remember(patient.id) { mutableStateOf(patient.isolationPrecaution) }
    var attending by remember(patient.id) { mutableStateOf(patient.attendingName) }
    var resident by remember(patient.id) { mutableStateOf(patient.residentName) }
    var nurse by remember(patient.id) { mutableStateOf(patient.nurseName) }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Complete Admission & History Record", style = MaterialTheme.typography.titleLarge)
            Text("All fields start blank until entered. Save changes to update the entire care team immediately.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth()) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(bedStr, { bedStr = it.filter(Char::isDigit) }, label = { Text("Bed # (1–20)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(mrn, { mrn = it }, label = { Text("MRN / ID") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(bloodGroup, { bloodGroup = it }, label = { Text("Blood Grp") }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(age, { age = it }, label = { Text("Age") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(sex, { sex = it }, label = { Text("Sex") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(admissionDate, { admissionDate = it }, label = { Text("Admit Date") }, modifier = Modifier.weight(1.3f), singleLine = true)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(weightKg, { weightKg = it }, label = { Text("Weight (kg)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(heightCm, { heightCm = it }, label = { Text("Height (cm)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(egfr, { egfr = it }, label = { Text("eGFR") }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item { OutlinedTextField(allergies, { allergies = it }, label = { Text("Allergies (or NKDA)") }, modifier = Modifier.fillMaxWidth()) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(codeStatus, { codeStatus = it }, label = { Text("Code Status") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(isolation, { isolation = it }, label = { Text("Isolation") }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(diet, { diet = it }, label = { Text("Diet Status") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(mobility, { mobility = it }, label = { Text("Mobility") }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item { OutlinedTextField(primaryDx, { primaryDx = it }, label = { Text("Primary Diagnosis / Working Problem") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item { OutlinedTextField(secondaryProblems, { secondaryProblems = it }, label = { Text("Active Secondary Problems") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item { OutlinedTextField(hpi, { hpi = it }, label = { Text("History of Presenting Illness (HPI)") }, modifier = Modifier.fillMaxWidth(), minLines = 3) }
        item { OutlinedTextField(pmh, { pmh = it }, label = { Text("Past Medical History (PMH)") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item { OutlinedTextField(surgicalHx, { surgicalHx = it }, label = { Text("Past Surgical / Procedure History") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item { OutlinedTextField(familyHx, { familyHx = it }, label = { Text("Family History") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(socialHx, { socialHx = it }, label = { Text("Social History (Smoking, Alcohol, Living)") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(homeMeds, { homeMeds = it }, label = { Text("Home / Pre-Admission Medications") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item {
            Text("Assigned Care Team", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(attending, { attending = it }, label = { Text("Attending") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(resident, { resident = it }, label = { Text("Resident") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(nurse, { nurse = it }, label = { Text("Nurse") }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item {
            Button(
                onClick = {
                    val bed = bedStr.toLongOrNull()?.coerceIn(1L, 20L) ?: patient.bedNumber
                    onSave(
                        mapOf(
                            "fullName" to fullName.trim().ifBlank { patient.fullName },
                            "bedNumber" to bed,
                            "mrn" to mrn.trim(),
                            "age" to age.trim(),
                            "sex" to sex.trim(),
                            "weightKg" to weightKg.trim(),
                            "heightCm" to heightCm.trim(),
                            "egfr" to egfr.trim(),
                            "bloodGroup" to bloodGroup.trim(),
                            "admissionDate" to admissionDate.trim(),
                            "primaryDiagnosis" to primaryDx.trim(),
                            "secondaryProblems" to secondaryProblems.trim(),
                            "hpi" to hpi.trim(),
                            "pmh" to pmh.trim(),
                            "surgicalHistory" to surgicalHx.trim(),
                            "familyHistory" to familyHx.trim(),
                            "socialHistory" to socialHx.trim(),
                            "homeMedications" to homeMeds.trim(),
                            "allergies" to allergies.trim(),
                            "codeStatus" to codeStatus.trim(),
                            "dietStatus" to diet.trim(),
                            "mobilityStatus" to mobility.trim(),
                            "isolationPrecaution" to isolation.trim(),
                            "attendingName" to attending.trim(),
                            "residentName" to resident.trim(),
                            "nurseName" to nurse.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("save_admission_hx_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Admission & History")
            }
        }
        item {
            TextButton(
                onClick = onDeleteRequest,
                colors = ButtonDefaults.textButtonColors(contentColor = WardTheme.clinical.critical),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Remove Patient Chart from Ward")
            }
        }
    }
}
