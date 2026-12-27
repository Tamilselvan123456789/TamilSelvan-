package com.example

import android.app.Application
import com.example.data.db.DegoChitDatabase
import com.example.data.repository.ChitRepository
import com.example.security.PinSecurityManager
import com.example.service.BackupService
import com.example.service.ExcelReportService
import com.example.service.PdfReportService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: DegoChitDatabase = DegoChitDatabase.getInstance(application)
    val repository: ChitRepository = ChitRepository(database)
    val pinSecurity: PinSecurityManager = PinSecurityManager(application)
    val backupService: BackupService = BackupService(application, repository)
    val pdfService: PdfReportService = PdfReportService(application)
    val excelService: ExcelReportService = ExcelReportService(application)
}

class DegoChitApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Automatic daily local backup on app launch (no Google Drive!)
        appScope.launch {
            runCatching { container.backupService.runDailyAutoBackupIfNeeded() }
        }
    }
}
