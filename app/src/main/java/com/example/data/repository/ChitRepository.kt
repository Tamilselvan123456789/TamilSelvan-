package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.db.AmountGivenEntity
import com.example.data.db.AppSettingEntity
import com.example.data.db.BackupInfoEntity
import com.example.data.db.ChitGroupEntity
import com.example.data.db.DegoChitDatabase
import com.example.data.db.LockHistoryEntity
import com.example.data.db.MemberEntity
import com.example.data.db.MonthlyLockEntity
import com.example.data.db.PaymentEntity
import com.example.data.db.TransactionAuditEntity
import com.example.data.db.TransactionEntity
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.GroupStatus
import com.example.data.model.SettingKeys
import com.example.data.model.TransactionType
import com.example.domain.FinancialCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import kotlin.math.max

class ChitRepository(private val db: DegoChitDatabase) {

    val groupsFlow: Flow<List<ChitGroupEntity>> = db.chitGroupDao().observeAll()
    val activeMembersFlow: Flow<List<MemberEntity>> = db.memberDao().observeActive()
    val allMembersFlow: Flow<List<MemberEntity>> = db.memberDao().observeAll()
    val paymentsFlow: Flow<List<PaymentEntity>> = db.paymentDao().observeActive()
    val distributionsFlow: Flow<List<AmountGivenEntity>> = db.amountGivenDao().observeActive()
    val transactionsFlow: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val auditHistoryFlow: Flow<List<TransactionAuditEntity>> = db.transactionAuditDao().observeAll()
    val monthlyLocksFlow: Flow<List<MonthlyLockEntity>> = db.monthlyLockDao().observeAll()
    val lockHistoryFlow: Flow<List<LockHistoryEntity>> = db.lockHistoryDao().observeAll()
    val backupInfoFlow: Flow<List<BackupInfoEntity>> = db.backupInfoDao().observeAll()

    val preferencesFlow: Flow<AppPreferences> = db.appSettingDao().observeAll().map { list ->
        val map = list.associate { it.key to it.value }
        AppPreferences(
            companyName = map[SettingKeys.COMPANY_NAME]?.takeIf { it.isNotBlank() } ?: "DEGO CHIT",
            companyPhone = map[SettingKeys.COMPANY_PHONE].orEmpty(),
            companyAddress = map[SettingKeys.COMPANY_ADDRESS].orEmpty(),
            language = AppLanguage.fromCode(map[SettingKeys.LANGUAGE]),
            themeMode = AppThemeMode.fromCode(map[SettingKeys.THEME_MODE]),
            colorTheme = AppColorTheme.fromCode(map[SettingKeys.THEME_COLOR]),
            smsTemplateEn = map[SettingKeys.SMS_TEMPLATE_EN]?.takeIf { it.isNotBlank() }
                ?: AppPreferences().smsTemplateEn,
            smsTemplateTa = map[SettingKeys.SMS_TEMPLATE_TA]?.takeIf { it.isNotBlank() }
                ?: AppPreferences().smsTemplateTa,
            lastAutoBackupDate = map[SettingKeys.LAST_AUTO_BACKUP_DATE].orEmpty()
        )
    }

    private suspend fun nextSequence(key: String, prefix: String, digits: Int): String {
        val current = db.appSettingDao().getValue(key)?.toIntOrNull() ?: 1
        db.appSettingDao().upsert(AppSettingEntity(key, (current + 1).toString()))
        return "$prefix${current.toString().padStart(digits, '0')}"
    }

    suspend fun getSetting(key: String): String? = db.appSettingDao().getValue(key)

    suspend fun saveSetting(key: String, value: String) {
        db.appSettingDao().upsert(AppSettingEntity(key, value))
    }

    suspend fun saveCompanyInfo(name: String, phone: String, address: String) {
        db.withTransaction {
            db.appSettingDao().upsert(AppSettingEntity(SettingKeys.COMPANY_NAME, name.trim()))
            db.appSettingDao().upsert(AppSettingEntity(SettingKeys.COMPANY_PHONE, phone.trim()))
            db.appSettingDao().upsert(AppSettingEntity(SettingKeys.COMPANY_ADDRESS, address.trim()))
        }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        db.appSettingDao().upsert(AppSettingEntity(SettingKeys.LANGUAGE, language.code))
    }

