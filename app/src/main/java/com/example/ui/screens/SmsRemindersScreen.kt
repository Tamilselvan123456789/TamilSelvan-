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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.domain.CurrencyUtils
import com.example.i18n.LocalAppStrings
import com.example.service.ShareAndSmsService
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState

@Composable
fun SmsRemindersScreen(
    state: AppUiState,
    onSaveTemplate: (AppLanguage, String) -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    val context = LocalContext.current
    val isTamil = state.preferences.language == AppLanguage.TAMIL

    val pendingList = remember(state.memberSummaries) {
        state.memberSummaries.filter { it.remainingBalance > 0.0 }
            .sortedByDescending { it.remainingBalance }
    }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var template by remember(state.preferences.language, state.preferences.smsTemplateEn, state.preferences.smsTemplateTa) {
        mutableStateOf(
            if (isTamil) state.preferences.smsTemplateTa else state.preferences.smsTemplateEn
        )
    }

    fun formatMessageFor(name: String, balance: Double): String {
        return template
            .replace("[Member Name]", name)
            .replace("[Balance Amount]", CurrencyUtils.formatInr(balance).removePrefix("₹"))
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
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.smsTemplate, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = template,
                        onValueChange = { template = it },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Placeholders: [Member Name], [Balance Amount]",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        s.smsChargeNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = dego.warning
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onSaveTemplate(state.preferences.language, template) }) {
                            Text("Save Default Template")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${s.pendingMembers} (${pendingList.size})", style = MaterialTheme.typography.titleMedium)
                Row {
                    TextButton(onClick = { selectedIds = pendingList.map { it.member.id }.toSet() }) { Text(s.selectAll) }
                    TextButton(onClick = { selectedIds = emptySet() }) { Text(s.clearSelection) }
                }
            }
        }

        if (selectedIds.isNotEmpty()) {
            item {
                val chosen = pendingList.filter { it.member.id in selectedIds }
                val message = if (chosen.size == 1) {
                    formatMessageFor(chosen.first().member.name, chosen.first().remainingBalance)
                } else {
                    template.replace("[Member Name]", "Member").replace("[Balance Amount]", "Pending Amount")
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${chosen.size} member(s) selected", style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    ShareAndSmsService.openSmsComposer(context, chosen.map { it.member.mobile }, message)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.sendSms)
                            }
                            OutlinedButton(
                                onClick = {
                                    ShareAndSmsService.shareTextMessage(context, message, "Payment Reminder", preferWhatsApp = true)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("WhatsApp")
                            }
                        }
                    }
                }
            }
        }

        if (pendingList.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Sms,
                    title = "All Clear!",
                    subtitle = "No members currently have pending balances."
                )
            }
        } else {
            items(pendingList, key = { it.member.id }) { ms ->
                val checked = ms.member.id in selectedIds
                val msg = formatMessageFor(ms.member.name, ms.remainingBalance)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, dego.subtleBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedIds = if (checked) selectedIds - ms.member.id else selectedIds + ms.member.id
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selectedIds = if (it) selectedIds + ms.member.id else selectedIds - ms.member.id
                            }
                        )
                        Column(Modifier.weight(1f)) {
                            Text("${ms.member.name} (${ms.member.id})", style = MaterialTheme.typography.titleSmall)
                            Text("${ms.groupName} • ${ms.member.mobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Pending: ${CurrencyUtils.formatInr(ms.remainingBalance)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                color = dego.pending
                            )
                        }
                        IconButton(onClick = { ShareAndSmsService.copyToClipboard(context, "Reminder", msg) }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = s.copyMessage, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { ShareAndSmsService.openSmsComposer(context, listOf(ms.member.mobile), msg) }) {
                            Icon(Icons.Outlined.Sms, contentDescription = s.sendSms, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
