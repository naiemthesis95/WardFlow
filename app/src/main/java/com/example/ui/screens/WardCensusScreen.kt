package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.ClinicalMonoStyle
import com.example.ui.theme.WardTheme
import com.example.viewmodel.WardLiveData

private enum class CensusFilter(val label: String) {
    ALL("All (20 Beds)"),
    OCCUPIED("Occupied"),
    EMPTY("Available"),
    HIGH_ACUITY("NEWS2 ≥ 5"),
    PENDING("Pending Labs/Rx"),
    DISCHARGE("Discharge Ready")
}

@Composable
fun WardCensusScreen(
    data: WardLiveData,
    selectedPatientId: String?,
    onOpenPatient: (String) -> Unit,
    onAddPatient: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = WardTheme.clinical
    var activeFilter by remember { mutableStateOf(CensusFilter.ALL) }

    val bedMap = remember(data.patients) {
        data.patients.associateBy { it.bedNumber.toInt() }
    }
    val highAcuityCount = remember(data.patients, data.vitals) {
        data.patients.count { (it.latestNews2(data.vitals)?.total ?: 0) >= 5 }
    }
    val unverifiedTotal = remember(data.orders) {
        data.orders.count { it.status in setOf("PENDING_PHARMACY", "NEEDS_CLARIFICATION", "FLAGGED_INTERACTION") }
    }
    val pendingLabsTotal = remember(data.labs) {
        data.labs.count { it.status != "NORMAL" && !it.acknowledged }
    }

    val beds = remember(activeFilter, bedMap, data.vitals, data.orders, data.labs) {
        (1..20).filter { bed ->
            val p = bedMap[bed]
            when (activeFilter) {
                CensusFilter.ALL -> true
                CensusFilter.OCCUPIED -> p != null
                CensusFilter.EMPTY -> p == null
                CensusFilter.HIGH_ACUITY -> p != null && (p.latestNews2(data.vitals)?.total ?: 0) >= 5
                CensusFilter.PENDING -> p != null && (data.unverifiedMeds(p.id) > 0 || data.pendingLabs(p.id) > 0)
                CensusFilter.DISCHARGE -> p?.dischargeReady == true
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Inpatient Ward Census",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            "${data.patients.size} of 20 beds occupied · Real-time ward map",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onAddPatient,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("census_add_patient_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Patient")
                    }
                }
            }

            // KPI Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiTile(
                        label = "Occupied",
                        value = "${data.patients.size}/20",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.Bed,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = "High NEWS2",
                        value = highAcuityCount.toString(),
                        accent = if (highAcuityCount > 0) c.critical else c.stable,
                        icon = Icons.Rounded.MonitorHeart,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiTile(
                        label = "Rx Pending",
                        value = unverifiedTotal.toString(),
                        accent = c.pharmacistAccent,
                        icon = Icons.Rounded.Medication,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = "Lab Alerts",
                        value = pendingLabsTotal.toString(),
                        accent = if (pendingLabsTotal > 0) c.urgent else MaterialTheme.colorScheme.onSurfaceVariant,
                        icon = Icons.Rounded.Science,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Blank ward notice when empty
            if (data.patients.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Ward is currently blank",
                        subtitle = "No default cases are loaded. Tap \"Add Patient\" to admit a new patient into any bed (1–20) with only the fields you choose to enter.",
                        icon = Icons.Rounded.Hotel,
                        actionLabel = "Add New Patient",
                        onAction = onAddPatient
                    )
                }
            }

            // Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CensusFilter.entries) { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("census_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (beds.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No beds match this filter",
                        subtitle = "Select \"All (20 Beds)\" to inspect every bed on the ward.",
                        icon = Icons.Rounded.FilterListOff
                    )
                }
            } else {
                items(beds, key = { it }) { bed ->
                    val patient = bedMap[bed]
                    if (patient != null) {
                        OccupiedBedCard(
                            bed = bed,
                            patient = patient,
                            news2 = patient.latestNews2(data.vitals),
                            unverifiedMeds = data.unverifiedMeds(patient.id),
                            pendingLabs = data.pendingLabs(patient.id),
                            isSelected = patient.id == selectedPatientId,
                            onClick = { onOpenPatient(patient.id) }
                        )
                    } else {
                        AvailableBedRow(bed = bed, onAdd = onAddPatient)
                    }
                }
            }

            item { DisclaimerStrip() }
        }
    }
}

@Composable
private fun OccupiedBedCard(
    bed: Int,
    patient: PatientRecord,
    news2: News2Result?,
    unverifiedMeds: Int,
    pendingLabs: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val c = WardTheme.clinical
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        news2 != null && news2.acuity == AcuityLevel.HIGH -> c.critical.copy(alpha = 0.65f)
        news2 != null && (news2.acuity == AcuityLevel.MEDIUM || news2.acuity == AcuityLevel.LOW_MEDIUM) -> c.urgent.copy(alpha = 0.55f)
        else -> c.cardBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("bed_card_$bed"),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "B%02d".format(bed),
                        style = ClinicalMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        patient.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOfNotNull(
                        patient.age.takeIf { it.isNotBlank() }?.let { "${it}y" },
                        patient.sex.takeIf { it.isNotBlank() },
                        patient.mrn.takeIf { it.isNotBlank() }?.let { "MRN $it" }
                    ).joinToString(" · ")
                    Text(
                        meta.ifBlank { "Demographics not yet entered" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                News2Badge(news2, compact = true)
            }

            if (patient.primaryDiagnosis.isNotBlank()) {
                Text(
                    patient.primaryDiagnosis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AllergyBannerText(patient.allergies, compact = true)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (patient.codeStatus.isNotBlank()) {
                    StatusPill(
                        text = patient.codeStatus,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (pendingLabs > 0) {
                    StatusPill(
                        text = "$pendingLabs Lab${if (pendingLabs > 1) "s" else ""}",
                        containerColor = c.urgentContainer,
                        contentColor = c.urgent
                    )
                }
                if (unverifiedMeds > 0) {
                    StatusPill(
                        text = "$unverifiedMeds Rx",
                        containerColor = c.pharmacistAccent.copy(alpha = 0.14f),
                        contentColor = c.pharmacistAccent
                    )
                }
                if (patient.dischargeReady) {
                    StatusPill(
                        text = "D/C Ready",
                        containerColor = c.stableContainer,
                        contentColor = c.stable
                    )
                }
            }
        }
    }
}

@Composable
private fun AvailableBedRow(bed: Int, onAdd: () -> Unit) {
    val c = WardTheme.clinical
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onAdd)
            .testTag("empty_bed_$bed"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, c.cardBorder.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "B%02d".format(bed),
                style = ClinicalMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Available — Empty Bed",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Rounded.AddCircleOutline,
                contentDescription = "Admit patient to Bed $bed",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
