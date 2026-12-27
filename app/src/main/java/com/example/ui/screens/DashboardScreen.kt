package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.GroupStatus
import com.example.data.model.TransactionType
import com.example.domain.CurrencyUtils
import com.example.domain.DateUtils
import com.example.domain.FinancialCalculator
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState

@Composable
fun DashboardScreen(
    state: AppUiState,
    onNavigate: (AppRoute) -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenMonthlyReport: (String) -> Unit = { onNavigate(AppRoute.REPORTS) }
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    val stats = state.dashboardStats
    val activeSummaries = state.groupSummaries.filter { it.group.status == GroupStatus.ACTIVE.code }
    val recentTxns = state.transactions.filter { it.status != "DELETED" }.take(6)

    var selectedMonthKey by remember { mutableStateOf(DateUtils.currentMonthKey()) }
    val monthlyOverview = remember(selectedMonthKey, state.groups, state.activeMembers, state.payments, state.distributions) {
        FinancialCalculator.buildMonthlyReport(
            monthKey = selectedMonthKey,
            groupId = null,
            groups = state.groups,
            members = state.activeMembers,
            payments = state.payments,
            distributions = state.distributions
        )
    }
    val paidCount = monthlyOverview.memberPayments.count { it.paidInMonth > 0.0 }
    val unpaidCount = monthlyOverview.memberPayments.count { it.paidInMonth <= 0.0 }
    val totalActiveMembersInMonth = monthlyOverview.memberPayments.size
    val monthPaidRatio = if (totalActiveMembersInMonth > 0) {
        (paidCount.toFloat() / totalActiveMembersInMonth.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val bannerPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_dego_banner_1798334143719) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Summary Banner Card (Total Collection + Offline Badge)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(dego.bannerStart, dego.bannerEnd)))
                ) {
                    AsyncImage(
                        model = R.drawable.img_dego_banner_1798334143719,
                        contentDescription = null,
                        placeholder = bannerPreview,
                        error = bannerPreview,
                        contentScale = ContentScale.Crop,
                        alpha = 0.45f,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = state.preferences.companyName.ifBlank { s.appName },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = dego.bannerAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = DateUtils.formatIsoDisplay(DateUtils.todayIso()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD5E6DF)
                                )
                            }
                            StatusPill(
                                label = "${stats.activeGroups} ${s.active}",
                                containerColor = dego.bannerAccent.copy(alpha = 0.22f),
                                contentColor = dego.bannerAccent,
                                icon = Icons.Rounded.CheckCircle
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = s.totalCollection,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFCDE2DA)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = CurrencyUtils.formatInr(stats.totalCollection),
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.testTag("dashboard_total_collection")
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = s.todaysCollection,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCDE2DA)
                                )
                                Text(
                                    text = CurrencyUtils.formatInr(stats.todaysCollection),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                    color = dego.bannerAccent
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = s.pendingBalance,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCDE2DA)
                                )
                                Text(
                                    text = CurrencyUtils.formatInr(stats.pendingBalance),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                    color = Color(0xFFFFCFC9)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Remaining 4/5 Main Financial KPI Cards in balanced 2x2 grid (so all 5 requested cards are prominent!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiCard(
                        title = s.totalMembers,
                        value = stats.totalMembers.toString(),
                        icon = Icons.Outlined.Groups,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("kpi_total_members"),
                        onClick = { onNavigate(AppRoute.MEMBERS) }
                    )
                    DashboardKpiCard(
                        title = s.totalChitAmount,
                        value = CurrencyUtils.formatInr(stats.totalChitAmount),
                        icon = Icons.Outlined.Savings,
                        accent = dego.goldAccent,
                        modifier = Modifier.weight(1f).testTag("kpi_total_chit_amount"),
                        onClick = { onNavigate(AppRoute.GROUPS) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiCard(
                        title = s.pendingBalance,
                        value = CurrencyUtils.formatInr(stats.pendingBalance),
                        icon = Icons.Outlined.PendingActions,
                        accent = dego.pending,
                        modifier = Modifier.weight(1f).testTag("kpi_pending_balance"),
                        onClick = { onNavigate(AppRoute.SMS_REMINDERS) }
                    )
                    DashboardKpiCard(
                        title = s.todaysCollection,
                        value = CurrencyUtils.formatInr(stats.todaysCollection),
                        icon = Icons.Outlined.Today,
                        accent = dego.success,
                        modifier = Modifier.weight(1f).testTag("kpi_todays_collection"),
                        onClick = { onNavigate(AppRoute.REPORTS) }
                    )
                }
            }
        }

        // Monthly Total Collection & Pending Amount Card (with interactive month stepper)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, dego.subtleBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("dashboard_monthly_card")
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = s.monthlyReport,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { selectedMonthKey = DateUtils.shiftMonthKey(selectedMonthKey, -1) },
                                modifier = Modifier.testTag("dashboard_prev_month")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                            }
                            Text(
                                text = DateUtils.formatMonthKeyDisplay(selectedMonthKey),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { selectedMonthKey = DateUtils.shiftMonthKey(selectedMonthKey, 1) },
                                modifier = Modifier.testTag("dashboard_next_month")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = dego.success.copy(alpha = 0.11f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = s.monthlyCollection,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dego.success
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = CurrencyUtils.formatInr(monthlyOverview.collection),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = dego.success,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("dashboard_monthly_collection")
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = dego.pending.copy(alpha = 0.11f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = s.monthlyPending,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dego.pending
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = CurrencyUtils.formatInr(monthlyOverview.pendingAmount),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = dego.pending,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("dashboard_monthly_pending")
                                )
                            }
                        }
                    }

                    if (totalActiveMembersInMonth > 0) {
                        LinearProgressIndicator(
                            progress = { monthPaidRatio },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = dego.success,
                            trackColor = dego.pending.copy(alpha = 0.22f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                label = "$paidCount ${s.paidMembers}",
                                containerColor = dego.success.copy(alpha = 0.14f),
                                contentColor = dego.success
                            )
                            StatusPill(
                                label = "$unpaidCount ${s.unpaidMembers}",
                                containerColor = dego.pending.copy(alpha = 0.14f),
                                contentColor = dego.pending
                            )
                        }
                        TextButton(onClick = { onOpenMonthlyReport(selectedMonthKey) }) {
                            Text(s.viewMonthlyReport)
                        }
                    }
                }
            }
        }

        // Quick Actions Grid (6 required actions)
        item {
            SectionHeader(title = s.quickActions)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(s.createChitGroup, Icons.Rounded.AddCircle, MaterialTheme.colorScheme.primary, Modifier.weight(1f).testTag("qa_create_group")) {
                        onNavigate(AppRoute.GROUPS)
                    }
                    QuickActionTile(s.addMember, Icons.Outlined.PersonAdd, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f).testTag("qa_add_member")) {
                        onNavigate(AppRoute.MEMBERS)
                    }
                    QuickActionTile(s.addPayment, Icons.Rounded.AddCard, dego.success, Modifier.weight(1f).testTag("qa_add_payment")) {
                        onNavigate(AppRoute.PAYMENTS)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(s.amountGiven, Icons.Outlined.Paid, dego.goldAccent, Modifier.weight(1f).testTag("qa_amount_given")) {
                        onNavigate(AppRoute.AMOUNT_GIVEN)
                    }
                    QuickActionTile(s.viewReports, Icons.Outlined.Assessment, MaterialTheme.colorScheme.primary, Modifier.weight(1f).testTag("qa_reports")) {
                        onNavigate(AppRoute.REPORTS)
                    }
                    QuickActionTile(s.viewHistory, Icons.Outlined.History, MaterialTheme.colorScheme.secondary, Modifier.weight(1f).testTag("qa_history")) {
                        onNavigate(AppRoute.HISTORY)
                    }
                }
            }
        }

        // Active Chit Groups Overview
        item {
            SectionHeader(
                title = s.activeGroupsOverview,
                actionText = s.all,
                onActionClick = { onNavigate(AppRoute.GROUPS) }
            )
        }

        if (activeSummaries.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, dego.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EmptyStateView(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = s.noRecordsFound,
                        subtitle = "Create your first chit group to begin tracking members and collections.",
                        actionLabel = s.createChitGroup,
                        onAction = { onNavigate(AppRoute.GROUPS) }
                    )
                }
            }
        } else {
            items(activeSummaries.take(4), key = { it.group.id }) { gs ->
                val expectedTotal = if (gs.activeMembers > 0) gs.group.totalAmount * gs.activeMembers else gs.group.totalAmount
                val progress = if (expectedTotal > 0) (gs.totalCollection / expectedTotal).toFloat().coerceIn(0f, 1f) else 0f
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, dego.subtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenGroup(gs.group.id) }
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = gs.group.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${gs.group.id} • ${gs.activeMembers}/${gs.group.memberCount} members • ${gs.group.durationMonths}M",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = CurrencyUtils.formatInr(gs.group.totalAmount),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = dego.success,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${s.totalCollection}: ${CurrencyUtils.formatInr(gs.totalCollection)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = dego.success
                            )
                            Text(
                                text = "${s.pendingBalance}: ${CurrencyUtils.formatInr(gs.pendingBalance)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = dego.pending
                            )
                        }
                    }
                }
            }
        }

        // Recent Transactions
        if (recentTxns.isNotEmpty()) {
            item {
                SectionHeader(
                    title = s.recentTransactions,
                    actionText = s.all,
                    onActionClick = { onNavigate(AppRoute.HISTORY) }
                )
            }
            items(recentTxns, key = { it.id }) { txn ->
                val isPayment = txn.transactionType == TransactionType.PAYMENT.code
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, dego.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPayment) dego.success.copy(alpha = 0.14f)
                                    else dego.goldAccent.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPayment) Icons.Rounded.SouthWest else Icons.Rounded.ArrowOutward,
                                contentDescription = null,
                                tint = if (isPayment) dego.success else dego.goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = txn.memberName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${txn.groupName} • M${txn.monthNumber} • ${DateUtils.formatIsoDisplay(txn.transactionDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isPayment) "+${CurrencyUtils.formatInr(txn.paymentAmount)}"
                            else "-${CurrencyUtils.formatInr(txn.amountGiven)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                            color = if (isPayment) dego.success else dego.goldAccent
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun DashboardKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalDegoColors.current.subtleBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalDegoColors.current.subtleBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
