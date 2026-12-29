package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WardFirestoreRepository
import com.example.firebase.AiClinicalService
import com.example.firebase.AiGenerationState
import com.example.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppSection(val label: String) {
    CENSUS("Patients"),
    DASHBOARD("Workspace"),
    TASKS("Queues"),
    MESSAGES("Team Chat")
}

enum class ChartTab(val label: String) {
    OVERVIEW_AI("Summary & AI"),
    ADMISSION_HX("Admission & Hx"),
    NOTES("Notes"),
    ORDERS("Orders"),
    MAR("MAR"),
    VITALS_IO("Vitals & I/O"),
    RESULTS("Results"),
    TEAM_CHAT("Team Chat"),
    SBAR("SBAR"),
    DISCHARGE("Discharge")
}

data class WardLiveData(
    val staffProfile: StaffProfile? = null,
    val profileLoaded: Boolean = false,
    val patients: List<PatientRecord> = emptyList(),
    val notes: List<ClinicalDoc> = emptyList(),
    val orders: List<ClinicalDoc> = emptyList(),
    val mar: List<ClinicalDoc> = emptyList(),
    val vitals: List<ClinicalDoc> = emptyList(),
    val labs: List<ClinicalDoc> = emptyList(),
    val fluids: List<ClinicalDoc> = emptyList(),
    val careLogs: List<ClinicalDoc> = emptyList(),
    val tasks: List<ClinicalDoc> = emptyList(),
    val messages: List<ClinicalDoc> = emptyList(),
    val alerts: List<ClinicalDoc> = emptyList(),
    val atmist: List<ClinicalDoc> = emptyList(),
    val summaries: List<ClinicalDoc> = emptyList(),
    val errorBanner: String? = null
) {
    val activeRole: UserRole get() = staffProfile?.userRole ?: UserRole.DOCTOR
    val staffName: String get() = staffProfile?.displayName?.ifBlank { activeRole.shortLabel } ?: activeRole.shortLabel
    val unreadAlerts: Int get() = alerts.count { !it.acknowledged }

    fun unverifiedMeds(patientId: String): Int =
        orders.count { it.patientId == patientId && it.status in setOf("PENDING_PHARMACY", "NEEDS_CLARIFICATION", "FLAGGED_INTERACTION") }

    fun pendingLabs(patientId: String): Int =
        labs.count { it.patientId == patientId && it.status != "NORMAL" && !it.acknowledged }
}

data class WardUiState(
    val activeSection: AppSection = AppSection.CENSUS,
    val selectedPatientId: String? = null,
    val activeChartTab: ChartTab = ChartTab.OVERVIEW_AI,
    val showAccountSetup: Boolean = false,
    val showAddPatientDialog: Boolean = false,
    val showAlertsSheet: Boolean = false,
    val showSearchSheet: Boolean = false,
    val searchQuery: String = "",
    val darkMode: Boolean = false,
    val activeChatChannel: ChatChannel = ChatChannel.WARD_GENERAL,
    val toastMessage: String? = null
)

