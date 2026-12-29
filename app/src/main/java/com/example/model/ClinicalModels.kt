package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(
    val label: String,
    val shortLabel: String,
    val defaultTitle: String
) {
    DOCTOR("Doctor / Resident", "Doctor", "Physician / Resident"),
    NURSE("Nurse", "Nurse", "Registered Nurse"),
    PHARMACIST("Pharmacist", "Pharmacy", "Clinical Pharmacist"),
    PARAMEDIC("Paramedic / Tech", "Para / Tech", "Paramedic / Ward Technician");

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DOCTOR
    }
}

enum class Priority(val label: String, val sortRank: Int) {
    STAT("STAT", 0),
    URGENT("Urgent", 1),
    ROUTINE("Routine", 2);

    companion object {
        fun safeValueOf(raw: String?): Priority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ROUTINE
    }
}

enum class AcuityLevel(val label: String) {
    NONE("No Vitals"),
    LOW("Low"),
    LOW_MEDIUM("Low-Med"),
    MEDIUM("Medium"),
    HIGH("High")
}

enum class AvpuScale(val label: String, val shortCode: String) {
    ALERT("Alert", "A"),
    CONFUSION("New Confusion", "C"),
    VOICE("Voice", "V"),
    PAIN("Pain", "P"),
    UNRESPONSIVE("Unresponsive", "U");

    companion object {
        fun safeValueOf(raw: String?): AvpuScale =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.shortCode.equals(raw, ignoreCase = true) } ?: ALERT
    }
}

enum class OrderType(val label: String) {
    MEDICATION("Medication"),
    IV_FLUID("IV Fluid"),
    LAB("Lab Draw"),
    IMAGING("Imaging"),
    DIET("Diet"),
    CONSULT("Consult"),
    ECG("Bedside ECG"),
    TRANSPORT("Transport"),
    PROCEDURE("Procedure")
}

