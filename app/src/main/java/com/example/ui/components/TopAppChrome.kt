package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UserRole
import com.example.ui.theme.ClinicalMonoStyle
import com.example.ui.theme.WardTheme

fun roleIcon(role: UserRole): ImageVector = when (role) {
    UserRole.DOCTOR -> Icons.Rounded.MedicalServices
    UserRole.NURSE -> Icons.Rounded.HealthAndSafety
    UserRole.PHARMACIST -> Icons.Rounded.Medication
    UserRole.PARAMEDIC -> Icons.Rounded.LocalShipping
}

@Composable
fun WardTopAppBar(
    staffName: String,
    currentRole: UserRole,
    unreadAlertsCount: Int,
    darkMode: Boolean,
    isExpanded: Boolean,
    onSelectRole: (UserRole) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAlerts: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onSignOut: () -> Unit
) {
    var showRoleMenu by remember { mutableStateOf(false) }
    val c = WardTheme.clinical
    val accent = roleAccentColor(currentRole)

    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable { onOpenAccount() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MonitorHeart, contentDescription = "WardFlow", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("WardFlow", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                        Text(
                            if (isExpanded) "$staffName · ${currentRole.label}" else staffName,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                // Role Switcher
                Box {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showRoleMenu = true }
                            .testTag("role_switcher_button"),
                        color = accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(roleIcon(currentRole), contentDescription = currentRole.label, tint = accent, modifier = Modifier.size(16.dp))
                            Text(currentRole.shortLabel, style = MaterialTheme.typography.labelMedium, color = accent, maxLines = 1)
                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Switch role", tint = accent, modifier = Modifier.size(16.dp))
                        }
                    }
                    DropdownMenu(expanded = showRoleMenu, onDismissRequest = { showRoleMenu = false }) {
                        UserRole.entries.forEach { role ->
                            DropdownMenuItem(
                                text = { Text(role.label) },
                                leadingIcon = { Icon(roleIcon(role), contentDescription = null, tint = roleAccentColor(role)) },
                                trailingIcon = if (role == currentRole) ({ Icon(Icons.Rounded.Check, contentDescription = null, tint = roleAccentColor(role)) }) else null,
                                onClick = {
                                    onSelectRole(role)
                                    showRoleMenu = false
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Edit Account / Profile") },
                            leadingIcon = { Icon(Icons.Rounded.ManageAccounts, contentDescription = null) },
                            onClick = { showRoleMenu = false; onOpenAccount() }
                        )
                        DropdownMenuItem(
                            text = { Text("Sign Out") },
                            leadingIcon = { Icon(Icons.Rounded.Logout, contentDescription = null, tint = c.critical) },
                            onClick = { showRoleMenu = false; onSignOut() }
                        )
                    }
                }

                IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("global_search_button")) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search patients")
                }
                IconButton(onClick = onToggleDarkMode, modifier = Modifier.testTag("theme_toggle_button")) {
                    Icon(if (darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, contentDescription = "Toggle night shift mode")
                }
                Box {
                    IconButton(onClick = onOpenAlerts, modifier = Modifier.testTag("alerts_bell_button")) {
                        Icon(
                            if (unreadAlertsCount > 0) Icons.Rounded.NotificationsActive else Icons.Outlined.Notifications,
                            contentDescription = "Alerts",
                            tint = if (unreadAlertsCount > 0) c.critical else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (unreadAlertsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(c.critical),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (unreadAlertsCount > 9) "9+" else unreadAlertsCount.toString(),
                                style = ClinicalMonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = c.cardBorder)
        }
    }
}
