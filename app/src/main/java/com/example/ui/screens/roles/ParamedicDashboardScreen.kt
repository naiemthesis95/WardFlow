package com.example.ui.screens.roles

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
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.WardTheme
import com.example.viewmodel.WardLiveData

@Composable
fun ParamedicDashboardScreen(
    data: WardLiveData,
    onToggleTaskStep: (ClinicalDoc, Int) -> Unit,
    onAddTask: (String, String, String, String, Priority) -> Unit,
    onSubmitAtmist: (String, String, String, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = WardTheme.clinical
    var showAddTask by remember { mutableStateOf(false) }
    var taskCategory by remember { mutableStateOf("Phlebotomy") }
    var taskTitle by remember { mutableStateOf("") }
    var taskDetails by remember { mutableStateOf("") }
    var taskPriority by remember { mutableStateOf(Priority.ROUTINE) }

    // Blank ATMIST form
    var showAtmist by remember { mutableStateOf(false) }
    var aBed by remember { mutableStateOf("") }
    var aAgeSex by remember { mutableStateOf("") }
    var aTime by remember { mutableStateOf("") }
    var aMech by remember { mutableStateOf("") }
    var aInj by remember { mutableStateOf("") }
    var aSigns by remember { mutableStateOf("") }
    var aTx by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Paramedic / Technician Dispatch", style = MaterialTheme.typography.headlineSmall)
            Text("Active bedside draws, ECGs, transports, checklists & ATMIST pre-hospital handovers.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAddTask = !showAddTask }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Task")
                }
                OutlinedButton(onClick = { showAtmist = !showAtmist }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ATMIST Form")
                }
            }
        }

        if (showAddTask) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.paramedicAccent)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Queue Manual Dispatch Task", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Phlebotomy", "Bedside ECG", "IV Start", "Nebulization", "Transport", "Catheter")) { cat ->
                                FilterChip(selected = taskCategory == cat, onClick = { taskCategory = cat }, label = { Text(cat, style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                        OutlinedTextField(taskTitle, { taskTitle = it }, label = { Text("Task Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(taskDetails, { taskDetails = it }, label = { Text("Bed / Patient / Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(Priority.entries) { p -> FilterChip(selected = taskPriority == p, onClick = { taskPriority = p }, label = { Text(p.label) }) }
                        }
                        Button(
                            onClick = {
                                onAddTask("", taskCategory, taskTitle.trim(), taskDetails.trim(), taskPriority)
                                taskTitle = ""; taskDetails = ""; taskPriority = Priority.ROUTINE; showAddTask = false
                            },
                            enabled = taskTitle.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Dispatch Task") }
                    }
                }
            }
        }

        if (showAtmist) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.paramedicAccent)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ATMIST Pre-Hospital Handover", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(aBed, { aBed = it }, label = { Text("Target Bed") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(aAgeSex, { aAgeSex = it }, label = { Text("Age / Sex") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(aTime, { aTime = it }, label = { Text("ETA / Time") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(aMech, { aMech = it }, label = { Text("M — Mechanism / Event") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(aInj, { aInj = it }, label = { Text("I — Injuries / Findings") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(aSigns, { aSigns = it }, label = { Text("S — Signs / Vitals") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(aTx, { aTx = it }, label = { Text("T — Pre-Hospital Treatment Given") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                onSubmitAtmist(aBed.trim(), aAgeSex.trim(), aTime.trim(), aMech.trim(), aInj.trim(), aSigns.trim(), aTx.trim())
                                aBed = ""; aAgeSex = ""; aTime = ""; aMech = ""; aInj = ""; aSigns = ""; aTx = ""; showAtmist = false
                            },
                            enabled = aAgeSex.isNotBlank() || aMech.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Log ATMIST Handover") }
                    }
                }
            }
        }

        item { Text("Active Dispatch Board (${data.tasks.count { it.status != "COMPLETED" }} open)", style = MaterialTheme.typography.titleMedium) }
        if (data.tasks.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Dispatch board is clear",
                    subtitle = "Lab, ECG, imaging, procedure, and transport orders route here automatically with verification checklists.",
                    icon = Icons.Rounded.LocalShipping
                )
            }
        } else {
            items(data.tasks, key = { it.id }) { task ->
                val steps = task.extraB.split(";").filter { it.isNotBlank() }
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PriorityTag(Priority.safeValueOf(task.priority))
                            StatusPill(task.status, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.weight(1f))
                            Text(task.category, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(task.title, style = MaterialTheme.typography.titleSmall)
                        if (task.details.isNotBlank()) Text(task.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        steps.forEachIndexed { idx, raw ->
                            val parts = raw.split("|")
                            val label = parts.getOrElse(0) { "Step" }
                            val checked = parts.getOrElse(1) { "0" } == "1"
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = checked, onCheckedChange = { onToggleTaskStep(task, idx) })
                                Text(label, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        AuditStampRow(task.signedBy, task.timestampLabel)
                    }
                }
            }
        }

        if (data.atmist.isNotEmpty()) {
            item { Text("Logged ATMIST Handovers", style = MaterialTheme.typography.titleMedium) }
            items(data.atmist, key = { it.id }) { entry ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.title, style = MaterialTheme.typography.titleSmall)
                        Text(entry.body, style = MaterialTheme.typography.bodySmall)
                        AuditStampRow(entry.signedBy, entry.timestampLabel)
                    }
                }
            }
        }
    }
}
