package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Core Room database for Daily Hisab.
 * Stores all financial ledger tables, foundational configuration entities,
 * and audit/sync metadata locally with foreign-key enforcement.
 */
@Database(
    entities = [
        UserProfileEntity::class,
        AppSettingsEntity::class,
        CurrencyEntity::class,
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        LedgerEntryEntity::class,
        TransactionAttachmentEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class,
        CustodyPersonEntity::class,
        CustodyTransactionEntity::class,
        SavingsGoalEntity::class,
        GoalAllocationEntity::class,
        BudgetEntity::class,
        BudgetPeriodEntity::class,
        RecurringRuleEntity::class,
        ReminderEntity::class,
        AuditLogEntity::class,
        SyncQueueEntity::class,
        BackupRecordEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(HisabTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun accountDao(): AccountDao
    abstract fun coreConfigDao(): CoreConfigDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun loanDao(): LoanDao
    abstract fun custodyDao(): CustodyDao
    abstract fun savingsBudgetDao(): SavingsBudgetDao
    abstract fun governanceDao(): GovernanceDao

    companion object {
        private const val DATABASE_NAME = "daily_hisab_ledger.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        const val SYS_INCOME_ACCOUNT = "sys_income_account"
        const val SYS_EXPENSE_ACCOUNT = "sys_expense_account"
        const val SYS_EQUITY_RECONCILIATION = "sys_equity_reconciliation"
        const val SYS_LOAN_LIABILITY = "sys_loan_liability"
        const val SYS_LOAN_RECEIVABLE = "sys_loan_receivable"
        const val SYS_CUSTODY_LIABILITY = "sys_custody_liability"
        const val SYS_CUSTODY_PERSONAL_USE = "sys_custody_personal_use"

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            db.execSQL("PRAGMA foreign_keys=ON;")
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

typealias DailyHisabDatabase = AppDatabase
