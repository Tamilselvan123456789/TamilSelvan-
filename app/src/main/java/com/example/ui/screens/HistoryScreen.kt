package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.TransactionEntity
import com.example.data.model.TransactionType
import com.example.domain.CurrencyUtils
import com.example.domain.DateUtils
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoIdBadge
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.SelectorDropdownField
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState

@Composable
fun HistoryScreen(state: AppUiState) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var filterGroupId by remember { mutableStateOf<String?>(null) }
    var filterMemberId by remember { mutableStateOf<String?>(null) }
    var filterMonthKey by remember { mutableStateOf<String?>(null) }
    var filterDate by remember { mutableStateOf<String?>(null) }
    var filterType by remember { mutableStateOf<String?>(null) }
    var selectedTxn by remember { mutableStateOf<TransactionEntity?>(null) }

    val availableMonths = remember(state.transactions) {
        state.transactions.map { it.monthKey }.distinct().sortedDescending()
    }
    val availableDates = remember(state.transactions) {
        state.transactions.map { it.transactionDate }.distinct().sortedDescending()
    }

    val filteredTxns = remember(state.transactions, searchQuery, filterGroupId, filterMemberId, filterMonthKey, filterDate, filterType) {
        val q = searchQuery.trim().lowercase()
        state.transactions.filter { t ->
            (filterGroupId == null || t.groupId == filterGroupId) &&
                (filterMemberId == null || t.memberId == filterMemberId) &&
                (filterMonthKey == null || t.monthKey == filterMonthKey) &&
                (filterDate == null || t.transactionDate == filterDate) &&
                (filterType == null || t.transactionType == filterType) &&
                (q.isEmpty() ||
                    t.id.lowercase().contains(q) ||
                    t.referenceId.lowercase().contains(q) ||
                    t.memberName.lowercase().contains(q) ||
                    t.groupName.lowercase().contains(q) ||
                    t.monthKey.lowercase().contains(q))
        }
    }

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("${s.allTransactions} (${filteredTxns.size})") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("${s.auditHistory} (${state.audits.size})") })
        }

        if (tabIndex == 0) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                SearchFieldBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search ID, member, group, month...",
                    leadingIcon = Icons.Outlined.Search
                )
                Spacer(Modifier.height(8.dp))
                // Filter chips: Type
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text(s.all) })
                    FilterChip(selected = filterType == TransactionType.PAYMENT.code, onClick = { filterType = TransactionType.PAYMENT.code }, label = { Text(s.navPayments) })
                    FilterChip(selected = filterType == TransactionType.AMOUNT_GIVEN.code, onClick = { filterType = TransactionType.AMOUNT_GIVEN.code }, label = { Text(s.amountGiven) })
                    if (filterGroupId != null || filterMemberId != null || filterMonthKey != null || filterDate != null) {
                        FilterChip(
                            selected = false,
                            onClick = { filterGroupId = null; filterMemberId = null; filterMonthKey = null; filterDate = null },
                            label = { Text("Reset Filters") }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SelectorDropdownField(
                        label = s.navGroups,
                        selectedText = filterGroupId?.let { state.groupMap[it]?.name ?: it } ?: s.all,
                        items = listOf<String?>(null) + state.groups.map { it.id },
                        itemLabel = { id -> if (id == null) s.all else state.groupMap[id]?.name ?: id },
                        onSelected = { filterGroupId = it; filterMemberId = null },
                        modifier = Modifier.weight(1f)
                    )
                    SelectorDropdownField(
                        label = s.selectMonth,
                        selectedText = filterMonthKey ?: s.all,
                        items = listOf<String?>(null) + availableMonths,
                        itemLabel = { it ?: s.all },
                        onSelected = { filterMonthKey = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SelectorDropdownField(
                        label = s.navMembers,
                        selectedText = filterMemberId?.let { state.memberMap[it]?.name ?: it } ?: s.all,
                        items = listOf<String?>(null) + state.allMembers
                            .filter { filterGroupId == null || it.groupId == filterGroupId }
                            .map { it.id },
                        itemLabel = { id -> if (id == null) s.all else state.memberMap[id]?.name ?: id },
                        onSelected = { filterMemberId = it },
                        modifier = Modifier.weight(1f)
                    )
                    SelectorDropdownField(
                        label = s.selectDate,
                        selectedText = filterDate?.let { DateUtils.formatIsoDisplay(it) } ?: s.all,
                        items = listOf<String?>(null) + availableDates,
                        itemLabel = { d -> if (d == null) s.all else DateUtils.formatIsoDisplay(d) },
                        onSelected = { filterDate = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))

                if (filteredTxns.isEmpty()) {
                    EmptyStateView(Icons.Outlined.History, s.noRecordsFound, "Every payment and amount-given record appears here permanently.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredTxns, key = { it.id }) { t ->
                            val isPayment = t.transactionType == TransactionType.PAYMENT.code
                            val statusColor = when (t.status) {
                                "DELETED" -> MaterialTheme.colorScheme.error
                                "EDITED" -> dego.warning
                                else -> dego.success
                            }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, dego.subtleBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().clickable { selectedTxn = t }
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            MonoIdBadge(t.id)
                                            StatusPill(t.status, statusColor.copy(alpha = 0.14f), statusColor)
                                        }
                                        Text(
                                            text = if (isPayment) "+${CurrencyUtils.formatInr(t.paymentAmount)}"
                                            else "-${CurrencyUtils.formatInr(t.amountGiven)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                            fontWeight = FontWeight.Bold,
                                            color = if (t.status == "DELETED") MaterialTheme.colorScheme.outline
                                            else if (isPayment) dego.success else dego.goldAccent
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "${t.memberName} • ${t.groupName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "M${t.monthNumber} (${t.monthKey}) • ${DateUtils.formatIsoDisplay(t.transactionDate)} • Bal: ${CurrencyUtils.formatInr(t.remainingBalance)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (state.audits.isEmpty()) {
                EmptyStateView(Icons.Outlined.History, s.noRecordsFound, "Create, edit, and delete audit snapshots will appear here.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.audits, key = { it.id }) { a ->
                        val color = when (a.action) {
                            "DELETE" -> MaterialTheme.colorScheme.error
                            "EDIT" -> dego.warning
                            else -> dego.success
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, dego.subtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MonoIdBadge(a.transactionId)
                                        StatusPill(a.action, color.copy(alpha = 0.14f), color)
                                    }
                                    Text(DateUtils.formatMillisDateTime(a.changedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (a.previousValues != "{}") {
                                    Text("${s.previousValues}:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(a.previousValues, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                                }
                                Text("${s.updatedValues}:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(a.updatedValues, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                                if (a.reason.isNotBlank()) {
                                    Text(a.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedTxn?.let { txn ->
        val txnAudits = state.audits.filter { it.transactionId == txn.id }
        AlertDialog(
            onDismissRequest = { selectedTxn = null },
            title = { Text("${txn.id} • ${txn.transactionType}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("${s.memberName}: ${txn.memberName} (${txn.memberId})")
                    Text("${s.groupName}: ${txn.groupName} (${txn.groupId})")
                    Text("Reference: ${txn.referenceId}")
                    Text("Month: M${txn.monthNumber} (${txn.monthKey})")
                    Text("Date: ${DateUtils.formatIsoDisplay(txn.transactionDate)}")
                    Text("Payment Amt: ${CurrencyUtils.formatInr(txn.paymentAmount)}")
                    Text("Amount Given: ${CurrencyUtils.formatInr(txn.amountGiven)}")
                    Text("Remaining Bal: ${CurrencyUtils.formatInr(txn.remainingBalance)}")
                    Text("Status: ${txn.status}", fontWeight = FontWeight.SemiBold)
                    if (txn.notes.isNotBlank()) Text("Notes: ${txn.notes}")
                    if (txnAudits.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider()
                        Text("${s.auditHistory} (${txnAudits.size})", style = MaterialTheme.typography.titleSmall)
                        txnAudits.forEach { a ->
                            Text(
                                "${a.action} • ${DateUtils.formatMillisDateTime(a.changedAt)}\nPrev: ${a.previousValues}\nNew: ${a.updatedValues}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedTxn = null }) { Text(s.close) } }
        )
    }
}
