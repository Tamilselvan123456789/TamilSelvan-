package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.AmountGivenEntity
import com.example.data.db.BackupInfoEntity
import com.example.data.db.ChitGroupEntity
import com.example.data.db.LockHistoryEntity
import com.example.data.db.MemberEntity
import com.example.data.db.MonthlyLockEntity
import com.example.data.db.PaymentEntity
import com.example.data.db.TransactionAuditEntity
import com.example.data.db.TransactionEntity
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.DashboardStats
import com.example.data.model.GroupStatus
import com.example.data.model.GroupSummary
import com.example.data.model.MemberSummary
import com.example.domain.DateUtils
import com.example.domain.FinancialCalculator
import com.example.service.ExcelCell
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class AppUiState(
    val preferences: AppPreferences = AppPreferences(),
    val groups: List<ChitGroupEntity> = emptyList(),
    val activeMembers: List<MemberEntity> = emptyList(),
    val allMembers: List<MemberEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val distributions: List<AmountGivenEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val audits: List<TransactionAuditEntity> = emptyList(),
    val locks: List<MonthlyLockEntity> = emptyList(),
    val lockHistory: List<LockHistoryEntity> = emptyList(),
    val backups: List<BackupInfoEntity> = emptyList(),
    val dashboardStats: DashboardStats = DashboardStats(),
    val groupSummaries: List<GroupSummary> = emptyList(),
    val memberSummaries: List<MemberSummary> = emptyList(),
    val isLoaded: Boolean = false
) {
    val activeGroups: List<ChitGroupEntity> get() = groups.filter { it.status == GroupStatus.ACTIVE.code }
    val completedGroups: List<ChitGroupEntity> get() = groups.filter { it.status == GroupStatus.COMPLETED.code }
    val groupMap: Map<String, ChitGroupEntity> get() = groups.associateBy { it.id }
    val memberMap: Map<String, MemberEntity> get() = allMembers.associateBy { it.id }
    val lockMap: Map<Pair<String, String>, Boolean> get() = locks.associate { (it.groupId to it.monthKey) to it.isLocked }
}

sealed interface UiMessage {
    data class Info(val text: String) : UiMessage
    data class Error(val text: String) : UiMessage
}

