package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.domain.DateUtils
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.components.DegoBrandLogo
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.AmountGivenScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.ChitGroupsScreen
import com.example.ui.screens.ColorThemePickerGrid
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.MonthlyLockScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.PdfExcelScreen
import com.example.ui.screens.ReportPreviewShareDialog
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmsRemindersScreen
import com.example.ui.theme.DegoChitTheme
import com.example.ui.viewmodel.GeneratedReportFile
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiMessage
import kotlinx.coroutines.launch

private data class DrawerEntry(val route: AppRoute, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DegoChitApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val appStrings = remember(state.preferences.language) { stringsFor(state.preferences.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            when (msg) {
                is UiMessage.Info -> snackbarHostState.showSnackbar(msg.text)
                is UiMessage.Error -> snackbarHostState.showSnackbar(msg.text)
            }
        }
    }

    DegoChitTheme(
        themeMode = state.preferences.themeMode,
        colorTheme = state.preferences.colorTheme,
        language = state.preferences.language
    ) {
        CompositionLocalProvider(LocalAppStrings provides appStrings) {
            run {
                var currentRoute by remember { mutableStateOf(AppRoute.DASHBOARD) }
                var selectedGroupId by remember { mutableStateOf<String?>(null) }
                var selectedMemberId by remember { mutableStateOf<String?>(null) }
                var previousRoute by remember { mutableStateOf(AppRoute.DASHBOARD) }
                var previewReport by remember { mutableStateOf<GeneratedReportFile?>(null) }
                var showColorPickerDialog by remember { mutableStateOf(false) }
                var reportsInitialTab by remember { mutableIntStateOf(0) }
                var reportsInitialMonthKey by remember { mutableStateOf(DateUtils.currentMonthKey()) }
                var reportsNavRequestId by remember { mutableIntStateOf(0) }

                val drawerState = rememberDrawerState(DrawerValue.Closed)
                val scope = rememberCoroutineScope()

                // SAF Launchers for Save PDF/Excel & Local Backup Export/Import
                val saveReportLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("*/*")
                ) { uri ->
                    val rep = previewReport
                    if (uri != null && rep != null) {
                        viewModel.copyReportToUri(rep.file, uri)
                    }
                }
                val exportBackupLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) viewModel.exportBackupToUri(uri)
                }
                val importBackupLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) viewModel.restoreFromUri(uri)
                }

                fun navigate(route: AppRoute) {
                    if (route == AppRoute.REPORTS) {
                        reportsInitialTab = 0
                        reportsInitialMonthKey = DateUtils.currentMonthKey()
                        reportsNavRequestId++
                    }
                    if (route != currentRoute) {
                        previousRoute = currentRoute
                        currentRoute = route
                    }
                    scope.launch { drawerState.close() }
                }

                fun openMonthlyReport(monthKey: String) {
                    reportsInitialTab = 1
                    reportsInitialMonthKey = monthKey
                    reportsNavRequestId++
                    if (currentRoute != AppRoute.REPORTS) {
                        previousRoute = currentRoute
                        currentRoute = AppRoute.REPORTS
                    }
                    scope.launch { drawerState.close() }
                }

                BackHandler(enabled = currentRoute != AppRoute.DASHBOARD && currentRoute != AppRoute.GROUP_DETAIL && currentRoute != AppRoute.MEMBER_PROFILE) {
                    currentRoute = AppRoute.DASHBOARD
                }

                val drawerEntries = listOf(
                    DrawerEntry(AppRoute.DASHBOARD, appStrings.navDashboard, Icons.Outlined.Dashboard),
                    DrawerEntry(AppRoute.GROUPS, appStrings.navGroups, Icons.Outlined.Groups),
                    DrawerEntry(AppRoute.MEMBERS, appStrings.navMembers, Icons.Outlined.PeopleOutline),
                    DrawerEntry(AppRoute.PAYMENTS, appStrings.navPayments, Icons.Outlined.Payments),
                    DrawerEntry(AppRoute.AMOUNT_GIVEN, appStrings.navAmountGiven, Icons.Outlined.Paid),
                    DrawerEntry(AppRoute.HISTORY, appStrings.navHistory, Icons.Outlined.History),
                    DrawerEntry(AppRoute.REPORTS, appStrings.navReports, Icons.Outlined.Assessment),
                    DrawerEntry(AppRoute.PDF_EXCEL, appStrings.navPdfExcel, Icons.Outlined.PictureAsPdf),
                    DrawerEntry(AppRoute.SMS_REMINDERS, appStrings.navSmsReminders, Icons.Outlined.Sms),
                    DrawerEntry(AppRoute.MONTHLY_LOCK, appStrings.navMonthlyLock, Icons.Outlined.Lock),
                    DrawerEntry(AppRoute.COMPLETED_CHITS, appStrings.navCompletedChits, Icons.Outlined.Archive),
                    DrawerEntry(AppRoute.BACKUP_RESTORE, appStrings.navBackupRestore, Icons.Outlined.Backup),
                    DrawerEntry(AppRoute.SETTINGS, appStrings.navSettings, Icons.Outlined.Settings)
                )

                val pageTitle = when (currentRoute) {
                    AppRoute.DASHBOARD -> appStrings.appName
                    AppRoute.GROUPS -> appStrings.navGroups
                    AppRoute.GROUP_DETAIL -> appStrings.groupDashboard
                    AppRoute.MEMBERS -> appStrings.navMembers
                    AppRoute.MEMBER_PROFILE -> appStrings.memberProfile
                    AppRoute.PAYMENTS -> appStrings.navPayments
                    AppRoute.AMOUNT_GIVEN -> appStrings.navAmountGiven
                    AppRoute.HISTORY -> appStrings.navHistory
                    AppRoute.REPORTS -> appStrings.navReports
                    AppRoute.PDF_EXCEL -> appStrings.navPdfExcel
                    AppRoute.SMS_REMINDERS -> appStrings.navSmsReminders
                    AppRoute.MONTHLY_LOCK -> appStrings.navMonthlyLock
                    AppRoute.COMPLETED_CHITS -> appStrings.navCompletedChits
                    AppRoute.BACKUP_RESTORE -> appStrings.navBackupRestore
                    AppRoute.SETTINGS -> appStrings.navSettings
                    AppRoute.MORE -> appStrings.navMore
                }

                val isDetailScreen = currentRoute == AppRoute.GROUP_DETAIL || currentRoute == AppRoute.MEMBER_PROFILE

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(modifier = Modifier.widthIn(max = 300.dp)) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DegoBrandLogo(size = 46.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            state.preferences.companyName.ifBlank { "DEGO CHIT" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            appStrings.offlineReady,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                HorizontalDivider(Modifier.padding(bottom = 8.dp))
                                drawerEntries.forEach { entry ->
                                    NavigationDrawerItem(
                                        label = { Text(entry.label) },
                                        icon = { Icon(entry.icon, contentDescription = null) },
                                        selected = currentRoute == entry.route,
                                        onClick = { navigate(entry.route) },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                ) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 700.dp
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Text(
                                            pageTitle,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    navigationIcon = {
                                        if (isDetailScreen) {
                                            IconButton(onClick = { currentRoute = previousRoute }) {
                                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                            }
                                        } else {
                                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                                Icon(Icons.Outlined.Menu, contentDescription = "Open menu")
                                            }
                                        }
                                    },
                                    actions = {
                                        IconButton(onClick = { showColorPickerDialog = true }) {
                                            Icon(Icons.Outlined.Palette, contentDescription = appStrings.appColor)
                                        }
                                        IconButton(onClick = { navigate(AppRoute.SETTINGS) }) {
                                            Icon(Icons.Outlined.Settings, contentDescription = appStrings.navSettings)
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        titleContentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            },
                            bottomBar = {
                                if (!useRail && !isDetailScreen) {
                                    NavigationBar(
                                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                    ) {
                                        NavigationBarItem(
                                            selected = currentRoute == AppRoute.DASHBOARD,
                                            onClick = { navigate(AppRoute.DASHBOARD) },
                                            icon = { Icon(if (currentRoute == AppRoute.DASHBOARD) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard, null) },
                                            label = { Text(appStrings.navDashboard, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        )
                                        NavigationBarItem(
                                            selected = currentRoute == AppRoute.GROUPS,
                                            onClick = { navigate(AppRoute.GROUPS) },
                                            icon = { Icon(if (currentRoute == AppRoute.GROUPS) Icons.Rounded.Groups else Icons.Outlined.Groups, null) },
                                            label = { Text(appStrings.navGroups, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        )
                                        NavigationBarItem(
                                            selected = currentRoute == AppRoute.MEMBERS,
                                            onClick = { navigate(AppRoute.MEMBERS) },
                                            icon = { Icon(if (currentRoute == AppRoute.MEMBERS) Icons.Rounded.People else Icons.Outlined.PeopleOutline, null) },
                                            label = { Text(appStrings.navMembers, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        )
                                        NavigationBarItem(
                                            selected = currentRoute == AppRoute.PAYMENTS,
                                            onClick = { navigate(AppRoute.PAYMENTS) },
                                            icon = { Icon(if (currentRoute == AppRoute.PAYMENTS) Icons.Rounded.Payments else Icons.Outlined.Payments, null) },
                                            label = { Text(appStrings.navPayments, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        )
                                        NavigationBarItem(
                                            selected = currentRoute == AppRoute.MORE ||
                                                currentRoute in listOf(
                                                    AppRoute.AMOUNT_GIVEN, AppRoute.HISTORY, AppRoute.REPORTS,
                                                    AppRoute.PDF_EXCEL, AppRoute.SMS_REMINDERS, AppRoute.MONTHLY_LOCK,
                                                    AppRoute.COMPLETED_CHITS, AppRoute.BACKUP_RESTORE, AppRoute.SETTINGS
                                                ),
                                            onClick = { navigate(AppRoute.MORE) },
                                            icon = { Icon(Icons.Outlined.Apps, null) },
                                            label = { Text(appStrings.navMore, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRail && !isDetailScreen) {
                                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                        NavigationRailItem(
                                            selected = currentRoute == AppRoute.DASHBOARD,
                                            onClick = { navigate(AppRoute.DASHBOARD) },
                                            icon = { Icon(Icons.Outlined.Dashboard, null) },
                                            label = { Text(appStrings.navDashboard) }
                                        )
                                        NavigationRailItem(
                                            selected = currentRoute == AppRoute.GROUPS,
                                            onClick = { navigate(AppRoute.GROUPS) },
                                            icon = { Icon(Icons.Outlined.Groups, null) },
                                            label = { Text(appStrings.navGroups) }
                                        )
                                        NavigationRailItem(
                                            selected = currentRoute == AppRoute.MEMBERS,
                                            onClick = { navigate(AppRoute.MEMBERS) },
                                            icon = { Icon(Icons.Outlined.PeopleOutline, null) },
                                            label = { Text(appStrings.navMembers) }
                                        )
                                        NavigationRailItem(
                                            selected = currentRoute == AppRoute.PAYMENTS,
                                            onClick = { navigate(AppRoute.PAYMENTS) },
                                            icon = { Icon(Icons.Outlined.Payments, null) },
                                            label = { Text(appStrings.navPayments) }
                                        )
                                        NavigationRailItem(
                                            selected = currentRoute == AppRoute.MORE,
                                            onClick = { navigate(AppRoute.MORE) },
                                            icon = { Icon(Icons.Outlined.Apps, null) },
                                            label = { Text(appStrings.navMore) }
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .widthIn(max = 840.dp)
                                            .fillMaxWidth()
                                    ) {
                                        if (isBusy) {
                                            LinearProgressIndicator(Modifier.fillMaxWidth())
                                        }
                                        Crossfade(targetState = currentRoute, label = "route_fade") { route ->
                                            when (route) {
                                                AppRoute.DASHBOARD -> DashboardScreen(
                                                    state = state,
                                                    onNavigate = ::navigate,
                                                    onOpenGroup = { gid ->
                                                        selectedGroupId = gid
                                                        navigate(AppRoute.GROUP_DETAIL)
                                                    },
                                                    onOpenMonthlyReport = ::openMonthlyReport
                                                )
                                                AppRoute.GROUPS -> ChitGroupsScreen(
                                                    state = state,
                                                    showCompletedOnly = false,
                                                    onCreateGroup = { n, a, c, d, sD, eD, nt ->
                                                        viewModel.createGroup(n, a, c, d, sD, eD, nt)
                                                    },
                                                    onUpdateGroup = viewModel::updateGroup,
                                                    onDeleteGroup = viewModel::deleteGroup,
                                                    onSetGroupStatus = viewModel::setGroupStatus,
                                                    onOpenGroupDetail = { gid ->
                                                        selectedGroupId = gid
                                                        navigate(AppRoute.GROUP_DETAIL)
                                                    }
                                                )
                                                AppRoute.COMPLETED_CHITS -> ChitGroupsScreen(
                                                    state = state,
                                                    showCompletedOnly = true,
                                                    onCreateGroup = { n, a, c, d, sD, eD, nt ->
                                                        viewModel.createGroup(n, a, c, d, sD, eD, nt)
                                                    },
                                                    onUpdateGroup = viewModel::updateGroup,
                                                    onDeleteGroup = viewModel::deleteGroup,
                                                    onSetGroupStatus = viewModel::setGroupStatus,
                                                    onOpenGroupDetail = { gid ->
                                                        selectedGroupId = gid
                                                        navigate(AppRoute.GROUP_DETAIL)
                                                    }
                                                )
                                                AppRoute.GROUP_DETAIL -> GroupDetailScreen(
                                                    groupId = selectedGroupId.orEmpty(),
                                                    state = state,
                                                    onBack = { currentRoute = previousRoute },
                                                    onSetGroupStatus = viewModel::setGroupStatus,
                                                    onOpenMember = { mid ->
                                                        selectedMemberId = mid
                                                        navigate(AppRoute.MEMBER_PROFILE)
                                                    },
                                                    onExportGroupPdf = { gid ->
                                                        val g = state.groupMap[gid]
                                                        val pays = state.payments.filter { it.groupId == gid }
                                                        viewModel.generateCollectionPdf(
                                                            title = "Group Report: ${g?.name ?: gid}",
                                                            subtitle = "Group ID: $gid",
                                                            payments = pays,
                                                            onReady = { previewReport = it }
                                                        )
                                                    }
                                                )
                                                AppRoute.MEMBERS -> MembersScreen(
                                                    state = state,
                                                    onAddMember = { g, n, m, a, j -> viewModel.addMember(g, n, m, a, j) },
                                                    onUpdateMember = viewModel::updateMember,
                                                    onDeleteMember = viewModel::deleteMember,
                                                    onOpenMemberProfile = { mid ->
                                                        selectedMemberId = mid
                                                        navigate(AppRoute.MEMBER_PROFILE)
                                                    }
                                                )
                                                AppRoute.MEMBER_PROFILE -> MemberProfileScreen(
                                                    memberId = selectedMemberId.orEmpty(),
                                                    state = state,
                                                    onBack = { currentRoute = previousRoute },
                                                    onAddPaymentClick = { navigate(AppRoute.PAYMENTS) },
                                                    onGenerateMemberPdf = { mid ->
                                                        viewModel.generateMemberPdf(mid) { previewReport = it }
                                                    },
                                                    onDeleteMember = viewModel::deleteMember
                                                )
                                                AppRoute.PAYMENTS -> PaymentsScreen(
                                                    state = state,
                                                    onAddPayment = { g, m, mn, mk, d, a, nt ->
                                                        viewModel.addPayment(g, m, mn, mk, d, a, nt)
                                                    },
                                                    onUpdatePayment = { pid, mn, mk, d, a, nt ->
                                                        viewModel.updatePayment(pid, mn, mk, d, a, nt)
                                                    },
                                                    onDeletePayment = viewModel::deletePayment
                                                )
                                                AppRoute.AMOUNT_GIVEN -> AmountGivenScreen(
                                                    state = state,
                                                    onAddDistribution = { g, m, mn, mk, d, a, nt ->
                                                        viewModel.addAmountGiven(g, m, mn, mk, d, a, nt)
                                                    },
                                                    onUpdateDistribution = { id, mn, mk, d, a, nt ->
                                                        viewModel.updateAmountGiven(id, mn, mk, d, a, nt)
                                                    },
                                                    onDeleteDistribution = viewModel::deleteAmountGiven,
                                                    onExportAmountGivenPdf = {
                                                        viewModel.generateAmountGivenPdf { previewReport = it }
                                                    }
                                                )
                                                AppRoute.HISTORY -> HistoryScreen(state = state)
                                                AppRoute.REPORTS -> ReportsScreen(
                                                    state = state,
                                                    initialTabIndex = reportsInitialTab,
                                                    initialMonthKey = reportsInitialMonthKey,
                                                    navigationRequestId = reportsNavRequestId,
                                                    onExportCollectionPdf = { title, sub, pays ->
                                                        viewModel.generateCollectionPdf(title, sub, pays) { previewReport = it }
                                                    },
                                                    onExportExcel = { type, gid, dateIso, mKey, yr ->
                                                        viewModel.exportExcelReport(
                                                            exportType = type,
                                                            groupId = gid,
                                                            dateIso = dateIso,
                                                            monthKey = mKey,
                                                            year = yr
                                                        ) { previewReport = it }
                                                    }
                                                )
                                                AppRoute.PDF_EXCEL -> PdfExcelScreen(
                                                    state = state,
                                                    onGenerateMemberPdf = { mid ->
                                                        viewModel.generateMemberPdf(mid) { previewReport = it }
                                                    },
                                                    onGenerateCombinedPdf = { ids ->
                                                        viewModel.generateCombinedMembersPdf(ids) { previewReport = it }
                                                    },
                                                    onGenerateCollectionPdf = { title, sub, type ->
                                                        val pays = when (type) {
                                                            "daily" -> state.payments.filter { it.paymentDate == DateUtils.todayIso() }
                                                            "monthly" -> state.payments.filter { it.monthKey == DateUtils.currentMonthKey() }
                                                            else -> state.payments.filter { it.paymentDate.startsWith(DateUtils.currentYear()) }
                                                        }
                                                        viewModel.generateCollectionPdf(title, sub, pays) { previewReport = it }
                                                    },
                                                    onGenerateAmountGivenPdf = {
                                                        viewModel.generateAmountGivenPdf { previewReport = it }
                                                    },
                                                    onExportExcel = { type, mid ->
                                                        viewModel.exportExcelReport(
                                                            exportType = type,
                                                            memberId = mid
                                                        ) { previewReport = it }
                                                    }
                                                )
                                                AppRoute.SMS_REMINDERS -> SmsRemindersScreen(
                                                    state = state,
                                                    onSaveTemplate = viewModel::saveSmsTemplate
                                                )
                                                AppRoute.MONTHLY_LOCK -> MonthlyLockScreen(
                                                    state = state,
                                                    onToggleLock = viewModel::toggleMonthLock
                                                )
                                                AppRoute.BACKUP_RESTORE -> BackupRestoreScreen(
                                                    state = state,
                                                    onCreateManualBackup = viewModel::createManualBackup,
                                                    onExportBackupToFolder = {
                                                        exportBackupLauncher.launch("DEGO_CHIT_BACKUP_${DateUtils.todayIso()}.json")
                                                    },
                                                    onImportRestoreFromFile = {
                                                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                                    },
                                                    onRestoreBackup = viewModel::restoreFromLocalBackup,
                                                    onDeleteBackup = viewModel::deleteBackup
                                                )
                                                AppRoute.SETTINGS -> SettingsScreen(
                                                    state = state,
                                                    onLanguageChange = viewModel::setLanguage,
                                                    onThemeChange = viewModel::setThemeMode,
                                                    onColorThemeChange = viewModel::setColorTheme,
                                                    onSaveCompanyInfo = viewModel::saveCompanyInfo,
                                                    onOpenBackupRestore = { navigate(AppRoute.BACKUP_RESTORE) }
                                                )
                                                AppRoute.MORE -> MoreHubScreen(onNavigate = ::navigate)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showColorPickerDialog) {
                    AlertDialog(
                        onDismissRequest = { showColorPickerDialog = false },
                        title = { Text(appStrings.appColor) },
                        text = {
                            ColorThemePickerGrid(
                                selected = state.preferences.colorTheme,
                                isTamil = state.preferences.language == AppLanguage.TAMIL,
                                onSelect = {
                                    viewModel.setColorTheme(it)
                                    showColorPickerDialog = false
                                }
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { showColorPickerDialog = false }) {
                                Text(appStrings.close)
                            }
                        }
                    )
                }

                previewReport?.let { rep ->
                    ReportPreviewShareDialog(
                        report = rep,
                        pdfService = viewModel.pdfService,
                        onSaveToDevice = { saveReportLauncher.launch(rep.file.name) },
                        onDismiss = { previewReport = null }
                    )
                }
            }
        }
    }
}
