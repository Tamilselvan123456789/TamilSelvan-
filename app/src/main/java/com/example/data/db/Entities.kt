package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chit_groups")
data class ChitGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val totalAmount: Double,
    val memberCount: Int,
    val durationMonths: Int,
    val startDate: String, // YYYY-MM-DD
    val endDate: String,   // YYYY-MM-DD
    val status: String,    // ACTIVE | COMPLETED
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "members",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["mobile"]),
        Index(value = ["name"])
    ]
)
data class MemberEntity(
    @PrimaryKey val id: String, // MEM001, MEM002, ...
    val groupId: String,
    val name: String,
    val mobile: String,
    val address: String,
    val joiningDate: String, // YYYY-MM-DD
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payments",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["memberId"]),
        Index(value = ["monthKey"]),
        Index(value = ["paymentDate"])
    ]
)
data class PaymentEntity(
    @PrimaryKey val id: String, // PAY0001, ...
    val groupId: String,
    val memberId: String,
    val monthNumber: Int,
    val monthKey: String,     // YYYY-MM
    val paymentDate: String,  // YYYY-MM-DD
    val amount: Double,
    val notes: String = "",
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "amount_given",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["memberId"]),
        Index(value = ["monthKey"]),
        Index(value = ["givenDate"])
    ]
)
data class AmountGivenEntity(
    @PrimaryKey val id: String, // GVN0001, ...
    val groupId: String,
    val memberId: String,
    val monthNumber: Int,
    val monthKey: String,    // YYYY-MM
    val givenDate: String,   // YYYY-MM-DD
    val givenAmount: Double,
    val remainingAmount: Double,
    val notes: String = "",
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["memberId"]),
        Index(value = ["monthKey"]),
        Index(value = ["transactionDate"]),
        Index(value = ["referenceId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,       // TXN0001, ...
    val referenceId: String,          // PAYxxxx or GVNxxxx
    val groupId: String,
    val groupName: String,
    val memberId: String,
    val memberName: String,
    val monthNumber: Int,
    val monthKey: String,
    val transactionDate: String,      // YYYY-MM-DD
    val paymentAmount: Double,
    val amountGiven: Double,
    val remainingBalance: Double,
    val transactionType: String,      // PAYMENT | AMOUNT_GIVEN
    val notes: String = "",
    val status: String = "ACTIVE",    // ACTIVE | EDITED | DELETED
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transaction_audit_history",
    indices = [
        Index(value = ["transactionId"]),
        Index(value = ["referenceId"]),
        Index(value = ["groupId"]),
        Index(value = ["memberId"])
    ]
)
data class TransactionAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: String,
    val referenceId: String,
    val groupId: String,
    val memberId: String,
    val action: String,          // CREATE | EDIT | DELETE
    val previousValues: String,  // JSON snapshot
    val updatedValues: String,   // JSON snapshot
    val changedAt: Long = System.currentTimeMillis(),
    val reason: String = ""
)

@Entity(
    tableName = "monthly_account_locks",
    indices = [
        Index(value = ["groupId", "monthKey"], unique = true)
    ]
)
data class MonthlyLockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: String,
    val monthNumber: Int,
    val monthKey: String, // YYYY-MM
    val isLocked: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lock_audit_history",
    indices = [Index(value = ["groupId", "monthKey"])]
)
data class LockHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: String,
    val groupName: String,
    val monthNumber: Int,
    val monthKey: String,
    val action: String, // LOCKED | UNLOCKED
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "backup_info")
data class BackupInfoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val filePath: String,
    val backupType: String, // AUTO | MANUAL | IMPORTED
    val sizeBytes: Long,
    val groupCount: Int,
    val memberCount: Int,
    val paymentCount: Int,
    val distributionCount: Int,
    val createdAt: Long = System.currentTimeMillis()
)
