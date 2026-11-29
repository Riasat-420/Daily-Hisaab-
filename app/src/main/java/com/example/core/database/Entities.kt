package com.example.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date
import java.util.UUID

// =========================================================================
// A. User & Configuration Tables (Foundational Entities)
// =========================================================================

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: UUID = UUID.randomUUID(),
    val name: String,
    val email: String? = null,
    val language: String = "en",
    val isGuestMode: Boolean = true,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val syncStatus: String = "LOCAL_ONLY"
)

typealias UserEntity = UserProfileEntity

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: String = "default",
    val currencyCode: String = "PKR",
    val themeMode: String = "SYSTEM",
    val pinEnabled: Boolean = false,
    val languageCode: String = "en",
    val autoCloudBackupEnabled: Boolean = false,
    val lastBackupAt: Date? = null,
    val updatedAt: Date = Date()
)

@Entity(tableName = "currencies")
data class CurrencyEntity(
    @PrimaryKey val code: String,
    val name: String,
    val symbol: String,
    val decimalPlaces: Int = 2
)

@Entity(
    tableName = "accounts",
    indices = [
        Index("currencyCode"),
        Index("accountType"),
        Index("isSystemAccount"),
        Index("isArchived")
    ]
)
data class AccountEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    /** Internal accounting class: ASSET, LIABILITY, INCOME, EXPENSE, EQUITY */
    val accountType: String,
    /** User-facing subtype: CASH, BANK, MOBILE_WALLET, SAVINGS, SYSTEM */
    val subtype: String = "CASH",
    val currencyCode: String = "PKR",
    val openingBalanceMinor: Long = 0L,
    val isSystemAccount: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val version: Int = 1,
    val syncStatus: String = "PENDING"
)

// =========================================================================
// B. Financial Ledger Tables
// =========================================================================

@Entity(
    tableName = "categories",
    indices = [Index("type"), Index("parentId")]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** INCOME, EXPENSE, ADJUSTMENT */
    val type: String,
    val parentId: String? = null,
    val iconKey: String = "category",
    val isSystem: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "transactions",
    indices = [
        Index("transactionDate"),
        Index("type"),
        Index("categoryId"),
        Index("status")
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    /**
     * INCOME, EXPENSE, TRANSFER, LOAN_BORROW, LOAN_LEND,
     * LOAN_REPAYMENT, CUSTODY, BALANCE_ADJUSTMENT, REVERSAL
     */
    val type: String,
    val categoryId: String? = null,
    val description: String? = null,
    val transactionDate: Long,
    val currencyCode: String = "PKR",
    /** POSTED, REVERSED */
    val status: String = "POSTED",
    val reversedTransactionId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val version: Int = 1,
    val syncStatus: String = "PENDING"
)

@Entity(
    tableName = "ledger_entries",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("transactionId"),
        Index("accountId")
    ]
)
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val accountId: String,
    val debitMinor: Long,
    val creditMinor: Long
)

@Entity(
    tableName = "transaction_attachments",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("transactionId")]
)
data class TransactionAttachmentEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val filePath: String,
    val mimeType: String = "image/jpeg",
    val createdAt: Long
)

// =========================================================================
// C. Loan & Custody (Amanat) Tables
// =========================================================================

@Entity(
    tableName = "loans",
    indices = [Index("direction"), Index("status"), Index("dueDate")]
)
data class LoanEntity(
    @PrimaryKey val id: String,
    val personName: String,
    /** BORROWED (I owe) or LENT (Owed to me) */
    val direction: String,
    val currencyCode: String = "PKR",
    val principalMinor: Long,
    val interestRateBasisPoints: Int? = null,
    val dueDate: Long? = null,
    val notes: String? = null,
    /** ACTIVE, SETTLED */
    val status: String = "ACTIVE",
    val accountId: String,
    val initialTransactionId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String = "PENDING"
)

