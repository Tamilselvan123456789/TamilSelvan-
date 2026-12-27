package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChitGroupEntity::class,
        MemberEntity::class,
        PaymentEntity::class,
        AmountGivenEntity::class,
        TransactionEntity::class,
        TransactionAuditEntity::class,
        MonthlyLockEntity::class,
        LockHistoryEntity::class,
        AppSettingEntity::class,
        BackupInfoEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DegoChitDatabase : RoomDatabase() {
    abstract fun chitGroupDao(): ChitGroupDao
    abstract fun memberDao(): MemberDao
    abstract fun paymentDao(): PaymentDao
    abstract fun amountGivenDao(): AmountGivenDao
    abstract fun transactionDao(): TransactionDao
    abstract fun transactionAuditDao(): TransactionAuditDao
    abstract fun monthlyLockDao(): MonthlyLockDao
    abstract fun lockHistoryDao(): LockHistoryDao
    abstract fun appSettingDao(): AppSettingDao
    abstract fun backupInfoDao(): BackupInfoDao

    companion object {
        private const val DB_NAME = "dego_chit.db"

        @Volatile
        private var INSTANCE: DegoChitDatabase? = null

        fun getInstance(context: Context): DegoChitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DegoChitDatabase::class.java,
                    DB_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}
