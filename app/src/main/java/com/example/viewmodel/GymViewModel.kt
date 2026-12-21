package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.Attendance
import com.example.data.CsvHelper
import com.example.data.CsvImportPreview
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.Formatters
import com.example.data.GymProfile
import com.example.data.GymRepository
import com.example.data.Member
import com.example.data.MemberFilter
import com.example.data.MemberStatus
import com.example.data.MembershipPlan
import com.example.data.ONE_DAY_MILLIS
import com.example.data.Payment
import com.example.data.PaymentMethod
import com.example.data.ReportRange
import com.example.data.WebsiteSyncClient
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class ChartBucket(
    val label: String,
    val revenue: Double,
    val expenses: Double
)

data class BreakdownItem(
    val label: String,
    val amount: Double,
    val fraction: Float
)

data class GymUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val profile: GymProfile = GymProfile(),
    val hasSavedProfile: Boolean = false,
    val plans: List<MembershipPlan> = emptyList(),
    val members: List<Member> = emptyList(),
    val payments: List<Payment> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val attendance: List<Attendance> = emptyList(),
    val memberSearch: String = "",
    val memberFilter: MemberFilter = MemberFilter.ALL,
    val checkInSearch: String = "",
    val reportRange: ReportRange = ReportRange.MONTH,
    val isSyncingWebsite: Boolean = false,
    val isImportingCsv: Boolean = false,
    val csvPreview: CsvImportPreview? = null,
    val lastWebhookPayloadPreview: String = ""
) {
    val currency: String get() = profile.currencySymbol.ifBlank { "$" }
    val todayKey: String get() = Formatters.todayKey()

    val activeMembers: List<Member>
        get() = members.filter { it.status() == MemberStatus.ACTIVE }

    val expiringMembers: List<Member>
        get() = members
            .filter { it.status() == MemberStatus.EXPIRING_SOON }
            .sortedBy { it.expiryDateMillis }

    val expiredMembers: List<Member>
        get() = members
            .filter { it.status() == MemberStatus.EXPIRED }
            .sortedByDescending { it.expiryDateMillis }

    val alertMembers: List<Member>
        get() = (expiringMembers + expiredMembers).take(20)

    val filteredMembers: List<Member>
        get() {
            val q = memberSearch.trim().lowercase()
            return members.filter { member ->
                val matchesFilter = when (memberFilter) {
                    MemberFilter.ALL -> true
                    MemberFilter.ACTIVE -> member.status() == MemberStatus.ACTIVE
                    MemberFilter.EXPIRING_SOON -> member.status() == MemberStatus.EXPIRING_SOON
                    MemberFilter.EXPIRED -> member.status() == MemberStatus.EXPIRED
                }
                val matchesQuery = q.isEmpty() ||
                    member.fullName.lowercase().contains(q) ||
                    member.phone.lowercase().contains(q) ||
                    member.planName.lowercase().contains(q)
                matchesFilter && matchesQuery
            }
        }

    val filteredCheckInMembers: List<Member>
        get() {
            val q = checkInSearch.trim().lowercase()
            return if (q.isEmpty()) members
            else members.filter {
                it.fullName.lowercase().contains(q) ||
                    it.phone.lowercase().contains(q)
            }
        }

    val todayCheckIns: List<Attendance>
        get() = attendance.filter { it.dateKey == todayKey }

    val todayCheckInByMemberId: Map<String, Attendance>
        get() = todayCheckIns.associateBy { it.memberId }

    val monthlyRevenue: Double
        get() {
            val cutoff = System.currentTimeMillis() - 30 * ONE_DAY_MILLIS
            return payments.filter { it.paidAtMillis >= cutoff }.sumOf { it.amount }
        }

    val monthlyExpenses: Double
        get() {
            val cutoff = System.currentTimeMillis() - 30 * ONE_DAY_MILLIS
            return expenses.filter { it.incurredAtMillis >= cutoff }.sumOf { it.amount }
        }

    val monthlyNetProfit: Double get() = monthlyRevenue - monthlyExpenses

    val scopedPayments: List<Payment>
        get() {
            val days = reportRange.days ?: return payments
            val cutoff = System.currentTimeMillis() - days * ONE_DAY_MILLIS
            return payments.filter { it.paidAtMillis >= cutoff }
        }

    val scopedExpenses: List<Expense>
        get() {
            val days = reportRange.days ?: return expenses
            val cutoff = System.currentTimeMillis() - days * ONE_DAY_MILLIS
            return expenses.filter { it.incurredAtMillis >= cutoff }
        }

    val scopedRevenue: Double get() = scopedPayments.sumOf { it.amount }
    val scopedExpenseTotal: Double get() = scopedExpenses.sumOf { it.amount }
    val scopedNetProfit: Double get() = scopedRevenue - scopedExpenseTotal
    val profitMarginPercent: Int
        get() = if (scopedRevenue <= 0.0) 0
        else (((scopedNetProfit / scopedRevenue) * 100.0).toInt()).coerceIn(-999, 100)

    val revenueByPlan: List<BreakdownItem>
        get() {
            val grouped = scopedPayments
                .groupBy { it.planName.ifBlank { "Other" } }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .entries.sortedByDescending { it.value }
            val max = grouped.maxOfOrNull { it.value }?.coerceAtLeast(1.0) ?: 1.0
            return grouped.take(5).map { BreakdownItem(it.key, it.value, (it.value / max).toFloat()) }
        }

    val expensesByCategory: List<BreakdownItem>
        get() {
            val grouped = scopedExpenses
                .groupBy { it.categoryEnum().label }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .entries.sortedByDescending { it.value }
            val max = grouped.maxOfOrNull { it.value }?.coerceAtLeast(1.0) ?: 1.0
            return grouped.take(5).map { BreakdownItem(it.key, it.value, (it.value / max).toFloat()) }
        }

    val chartBuckets: List<ChartBucket>
        get() {
            val cal = Calendar.getInstance()
            val bucketCount = 6
            val spanDays = when (reportRange) {
                ReportRange.WEEK -> 1
                ReportRange.MONTH -> 5
                ReportRange.ALL -> 30
            }
            val nowEnd = System.currentTimeMillis()
            return (bucketCount - 1 downTo 0).map { offset ->
                val end = nowEnd - offset * spanDays * ONE_DAY_MILLIS
                val start = end - spanDays * ONE_DAY_MILLIS
                cal.timeInMillis = end
                val label = when (reportRange) {
                    ReportRange.WEEK -> listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")[
                        (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
                    ]
                    ReportRange.MONTH -> Formatters.shortDate(end)
                    ReportRange.ALL -> listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")[
                        cal.get(Calendar.MONTH).coerceIn(0, 11)
                    ]
                }
                val rev = payments.filter { it.paidAtMillis in (start + 1)..end }.sumOf { it.amount }
                val exp = expenses.filter { it.incurredAtMillis in (start + 1)..end }.sumOf { it.amount }
                ChartBucket(label = label, revenue = rev, expenses = exp)
            }
        }
}