    suspend fun saveThemeMode(themeMode: AppThemeMode) {
        db.appSettingDao().upsert(AppSettingEntity(SettingKeys.THEME_MODE, themeMode.code))
    }

    suspend fun saveColorTheme(colorTheme: AppColorTheme) {
        db.appSettingDao().upsert(AppSettingEntity(SettingKeys.THEME_COLOR, colorTheme.code))
    }

    suspend fun saveSmsTemplate(language: AppLanguage, template: String) {
        val key = if (language == AppLanguage.TAMIL) SettingKeys.SMS_TEMPLATE_TA else SettingKeys.SMS_TEMPLATE_EN
        db.appSettingDao().upsert(AppSettingEntity(key, template.trim()))
    }

    // --- Chit Groups ---

    suspend fun createGroup(
        name: String,
        totalAmount: Double,
        memberCount: Int,
        durationMonths: Int,
        startDate: String,
        endDate: String,
        notes: String
    ): Result<ChitGroupEntity> = runCatching {
        require(name.isNotBlank()) { "Group name is required" }
        require(totalAmount > 0.0) { "Chit amount must be greater than zero" }
        require(durationMonths > 0) { "Duration must be at least 1 month" }
        require(memberCount > 0) { "Member count must be at least 1" }
        db.withTransaction {
            val id = nextSequence(SettingKeys.NEXT_GROUP_SEQ, "GRP", 3)
            val entity = ChitGroupEntity(
                id = id,
                name = name.trim(),
                totalAmount = totalAmount,
                memberCount = memberCount,
                durationMonths = durationMonths,
                startDate = startDate,
                endDate = endDate,
                status = GroupStatus.ACTIVE.code,
                notes = notes.trim()
            )
            db.chitGroupDao().upsert(entity)
            entity
        }
    }

