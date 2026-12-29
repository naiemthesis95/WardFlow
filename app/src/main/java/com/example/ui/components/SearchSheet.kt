package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.ClinicalDoc
import com.example.model.PatientRecord
import com.example.model.latestNews2
import com.example.ui.theme.ClinicalMonoStyle
import com.example.ui.theme.WardTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchSheet(
    query: String,
    patients: List<PatientRecord>,
    vitals: List<ClinicalDoc>,
    onQueryChange: (String) -> Unit,
    onSelectPatient: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val matches = remember(query, patients) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) patients
        else patients.filter {
            it.fullName.lowercase().contains(q) ||
                it.mrn.lowercase().contains(q) ||
                it.bedNumber.toString().contains(q) ||
                it.primaryDiagnosis.lowercase().contains(q)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .heightIn(max = 500.dp)
        ) {
            Text("Search Entered Patients", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search name, MRN, bed #, or diagnosis…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            if (matches.isEmpty()) {
                EmptyStateCard(
                    title = if (patients.isEmpty()) "No patients entered yet" else "No matching patients",
                    subtitle = if (patients.isEmpty()) "Add a new patient to start charting." else "Try a different name, MRN, or bed number.",
                    icon = Icons.Rounded.SearchOff
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    items(matches, key = { it.id }) { p ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onSelectPatient(p.id) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WardTheme.clinical.cardBorder),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text("B%02d".format(p.bedNumber), modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), style = ClinicalMonoStyle, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        listOfNotNull(p.age.takeIf { it.isNotBlank() }, p.sex.takeIf { it.isNotBlank() }, p.mrn.takeIf { it.isNotBlank() }).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                News2Badge(p.latestNews2(vitals), compact = true)
                            }
                        }
                    }
                }
            }
        }
    }
}
