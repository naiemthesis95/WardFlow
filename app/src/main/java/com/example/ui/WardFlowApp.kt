package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.UserRole
import com.example.ui.components.*
import com.example.ui.screens.RoleAccountSetupScreen
import com.example.ui.screens.TasksEngineScreen
import com.example.ui.screens.TeamChatScreen
import com.example.ui.screens.WardCensusScreen
import com.example.ui.screens.chart.PatientChartScreen
import com.example.ui.screens.roles.*
import com.example.ui.theme.WardFlowTheme
import com.example.ui.theme.WardTheme
import com.example.viewmodel.AppSection
import com.example.viewmodel.WardViewModel

private fun navIcon(section: AppSection, selected: Boolean): ImageVector = when (section) {
    AppSection.CENSUS -> if (selected) Icons.Rounded.Bed else Icons.Outlined.Bed
    AppSection.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    AppSection.TASKS -> if (selected) Icons.Rounded.Checklist else Icons.Outlined.Checklist
    AppSection.MESSAGES -> if (selected) Icons.Rounded.Forum else Icons.Outlined.Forum
}

@Composable
fun WardFlowApp(
    viewModel: WardViewModel,
    onSignOut: () -> Unit
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val data by viewModel.liveData.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.toastMessage) {
        ui.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearToast()
        }
    }

    WardFlowTheme(darkTheme = ui.darkMode) {
        if (!data.profileLoaded) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text("Loading your ward workspace…", style = MaterialTheme.typography.bodyMedium)
                }
            }
            return@WardFlowTheme
        }

        if (data.staffProfile == null || ui.showAccountSetup) {
            RoleAccountSetupScreen(
                existingProfile = data.staffProfile,
                patientCount = data.patients.size,
                onSaveAccount = { name, role, dept, staffId, openAdd ->
                    viewModel.saveAccount(name, role, dept, staffId, openAdd)
                },
                onSignOut = onSignOut
            )
            return@WardFlowTheme
        }

        val selectedPatient = remember(data.patients, ui.selectedPatientId) {
            data.patients.firstOrNull { it.id == ui.selectedPatientId }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (isExpanded || selectedPatient == null) {
                        WardTopAppBar(
                            staffName = data.staffName,
                            currentRole = data.activeRole,
                            unreadAlertsCount = data.unreadAlerts,
                            darkMode = ui.darkMode,
                            isExpanded = isExpanded,
                            onSelectRole = { viewModel.switchActiveRole(it) },
                            onOpenAccount = { viewModel.setAccountSetupVisible(true) },
                            onOpenSearch = { viewModel.setSearchVisible(true) },
                            onOpenAlerts = { viewModel.setAlertsVisible(true) },
                            onToggleDarkMode = { viewModel.toggleDarkMode() },
                            onSignOut = onSignOut
                        )
                    }
                },
                bottomBar = {
                    if (!isExpanded && selectedPatient == null) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            AppSection.entries.forEach { section ->
                                val sel = ui.activeSection == section
                                NavigationBarItem(
                                    selected = sel,
                                    onClick = { viewModel.setSection(section) },
                                    icon = { Icon(navIcon(section, sel), contentDescription = section.label) },
                                    label = { Text(section.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${section.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(if (!isExpanded && selectedPatient != null) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
                ) {
                    data.errorBanner?.let { err ->
                        Surface(
                            color = WardTheme.clinical.criticalContainer,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(err, style = MaterialTheme.typography.bodySmall, color = WardTheme.clinical.critical, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.dismissErrorBanner() }) { Text("Dismiss") }
                            }
                        }
                    }

                    if (isExpanded) {
                        Row(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                Spacer(Modifier.height(8.dp))
                                AppSection.entries.forEach { section ->
                                    val sel = ui.activeSection == section
                                    NavigationRailItem(
                                        selected = sel,
                                        onClick = { viewModel.setSection(section) },
                                        icon = { Icon(navIcon(section, sel), contentDescription = section.label) },
                                        label = { Text(section.label) },
                                        modifier = Modifier.testTag("rail_${section.name.lowercase()}")
                                    )
                                }
                            }
                            VerticalDivider(color = WardTheme.clinical.cardBorder)
                            Box(modifier = Modifier.weight(if (selectedPatient != null) 0.44f else 1f).fillMaxHeight()) {
                                ActiveSectionContent(ui.activeSection, data, ui.selectedPatientId, ui.activeChatChannel, viewModel)
                            }
                            if (selectedPatient != null) {
                                VerticalDivider(color = WardTheme.clinical.cardBorder)
                                Box(modifier = Modifier.weight(0.56f).fillMaxHeight()) {
                                    PatientChartScreen(
                                        patient = selectedPatient,
                                        data = data,
                                        activeTab = ui.activeChartTab,
                                        aiState = aiState,
                                        showBackButton = true,
                                        onBack = { viewModel.closePatientChart() },
                                        onSelectTab = { viewModel.setChartTab(it) },
                                        viewModel = viewModel
                                    )
                                }
                            }
                        }
                    } else {
                        if (selectedPatient != null) {
                            PatientChartScreen(
                                patient = selectedPatient,
                                data = data,
                                activeTab = ui.activeChartTab,
                                aiState = aiState,
                                showBackButton = true,
                                onBack = { viewModel.closePatientChart() },
                                onSelectTab = { viewModel.setChartTab(it) },
                                viewModel = viewModel
                            )
                        } else {
                            ActiveSectionContent(ui.activeSection, data, null, ui.activeChatChannel, viewModel)
                        }
                    }
                }
            }
        }

        if (ui.showAddPatientDialog) {
            AddPatientDialog(
                occupiedBeds = data.patients.map { it.bedNumber }.toSet(),
                onDismiss = { viewModel.setAddPatientVisible(false) },
                onCreate = { record -> viewModel.createPatient(record) }
            )
        }

        if (ui.showAlertsSheet) {
            AlertsSheet(
                alerts = data.alerts,
                onDismiss = { viewModel.setAlertsVisible(false) },
                onAcknowledge = { viewModel.acknowledgeAlert(it) },
                onAcknowledgeAll = { viewModel.acknowledgeAllAlerts() },
                onOpenPatient = { pid -> viewModel.openPatientChart(pid) }
            )
        }

        if (ui.showSearchSheet) {
            SearchSheet(
                query = ui.searchQuery,
                patients = data.patients,
                vitals = data.vitals,
                onQueryChange = { viewModel.updateSearchQuery(it) },
                onSelectPatient = { pid -> viewModel.openPatientChart(pid) },
                onDismiss = { viewModel.setSearchVisible(false) }
            )
        }
    }
}

