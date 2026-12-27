package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.AmountGivenEntity
import com.example.domain.CurrencyUtils
import com.example.domain.DateUtils
import com.example.domain.FinancialCalculator
import com.example.i18n.LocalAppStrings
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
fun AmountGivenScreen(
    state: AppUiState,
    onAddDistribution: (groupId: String, memberId: String, monthNumber: Int, monthKey: String, date: String, amount: Double, notes: String) -> Unit,
    onUpdateDistribution: (recordId: String, monthNumber: Int, monthKey: String, date: String, amount: Double, notes: String) -> Unit,
    onDeleteDistribution: (String) -> Unit,
    onExportAmountGivenPdf: () -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    var showForm by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<AmountGivenEntity?>(null) }
    var deletingRecord by remember { mutableStateOf<AmountGivenEntity?>(null) }
    var viewingRecord by remember { mutableStateOf<AmountGivenEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingRecord = null; showForm = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("add_distribution_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = s.saveDistribution)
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
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.amountGiven, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(
                            CurrencyUtils.formatInr(state.distributions.sumOf { it.givenAmount }),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            s.manualMemberNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    OutlinedButton(onClick = onExportAmountGivenPdf) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (state.distributions.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Paid,
                    title = s.noRecordsFound,
                    subtitle = "Manually select a member to record amount distributed for a month.",
                    actionLabel = if (state.activeMembers.isNotEmpty()) s.saveDistribution else null,
                    onAction = if (state.activeMembers.isNotEmpty()) ({ editingRecord = null; showForm = true }) else null
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(state.distributions, key = { it.id }) { d ->
                        val mem = state.memberMap[d.memberId]
                        val grp = state.groupMap[d.groupId]
                        val locked = state.lockMap[d.groupId to d.monthKey] == true
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, dego.subtleBorder),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewingRecord = d }
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        MonoIdBadge(d.id)
                                        if (locked) LockStatusPill(true)
                                    }
                                    Text(
                                        CurrencyUtils.formatInr(d.givenAmount),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.Bold,
                                        color = dego.goldAccent
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(mem?.name ?: d.memberId, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${grp?.name ?: d.groupId} • Month ${d.monthNumber} (${d.monthKey}) • ${DateUtils.formatIsoDisplay(d.givenDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${s.remainingAmount}: ${CurrencyUtils.formatInr(d.remainingAmount)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    IconButton(onClick = { editingRecord = d; showForm = true }, enabled = !locked) {
                                        Icon(Icons.Outlined.Edit, contentDescription = s.edit, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { deletingRecord = d }, enabled = !locked) {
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
        AmountGivenFormDialog(
            state = state,
            initial = editingRecord,
            onDismiss = { showForm = false },
            onSave = { grpId, memId, mNum, mKey, date, amt, notes ->
                val cur = editingRecord
                if (cur == null) {
                    onAddDistribution(grpId, memId, mNum, mKey, date, amt, notes)
                } else {
                    onUpdateDistribution(cur.id, mNum, mKey, date, amt, notes)
                }
                showForm = false
            }
        )
    }

    viewingRecord?.let { d ->
        AlertDialog(
            onDismissRequest = { viewingRecord = null },
            title = { Text("${s.distributionDetails} • ${d.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${s.memberName}: ${state.memberMap[d.memberId]?.name ?: d.memberId} (${d.memberId})")
                    Text("${s.groupName}: ${state.groupMap[d.groupId]?.name ?: d.groupId}")
                    Text("Chit Month: Month ${d.monthNumber} (${d.monthKey})")
                    Text("${s.givenDate}: ${DateUtils.formatIsoDisplay(d.givenDate)}")
                    Text("${s.givenAmount}: ${CurrencyUtils.formatInr(d.givenAmount)}", fontWeight = FontWeight.Bold)
                    Text("${s.remainingAmount}: ${CurrencyUtils.formatInr(d.remainingAmount)}")
                    if (d.notes.isNotBlank()) Text("Notes: ${d.notes}")
                }
            },
            confirmButton = { TextButton(onClick = { viewingRecord = null }) { Text(s.close) } }
        )
    }

    deletingRecord?.let { d ->
        ConfirmActionDialog(
            title = "${s.delete} ${d.id}",
            message = "Delete this amount-given entry? Previous details will remain preserved in Transaction Audit History.",
            confirmLabel = s.delete,
            isDestructive = true,
            onConfirm = { onDeleteDistribution(d.id) },
            onDismiss = { deletingRecord = null }
        )
    }
}

@Composable
private fun AmountGivenFormDialog(
    state: AppUiState,
    initial: AmountGivenEntity?,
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
        mutableStateOf(monthOptions.find { it.monthKey == initial?.monthKey } ?: monthOptions.firstOrNull())
    }
    var givenDate by remember { mutableStateOf(initial?.givenDate ?: DateUtils.todayIso()) }
    var amountText by remember { mutableStateOf(initial?.givenAmount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    val isLocked = selectedMonth?.let { state.lockMap[selectedGroupId to it.monthKey] == true } ?: false
    val hasDuplicate = remember(selectedMemberId, selectedMonth, state.distributions, initial) {
        selectedMonth != null && state.distributions.any { d ->
            !d.isDeleted && d.id != initial?.id &&
                d.memberId == selectedMemberId && d.monthKey == selectedMonth!!.monthKey
        }
    }
    val liveAmount = CurrencyUtils.parseAmount(amountText) ?: 0.0
    val liveRemaining = if (group != null) {
        FinancialCalculator.calculateRemainingPoolForDistribution(
            groupTotalAmount = group.totalAmount,
            existingDistributionsInGroup = state.distributions.filter { it.groupId == group.id },
            newGivenAmount = liveAmount,
            excludingId = initial?.id
        )
    } else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) s.saveDistribution else "${s.edit} ${initial.id}") },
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
                    selectedText = state.memberMap[selectedMemberId]?.let { "${it.name} (${it.id})" } ?: "No members",
                    items = membersInGroup,
                    itemLabel = { "${it.name} (${it.id})" },
                    onSelected = { selectedMemberId = it.id; err = null },
                    enabled = initial == null
                )
                SelectorDropdownField(
                    label = s.selectMonth,
                    selectedText = selectedMonth?.displayLabel ?: "No months",
                    items = monthOptions,
                    itemLabel = { it.displayLabel },
                    onSelected = { selectedMonth = it; err = null }
                )
                if (isLocked) {
                    Text(s.monthLockedError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (hasDuplicate) {
                    Text(s.duplicateDistributionError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                DatePickerField(s.givenDate, givenDate) { givenDate = it }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; err = null },
                    label = { Text(s.givenAmount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("given_amount_input")
                )
                OutlinedTextField(
                    value = CurrencyUtils.formatInr(liveRemaining),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(s.remainingAmount + " (Auto)") },
                    modifier = Modifier.fillMaxWidth()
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
                enabled = !isLocked && !hasDuplicate,
                onClick = {
                    val amt = CurrencyUtils.parseAmount(amountText)
                    val m = selectedMonth
                    when {
                        selectedGroupId.isBlank() -> err = "Select a chit group"
                        selectedMemberId.isBlank() -> err = "Select a member"
                        m == null -> err = "Select a chit month"
                        amt == null || amt <= 0.0 -> err = "Enter a valid amount"
                        else -> onSave(selectedGroupId, selectedMemberId, m.monthNumber, m.monthKey, givenDate, amt, notes.trim())
                    }
                },
                modifier = Modifier.testTag("given_save_button")
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
