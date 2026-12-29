package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.PatientRecord

/**
 * 100% blank Add New Patient dialog — zero default dummy values.
 * Only Full Name and Bed Number (1–20) are required to initialize the chart.
 */
@Composable
fun AddPatientDialog(
    occupiedBeds: Set<Long>,
    onDismiss: () -> Unit,
    onCreate: (PatientRecord) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var bedStr by remember { mutableStateOf("") }
    var mrn by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf("") }
    var weightKg by remember { mutableStateOf("") }
    var egfr by remember { mutableStateOf("") }
    var primaryDx by remember { mutableStateOf("") }
    var allergies by remember { mutableStateOf("") }
    var codeStatus by remember { mutableStateOf("") }
    var attending by remember { mutableStateOf("") }

    val bedNum = bedStr.toLongOrNull()
    val bedValid = bedNum != null && bedNum in 1L..20L
    val bedOccupied = bedNum != null && bedNum in occupiedBeds

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Patient") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "All fields start blank. Enter only what you know now—complete the rest inside the Admission & Hx tab anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = fullName, onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("add_patient_name")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bedStr, onValueChange = { bedStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Bed # (1–20) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = bedStr.isNotBlank() && !bedValid,
                        supportingText = if (bedOccupied) ({ Text("Currently occupied") }) else null,
                        singleLine = true, modifier = Modifier.weight(1f).testTag("add_patient_bed")
                    )
                    OutlinedTextField(
                        value = mrn, onValueChange = { mrn = it },
                        label = { Text("MRN / ID") },
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Age") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sex, onValueChange = { sex = it }, label = { Text("Sex") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weightKg, onValueChange = { weightKg = it }, label = { Text("Weight (kg)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = egfr, onValueChange = { egfr = it }, label = { Text("eGFR") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = primaryDx, onValueChange = { primaryDx = it }, label = { Text("Primary Diagnosis / Presenting Problem") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = allergies, onValueChange = { allergies = it }, label = { Text("Allergies (leave blank or type NKDA)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = codeStatus, onValueChange = { codeStatus = it }, label = { Text("Code Status (e.g., Full Code / DNR)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = attending, onValueChange = { attending = it }, label = { Text("Attending Physician") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        PatientRecord(
                            fullName = fullName.trim(),
                            bedNumber = bedNum ?: 1L,
                            mrn = mrn.trim(),
                            age = age.trim(),
                            sex = sex.trim(),
                            weightKg = weightKg.trim(),
                            egfr = egfr.trim(),
                            primaryDiagnosis = primaryDx.trim(),
                            allergies = allergies.trim(),
                            codeStatus = codeStatus.trim(),
                            attendingName = attending.trim()
                        )
                    )
                },
                enabled = fullName.isNotBlank() && bedValid,
                modifier = Modifier.testTag("confirm_add_patient_button")
            ) {
                Text("Create Patient Chart")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