@Composable
private fun ActiveSectionContent(
    section: AppSection,
    data: com.example.viewmodel.WardLiveData,
    selectedPatientId: String?,
    activeChatChannel: com.example.model.ChatChannel,
    viewModel: WardViewModel
) {
    when (section) {
        AppSection.CENSUS -> WardCensusScreen(
            data = data,
            selectedPatientId = selectedPatientId,
            onOpenPatient = { pid -> viewModel.openPatientChart(pid) },
            onAddPatient = { viewModel.setAddPatientVisible(true) }
        )
        AppSection.DASHBOARD -> when (data.activeRole) {
            UserRole.DOCTOR -> DoctorDashboardScreen(
                data = data,
                onOpenPatient = { pid, tab -> viewModel.openPatientChart(pid, tab) },
                onAddPatient = { viewModel.setAddPatientVisible(true) },
                onAcknowledgeLab = { viewModel.acknowledgeLab(it) }
            )
            UserRole.NURSE -> NurseDashboardScreen(
                data = data,
                onOpenPatient = { pid, tab -> viewModel.openPatientChart(pid, tab) },
                onUpdateMar = { item, status, reason, dual -> viewModel.updateMarStatus(item, status, reason, dual) },
                onAddPatient = { viewModel.setAddPatientVisible(true) }
            )
            UserRole.PHARMACIST -> PharmacistDashboardScreen(
                data = data,
                onApproveRx = { viewModel.approvePharmacyOrder(it) },
                onFlagRx = { order, status, reason -> viewModel.flagPharmacyOrder(order, status, reason) },
                onOpenPatient = { pid, tab -> viewModel.openPatientChart(pid, tab) }
            )
            UserRole.PARAMEDIC -> ParamedicDashboardScreen(
                data = data,
                onToggleTaskStep = { task, idx -> viewModel.toggleTaskStep(task, idx) },
                onAddTask = { pid, cat, title, det, prio -> viewModel.addManualTask(pid, cat, title, det, prio) },
                onSubmitAtmist = { bed, ageSex, time, mech, inj, signs, tx ->
                    viewModel.submitAtmist(bed, ageSex, time, mech, inj, signs, tx)
                }
            )
        }
        AppSection.TASKS -> TasksEngineScreen(
            data = data,
            onOpenPatient = { pid, tab -> viewModel.openPatientChart(pid, tab) }
        )
        AppSection.MESSAGES -> TeamChatScreen(
            data = data,
            activeChannel = activeChatChannel,
            onSelectChannel = { viewModel.setChatChannel(it) },
            onSendMessage = { ch, text, prio, pid, target -> viewModel.sendMessage(ch, text, prio, pid, target) },
            onOpenPatient = { pid -> viewModel.openPatientChart(pid) }
        )
    }
}
