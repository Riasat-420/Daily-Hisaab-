package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.Date
import java.util.UUID

@Dao
interface UserDao {
    @Query("SELECT * FROM user_profiles LIMIT 1")
    fun observeUser(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles LIMIT 1")
    suspend fun getUser(): UserProfileEntity?

    @Query("SELECT * FROM user_profiles WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: UUID): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserProfileEntity)

    @Update
    suspend fun updateUser(user: UserProfileEntity)

    @Query("UPDATE user_profiles SET language = :language, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateLanguage(id: UUID, language: String, updatedAt: Date)

    @Query("DELETE FROM user_profiles")
    suspend fun deleteAll()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings LIMIT 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    @Query("UPDATE app_settings SET currencyCode = :currencyCode, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCurrency(currencyCode: String, updatedAt: Date, id: String = "default")

    @Query("UPDATE app_settings SET languageCode = :languageCode, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateLanguage(languageCode: String, updatedAt: Date, id: String = "default")

    @Query("UPDATE app_settings SET themeMode = :themeMode, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateThemeMode(themeMode: String, updatedAt: Date, id: String = "default")

    @Query("UPDATE app_settings SET pinEnabled = :pinEnabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePinEnabled(pinEnabled: Boolean, updatedAt: Date, id: String = "default")

    @Query("UPDATE app_settings SET lastBackupAt = :lastBackupAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateLastBackupAt(lastBackupAt: Date, updatedAt: Date, id: String = "default")
}

@Dao
interface CoreConfigDao {
    @Query("SELECT * FROM currencies ORDER BY code ASC")
    fun observeCurrencies(): Flow<List<CurrencyEntity>>

    @Query("SELECT * FROM currencies")
    suspend fun getAllCurrencies(): List<CurrencyEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCurrencies(items: List<CurrencyEntity>)

    @Query("SELECT * FROM categories ORDER BY type ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("SELECT * FROM user_profiles LIMIT 1")
    fun observeUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles LIMIT 1")
    suspend fun getUserProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM app_settings LIMIT 1")
    fun observeAppSettings(): Flow<AppSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppSettings(settings: AppSettingsEntity)

    @Query("SELECT * FROM app_settings LIMIT 1")
    suspend fun getAppSettings(): AppSettingsEntity?
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE isSystemAccount = 0 AND isArchived = 0 ORDER BY createdAt ASC")
    fun observeUserAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE isSystemAccount = 0 AND isArchived = 1 ORDER BY updatedAt DESC")
    fun observeArchivedAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE isSystemAccount = 0 AND isArchived = 0 AND currencyCode = :currencyCode ORDER BY createdAt ASC")
    fun observeAccountsByCurrency(currencyCode: String): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    fun observeAccountById(id: String): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    fun observeAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAccountsIgnore(accounts: List<AccountEntity>)

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Query("UPDATE accounts SET name = :name, updatedAt = :updatedAt, version = version + 1 WHERE id = :id")
    suspend fun renameAccount(id: String, name: String, updatedAt: Long)

    @Query("UPDATE accounts SET isArchived = :archived, updatedAt = :updatedAt, version = version + 1 WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Long)

    @Query("DELETE FROM accounts WHERE id = :id AND isSystemAccount = 0")
    suspend fun deleteAccountById(id: String)

    @Query("DELETE FROM accounts WHERE isSystemAccount = 0")
    suspend fun deleteAllUserAccounts()
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL ORDER BY transactionDate DESC, createdAt DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("SELECT * FROM ledger_entries")
    fun observeAllLedgerEntries(): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries")
    suspend fun getAllLedgerEntries(): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries WHERE transactionId = :transactionId")
    suspend fun getEntriesForTransaction(transactionId: String): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries WHERE accountId = :accountId")
    suspend fun getEntriesForAccount(accountId: String): List<LedgerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntries(entries: List<LedgerEntryEntity>)

    @Query("SELECT * FROM transaction_attachments ORDER BY createdAt DESC")
    fun observeAllAttachments(): Flow<List<TransactionAttachmentEntity>>

    @Query("SELECT * FROM transaction_attachments WHERE transactionId = :transactionId")
    suspend fun getAttachmentsForTransaction(transactionId: String): List<TransactionAttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: TransactionAttachmentEntity)

    @Query("DELETE FROM transaction_attachments WHERE transactionId = :transactionId")
    suspend fun deleteAttachmentsForTransaction(transactionId: String)

    @Query("DELETE FROM ledger_entries WHERE transactionId = :transactionId")
    suspend fun deleteLedgerEntriesForTransaction(transactionId: String)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)

    @Query("SELECT COUNT(*) FROM ledger_entries WHERE accountId = :accountId")
    suspend fun countEntriesForAccount(accountId: String): Int

    @Query("SELECT * FROM transactions WHERE reversedTransactionId = :originalId")
    suspend fun getReversalsForTransaction(originalId: String): List<TransactionEntity>

    @Query("DELETE FROM transaction_attachments")
    suspend fun deleteAllAttachments()

    @Query("DELETE FROM ledger_entries")
    suspend fun deleteAllLedgerEntries()

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans ORDER BY status ASC, createdAt DESC")
    fun observeLoans(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans")
    suspend fun getAllLoans(): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE id = :id LIMIT 1")
    suspend fun getLoanById(id: String): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: LoanEntity)

    @Update
    suspend fun updateLoan(loan: LoanEntity)

    @Query("SELECT * FROM loan_payments ORDER BY paymentDate DESC")
    fun observeAllLoanPayments(): Flow<List<LoanPaymentEntity>>

    @Query("SELECT * FROM loan_payments")
    suspend fun getAllLoanPayments(): List<LoanPaymentEntity>

    @Query("SELECT * FROM loan_payments WHERE loanId = :loanId ORDER BY paymentDate DESC")
    suspend fun getPaymentsForLoan(loanId: String): List<LoanPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanPayment(payment: LoanPaymentEntity)

    @Update
    suspend fun updateLoanPayment(payment: LoanPaymentEntity)

    @Query("SELECT * FROM loan_payments WHERE id = :paymentId LIMIT 1")
    suspend fun getPaymentById(paymentId: String): LoanPaymentEntity?

    @Query("SELECT * FROM loan_payments WHERE transactionId = :transactionId LIMIT 1")
    suspend fun getPaymentByTransactionId(transactionId: String): LoanPaymentEntity?

    @Query("DELETE FROM loan_payments WHERE id = :paymentId")
    suspend fun deleteLoanPaymentById(paymentId: String)

    @Query("DELETE FROM loan_payments WHERE loanId = :loanId")
    suspend fun deletePaymentsForLoan(loanId: String)

    @Query("DELETE FROM loans WHERE id = :loanId")
    suspend fun deleteLoanById(loanId: String)

    @Query("SELECT COUNT(*) FROM loans WHERE accountId = :accountId")
    suspend fun countLoansForAccount(accountId: String): Int

    @Query("SELECT COUNT(*) FROM loan_payments WHERE accountId = :accountId")
    suspend fun countLoanPaymentsForAccount(accountId: String): Int

    @Query("DELETE FROM loan_payments")
    suspend fun deleteAllLoanPayments()

    @Query("DELETE FROM loans")
    suspend fun deleteAllLoans()
}

@Dao
interface CustodyDao {
    @Query("SELECT * FROM custody_people ORDER BY createdAt DESC")
    fun observeCustodyPeople(): Flow<List<CustodyPersonEntity>>

    @Query("SELECT * FROM custody_people")
    suspend fun getAllCustodyPeople(): List<CustodyPersonEntity>

    @Query("SELECT * FROM custody_people WHERE id = :id LIMIT 1")
    suspend fun getCustodyPersonById(id: String): CustodyPersonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustodyPerson(person: CustodyPersonEntity)

    @Update
    suspend fun updateCustodyPerson(person: CustodyPersonEntity)

    @Query("SELECT * FROM custody_transactions ORDER BY date DESC, createdAt DESC")
    fun observeCustodyTransactions(): Flow<List<CustodyTransactionEntity>>

    @Query("SELECT * FROM custody_transactions")
    suspend fun getAllCustodyTransactions(): List<CustodyTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustodyTransaction(tx: CustodyTransactionEntity)

    @Query("DELETE FROM custody_transactions")
    suspend fun deleteAllCustodyTransactions()

    @Query("DELETE FROM custody_people")
    suspend fun deleteAllCustodyPeople()
}

@Dao
interface SavingsBudgetDao {
    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC")
    fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals")
    suspend fun getAllSavingsGoals(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoal(goal: SavingsGoalEntity)

    @Update
    suspend fun updateSavingsGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :goalId")
    suspend fun deleteSavingsGoal(goalId: String)

    @Query("SELECT * FROM goal_allocations ORDER BY createdAt DESC")
    fun observeGoalAllocations(): Flow<List<GoalAllocationEntity>>

    @Query("SELECT * FROM goal_allocations")
    suspend fun getAllGoalAllocations(): List<GoalAllocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalAllocation(allocation: GoalAllocationEntity)

    @Query("SELECT * FROM budgets ORDER BY createdAt DESC")
    fun observeBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgets(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetEntity)

    @Update
    suspend fun updateBudget(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :budgetId")
    suspend fun deleteBudget(budgetId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgetPeriod(period: BudgetPeriodEntity)

    @Query("SELECT * FROM savings_goals WHERE id = :goalId LIMIT 1")
    suspend fun getSavingsGoalById(goalId: String): SavingsGoalEntity?

    @Query("SELECT * FROM goal_allocations WHERE id = :allocationId LIMIT 1")
    suspend fun getGoalAllocationById(allocationId: String): GoalAllocationEntity?

    @Update
    suspend fun updateGoalAllocation(allocation: GoalAllocationEntity)

    @Query("DELETE FROM goal_allocations WHERE id = :allocationId")
    suspend fun deleteGoalAllocationById(allocationId: String)

    @Query("DELETE FROM goal_allocations WHERE goalId = :goalId")
    suspend fun deleteGoalAllocationsForGoal(goalId: String)

    @Query("SELECT * FROM budgets WHERE id = :budgetId LIMIT 1")
    suspend fun getBudgetById(budgetId: String): BudgetEntity?

    @Query("DELETE FROM goal_allocations")
    suspend fun deleteAllGoalAllocations()

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAllSavingsGoals()

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()
}

@Dao
interface GovernanceDao {
    @Query("SELECT * FROM reminders ORDER BY status ASC, dueDate ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders")
    suspend fun getAllReminders(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity)

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("UPDATE reminders SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateReminderStatus(id: String, status: String, updatedAt: Long)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)

    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 500")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAllAuditLogs(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM sync_queue ORDER BY createdAt DESC LIMIT 200")
    fun observeSyncQueue(): Flow<List<SyncQueueEntity>>

    @Query("SELECT * FROM sync_queue")
    suspend fun getAllSyncQueue(): List<SyncQueueEntity>

    @Query("SELECT * FROM sync_queue WHERE operation = 'DELETE' AND syncStatus != 'SYNCED' ORDER BY createdAt ASC")
    suspend fun getPendingDeleteSyncEvents(): List<SyncQueueEntity>

    @Query("UPDATE sync_queue SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markSyncEventSynced(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncEvent(event: SyncQueueEntity)

    @Query("UPDATE sync_queue SET syncStatus = 'SYNCED' WHERE syncStatus != 'SYNCED'")
    suspend fun markAllSynced()

    @Query("SELECT * FROM backup_records ORDER BY backupDate DESC")
    fun observeBackupRecords(): Flow<List<BackupRecordEntity>>

    @Query("SELECT * FROM backup_records")
    suspend fun getAllBackupRecords(): List<BackupRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupRecord(record: BackupRecordEntity)

    @Query("SELECT * FROM recurring_rules ORDER BY nextDate ASC")
    fun observeRecurringRules(): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules")
    suspend fun getAllRecurringRules(): List<RecurringRuleEntity>

    @Query("SELECT * FROM recurring_rules WHERE isActive = 1 AND nextDate <= :now ORDER BY nextDate ASC")
    suspend fun getDueRecurringRules(now: Long): List<RecurringRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringRule(rule: RecurringRuleEntity)

    @Update
    suspend fun updateRecurringRule(rule: RecurringRuleEntity)

    @Query("UPDATE recurring_rules SET isActive = :isActive WHERE id = :id")
    suspend fun setRecurringRuleActive(id: String, isActive: Boolean)

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    suspend fun deleteRecurringRule(id: String)

    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()

    @Query("DELETE FROM recurring_rules")
    suspend fun deleteAllRecurringRules()

    @Query("DELETE FROM sync_queue")
    suspend fun deleteAllSyncQueue()

    @Query("DELETE FROM backup_records")
    suspend fun deleteAllBackupRecords()

    @Query("DELETE FROM audit_logs")
    suspend fun deleteAllAuditLogs()
}
