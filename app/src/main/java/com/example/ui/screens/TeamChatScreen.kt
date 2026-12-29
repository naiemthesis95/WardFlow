package com.example.ui.screens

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
import com.example.ui.theme.WardTheme
import com.example.viewmodel.WardLiveData

@Composable
fun TeamChatScreen(
    data: WardLiveData,
    activeChannel: ChatChannel,
    onSelectChannel: (ChatChannel) -> Unit,
    onSendMessage: (channel: String, text: String, priority: Priority, patientId: String, targetRole: String) -> Unit,
    onOpenPatient: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = WardTheme.clinical
    var messageText by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf(Priority.ROUTINE) }
    var linkedPatientId by remember { mutableStateOf("") }
    var targetRole by remember { mutableStateOf("") }
    var showPatientMenu by remember { mutableStateOf(false) }
    var showRoleMenu by remember { mutableStateOf(false) }

    val channelMessages = remember(data.messages, activeChannel) {
        data.messages
            .filter { it.channel == activeChannel.id }
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
    }

    val patientLookup = remember(data.patients) { data.patients.associateBy { it.id } }

    Column(modifier = modifier.fillMaxSize()) {
        // Channel Header & Tabs
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Team Intercommunication", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Real-time multidisciplinary messaging across Doctors, Nurses, Pharmacy, and Paramedic/Tech teams.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChatChannel.entries) { ch ->
                        FilterChip(
                            selected = ch == activeChannel,
                            onClick = { onSelectChannel(ch) },
                            label = { Text(ch.label, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (ch) {
                                        ChatChannel.WARD_GENERAL -> Icons.Rounded.Forum
                                        ChatChannel.HANDOVER -> Icons.Rounded.SwapHoriz
                                        ChatChannel.CRITICAL -> Icons.Rounded.PriorityHigh
                                        ChatChannel.PHARMACY -> Icons.Rounded.Medication
                                        ChatChannel.DISPATCH -> Icons.Rounded.LocalShipping
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("chat_channel_${ch.id}")
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = c.cardBorder)

        // Messages List
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (channelMessages.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No messages in ${activeChannel.label}",
                        subtitle = "Send an update, clinical question, handover note, or STAT escalation below. Messages sync instantly across your account.",
                        icon = Icons.Rounded.ChatBubbleOutline
                    )
                }
            } else {
                items(channelMessages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        msg = msg,
                        patient = patientLookup[msg.patientId],
                        isSelf = msg.senderName == data.staffName && msg.senderRole == data.activeRole.name,
                        onOpenPatient = onOpenPatient
                    )
                }
            }
        }

        HorizontalDivider(color = c.cardBorder)

        // Composer
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    items(Priority.entries) { p ->
                        FilterChip(
                            selected = selectedPriority == p,
                            onClick = { selectedPriority = p },
                            label = { Text(p.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        Box {
                            AssistChip(
                                onClick = { showPatientMenu = true },
                                label = {
                                    val pt = patientLookup[linkedPatientId]
                                    Text(if (pt != null) "Bed ${pt.bedNumber}" else "Link Patient")
                                },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            DropdownMenu(expanded = showPatientMenu, onDismissRequest = { showPatientMenu = false }) {
                                DropdownMenuItem(text = { Text("No patient linked") }, onClick = { linkedPatientId = ""; showPatientMenu = false })
                                data.patients.forEach { pt ->
                                    DropdownMenuItem(
                                        text = { Text("Bed ${pt.bedNumber} · ${pt.fullName}") },
                                        onClick = { linkedPatientId = pt.id; showPatientMenu = false }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Box {
                            AssistChip(
                                onClick = { showRoleMenu = true },
                                label = {
                                    Text(if (targetRole.isBlank()) "All Roles" else "To: ${UserRole.safeValueOf(targetRole).shortLabel}")
                                },
                                leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            DropdownMenu(expanded = showRoleMenu, onDismissRequest = { showRoleMenu = false }) {
                                DropdownMenuItem(text = { Text("All Roles") }, onClick = { targetRole = ""; showRoleMenu = false })
                                UserRole.entries.forEach { role ->
                                    DropdownMenuItem(
                                        text = { Text(role.label) },
                                        onClick = { targetRole = role.name; showRoleMenu = false }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text("Message ${activeChannel.label}…") },
                        modifier = Modifier.weight(1f).testTag("team_chat_input"),
                        maxLines = 3
                    )
                    FilledIconButton(
                        onClick = {
                            onSendMessage(activeChannel.id, messageText, selectedPriority, linkedPatientId, targetRole)
                            messageText = ""
                            selectedPriority = Priority.ROUTINE
                        },
                        enabled = messageText.isNotBlank(),
                        modifier = Modifier.size(48.dp).testTag("team_chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageBubble(
    msg: ClinicalDoc,
    patient: PatientRecord?,
    isSelf: Boolean,
    onOpenPatient: (String) -> Unit
) {
    val c = WardTheme.clinical
    val role = UserRole.safeValueOf(msg.senderRole)
    val accent = roleAccentColor(role)
    val prio = Priority.safeValueOf(msg.priority)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (prio == Priority.STAT) c.criticalContainer.copy(alpha = 0.55f)
        else if (isSelf) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (prio == Priority.STAT) c.critical.copy(alpha = 0.5f) else c.cardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(roleIcon(role), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    msg.senderName.ifBlank { role.shortLabel },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                Text(
                    "· ${role.shortLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                if (prio != Priority.ROUTINE) PriorityTag(prio)
                Text(
                    msg.timestampLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (msg.targetRole.isNotBlank() || patient != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (msg.targetRole.isNotBlank()) {
                        StatusPill(
                            text = "To ${UserRole.safeValueOf(msg.targetRole).shortLabel}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (patient != null) {
                        AssistChip(
                            onClick = { onOpenPatient(patient.id) },
                            label = { Text("Bed ${patient.bedNumber} · ${patient.fullName}", maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
