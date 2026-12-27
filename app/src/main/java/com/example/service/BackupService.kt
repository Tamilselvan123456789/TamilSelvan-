package com.example.service

import android.content.Context
import android.net.Uri
import com.example.data.db.AmountGivenEntity
import com.example.data.db.AppSettingEntity
import com.example.data.db.BackupInfoEntity
import com.example.data.db.ChitGroupEntity
import com.example.data.db.LockHistoryEntity
import com.example.data.db.MemberEntity
import com.example.data.db.MonthlyLockEntity
import com.example.data.db.PaymentEntity
import com.example.data.db.TransactionAuditEntity
import com.example.data.db.TransactionEntity
import com.example.data.model.SettingKeys
import com.example.data.repository.ChitRepository
import com.example.data.repository.DatabaseSnapshot
import com.example.domain.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupService(
    private val context: Context,
    private val repository: ChitRepository
) {
    private val backupDir: File
        get() {
            val base = context.getExternalFilesDir("backups") ?: File(context.filesDir, "backups")
            if (!base.exists()) base.mkdirs()
            return base
        }

    suspend fun runDailyAutoBackupIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        val today = DateUtils.todayIso()
        val lastDate = repository.getSetting(SettingKeys.LAST_AUTO_BACKUP_DATE).orEmpty()
        if (lastDate == today) return@withContext false
        val result = createBackup("AUTO")
        if (result.isSuccess) {
            repository.saveSetting(SettingKeys.LAST_AUTO_BACKUP_DATE, today)
            true
        } else {
            false
        }
    }

    suspend fun createBackup(type: String = "MANUAL"): Result<BackupInfoEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = repository.snapshotAllData()
            val json = serializeSnapshot(snapshot)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "DEGO_CHIT_${type}_$stamp.json"
            val file = File(backupDir, fileName)
            file.writeText(json, Charsets.UTF_8)

            val info = BackupInfoEntity(
                fileName = fileName,
                filePath = file.absolutePath,
                backupType = type,
                sizeBytes = file.length(),
                groupCount = snapshot.groups.size,
                memberCount = snapshot.members.size,
                paymentCount = snapshot.payments.count { !it.isDeleted },
                distributionCount = snapshot.distributions.count { !it.isDeleted }
            )
            repository.recordBackupInfo(info)
            info
        }
    }

    suspend fun writeSnapshotToUri(uri: Uri): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = repository.snapshotAllData()
            val jsonBytes = serializeSnapshot(snapshot).toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(jsonBytes)
                out.flush()
            } ?: error("Cannot open destination file for writing")
            jsonBytes.size.toLong()
        }
    }

    suspend fun restoreFromLocalFile(filePath: String): Result<DatabaseSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            require(file.exists()) { "Backup file not found on device" }
            val jsonText = file.readText(Charsets.UTF_8)
            val snapshot = deserializeSnapshot(jsonText)
            repository.restoreSnapshotAtomically(snapshot)
            snapshot
        }
    }

    suspend fun restoreFromUri(uri: Uri): Result<DatabaseSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Unable to read selected backup file")
            val snapshot = deserializeSnapshot(jsonText)
            repository.restoreSnapshotAtomically(snapshot)

            // Save a local copy in backups folder for audit visibility
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "DEGO_CHIT_IMPORTED_$stamp.json"
            val copy = File(backupDir, fileName)
            copy.writeText(jsonText, Charsets.UTF_8)
            repository.recordBackupInfo(
                BackupInfoEntity(
                    fileName = fileName,
                    filePath = copy.absolutePath,
                    backupType = "IMPORTED",
                    sizeBytes = copy.length(),
                    groupCount = snapshot.groups.size,
                    memberCount = snapshot.members.size,
                    paymentCount = snapshot.payments.count { !it.isDeleted },
                    distributionCount = snapshot.distributions.count { !it.isDeleted }
                )
            )
            snapshot
        }
    }

    suspend fun deleteBackup(info: BackupInfoEntity) = withContext(Dispatchers.IO) {
        runCatching { File(info.filePath).takeIf { it.exists() }?.delete() }
        repository.deleteBackupInfo(info.id)
    }

    private fun serializeSnapshot(s: DatabaseSnapshot): String {
        val root = JSONObject()
        root.put("app", "DEGO_CHIT")
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("groups", JSONArray().apply {
            s.groups.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id); put("name", g.name); put("totalAmount", g.totalAmount)
                    put("memberCount", g.memberCount); put("durationMonths", g.durationMonths)
                    put("startDate", g.startDate); put("endDate", g.endDate)
                    put("status", g.status); put("notes", g.notes)
                    put("createdAt", g.createdAt); put("updatedAt", g.updatedAt)
                })
            }
        })

        root.put("members", JSONArray().apply {
            s.members.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("groupId", m.groupId); put("name", m.name)
                    put("mobile", m.mobile); put("address", m.address)
                    put("joiningDate", m.joiningDate); put("isActive", m.isActive)
                    put("createdAt", m.createdAt); put("updatedAt", m.updatedAt)
                })
            }
        })

        root.put("payments", JSONArray().apply {
            s.payments.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("groupId", p.groupId); put("memberId", p.memberId)
                    put("monthNumber", p.monthNumber); put("monthKey", p.monthKey)
                    put("paymentDate", p.paymentDate); put("amount", p.amount)
                    put("notes", p.notes); put("isDeleted", p.isDeleted)
                    put("createdAt", p.createdAt); put("updatedAt", p.updatedAt)
                })
            }
        })

        root.put("distributions", JSONArray().apply {
            s.distributions.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("groupId", d.groupId); put("memberId", d.memberId)
                    put("monthNumber", d.monthNumber); put("monthKey", d.monthKey)
                    put("givenDate", d.givenDate); put("givenAmount", d.givenAmount)
                    put("remainingAmount", d.remainingAmount); put("notes", d.notes)
                    put("isDeleted", d.isDeleted); put("createdAt", d.createdAt); put("updatedAt", d.updatedAt)
                })
            }
        })

        root.put("transactions", JSONArray().apply {
            s.transactions.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("referenceId", t.referenceId)
                    put("groupId", t.groupId); put("groupName", t.groupName)
                    put("memberId", t.memberId); put("memberName", t.memberName)
                    put("monthNumber", t.monthNumber); put("monthKey", t.monthKey)
                    put("transactionDate", t.transactionDate); put("paymentAmount", t.paymentAmount)
                    put("amountGiven", t.amountGiven); put("remainingBalance", t.remainingBalance)
                    put("transactionType", t.transactionType); put("notes", t.notes)
                    put("status", t.status); put("createdAt", t.createdAt); put("updatedAt", t.updatedAt)
                })
            }
        })

        root.put("audits", JSONArray().apply {
            s.audits.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("transactionId", a.transactionId)
                    put("referenceId", a.referenceId); put("groupId", a.groupId)
                    put("memberId", a.memberId); put("action", a.action)
                    put("previousValues", a.previousValues); put("updatedValues", a.updatedValues)
                    put("changedAt", a.changedAt); put("reason", a.reason)
                })
            }
        })

        root.put("locks", JSONArray().apply {
            s.locks.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("groupId", l.groupId); put("monthNumber", l.monthNumber)
                    put("monthKey", l.monthKey); put("isLocked", l.isLocked); put("updatedAt", l.updatedAt)
                })
            }
        })

        root.put("lockHistories", JSONArray().apply {
            s.lockHistories.forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id); put("groupId", h.groupId); put("groupName", h.groupName)
                    put("monthNumber", h.monthNumber); put("monthKey", h.monthKey)
                    put("action", h.action); put("notes", h.notes); put("timestamp", h.timestamp)
                })
            }
        })

        root.put("settings", JSONArray().apply {
            s.settings.forEach { st ->
                put(JSONObject().apply {
                    put("key", st.key); put("value", st.value); put("updatedAt", st.updatedAt)
                })
            }
        })

        return root.toString(2)
    }

    private fun deserializeSnapshot(jsonText: String): DatabaseSnapshot {
        val root = JSONObject(jsonText)
        require(root.optString("app") == "DEGO_CHIT") {
            "Invalid backup file: not a DEGO CHIT backup."
        }
        val groups = root.optJSONArray("groups").toList { o ->
            ChitGroupEntity(
                id = o.getString("id"), name = o.getString("name"),
                totalAmount = o.getDouble("totalAmount"), memberCount = o.getInt("memberCount"),
                durationMonths = o.getInt("durationMonths"), startDate = o.getString("startDate"),
                endDate = o.getString("endDate"), status = o.getString("status"),
                notes = o.optString("notes", ""), createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val members = root.optJSONArray("members").toList { o ->
            MemberEntity(
                id = o.getString("id"), groupId = o.getString("groupId"), name = o.getString("name"),
                mobile = o.getString("mobile"), address = o.optString("address", ""),
                joiningDate = o.getString("joiningDate"), isActive = o.optBoolean("isActive", true),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val payments = root.optJSONArray("payments").toList { o ->
            PaymentEntity(
                id = o.getString("id"), groupId = o.getString("groupId"), memberId = o.getString("memberId"),
                monthNumber = o.getInt("monthNumber"), monthKey = o.getString("monthKey"),
                paymentDate = o.getString("paymentDate"), amount = o.getDouble("amount"),
                notes = o.optString("notes", ""), isDeleted = o.optBoolean("isDeleted", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val distributions = root.optJSONArray("distributions").toList { o ->
            AmountGivenEntity(
                id = o.getString("id"), groupId = o.getString("groupId"), memberId = o.getString("memberId"),
                monthNumber = o.getInt("monthNumber"), monthKey = o.getString("monthKey"),
                givenDate = o.getString("givenDate"), givenAmount = o.getDouble("givenAmount"),
                remainingAmount = o.getDouble("remainingAmount"), notes = o.optString("notes", ""),
                isDeleted = o.optBoolean("isDeleted", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val transactions = root.optJSONArray("transactions").toList { o ->
            TransactionEntity(
                id = o.getString("id"), referenceId = o.getString("referenceId"),
                groupId = o.getString("groupId"), groupName = o.getString("groupName"),
                memberId = o.getString("memberId"), memberName = o.getString("memberName"),
                monthNumber = o.getInt("monthNumber"), monthKey = o.getString("monthKey"),
                transactionDate = o.getString("transactionDate"),
                paymentAmount = o.getDouble("paymentAmount"), amountGiven = o.getDouble("amountGiven"),
                remainingBalance = o.getDouble("remainingBalance"),
                transactionType = o.getString("transactionType"), notes = o.optString("notes", ""),
                status = o.optString("status", "ACTIVE"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val audits = root.optJSONArray("audits").toList { o ->
            TransactionAuditEntity(
                id = o.optLong("id", 0), transactionId = o.getString("transactionId"),
                referenceId = o.getString("referenceId"), groupId = o.getString("groupId"),
                memberId = o.getString("memberId"), action = o.getString("action"),
                previousValues = o.optString("previousValues", "{}"),
                updatedValues = o.optString("updatedValues", "{}"),
                changedAt = o.optLong("changedAt", System.currentTimeMillis()),
                reason = o.optString("reason", "")
            )
        }
        val locks = root.optJSONArray("locks").toList { o ->
            MonthlyLockEntity(
                id = o.optLong("id", 0), groupId = o.getString("groupId"),
                monthNumber = o.getInt("monthNumber"), monthKey = o.getString("monthKey"),
                isLocked = o.getBoolean("isLocked"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val lockHistories = root.optJSONArray("lockHistories").toList { o ->
            LockHistoryEntity(
                id = o.optLong("id", 0), groupId = o.getString("groupId"),
                groupName = o.getString("groupName"), monthNumber = o.getInt("monthNumber"),
                monthKey = o.getString("monthKey"), action = o.getString("action"),
                notes = o.optString("notes", ""), timestamp = o.optLong("timestamp", System.currentTimeMillis())
            )
        }
        val settings = root.optJSONArray("settings").toList { o ->
            AppSettingEntity(
                key = o.getString("key"), value = o.getString("value"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        return DatabaseSnapshot(
            groups, members, payments, distributions, transactions, audits, locks, lockHistories, settings
        )
    }

    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return (0 until length()).map { mapper(getJSONObject(it)) }
    }
}
