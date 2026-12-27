package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.ChitGroupEntity
import com.example.data.model.GroupStatus
import com.example.domain.CurrencyUtils
import com.example.domain.DateUtils
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoIdBadge
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState

@Composable
fun ChitGroupsScreen(
    state: AppUiState,
    showCompletedOnly: Boolean = false,
    onCreateGroup: (name: String, totalAmount: Double, memberCount: Int, durationMonths: Int, startDate: String, endDate: String, notes: String) -> Unit,
    onUpdateGroup: (ChitGroupEntity) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onSetGroupStatus: (String, GroupStatus) -> Unit,
    onOpenGroupDetail: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    var searchQuery by remember { mutableStateOf("") }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<ChitGroupEntity?>(null) }
    var deletingGroup by remember { mutableStateOf<ChitGroupEntity?>(null) }

    val filtered = remember(state.groupSummaries, searchQuery, showCompletedOnly) {
        state.groupSummaries.filter { gs ->
            val matchesStatus = if (showCompletedOnly) {
                gs.group.status == GroupStatus.COMPLETED.code
            } else {
                gs.group.status == GroupStatus.ACTIVE.code
            }
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                gs.group.name.lowercase().contains(q) ||
                gs.group.id.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            if (!showCompletedOnly) {
                FloatingActionButton(
                    onClick = { editingGroup = null; showFormDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_group_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = s.createChitGroup)
                }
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
            SearchFieldBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = s.search + " " + s.navGroups,
                leadingIcon = Icons.Outlined.Search
            )
            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Groups,
                    title = s.noRecordsFound,
                    subtitle = if (showCompletedOnly) {
                        "Completed chit groups will be permanently archived here."
                    } else {
                        "Create unlimited chit groups with custom amounts, durations, and dates."
                    },
                    actionLabel = if (!showCompletedOnly) s.createChitGroup else null,
                    onAction = if (!showCompletedOnly) ({ editingGroup = null; showFormDialog = true }) else null
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.group.id }) { gs ->
                        val g = gs.group
                        val isCompleted = g.status == GroupStatus.COMPLETED.code
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, dego.subtleBorder),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenGroupDetail(g.id) }
                                .testTag("group_card_${g.id}")
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        MonoIdBadge(g.id)
                                        Text(
                                            text = g.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatusPill(
                                        label = if (isCompleted) s.completed else s.active,
                                        containerColor = if (isCompleted) dego.goldAccent.copy(alpha = 0.16f)
                                        else dego.success.copy(alpha = 0.14f),
                                        contentColor = if (isCompleted) dego.goldAccent else dego.success
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MetricMini(s.totalChitAmount, CurrencyUtils.formatInr(g.totalAmount))
                                    MetricMini(s.totalCollection, CurrencyUtils.formatInr(gs.totalCollection), dego.success)
                                    MetricMini(s.pendingBalance, CurrencyUtils.formatInr(gs.pendingBalance), dego.pending)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${gs.activeMembers}/${g.memberCount} members • ${g.durationMonths}M • ${DateUtils.formatIsoDisplay(g.startDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row {
                                        IconButton(onClick = { editingGroup = g; showFormDialog = true }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = s.edit, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { deletingGroup = g }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        GroupFormDialog(
            initial = editingGroup,
            onDismiss = { showFormDialog = false },
            onSave = { name, amount, count, duration, start, end, notes ->
                val cur = editingGroup
                if (cur == null) {
                    onCreateGroup(name, amount, count, duration, start, end, notes)
                } else {
                    onUpdateGroup(
                        cur.copy(
                            name = name,
                            totalAmount = amount,
                            memberCount = count,
                            durationMonths = duration,
                            startDate = start,
                            endDate = end,
                            notes = notes
                        )
                    )
                }
                showFormDialog = false
            }
        )
    }

    deletingGroup?.let { grp ->
        ConfirmActionDialog(
            title = s.delete + " " + grp.name,
            message = s.deleteGroupWarning,
            confirmLabel = s.delete,
            isDestructive = true,
            onConfirm = { onDeleteGroup(grp.id) },
            onDismiss = { deletingGroup = null }
        )
    }
}

@Composable
fun GroupDetailScreen(
    groupId: String,
    state: AppUiState,
    onBack: () -> Unit,
    onSetGroupStatus: (String, GroupStatus) -> Unit,
    onOpenMember: (String) -> Unit,
    onExportGroupPdf: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    val summary = state.groupSummaries.find { it.group.id == groupId }
    if (summary == null) {
        EmptyStateView(Icons.Outlined.Groups, s.noRecordsFound, "Group not found", "Back", onBack)
        return
    }
    val group = summary.group
    val isCompleted = group.status == GroupStatus.COMPLETED.code
    var tabIndex by remember { mutableIntStateOf(0) }
    val groupMembers = remember(state.memberSummaries, groupId) {
        state.memberSummaries.filter { it.member.groupId == groupId }
    }
    val groupPayments = remember(state.payments, groupId) {
        state.payments.filter { it.groupId == groupId }.sortedByDescending { it.paymentDate }
    }
    val groupGiven = remember(state.distributions, groupId) {
        state.distributions.filter { it.groupId == groupId }.sortedByDescending { it.givenDate }
    }

    Column(Modifier.fillMaxSize()) {
        // Group Dashboard Header Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, dego.subtleBorder),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonoIdBadge(group.id)
                            StatusPill(
                                label = if (isCompleted) s.completed else s.active,
                                containerColor = if (isCompleted) dego.goldAccent.copy(alpha = 0.16f) else dego.success.copy(alpha = 0.14f),
                                contentColor = if (isCompleted) dego.goldAccent else dego.success
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(group.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${DateUtils.formatIsoDisplay(group.startDate)} → ${DateUtils.formatIsoDisplay(group.endDate)} • ${group.durationMonths}M",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onExportGroupPdf(group.id) }) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = s.generatePdf, tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricMini(s.totalChitAmount, CurrencyUtils.formatInr(group.totalAmount))
                    MetricMini(s.totalCollection, CurrencyUtils.formatInr(summary.totalCollection), dego.success)
                    MetricMini(s.pendingBalance, CurrencyUtils.formatInr(summary.pendingBalance), dego.pending)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricMini(s.amountGiven, CurrencyUtils.formatInr(summary.totalAmountGiven), dego.goldAccent)
                    MetricMini(s.remainingPool, CurrencyUtils.formatInr(summary.remainingPool))
                    MetricMini(s.totalMembers, "${groupMembers.size}/${group.memberCount}")
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        onSetGroupStatus(group.id, if (isCompleted) GroupStatus.ACTIVE else GroupStatus.COMPLETED)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        if (isCompleted) Icons.Outlined.Replay else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isCompleted) s.reopenGroup else s.markCompleted)
                }
            }
        }

        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(s.navMembers) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(s.navPayments) })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text(s.amountGiven) })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tabIndex) {
                0 -> {
                    if (groupMembers.isEmpty()) {
                        item { EmptyStateView(Icons.Outlined.Groups, s.noRecordsFound, "No members assigned to this chit group yet.") }
                    } else {
                        items(groupMembers, key = { it.member.id }) { ms ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, dego.subtleBorder),
                                modifier = Modifier.fillMaxWidth().clickable { onOpenMember(ms.member.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            MonoIdBadge(ms.member.id)
                                            Text(ms.member.name, style = MaterialTheme.typography.titleSmall)
                                        }
                                        Text(ms.member.mobile, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(CurrencyUtils.formatInr(ms.totalPaid), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono), color = dego.success)
                                        Text("Bal: ${CurrencyUtils.formatInr(ms.remainingBalance)}", style = MaterialTheme.typography.labelSmall, color = dego.pending)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (groupPayments.isEmpty()) {
                        item { EmptyStateView(Icons.Outlined.Groups, s.noRecordsFound, "No payments recorded for this group yet.") }
                    } else {
                        items(groupPayments, key = { it.id }) { p ->
                            val mem = state.memberMap[p.memberId]
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, dego.subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(mem?.name ?: p.memberId, style = MaterialTheme.typography.titleSmall)
                                        Text("M${p.monthNumber} (${p.monthKey}) • ${DateUtils.formatIsoDisplay(p.paymentDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(CurrencyUtils.formatInr(p.amount), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono), color = dego.success)
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (groupGiven.isEmpty()) {
                        item { EmptyStateView(Icons.Outlined.Groups, s.noRecordsFound, "No amount-given records for this group yet.") }
                    } else {
                        items(groupGiven, key = { it.id }) { d ->
                            val mem = state.memberMap[d.memberId]
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, dego.subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(mem?.name ?: d.memberId, style = MaterialTheme.typography.titleSmall)
                                        Text("M${d.monthNumber} (${d.monthKey}) • ${DateUtils.formatIsoDisplay(d.givenDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(CurrencyUtils.formatInr(d.givenAmount), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono), color = dego.goldAccent)
                                        Text("Rem: ${CurrencyUtils.formatInr(d.remainingAmount)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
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
private fun GroupFormDialog(
    initial: ChitGroupEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, amount: Double, memberCount: Int, duration: Int, startDate: String, endDate: String, notes: String) -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var amountText by remember { mutableStateOf(initial?.totalAmount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty()) }
    var membersText by remember { mutableStateOf(initial?.memberCount?.toString().orEmpty()) }
    var durationText by remember { mutableStateOf(initial?.durationMonths?.toString().orEmpty()) }
    var startDate by remember { mutableStateOf(initial?.startDate ?: DateUtils.todayIso()) }
    var endDate by remember { mutableStateOf(initial?.endDate ?: DateUtils.addMonthsIso(DateUtils.todayIso(), 10)) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) s.createChitGroup else s.edit + " " + initial.id) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; err = null },
                    label = { Text(s.groupName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_name_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; err = null },
                    label = { Text(s.totalChitAmount + " (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_amount_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = membersText,
                        onValueChange = { membersText = it.filter(Char::isDigit); err = null },
                        label = { Text(s.memberCount) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("group_members_input")
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = {
                            val clean = it.filter(Char::isDigit)
                            durationText = clean
                            clean.toIntOrNull()?.takeIf { m -> m > 0 }?.let { m ->
                                endDate = DateUtils.addMonthsIso(startDate, m)
                            }
                            err = null
                        },
                        label = { Text(s.durationMonths) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("group_duration_input")
                    )
                }
                DatePickerField(s.startDate, startDate) { picked ->
                    startDate = picked
                    durationText.toIntOrNull()?.takeIf { it > 0 }?.let { m ->
                        endDate = DateUtils.addMonthsIso(picked, m)
                    }
                }
                DatePickerField(s.endDate, endDate) { endDate = it }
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
                onClick = {
                    val amt = CurrencyUtils.parseAmount(amountText)
                    val mem = membersText.toIntOrNull()
                    val dur = durationText.toIntOrNull()
                    when {
                        name.isBlank() -> err = "Enter chit group name"
                        amt == null || amt <= 0.0 -> err = "Enter a valid chit amount"
                        mem == null || mem <= 0 -> err = "Enter valid member count"
                        dur == null || dur <= 0 -> err = "Enter valid duration in months"
                        else -> onSave(name.trim(), amt, mem, dur, startDate, endDate, notes.trim())
                    }
                },
                modifier = Modifier.testTag("group_save_button")
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}

@Composable
fun MetricMini(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono), fontWeight = FontWeight.SemiBold, color = valueColor, maxLines = 1)
    }
}
