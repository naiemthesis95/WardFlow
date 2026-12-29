package com.example.ui.screens.chart

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.WardTheme

@Composable
fun ChartNotesTab(
    notes: List<ClinicalDoc>,
    onAddNote: (NoteType, String, String, String, String, String, String) -> Unit
) {
    val c = WardTheme.clinical
    var showComposer by remember { mutableStateOf(false) }
    var noteType by remember { mutableStateOf(NoteType.SOAP) }
    var title by remember { mutableStateOf("") }
    var subj by remember { mutableStateOf("") }
    var obj by remember { mutableStateOf("") }
    var assess by remember { mutableStateOf("") }
    var plan by remember { mutableStateOf("") }
    var freeBody by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Clinical Notes", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { showComposer = !showComposer },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_note_composer")
                ) {
                    Icon(if (showComposer) Icons.Rounded.Close else Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showComposer) "Close" else "New Note")
                }
            }
        }

        if (showComposer) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(NoteType.entries) { nt ->
                                FilterChip(
                                    selected = noteType == nt,
                                    onClick = { noteType = nt },
                                    label = { Text(nt.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        if (noteType == NoteType.SOAP) {
                            Text("Optional clinical checklists (blank by default):", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    AssistChip(
                                        onClick = {
                                            title = "Sepsis Six Review"
                                            plan = "1) Blood cultures 2) IV antibiotics 3) Lactate 4) IV fluids 5) O₂ target 6) Hourly urine output"
                                        },
                                        label = { Text("Sepsis Six") }
                                    )
                                }
                                item {
                                    AssistChip(
                                        onClick = {
                                            title = "DKA Management Review"
                                            plan = "1) IV fluids 2) Fixed-rate insulin infusion 3) Hourly glucose/ketones 4) K+ replacement"
                                        },
                                        label = { Text("DKA") }
                                    )
                                }
                                item {
                                    AssistChip(
                                        onClick = {
                                            title = "Chest Pain Evaluation"
                                            plan = "1) 12-lead ECG 2) Serial troponin 3) O₂ if hypoxic 4) Risk stratification"
                                        },
                                        label = { Text("Chest Pain") }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(title, { title = it }, label = { Text("Note Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        if (noteType == NoteType.SOAP) {
                            OutlinedTextField(subj, { subj = it }, label = { Text("Subjective (S)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            OutlinedTextField(obj, { obj = it }, label = { Text("Objective (O)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            OutlinedTextField(assess, { assess = it }, label = { Text("Assessment (A)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            OutlinedTextField(plan, { plan = it }, label = { Text("Plan (P)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        } else {
                            OutlinedTextField(freeBody, { freeBody = it }, label = { Text("Clinical Note Content") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                        }
                        Button(
                            onClick = {
                                onAddNote(noteType, title, subj, obj, assess, plan, freeBody)
                                title = ""; subj = ""; obj = ""; assess = ""; plan = ""; freeBody = ""
                                showComposer = false
                            },
                            enabled = title.isNotBlank() || subj.isNotBlank() || obj.isNotBlank() || assess.isNotBlank() || plan.isNotBlank() || freeBody.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sign_save_note_button")
                        ) {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign & Save Note")
                        }
                    }
                }
            }
        }

        if (notes.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No clinical notes yet",
                    subtitle = "Tap \"New Note\" to author a blank SOAP, admission, nursing, pharmacy, or procedure note.",
                    icon = Icons.Rounded.Description
                )
            }
        } else {
            items(notes, key = { it.id }) { note ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, c.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(note.category, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(note.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        }
                        if (note.body.isNotBlank()) {
                            Text(note.body, style = MaterialTheme.typography.bodyMedium)
                        }
                        AuditStampRow(note.signedBy, note.timestampLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun ChartOrdersTab(
    patient: PatientRecord,
    orders: List<ClinicalDoc>,
    activeRole: UserRole,
    onPlaceOrder: (OrderType, String, String, String, String, Priority, Boolean, Boolean) -> Unit,
    onApproveRx: (ClinicalDoc) -> Unit,
    onFlagRx: (ClinicalDoc, OrderStatus, String) -> Unit
) {
    val c = WardTheme.clinical
    var showForm by remember { mutableStateOf(false) }
    var orderType by remember { mutableStateOf(OrderType.MEDICATION) }
    var title by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("") }
    var route by remember { mutableStateOf("") }
    var freq by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(Priority.ROUTINE) }
    var highAlert by remember { mutableStateOf(false) }
    var isAbx by remember { mutableStateOf(false) }
    var flagDialogOrder by remember { mutableStateOf<ClinicalDoc?>(null) }
    var flagReason by remember { mutableStateOf("") }

    flagDialogOrder?.let { target ->
        AlertDialog(
            onDismissRequest = { flagDialogOrder = null },
            title = { Text("Flag / Clarify Order") },
            text = {
                OutlinedTextField(
                    value = flagReason,
                    onValueChange = { flagReason = it },
                    label = { Text("Clinical concern / clarification needed") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onFlagRx(target, OrderStatus.NEEDS_CLARIFICATION, flagReason.trim())
                        flagReason = ""; flagDialogOrder = null
                    },
                    enabled = flagReason.isNotBlank()
                ) { Text("Send to Doctor") }
            },
            dismissButton = { TextButton(onClick = { flagDialogOrder = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Orders (CPOE)", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { showForm = !showForm },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_order_form")
                ) {
                    Icon(if (showForm) Icons.Rounded.Close else Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showForm) "Close" else "New Order")
                }
            }
        }

        if (showForm) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Closed-loop routing: Meds/IVs → Pharmacist → Nurse MAR. Labs/ECG/Transport → Tech Queue.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(OrderType.entries) { ot ->
                                FilterChip(
                                    selected = orderType == ot,
                                    onClick = { orderType = ot },
                                    label = { Text(ot.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        OutlinedTextField(title, { title = it }, label = { Text("Order / Drug / Study Name *") }, modifier = Modifier.fillMaxWidth().testTag("order_title_input"), singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(dose, { dose = it }, label = { Text("Dose") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(route, { route = it }, label = { Text("Route") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(freq, { freq = it }, label = { Text("Frequency") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(Priority.entries) { p ->
                                FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                            }
                        }
                        if (orderType == OrderType.MEDICATION || orderType == OrderType.IV_FLUID) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = highAlert, onCheckedChange = { highAlert = it })
                                    Text("High-Alert (Dual sign-off)", style = MaterialTheme.typography.bodySmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = isAbx, onCheckedChange = { isAbx = it })
                                    Text("Antibiotic", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        if (patient.allergies.isNotBlank() && !patient.allergies.equals("NKDA", true)) {
                            AllergyBannerText(patient.allergies, compact = true)
                        }
                        Button(
                            onClick = {
                                onPlaceOrder(orderType, title, dose, route, freq, priority, highAlert, isAbx)
                                title = ""; dose = ""; route = ""; freq = ""; priority = Priority.ROUTINE; highAlert = false; isAbx = false
                                showForm = false
                            },
                            enabled = title.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("submit_order_button")
                        ) { Text("Sign & Place Order") }
                    }
                }
            }
        }

        if (orders.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No orders placed yet",
                    subtitle = "Place medication, IV fluid, lab, imaging, ECG, diet, consult, or transport orders with live safety checks.",
                    icon = Icons.Rounded.Assignment
                )
            }
        } else {
            items(orders, key = { it.id }) { order ->
                val status = OrderStatus.entries.firstOrNull { it.name == order.status } ?: OrderStatus.ACTIVE
                val prio = Priority.safeValueOf(order.priority)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (order.flagged) c.urgent.copy(alpha = 0.6f) else c.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PriorityTag(prio)
                            StatusPill(
                                text = status.label,
                                containerColor = when (status) {
                                    OrderStatus.PENDING_PHARMACY -> c.pharmacistAccent.copy(alpha = 0.14f)
                                    OrderStatus.NEEDS_CLARIFICATION, OrderStatus.FLAGGED_INTERACTION -> c.criticalContainer
                                    OrderStatus.ACTIVE -> c.stableContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = when (status) {
                                    OrderStatus.PENDING_PHARMACY -> c.pharmacistAccent
                                    OrderStatus.NEEDS_CLARIFICATION, OrderStatus.FLAGGED_INTERACTION -> c.critical
                                    OrderStatus.ACTIVE -> c.stable
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Spacer(Modifier.weight(1f))
                            Text(order.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(order.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        if (order.details.isNotBlank()) Text(order.details, style = MaterialTheme.typography.bodySmall)
                        if (order.body.isNotBlank()) {
                            Text(order.body, style = MaterialTheme.typography.bodySmall, color = c.critical)
                        }
                        if (status == OrderStatus.PENDING_PHARMACY && activeRole == UserRole.PHARMACIST) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onApproveRx(order) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("Approve → MAR")
                                }
                                OutlinedButton(onClick = { flagDialogOrder = order }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Clarify")
                                }
                            }
                        }
                        AuditStampRow(order.signedBy, order.timestampLabel)
                    }
                }
            }
        }
    }
}
