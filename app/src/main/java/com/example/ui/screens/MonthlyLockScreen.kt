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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.CurrencyUtils
import com.example.domain.DateUtils
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LockStatusPill
import com.example.ui.components.SelectorDropdownField
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState

@Composable
fun MonthlyLockScreen(
    state: AppUiState,
    onToggleLock: (groupId: String, monthNumber: Int, monthKey: String, lock: Boolean) -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var selectedGroupId by remember(state.groups) {
        mutableStateOf(state.activeGroups.firstOrNull()?.id ?: state.groups.firstOrNull()?.id.orEmpty())
    }
    var pendingToggle by remember { mutableStateOf<Triple<Int, String, Boolean>?>(null) }

    val selectedGroup = state.groupMap[selectedGroupId]
    val months = remember(selectedGroup) {
        if (selectedGroup != null) DateUtils.generateMonthOptions(selectedGroup.startDate, selectedGroup.durationMonths)
        else emptyList()
    }

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(s.monthlyStatus) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("${s.lockHistory} (${state.lockHistory.size})") })
        }

        if (tabIndex == 0) {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(12.dp))
                SelectorDropdownField(
                    label = s.selectGroup,
                    selectedText = selectedGroup?.let { "${it.name} (${it.id})" } ?: "No groups",
                    items = state.groups,
                    itemLabel = { "${it.name} (${it.id})" },
                    onSelected = { selectedGroupId = it.id }
                )
                Spacer(Modifier.height(12.dp))

                if (months.isEmpty()) {
                    EmptyStateView(Icons.Outlined.Lock, s.noRecordsFound, "Create a chit group to manage monthly account locks.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(months, key = { it.monthKey }) { m ->
                            val isLocked = state.lockMap[selectedGroupId to m.monthKey] == true
                            val monthCollection = state.payments
                                .filter { it.groupId == selectedGroupId && it.monthKey == m.monthKey }
                                .sumOf { it.amount }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, dego.subtleBorder),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(m.displayLabel, style = MaterialTheme.typography.titleSmall)
                                            LockStatusPill(isLocked)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "${s.totalCollection}: ${CurrencyUtils.formatInr(monthCollection)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isLocked) {
                                        OutlinedButton(onClick = { pendingToggle = Triple(m.monthNumber, m.monthKey, false) }) {
                                            Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.unlockMonth)
                                        }
                                    } else {
                                        Button(
                                            onClick = { pendingToggle = Triple(m.monthNumber, m.monthKey, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                        ) {
                                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.lockMonth)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (state.lockHistory.isEmpty()) {
                EmptyStateView(Icons.Outlined.Lock, s.noRecordsFound, "Every lock and unlock action is recorded here permanently.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.lockHistory, key = { it.id }) { h ->
                        val isLocked = h.action == "LOCKED"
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
                                    Text("${h.groupName} • M${h.monthNumber} (${h.monthKey})", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        DateUtils.formatMillisDateTime(h.timestamp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = if (isLocked) s.locked else s.unlocked,
                                    containerColor = if (isLocked) MaterialTheme.colorScheme.errorContainer else dego.success.copy(alpha = 0.14f),
                                    contentColor = if (isLocked) MaterialTheme.colorScheme.error else dego.success
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingToggle?.let { (mNum, mKey, lockNow) ->
        ConfirmActionDialog(
            title = if (lockNow) "${s.lockMonth}: $mKey" else "${s.unlockMonth}: $mKey",
            message = if (lockNow) {
                "Locking prevents adding, editing, or deleting payments and amount-given records for this month until unlocked."
            } else {
                "Unlocking permits editing records for $mKey again. This action will be logged in Lock History."
            },
            confirmLabel = s.confirm,
            onConfirm = { onToggleLock(selectedGroupId, mNum, mKey, lockNow) },
            onDismiss = { pendingToggle = null }
        )
    }
}
