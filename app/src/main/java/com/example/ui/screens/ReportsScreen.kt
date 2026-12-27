package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.PaymentEntity
import com.example.domain.CurrencyUtils
import com.example.domain.DateUtils
import com.example.domain.FinancialCalculator
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SelectorDropdownField
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState

@Composable
fun ReportsScreen(
    state: AppUiState,
    initialTabIndex: Int = 0,
    initialMonthKey: String = DateUtils.currentMonthKey(),
    navigationRequestId: Int = 0,
    onExportCollectionPdf: (title: String, subtitle: String, payments: List<PaymentEntity>) -> Unit,
    onExportExcel: (type: String, groupId: String?, dateIso: String, monthKey: String, year: String) -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    var tabIndex by remember { mutableIntStateOf(initialTabIndex) }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var selectedDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var selectedMonthKey by remember { mutableStateOf(initialMonthKey) }
    var selectedYear by remember { mutableStateOf(DateUtils.currentYear()) }
    var selectedMemberId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(navigationRequestId) {
        tabIndex = initialTabIndex
        selectedMonthKey = initialMonthKey
    }

    val availableMonths = remember(state.payments, state.distributions, selectedMonthKey) {
        (state.payments.map { it.monthKey } + state.distributions.map { it.monthKey } + DateUtils.currentMonthKey() + selectedMonthKey)
            .distinct().sortedDescending()
    }
    val availableYears = remember(state.payments, state.distributions) {
        (state.payments.map { it.paymentDate.take(4) } + state.distributions.map { it.givenDate.take(4) } + DateUtils.currentYear())
            .distinct().sortedDescending()
    }

    Column(Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 12.dp) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(s.dailyReport) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(s.monthlyReport) })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text(s.yearlyReport) })
            Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text(s.memberGroupReport) })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Common group filter
            item {
                SelectorDropdownField(
                    label = s.navGroups,
                    selectedText = selectedGroupId?.let { state.groupMap[it]?.name ?: it } ?: "${s.all} (${s.navGroups})",
                    items = listOf<String?>(null) + state.groups.map { it.id },
                    itemLabel = { id -> if (id == null) "${s.all} (${s.navGroups})" else state.groupMap[id]?.name ?: id },
                    onSelected = { selectedGroupId = it; selectedMemberId = null }
                )
            }

            when (tabIndex) {
                0 -> {
                    item { DatePickerField(s.selectDate, selectedDate) { selectedDate = it } }
                    val report = FinancialCalculator.buildDailyReport(
                        date = selectedDate,
                        groupId = selectedGroupId,
                        memberId = null,
                        groups = state.groups,
                        members = state.activeMembers,
                        payments = state.payments,
                        distributions = state.distributions
                    )
                    item {
                        ReportSummaryCard(
                            title = "${s.dailyReport} • ${DateUtils.formatIsoDisplay(selectedDate)}",
                            items = listOf(
                                s.totalCollection to CurrencyUtils.formatInr(report.collection),
                                s.pendingBalance to CurrencyUtils.formatInr(report.pendingBalance),
                                s.amountGiven to CurrencyUtils.formatInr(report.amountGivenTotal)
                            ),
                            onPdf = {
                                onExportCollectionPdf(
                                    "Daily Collection Report",
                                    "Date: ${DateUtils.formatIsoDisplay(selectedDate)}",
                                    report.payments
                                )
                            },
                            onExcel = { onExportExcel("daily", selectedGroupId, selectedDate, selectedMonthKey, selectedYear) }
                        )
                    }
                    if (report.payments.isEmpty()) {
                        item { EmptyStateView(Icons.Outlined.Assessment, s.noRecordsFound, "No payments recorded on ${DateUtils.formatIsoDisplay(selectedDate)}.") }
                    } else {
                        items(report.payments, key = { it.id }) { p ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, dego.subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(state.memberMap[p.memberId]?.name ?: p.memberId, style = MaterialTheme.typography.titleSmall)
                                        Text("${state.groupMap[p.groupId]?.name ?: p.groupId} • M${p.monthNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(CurrencyUtils.formatInr(p.amount), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono), color = dego.success)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, dego.subtleBorder)
                            ) {
                                IconButton(
                                    onClick = { selectedMonthKey = DateUtils.shiftMonthKey(selectedMonthKey, -1) },
                                    modifier = Modifier.testTag("reports_prev_month")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Previous month"
                                    )
                                }
                            }
                            SelectorDropdownField(
                                label = s.selectMonth,
                                selectedText = DateUtils.formatMonthKeyDisplay(selectedMonthKey),
                                items = availableMonths,
                                itemLabel = { DateUtils.formatMonthKeyDisplay(it) },
                                onSelected = { selectedMonthKey = it },
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, dego.subtleBorder)
                            ) {
                                IconButton(
                                    onClick = { selectedMonthKey = DateUtils.shiftMonthKey(selectedMonthKey, 1) },
                                    modifier = Modifier.testTag("reports_next_month")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Next month"
                                    )
                                }
                            }
                        }
                    }
                    val report = FinancialCalculator.buildMonthlyReport(
                        monthKey = selectedMonthKey,
                        groupId = selectedGroupId,
                        groups = state.groups,
                        members = state.activeMembers,
                        payments = state.payments,
                        distributions = state.distributions
                    )
                    val monthPays = state.payments.filter { it.monthKey == selectedMonthKey && (selectedGroupId == null || it.groupId == selectedGroupId) }
                    val paidCount = report.memberPayments.count { it.paidInMonth > 0.0 }
                    val unpaidCount = report.memberPayments.count { it.paidInMonth <= 0.0 }
                    item {
                        ReportSummaryCard(
                            title = "${s.monthlyReport} • ${DateUtils.formatMonthKeyDisplay(selectedMonthKey)}",
                            items = listOf(
                                s.monthlyCollection to CurrencyUtils.formatInr(report.collection),
                                s.monthlyPending to CurrencyUtils.formatInr(report.pendingAmount),
                                s.amountGiven to CurrencyUtils.formatInr(report.amountGivenTotal)
                            ),
                            onPdf = {
                                onExportCollectionPdf(
                                    "Monthly Collection Report",
                                    "Month: ${DateUtils.formatMonthKeyDisplay(selectedMonthKey)}",
                                    monthPays
                                )
                            },
                            onExcel = { onExportExcel("monthly", selectedGroupId, selectedDate, selectedMonthKey, selectedYear) }
                        )
                    }
                    if (report.memberPayments.isEmpty()) {
                        item { EmptyStateView(Icons.Outlined.Assessment, s.noRecordsFound, "No members found for selected month.") }
                    } else {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    label = "${s.paidMembers}: $paidCount",
                                    containerColor = dego.success.copy(alpha = 0.14f),
                                    contentColor = dego.success
                                )
                                StatusPill(
                                    label = "${s.unpaidMembers}: $unpaidCount",
                                    containerColor = dego.pending.copy(alpha = 0.14f),
                                    contentColor = dego.pending
                                )
                            }
                        }
                        items(report.memberPayments, key = { it.memberId }) { row ->
                            val isPaidThisMonth = row.paidInMonth > 0.0
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, dego.subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${row.memberName} (${row.memberId})", style = MaterialTheme.typography.titleSmall)
                                        Text(row.groupName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        StatusPill(
                                            label = if (isPaidThisMonth) s.paidMembers else s.unpaidMembers,
                                            containerColor = (if (isPaidThisMonth) dego.success else dego.pending).copy(alpha = 0.14f),
                                            contentColor = if (isPaidThisMonth) dego.success else dego.pending
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            CurrencyUtils.formatInr(row.paidInMonth),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                            color = if (isPaidThisMonth) dego.success else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${s.monthlyPending}: ${CurrencyUtils.formatInr(row.pendingBalance)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = dego.pending
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        SelectorDropdownField(
                            label = "Year",
                            selectedText = selectedYear,
                            items = availableYears,
                            itemLabel = { it },
                            onSelected = { selectedYear = it }
                        )
                    }
                    val report = FinancialCalculator.buildYearlyReport(
                        year = selectedYear,
                        groupId = selectedGroupId,
                        groups = state.groups,
                        members = state.activeMembers,
                        payments = state.payments,
                        distributions = state.distributions
                    )
                    val yearPays = state.payments.filter { it.paymentDate.startsWith(selectedYear) && (selectedGroupId == null || it.groupId == selectedGroupId) }
                    item {
                        ReportSummaryCard(
                            title = "${s.yearlyReport} • $selectedYear",
                            items = listOf(
                                s.totalCollection to CurrencyUtils.formatInr(report.collection),
                                s.pendingBalance to CurrencyUtils.formatInr(report.pendingBalance),
                                s.amountGiven to CurrencyUtils.formatInr(report.amountGivenTotal)
                            ),
                            onPdf = {
                                onExportCollectionPdf("Yearly Collection Report", "Year: $selectedYear", yearPays)
                            },
                            onExcel = { onExportExcel("yearly", selectedGroupId, selectedDate, selectedMonthKey, selectedYear) }
                        )
                    }
                    items(report.monthSummaries, key = { it.monthKey }) { row ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, dego.subtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(row.label, style = MaterialTheme.typography.titleSmall)
                                    Text("${row.paymentCount} payments", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(CurrencyUtils.formatInr(row.collection), style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono), color = dego.success)
                                    if (row.amountGiven > 0) {
                                        Text("Given: ${CurrencyUtils.formatInr(row.amountGiven)}", style = MaterialTheme.typography.labelSmall, color = dego.goldAccent)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val members = state.memberSummaries.filter { selectedGroupId == null || it.member.groupId == selectedGroupId }
                    item {
                        SelectorDropdownField(
                            label = s.navMembers,
                            selectedText = selectedMemberId?.let { state.memberMap[it]?.name ?: it } ?: s.all,
                            items = listOf<String?>(null) + members.map { it.member.id },
                            itemLabel = { id -> if (id == null) "${s.all} (${members.size})" else state.memberMap[id]?.let { "${it.name} (${it.id})" } ?: id },
                            onSelected = { selectedMemberId = it }
                        )
                    }
                    val shown = if (selectedMemberId == null) members else members.filter { it.member.id == selectedMemberId }
                    item {
                        ReportSummaryCard(
                            title = if (selectedMemberId == null) "Combined Report" else "Member Report",
                            items = listOf(
                                s.totalMembers to shown.size.toString(),
                                s.totalCollection to CurrencyUtils.formatInr(shown.sumOf { it.totalPaid }),
                                s.pendingBalance to CurrencyUtils.formatInr(shown.sumOf { it.remainingBalance })
                            ),
                            onPdf = {
                                val pays = state.payments.filter { p ->
                                    (selectedGroupId == null || p.groupId == selectedGroupId) &&
                                        (selectedMemberId == null || p.memberId == selectedMemberId)
                                }
                                onExportCollectionPdf("Member & Group Statement", "Filtered ledger report", pays)
                            },
                            onExcel = { onExportExcel("all_members", selectedGroupId, selectedDate, selectedMonthKey, selectedYear) }
                        )
                    }
                    items(shown, key = { it.member.id }) { ms ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, dego.subtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${ms.member.name} (${ms.member.id})", style = MaterialTheme.typography.titleSmall)
                                    Text(ms.groupName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Paid: ${CurrencyUtils.formatInr(ms.totalPaid)}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono), color = dego.success)
                                    Text("Bal: ${CurrencyUtils.formatInr(ms.remainingBalance)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono), color = dego.pending)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportSummaryCard(
    title: String,
    items: List<Pair<String, String>>,
    onPdf: () -> Unit,
    onExcel: () -> Unit
) {
    val dego = LocalDegoColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, dego.subtleBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                items.forEach { (k, v) ->
                    Column {
                        Text(k, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(v, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono), fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPdf, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF")
                }
                OutlinedButton(onClick = onExcel, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Excel")
                }
            }
        }
    }
}
