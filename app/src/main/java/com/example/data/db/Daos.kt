package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChitGroupDao {
    @Query("SELECT * FROM chit_groups ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ChitGroupEntity>>

    @Query("SELECT * FROM chit_groups ORDER BY createdAt DESC")
    suspend fun getAll(): List<ChitGroupEntity>

    @Query("SELECT * FROM chit_groups WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ChitGroupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: ChitGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(groups: List<ChitGroupEntity>)

    @Update
    suspend fun update(group: ChitGroupEntity)

    @Query("DELETE FROM chit_groups WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM chit_groups")
    suspend fun deleteAll()
}

@Dao
interface MemberDao {
    @Query("SELECT * FROM members WHERE isActive = 1 ORDER BY createdAt DESC")
    fun observeActive(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members ORDER BY createdAt DESC")
    suspend fun getAll(): List<MemberEntity>

    @Query("SELECT * FROM members WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MemberEntity?

    @Query("SELECT * FROM members WHERE groupId = :groupId AND isActive = 1 ORDER BY name ASC")
    suspend fun getActiveByGroup(groupId: String): List<MemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(member: MemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<MemberEntity>)

    @Query("UPDATE members SET isActive = 0, updatedAt = :timestamp WHERE id = :id")
    suspend fun softDelete(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM members WHERE groupId = :groupId")
    suspend fun deleteByGroupId(groupId: String)

    @Query("DELETE FROM members")
    suspend fun deleteAll()
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE isDeleted = 0 ORDER BY paymentDate DESC, createdAt DESC")
    fun observeActive(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, createdAt DESC")
    suspend fun getAll(): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PaymentEntity?

    @Query("SELECT * FROM payments WHERE groupId = :groupId AND isDeleted = 0")
    suspend fun getActiveByGroup(groupId: String): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE memberId = :memberId AND isDeleted = 0")
    suspend fun getActiveByMember(memberId: String): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(payment: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<PaymentEntity>)

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}

@Dao
interface AmountGivenDao {
    @Query("SELECT * FROM amount_given WHERE isDeleted = 0 ORDER BY givenDate DESC, createdAt DESC")
    fun observeActive(): Flow<List<AmountGivenEntity>>

    @Query("SELECT * FROM amount_given ORDER BY givenDate DESC, createdAt DESC")
    suspend fun getAll(): List<AmountGivenEntity>

    @Query("SELECT * FROM amount_given WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AmountGivenEntity?

    @Query("SELECT * FROM amount_given WHERE memberId = :memberId AND monthKey = :monthKey AND isDeleted = 0 LIMIT 1")
    suspend fun findActiveDuplicate(memberId: String, monthKey: String): AmountGivenEntity?

    @Query("SELECT * FROM amount_given WHERE groupId = :groupId AND isDeleted = 0")
    suspend fun getActiveByGroup(groupId: String): List<AmountGivenEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: AmountGivenEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<AmountGivenEntity>)

    @Query("DELETE FROM amount_given")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY transactionDate DESC, createdAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY transactionDate DESC, createdAt DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE referenceId = :referenceId LIMIT 1")
    suspend fun getByReferenceId(referenceId: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface TransactionAuditDao {
    @Query("SELECT * FROM transaction_audit_history ORDER BY changedAt DESC")
    fun observeAll(): Flow<List<TransactionAuditEntity>>

    @Query("SELECT * FROM transaction_audit_history WHERE transactionId = :transactionId ORDER BY changedAt DESC")
    fun observeForTransaction(transactionId: String): Flow<List<TransactionAuditEntity>>

    @Query("SELECT * FROM transaction_audit_history ORDER BY changedAt DESC")
    suspend fun getAll(): List<TransactionAuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(audit: TransactionAuditEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(audits: List<TransactionAuditEntity>)

    @Query("DELETE FROM transaction_audit_history")
    suspend fun deleteAll()
}

@Dao
interface MonthlyLockDao {
    @Query("SELECT * FROM monthly_account_locks ORDER BY monthKey DESC")
    fun observeAll(): Flow<List<MonthlyLockEntity>>

    @Query("SELECT * FROM monthly_account_locks ORDER BY monthKey DESC")
    suspend fun getAll(): List<MonthlyLockEntity>

    @Query("SELECT * FROM monthly_account_locks WHERE groupId = :groupId AND monthKey = :monthKey LIMIT 1")
    suspend fun getLock(groupId: String, monthKey: String): MonthlyLockEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(lock: MonthlyLockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(locks: List<MonthlyLockEntity>)

    @Query("DELETE FROM monthly_account_locks")
    suspend fun deleteAll()
}

@Dao
interface LockHistoryDao {
    @Query("SELECT * FROM lock_audit_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<LockHistoryEntity>>

    @Query("SELECT * FROM lock_audit_history ORDER BY timestamp DESC")
    suspend fun getAll(): List<LockHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: LockHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<LockHistoryEntity>)

    @Query("DELETE FROM lock_audit_history")
    suspend fun deleteAll()
}

@Dao
interface AppSettingDao {
    @Query("SELECT * FROM app_settings")
    fun observeAll(): Flow<List<AppSettingEntity>>

    @Query("SELECT * FROM app_settings")
    suspend fun getAll(): List<AppSettingEntity>

    @Query("SELECT value FROM app_settings WHERE key = :key LIMIT 1")
    suspend fun getValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(setting: AppSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(settings: List<AppSettingEntity>)

    @Query("DELETE FROM app_settings")
    suspend fun deleteAll()
}

@Dao
interface BackupInfoDao {
    @Query("SELECT * FROM backup_info ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BackupInfoEntity>>

    @Query("SELECT * FROM backup_info ORDER BY createdAt DESC")
    suspend fun getAll(): List<BackupInfoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(info: BackupInfoEntity): Long

    @Query("DELETE FROM backup_info WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM backup_info")
    suspend fun deleteAll()
}
