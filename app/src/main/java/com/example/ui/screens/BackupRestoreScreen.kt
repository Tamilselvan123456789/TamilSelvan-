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
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.BackupInfoEntity
import com.example.domain.DateUtils
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState

@Composable
fun BackupRestoreScreen(
    state: AppUiState,
    onCreateManualBackup: () -> Unit,
    onExportBackupToFolder: () -> Unit,
    onImportRestoreFromFile: () -> Unit,
    onRestoreBackup: (String) -> Unit,
    onDeleteBackup: (BackupInfoEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    var pendingRestore by remember { mutableStateOf<BackupInfoEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<BackupInfoEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, dego.subtleBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(s.autoDailyBackup, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Last Auto Backup: ${state.preferences.lastAutoBackupDate.ifBlank { "Pending" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = dego.success
                            )
                        }
                    }
                    Text(
                        s.noDriveNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onCreateManualBackup, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.manualBackup)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onExportBackupToFolder, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.exportBackupFile, maxLines = 1)
                        }
                        OutlinedButton(onClick = onImportRestoreFromFile, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.importRestoreFile, maxLines = 1)
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "${s.savedBackups} (${state.backups.size})") }

        if (state.backups.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Backup,
                    title = s.noRecordsFound,
                    subtitle = "Tap Create Backup Now to save your first offline local snapshot."
                )
            }
        } else {
            items(state.backups, key = { it.id }) { b ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, dego.subtleBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(b.fileName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(
                                label = b.backupType,
                                containerColor = if (b.backupType == "AUTO") dego.success.copy(alpha = 0.14f)
                                else dego.goldAccent.copy(alpha = 0.16f),
                                contentColor = if (b.backupType == "AUTO") dego.success else dego.goldAccent
                            )
                        }
                        Text(
                            "${DateUtils.formatMillisDateTime(b.createdAt)} • ${b.sizeBytes / 1024 + 1} KB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${b.groupCount} groups • ${b.memberCount} members • ${b.paymentCount} payments • ${b.distributionCount} given",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(onClick = { pendingRestore = b }) {
                                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.restore)
                            }
                            Spacer(Modifier.width(4.dp))
                            IconButton(onClick = { pendingDelete = b }) {
                                Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRestore?.let { b ->
        ConfirmActionDialog(
            title = s.restore,
            message = "${s.restoreWarning}\n\nFile: ${b.fileName}",
            confirmLabel = s.restore,
            onConfirm = { onRestoreBackup(b.filePath) },
            onDismiss = { pendingRestore = null }
        )
    }

    pendingDelete?.let { b ->
        ConfirmActionDialog(
            title = s.delete,
            message = "Delete local backup file ${b.fileName}?",
            confirmLabel = s.delete,
            isDestructive = true,
            onConfirm = { onDeleteBackup(b) },
            onDismiss = { pendingDelete = null }
        )
    }
}