data class GeneratedReportFile(
    val file: File,
    val mimeType: String,
    val title: String,
    val isPdf: Boolean
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.repository
    val pinSecurity = container.pinSecurity
    val backupService = container.backupService
    val pdfService = container.pdfService
    val excelService = container.excelService

    private val _isUnlocked = MutableStateFlow(true)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _isPinConfigured = MutableStateFlow(pinSecurity.isPinConfigured())
    val isPinConfigured: StateFlow<Boolean> = _isPinConfigured.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Combine first 5 flows
    private val coreDataFlow = combine(
        repo.groupsFlow,
        repo.activeMembersFlow,
        repo.allMembersFlow,
        repo.paymentsFlow,
        repo.distributionsFlow
    ) { groups, activeMembers, allMembers, payments, distributions ->
        CoreData(groups, activeMembers, allMembers, payments, distributions)
    }

    // Combine secondary 6 flows
    private val metaDataFlow = combine(
        repo.transactionsFlow,
        repo.auditHistoryFlow,
        repo.monthlyLocksFlow,
        repo.lockHistoryFlow,
        repo.backupInfoFlow
    ) { txns, audits, locks, lockHist, backups ->
        MetaData(txns, audits, locks, lockHist, backups)
    }

    val uiState: StateFlow<AppUiState> = combine(
        coreDataFlow,
        metaDataFlow,
        repo.preferencesFlow
    ) { core, meta, prefs ->
        val stats = FinancialCalculator.calculateDashboardStats(
            groups = core.groups,
            members = core.activeMembers,
            payments = core.payments,
            distributions = core.distributions,
            todayIso = DateUtils.todayIso()
        )
        val groupSummaries = FinancialCalculator.buildGroupSummaries(
            groups = core.groups,
            members = core.activeMembers,
            payments = core.payments,
            distributions = core.distributions
        )
        val memberSummaries = FinancialCalculator.buildMemberSummaries(
            members = core.activeMembers,
            groups = core.groups,
            payments = core.payments
        )
        AppUiState(
            preferences = prefs,
            groups = core.groups,
            activeMembers = core.activeMembers,
            allMembers = core.allMembers,
            payments = core.payments,
            distributions = core.distributions,
            transactions = meta.transactions,
            audits = meta.audits,
            locks = meta.locks,
            lockHistory = meta.lockHistory,
            backups = meta.backups,
            dashboardStats = stats,
            groupSummaries = groupSummaries,
            memberSummaries = memberSummaries,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState()
    )

    private data class CoreData(
        val groups: List<ChitGroupEntity>,
        val activeMembers: List<MemberEntity>,
        val allMembers: List<MemberEntity>,
        val payments: List<PaymentEntity>,
        val distributions: List<AmountGivenEntity>
    )

    private data class MetaData(
        val transactions: List<TransactionEntity>,
        val audits: List<TransactionAuditEntity>,
        val locks: List<MonthlyLockEntity>,
        val lockHistory: List<LockHistoryEntity>,
        val backups: List<BackupInfoEntity>
    )

    private fun emitMessage(msg: UiMessage) {
        _messages.tryEmit(msg)
    }

    // --- PIN Security ---

    fun setupPin(pin: String, recoveryQuestion: String, recoveryAnswer: String): Boolean {
        val ok = pinSecurity.setupPin(pin, recoveryQuestion, recoveryAnswer)
        if (ok) {
            _isPinConfigured.value = true
            _isUnlocked.value = true
        }
        return ok
    }

    fun verifyAndUnlock(pin: String): Boolean {
        val ok = pinSecurity.verifyPin(pin)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun changePin(oldPin: String, newPin: String): Boolean {
        val ok = pinSecurity.changePin(oldPin, newPin)
        emitMessage(
            if (ok) UiMessage.Info("PIN updated successfully")
            else UiMessage.Error("Current PIN is incorrect or new PIN is invalid")
        )
        return ok
    }

    fun resetPinWithRecovery(answer: String, newPin: String): Boolean {
        val ok = pinSecurity.resetPinWithRecovery(answer, newPin)
        if (ok) {
            _isUnlocked.value = true
            emitMessage(UiMessage.Info("PIN reset successfully"))
        }
        return ok
    }

    fun resetPinFresh() {
        pinSecurity.clearPinForFreshSetup()
        _isPinConfigured.value = false
        _isUnlocked.value = false
    }

    // --- Preferences ---

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repo.saveLanguage(language) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repo.saveThemeMode(mode) }
    }

    fun setColorTheme(colorTheme: AppColorTheme) {
        viewModelScope.launch { repo.saveColorTheme(colorTheme) }
    }

    fun saveCompanyInfo(name: String, phone: String, address: String) {
        viewModelScope.launch {
            repo.saveCompanyInfo(name.ifBlank { "DEGO CHIT" }, phone, address)
            emitMessage(UiMessage.Info("Company details saved"))
        }
    }

    fun saveSmsTemplate(language: AppLanguage, template: String) {
        viewModelScope.launch {
            repo.saveSmsTemplate(language, template)
            emitMessage(UiMessage.Info("SMS template saved"))
        }
    }

    // --- Chit Groups ---

    fun createGroup(
        name: String,
        totalAmount: Double,
        memberCount: Int,
        durationMonths: Int,
        startDate: String,
        endDate: String,
        notes: String,
        onDone: (ChitGroupEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.createGroup(name, totalAmount, memberCount, durationMonths, startDate, endDate, notes)
                .onSuccess {
                    emitMessage(UiMessage.Info("Chit group ${it.id} created"))
                    onDone(it)
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Failed to create group")) }
        }
    }

    fun updateGroup(group: ChitGroupEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.updateGroup(group)
                .onSuccess {
                    emitMessage(UiMessage.Info("Chit group updated"))
                    onDone()
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Failed to update group")) }
        }
    }

    fun setGroupStatus(groupId: String, status: GroupStatus) {
        viewModelScope.launch {
            repo.setGroupStatus(groupId, status)
                .onSuccess {
                    val label = if (status == GroupStatus.COMPLETED) "marked as completed" else "reopened"
                    emitMessage(UiMessage.Info("Chit group $label"))
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Failed to update status")) }
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            repo.deleteGroup(groupId)
                .onSuccess { emitMessage(UiMessage.Info("Chit group deleted; history preserved")) }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Failed to delete group")) }
        }
    }

    // --- Members ---

    fun addMember(
        groupId: String,
        name: String,
        mobile: String,
        address: String,
        joiningDate: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.addMember(groupId, name, mobile, address, joiningDate)
                .onSuccess {
                    emitMessage(UiMessage.Info("Member ${it.id} added"))
                    onDone()
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Failed to add member")) }
        }
    }

    fun updateMember(member: MemberEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.updateMember(member)
                .onSuccess {
                    emitMessage(UiMessage.Info("Member details updated"))
                    onDone()
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Failed to update member")) }
        }
    }

    fun deleteMember(memberId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteMember(memberId)
                .onSuccess {
                    emitMessage(UiMessage.Info("Member removed; payment history preserved"))
                    onDone()
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Failed to delete member")) }
        }
    }

    // --- Payments ---

    fun addPayment(
        groupId: String,
        memberId: String,
        monthNumber: Int,
        monthKey: String,
        paymentDate: String,
        amount: Double,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.addPayment(groupId, memberId, monthNumber, monthKey, paymentDate, amount, notes)
                .onSuccess {
                    emitMessage(UiMessage.Info("Payment ${it.id} saved"))
                    onDone()
                }
                .onFailure {
                    val clean = it.message?.removePrefix("LOCKED:") ?: "Failed to save payment"
                    emitMessage(UiMessage.Error(clean))
                }
        }
    }

    fun updatePayment(
        paymentId: String,
        monthNumber: Int,
        monthKey: String,
        paymentDate: String,
        amount: Double,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.updatePayment(paymentId, monthNumber, monthKey, paymentDate, amount, notes)
                .onSuccess {
                    emitMessage(UiMessage.Info("Payment updated & logged in audit history"))
                    onDone()
                }
                .onFailure {
                    val clean = it.message?.removePrefix("LOCKED:") ?: "Failed to update payment"
                    emitMessage(UiMessage.Error(clean))
                }
        }
    }

    fun deletePayment(paymentId: String) {
        viewModelScope.launch {
            repo.deletePayment(paymentId)
                .onSuccess { emitMessage(UiMessage.Info("Payment deleted; archived in audit history")) }
                .onFailure {
                    val clean = it.message?.removePrefix("LOCKED:") ?: "Failed to delete payment"
                    emitMessage(UiMessage.Error(clean))
                }
        }
    }

    // --- Amount Given ---

    fun addAmountGiven(
        groupId: String,
        memberId: String,
        monthNumber: Int,
        monthKey: String,
        givenDate: String,
        givenAmount: Double,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.addAmountGiven(groupId, memberId, monthNumber, monthKey, givenDate, givenAmount, notes)
                .onSuccess {
                    emitMessage(UiMessage.Info("Amount given ${it.id} recorded"))
                    onDone()
                }
                .onFailure {
                    val clean = it.message
                        ?.removePrefix("LOCKED:")
                        ?.removePrefix("DUPLICATE:")
                        ?: "Failed to record amount given"
                    emitMessage(UiMessage.Error(clean))
                }
        }
    }

    fun updateAmountGiven(
        recordId: String,
        monthNumber: Int,
        monthKey: String,
        givenDate: String,
        givenAmount: Double,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.updateAmountGiven(recordId, monthNumber, monthKey, givenDate, givenAmount, notes)
                .onSuccess {
                    emitMessage(UiMessage.Info("Distribution updated & logged in audit history"))
                    onDone()
                }
                .onFailure {
                    val clean = it.message
                        ?.removePrefix("LOCKED:")
                        ?.removePrefix("DUPLICATE:")
                        ?: "Failed to update record"
                    emitMessage(UiMessage.Error(clean))
                }
        }
    }

    fun deleteAmountGiven(recordId: String) {
        viewModelScope.launch {
            repo.deleteAmountGiven(recordId)
                .onSuccess { emitMessage(UiMessage.Info("Distribution deleted; archived in audit history")) }
                .onFailure {
                    val clean = it.message?.removePrefix("LOCKED:") ?: "Failed to delete record"
                    emitMessage(UiMessage.Error(clean))
                }
        }
    }

    // --- Monthly Account Lock ---

    fun toggleMonthLock(groupId: String, monthNumber: Int, monthKey: String, lock: Boolean, notes: String = "") {
        viewModelScope.launch {
            repo.toggleMonthLock(groupId, monthNumber, monthKey, lock, notes)
                .onSuccess {
                    emitMessage(UiMessage.Info(if (lock) "Month $monthKey locked" else "Month $monthKey unlocked"))
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Failed to update lock status")) }
        }
    }

    // --- Backup & Restore ---

    fun createManualBackup() {
        viewModelScope.launch {
            _isBusy.value = true
            backupService.createBackup("MANUAL")
                .onSuccess { emitMessage(UiMessage.Info("Backup saved: ${it.fileName}")) }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Backup failed")) }
            _isBusy.value = false
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            backupService.writeSnapshotToUri(uri)
                .onSuccess { emitMessage(UiMessage.Info("Backup exported successfully")) }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Export failed")) }
            _isBusy.value = false
        }
    }

    fun restoreFromLocalBackup(filePath: String) {
        viewModelScope.launch {
            _isBusy.value = true
            backupService.restoreFromLocalFile(filePath)
                .onSuccess {
                    emitMessage(UiMessage.Info("Restored ${it.groups.size} groups & ${it.members.size} members"))
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Restore failed")) }
            _isBusy.value = false
        }
    }

    fun restoreFromUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            backupService.restoreFromUri(uri)
                .onSuccess {
                    emitMessage(UiMessage.Info("Restored ${it.groups.size} groups & ${it.members.size} members"))
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Invalid or unreadable backup file")) }
            _isBusy.value = false
        }
    }

    fun deleteBackup(info: BackupInfoEntity) {
        viewModelScope.launch {
            backupService.deleteBackup(info)
            emitMessage(UiMessage.Info("Backup removed"))
        }
    }

    // --- PDF & Excel Exports ---

    fun generateMemberPdf(memberId: String, onReady: (GeneratedReportFile) -> Unit) {
        val s = uiState.value
        val summary = s.memberSummaries.find { it.member.id == memberId } ?: run {
            emitMessage(UiMessage.Error("Member not found")); return
        }
        val group = s.groupMap[summary.member.groupId]
        val pays = s.payments.filter { it.memberId == memberId }
        viewModelScope.launch {
            _isBusy.value = true
            pdfService.generateIndividualMemberPdf(s.preferences, summary, group, pays)
                .onSuccess {
                    onReady(GeneratedReportFile(it, "application/pdf", "Statement - ${summary.member.name}", true))
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "PDF generation failed")) }
            _isBusy.value = false
        }
    }

    fun generateCombinedMembersPdf(memberIds: Set<String>, onReady: (GeneratedReportFile) -> Unit) {
        val s = uiState.value
        val selected = if (memberIds.isEmpty()) s.memberSummaries else s.memberSummaries.filter { it.member.id in memberIds }
        if (selected.isEmpty()) {
            emitMessage(UiMessage.Error("No members available to export")); return
        }
        val byMember = s.payments.groupBy { it.memberId }
        viewModelScope.launch {
            _isBusy.value = true
            pdfService.generateCombinedMembersPdf(s.preferences, selected, byMember)
                .onSuccess {
                    onReady(GeneratedReportFile(it, "application/pdf", "Combined Members Report", true))
                }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "PDF generation failed")) }
            _isBusy.value = false
        }
    }

    fun generateCollectionPdf(
        title: String,
        subtitle: String,
        payments: List<PaymentEntity>,
        onReady: (GeneratedReportFile) -> Unit
    ) {
        val s = uiState.value
        viewModelScope.launch {
            _isBusy.value = true
            pdfService.generateCollectionStatementPdf(s.preferences, title, subtitle, payments, s.groupMap, s.memberMap)
                .onSuccess { onReady(GeneratedReportFile(it, "application/pdf", title, true)) }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "PDF generation failed")) }
            _isBusy.value = false
        }
    }

    fun generateAmountGivenPdf(
        distributions: List<AmountGivenEntity> = uiState.value.distributions,
        subtitle: String = "Amount Given Distribution Statement",
        onReady: (GeneratedReportFile) -> Unit
    ) {
        val s = uiState.value
        viewModelScope.launch {
            _isBusy.value = true
            pdfService.generateAmountGivenPdf(s.preferences, distributions, s.groupMap, s.memberMap, subtitle)
                .onSuccess { onReady(GeneratedReportFile(it, "application/pdf", "Amount Given Report", true)) }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "PDF generation failed")) }
            _isBusy.value = false
        }
    }

    fun exportExcelReport(
        exportType: String,
        memberId: String? = null,
        groupId: String? = null,
        dateIso: String = DateUtils.todayIso(),
        monthKey: String = DateUtils.currentMonthKey(),
        year: String = DateUtils.currentYear(),
        onReady: (GeneratedReportFile) -> Unit
    ) {
        val s = uiState.value
        viewModelScope.launch {
            _isBusy.value = true
            val result = when (exportType) {
                "individual_member" -> {
                    val m = s.memberSummaries.find { it.member.id == memberId }
                    val pays = s.payments.filter { it.memberId == memberId }.sortedBy { it.paymentDate }
                    excelService.generateWorkbook(
                        baseFileName = "DEGO_Member_${memberId ?: "All"}",
                        sheetTitle = m?.member?.name ?: "Member",
                        headers = listOf("Member ID", "Member Name", "Group", "Chit Month", "Date", "Paid Amount", "Finish Amount", "Balance"),
                        rows = pays.map { p ->
                            listOf(
                                ExcelCell.Text(p.memberId),
                                ExcelCell.Text(m?.member?.name ?: p.memberId),
                                ExcelCell.Text(m?.groupName ?: p.groupId),
                                ExcelCell.Text("M${p.monthNumber} ${p.monthKey}"),
                                ExcelCell.Text(p.paymentDate),
                                ExcelCell.Number(p.amount),
                                ExcelCell.Number(m?.totalChitAmount ?: 0.0),
                                ExcelCell.Number(m?.remainingBalance ?: 0.0)
                            )
                        },
                        sumColumnIndices = setOf(5)
                    )
                }
                "all_members" -> {
                    val list = s.memberSummaries.filter { groupId == null || it.member.groupId == groupId }
                    excelService.generateWorkbook(
                        baseFileName = "DEGO_All_Members",
                        sheetTitle = "All Members",
                        headers = listOf("Member ID", "Name", "Mobile", "Group", "Joining Date", "Total Chit", "Total Paid", "Pending Balance"),
                        rows = list.map { ms ->
                            listOf(
                                ExcelCell.Text(ms.member.id), ExcelCell.Text(ms.member.name),
                                ExcelCell.Text(ms.member.mobile), ExcelCell.Text(ms.groupName),
                                ExcelCell.Text(ms.member.joiningDate),
                                ExcelCell.Number(ms.totalChitAmount), ExcelCell.Number(ms.totalPaid),
                                ExcelCell.Number(ms.remainingBalance)
                            )
                        },
                        sumColumnIndices = setOf(5, 6, 7)
                    )
                }
                "chit_groups" -> {
                    excelService.generateWorkbook(
                        baseFileName = "DEGO_Chit_Groups",
                        sheetTitle = "Chit Groups",
                        headers = listOf("Group ID", "Name", "Status", "Total Amount", "Members", "Duration (M)", "Start Date", "End Date", "Collected", "Pending", "Given"),
                        rows = s.groupSummaries.map { gs ->
                            listOf(
                                ExcelCell.Text(gs.group.id), ExcelCell.Text(gs.group.name),
                                ExcelCell.Text(gs.group.status), ExcelCell.Number(gs.group.totalAmount),
                                ExcelCell.Number(gs.activeMembers.toDouble()), ExcelCell.Number(gs.group.durationMonths.toDouble()),
                                ExcelCell.Text(gs.group.startDate), ExcelCell.Text(gs.group.endDate),
                                ExcelCell.Number(gs.totalCollection), ExcelCell.Number(gs.pendingBalance),
                                ExcelCell.Number(gs.totalAmountGiven)
                            )
                        },
                        sumColumnIndices = setOf(3, 8, 9, 10)
                    )
                }
                "payment_history" -> {
                    excelService.generateWorkbook(
                        baseFileName = "DEGO_Payment_History",
                        sheetTitle = "Payment History",
                        headers = listOf("Payment ID", "Group", "Member ID", "Member Name", "Month", "Date", "Amount", "Notes"),
                        rows = s.payments.map { p ->
                            listOf(
                                ExcelCell.Text(p.id), ExcelCell.Text(s.groupMap[p.groupId]?.name ?: p.groupId),
                                ExcelCell.Text(p.memberId), ExcelCell.Text(s.memberMap[p.memberId]?.name ?: p.memberId),
                                ExcelCell.Text("M${p.monthNumber} ${p.monthKey}"), ExcelCell.Text(p.paymentDate),
                                ExcelCell.Number(p.amount), ExcelCell.Text(p.notes)
                            )
                        },
                        sumColumnIndices = setOf(6)
                    )
                }
                "daily" -> {
                    val daily = s.payments.filter { it.paymentDate == dateIso }
                    excelService.generateWorkbook(
                        baseFileName = "DEGO_Daily_$dateIso",
                        sheetTitle = "Daily $dateIso",
                        headers = listOf("Payment ID", "Group", "Member", "Month", "Date", "Amount"),
                        rows = daily.map { p ->
                            listOf(
                                ExcelCell.Text(p.id), ExcelCell.Text(s.groupMap[p.groupId]?.name ?: p.groupId),
                                ExcelCell.Text(s.memberMap[p.memberId]?.name ?: p.memberId),
                                ExcelCell.Text("M${p.monthNumber} ${p.monthKey}"), ExcelCell.Text(p.paymentDate),
                                ExcelCell.Number(p.amount)
                            )
                        },
                        sumColumnIndices = setOf(5)
                    )
                }
                "monthly" -> {
                    val mr = FinancialCalculator.buildMonthlyReport(monthKey, groupId, s.groups, s.activeMembers, s.payments, s.distributions)
                    excelService.generateWorkbook(
                        baseFileName = "DEGO_Monthly_$monthKey",
                        sheetTitle = "Monthly $monthKey",
                        headers = listOf("Member ID", "Member Name", "Group", "Paid in Month", "Pending Balance"),
                        rows = mr.memberPayments.map { row ->
                            listOf(
                                ExcelCell.Text(row.memberId), ExcelCell.Text(row.memberName),
                                ExcelCell.Text(row.groupName), ExcelCell.Number(row.paidInMonth),
                                ExcelCell.Number(row.pendingBalance)
                            )
                        },
                        sumColumnIndices = setOf(3, 4)
                    )
                }
                "yearly" -> {
                    val yr = FinancialCalculator.buildYearlyReport(year, groupId, s.groups, s.activeMembers, s.payments, s.distributions)
                    excelService.generateWorkbook(
                        baseFileName = "DEGO_Yearly_$year",
                        sheetTitle = "Yearly $year",
                        headers = listOf("Month", "Payments Count", "Total Collection", "Amount Given"),
                        rows = yr.monthSummaries.map { row ->
                            listOf(
                                ExcelCell.Text(row.label),
                                ExcelCell.Number(row.paymentCount.toDouble()),
                                ExcelCell.Number(row.collection),
                                ExcelCell.Number(row.amountGiven)
                            )
                        },
                        sumColumnIndices = setOf(1, 2, 3)
                    )
                }
                "pending" -> {
                    val pending = s.memberSummaries.filter { it.remainingBalance > 0.0 }
                    excelService.generateWorkbook(
                        baseFileName = "DEGO_Pending_Balance",
                        sheetTitle = "Pending Balances",
                        headers = listOf("Member ID", "Name", "Mobile", "Group", "Total Chit", "Paid", "Pending Balance"),
                        rows = pending.map { ms ->
                            listOf(
                                ExcelCell.Text(ms.member.id), ExcelCell.Text(ms.member.name),
                                ExcelCell.Text(ms.member.mobile), ExcelCell.Text(ms.groupName),
                                ExcelCell.Number(ms.totalChitAmount), ExcelCell.Number(ms.totalPaid),
                                ExcelCell.Number(ms.remainingBalance)
                            )
                        },
                        sumColumnIndices = setOf(4, 5, 6)
                    )
                }
                else -> {
                    excelService.generateWorkbook(
                        baseFileName = "DEGO_Amount_Given",
                        sheetTitle = "Amount Given",
                        headers = listOf("ID", "Group", "Member ID", "Member Name", "Month", "Given Date", "Given Amount", "Remaining Pool", "Notes"),
                        rows = s.distributions.map { d ->
                            listOf(
                                ExcelCell.Text(d.id), ExcelCell.Text(s.groupMap[d.groupId]?.name ?: d.groupId),
                                ExcelCell.Text(d.memberId), ExcelCell.Text(s.memberMap[d.memberId]?.name ?: d.memberId),
                                ExcelCell.Text("M${d.monthNumber} ${d.monthKey}"), ExcelCell.Text(d.givenDate),
                                ExcelCell.Number(d.givenAmount), ExcelCell.Number(d.remainingAmount), ExcelCell.Text(d.notes)
                            )
                        },
                        sumColumnIndices = setOf(6)
                    )
                }
            }
            result.onSuccess {
                onReady(
                    GeneratedReportFile(
                        file = it,
                        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        title = "DEGO CHIT Excel Report",
                        isPdf = false
                    )
                )
            }.onFailure {
                emitMessage(UiMessage.Error(it.message ?: "Excel export failed"))
            }
            _isBusy.value = false
        }
    }

    fun copyReportToUri(file: File, targetUri: Uri) {
        viewModelScope.launch {
            pdfService.copyFileToUri(file, targetUri)
                .onSuccess { emitMessage(UiMessage.Info("File saved successfully")) }
                .onFailure { emitMessage(UiMessage.Error(it.message ?: "Could not save file")) }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