enum class OrderStatus(val label: String) {
    PENDING_PHARMACY("Pending Rx Review"),
    NEEDS_CLARIFICATION("Needs Clarification"),
    FLAGGED_INTERACTION("Interaction Flag"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    DISCONTINUED("Discontinued")
}

enum class MarStatus(val label: String) {
    DUE("Due"),
    OVERDUE("Overdue"),
    GIVEN("Given"),
    HELD("Held"),
    REFUSED("Refused")
}

enum class NoteType(val label: String) {
    SOAP("SOAP Progress"),
    PROGRESS("Progress Note"),
    ADMISSION("Admission H&P"),
    NURSING("Nursing Note"),
    PHARMACY("Pharmacy Note"),
    PROCEDURE("Procedure Note"),
    ATMIST("ATMIST Handover")
}

enum class TaskStatus(val label: String) {
    PENDING("Queued"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed")
}

enum class LabFlag(val label: String) {
    NORMAL("Normal"),
    HIGH("High"),
    LOW("Low"),
    CRITICAL("Critical")
}

enum class ChatChannel(val id: String, val label: String) {
    WARD_GENERAL("ward-general", "Ward General"),
    HANDOVER("shift-handover", "Shift Handover"),
    CRITICAL("critical-escalations", "Critical Alerts"),
    PHARMACY("pharmacy-consult", "Pharmacy Consult"),
    DISPATCH("dispatch-ops", "Dispatch / Tech")
}

data class News2Result(
    val total: Int,
    val acuity: AcuityLevel,
    val escalationAdvice: String,
    val hasSingleThree: Boolean,
    val breakdown: List<Pair<String, Int>>
)

fun calculateNews2(
    heartRate: Int,
    systolicBp: Int,
    respRate: Int,
    spO2: Int,
    tempC: Double,
    avpu: AvpuScale,
    supplementalO2: Boolean
): News2Result {
    val rrScore = when {
        respRate <= 8 -> 3
        respRate in 9..11 -> 1
        respRate in 12..20 -> 0
        respRate in 21..24 -> 2
        else -> 3
    }
    val spo2Score = when {
        spO2 <= 91 -> 3
        spO2 in 92..93 -> 2
        spO2 in 94..95 -> 1
        else -> 0
    }
    val o2Score = if (supplementalO2) 2 else 0
    val sbpScore = when {
        systolicBp <= 90 -> 3
        systolicBp in 91..100 -> 2
        systolicBp in 101..110 -> 1
        systolicBp in 111..219 -> 0
        else -> 3
    }
    val hrScore = when {
        heartRate <= 40 -> 3
        heartRate in 41..50 -> 1
        heartRate in 51..90 -> 0
        heartRate in 91..110 -> 1
        heartRate in 111..130 -> 2
        else -> 3
    }
    val avpuScore = if (avpu == AvpuScale.ALERT) 0 else 3
    val tempScore = when {
        tempC <= 35.0 -> 3
        tempC <= 36.0 -> 1
        tempC <= 38.0 -> 0
        tempC <= 39.0 -> 1
        else -> 2
    }
    val parts = listOf(
        "RR" to rrScore,
        "SpO₂" to spo2Score,
        "O₂" to o2Score,
        "SBP" to sbpScore,
        "HR" to hrScore,
        "AVPU" to avpuScore,
        "Temp" to tempScore
    )
    val total = parts.sumOf { it.second }
    val singleThree = parts.any { it.second == 3 }
    val acuity = when {
        total >= 7 -> AcuityLevel.HIGH
        total in 5..6 -> AcuityLevel.MEDIUM
        singleThree -> AcuityLevel.LOW_MEDIUM
        else -> AcuityLevel.LOW
    }
    val advice = when (acuity) {
        AcuityLevel.HIGH -> "Emergency response: Immediate bedside review & continuous monitoring."
        AcuityLevel.MEDIUM -> "Urgent escalation: Notify ward doctor for assessment within 30 min."
        AcuityLevel.LOW_MEDIUM -> "Single extreme parameter (score 3): Prompt clinical review required."
        AcuityLevel.LOW -> "Routine inpatient monitoring per ward protocol."
        AcuityLevel.NONE -> "Record bedside vitals to compute NEWS2 score."
    }
    return News2Result(total, acuity, advice, singleThree, parts)
}

@Keep
@IgnoreExtraProperties
data class StaffProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = UserRole.DOCTOR.name,
    val department: String = "",
    val staffId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val userRole: UserRole get() = UserRole.safeValueOf(role)
}

@Keep
@IgnoreExtraProperties
data class PatientRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mrn: String = "",
    val bedNumber: Long = 1L,
    val fullName: String = "",
    val age: String = "",
    val sex: String = "",
    val weightKg: String = "",
    val heightCm: String = "",
    val egfr: String = "",
    val bloodGroup: String = "",
    val admissionDate: String = "",
    val primaryDiagnosis: String = "",
    val secondaryProblems: String = "",
    val hpi: String = "",
    val pmh: String = "",
    val surgicalHistory: String = "",
    val familyHistory: String = "",
    val socialHistory: String = "",
    val homeMedications: String = "",
    val codeStatus: String = "",
    val allergies: String = "",
    val attendingName: String = "",
    val residentName: String = "",
    val nurseName: String = "",
    val isolationPrecaution: String = "",
    val dietStatus: String = "",
    val mobilityStatus: String = "",
    val aiSummary: String = "",
    val aiManagement: String = "",
    val dischargeReady: Boolean = false,
    val roundedToday: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Unified Firestore clinical entry backing notes, orders, MAR, vitals, labs, fluids,
 * careLogs, tasks, messages, alerts, atmist, and summaries with strict rule parity.
 */
@Keep
@IgnoreExtraProperties
data class ClinicalDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val category: String = "",
    val title: String = "",
    val status: String = "",
    val priority: String = "",
    val channel: String = "",
    val senderName: String = "",
    val senderRole: String = "",
    val targetRole: String = "",
    val body: String = "",
    val details: String = "",
    val signedBy: String = "",
    val timestampLabel: String = "",
    val extraA: String = "",
    val extraB: String = "",
    val extraC: String = "",
    val extraD: String = "",
    val flagged: Boolean = false,
    val acknowledged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun ClinicalDoc.toNews2OrNull(): News2Result? {
    // Stored cleanly: extraA = "hr|sbp|dbp|rr|spo2|temp", extraB = "AVPU", extraC = "true/false|flow"
    val parts = extraA.split("|")
    if (parts.size < 6) return null
    val hr = parts[0].toIntOrNull() ?: return null
    val sbp = parts[1].toIntOrNull() ?: return null
    val rr = parts[3].toIntOrNull() ?: return null
    val spo2 = parts[4].toIntOrNull() ?: return null
    val temp = parts[5].toDoubleOrNull() ?: return null
    val avpu = AvpuScale.safeValueOf(extraB)
    val o2 = extraC.startsWith("true", ignoreCase = true)
    return calculateNews2(hr, sbp, rr, spo2, temp, avpu, o2)
}

fun PatientRecord.latestVitals(allVitals: List<ClinicalDoc>): ClinicalDoc? =
    allVitals.filter { it.patientId == id }.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }

fun PatientRecord.latestNews2(allVitals: List<ClinicalDoc>): News2Result? =
    latestVitals(allVitals)?.toNews2OrNull()
