package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.PaymentEntity
import com.example.data.model.AppLanguage
import com.example.domain.CurrencyUtils
import com.example.domain.DateUtils
import com.example.i18n.LocalAppStrings
import com.example.service.ShareAndSmsService
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LockStatusPill
import com.example.ui.components.MonoIdBadge
import com.example.ui.components.SelectorDropdownField
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState

@Composable
fun PaymentsScreen(
    state: AppUiState,
    onAddPayment: (groupId: String, memberId: String, monthNumber: Int, monthKey: String, date: String, amount: Double, notes: String) -> Unit,
    onUpdatePayment: (paymentId: String, monthNumber: Int, monthKey: String, date: String, amount: Double, notes: String) -> Unit,
    onDeletePayment: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    val context = LocalContext.current
    var showForm by remember { mutableStateOf(false) }
    var editingPayment by remember { mutableStateOf<PaymentEntity?>(null) }
    var deletingPayment by remember { mutableStateOf<PaymentEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupFilter by remember { mutableStateOf<String?>(null) }

    val memberSummaryMap = remember(state.memberSummaries) {
        state.memberSummaries.associateBy { it.member.id }
    }
    val filteredPayments = remember(state.payments, searchQuery, selectedGroupFilter, state.memberMap, state.groupMap) {
        val q = searchQuery.trim().lowercase()
        state.payments.filter { p ->
            val groupMatch = selectedGroupFilter == null || p.groupId == selectedGroupFilter
            val queryMatch = if (q.isEmpty()) true else {
                val memName = state.memberMap[p.memberId]?.name?.lowercase().orEmpty()
                val grpName = state.groupMap[p.groupId]?.name?.lowercase().orEmpty()
                p.id.lowercase().contains(q) ||
                    p.memberId.lowercase().contains(q) ||
                    memName.contains(q) ||
                    grpName.contains(q) ||
                    p.monthKey.lowercase().contains(q) ||
                    p.notes.lowercase().contains(q)
            }
            groupMatch && queryMatch
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingPayment = null; showForm = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_payment_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = s.addPayment)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            // Summary strip
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, dego.subtleBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(s.totalCollection, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            CurrencyUtils.formatInr(state.dashboardStats.totalCollection),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = dego.success
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, dego.subtleBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(s.todaysCollection, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            CurrencyUtils.formatInr(state.dashboardStats.todaysCollection),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (state.payments.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.searchPaymentHint) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("payments_search_input")
                )
                if (state.groups.size > 1) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedGroupFilter == null,
                            onClick = { selectedGroupFilter = null },
                            label = { Text(s.all) }
                        )
                        state.groups.forEach { g ->
                            FilterChip(
                                selected = selectedGroupFilter == g.id,
                                onClick = { selectedGroupFilter = if (selectedGroupFilter == g.id) null else g.id },
                                label = { Text(g.name) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            if (filteredPayments.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Payments,
                    title = s.noRecordsFound,
                    subtitle = if (state.payments.isEmpty()) {
                        "Record manual or partial member payments here. Balances update automatically."
                    } else {
                        "No payments match your search or group filter."
                    },
                    actionLabel = if (state.payments.isEmpty() && state.activeMembers.isNotEmpty()) s.addPayment else null,
                    onAction = if (state.payments.isEmpty() && state.activeMembers.isNotEmpty()) ({ editingPayment = null; showForm = true }) else null
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filteredPayments, key = { it.id }) { p ->
                        val mem = state.memberMap[p.memberId]
                        val grp = state.groupMap[p.groupId]
                        val locked = state.lockMap[p.groupId to p.monthKey] == true
                        val remainingBal = memberSummaryMap[p.memberId]?.remainingBalance
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, dego.subtleBorder),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        MonoIdBadge(p.id)
                                        if (locked) LockStatusPill(true)
                                    }
                                    Text(
                                        CurrencyUtils.formatInr(p.amount),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.Bold,
                                        color = dego.success
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(mem?.name ?: p.memberId, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${grp?.name ?: p.groupId} • Month ${p.monthNumber} (${p.monthKey}) • ${DateUtils.formatIsoDisplay(p.paymentDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (p.notes.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(p.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            val receipt = ShareAndSmsService.buildPaymentReceiptMessage(
                                                isTamil = state.preferences.language == AppLanguage.TAMIL,
                                                companyName = state.preferences.companyName,
                                                receiptId = p.id,
                                                memberName = mem?.name ?: p.memberId,
                                                memberId = p.memberId,
                                                groupName = grp?.name ?: p.groupId,
                                                monthNumber = p.monthNumber,
                                                monthKey = p.monthKey,
                                                dateDisplay = DateUtils.formatIsoDisplay(p.paymentDate),
                                                amountFormatted = CurrencyUtils.formatInr(p.amount),
                                                remainingBalanceFormatted = remainingBal?.let { CurrencyUtils.formatInr(it) },
                                                notes = p.notes
                                            )
                                            ShareAndSmsService.shareTextMessage(
                                                context = context,
                                                message = receipt,
                                                title = "${s.sendReceipt} ${p.id}",
                                                preferWhatsApp = false
                                            )
                                        },
                                        modifier = Modifier.testTag("share_receipt_${p.id}")
                                    ) {
                                        Icon(
                                            Icons.Outlined.Share,
                                            contentDescription = s.sendReceipt,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { editingPayment = p; showForm = true }, enabled = !locked) {
                                        Icon(Icons.Outlined.Edit, contentDescription = s.edit, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { deletingPayment = p }, enabled = !locked) {
                                        Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = if (locked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        PaymentFormDialog(
            state = state,
            initial = editingPayment,
            onDismiss = { showForm = false },
            onSave = { grpId, memId, mNum, mKey, date, amt, notes ->
                val cur = editingPayment
                if (cur == null) {
                    onAddPayment(grpId, memId, mNum, mKey, date, amt, notes)
                } else {
                    onUpdatePayment(cur.id, mNum, mKey, date, amt, notes)
                }
                showForm = false
            }
        )
    }

    deletingPayment?.let { p ->
        ConfirmActionDialog(
            title = "${s.delete} ${p.id}",
            message = s.deletePaymentWarning,
            confirmLabel = s.delete,
            isDestructive = true,
            onConfirm = { onDeletePayment(p.id) },
            onDismiss = { deletingPayment = null }
        )
    }
}

@Composable
private fun PaymentFormDialog(
    state: AppUiState,
    initial: PaymentEntity?,
    onDismiss: () -> Unit,
    onSave: (groupId: String, memberId: String, monthNumber: Int, monthKey: String, date: String, amount: Double, notes: String) -> Unit
) {
    val s = LocalAppStrings.current
    val groups = state.activeGroups.ifEmpty { state.groups }
    var selectedGroupId by remember { mutableStateOf(initial?.groupId ?: groups.firstOrNull()?.id.orEmpty()) }
    val group = groups.find { it.id == selectedGroupId }
    val membersInGroup = remember(state.activeMembers, selectedGroupId) {
        state.activeMembers.filter { it.groupId == selectedGroupId }
    }
    var selectedMemberId by remember(selectedGroupId) {
        mutableStateOf(
            if (initial != null && initial.groupId == selectedGroupId) initial.memberId
            else membersInGroup.firstOrNull()?.id.orEmpty()
        )
    }
    val monthOptions = remember(group) {
        if (group != null) DateUtils.generateMonthOptions(group.startDate, group.durationMonths)
        else emptyList()
    }
    var selectedMonth by remember(selectedGroupId) {
        mutableStateOf(
            monthOptions.find { it.monthKey == initial?.monthKey }
                ?: monthOptions.firstOrNull()
        )
    }
    var paymentDate by remember { mutableStateOf(initial?.paymentDate ?: DateUtils.todayIso()) }
    var amountText by remember { mutableStateOf(initial?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    val isLocked = selectedMonth?.let { state.lockMap[selectedGroupId to it.monthKey] == true } ?: false
    val memberSummary = state.memberSummaries.find { it.member.id == selectedMemberId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) s.addPayment else s.editPayment) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SelectorDropdownField(
                    label = s.selectGroup,
                    selectedText = group?.let { "${it.name} (${it.id})" } ?: "No groups",
                    items = groups,
                    itemLabel = { "${it.name} (${it.id})" },
                    onSelected = { selectedGroupId = it.id; err = null },
                    enabled = initial == null
                )
                SelectorDropdownField(
                    label = s.selectMember,
                    selectedText = state.memberMap[selectedMemberId]?.let { "${it.name} (${it.id})" } ?: "No members in group",
                    items = membersInGroup,
                    itemLabel = { "${it.name} (${it.id})" },
                    onSelected = { selectedMemberId = it.id; err = null },
                    enabled = initial == null
                )
                if (memberSummary != null) {
                    Text(
                        "Current Paid: ${CurrencyUtils.formatInr(memberSummary.totalPaid)}  •  Pending: ${CurrencyUtils.formatInr(memberSummary.remainingBalance)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                SelectorDropdownField(
                    label = s.selectMonth,
                    selectedText = selectedMonth?.displayLabel ?: "No months",
                    items = monthOptions,
                    itemLabel = { m ->
                        val lck = state.lockMap[selectedGroupId to m.monthKey] == true
                        if (lck) "${m.displayLabel} (LOCKED)" else m.displayLabel
                    },
                    onSelected = { selectedMonth = it; err = null }
                )
                if (isLocked) {
                    Text(s.monthLockedError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                DatePickerField(s.paymentDate, paymentDate) { paymentDate = it }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; err = null },
                    label = { Text(s.paymentAmount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(s.notesOptional) },
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLocked,
                onClick = {
                    val amt = CurrencyUtils.parseAmount(amountText)
                    val m = selectedMonth
                    when {
                        selectedGroupId.isBlank() -> err = "Select a chit group"
                        selectedMemberId.isBlank() -> err = "Add and select a member in this group"
                        m == null -> err = "Select a chit month"
                        amt == null || amt <= 0.0 -> err = "Enter a valid payment amount"
                        else -> onSave(selectedGroupId, selectedMemberId, m.monthNumber, m.monthKey, paymentDate, amt, notes.trim())
                    }
                },
                modifier = Modifier.testTag("payment_save_button")
            ) { Text(s.savePayment) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