@Entity(
    tableName = "loan_payments",
    foreignKeys = [
        ForeignKey(
            entity = LoanEntity::class,
            parentColumns = ["id"],
            childColumns = ["loanId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("loanId"), Index("transactionId")]
)
data class LoanPaymentEntity(
    @PrimaryKey val id: String,
    val loanId: String,
    val principalAmountMinor: Long,
    val interestAmountMinor: Long = 0L,
    val feeAmountMinor: Long = 0L,
    val accountId: String,
    val transactionId: String,
    val paymentDate: Long,
    val notes: String? = null,
    val createdAt: Long
)

@Entity(tableName = "custody_people")
data class CustodyPersonEntity(
    @PrimaryKey val id: String,
    val name: String,
    val contactReference: String? = null,
    val currencyCode: String = "PKR",
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String = "PENDING"
)

@Entity(
    tableName = "custody_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustodyPersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("personId"), Index("accountId"), Index("transactionId")]
)
data class CustodyTransactionEntity(
    @PrimaryKey val id: String,
    val personId: String,
    /**
     * RECEIVED, RETURNED, SPENT_FOR_OWNER,
     * TEMPORARY_PERSONAL_USE, REPLENISHED, ADJUSTMENT
     */
    val type: String,
    val amountMinor: Long,
    val accountId: String,
    val transactionId: String,
    val date: Long,
    val notes: String? = null,
    val createdAt: Long
)

// =========================================================================
// D. Savings & Budget Tables
// =========================================================================

@Entity(
    tableName = "savings_goals",
    indices = [Index("status"), Index("currencyCode")]
)
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetMinor: Long,
    val currencyCode: String = "PKR",
    val targetDate: Long? = null,
    val priority: String = "MEDIUM",
    val status: String = "ACTIVE",
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String = "PENDING"
)

@Entity(
    tableName = "goal_allocations",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId"), Index("accountId")]
)
data class GoalAllocationEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val accountId: String,
    /** Always positive; direction determined by allocationType */
    val amountMinor: Long,
    /** ALLOCATE or RELEASE */
    val allocationType: String,
    val note: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "budgets",
    indices = [Index("categoryId"), Index("currencyCode")]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val amountMinor: Long,
    val currencyCode: String = "PKR",
    /** MONTHLY or WEEKLY */
    val period: String = "MONTHLY",
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String = "PENDING"
)

@Entity(
    tableName = "budget_periods",
    foreignKeys = [
        ForeignKey(
            entity = BudgetEntity::class,
            parentColumns = ["id"],
            childColumns = ["budgetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("budgetId")]
)
data class BudgetPeriodEntity(
    @PrimaryKey val id: String,
    val budgetId: String,
    val startDate: Long,
    val endDate: Long,
    val limitMinor: Long
)

// =========================================================================
// E. Automation, Audit & Synchronization Tables
// =========================================================================

@Entity(tableName = "recurring_rules")
data class RecurringRuleEntity(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    val amountMinor: Long,
    val accountId: String,
    val categoryId: String?,
    val frequency: String,
    val nextDate: Long,
    val isActive: Boolean = true,
    val createdAt: Long
)

@Entity(
    tableName = "reminders",
    indices = [Index("dueDate"), Index("status")]
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String? = null,
    val amountMinor: Long? = null,
    val currencyCode: String = "PKR",
    val dueDate: Long,
    /** PENDING, DONE */
    val status: String = "PENDING",
    val relatedEntityType: String? = null,
    val relatedEntityId: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("entityType"), Index("entityId"), Index("createdAt")]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val action: String,
    val summary: String,
    val previousMinor: Long? = null,
    val newMinor: Long? = null,
    val differenceMinor: Long? = null,
    val reason: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "sync_queue",
    indices = [Index("syncStatus"), Index("createdAt")]
)
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val syncStatus: String = "PENDING",
    val createdAt: Long
)

@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey val id: String,
    val backupDate: Long,
    val backupLocation: String,
    val isEncrypted: Boolean,
    val recordCount: Int,
    val notes: String? = null
)
