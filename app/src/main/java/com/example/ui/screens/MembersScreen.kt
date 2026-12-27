package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.db.ChitGroupEntity
import com.example.data.db.MemberEntity
import com.example.domain.CurrencyUtils
import com.example.domain.DateUtils
import com.example.i18n.LocalAppStrings
import com.example.service.ShareAndSmsService
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoIdBadge
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SelectorDropdownField
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState

@Composable
fun MembersScreen(
    state: AppUiState,
    onAddMember: (groupId: String, name: String, mobile: String, address: String, joiningDate: String) -> Unit,
    onUpdateMember: (MemberEntity) -> Unit,
    onDeleteMember: (String) -> Unit,
    onOpenMemberProfile: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var deletingMember by remember { mutableStateOf<MemberEntity?>(null) }

    val filtered = remember(state.memberSummaries, searchQuery, selectedGroupId) {
        val q = searchQuery.trim().lowercase()
        state.memberSummaries.filter { ms ->
            val matchGroup = selectedGroupId == null || ms.member.groupId == selectedGroupId
            val matchQuery = q.isEmpty() ||
                ms.member.name.lowercase().contains(q) ||
                ms.member.mobile.lowercase().contains(q) ||
                ms.member.id.lowercase().contains(q)
            matchGroup && matchQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingMember = null; showForm = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_member_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = s.addMember)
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
                placeholder = s.searchMemberHint,
                leadingIcon = Icons.Outlined.Search
            )
            if (state.groups.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedGroupId == null,
                        onClick = { selectedGroupId = null },
                        label = { Text(s.all) }
                    )
                    state.groups.forEach { g ->
                        FilterChip(
                            selected = selectedGroupId == g.id,
                            onClick = { selectedGroupId = g.id },
                            label = { Text(g.name) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.PeopleOutline,
                    title = s.noRecordsFound,
                    subtitle = if (state.activeGroups.isEmpty()) {
                        "Create a chit group first, then add members to it."
                    } else {
                        "Add unlimited members. Unique IDs (MEM001, MEM002...) are generated automatically."
                    },
                    actionLabel = if (state.activeGroups.isNotEmpty()) s.addMember else null,
                    onAction = if (state.activeGroups.isNotEmpty()) ({ editingMember = null; showForm = true }) else null
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.member.id }) { ms ->
                        val m = ms.member
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, dego.subtleBorder),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenMemberProfile(m.id) }
                                .testTag("member_card_${m.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = m.name.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        MonoIdBadge(m.id)
                                        Text(m.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text("${ms.groupName} • ${m.mobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = "Paid: ${CurrencyUtils.formatInr(ms.totalPaid)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = dego.success
                                        )
                                        Text(
                                            text = "Bal: ${CurrencyUtils.formatInr(ms.remainingBalance)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = dego.pending
                                        )
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingMember = m; showForm = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = s.edit, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { deletingMember = m }) {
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

    if (showForm) {
        MemberFormDialog(
            groups = state.activeGroups,
            initial = editingMember,
            onDismiss = { showForm = false },
            onSave = { grpId, name, mobile, address, joinDate ->
                val cur = editingMember
                if (cur == null) {
                    onAddMember(grpId, name, mobile, address, joinDate)
                } else {
                    onUpdateMember(cur.copy(name = name, mobile = mobile, address = address, joiningDate = joinDate))
                }
                showForm = false
            }
        )
    }

    deletingMember?.let { m ->
        ConfirmActionDialog(
            title = s.delete + " " + m.name,
            message = s.deleteMemberWarning,
            confirmLabel = s.delete,
            isDestructive = true,
            onConfirm = { onDeleteMember(m.id) },
            onDismiss = { deletingMember = null }
        )
    }
}

/**
 * Individual Member Profile page.
 * Strictly displays financial ledger details only — NO winner status per business rules.
 */
@Composable
fun MemberProfileScreen(
    memberId: String,
    state: AppUiState,
    onBack: () -> Unit,
    onAddPaymentClick: () -> Unit,
    onGenerateMemberPdf: (String) -> Unit,
    onDeleteMember: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    val context = LocalContext.current
    val summary = state.memberSummaries.find { it.member.id == memberId }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (summary == null) {
        EmptyStateView(Icons.Outlined.PeopleOutline, s.noRecordsFound, "Member not found", "Back", onBack)
        return
    }
    val member = summary.member
    val memberPayments = remember(state.payments, memberId) {
        state.payments.filter { it.memberId == memberId }.sortedByDescending { it.paymentDate }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, dego.subtleBorder),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = member.name.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            MonoIdBadge(member.id)
                            Spacer(Modifier.height(4.dp))
                            Text(member.name, style = MaterialTheme.typography.titleLarge)
                            Text(summary.groupName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(member.mobile, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (member.mobile.isNotBlank()) {
                            IconButton(
                                onClick = { ShareAndSmsService.openDialer(context, member.mobile) },
                                modifier = Modifier.testTag("member_call_button")
                            ) {
                                Icon(
                                    Icons.Outlined.Call,
                                    contentDescription = s.callMember,
                                    tint = dego.success,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    if (member.address.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(member.address, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${s.joiningDate}: ${DateUtils.formatIsoDisplay(member.joiningDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetricMini(s.totalChitAmount, CurrencyUtils.formatInr(summary.totalChitAmount))
                        MetricMini(s.totalPaid, CurrencyUtils.formatInr(summary.totalPaid), dego.success)
                        MetricMini(s.pendingBalance, CurrencyUtils.formatInr(summary.remainingBalance), dego.pending)
                    }
                    if (summary.totalChitAmount > 0.0) {
                        val paidRatio = (summary.totalPaid / summary.totalChitAmount).toFloat().coerceIn(0f, 1f)
                        val paidPercent = (paidRatio * 100f).toInt()
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(s.paidLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$paidPercent%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.SemiBold,
                                color = dego.success
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { paidRatio },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = dego.success,
                            trackColor = dego.pending.copy(alpha = 0.2f)
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onAddPaymentClick, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.AddCard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.addPayment, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(onClick = { onGenerateMemberPdf(member.id) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF", maxLines = 1)
                        }
                    }
                    if (summary.remainingBalance > 0.0) {
                        val isTamil = state.preferences.language == AppLanguage.TAMIL
                        val reminderMsg = remember(isTamil, state.preferences.smsTemplateEn, state.preferences.smsTemplateTa, member.name, summary.remainingBalance) {
                            val tmpl = if (isTamil) state.preferences.smsTemplateTa else state.preferences.smsTemplateEn
                            tmpl
                                .replace("[Member Name]", member.name)
                                .replace("[Balance Amount]", CurrencyUtils.formatInr(summary.remainingBalance).removePrefix("₹"))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    ShareAndSmsService.openSmsComposer(context, listOf(member.mobile), reminderMsg)
                                },
                                modifier = Modifier.weight(1f).testTag("member_sms_reminder_button")
                            ) {
                                Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("SMS", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    ShareAndSmsService.shareTextMessage(
                                        context = context,
                                        message = reminderMsg,
                                        title = s.whatsappReminder,
                                        preferWhatsApp = true
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("member_whatsapp_reminder_button")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.whatsappReminder, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "${s.paymentHistory} (${memberPayments.size})",
                actionText = s.delete,
                onActionClick = { showDeleteConfirm = true }
            )
        }

        if (memberPayments.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.AddCard,
                    title = s.noRecordsFound,
                    subtitle = "No payments recorded for ${member.name} yet."
                )
            }
        } else {
            items(memberPayments, key = { it.id }) { p ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, dego.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Month ${p.monthNumber} (${p.monthKey})", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${p.id} • ${DateUtils.formatIsoDisplay(p.paymentDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (p.notes.isNotBlank()) {
                                Text(p.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                CurrencyUtils.formatInr(p.amount),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                color = dego.success
                            )
                            IconButton(
                                onClick = {
                                    val receipt = ShareAndSmsService.buildPaymentReceiptMessage(
                                        isTamil = state.preferences.language == AppLanguage.TAMIL,
                                        companyName = state.preferences.companyName,
                                        receiptId = p.id,
                                        memberName = member.name,
                                        memberId = member.id,
                                        groupName = summary.groupName,
                                        monthNumber = p.monthNumber,
                                        monthKey = p.monthKey,
                                        dateDisplay = DateUtils.formatIsoDisplay(p.paymentDate),
                                        amountFormatted = CurrencyUtils.formatInr(p.amount),
                                        remainingBalanceFormatted = CurrencyUtils.formatInr(summary.remainingBalance),
                                        notes = p.notes
                                    )
                                    ShareAndSmsService.shareTextMessage(
                                        context = context,
                                        message = receipt,
                                        title = "${s.sendReceipt} ${p.id}",
                                        preferWhatsApp = false
                                    )
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.Share,
                                    contentDescription = s.sendReceipt,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = s.delete + " " + member.name,
            message = s.deleteMemberWarning,
            confirmLabel = s.delete,
            isDestructive = true,
            onConfirm = {
                onDeleteMember(member.id)
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun MemberFormDialog(
    groups: List<ChitGroupEntity>,
    initial: MemberEntity?,
    onDismiss: () -> Unit,
    onSave: (groupId: String, name: String, mobile: String, address: String, joiningDate: String) -> Unit
) {
    val s = LocalAppStrings.current
    var selectedGroupId by remember { mutableStateOf(initial?.groupId ?: groups.firstOrNull()?.id.orEmpty()) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var mobile by remember { mutableStateOf(initial?.mobile.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var joiningDate by remember { mutableStateOf(initial?.joiningDate ?: DateUtils.todayIso()) }
    var err by remember { mutableStateOf<String?>(null) }

    val selectedGroupName = groups.find { it.id == selectedGroupId }?.let { "${it.name} (${it.id})" } ?: "Select group"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) s.addMember else "${s.edit} ${initial.id}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SelectorDropdownField(
                    label = s.selectGroup,
                    selectedText = selectedGroupName,
                    items = groups,
                    itemLabel = { "${it.name} (${it.id})" },
                    onSelected = { selectedGroupId = it.id },
                    enabled = initial == null // keep group records strictly separated on edit
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; err = null },
                    label = { Text(s.memberName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_name_input")
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }; err = null },
                    label = { Text(s.mobileNumber) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_mobile_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(s.address) },
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField(s.joiningDate, joiningDate) { joiningDate = it }
                err?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        selectedGroupId.isBlank() -> err = "Create and select a chit group first"
                        name.isBlank() -> err = "Enter member name"
                        mobile.filter(Char::isDigit).length < 7 -> err = "Enter a valid mobile number"
                        else -> onSave(selectedGroupId, name.trim(), mobile.trim(), address.trim(), joiningDate)
                    }
                },
                modifier = Modifier.testTag("member_save_button")
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
