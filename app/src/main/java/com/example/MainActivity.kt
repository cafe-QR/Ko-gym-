package com.example

import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthScreen
import com.example.auth.performSignOut
import com.example.data.Expense
import com.example.data.Member
import com.example.data.MembershipPlan
import com.example.data.WhatsAppHelper
import com.example.ui.components.AddEditExpenseSheet
import com.example.ui.components.AddEditMemberSheet
import com.example.ui.components.AddEditPlanSheet
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CsvImportSheet
import com.example.ui.components.MemberDetailSheet
import com.example.ui.components.RecordPaymentSheet
import com.example.ui.components.RenewMemberDialog
import com.example.ui.components.WebhookPayloadDialog
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CanvasLight
import com.example.ui.theme.GoGymTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeSoft
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SlateTextSecondary
import com.example.viewmodel.GymViewModel
import com.example.viewmodel.SnackbarEvent
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GoGymTheme {
                GoGymRoot()
            }
        }
    }
}

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    MEMBERS("Members", Icons.Rounded.Groups, Icons.Outlined.Groups),
    CHECK_IN("Check-In", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    REPORTS("Reports", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
private fun GoGymRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            GoGymAuthenticatedApp(
                uid = user.uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun GoGymAuthenticatedApp(
    uid: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val db = remember(context) {
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    }
    val viewModel: GymViewModel = viewModel(
        key = uid,
        factory = GymViewModel.provideFactory(db)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showAddEditMember by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<Member?>(null) }
    var selectedMember by remember { mutableStateOf<Member?>(null) }
    var renewingMember by remember { mutableStateOf<Member?>(null) }
    var deletingMember by remember { mutableStateOf<Member?>(null) }
    var showCsvImport by remember { mutableStateOf(false) }
    var showAddEditExpense by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var showRecordPayment by remember { mutableStateOf(false) }
    var showAddEditPlan by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<MembershipPlan?>(null) }
    var showWebhookPreview by remember { mutableStateOf(false) }
    var previewWebhookUrl by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SnackbarEvent.Info -> {
                    snackbarHostState.showSnackbar(event.message, duration = SnackbarDuration.Short)
                }
                is SnackbarEvent.UndoCheckIn -> {
                    val res = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.undoCheckIn(event.checkInId)
                    }
                }
            }
        }
    }

    // Back button returns to Home from secondary tabs
    BackHandler(enabled = currentTab != AppTab.HOME) {
        currentTab = AppTab.HOME
    }

    // Zero-permission SAF Document Launchers for CSV Import & Export
    val pickCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val displayName = try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
            } catch (_: Exception) {
                null
            } ?: "members.csv"
            viewModel.parseCsvUri(context, uri, displayName)
            showCsvImport = true
        }
    }

    val exportMembersLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportMembersCsv(context, uri)
    }

    val exportSampleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportSampleCsv(context, uri)
    }

    val exportFinanceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportFinanceCsv(context, uri)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(CanvasLight)) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = CanvasLight,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                when (currentTab) {
                    AppTab.HOME, AppTab.MEMBERS -> {
                        FloatingActionButton(
                            onClick = { editingMember = null; showAddEditMember = true },
                            containerColor = OrangeAccent,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("fab_add_member")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add member")
                        }
                    }
                    AppTab.REPORTS -> {
                        FloatingActionButton(
                            onClick = { editingExpense = null; showAddEditExpense = true },
                            containerColor = OrangeAccent,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("fab_add_expense")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add expense")
                        }
                    }
                    else -> {}
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = Color.White) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = OrangeAccent,
                                    selectedTextColor = NavyDeep,
                                    indicatorColor = OrangeSoft,
                                    unselectedIconColor = SlateTextSecondary,
                                    unselectedTextColor = SlateTextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = Color.White,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0.dp))
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = OrangeAccent,
                                    selectedTextColor = NavyDeep,
                                    indicatorColor = OrangeSoft,
                                    unselectedIconColor = SlateTextSecondary,
                                    unselectedTextColor = SlateTextSecondary
                                )
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (state.errorMessage != null) {
                        Surface(
                            color = RoseSoft,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(
                                text = state.errorMessage!!,
                                color = RoseAlert,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (state.isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = OrangeAccent)
                        }
                    } else {
                        when (currentTab) {
                            AppTab.HOME -> HomeScreen(
                                state = state,
                                onAddMember = { editingMember = null; showAddEditMember = true },
                                onOpenImportCsv = { showCsvImport = true },
                                onOpenCheckIn = { currentTab = AppTab.CHECK_IN },
                                onAddExpense = { editingExpense = null; showAddEditExpense = true },
                                onOpenMembers = { currentTab = AppTab.MEMBERS },
                                onOpenReports = { currentTab = AppTab.REPORTS },
                                onSelectMember = { selectedMember = it },
                                onRenewMember = { renewingMember = it },
                                onWhatsAppMember = { WhatsAppHelper.openWhatsAppReminder(context, it, state.profile) }
                            )
                            AppTab.MEMBERS -> MembersScreen(
                                state = state,
                                onSearchChange = viewModel::setMemberSearch,
                                onFilterChange = viewModel::setMemberFilter,
                                onOpenImportCsv = { showCsvImport = true },
                                onExportCsv = { exportMembersLauncher.launch("ko_gym_members.csv") },
                                onAddMember = { editingMember = null; showAddEditMember = true },
                                onSelectMember = { selectedMember = it },
                                onCheckInToggle = viewModel::toggleCheckIn,
                                onRenewMember = { renewingMember = it },
                                onWhatsAppMember = { WhatsAppHelper.openWhatsAppReminder(context, it, state.profile) }
                            )
                            AppTab.CHECK_IN -> CheckInScreen(
                                state = state,
                                onSearchChange = viewModel::setCheckInSearch,
                                onToggleCheckIn = viewModel::toggleCheckIn,
                                onUndoCheckIn = viewModel::undoCheckIn,
                                onRenewMember = { renewingMember = it }
                            )
                            AppTab.REPORTS -> ReportsScreen(
                                state = state,
                                onRangeChange = viewModel::setReportRange,
                                onRecordPayment = { showRecordPayment = true },
                                onAddExpense = { editingExpense = null; showAddEditExpense = true },
                                onEditExpense = { editingExpense = it; showAddEditExpense = true },
                                onDeleteExpense = viewModel::deleteExpense,
                                onDeletePayment = viewModel::deletePayment,
                                onExportReportCsv = { exportFinanceLauncher.launch("ko_gym_finance_report.csv") }
                            )
                            AppTab.SETTINGS -> SettingsScreen(
                                state = state,
                                userEmail = userEmail,
                                onSaveProfile = viewModel::saveProfile,
                                onUpdateWebsite = viewModel::updateWebsite,
                                onShowPayloadPreview = { draft ->
                                    previewWebhookUrl = draft.webhookUrl
                                    viewModel.refreshPayloadPreview(draft)
                                    showWebhookPreview = true
                                },
                                onAddPlan = { editingPlan = null; showAddEditPlan = true },
                                onEditPlan = { editingPlan = it; showAddEditPlan = true },
                                onDeletePlan = viewModel::deletePlan,
                                onOpenImportCsv = { showCsvImport = true },
                                onExportMembersCsv = { exportMembersLauncher.launch("ko_gym_members.csv") },
                                onSignOut = { performSignOut(credentialManager, scope) }
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Modal Sheets & Dialogs ---
    if (showAddEditMember) {
        AddEditMemberSheet(
            existingMember = editingMember,
            plans = state.plans,
            currencySymbol = state.currency,
            onSave = { member, recordPay, method ->
                if (editingMember == null) {
                    viewModel.addMember(member, recordPay, method)
                } else {
                    viewModel.updateMember(member)
                }
                showAddEditMember = false
                editingMember = null
            },
            onDismiss = { showAddEditMember = false; editingMember = null }
        )
    }

    selectedMember?.let { raw ->
        val fresh = state.members.firstOrNull { it.id == raw.id } ?: raw
        val memberPayments = state.payments.filter { it.memberId == fresh.id }
        val checkInCount = state.attendance.count { it.memberId == fresh.id }
        val checkedInToday = state.todayCheckInByMemberId.containsKey(fresh.id)
        MemberDetailSheet(
            member = fresh,
            payments = memberPayments,
            checkInCount = checkInCount,
            isCheckedInToday = checkedInToday,
            currencySymbol = state.currency,
            onCheckInToggle = { viewModel.toggleCheckIn(fresh) },
            onRenew = { renewingMember = fresh; selectedMember = null },
            onWhatsApp = { WhatsAppHelper.openWhatsAppReminder(context, fresh, state.profile) },
            onCall = { WhatsAppHelper.dialPhone(context, fresh.phone) },
            onEdit = { editingMember = fresh; selectedMember = null; showAddEditMember = true },
            onDelete = { deletingMember = fresh; selectedMember = null },
            onDismiss = { selectedMember = null }
        )
    }

    renewingMember?.let { member ->
        RenewMemberDialog(
            member = member,
            plans = state.plans,
            currencySymbol = state.currency,
            onConfirm = { planId, planName, days, amount, method, note ->
                viewModel.renewMember(member, planId, planName, days, amount, method, note)
                renewingMember = null
            },
            onDismiss = { renewingMember = null }
        )
    }

    deletingMember?.let { member ->
        ConfirmDeleteDialog(
            title = "Delete ${member.fullName}?",
            message = "This removes the member profile from KO-GYM~. Existing payment history stays in your sales report.",
            onConfirm = {
                viewModel.deleteMember(member)
                deletingMember = null
            },
            onDismiss = { deletingMember = null }
        )
    }

    if (showCsvImport) {
        CsvImportSheet(
            preview = state.csvPreview,
            isImporting = state.isImportingCsv,
            currencySymbol = state.currency,
            onPickCsvFile = { pickCsvLauncher.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel")) },
            onSaveSampleTemplate = { exportSampleLauncher.launch("ko_gym_sample_members.csv") },
            onConfirmImport = { createPayments -> viewModel.confirmCsvImport(createPayments) },
            onDismiss = {
                showCsvImport = false
                viewModel.clearCsvPreview()
            }
        )
    }

    if (showAddEditExpense) {
        AddEditExpenseSheet(
            existingExpense = editingExpense,
            currencySymbol = state.currency,
            onSave = { expense ->
                viewModel.saveExpense(expense)
                showAddEditExpense = false
                editingExpense = null
            },
            onDismiss = { showAddEditExpense = false; editingExpense = null }
        )
    }

    if (showRecordPayment) {
        RecordPaymentSheet(
            currencySymbol = state.currency,
            onSave = { payment ->
                viewModel.recordPayment(payment)
                showRecordPayment = false
            },
            onDismiss = { showRecordPayment = false }
        )
    }

    if (showAddEditPlan) {
        AddEditPlanSheet(
            existingPlan = editingPlan,
            currencySymbol = state.currency,
            onSave = { plan ->
                viewModel.savePlan(plan)
                showAddEditPlan = false
                editingPlan = null
            },
            onDismiss = { showAddEditPlan = false; editingPlan = null }
        )
    }

    if (showWebhookPreview) {
        WebhookPayloadDialog(
            payloadJson = state.lastWebhookPayloadPreview,
            webhookUrl = previewWebhookUrl,
            onDismiss = { showWebhookPreview = false }
        )
    }
}
