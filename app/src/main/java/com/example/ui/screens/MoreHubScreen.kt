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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.LocalDegoColors

private data class MoreMenuItem(
    val route: AppRoute,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun MoreHubScreen(onNavigate: (AppRoute) -> Unit) {
    val s = LocalAppStrings.current
    val dego = LocalDegoColors.current
    val primary = MaterialTheme.colorScheme.primary

    val items = listOf(
        MoreMenuItem(AppRoute.AMOUNT_GIVEN, s.navAmountGiven, "Manual payout distribution & duplicate guard", Icons.Outlined.Paid, dego.goldAccent),
        MoreMenuItem(AppRoute.HISTORY, s.navHistory, "All transactions, filters & audit history", Icons.Outlined.History, primary),
        MoreMenuItem(AppRoute.REPORTS, s.navReports, "Daily, monthly, yearly & member reports", Icons.Outlined.Assessment, dego.success),
        MoreMenuItem(AppRoute.PDF_EXCEL, s.navPdfExcel, "Generate PDF statements & .xlsx Excel files", Icons.Outlined.PictureAsPdf, primary),
        MoreMenuItem(AppRoute.SMS_REMINDERS, s.navSmsReminders, "Pending balance alerts via SMS & WhatsApp", Icons.Outlined.Sms, dego.pending),
        MoreMenuItem(AppRoute.MONTHLY_LOCK, s.navMonthlyLock, "Lock / unlock monthly accounts & history", Icons.Outlined.Lock, dego.warning),
        MoreMenuItem(AppRoute.COMPLETED_CHITS, s.navCompletedChits, "Preserved archive of finished chit groups", Icons.Outlined.Archive, dego.goldAccent),
        MoreMenuItem(AppRoute.BACKUP_RESTORE, s.navBackupRestore, "Automatic daily local backup & restore", Icons.Outlined.Backup, dego.success),
        MoreMenuItem(AppRoute.SETTINGS, s.navSettings, "PIN security, Tamil/English, theme & company", Icons.Outlined.Settings, primary)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items, key = { it.route.route }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, dego.subtleBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(item.route) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(item.tint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