class WardViewModel(
    private val repository: WardFirestoreRepository,
    private val aiService: AiClinicalService = AiClinicalService()
) : ViewModel() {

    private val _uiState = MutableStateFlow(WardUiState())
    val uiState: StateFlow<WardUiState> = _uiState.asStateFlow()

    private val _liveData = MutableStateFlow(WardLiveData())
    val liveData: StateFlow<WardLiveData> = _liveData.asStateFlow()

    private val _aiState = MutableStateFlow<AiGenerationState>(AiGenerationState.Idle)
    val aiState: StateFlow<AiGenerationState> = _aiState.asStateFlow()

    init {
        startListeners()
    }

    private fun <T> Flow<T>.safeCollect(onError: (String) -> Unit, onValue: (T) -> Unit) {
        viewModelScope.launch {
            this@safeCollect
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    onError((fsErr ?: error).message ?: "Firestore sync error")
                }
                .collect { onValue(it) }
        }
    }

    private fun startListeners() {
        val setErr: (String) -> Unit = { msg -> _liveData.update { it.copy(errorBanner = msg) } }
        repository.observeStaffProfile().safeCollect(setErr) { profile ->
            _liveData.update { it.copy(staffProfile = profile, profileLoaded = true, errorBanner = null) }
            if (profile == null) {
                _uiState.update { it.copy(showAccountSetup = true) }
            }
        }
        repository.observePatients().safeCollect(setErr) { list -> _liveData.update { it.copy(patients = list) } }
        repository.observeSubCollection("notes").safeCollect(setErr) { list -> _liveData.update { it.copy(notes = list) } }
        repository.observeSubCollection("orders").safeCollect(setErr) { list -> _liveData.update { it.copy(orders = list) } }
        repository.observeSubCollection("mar").safeCollect(setErr) { list -> _liveData.update { it.copy(mar = list) } }
        repository.observeSubCollection("vitals").safeCollect(setErr) { list -> _liveData.update { it.copy(vitals = list) } }
        repository.observeSubCollection("labs").safeCollect(setErr) { list -> _liveData.update { it.copy(labs = list) } }
        repository.observeSubCollection("fluids").safeCollect(setErr) { list -> _liveData.update { it.copy(fluids = list) } }
        repository.observeSubCollection("careLogs").safeCollect(setErr) { list -> _liveData.update { it.copy(careLogs = list) } }
        repository.observeSubCollection("tasks").safeCollect(setErr) { list -> _liveData.update { it.copy(tasks = list) } }
        repository.observeSubCollection("messages").safeCollect(setErr) { list -> _liveData.update { it.copy(messages = list) } }
        repository.observeSubCollection("alerts").safeCollect(setErr) { list -> _liveData.update { it.copy(alerts = list) } }
        repository.observeSubCollection("atmist").safeCollect(setErr) { list -> _liveData.update { it.copy(atmist = list) } }
        repository.observeSubCollection("summaries").safeCollect(setErr) { list -> _liveData.update { it.copy(summaries = list) } }
    }

    private fun stamp(): String {
        val d = _liveData.value
        return "Signed by ${d.staffName} (${d.activeRole.shortLabel}) · ${repository.nowLabel()}"
    }

    fun clearToast() = _uiState.update { it.copy(toastMessage = null) }
    fun toast(msg: String) = _uiState.update { it.copy(toastMessage = msg) }
    fun dismissErrorBanner() = _liveData.update { it.copy(errorBanner = null) }
    fun toggleDarkMode() = _uiState.update { it.copy(darkMode = !it.darkMode) }
    fun setSection(s: AppSection) = _uiState.update { it.copy(activeSection = s) }
    fun setAccountSetupVisible(v: Boolean) = _uiState.update { it.copy(showAccountSetup = v) }
    fun setAddPatientVisible(v: Boolean) = _uiState.update { it.copy(showAddPatientDialog = v) }
    fun setAlertsVisible(v: Boolean) = _uiState.update { it.copy(showAlertsSheet = v) }
    fun setSearchVisible(v: Boolean) = _uiState.update { it.copy(showSearchSheet = v, searchQuery = if (!v) "" else it.searchQuery) }
    fun updateSearchQuery(q: String) = _uiState.update { it.copy(searchQuery = q) }
    fun setChatChannel(c: ChatChannel) = _uiState.update { it.copy(activeChatChannel = c) }

    fun openPatientChart(patientId: String, tab: ChartTab = ChartTab.OVERVIEW_AI) {
        _aiState.value = AiGenerationState.Idle
        _uiState.update {
            it.copy(
                selectedPatientId = patientId,
                activeChartTab = tab,
                showAlertsSheet = false,
                showSearchSheet = false
            )
        }
    }

    fun closePatientChart() {
        _aiState.value = AiGenerationState.Idle
        _uiState.update { it.copy(selectedPatientId = null) }
    }

    fun setChartTab(tab: ChartTab) = _uiState.update { it.copy(activeChartTab = tab) }

    // --- Account & Role Switching ---

    fun saveAccount(displayName: String, role: UserRole, department: String, staffId: String, openAddPatient: Boolean) {
        viewModelScope.launch {
            val existing = _liveData.value.staffProfile != null
            val res = repository.saveStaffProfile(displayName, role, department, staffId, isExisting = existing)
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        showAccountSetup = false,
                        showAddPatientDialog = openAddPatient,
                        activeSection = AppSection.CENSUS,
                        toastMessage = "Signed in as $displayName (${role.shortLabel})"
                    )
                }
            }.onFailure { toast(it.message ?: "Failed to save profile") }
        }
    }

    fun switchActiveRole(role: UserRole) {
        val profile = _liveData.value.staffProfile ?: return
        viewModelScope.launch {
            repository.saveStaffProfile(profile.displayName, role, profile.department, profile.staffId, isExisting = true)
                .onSuccess { toast("Switched view to ${role.label}") }
                .onFailure { toast(it.message ?: "Could not switch role") }
        }
    }

    // --- Patient Creation & Updates ---

    fun createPatient(record: PatientRecord) {
        viewModelScope.launch {
            val res = repository.createPatient(record)
            res.onSuccess { newId ->
                _uiState.update {
                    it.copy(
                        showAddPatientDialog = false,
                        selectedPatientId = newId,
                        activeChartTab = ChartTab.ADMISSION_HX,
                        toastMessage = "Patient added to Bed ${record.bedNumber}"
                    )
                }
            }.onFailure { toast(it.message ?: "Could not add patient") }
        }
    }

    fun updatePatient(patientId: String, updates: Map<String, Any>, message: String = "Chart updated") {
        viewModelScope.launch {
            repository.updatePatientFields(patientId, updates)
                .onSuccess { toast(message) }
                .onFailure { toast(it.message ?: "Update failed") }
        }
    }

    fun deletePatient(patientId: String) {
        viewModelScope.launch {
            repository.deletePatient(patientId)
                .onSuccess {
                    _uiState.update { it.copy(selectedPatientId = null, toastMessage = "Patient chart removed") }
                }
                .onFailure { toast(it.message ?: "Delete failed") }
        }
    }

    // --- Clinical Notes ---

    fun addNote(patientId: String, type: NoteType, title: String, s: String, o: String, a: String, p: String, body: String) {
        viewModelScope.launch {
            val formattedBody = if (body.isNotBlank()) body else buildString {
                if (s.isNotBlank()) appendLine("S: $s")
                if (o.isNotBlank()) appendLine("O: $o")
                if (a.isNotBlank()) appendLine("A: $a")
                if (p.isNotBlank()) append("P: $p")
            }.trim()
            val doc = ClinicalDoc(
                patientId = patientId,
                category = type.label,
                title = title.ifBlank { type.label },
                body = formattedBody,
                extraA = s, extraB = o, extraC = a, extraD = p,
                senderName = _liveData.value.staffName,
                senderRole = _liveData.value.activeRole.name,
                signedBy = stamp(),
                timestampLabel = repository.nowDateLabel()
            )
            repository.addDoc("notes", doc)
                .onSuccess { toast("${type.label} signed & saved") }
                .onFailure { toast(it.message ?: "Failed to save note") }
        }
    }

    // --- CPOE Orders (Closed-Loop Routing) ---

    fun placeOrder(
        patient: PatientRecord,
        type: OrderType,
        title: String,
        dose: String,
        route: String,
        freq: String,
        priority: Priority,
        highAlert: Boolean,
        isAntibiotic: Boolean
    ) {
        viewModelScope.launch {
            val warnings = mutableListOf<String>()
            val lower = title.lowercase()
            val allergyText = patient.allergies.lowercase()
            if (allergyText.isNotBlank() && (
                    (allergyText.contains("penicillin") && (lower.contains("amox") || lower.contains("pip") || lower.contains("ampic"))) ||
                        (allergyText.contains("nsaid") && (lower.contains("ibuprofen") || lower.contains("ketorolac") || lower.contains("naproxen"))) ||
                        (allergyText.contains("sulfa") && lower.contains("bactrim"))
                    )
            ) {
                warnings += "Potential allergy conflict with documented allergies (${patient.allergies})."
            }
            val egfrNum = patient.egfr.toIntOrNull()
            if (egfrNum != null && egfrNum < 45 && type == OrderType.MEDICATION &&
                (lower.contains("enoxaparin") || lower.contains("pip") || lower.contains("levo") || lower.contains("vanc") || lower.contains("gent"))
            ) {
                warnings += "Renal dose adjustment review advised (eGFR $egfrNum)."
            }
            if (highAlert) warnings += "HIGH-ALERT: Dual clinician sign-off required on MAR."

            val needsPharmacy = type == OrderType.MEDICATION || type == OrderType.IV_FLUID
            val orderStatus = if (needsPharmacy) OrderStatus.PENDING_PHARMACY.name else OrderStatus.ACTIVE.name

            val orderDoc = ClinicalDoc(
                patientId = patient.id,
                category = type.name,
                title = title.trim(),
                status = orderStatus,
                priority = priority.name,
                details = listOf(dose, route, freq).filter { it.isNotBlank() }.joinToString(" · "),
                body = warnings.joinToString(" "),
                extraA = dose,
                extraB = route,
                extraC = freq,
                extraD = if (isAntibiotic) "ANTIBIOTIC" else "",
                flagged = highAlert || warnings.isNotEmpty(),
                targetRole = if (needsPharmacy) UserRole.PHARMACIST.name else UserRole.PARAMEDIC.name,
                senderName = _liveData.value.staffName,
                senderRole = _liveData.value.activeRole.name,
                signedBy = stamp(),
                timestampLabel = repository.nowDateLabel()
            )
            repository.addDoc("orders", orderDoc).onSuccess { orderId ->
                if (needsPharmacy) {
                    repository.addDoc(
                        "alerts",
                        ClinicalDoc(
                            patientId = patient.id,
                            category = "Pharmacy",
                            title = "New Rx to Verify: $title",
                            body = "${patient.fullName} (Bed ${patient.bedNumber}) · ${orderDoc.details}",
                            priority = priority.name,
                            targetRole = UserRole.PHARMACIST.name,
                            signedBy = stamp(),
                            timestampLabel = repository.nowLabel()
                        )
                    )
                } else if (type in setOf(OrderType.LAB, OrderType.ECG, OrderType.TRANSPORT, OrderType.IMAGING, OrderType.PROCEDURE)) {
                    repository.addDoc(
                        "tasks",
                        ClinicalDoc(
                            patientId = patient.id,
                            category = type.label,
                            title = title.trim(),
                            status = TaskStatus.PENDING.name,
                            priority = priority.name,
                            details = "Bed ${patient.bedNumber} · ${patient.fullName} · ${orderDoc.details}",
                            extraA = orderId,
                            extraB = "ID verified|0;Executed / Drawn|0;Labeled & Documented|0;Completed & Handed Over|0",
                            targetRole = UserRole.PARAMEDIC.name,
                            senderName = _liveData.value.staffName,
                            senderRole = _liveData.value.activeRole.name,
                            signedBy = stamp(),
                            timestampLabel = repository.nowLabel()
                        )
                    )
                    repository.addDoc(
                        "alerts",
                        ClinicalDoc(
                            patientId = patient.id,
                            category = "Dispatch",
                            title = "${priority.label} ${type.label}: $title",
                            body = "${patient.fullName} (Bed ${patient.bedNumber})",
                            priority = priority.name,
                            targetRole = UserRole.PARAMEDIC.name,
                            signedBy = stamp(),
                            timestampLabel = repository.nowLabel()
                        )
                    )
                }
                toast(if (needsPharmacy) "Order sent to Pharmacist Queue" else "Order dispatched to Ward Queue")
            }.onFailure { toast(it.message ?: "Failed to place order") }
        }
    }

    fun approvePharmacyOrder(order: ClinicalDoc) {
        viewModelScope.launch {
            repository.updateDoc(
                "orders", order.id,
                mapOf(
                    "status" to OrderStatus.ACTIVE.name,
                    "signedBy" to stamp(),
                    "extraD" to (if (order.extraD == "ANTIBIOTIC") "ANTIBIOTIC|VERIFIED" else "VERIFIED")
                )
            ).onSuccess {
                repository.addDoc(
                    "mar",
                    ClinicalDoc(
                        patientId = order.patientId,
                        category = order.category,
                        title = order.title,
                        status = MarStatus.DUE.name,
                        priority = order.priority,
                        details = order.details,
                        extraA = order.id,
                        flagged = order.flagged,
                        signedBy = stamp(),
                        timestampLabel = repository.nowLabel()
                    )
                )
                toast("Order verified & added to Nurse MAR")
            }.onFailure { toast(it.message ?: "Failed to verify") }
        }
    }

    fun flagPharmacyOrder(order: ClinicalDoc, status: OrderStatus, reason: String) {
        viewModelScope.launch {
            repository.updateDoc(
                "orders", order.id,
                mapOf("status" to status.name, "body" to reason, "flagged" to true, "signedBy" to stamp())
            ).onSuccess {
                repository.addDoc(
                    "alerts",
                    ClinicalDoc(
                        patientId = order.patientId,
                        category = "Pharmacy Flag",
                        title = "${status.label}: ${order.title}",
                        body = reason,
                        priority = Priority.URGENT.name,
                        targetRole = UserRole.DOCTOR.name,
                        signedBy = stamp(),
                        timestampLabel = repository.nowLabel()
                    )
                )
                toast("${status.label} sent to Doctor")
            }
        }
    }

    // --- MAR Administration ---

    fun updateMarStatus(mar: ClinicalDoc, status: MarStatus, reason: String = "", dualSignOff: String = "") {
        viewModelScope.launch {
            val updates = mapOf<String, Any>(
                "status" to status.name,
                "body" to reason,
                "extraB" to dualSignOff,
                "signedBy" to stamp(),
                "timestampLabel" to repository.nowDateLabel()
            )
            repository.updateDoc("mar", mar.id, updates)
                .onSuccess { toast("MAR marked ${status.label}") }
                .onFailure { toast(it.message ?: "MAR update failed") }
        }
    }

    // --- Bedside Vitals & NEWS2 ---

    fun recordVitals(
        patient: PatientRecord,
        hr: Int, sbp: Int, dbp: Int, rr: Int, spo2: Int, tempC: Double,
        avpu: AvpuScale, supplementalO2: Boolean, o2Flow: String
    ) {
        viewModelScope.launch {
            val news2 = calculateNews2(hr, sbp, rr, spo2, tempC, avpu, supplementalO2)
            val doc = ClinicalDoc(
                patientId = patient.id,
                category = "NEWS2 ${news2.total}",
                title = "Vitals · NEWS2 ${news2.total} (${news2.acuity.label})",
                status = news2.acuity.name,
                priority = if (news2.total >= 7) Priority.STAT.name else if (news2.total >= 5) Priority.URGENT.name else Priority.ROUTINE.name,
                details = "HR $hr | BP $sbp/$dbp | RR $rr | SpO₂ $spo2%${if (supplementalO2) " (${o2Flow}L O₂)" else " RA"} | T $tempC°C | ${avpu.label}",
                extraA = "$hr|$sbp|$dbp|$rr|$spo2|$tempC",
                extraB = avpu.name,
                extraC = "$supplementalO2|$o2Flow",
                extraD = news2.total.toString(),
                flagged = news2.total >= 5 || news2.hasSingleThree,
                signedBy = stamp(),
                timestampLabel = repository.nowDateLabel()
            )
            repository.addDoc("vitals", doc).onSuccess {
                if (news2.total >= 5 || news2.hasSingleThree) {
                    repository.addDoc(
                        "alerts",
                        ClinicalDoc(
                            patientId = patient.id,
                            category = "NEWS2 Escalation",
                            title = "NEWS2 ${news2.total} Alert — Bed ${patient.bedNumber} (${patient.fullName})",
                            body = "${doc.details}. ${news2.escalationAdvice}",
                            priority = if (news2.total >= 7) Priority.STAT.name else Priority.URGENT.name,
                            targetRole = UserRole.DOCTOR.name,
                            signedBy = stamp(),
                            timestampLabel = repository.nowLabel()
                        )
                    )
                }
                toast("Vitals saved · NEWS2 ${news2.total} (${news2.acuity.label})")
            }.onFailure { toast(it.message ?: "Failed to save vitals") }
        }
    }

    // --- Fluids & Care Logs ---

    fun addFluid(patientId: String, isIntake: Boolean, source: String, volumeMl: Int, note: String) {
        viewModelScope.launch {
            repository.addDoc(
                "fluids",
                ClinicalDoc(
                    patientId = patientId,
                    category = if (isIntake) "INTAKE" else "OUTPUT",
                    title = source.ifBlank { if (isIntake) "Fluid Intake" else "Fluid Output" },
                    details = "${if (isIntake) "+" else "−"}$volumeMl mL",
                    extraA = volumeMl.toString(),
                    body = note,
                    signedBy = stamp(),
                    timestampLabel = repository.nowDateLabel()
                )
            ).onSuccess { toast("Fluid balance updated") }
        }
    }

    fun addCareLog(patientId: String, category: String, site: String, assessment: String) {
        viewModelScope.launch {
            repository.addDoc(
                "careLogs",
                ClinicalDoc(
                    patientId = patientId,
                    category = category,
                    title = site,
                    body = assessment,
                    signedBy = stamp(),
                    timestampLabel = repository.nowDateLabel()
                )
            ).onSuccess { toast("$category log saved") }
        }
    }

    // --- Lab & Imaging Results ---

    fun addLabResult(patient: PatientRecord, panel: String, testName: String, value: String, unit: String, refRange: String, flag: LabFlag) {
        viewModelScope.launch {
            repository.addDoc(
                "labs",
                ClinicalDoc(
                    patientId = patient.id,
                    category = panel.ifBlank { "Lab / Diagnostic" },
                    title = testName,
                    details = "$value $unit",
                    extraA = value,
                    extraB = unit,
                    extraC = refRange,
                    status = flag.name,
                    priority = if (flag == LabFlag.CRITICAL) Priority.STAT.name else Priority.ROUTINE.name,
                    flagged = flag != LabFlag.NORMAL,
                    acknowledged = flag == LabFlag.NORMAL,
                    signedBy = stamp(),
                    timestampLabel = repository.nowDateLabel()
                )
            ).onSuccess {
                if (flag == LabFlag.CRITICAL) {
                    repository.addDoc(
                        "alerts",
                        ClinicalDoc(
                            patientId = patient.id,
                            category = "Critical Result",
                            title = "Critical $testName: $value $unit (Bed ${patient.bedNumber})",
                            body = "${patient.fullName} · Ref: $refRange",
                            priority = Priority.STAT.name,
                            targetRole = UserRole.DOCTOR.name,
                            signedBy = stamp(),
                            timestampLabel = repository.nowLabel()
                        )
                    )
                }
                toast("Result saved")
            }
        }
    }

    fun acknowledgeLab(lab: ClinicalDoc) {
        viewModelScope.launch {
            repository.updateDoc("labs", lab.id, mapOf("acknowledged" to true, "signedBy" to stamp()))
                .onSuccess { toast("Result acknowledged") }
        }
    }

    // --- Dispatch Tasks ---

    fun addManualTask(patientId: String, category: String, title: String, details: String, priority: Priority) {
        viewModelScope.launch {
            repository.addDoc(
                "tasks",
                ClinicalDoc(
                    patientId = patientId,
                    category = category,
                    title = title,
                    status = TaskStatus.PENDING.name,
                    priority = priority.name,
                    details = details,
                    extraB = "ID verified|0;Prepared / Drawn|0;Labeled & Checked|0;Completed|0",
                    targetRole = UserRole.PARAMEDIC.name,
                    senderName = _liveData.value.staffName,
                    senderRole = _liveData.value.activeRole.name,
                    signedBy = stamp(),
                    timestampLabel = repository.nowLabel()
                )
            ).onSuccess { toast("Task queued") }
        }
    }

    fun toggleTaskStep(task: ClinicalDoc, stepIndex: Int) {
        viewModelScope.launch {
            val steps = task.extraB.split(";").filter { it.isNotBlank() }.toMutableList()
            if (stepIndex !in steps.indices) return@launch
            val pair = steps[stepIndex].split("|")
            val label = pair.getOrElse(0) { "Step" }
            val cur = pair.getOrElse(1) { "0" } == "1"
            steps[stepIndex] = "$label|${if (!cur) "1" else "0"}"
            val doneCount = steps.count { it.endsWith("|1") }
            val newStatus = when {
                doneCount == steps.size -> TaskStatus.COMPLETED.name
                doneCount > 0 -> TaskStatus.IN_PROGRESS.name
                else -> TaskStatus.PENDING.name
            }
            repository.updateDoc("tasks", task.id, mapOf("extraB" to steps.joinToString(";"), "status" to newStatus, "signedBy" to stamp()))
        }
    }

    // --- ATMIST Handover ---

    fun submitAtmist(bed: String, ageSex: String, time: String, mech: String, inj: String, signs: String, tx: String) {
        viewModelScope.launch {
            repository.addDoc(
                "atmist",
                ClinicalDoc(
                    category = "ATMIST",
                    title = "Bed $bed · $ageSex ($time)",
                    body = "M: $mech\nI: $inj\nS: $signs\nT: $tx",
                    details = mech,
                    signedBy = stamp(),
                    timestampLabel = repository.nowDateLabel()
                )
            ).onSuccess {
                repository.addDoc(
                    "alerts",
                    ClinicalDoc(
                        category = "ATMIST",
                        title = "Pre-Hospital Handover · Bed $bed ($ageSex)",
                        body = "$mech · $signs",
                        priority = Priority.URGENT.name,
                        signedBy = stamp(),
                        timestampLabel = repository.nowLabel()
                    )
                )
                toast("ATMIST handover logged")
            }
        }
    }

    // --- Team Intercommunication Messages ---

    fun sendMessage(channel: String, text: String, priority: Priority, patientId: String = "", targetRole: String = "") {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addDoc(
                "messages",
                ClinicalDoc(
                    patientId = patientId,
                    channel = channel,
                    priority = priority.name,
                    targetRole = targetRole,
                    senderName = _liveData.value.staffName,
                    senderRole = _liveData.value.activeRole.name,
                    body = text.trim(),
                    signedBy = stamp(),
                    timestampLabel = repository.nowLabel()
                )
            ).onSuccess {
                if (priority == Priority.STAT) {
                    repository.addDoc(
                        "alerts",
                        ClinicalDoc(
                            patientId = patientId,
                            category = "STAT Message",
                            title = "STAT from ${_liveData.value.staffName}",
                            body = text.trim().take(200),
                            priority = Priority.STAT.name,
                            signedBy = stamp(),
                            timestampLabel = repository.nowLabel()
                        )
                    )
                }
            }.onFailure { toast(it.message ?: "Message failed to send") }
        }
    }

    // --- Alerts ---

    fun acknowledgeAlert(alertId: String) {
        viewModelScope.launch {
            repository.updateDoc("alerts", alertId, mapOf("acknowledged" to true, "signedBy" to stamp()))
        }
    }

    fun acknowledgeAllAlerts() {
        viewModelScope.launch {
            _liveData.value.alerts.filter { !it.acknowledged }.forEach {
                repository.updateDoc("alerts", it.id, mapOf("acknowledged" to true, "signedBy" to stamp()))
            }
            toast("All alerts acknowledged")
        }
    }

    // --- SBAR & Discharge Summaries ---

    fun saveSummary(patientId: String, category: String, title: String, body: String, markDischargeReady: Boolean = false) {
        viewModelScope.launch {
            repository.addDoc(
                "summaries",
                ClinicalDoc(
                    patientId = patientId,
                    category = category,
                    title = title,
                    body = body,
                    signedBy = stamp(),
                    timestampLabel = repository.nowDateLabel()
                )
            ).onSuccess {
                if (category == "DISCHARGE") {
                    repository.updatePatientFields(patientId, mapOf("dischargeReady" to markDischargeReady))
                }
                toast("$title saved & signed")
            }
        }
    }

    // --- Real AI Case Summary & Management Guidance (Firebase AI Logic) ---

    fun generateAiCaseSummary(patient: PatientRecord) {
        val d = _liveData.value
        val ptVitals = d.vitals.filter { it.patientId == patient.id }.take(5)
        val ptLabs = d.labs.filter { it.patientId == patient.id }
        val ptOrders = d.orders.filter { it.patientId == patient.id }
        val ptMar = d.mar.filter { it.patientId == patient.id }.take(10)
        val ptNotes = d.notes.filter { it.patientId == patient.id }.take(6)
        val ptFluids = d.fluids.filter { it.patientId == patient.id }
        val ptCare = d.careLogs.filter { it.patientId == patient.id }.take(6)

        val intake = ptFluids.filter { it.category == "INTAKE" }.sumOf { it.extraA.toIntOrNull() ?: 0 }
        val output = ptFluids.filter { it.category == "OUTPUT" }.sumOf { it.extraA.toIntOrNull() ?: 0 }

        val chartPrompt = buildString {
            appendLine("Summarize this inpatient case and provide practical multidisciplinary management support.")
            appendLine("PATIENT: ${patient.fullName} | Bed ${patient.bedNumber} | MRN: ${patient.mrn.ifBlank { "Not entered" }}")
            appendLine("Age/Sex: ${patient.age.ifBlank { "?" }} / ${patient.sex.ifBlank { "?" }} | Weight: ${patient.weightKg.ifBlank { "?" }} kg | Height: ${patient.heightCm.ifBlank { "?" }} cm | eGFR: ${patient.egfr.ifBlank { "Not entered" }} | Blood Group: ${patient.bloodGroup.ifBlank { "?" }}")
            appendLine("Code Status: ${patient.codeStatus.ifBlank { "Not documented" }} | Allergies: ${patient.allergies.ifBlank { "Not documented" }}")
            appendLine("Primary Diagnosis: ${patient.primaryDiagnosis.ifBlank { "Not entered" }}")
            appendLine("Secondary Problems: ${patient.secondaryProblems.ifBlank { "None entered" }}")
            appendLine("HPI: ${patient.hpi.ifBlank { "Not entered" }}")
            appendLine("PMH: ${patient.pmh.ifBlank { "Not entered" }} | Surgical Hx: ${patient.surgicalHistory.ifBlank { "Not entered" }}")
            appendLine("Home Meds: ${patient.homeMedications.ifBlank { "Not entered" }}")
            appendLine("Diet: ${patient.dietStatus.ifBlank { "Not set" }} | Mobility: ${patient.mobilityStatus.ifBlank { "Not set" }} | Isolation: ${patient.isolationPrecaution.ifBlank { "None" }}")
            appendLine("\nVITALS (${ptVitals.size} recorded):")
            ptVitals.forEach { appendLine("- ${it.timestampLabel}: ${it.details} (${it.title})") }
            appendLine("\nLABS & IMAGING (${ptLabs.size}):")
            ptLabs.forEach { appendLine("- ${it.title}: ${it.details} [${it.status}] Ref: ${it.extraC} (${it.timestampLabel})") }
            appendLine("\nACTIVE / PENDING ORDERS (${ptOrders.size}):")
            ptOrders.forEach { appendLine("- [${it.status}] ${it.category} ${it.title}: ${it.details} ${it.body}") }
            appendLine("\nMAR (${ptMar.size} recent):")
            ptMar.forEach { appendLine("- ${it.title} (${it.details}): ${it.status} ${it.body}") }
            appendLine("\nFLUID BALANCE: Intake +${intake}mL, Output -${output}mL, Net ${intake - output}mL")
            appendLine("\nCARE LOGS (${ptCare.size}):")
            ptCare.forEach { appendLine("- ${it.category} ${it.title}: ${it.body}") }
            appendLine("\nCLINICAL NOTES (${ptNotes.size}):")
            ptNotes.forEach { appendLine("- ${it.category} (${it.timestampLabel}): ${it.title} — ${it.body.take(500)}") }
        }

        viewModelScope.launch {
            aiService.streamClinicalGuidance(chartPrompt).collect { state ->
                _aiState.value = state
                if (state is AiGenerationState.Success) {
                    repository.updatePatientFields(
                        patient.id,
                        mapOf("aiSummary" to state.text.take(8000))
                    )
                }
            }
        }
    }
}