    suspend fun updateGroup(group: ChitGroupEntity): Result<Unit> = runCatching {
        require(group.name.isNotBlank()) { "Group name is required" }
        require(group.totalAmount > 0.0) { "Chit amount must be greater than zero" }
        db.chitGroupDao().update(group.copy(name = group.name.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun setGroupStatus(groupId: String, status: GroupStatus): Result<Unit> = runCatching {
        val existing = db.chitGroupDao().getById(groupId) ?: error("Group not found")
        db.chitGroupDao().update(existing.copy(status = status.code, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteGroup(groupId: String): Result<Unit> = runCatching {
        db.withTransaction {
            // Preserve financial audit history; only remove group shell & soft-deactivate members
            val members = db.memberDao().getActiveByGroup(groupId)
            val now = System.currentTimeMillis()
            members.forEach { db.memberDao().softDelete(it.id, now) }
            db.chitGroupDao().deleteById(groupId)
        }
    }

    // --- Members ---

    suspend fun addMember(
        groupId: String,
        name: String,
        mobile: String,
        address: String,
        joiningDate: String
    ): Result<MemberEntity> = runCatching {
        require(name.isNotBlank()) { "Member name is required" }
        require(mobile.isNotBlank()) { "Mobile number is required" }
        db.withTransaction {
            val group = db.chitGroupDao().getById(groupId) ?: error("Chit group not found")
            val id = nextSequence(SettingKeys.NEXT_MEMBER_SEQ, "MEM", 3)
            val member = MemberEntity(
                id = id,
                groupId = group.id,
                name = name.trim(),
                mobile = mobile.trim(),
                address = address.trim(),
                joiningDate = joiningDate,
                isActive = true
            )
            db.memberDao().upsert(member)
            member
        }
    }

    suspend fun updateMember(member: MemberEntity): Result<Unit> = runCatching {
        require(member.name.isNotBlank()) { "Member name is required" }
        require(member.mobile.isNotBlank()) { "Mobile number is required" }
        // Do not allow transferring members automatically between groups via edit
        val existing = db.memberDao().getById(member.id) ?: error("Member not found")
        db.memberDao().upsert(
            existing.copy(
                name = member.name.trim(),
                mobile = member.mobile.trim(),
                address = member.address.trim(),
                joiningDate = member.joiningDate,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMember(memberId: String): Result<Unit> = runCatching {
        // Soft-delete preserves all historical payments, distributions, and audit records
        db.memberDao().softDelete(memberId)
    }

    // --- Monthly Account Locks ---

    suspend fun isMonthLocked(groupId: String, monthKey: String): Boolean {
        return db.monthlyLockDao().getLock(groupId, monthKey)?.isLocked == true
    }

    suspend fun toggleMonthLock(
        groupId: String,
        monthNumber: Int,
        monthKey: String,
        lock: Boolean,
        notes: String = ""
    ): Result<Unit> = runCatching {
        db.withTransaction {
            val group = db.chitGroupDao().getById(groupId) ?: error("Group not found")
            val existing = db.monthlyLockDao().getLock(groupId, monthKey)
            val record = if (existing != null) {
                existing.copy(isLocked = lock, updatedAt = System.currentTimeMillis())
            } else {
                MonthlyLockEntity(
                    groupId = groupId,
                    monthNumber = monthNumber,
                    monthKey = monthKey,
                    isLocked = lock,
                    updatedAt = System.currentTimeMillis()
                )
            }
            db.monthlyLockDao().upsert(record)
            db.lockHistoryDao().insert(
                LockHistoryEntity(
                    groupId = groupId,
                    groupName = group.name,
                    monthNumber = monthNumber,
                    monthKey = monthKey,
                    action = if (lock) "LOCKED" else "UNLOCKED",
                    notes = notes.trim()
                )
            )
        }
    }

    // --- Payments ---

    suspend fun addPayment(
        groupId: String,
        memberId: String,
        monthNumber: Int,
        monthKey: String,
        paymentDate: String,
        amount: Double,
        notes: String
    ): Result<PaymentEntity> = runCatching {
        require(amount > 0.0) { "Payment amount must be greater than zero" }
        db.withTransaction {
            if (isMonthLocked(groupId, monthKey)) {
                error("LOCKED:This month ($monthKey) is locked. Unlock it in Monthly Account Lock to add entries.")
            }
            val group = db.chitGroupDao().getById(groupId) ?: error("Chit group not found")
            val member = db.memberDao().getById(memberId) ?: error("Member not found")
            require(member.groupId == groupId) { "Member does not belong to selected chit group" }

            val paymentId = nextSequence(SettingKeys.NEXT_PAYMENT_SEQ, "PAY", 4)
            val payment = PaymentEntity(
                id = paymentId,
                groupId = groupId,
                memberId = memberId,
                monthNumber = monthNumber,
                monthKey = monthKey,
                paymentDate = paymentDate,
                amount = amount,
                notes = notes.trim()
            )
            db.paymentDao().upsert(payment)

            val memberPaidTotal = db.paymentDao().getActiveByMember(memberId).sumOf { it.amount }
            val remainingBalance = max(0.0, group.totalAmount - memberPaidTotal)

            val txnId = nextSequence(SettingKeys.NEXT_TXN_SEQ, "TXN", 4)
            val txn = TransactionEntity(
                id = txnId,
                referenceId = paymentId,
                groupId = groupId,
                groupName = group.name,
                memberId = memberId,
                memberName = member.name,
                monthNumber = monthNumber,
                monthKey = monthKey,
                transactionDate = paymentDate,
                paymentAmount = amount,
                amountGiven = 0.0,
                remainingBalance = remainingBalance,
                transactionType = TransactionType.PAYMENT.code,
                notes = notes.trim(),
                status = "ACTIVE"
            )
            db.transactionDao().upsert(txn)
            db.transactionAuditDao().insert(
                TransactionAuditEntity(
                    transactionId = txnId,
                    referenceId = paymentId,
                    groupId = groupId,
                    memberId = memberId,
                    action = "CREATE",
                    previousValues = "{}",
                    updatedValues = paymentSnapshot(payment, remainingBalance),
                    reason = "Payment recorded"
                )
            )
            payment
        }
    }

    suspend fun updatePayment(
        paymentId: String,
        monthNumber: Int,
        monthKey: String,
        paymentDate: String,
        amount: Double,
        notes: String,
        reason: String = "Payment edited"
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "Payment amount must be greater than zero" }
        db.withTransaction {
            val old = db.paymentDao().getById(paymentId) ?: error("Payment record not found")
            if (isMonthLocked(old.groupId, old.monthKey) || isMonthLocked(old.groupId, monthKey)) {
                error("LOCKED:Cannot edit payment in a locked month. Unlock the month first.")
            }
            val group = db.chitGroupDao().getById(old.groupId) ?: error("Chit group not found")
            val oldTxn = db.transactionDao().getByReferenceId(paymentId)
            val prevJson = paymentSnapshot(old, oldTxn?.remainingBalance ?: 0.0)

            val updated = old.copy(
                monthNumber = monthNumber,
                monthKey = monthKey,
                paymentDate = paymentDate,
                amount = amount,
                notes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
            db.paymentDao().upsert(updated)

            val memberPaidTotal = db.paymentDao().getActiveByMember(old.memberId).sumOf { it.amount }
            val remainingBalance = max(0.0, group.totalAmount - memberPaidTotal)

            val txnId = oldTxn?.id ?: nextSequence(SettingKeys.NEXT_TXN_SEQ, "TXN", 4)
            val member = db.memberDao().getById(old.memberId)
            db.transactionDao().upsert(
                TransactionEntity(
                    id = txnId,
                    referenceId = paymentId,
                    groupId = old.groupId,
                    groupName = group.name,
                    memberId = old.memberId,
                    memberName = member?.name ?: oldTxn?.memberName ?: "-",
                    monthNumber = monthNumber,
                    monthKey = monthKey,
                    transactionDate = paymentDate,
                    paymentAmount = amount,
                    amountGiven = 0.0,
                    remainingBalance = remainingBalance,
                    transactionType = TransactionType.PAYMENT.code,
                    notes = notes.trim(),
                    status = "EDITED",
                    createdAt = oldTxn?.createdAt ?: System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            db.transactionAuditDao().insert(
                TransactionAuditEntity(
                    transactionId = txnId,
                    referenceId = paymentId,
                    groupId = old.groupId,
                    memberId = old.memberId,
                    action = "EDIT",
                    previousValues = prevJson,
                    updatedValues = paymentSnapshot(updated, remainingBalance),
                    reason = reason
                )
            )
        }
    }

    suspend fun deletePayment(paymentId: String, reason: String = "Payment deleted"): Result<Unit> = runCatching {
        db.withTransaction {
            val old = db.paymentDao().getById(paymentId) ?: error("Payment record not found")
            if (isMonthLocked(old.groupId, old.monthKey)) {
                error("LOCKED:Cannot delete payment in a locked month. Unlock the month first.")
            }
            val oldTxn = db.transactionDao().getByReferenceId(paymentId)
            val prevJson = paymentSnapshot(old, oldTxn?.remainingBalance ?: 0.0)

            // Mark deleted instead of erasing history
            db.paymentDao().upsert(old.copy(isDeleted = true, updatedAt = System.currentTimeMillis()))
            if (oldTxn != null) {
                db.transactionDao().upsert(
                    oldTxn.copy(status = "DELETED", updatedAt = System.currentTimeMillis())
                )
                db.transactionAuditDao().insert(
                    TransactionAuditEntity(
                        transactionId = oldTxn.id,
                        referenceId = paymentId,
                        groupId = old.groupId,
                        memberId = old.memberId,
                        action = "DELETE",
                        previousValues = prevJson,
                        updatedValues = JSONObject().put("status", "DELETED").toString(),
                        reason = reason
                    )
                )
            }
        }
    }

    // --- Amount Given / Distributions ---

    suspend fun addAmountGiven(
        groupId: String,
        memberId: String,
        monthNumber: Int,
        monthKey: String,
        givenDate: String,
        givenAmount: Double,
        notes: String
    ): Result<AmountGivenEntity> = runCatching {
        require(givenAmount > 0.0) { "Given amount must be greater than zero" }
        db.withTransaction {
            if (isMonthLocked(groupId, monthKey)) {
                error("LOCKED:This month ($monthKey) is locked. Unlock it in Monthly Account Lock first.")
            }
            val duplicate = db.amountGivenDao().findActiveDuplicate(memberId, monthKey)
            if (duplicate != null) {
                error("DUPLICATE:Amount given already exists for this member in month $monthKey.")
            }
            val group = db.chitGroupDao().getById(groupId) ?: error("Chit group not found")
            val member = db.memberDao().getById(memberId) ?: error("Member not found")
            require(member.groupId == groupId) { "Member does not belong to selected chit group" }

            val existingInGroup = db.amountGivenDao().getActiveByGroup(groupId)
            val remainingPool = FinancialCalculator.calculateRemainingPoolForDistribution(
                groupTotalAmount = group.totalAmount,
                existingDistributionsInGroup = existingInGroup,
                newGivenAmount = givenAmount
            )

            val id = nextSequence(SettingKeys.NEXT_GIVEN_SEQ, "GVN", 4)
            val record = AmountGivenEntity(
                id = id,
                groupId = groupId,
                memberId = memberId,
                monthNumber = monthNumber,
                monthKey = monthKey,
                givenDate = givenDate,
                givenAmount = givenAmount,
                remainingAmount = remainingPool,
                notes = notes.trim()
            )
            db.amountGivenDao().upsert(record)

            val txnId = nextSequence(SettingKeys.NEXT_TXN_SEQ, "TXN", 4)
            val txn = TransactionEntity(
                id = txnId,
                referenceId = id,
                groupId = groupId,
                groupName = group.name,
                memberId = memberId,
                memberName = member.name,
                monthNumber = monthNumber,
                monthKey = monthKey,
                transactionDate = givenDate,
                paymentAmount = 0.0,
                amountGiven = givenAmount,
                remainingBalance = remainingPool,
                transactionType = TransactionType.AMOUNT_GIVEN.code,
                notes = notes.trim(),
                status = "ACTIVE"
            )
            db.transactionDao().upsert(txn)
            db.transactionAuditDao().insert(
                TransactionAuditEntity(
                    transactionId = txnId,
                    referenceId = id,
                    groupId = groupId,
                    memberId = memberId,
                    action = "CREATE",
                    previousValues = "{}",
                    updatedValues = distributionSnapshot(record),
                    reason = "Amount given recorded"
                )
            )
            record
        }
    }

    suspend fun updateAmountGiven(
        recordId: String,
        monthNumber: Int,
        monthKey: String,
        givenDate: String,
        givenAmount: Double,
        notes: String,
        reason: String = "Amount given edited"
    ): Result<Unit> = runCatching {
        require(givenAmount > 0.0) { "Given amount must be greater than zero" }
        db.withTransaction {
            val old = db.amountGivenDao().getById(recordId) ?: error("Distribution record not found")
            if (isMonthLocked(old.groupId, old.monthKey) || isMonthLocked(old.groupId, monthKey)) {
                error("LOCKED:Cannot edit record in a locked month. Unlock the month first.")
            }
            if (monthKey != old.monthKey) {
                val dup = db.amountGivenDao().findActiveDuplicate(old.memberId, monthKey)
                if (dup != null && dup.id != recordId) {
                    error("DUPLICATE:Amount given already exists for this member in month $monthKey.")
                }
            }
            val group = db.chitGroupDao().getById(old.groupId) ?: error("Chit group not found")
            val existingInGroup = db.amountGivenDao().getActiveByGroup(old.groupId)
            val remainingPool = FinancialCalculator.calculateRemainingPoolForDistribution(
                groupTotalAmount = group.totalAmount,
                existingDistributionsInGroup = existingInGroup,
                newGivenAmount = givenAmount,
                excludingId = recordId
            )

            val prevJson = distributionSnapshot(old)
            val updated = old.copy(
                monthNumber = monthNumber,
                monthKey = monthKey,
                givenDate = givenDate,
                givenAmount = givenAmount,
                remainingAmount = remainingPool,
                notes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
            db.amountGivenDao().upsert(updated)

            val oldTxn = db.transactionDao().getByReferenceId(recordId)
            val txnId = oldTxn?.id ?: nextSequence(SettingKeys.NEXT_TXN_SEQ, "TXN", 4)
            val member = db.memberDao().getById(old.memberId)
            db.transactionDao().upsert(
                TransactionEntity(
                    id = txnId,
                    referenceId = recordId,
                    groupId = old.groupId,
                    groupName = group.name,
                    memberId = old.memberId,
                    memberName = member?.name ?: oldTxn?.memberName ?: "-",
                    monthNumber = monthNumber,
                    monthKey = monthKey,
                    transactionDate = givenDate,
                    paymentAmount = 0.0,
                    amountGiven = givenAmount,
                    remainingBalance = remainingPool,
                    transactionType = TransactionType.AMOUNT_GIVEN.code,
                    notes = notes.trim(),
                    status = "EDITED",
                    createdAt = oldTxn?.createdAt ?: System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            db.transactionAuditDao().insert(
                TransactionAuditEntity(
                    transactionId = txnId,
                    referenceId = recordId,
                    groupId = old.groupId,
                    memberId = old.memberId,
                    action = "EDIT",
                    previousValues = prevJson,
                    updatedValues = distributionSnapshot(updated),
                    reason = reason
                )
            )
        }
    }

    suspend fun deleteAmountGiven(recordId: String, reason: String = "Amount given deleted"): Result<Unit> = runCatching {
        db.withTransaction {
            val old = db.amountGivenDao().getById(recordId) ?: error("Distribution record not found")
            if (isMonthLocked(old.groupId, old.monthKey)) {
                error("LOCKED:Cannot delete record in a locked month. Unlock the month first.")
            }
            val prevJson = distributionSnapshot(old)
            db.amountGivenDao().upsert(old.copy(isDeleted = true, updatedAt = System.currentTimeMillis()))
            val oldTxn = db.transactionDao().getByReferenceId(recordId)
            if (oldTxn != null) {
                db.transactionDao().upsert(oldTxn.copy(status = "DELETED", updatedAt = System.currentTimeMillis()))
                db.transactionAuditDao().insert(
                    TransactionAuditEntity(
                        transactionId = oldTxn.id,
                        referenceId = recordId,
                        groupId = old.groupId,
                        memberId = old.memberId,
                        action = "DELETE",
                        previousValues = prevJson,
                        updatedValues = JSONObject().put("status", "DELETED").toString(),
                        reason = reason
                    )
                )
            }
        }
    }

    // --- Backup Helpers ---

    suspend fun snapshotAllData(): DatabaseSnapshot {
        return DatabaseSnapshot(
            groups = db.chitGroupDao().getAll(),
            members = db.memberDao().getAll(),
            payments = db.paymentDao().getAll(),
            distributions = db.amountGivenDao().getAll(),
            transactions = db.transactionDao().getAll(),
            audits = db.transactionAuditDao().getAll(),
            locks = db.monthlyLockDao().getAll(),
            lockHistories = db.lockHistoryDao().getAll(),
            settings = db.appSettingDao().getAll()
        )
    }

    suspend fun restoreSnapshotAtomically(snapshot: DatabaseSnapshot) {
        db.withTransaction {
            db.chitGroupDao().deleteAll()
            db.memberDao().deleteAll()
            db.paymentDao().deleteAll()
            db.amountGivenDao().deleteAll()
            db.transactionDao().deleteAll()
            db.transactionAuditDao().deleteAll()
            db.monthlyLockDao().deleteAll()
            db.lockHistoryDao().deleteAll()
            db.appSettingDao().deleteAll()

            db.chitGroupDao().insertAll(snapshot.groups)
            db.memberDao().insertAll(snapshot.members)
            db.paymentDao().insertAll(snapshot.payments)
            db.amountGivenDao().insertAll(snapshot.distributions)
            db.transactionDao().insertAll(snapshot.transactions)
            db.transactionAuditDao().insertAll(snapshot.audits)
            db.monthlyLockDao().insertAll(snapshot.locks)
            db.lockHistoryDao().insertAll(snapshot.lockHistories)
            db.appSettingDao().insertAll(snapshot.settings)
        }
    }

    suspend fun recordBackupInfo(info: BackupInfoEntity) {
        db.backupInfoDao().insert(info)
    }

    suspend fun deleteBackupInfo(id: Long) {
        db.backupInfoDao().deleteById(id)
    }

    private fun paymentSnapshot(p: PaymentEntity, balance: Double): String = JSONObject()
        .put("id", p.id)
        .put("month", "M${p.monthNumber} (${p.monthKey})")
        .put("date", p.paymentDate)
        .put("amount", p.amount)
        .put("balance", balance)
        .put("notes", p.notes)
        .toString()

    private fun distributionSnapshot(d: AmountGivenEntity): String = JSONObject()
        .put("id", d.id)
        .put("month", "M${d.monthNumber} (${d.monthKey})")
        .put("date", d.givenDate)
        .put("givenAmount", d.givenAmount)
        .put("remainingAmount", d.remainingAmount)
        .put("notes", d.notes)
        .toString()
}

data class DatabaseSnapshot(
    val groups: List<ChitGroupEntity>,
    val members: List<MemberEntity>,
    val payments: List<PaymentEntity>,
    val distributions: List<AmountGivenEntity>,
    val transactions: List<TransactionEntity>,
    val audits: List<TransactionAuditEntity>,
    val locks: List<MonthlyLockEntity>,
    val lockHistories: List<LockHistoryEntity>,
    val settings: List<AppSettingEntity>
)
