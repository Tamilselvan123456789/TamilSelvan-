package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.i18n.LocalAppStrings
import com.example.service.PdfReportService
import com.example.service.ShareAndSmsService
import com.example.ui.components.SectionHeader
import com.example.ui.components.SelectorDropdownField
import com.example.ui.theme.LocalDegoColors
import com.example.ui.viewmodel.AppUiState
import com.example.ui.viewmodel.GeneratedReportFile

@Composable
fun PdfExcelScreen(
    state: AppUiState,
    onGenerateMemberPdf: (String) -> Unit,
    onGenerateCombinedPdf: (Set<String>) -> Unit,
    onGenerateCollectionPdf: (title: String, subtitle: String, type: String) -> Unit,
    onGenerateAmountGivenPdf: () -> Unit,
    onExportExcel: (exportType: String, memberId: String?) -> Unit
) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    var selectedMemberId by remember(state.memberSummaries) {
        mutableStateOf(state.memberSummaries.firstOrNull()?.member?.id.orEmpty())
    }
    var selectedCombinedIds by remember { mutableStateOf(setOf<String>()) }
    var showMultiSelectDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(title = "PDF Statements") }

        // Individual Member PDF Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, dego.subtleBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.individualMemberPdf, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    SelectorDropdownField(
                        label = s.selectMember,
                        selectedText = state.memberMap[selectedMemberId]?.let { "${it.name} (${it.id})" } ?: "No members available",
                        items = state.memberSummaries,
                        itemLabel = { "${it.member.name} (${it.member.id}) • ${it.groupName}" },
                        onSelected = { selectedMemberId = it.member.id }
                    )
                    Button(
                        onClick = { onGenerateMemberPdf(selectedMemberId) },
                        enabled = selectedMemberId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.generatePdf)
                    }
                }
            }
        }

        // Combined Members PDF Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, dego.subtleBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.combinedMembersPdf, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (selectedCombinedIds.isEmpty()) "All active members (${state.memberSummaries.size}) will be included."
                        else "${selectedCombinedIds.size} selected members included.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showMultiSelectDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Choose Members")
                        }
                        Button(
                            onClick = { onGenerateCombinedPdf(selectedCombinedIds) },
                            enabled = state.memberSummaries.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.generatePdf)
                        }
                    }
                }
            }
        }

        // Quick PDF Statements
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onGenerateCollectionPdf("Daily Collection Statement", "Date: ${DateUtils.todayIso()}", "daily") },
                    modifier = Modifier.weight(1f)
                ) { Text("Daily PDF") }
                OutlinedButton(
                    onClick = { onGenerateCollectionPdf("Monthly Collection Statement", "Month: ${DateUtils.currentMonthKey()}", "monthly") },
                    modifier = Modifier.weight(1f)
                ) { Text("Monthly PDF") }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onGenerateCollectionPdf("Yearly Collection Statement", "Year: ${DateUtils.currentYear()}", "yearly") },
                    modifier = Modifier.weight(1f)
                ) { Text("Yearly PDF") }
                OutlinedButton(
                    onClick = onGenerateAmountGivenPdf,
                    modifier = Modifier.weight(1f)
                ) { Text("Given PDF") }
            }
        }

        item { Spacer(Modifier.height(6.dp)); SectionHeader(title = s.exportExcel) }

        val excelOptions = listOf(
            "individual_member" to "Individual Member Details (.xlsx)",
            "all_members" to "All Member Details (.xlsx)",
            "chit_groups" to "Chit Group Details (.xlsx)",
            "payment_history" to "Payment History (.xlsx)",
            "daily" to "Daily Collection (.xlsx)",
            "monthly" to "Monthly Collection (.xlsx)",
            "yearly" to "Yearly Collection (.xlsx)",
            "pending" to "Pending Balance Report (.xlsx)",
            "amount_given" to "Amount Given Records (.xlsx)"
        )

        items(excelOptions, key = { it.first }) { (key, title) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, dego.subtleBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onExportExcel(key, if (key == "individual_member") selectedMemberId else null)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, tint = dego.success)
                    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.Share, contentDescription = "Export & Share", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showMultiSelectDialog) {
        AlertDialog(
            onDismissRequest = { showMultiSelectDialog = false },
            title = { Text("Select Members for Combined PDF") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(state.memberSummaries, key = { it.member.id }) { ms ->
                        val checked = ms.member.id in selectedCombinedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCombinedIds = if (checked) selectedCombinedIds - ms.member.id
                                    else selectedCombinedIds + ms.member.id
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedCombinedIds = if (it) selectedCombinedIds + ms.member.id
                                    else selectedCombinedIds - ms.member.id
                                }
                            )
                            Column {
                                Text("${ms.member.name} (${ms.member.id})", style = MaterialTheme.typography.titleSmall)
                                Text(ms.groupName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMultiSelectDialog = false }) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = { selectedCombinedIds = emptySet() }) { Text("Include All") }
            }
        )
    }
}

@Composable
fun ReportPreviewShareDialog(
    report: GeneratedReportFile,
    pdfService: PdfReportService,
    onSaveToDevice: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    var previewBitmaps by remember(report.file) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var loadingPreview by remember(report.file) { mutableStateOf(report.isPdf) }

    LaunchedEffect(report.file) {
        if (report.isPdf) {
            previewBitmaps = pdfService.renderPdfPreviewPages(report.file)
            loadingPreview = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(report.title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    report.file.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (report.isPdf) {
                    if (loadingPreview) {
                        Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (previewBitmaps.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                                .background(Color(0xFFE0E4E1), RoundedCornerShape(8.dp))
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(previewBitmaps) { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "PDF preview page",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "Excel workbook (.xlsx) generated with formatted headers and live SUM totals. Save it to your device or share directly via WhatsApp, Email, or Excel.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Button(
                    onClick = { ShareAndSmsService.shareFile(context, report.file, report.mimeType, report.title, preferWhatsApp = true) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.shareWhatsApp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onSaveToDevice, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.save)
                    }
                    OutlinedButton(
                        onClick = { ShareAndSmsService.shareFile(context, report.file, report.mimeType, report.title, preferWhatsApp = false) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.shareFile)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.close) }
        }
    )
}