sealed interface SnackbarEvent {
    data class Info(val message: String) : SnackbarEvent
    data class UndoCheckIn(val message: String, val checkInId: String) : SnackbarEvent
}

private data class LocalControls(
    val memberSearch: String = "",
    val memberFilter: MemberFilter = MemberFilter.ALL,
    val checkInSearch: String = "",
    val reportRange: ReportRange = ReportRange.MONTH,
    val isSyncingWebsite: Boolean = false,
    val isImportingCsv: Boolean = false,
    val csvPreview: CsvImportPreview? = null,
    val lastWebhookPayloadPreview: String = ""
)

private data class CloudSnapshot(
    val profile: GymProfile = GymProfile(),
    val hasSavedProfile: Boolean = false,
    val plans: List<MembershipPlan> = emptyList(),
    val members: List<Member> = emptyList(),
    val payments: List<Payment> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val attendance: List<Attendance> = emptyList(),
    val error: String? = null
)

class GymViewModel(private val repository: GymRepository) : ViewModel() {

    private val controls = MutableStateFlow(LocalControls())
    private val _events = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<SnackbarEvent> = _events.asSharedFlow()

    private var seededPlans = false

    private val cloudError = MutableStateFlow<String?>(null)

    private fun <T> unwrapAndCapture(flow: kotlinx.coroutines.flow.Flow<T>, fallback: T) =
        flow.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            cloudError.value = root.localizedMessage ?: "Cloud sync error occurred."
            emit(fallback)
        }

    private val cloudPartOne = combine(
        unwrapAndCapture(repository.observeProfile(), GymProfile()),
        unwrapAndCapture(repository.observePlans(), emptyList()),
        unwrapAndCapture(repository.observeMembers(), emptyList())
    ) { profile, plans, members ->
        Triple(profile, plans, members)
    }

    private val cloudPartTwo = combine(
        unwrapAndCapture(repository.observePayments(), emptyList()),
        unwrapAndCapture(repository.observeExpenses(), emptyList()),
        unwrapAndCapture(repository.observeAttendance(), emptyList()),
        cloudError.asStateFlow()
    ) { payments, expenses, attendance, err ->
        Quad(payments, expenses, attendance, err)
    }

    private val cloudState: StateFlow<CloudSnapshot?> = combine(
        cloudPartOne,
        cloudPartTwo
    ) { (profile, plans, members), (payments, expenses, attendance, err) ->
        if (!seededPlans && plans.isEmpty() && err == null) {
            seededPlans = true
            viewModelScope.launch { repository.seedDefaultPlansIfEmpty(plans) }
        }
        CloudSnapshot(
            profile = profile,
            hasSavedProfile = profile.createdAt != null,
            plans = plans,
            members = members,
            payments = payments,
            expenses = expenses,
            attendance = attendance,
            error = err
        )
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(CloudSnapshot(error = (firestoreError ?: error).localizedMessage ?: "Failed to load gym data."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    val uiState: StateFlow<GymUiState> = combine(cloudState, controls) { cloud, ctrl ->
        if (cloud == null) {
            GymUiState(isLoading = true)
        } else {
            GymUiState(
                isLoading = false,
                errorMessage = cloud.error,
                profile = cloud.profile,
                hasSavedProfile = cloud.hasSavedProfile,
                plans = cloud.plans,
                members = cloud.members,
                payments = cloud.payments,
                expenses = cloud.expenses,
                attendance = cloud.attendance,
                memberSearch = ctrl.memberSearch,
                memberFilter = ctrl.memberFilter,
                checkInSearch = ctrl.checkInSearch,
                reportRange = ctrl.reportRange,
                isSyncingWebsite = ctrl.isSyncingWebsite,
                isImportingCsv = ctrl.isImportingCsv,
                csvPreview = ctrl.csvPreview,
                lastWebhookPayloadPreview = ctrl.lastWebhookPayloadPreview
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = GymUiState(isLoading = true)
    )

    // --- UI Filters ---
    fun setMemberSearch(query: String) {
        controls.value = controls.value.copy(memberSearch = query)
    }

    fun setMemberFilter(filter: MemberFilter) {
        controls.value = controls.value.copy(memberFilter = filter)
    }

    fun setCheckInSearch(query: String) {
        controls.value = controls.value.copy(checkInSearch = query)
    }

    fun setReportRange(range: ReportRange) {
        controls.value = controls.value.copy(reportRange = range)
    }

    fun clearError() {
        cloudError.value = null
    }

    private fun emitMessage(message: String) {
        _events.tryEmit(SnackbarEvent.Info(message))
    }

    // --- Profile & Website Sync ---
    fun saveProfile(profile: GymProfile) {
        viewModelScope.launch {
            val res = repository.saveProfile(profile, uiState.value.hasSavedProfile)
            if (res.isSuccess) emitMessage("Gym settings saved.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to save settings.")
        }
    }

    fun refreshPayloadPreview(draftProfile: GymProfile = uiState.value.profile) {
        val state = uiState.value
        val json = WebsiteSyncClient.buildPayloadJson(
            profile = draftProfile,
            plans = state.plans,
            activeMembersCount = state.activeMembers.size,
            totalMembersCount = state.members.size,
            todayCheckInsCount = state.todayCheckIns.size
        )
        controls.value = controls.value.copy(lastWebhookPayloadPreview = json)
    }

    fun updateWebsite(profileOverride: GymProfile? = null) {
        val state = uiState.value
        val targetProfile = profileOverride ?: state.profile
        if (controls.value.isSyncingWebsite) return
        controls.value = controls.value.copy(isSyncingWebsite = true)

        viewModelScope.launch {
            try {
                // Persist latest website & gym settings first
                repository.saveProfile(targetProfile, state.hasSavedProfile)
                val result = WebsiteSyncClient.pushToWebhook(
                    profile = targetProfile,
                    plans = state.plans,
                    activeMembersCount = state.activeMembers.size,
                    totalMembersCount = state.members.size,
                    todayCheckInsCount = state.todayCheckIns.size
                )
                controls.value = controls.value.copy(
                    isSyncingWebsite = false,
                    lastWebhookPayloadPreview = result.payloadJson
                )
                repository.recordSyncStatus(
                    fallbackProfile = targetProfile,
                    syncMillis = if (result.success) System.currentTimeMillis() else null,
                    statusText = result.message
                )
                emitMessage(result.message)
            } catch (e: CancellationException) {
                controls.value = controls.value.copy(isSyncingWebsite = false)
                throw e
            } catch (e: Exception) {
                controls.value = controls.value.copy(isSyncingWebsite = false)
                emitMessage(e.localizedMessage ?: "Website sync failed.")
            }
        }
    }

    // --- Plans ---
    fun savePlan(plan: MembershipPlan) {
        viewModelScope.launch {
            val res = repository.savePlan(plan)
            if (res.isSuccess) emitMessage(if (plan.id.isBlank()) "Plan added." else "Plan updated.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to save plan.")
        }
    }

    fun deletePlan(plan: MembershipPlan) {
        viewModelScope.launch {
            val res = repository.deletePlan(plan.id)
            if (res.isSuccess) emitMessage("Removed ${plan.name}.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete plan.")
        }
    }

    // --- Members & Renewals ---
    fun addMember(member: Member, recordPayment: Boolean, paymentMethod: PaymentMethod) {
        viewModelScope.launch {
            val res = repository.addMemberWithPayment(member, recordPayment, paymentMethod)
            if (res.isSuccess) emitMessage("${member.fullName} added to KO-GYM~.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to add member.")
        }
    }

    fun updateMember(member: Member) {
        viewModelScope.launch {
            val res = repository.updateMember(member)
            if (res.isSuccess) emitMessage("Updated ${member.fullName}.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to update member.")
        }
    }

    fun renewMember(
        member: Member,
        planId: String,
        planName: String,
        durationDays: Int,
        amount: Double,
        method: PaymentMethod,
        note: String
    ) {
        viewModelScope.launch {
            val res = repository.renewMember(member, planId, planName, durationDays, amount, method, note)
            if (res.isSuccess) emitMessage("Renewed ${member.fullName} ($planName).")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to renew membership.")
        }
    }

    fun deleteMember(member: Member) {
        viewModelScope.launch {
            val res = repository.deleteMember(member.id)
            if (res.isSuccess) emitMessage("Deleted ${member.fullName}.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete member.")
        }
    }

    // --- CSV Import & Export ---
    fun parseCsvUri(context: Context, uri: Uri, displayName: String) {
        viewModelScope.launch {
            try {
                val preview = CsvHelper.parseMembersFromUri(context, uri, displayName)
                controls.value = controls.value.copy(csvPreview = preview)
                if (preview.rows.isEmpty()) {
                    emitMessage("Selected CSV file appears empty.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("Could not read CSV: ${e.localizedMessage ?: "Invalid format"}")
            }
        }
    }

    fun clearCsvPreview() {
        controls.value = controls.value.copy(csvPreview = null)
    }

    fun confirmCsvImport(createPayments: Boolean) {
        val preview = controls.value.csvPreview ?: return
        if (controls.value.isImportingCsv) return
        controls.value = controls.value.copy(isImportingCsv = true)

        viewModelScope.launch {
            val res = repository.importMembersBatch(preview.rows, createPayments)
            controls.value = controls.value.copy(isImportingCsv = false, csvPreview = null)
            if (res.isSuccess) {
                emitMessage("Imported ${res.getOrDefault(0)} members from CSV.")
            } else {
                emitMessage(res.exceptionOrNull()?.localizedMessage ?: "CSV import failed.")
            }
        }
    }

    fun exportMembersCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val csv = CsvHelper.exportMembersCsv(uiState.value.members)
                CsvHelper.writeCsvToUri(context, uri, csv)
                emitMessage("Exported ${uiState.value.members.size} members to CSV.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("Export failed: ${e.localizedMessage ?: "Error"}")
            }
        }
    }

    fun exportSampleCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                CsvHelper.writeCsvToUri(context, uri, CsvHelper.sampleTemplateCsv())
                emitMessage("Sample CSV template saved.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("Could not save template.")
            }
        }
    }

    fun exportFinanceCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val state = uiState.value
                val csv = CsvHelper.exportFinanceReportCsv(
                    state.scopedPayments,
                    state.scopedExpenses,
                    state.currency
                )
                CsvHelper.writeCsvToUri(context, uri, csv)
                emitMessage("Sales & expense report exported.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("Report export failed.")
            }
        }
    }

    // --- Payments & Expenses ---
    fun recordPayment(payment: Payment) {
        viewModelScope.launch {
            val res = repository.addPayment(payment)
            if (res.isSuccess) emitMessage("Payment recorded.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to record payment.")
        }
    }

    fun deletePayment(payment: Payment) {
        viewModelScope.launch {
            val res = repository.deletePayment(payment.id)
            if (res.isSuccess) emitMessage("Payment removed.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to remove payment.")
        }
    }

    fun saveExpense(expense: Expense) {
        viewModelScope.launch {
            val res = repository.saveExpense(expense)
            if (res.isSuccess) emitMessage(if (expense.id.isBlank()) "Expense logged." else "Expense updated.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to save expense.")
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            val res = repository.deleteExpense(expense.id)
            if (res.isSuccess) emitMessage("Expense deleted.")
            else emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete expense.")
        }
    }

    // --- Quick Daily Attendance Check-In ---
    fun toggleCheckIn(member: Member) {
        val state = uiState.value
        val existing = state.todayCheckInByMemberId[member.id]
        viewModelScope.launch {
            if (existing != null) {
                val res = repository.deleteAttendance(existing.id)
                if (res.isSuccess) emitMessage("Removed today's check-in for ${member.fullName}.")
                else emitMessage("Could not remove check-in.")
            } else {
                val res = repository.checkInMember(member, state.todayKey)
                val id = res.getOrNull()
                if (id != null) {
                    _events.tryEmit(
                        SnackbarEvent.UndoCheckIn("${member.fullName} checked in", id)
                    )
                } else {
                    emitMessage("Check-in failed.")
                }
            }
        }
    }

    fun undoCheckIn(checkInId: String) {
        viewModelScope.launch {
            repository.deleteAttendance(checkInId)
        }
    }

    companion object {
        fun provideFactory(db: FirebaseFirestore): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GymViewModel(GymRepository(db))
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
