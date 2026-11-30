package com.example.core.financialengine

import androidx.room.withTransaction
import com.example.core.database.AccountEntity
import com.example.core.database.AppSettingsEntity
import com.example.core.database.AuditLogEntity
import com.example.core.database.CategoryEntity
import com.example.core.database.CurrencyEntity
import com.example.core.database.CustodyPersonEntity
import com.example.core.database.CustodyTransactionEntity
import com.example.core.database.DailyHisabDatabase
import com.example.core.database.GoalAllocationEntity
import com.example.core.database.LedgerEntryEntity
import com.example.core.database.LoanEntity
import com.example.core.database.LoanPaymentEntity
import com.example.core.database.RecurringRuleEntity
import com.example.core.database.SavingsGoalEntity
import com.example.core.database.SyncQueueEntity
import com.example.core.database.TransactionAttachmentEntity
import com.example.core.database.TransactionEntity
import com.example.core.database.UserProfileEntity
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

interface FinancialTransactionService {
    suspend fun ensureSeeded(baseCurrency: String = "PKR")
    suspend fun createStarterAccounts(baseCurrency: String, openingCashMinor: Long)
    suspend fun createAccount(name: String, subtype: String, currencyCode: String, openingBalanceMinor: Long): Result<AccountEntity>
    suspend fun renameAccount(accountId: String, newName: String): Result<Unit>
    suspend fun updateAccount(request: EditAccountRequest): Result<AccountEntity>
    suspend fun deleteAccount(accountId: String): Result<Unit>
    suspend fun setAccountArchived(accountId: String, archived: Boolean): Result<Unit>
    suspend fun createCustomCategory(name: String, type: String): Result<CategoryEntity>
    suspend fun addIncome(request: IncomeRequest): Result<TransactionEntity>
    suspend fun addExpense(request: ExpenseRequest): Result<TransactionEntity>
    suspend fun updateCashflowTransaction(request: UpdateCashflowTransactionRequest): Result<TransactionEntity>
    suspend fun deleteTransaction(transactionId: String): Result<Unit>
    suspend fun transfer(request: TransferRequest): Result<TransactionEntity>
    suspend fun borrowMoney(request: BorrowRequest): Result<TransactionEntity>
    suspend fun lendMoney(request: LendRequest): Result<TransactionEntity>
    suspend fun repayLoan(request: LoanPaymentRequest): Result<TransactionEntity>
    suspend fun updateLoan(request: EditLoanRequest): Result<LoanEntity>
    suspend fun reverseLoan(loanId: String, reason: String): Result<TransactionEntity>
    suspend fun deleteLoan(loanId: String): Result<Unit>
    suspend fun updateLoanPayment(request: EditLoanPaymentRequest): Result<LoanPaymentEntity>
    suspend fun reverseLoanPayment(paymentId: String, reason: String): Result<Unit>
    suspend fun deleteLoanPayment(paymentId: String): Result<Unit>
    suspend fun adjustBalance(request: BalanceAdjustmentRequest): Result<TransactionEntity>
    suspend fun createCustodyPerson(name: String, contactRef: String?, currencyCode: String, notes: String?): Result<CustodyPersonEntity>
    suspend fun updateCustodyPerson(personId: String, name: String, contactRef: String?, notes: String?): Result<CustodyPersonEntity>
    suspend fun recordCustodyOperation(request: CustodyOperationRequest): Result<TransactionEntity>
    suspend fun createSavingsGoal(name: String, targetMinor: Long, currencyCode: String): Result<SavingsGoalEntity>
    suspend fun updateSavingsGoal(goalId: String, name: String, targetMinor: Long): Result<SavingsGoalEntity>
    suspend fun deleteSavingsGoal(goalId: String): Result<Unit>
    suspend fun recordGoalAllocation(request: GoalAllocationRequest): Result<GoalAllocationEntity>
    suspend fun updateGoalAllocation(request: EditGoalAllocationRequest): Result<GoalAllocationEntity>
    suspend fun deleteGoalAllocation(allocationId: String): Result<Unit>
    suspend fun addBudget(categoryId: String, amountMinor: Long, currencyCode: String): Result<com.example.core.database.BudgetEntity>
    suspend fun updateBudget(budgetId: String, categoryId: String, amountMinor: Long): Result<com.example.core.database.BudgetEntity>
    suspend fun deleteBudget(budgetId: String): Result<Unit>
    suspend fun reverseTransaction(transactionId: String, reason: String): Result<TransactionEntity>
    suspend fun createRecurringRule(request: RecurringRuleRequest): Result<RecurringRuleEntity>
    suspend fun setRecurringRuleActive(id: String, isActive: Boolean)
    suspend fun deleteRecurringRule(id: String)
    suspend fun processDueRecurringRules(now: Long = System.currentTimeMillis()): Result<Int>
    suspend fun resetAccountData(baseCurrency: String): Result<Unit>
    suspend fun wipeLocalDataForAccountDeletion(): Result<Unit>
}

class DefaultFinancialTransactionService(
    private val db: DailyHisabDatabase
) : FinancialTransactionService {

    private fun newId(): String = UUID.randomUUID().toString()

    override suspend fun ensureSeeded(baseCurrency: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            // Seed supported currencies (multi-currency ready)
            val currencies = listOf(
                CurrencyEntity("PKR", "Pakistani Rupee", "Rs.", 2),
                CurrencyEntity("USD", "US Dollar", "$", 2),
                CurrencyEntity("SAR", "Saudi Riyal", "SAR", 2),
                CurrencyEntity("AED", "UAE Dirham", "AED", 2),
                CurrencyEntity("GBP", "British Pound", "£", 2),
                CurrencyEntity("EUR", "Euro", "€", 2)
            )
            db.coreConfigDao().insertCurrencies(currencies)

            // Seed foundational AppSettings & guest UserProfile if missing
            if (db.appSettingsDao().getSettings() == null) {
                db.appSettingsDao().upsertSettings(
                    AppSettingsEntity(
                        id = "default",
                        currencyCode = baseCurrency,
                        updatedAt = Date(now)
                    )
                )
            }
            if (db.userDao().getUser() == null) {
                db.userDao().upsertUser(
                    UserProfileEntity(
                        id = UUID.randomUUID(),
                        name = "Guest",
                        language = "en",
                        isGuestMode = true,
                        createdAt = Date(now),
                        updatedAt = Date(now)
                    )
                )
            }

            // Seed internal Chart of Accounts (Asset, Liability, Income, Expense, Equity)
            val systemAccounts = listOf(
                AccountEntity(
                    id = DailyHisabDatabase.SYS_INCOME_ACCOUNT,
                    name = "Income Ledger",
                    accountType = "INCOME",
                    subtype = "SYSTEM",
                    currencyCode = baseCurrency,
                    openingBalanceMinor = 0L,
                    isSystemAccount = true,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "SYNCED"
                ),
                AccountEntity(
                    id = DailyHisabDatabase.SYS_EXPENSE_ACCOUNT,
                    name = "Expense Ledger",
                    accountType = "EXPENSE",
                    subtype = "SYSTEM",
                    currencyCode = baseCurrency,
                    openingBalanceMinor = 0L,
                    isSystemAccount = true,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "SYNCED"
                ),
                AccountEntity(
                    id = DailyHisabDatabase.SYS_EQUITY_RECONCILIATION,
                    name = "Balance Reconciliation",
                    accountType = "EQUITY",
                    subtype = "SYSTEM",
                    currencyCode = baseCurrency,
                    openingBalanceMinor = 0L,
                    isSystemAccount = true,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "SYNCED"
                ),
                AccountEntity(
                    id = DailyHisabDatabase.SYS_LOAN_LIABILITY,
                    name = "Loans Payable",
                    accountType = "LIABILITY",
                    subtype = "SYSTEM",
                    currencyCode = baseCurrency,
                    openingBalanceMinor = 0L,
                    isSystemAccount = true,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "SYNCED"
                ),
                AccountEntity(
                    id = DailyHisabDatabase.SYS_LOAN_RECEIVABLE,
                    name = "Loans Receivable",
                    accountType = "ASSET",
                    subtype = "SYSTEM",
                    currencyCode = baseCurrency,
                    openingBalanceMinor = 0L,
                    isSystemAccount = true,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "SYNCED"
                ),
                AccountEntity(
                    id = DailyHisabDatabase.SYS_CUSTODY_LIABILITY,
                    name = "Custody (Amanat) Liability",
                    accountType = "LIABILITY",
                    subtype = "SYSTEM",
                    currencyCode = baseCurrency,
                    openingBalanceMinor = 0L,
                    isSystemAccount = true,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "SYNCED"
                ),
                AccountEntity(
                    id = DailyHisabDatabase.SYS_CUSTODY_PERSONAL_USE,
                    name = "Custody Temporary Personal Use",
                    accountType = "ASSET",
                    subtype = "SYSTEM",
                    currencyCode = baseCurrency,
                    openingBalanceMinor = 0L,
                    isSystemAccount = true,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "SYNCED"
                )
            )
            db.accountDao().insertAccountsIgnore(systemAccounts)

            // Seed default categories if empty
            if (db.coreConfigDao().getAllCategories().isEmpty()) {
                val categories = listOf(
                    CategoryEntity("cat_salary", "Salary", "INCOME", null, "payments", true, now, now),
                    CategoryEntity("cat_business", "Business", "INCOME", null, "store", true, now, now),
                    CategoryEntity("cat_freelance", "Freelance", "INCOME", null, "work", true, now, now),
                    CategoryEntity("cat_gift", "Gift / Other Income", "INCOME", null, "redeem", true, now, now),
                    CategoryEntity("cat_food", "Food & Groceries", "EXPENSE", null, "restaurant", true, now, now),
                    CategoryEntity("cat_transport", "Transport & Fuel", "EXPENSE", null, "directions_car", true, now, now),
                    CategoryEntity("cat_utilities", "Bills & Utilities", "EXPENSE", null, "bolt", true, now, now),
                    CategoryEntity("cat_rent", "Rent & Housing", "EXPENSE", null, "home", true, now, now),
                    CategoryEntity("cat_health", "Health & Medicine", "EXPENSE", null, "medical_services", true, now, now),
                    CategoryEntity("cat_family", "Family & Home", "EXPENSE", null, "family_restroom", true, now, now),
                    CategoryEntity("cat_education", "Education", "EXPENSE", null, "school", true, now, now),
                    CategoryEntity("cat_charity", "Sadaqah & Charity", "EXPENSE", null, "volunteer_activism", true, now, now),
                    CategoryEntity("cat_other_expense", "Other Expense", "EXPENSE", null, "receipt_long", true, now, now),
                    CategoryEntity("cat_reconciliation", "Balance Reconciliation", "ADJUSTMENT", null, "tune", true, now, now)
                )
                db.coreConfigDao().insertCategories(categories)
            }
        }
    }

    override suspend fun createStarterAccounts(baseCurrency: String, openingCashMinor: Long) {
        ensureSeeded(baseCurrency)
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existingUserAccounts = db.accountDao().getAllAccounts().filter { !it.isSystemAccount }
            if (existingUserAccounts.isEmpty()) {
                val cashAccount = AccountEntity(
                    id = newId(),
                    name = "Cash",
                    accountType = "ASSET",
                    subtype = "CASH",
                    currencyCode = baseCurrency,
                    openingBalanceMinor = openingCashMinor.coerceAtLeast(0L),
                    isSystemAccount = false,
                    createdAt = now,
                    updatedAt = now
                )
                val digitalAccount = AccountEntity(
                    id = newId(),
                    name = "Bank / Easypaisa",
                    accountType = "ASSET",
                    subtype = "BANK",
                    currencyCode = baseCurrency,
                    openingBalanceMinor = 0L,
                    isSystemAccount = false,
                    createdAt = now + 1,
                    updatedAt = now + 1
                )
                db.accountDao().insertAccount(cashAccount)
                db.accountDao().insertAccount(digitalAccount)
                logAudit(
                    entityType = "ACCOUNT",
                    entityId = cashAccount.id,
                    action = "INITIALIZE",
                    summary = "Initialized default Cash and Bank / Easypaisa accounts",
                    newMinor = openingCashMinor
                )
            }
        }
    }

    override suspend fun createAccount(
        name: String,
        subtype: String,
        currencyCode: String,
        openingBalanceMinor: Long
    ): Result<AccountEntity> = runCatching {
        require(name.isNotBlank()) { "Account name cannot be empty" }
        require(openingBalanceMinor >= 0L) { "Opening balance cannot be negative" }
        val now = System.currentTimeMillis()
        val account = AccountEntity(
            id = newId(),
            name = name.trim(),
            accountType = "ASSET",
            subtype = subtype,
            currencyCode = currencyCode,
            openingBalanceMinor = openingBalanceMinor,
            isSystemAccount = false,
            createdAt = now,
            updatedAt = now
        )
        db.withTransaction {
            db.accountDao().insertAccount(account)
            logAudit(
                entityType = "ACCOUNT",
                entityId = account.id,
                action = "CREATE",
                summary = "Created account ${account.name} (${account.currencyCode})",
                newMinor = openingBalanceMinor
            )
            enqueueSync("ACCOUNT", account.id, "INSERT")
        }
        account
    }

    override suspend fun renameAccount(accountId: String, newName: String): Result<Unit> = runCatching {
        val trimmed = newName.trim()
        require(trimmed.isNotBlank()) { "Account name cannot be empty" }
        val now = System.currentTimeMillis()
        db.withTransaction {
            val acc = db.accountDao().getAccountById(accountId) ?: error("Account not found")
            db.accountDao().renameAccount(accountId, trimmed, now)
            logAudit(
                entityType = "ACCOUNT",
                entityId = accountId,
                action = "RENAME",
                summary = "Renamed account '${acc.name}' to '$trimmed'"
            )
            enqueueSync("ACCOUNT", accountId, "UPDATE")
        }
    }

    override suspend fun updateAccount(request: EditAccountRequest): Result<AccountEntity> = runCatching {
        val trimmed = request.name.trim()
        require(trimmed.isNotBlank()) { "Account name cannot be empty" }
        require(request.openingBalanceMinor >= 0L) { "Opening balance cannot be negative" }
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = db.accountDao().getAccountById(request.accountId) ?: error("Account not found")
            require(!existing.isSystemAccount) { "System accounts cannot be edited" }
            val updated = existing.copy(
                name = trimmed,
                subtype = request.subtype,
                openingBalanceMinor = request.openingBalanceMinor,
                updatedAt = now,
                version = existing.version + 1,
                syncStatus = "PENDING"
            )
            db.accountDao().updateAccount(updated)
            logAudit(
                entityType = "ACCOUNT",
                entityId = updated.id,
                action = "UPDATE",
                summary = "Edited account '${existing.name}' -> '${updated.name}'",
                previousMinor = existing.openingBalanceMinor,
                newMinor = updated.openingBalanceMinor,
                differenceMinor = updated.openingBalanceMinor - existing.openingBalanceMinor
            )
            enqueueSync("ACCOUNT", updated.id, "UPDATE")
            updated
        }
    }

    override suspend fun deleteAccount(accountId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val acc = db.accountDao().getAccountById(accountId) ?: error("Account not found")
            require(!acc.isSystemAccount) { "System accounts cannot be deleted" }
            val ledgerRefs = db.ledgerDao().countEntriesForAccount(accountId)
            val loanRefs = db.loanDao().countLoansForAccount(accountId) + db.loanDao().countLoanPaymentsForAccount(accountId)
            require(ledgerRefs == 0 && loanRefs == 0) {
                "Account has existing entries or loans. Delete/move those entries first or Archive this account."
            }
            db.accountDao().deleteAccountById(accountId)
            logAudit(
                entityType = "ACCOUNT",
                entityId = accountId,
                action = "DELETE",
                summary = "Deleted account '${acc.name}'"
            )
            enqueueSync("ACCOUNT", accountId, "DELETE")
        }
    }

    override suspend fun setAccountArchived(accountId: String, archived: Boolean): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val acc = db.accountDao().getAccountById(accountId) ?: error("Account not found")
            db.accountDao().setArchived(accountId, archived, now)
            logAudit(
                entityType = "ACCOUNT",
                entityId = accountId,
                action = if (archived) "ARCHIVE" else "UNARCHIVE",
                summary = "${if (archived) "Archived" else "Restored"} account ${acc.name}"
            )
            enqueueSync("ACCOUNT", accountId, "UPDATE")
        }
    }

    override suspend fun createCustomCategory(name: String, type: String): Result<CategoryEntity> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotBlank()) { "Category name cannot be empty" }
        require(type == "INCOME" || type == "EXPENSE") { "Category type must be INCOME or EXPENSE" }
        val now = System.currentTimeMillis()
        val category = CategoryEntity(
            id = "cat_custom_${newId()}",
            name = trimmed,
            type = type,
            parentId = null,
            iconKey = if (type == "INCOME") "payments" else "receipt_long",
            isSystem = false,
            createdAt = now,
            updatedAt = now
        )
        db.withTransaction {
            db.coreConfigDao().insertCategory(category)
            logAudit("CATEGORY", category.id, "CREATE", "Added $type category '${category.name}'")
            enqueueSync("CATEGORY", category.id, "INSERT")
        }
        category
    }

    override suspend fun addIncome(request: IncomeRequest): Result<TransactionEntity> = runCatching {
        require(request.amountMinor > 0L) { "Income amount must be positive" }
        db.withTransaction {
            val account = db.accountDao().getAccountById(request.accountId)
                ?: error("Account not found")
            val tx = buildTransaction(
                type = "INCOME",
                categoryId = request.categoryId,
                description = request.description.ifBlank { "Income" },
                transactionDate = request.transactionDate,
                currencyCode = account.currencyCode
            )
            val entries = listOf(
                LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = request.amountMinor, creditMinor = 0L),
                LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_INCOME_ACCOUNT, debitMinor = 0L, creditMinor = request.amountMinor)
            )
            postBalancedTransaction(tx, entries, "INCOME", "Posted income to ${account.name}")
            attachReceiptIfPresent(tx.id, request.receiptLocalPath)
            tx
        }
    }

    override suspend fun addExpense(request: ExpenseRequest): Result<TransactionEntity> = runCatching {
        require(request.amountMinor > 0L) { "Expense amount must be positive" }
        db.withTransaction {
            val account = db.accountDao().getAccountById(request.accountId)
                ?: error("Account not found")
            val tx = buildTransaction(
                type = "EXPENSE",
                categoryId = request.categoryId,
                description = request.description.ifBlank { "Expense" },
                transactionDate = request.transactionDate,
                currencyCode = account.currencyCode
            )
            val entries = listOf(
                LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_EXPENSE_ACCOUNT, debitMinor = request.amountMinor, creditMinor = 0L),
                LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = 0L, creditMinor = request.amountMinor)
            )
            postBalancedTransaction(tx, entries, "EXPENSE", "Posted expense from ${account.name}")
            attachReceiptIfPresent(tx.id, request.receiptLocalPath)
            tx
        }
    }

    override suspend fun updateCashflowTransaction(request: UpdateCashflowTransactionRequest): Result<TransactionEntity> = runCatching {
        require(request.amountMinor > 0L) { "Amount must be positive" }
        require(request.type == "EXPENSE" || request.type == "INCOME") { "Only Expense and Income entries can be edited here" }
        db.withTransaction {
            val existing = db.ledgerDao().getTransactionById(request.transactionId) ?: error("Transaction not found")
            val account = db.accountDao().getAccountById(request.accountId) ?: error("Account not found")
            val oldEntries = db.ledgerDao().getEntriesForTransaction(existing.id)
            val oldAmountMinor = oldEntries.sumOf { it.debitMinor }
            val now = System.currentTimeMillis()

            val updatedTx = existing.copy(
                type = request.type,
                categoryId = request.categoryId,
                description = request.description.trim().ifBlank { if (request.type == "INCOME") "Income" else "Expense" },
                transactionDate = request.transactionDate,
                currencyCode = account.currencyCode,
                updatedAt = now,
                version = existing.version + 1,
                syncStatus = "PENDING"
            )

            val newEntries = if (request.type == "INCOME") {
                listOf(
                    LedgerEntryEntity(newId(), updatedTx.id, account.id, debitMinor = request.amountMinor, creditMinor = 0L),
                    LedgerEntryEntity(newId(), updatedTx.id, DailyHisabDatabase.SYS_INCOME_ACCOUNT, debitMinor = 0L, creditMinor = request.amountMinor)
                )
            } else {
                listOf(
                    LedgerEntryEntity(newId(), updatedTx.id, DailyHisabDatabase.SYS_EXPENSE_ACCOUNT, debitMinor = request.amountMinor, creditMinor = 0L),
                    LedgerEntryEntity(newId(), updatedTx.id, account.id, debitMinor = 0L, creditMinor = request.amountMinor)
                )
            }

            assertBalanced(newEntries)
            db.ledgerDao().deleteLedgerEntriesForTransaction(existing.id)
            db.ledgerDao().updateTransaction(updatedTx)
            db.ledgerDao().insertLedgerEntries(newEntries)

            db.ledgerDao().deleteAttachmentsForTransaction(existing.id)
            attachReceiptIfPresent(updatedTx.id, request.receiptLocalPath)

            logAudit(
                entityType = "TRANSACTION",
                entityId = updatedTx.id,
                action = "UPDATE",
                summary = "Edited ${updatedTx.type.lowercase()} '${updatedTx.description.orEmpty()}' (${account.name})",
                previousMinor = oldAmountMinor,
                newMinor = request.amountMinor,
                differenceMinor = request.amountMinor - oldAmountMinor
            )
            enqueueSync("TRANSACTION", updatedTx.id, "UPDATE")
            updatedTx
        }
    }

    override suspend fun deleteTransaction(transactionId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val existing = db.ledgerDao().getTransactionById(transactionId) ?: error("Transaction not found")
            val oldEntries = db.ledgerDao().getEntriesForTransaction(existing.id)
            val oldAmountMinor = oldEntries.sumOf { it.debitMinor }

            // If this transaction is linked to a loan payment, remove that payment & recalculate loan status
            val linkedPayment = db.loanDao().getPaymentByTransactionId(existing.id)
            if (linkedPayment != null) {
                db.loanDao().deleteLoanPaymentById(linkedPayment.id)
                recomputeLoanStatus(linkedPayment.loanId)
            }

            // Also delete any reversal transactions referencing this transaction
            val reversals = db.ledgerDao().getReversalsForTransaction(existing.id)
            for (rev in reversals) {
                db.ledgerDao().deleteLedgerEntriesForTransaction(rev.id)
                db.ledgerDao().deleteTransactionById(rev.id)
                enqueueSync("TRANSACTION", rev.id, "DELETE")
            }

            // Respect ForeignKey.RESTRICT: delete ledger_entries before parent transaction
            db.ledgerDao().deleteLedgerEntriesForTransaction(existing.id)
            db.ledgerDao().deleteTransactionById(existing.id)

            logAudit(
                entityType = "TRANSACTION",
                entityId = existing.id,
                action = "DELETE",
                summary = "Deleted ${existing.type.lowercase()} '${existing.description.orEmpty()}'",
                previousMinor = oldAmountMinor,
                newMinor = 0L,
                differenceMinor = -oldAmountMinor
            )
            enqueueSync("TRANSACTION", existing.id, "DELETE")
        }
    }

    override suspend fun transfer(request: TransferRequest): Result<TransactionEntity> = runCatching {
        require(request.amountMinor > 0L) { "Transfer amount must be positive" }
        require(request.fromAccountId != request.toAccountId) { "Source and destination accounts must differ" }
        db.withTransaction {
            val from = db.accountDao().getAccountById(request.fromAccountId) ?: error("Source account not found")
            val to = db.accountDao().getAccountById(request.toAccountId) ?: error("Destination account not found")

            if (from.currencyCode == to.currencyCode) {
                val tx = buildTransaction(
                    type = "TRANSFER",
                    categoryId = null,
                    description = request.description.ifBlank { "${from.name} -> ${to.name}" },
                    transactionDate = request.transactionDate,
                    currencyCode = from.currencyCode
                )
                val entries = listOf(
                    LedgerEntryEntity(newId(), tx.id, to.id, debitMinor = request.amountMinor, creditMinor = 0L),
                    LedgerEntryEntity(newId(), tx.id, from.id, debitMinor = 0L, creditMinor = request.amountMinor)
                )
                postBalancedTransaction(tx, entries, "TRANSFER", "Transferred from ${from.name} to ${to.name}")
                tx
            } else {
                val rate = request.exchangeRate
                require(rate != null && rate > 0.0) {
                    "Cross-currency transfers require an explicit conversion rate (${from.currencyCode} -> ${to.currencyCode})"
                }
                val targetMinor = request.convertedTargetAmountMinor
                    ?: computeConvertedMinor(request.amountMinor, rate)
                require(targetMinor > 0L) { "Converted target amount must be positive" }

                val rateLabel = String.format(Locale.US, "%.4f", rate)
                val notePrefix = request.description.trim().takeIf { it.isNotEmpty() }?.let { "$it · " }.orEmpty()

                val sourceTx = buildTransaction(
                    type = "TRANSFER",
                    categoryId = null,
                    description = "${notePrefix}FX Out (${from.name} -> ${to.name} @ $rateLabel)",
                    transactionDate = request.transactionDate,
                    currencyCode = from.currencyCode
                )
                val sourceEntries = listOf(
                    LedgerEntryEntity(newId(), sourceTx.id, DailyHisabDatabase.SYS_EQUITY_RECONCILIATION, debitMinor = request.amountMinor, creditMinor = 0L),
                    LedgerEntryEntity(newId(), sourceTx.id, from.id, debitMinor = 0L, creditMinor = request.amountMinor)
                )
                postBalancedTransaction(
                    sourceTx,
                    sourceEntries,
                    "FX_TRANSFER_OUT",
                    "FX Transfer out ${from.name} (${from.currencyCode}) -> ${to.name} (${to.currencyCode}) @ $rateLabel"
                )

                val targetTx = buildTransaction(
                    type = "TRANSFER",
                    categoryId = null,
                    description = "${notePrefix}FX In (${from.name} -> ${to.name} @ $rateLabel)",
                    transactionDate = request.valuationDate ?: request.transactionDate,
                    currencyCode = to.currencyCode
                )
                val targetEntries = listOf(
                    LedgerEntryEntity(newId(), targetTx.id, to.id, debitMinor = targetMinor, creditMinor = 0L),
                    LedgerEntryEntity(newId(), targetTx.id, DailyHisabDatabase.SYS_EQUITY_RECONCILIATION, debitMinor = 0L, creditMinor = targetMinor)
                )
                postBalancedTransaction(
                    targetTx,
                    targetEntries,
                    "FX_TRANSFER_IN",
                    "FX Transfer in ${to.name} (${to.currencyCode}) @ $rateLabel"
                )
                sourceTx
            }
        }
    }

    override suspend fun borrowMoney(request: BorrowRequest): Result<TransactionEntity> = runCatching {
        require(request.personName.isNotBlank()) { "Person name is required" }
        require(request.principalMinor > 0L) { "Loan principal must be positive" }
        db.withTransaction {
            val account = db.accountDao().getAccountById(request.accountId) ?: error("Account not found")
            val now = System.currentTimeMillis()
            val tx = buildTransaction(
                type = "LOAN_BORROW",
                categoryId = null,
                description = "Borrowed from ${request.personName.trim()}",
                transactionDate = request.transactionDate,
                currencyCode = account.currencyCode
            )
            val entries = listOf(
                LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = request.principalMinor, creditMinor = 0L),
                LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_LIABILITY, debitMinor = 0L, creditMinor = request.principalMinor)
            )
            postBalancedTransaction(tx, entries, "LOAN_BORROW", "Borrowed from ${request.personName.trim()}")

            val loan = LoanEntity(
                id = newId(),
                personName = request.personName.trim(),
                direction = "BORROWED",
                currencyCode = account.currencyCode,
                principalMinor = request.principalMinor,
                dueDate = request.dueDate,
                notes = request.notes?.trim()?.ifEmpty { null },
                status = "ACTIVE",
                accountId = account.id,
                initialTransactionId = tx.id,
                createdAt = now,
                updatedAt = now
            )
            db.loanDao().insertLoan(loan)
            enqueueSync("LOAN", loan.id, "INSERT")
            tx
        }
    }

    override suspend fun lendMoney(request: LendRequest): Result<TransactionEntity> = runCatching {
        require(request.personName.isNotBlank()) { "Person name is required" }
        require(request.principalMinor > 0L) { "Loan principal must be positive" }
        db.withTransaction {
            val account = db.accountDao().getAccountById(request.accountId) ?: error("Account not found")
            val now = System.currentTimeMillis()
            val tx = buildTransaction(
                type = "LOAN_LEND",
                categoryId = null,
                description = "Lent to ${request.personName.trim()}",
                transactionDate = request.transactionDate,
                currencyCode = account.currencyCode
            )
            val entries = listOf(
                LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_RECEIVABLE, debitMinor = request.principalMinor, creditMinor = 0L),
                LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = 0L, creditMinor = request.principalMinor)
            )
            postBalancedTransaction(tx, entries, "LOAN_LEND", "Lent to ${request.personName.trim()}")

            val loan = LoanEntity(
                id = newId(),
                personName = request.personName.trim(),
                direction = "LENT",
                currencyCode = account.currencyCode,
                principalMinor = request.principalMinor,
                dueDate = request.dueDate,
                notes = request.notes?.trim()?.ifEmpty { null },
                status = "ACTIVE",
                accountId = account.id,
                initialTransactionId = tx.id,
                createdAt = now,
                updatedAt = now
            )
            db.loanDao().insertLoan(loan)
            enqueueSync("LOAN", loan.id, "INSERT")
            tx
        }
    }

    override suspend fun repayLoan(request: LoanPaymentRequest): Result<TransactionEntity> = runCatching {
        require(request.principalAmountMinor > 0L) { "Principal payment must be positive" }
        require(request.interestAmountMinor >= 0L && request.feeAmountMinor >= 0L) { "Interest/fees cannot be negative" }
        db.withTransaction {
            val loan = db.loanDao().getLoanById(request.loanId) ?: error("Loan not found")
            val account = db.accountDao().getAccountById(request.accountId) ?: error("Account not found")
            require(loan.currencyCode == account.currencyCode) { "Account currency must match loan currency (${loan.currencyCode})" }

            val existingPayments = db.loanDao().getPaymentsForLoan(loan.id)
            val alreadyPaidPrincipal = existingPayments.sumOf { it.principalAmountMinor }
            val remaining = (loan.principalMinor - alreadyPaidPrincipal).coerceAtLeast(0L)
            require(request.principalAmountMinor <= remaining) {
                "Principal payment exceeds remaining loan principal"
            }

            val extraCharges = request.interestAmountMinor + request.feeAmountMinor
            val totalCash = request.principalAmountMinor + extraCharges
            val tx = buildTransaction(
                type = "LOAN_REPAYMENT",
                categoryId = null,
                description = if (loan.direction == "BORROWED") {
                    "Repaid loan to ${loan.personName}"
                } else {
                    "Received repayment from ${loan.personName}"
                },
                transactionDate = request.paymentDate,
                currencyCode = loan.currencyCode
            )

            val entries = mutableListOf<LedgerEntryEntity>()
            if (loan.direction == "BORROWED") {
                entries += LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_LIABILITY, debitMinor = request.principalAmountMinor, creditMinor = 0L)
                if (extraCharges > 0L) {
                    entries += LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_EXPENSE_ACCOUNT, debitMinor = extraCharges, creditMinor = 0L)
                }
                entries += LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = 0L, creditMinor = totalCash)
            } else {
                entries += LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = totalCash, creditMinor = 0L)
                entries += LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_RECEIVABLE, debitMinor = 0L, creditMinor = request.principalAmountMinor)
                if (extraCharges > 0L) {
                    entries += LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_INCOME_ACCOUNT, debitMinor = 0L, creditMinor = extraCharges)
                }
            }

            postBalancedTransaction(tx, entries, "LOAN_REPAYMENT", tx.description ?: "Loan payment")

            val now = System.currentTimeMillis()
            val payment = LoanPaymentEntity(
                id = newId(),
                loanId = loan.id,
                principalAmountMinor = request.principalAmountMinor,
                interestAmountMinor = request.interestAmountMinor,
                feeAmountMinor = request.feeAmountMinor,
                accountId = account.id,
                transactionId = tx.id,
                paymentDate = request.paymentDate,
                notes = request.notes?.trim()?.ifEmpty { null },
                createdAt = now
            )
            db.loanDao().insertLoanPayment(payment)

            val newRemaining = remaining - request.principalAmountMinor
            if (newRemaining == 0L) {
                db.loanDao().updateLoan(loan.copy(status = "SETTLED", updatedAt = now))
            }
            enqueueSync("LOAN_PAYMENT", payment.id, "INSERT")
            tx
        }
    }

    override suspend fun updateLoan(request: EditLoanRequest): Result<LoanEntity> = runCatching {
        val trimmedName = request.personName.trim()
        require(trimmedName.isNotBlank()) { "Person name is required" }
        require(request.principalMinor > 0L) { "Loan principal must be positive" }
        db.withTransaction {
            val loan = db.loanDao().getLoanById(request.loanId) ?: error("Loan not found")
            val existingPayments = db.loanDao().getPaymentsForLoan(loan.id)
            val paidPrincipal = existingPayments.sumOf { it.principalAmountMinor }
            require(request.principalMinor >= paidPrincipal) {
                "Principal cannot be less than already repaid principal"
            }

            val now = System.currentTimeMillis()
            val delta = request.principalMinor - loan.principalMinor
            if (delta != 0L) {
                val absDelta = abs(delta)
                val tx = buildTransaction(
                    type = "LOAN_ADJUSTMENT",
                    categoryId = null,
                    description = "Adjusted ${loan.direction.lowercase()} loan for $trimmedName",
                    transactionDate = now,
                    currencyCode = loan.currencyCode
                )
                val entries = when {
                    loan.direction == "BORROWED" && delta > 0L -> listOf(
                        LedgerEntryEntity(newId(), tx.id, loan.accountId, debitMinor = absDelta, creditMinor = 0L),
                        LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_LIABILITY, debitMinor = 0L, creditMinor = absDelta)
                    )
                    loan.direction == "BORROWED" && delta < 0L -> listOf(
                        LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_LIABILITY, debitMinor = absDelta, creditMinor = 0L),
                        LedgerEntryEntity(newId(), tx.id, loan.accountId, debitMinor = 0L, creditMinor = absDelta)
                    )
                    loan.direction == "LENT" && delta > 0L -> listOf(
                        LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_RECEIVABLE, debitMinor = absDelta, creditMinor = 0L),
                        LedgerEntryEntity(newId(), tx.id, loan.accountId, debitMinor = 0L, creditMinor = absDelta)
                    )
                    else -> listOf(
                        LedgerEntryEntity(newId(), tx.id, loan.accountId, debitMinor = absDelta, creditMinor = 0L),
                        LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_RECEIVABLE, debitMinor = 0L, creditMinor = absDelta)
                    )
                }
                postBalancedTransaction(tx, entries, "LOAN_ADJUSTMENT", "Updated loan principal for $trimmedName")
            }

            val updatedLoan = loan.copy(
                personName = trimmedName,
                principalMinor = request.principalMinor,
                dueDate = request.dueDate,
                notes = request.notes?.trim()?.ifEmpty { null },
                status = if (loan.status == "REVERSED") "REVERSED" else if (request.principalMinor == paidPrincipal) "SETTLED" else "ACTIVE",
                updatedAt = now,
                syncStatus = "PENDING"
            )
            db.loanDao().updateLoan(updatedLoan)
            logAudit(
                entityType = "LOAN",
                entityId = loan.id,
                action = "UPDATE",
                summary = "Edited loan for $trimmedName",
                previousMinor = loan.principalMinor,
                newMinor = request.principalMinor,
                differenceMinor = delta
            )
            enqueueSync("LOAN", loan.id, "UPDATE")
            updatedLoan
        }
    }

    override suspend fun reverseLoan(loanId: String, reason: String): Result<TransactionEntity> = runCatching {
        db.withTransaction {
            val loan = db.loanDao().getLoanById(loanId) ?: error("Loan not found")
            require(loan.status == "ACTIVE") { "Only active loans can be reversed" }
            val existingPayments = db.loanDao().getPaymentsForLoan(loan.id)
            val paidPrincipal = existingPayments.sumOf { it.principalAmountMinor }
            val remaining = (loan.principalMinor - paidPrincipal).coerceAtLeast(0L)
            require(remaining > 0L) { "No remaining loan balance to reverse" }

            val now = System.currentTimeMillis()
            val tx = TransactionEntity(
                id = newId(),
                type = "REVERSAL",
                categoryId = null,
                description = "Reversed ${loan.direction.lowercase()} loan · ${loan.personName}",
                transactionDate = now,
                currencyCode = loan.currencyCode,
                status = "POSTED",
                reversedTransactionId = loan.initialTransactionId,
                createdAt = now,
                updatedAt = now
            )

            // Post equal opposite legs for remaining exposure so account balance restores cleanly
            val entries = if (loan.direction == "BORROWED") {
                listOf(
                    LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_LIABILITY, debitMinor = remaining, creditMinor = 0L),
                    LedgerEntryEntity(newId(), tx.id, loan.accountId, debitMinor = 0L, creditMinor = remaining)
                )
            } else {
                listOf(
                    LedgerEntryEntity(newId(), tx.id, loan.accountId, debitMinor = remaining, creditMinor = 0L),
                    LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_LOAN_RECEIVABLE, debitMinor = 0L, creditMinor = remaining)
                )
            }

            assertBalanced(entries)
            db.ledgerDao().insertTransaction(tx)
            db.ledgerDao().insertLedgerEntries(entries)

            db.loanDao().updateLoan(
                loan.copy(
                    status = "REVERSED",
                    updatedAt = now,
                    syncStatus = "PENDING"
                )
            )

            logAudit(
                entityType = "LOAN",
                entityId = loan.id,
                action = "LOAN_REVERSAL",
                summary = "Reversed ${loan.direction.lowercase()} loan for ${loan.personName}",
                previousMinor = remaining,
                newMinor = 0L,
                differenceMinor = -remaining,
                reason = reason.ifBlank { "Loan reversed by user" }
            )
            enqueueSync("TRANSACTION", tx.id, "INSERT")
            enqueueSync("LOAN", loan.id, "UPDATE")
            tx
        }
    }

    override suspend fun deleteLoan(loanId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val loan = db.loanDao().getLoanById(loanId) ?: error("Loan not found")
            val payments = db.loanDao().getPaymentsForLoan(loan.id)
            val txIdsToDelete = linkedSetOf<String>()
            txIdsToDelete += loan.initialTransactionId
            payments.forEach { txIdsToDelete += it.transactionId }
            // Include any reversal transactions referencing initial or payment transactions
            val extraReversals = txIdsToDelete.flatMap { db.ledgerDao().getReversalsForTransaction(it) }
            extraReversals.forEach { txIdsToDelete += it.id }

            // Delete child payments first (RESTRICT FK on loans)
            db.loanDao().deletePaymentsForLoan(loan.id)
            db.loanDao().deleteLoanById(loan.id)

            // Delete all linked ledger entries and transactions to cleanly recalculate account balances
            for (txId in txIdsToDelete) {
                db.ledgerDao().deleteLedgerEntriesForTransaction(txId)
                db.ledgerDao().deleteTransactionById(txId)
                enqueueSync("TRANSACTION", txId, "DELETE")
            }

            logAudit(
                entityType = "LOAN",
                entityId = loan.id,
                action = "DELETE",
                summary = "Deleted ${loan.direction.lowercase()} loan for ${loan.personName}",
                previousMinor = loan.principalMinor,
                newMinor = 0L,
                differenceMinor = -loan.principalMinor
            )
            enqueueSync("LOAN", loan.id, "DELETE")
        }
    }

    override suspend fun updateLoanPayment(request: EditLoanPaymentRequest): Result<LoanPaymentEntity> = runCatching {
        require(request.principalAmountMinor > 0L) { "Principal payment must be positive" }
        require(request.interestAmountMinor >= 0L && request.feeAmountMinor >= 0L) { "Interest/fees cannot be negative" }
        db.withTransaction {
            val existing = db.loanDao().getPaymentById(request.paymentId) ?: error("Loan payment not found")
            val loan = db.loanDao().getLoanById(existing.loanId) ?: error("Loan not found")
            val account = db.accountDao().getAccountById(request.accountId) ?: error("Account not found")
            require(loan.currencyCode == account.currencyCode) {
                "Account currency must match loan currency (${loan.currencyCode})"
            }

            val otherPaid = db.loanDao().getPaymentsForLoan(loan.id)
                .filter { it.id != existing.id }
                .sumOf { it.principalAmountMinor }
            val maxAllowed = (loan.principalMinor - otherPaid).coerceAtLeast(0L)
            require(request.principalAmountMinor <= maxAllowed) {
                "Principal payment exceeds remaining loan principal"
            }

            val now = System.currentTimeMillis()
            val extraCharges = request.interestAmountMinor + request.feeAmountMinor
            val totalCash = request.principalAmountMinor + extraCharges
            val tx = db.ledgerDao().getTransactionById(existing.transactionId)

            val updatedEntries = mutableListOf<LedgerEntryEntity>()
            val targetTxId = tx?.id ?: existing.transactionId
            if (loan.direction == "BORROWED") {
                updatedEntries += LedgerEntryEntity(newId(), targetTxId, DailyHisabDatabase.SYS_LOAN_LIABILITY, debitMinor = request.principalAmountMinor, creditMinor = 0L)
                if (extraCharges > 0L) {
                    updatedEntries += LedgerEntryEntity(newId(), targetTxId, DailyHisabDatabase.SYS_EXPENSE_ACCOUNT, debitMinor = extraCharges, creditMinor = 0L)
                }
                updatedEntries += LedgerEntryEntity(newId(), targetTxId, account.id, debitMinor = 0L, creditMinor = totalCash)
            } else {
                updatedEntries += LedgerEntryEntity(newId(), targetTxId, account.id, debitMinor = totalCash, creditMinor = 0L)
                updatedEntries += LedgerEntryEntity(newId(), targetTxId, DailyHisabDatabase.SYS_LOAN_RECEIVABLE, debitMinor = 0L, creditMinor = request.principalAmountMinor)
                if (extraCharges > 0L) {
                    updatedEntries += LedgerEntryEntity(newId(), targetTxId, DailyHisabDatabase.SYS_INCOME_ACCOUNT, debitMinor = 0L, creditMinor = extraCharges)
                }
            }
            assertBalanced(updatedEntries)

            if (tx != null) {
                db.ledgerDao().deleteLedgerEntriesForTransaction(tx.id)
                db.ledgerDao().updateTransaction(
                    tx.copy(
                        transactionDate = request.paymentDate,
                        updatedAt = now,
                        version = tx.version + 1,
                        syncStatus = "PENDING"
                    )
                )
                db.ledgerDao().insertLedgerEntries(updatedEntries)
                enqueueSync("TRANSACTION", tx.id, "UPDATE")
            }

            val updatedPayment = existing.copy(
                principalAmountMinor = request.principalAmountMinor,
                interestAmountMinor = request.interestAmountMinor,
                feeAmountMinor = request.feeAmountMinor,
                accountId = account.id,
                paymentDate = request.paymentDate,
                notes = request.notes?.trim()?.ifEmpty { null }
            )
            db.loanDao().updateLoanPayment(updatedPayment)
            recomputeLoanStatus(loan.id)

            logAudit(
                entityType = "LOAN_PAYMENT",
                entityId = updatedPayment.id,
                action = "UPDATE",
                summary = "Edited loan payment for ${loan.personName}",
                previousMinor = existing.principalAmountMinor,
                newMinor = updatedPayment.principalAmountMinor,
                differenceMinor = updatedPayment.principalAmountMinor - existing.principalAmountMinor
            )
            updatedPayment
        }
    }

    override suspend fun reverseLoanPayment(paymentId: String, reason: String): Result<Unit> = runCatching {
        db.withTransaction {
            val payment = db.loanDao().getPaymentById(paymentId) ?: error("Loan payment not found")
            val loan = db.loanDao().getLoanById(payment.loanId) ?: error("Loan not found")
            val originalTx = db.ledgerDao().getTransactionById(payment.transactionId)

            if (originalTx != null && originalTx.status != "REVERSED") {
                val originalEntries = db.ledgerDao().getEntriesForTransaction(originalTx.id)
                if (originalEntries.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    val reversalTx = TransactionEntity(
                        id = newId(),
                        type = "REVERSAL",
                        categoryId = null,
                        description = "Reversed loan payment · ${loan.personName}",
                        transactionDate = now,
                        currencyCode = originalTx.currencyCode,
                        status = "POSTED",
                        reversedTransactionId = originalTx.id,
                        createdAt = now,
                        updatedAt = now
                    )
                    val reversalEntries = originalEntries.map { leg ->
                        LedgerEntryEntity(
                            id = newId(),
                            transactionId = reversalTx.id,
                            accountId = leg.accountId,
                            debitMinor = leg.creditMinor,
                            creditMinor = leg.debitMinor
                        )
                    }
                    assertBalanced(reversalEntries)
                    db.ledgerDao().updateTransaction(
                        originalTx.copy(status = "REVERSED", updatedAt = now, version = originalTx.version + 1, syncStatus = "PENDING")
                    )
                    db.ledgerDao().insertTransaction(reversalTx)
                    db.ledgerDao().insertLedgerEntries(reversalEntries)
                    enqueueSync("TRANSACTION", originalTx.id, "UPDATE")
                    enqueueSync("TRANSACTION", reversalTx.id, "INSERT")
                }
            }

            db.loanDao().deleteLoanPaymentById(payment.id)
            recomputeLoanStatus(loan.id)

            logAudit(
                entityType = "LOAN_PAYMENT",
                entityId = payment.id,
                action = "LOAN_PAYMENT_REVERSAL",
                summary = "Reversed loan payment for ${loan.personName}",
                previousMinor = payment.principalAmountMinor,
                newMinor = 0L,
                differenceMinor = -payment.principalAmountMinor,
                reason = reason.ifBlank { "Payment reversed by user" }
            )
        }
    }

    override suspend fun deleteLoanPayment(paymentId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val payment = db.loanDao().getPaymentById(paymentId) ?: error("Loan payment not found")
            val loan = db.loanDao().getLoanById(payment.loanId) ?: error("Loan not found")

            db.loanDao().deleteLoanPaymentById(payment.id)
            val reversals = db.ledgerDao().getReversalsForTransaction(payment.transactionId)
            for (rev in reversals) {
                db.ledgerDao().deleteLedgerEntriesForTransaction(rev.id)
                db.ledgerDao().deleteTransactionById(rev.id)
                enqueueSync("TRANSACTION", rev.id, "DELETE")
            }
            db.ledgerDao().deleteLedgerEntriesForTransaction(payment.transactionId)
            db.ledgerDao().deleteTransactionById(payment.transactionId)
            recomputeLoanStatus(loan.id)

            logAudit(
                entityType = "LOAN_PAYMENT",
                entityId = payment.id,
                action = "DELETE",
                summary = "Deleted loan payment for ${loan.personName}",
                previousMinor = payment.principalAmountMinor,
                newMinor = 0L,
                differenceMinor = -payment.principalAmountMinor
            )
            enqueueSync("TRANSACTION", payment.transactionId, "DELETE")
        }
    }

    private suspend fun recomputeLoanStatus(loanId: String) {
        val loan = db.loanDao().getLoanById(loanId) ?: return
        val now = System.currentTimeMillis()
        val paid = db.loanDao().getPaymentsForLoan(loanId).sumOf { it.principalAmountMinor }
        val newStatus = if (loan.status == "REVERSED") {
            "REVERSED"
        } else if (paid >= loan.principalMinor) {
            "SETTLED"
        } else {
            "ACTIVE"
        }
        db.loanDao().updateLoan(loan.copy(status = newStatus, updatedAt = now, syncStatus = "PENDING"))
        enqueueSync("LOAN", loan.id, "UPDATE")
    }

    override suspend fun adjustBalance(request: BalanceAdjustmentRequest): Result<TransactionEntity> = runCatching {
        require(request.reason.isNotBlank()) { "A reconciliation reason is mandatory for balance adjustments" }
        db.withTransaction {
            val account = db.accountDao().getAccountById(request.accountId) ?: error("Account not found")
            val entriesForAccount = db.ledgerDao().getEntriesForAccount(account.id)
            val currentBalanceMinor = account.openingBalanceMinor +
                entriesForAccount.sumOf { it.debitMinor - it.creditMinor }
            val diffMinor = request.actualBalanceMinor - currentBalanceMinor
            require(diffMinor != 0L) { "Actual balance matches recorded balance; no adjustment needed" }

            val absDiff = abs(diffMinor)
            val tx = buildTransaction(
                type = "BALANCE_ADJUSTMENT",
                categoryId = "cat_reconciliation",
                description = "Reconcile ${account.name}: ${request.reason.trim()}",
                transactionDate = request.transactionDate,
                currencyCode = account.currencyCode
            )
            val entries = if (diffMinor > 0L) {
                listOf(
                    LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = absDiff, creditMinor = 0L),
                    LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_EQUITY_RECONCILIATION, debitMinor = 0L, creditMinor = absDiff)
                )
            } else {
                listOf(
                    LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_EQUITY_RECONCILIATION, debitMinor = absDiff, creditMinor = 0L),
                    LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = 0L, creditMinor = absDiff)
                )
            }

            assertBalanced(entries)
            db.ledgerDao().insertTransaction(tx)
            db.ledgerDao().insertLedgerEntries(entries)
            logAudit(
                entityType = "ACCOUNT",
                entityId = account.id,
                action = "BALANCE_ADJUSTMENT",
                summary = "Adjusted ${account.name} (${account.currencyCode})",
                previousMinor = currentBalanceMinor,
                newMinor = request.actualBalanceMinor,
                differenceMinor = diffMinor,
                reason = request.reason.trim()
            )
            enqueueSync("TRANSACTION", tx.id, "INSERT")
            tx
        }
    }

    override suspend fun createCustodyPerson(
        name: String,
        contactRef: String?,
        currencyCode: String,
        notes: String?
    ): Result<CustodyPersonEntity> = runCatching {
        require(name.isNotBlank()) { "Person name is required" }
        val now = System.currentTimeMillis()
        val person = CustodyPersonEntity(
            id = newId(),
            name = name.trim(),
            contactReference = contactRef?.trim()?.ifEmpty { null },
            currencyCode = currencyCode,
            notes = notes?.trim()?.ifEmpty { null },
            createdAt = now,
            updatedAt = now
        )
        db.withTransaction {
            db.custodyDao().insertCustodyPerson(person)
            logAudit("CUSTODY_PERSON", person.id, "CREATE", "Added custody (Amanat) record for ${person.name}")
            enqueueSync("CUSTODY_PERSON", person.id, "INSERT")
        }
        person
    }

    override suspend fun updateCustodyPerson(
        personId: String,
        name: String,
        contactRef: String?,
        notes: String?
    ): Result<CustodyPersonEntity> = runCatching {
        val trimmedName = name.trim()
        require(trimmedName.isNotBlank()) { "Person name is required" }
        db.withTransaction {
            val existing = db.custodyDao().getCustodyPersonById(personId) ?: error("Custody person not found")
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                name = trimmedName,
                contactReference = contactRef?.trim()?.ifEmpty { null },
                notes = notes?.trim()?.ifEmpty { null },
                updatedAt = now,
                syncStatus = "PENDING"
            )
            db.custodyDao().updateCustodyPerson(updated)
            logAudit("CUSTODY_PERSON", updated.id, "UPDATE", "Updated custody (Amanat) record for ${updated.name}")
            enqueueSync("CUSTODY_PERSON", updated.id, "UPDATE")
            updated
        }
    }

    override suspend fun recordCustodyOperation(request: CustodyOperationRequest): Result<TransactionEntity> = runCatching {
        require(request.amountMinor > 0L) { "Custody amount must be positive" }
        db.withTransaction {
            val person = db.custodyDao().getCustodyPersonById(request.personId) ?: error("Custody person not found")
            val account = db.accountDao().getAccountById(request.accountId) ?: error("Account not found")
            require(person.currencyCode == account.currencyCode) {
                "Account currency must match custody currency (${person.currencyCode})"
            }

            val label = when (request.type) {
                "RECEIVED" -> "Custody received from ${person.name}"
                "RETURNED" -> "Custody returned to ${person.name}"
                "SPENT_FOR_OWNER" -> "Spent for ${person.name} (Custody)"
                "TEMPORARY_PERSONAL_USE" -> "Temp. personal use of ${person.name}'s custody"
                "REPLENISHED" -> "Replenished ${person.name}'s custody cash"
                "ADJUSTMENT" -> "Custody adjustment for ${person.name}"
                else -> error("Unsupported custody operation: ${request.type}")
            }

            val tx = buildTransaction(
                type = "CUSTODY",
                categoryId = null,
                description = if (request.notes.isNullOrBlank()) label else "$label · ${request.notes.trim()}",
                transactionDate = request.date,
                currencyCode = person.currencyCode
            )

            val entries = when (request.type) {
                "RECEIVED", "ADJUSTMENT" -> listOf(
                    LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = request.amountMinor, creditMinor = 0L),
                    LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_CUSTODY_LIABILITY, debitMinor = 0L, creditMinor = request.amountMinor)
                )
                "RETURNED", "SPENT_FOR_OWNER" -> listOf(
                    LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_CUSTODY_LIABILITY, debitMinor = request.amountMinor, creditMinor = 0L),
                    LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = 0L, creditMinor = request.amountMinor)
                )
                "TEMPORARY_PERSONAL_USE" -> listOf(
                    LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_CUSTODY_PERSONAL_USE, debitMinor = request.amountMinor, creditMinor = 0L),
                    LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = 0L, creditMinor = request.amountMinor)
                )
                "REPLENISHED" -> listOf(
                    LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = request.amountMinor, creditMinor = 0L),
                    LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_CUSTODY_PERSONAL_USE, debitMinor = 0L, creditMinor = request.amountMinor)
                )
                else -> error("Unsupported custody operation")
            }

            postBalancedTransaction(tx, entries, "CUSTODY_${request.type}", label)

            val custodyTx = CustodyTransactionEntity(
                id = newId(),
                personId = person.id,
                type = request.type,
                amountMinor = request.amountMinor,
                accountId = account.id,
                transactionId = tx.id,
                date = request.date,
                notes = request.notes?.trim()?.ifEmpty { null },
                createdAt = System.currentTimeMillis()
            )
            db.custodyDao().insertCustodyTransaction(custodyTx)
            enqueueSync("CUSTODY_TX", custodyTx.id, "INSERT")
            tx
        }
    }

    override suspend fun createSavingsGoal(
        name: String,
        targetMinor: Long,
        currencyCode: String
    ): Result<SavingsGoalEntity> = runCatching {
        require(name.isNotBlank()) { "Goal name is required" }
        require(targetMinor > 0L) { "Target amount must be positive" }
        val now = System.currentTimeMillis()
        val goal = SavingsGoalEntity(
            id = newId(),
            name = name.trim(),
            targetMinor = targetMinor,
            currencyCode = currencyCode,
            status = "ACTIVE",
            createdAt = now,
            updatedAt = now
        )
        db.withTransaction {
            db.savingsBudgetDao().insertSavingsGoal(goal)
            logAudit("SAVINGS_GOAL", goal.id, "CREATE", "Created savings goal ${goal.name}", newMinor = targetMinor)
            enqueueSync("SAVINGS_GOAL", goal.id, "INSERT")
        }
        goal
    }

    override suspend fun updateSavingsGoal(goalId: String, name: String, targetMinor: Long): Result<SavingsGoalEntity> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotBlank()) { "Goal name is required" }
        require(targetMinor > 0L) { "Target amount must be positive" }
        db.withTransaction {
            val existing = db.savingsBudgetDao().getSavingsGoalById(goalId) ?: error("Savings goal not found")
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                name = trimmed,
                targetMinor = targetMinor,
                updatedAt = now,
                syncStatus = "PENDING"
            )
            db.savingsBudgetDao().updateSavingsGoal(updated)
            logAudit(
                entityType = "SAVINGS_GOAL",
                entityId = updated.id,
                action = "UPDATE",
                summary = "Edited savings goal '${updated.name}'",
                previousMinor = existing.targetMinor,
                newMinor = updated.targetMinor,
                differenceMinor = updated.targetMinor - existing.targetMinor
            )
            enqueueSync("SAVINGS_GOAL", updated.id, "UPDATE")
            updated
        }
    }

    override suspend fun deleteSavingsGoal(goalId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val existing = db.savingsBudgetDao().getSavingsGoalById(goalId) ?: error("Savings goal not found")
            db.savingsBudgetDao().deleteSavingsGoal(goalId)
            logAudit(
                entityType = "SAVINGS_GOAL",
                entityId = goalId,
                action = "DELETE",
                summary = "Deleted savings goal '${existing.name}'",
                previousMinor = existing.targetMinor,
                newMinor = 0L
            )
            enqueueSync("SAVINGS_GOAL", goalId, "DELETE")
        }
    }

    override suspend fun recordGoalAllocation(request: GoalAllocationRequest): Result<GoalAllocationEntity> = runCatching {
        require(request.amountMinor > 0L) { "Allocation amount must be positive" }
        require(request.allocationType == "ALLOCATE" || request.allocationType == "RELEASE") {
            "Allocation type must be ALLOCATE or RELEASE"
        }
        db.withTransaction {
            val existing = db.savingsBudgetDao().getAllGoalAllocations().filter { it.goalId == request.goalId }
            val currentAllocated = existing.sumOf {
                if (it.allocationType == "ALLOCATE") it.amountMinor else -it.amountMinor
            }
            if (request.allocationType == "RELEASE") {
                require(request.amountMinor <= currentAllocated) {
                    "Cannot release more than currently reserved for this goal"
                }
            }
            val now = System.currentTimeMillis()
            val allocation = GoalAllocationEntity(
                id = newId(),
                goalId = request.goalId,
                accountId = request.accountId,
                amountMinor = request.amountMinor,
                allocationType = request.allocationType,
                note = request.note?.trim()?.ifEmpty { null },
                createdAt = now
            )
            db.savingsBudgetDao().insertGoalAllocation(allocation)
            db.savingsBudgetDao().getSavingsGoalById(request.goalId)?.let { goal ->
                db.savingsBudgetDao().updateSavingsGoal(goal.copy(updatedAt = now, syncStatus = "PENDING"))
            }
            logAudit(
                entityType = "GOAL_ALLOCATION",
                entityId = allocation.id,
                action = request.allocationType,
                summary = if (request.allocationType == "ALLOCATE") "Reserved funds for goal" else "Released virtual reservation",
                previousMinor = currentAllocated,
                newMinor = if (request.allocationType == "ALLOCATE") currentAllocated + request.amountMinor else currentAllocated - request.amountMinor,
                differenceMinor = if (request.allocationType == "ALLOCATE") request.amountMinor else -request.amountMinor
            )
            enqueueSync("SAVINGS_GOAL", request.goalId, "UPDATE")
            allocation
        }
    }

    override suspend fun updateGoalAllocation(request: EditGoalAllocationRequest): Result<GoalAllocationEntity> = runCatching {
        require(request.amountMinor > 0L) { "Allocation amount must be positive" }
        require(request.allocationType == "ALLOCATE" || request.allocationType == "RELEASE") {
            "Allocation type must be ALLOCATE or RELEASE"
        }
        db.withTransaction {
            val existing = db.savingsBudgetDao().getGoalAllocationById(request.allocationId) ?: error("Allocation not found")
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                accountId = request.accountId,
                amountMinor = request.amountMinor,
                allocationType = request.allocationType,
                note = request.note?.trim()?.ifEmpty { null }
            )
            db.savingsBudgetDao().updateGoalAllocation(updated)
            db.savingsBudgetDao().getSavingsGoalById(existing.goalId)?.let { goal ->
                db.savingsBudgetDao().updateSavingsGoal(goal.copy(updatedAt = now, syncStatus = "PENDING"))
            }
            logAudit(
                entityType = "GOAL_ALLOCATION",
                entityId = updated.id,
                action = "UPDATE",
                summary = "Edited goal reservation",
                previousMinor = existing.amountMinor,
                newMinor = updated.amountMinor,
                differenceMinor = updated.amountMinor - existing.amountMinor
            )
            enqueueSync("SAVINGS_GOAL", existing.goalId, "UPDATE")
            updated
        }
    }

    override suspend fun deleteGoalAllocation(allocationId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val existing = db.savingsBudgetDao().getGoalAllocationById(allocationId) ?: error("Allocation not found")
            val now = System.currentTimeMillis()
            db.savingsBudgetDao().deleteGoalAllocationById(allocationId)
            db.savingsBudgetDao().getSavingsGoalById(existing.goalId)?.let { goal ->
                db.savingsBudgetDao().updateSavingsGoal(goal.copy(updatedAt = now, syncStatus = "PENDING"))
            }
            logAudit(
                entityType = "GOAL_ALLOCATION",
                entityId = allocationId,
                action = "DELETE",
                summary = "Deleted goal reservation",
                previousMinor = existing.amountMinor,
                newMinor = 0L
            )
            enqueueSync("SAVINGS_GOAL", existing.goalId, "UPDATE")
        }
    }

    override suspend fun addBudget(categoryId: String, amountMinor: Long, currencyCode: String): Result<com.example.core.database.BudgetEntity> = runCatching {
        require(amountMinor > 0L) { "Budget limit must be positive" }
        val now = System.currentTimeMillis()
        val budget = com.example.core.database.BudgetEntity(
            id = newId(),
            categoryId = categoryId,
            amountMinor = amountMinor,
            currencyCode = currencyCode,
            period = "MONTHLY",
            createdAt = now,
            updatedAt = now
        )
        db.withTransaction {
            db.savingsBudgetDao().insertBudget(budget)
            logAudit("BUDGET", budget.id, "CREATE", "Added monthly budget", newMinor = amountMinor)
            enqueueSync("BUDGET", budget.id, "INSERT")
        }
        budget
    }

    override suspend fun updateBudget(budgetId: String, categoryId: String, amountMinor: Long): Result<com.example.core.database.BudgetEntity> = runCatching {
        require(amountMinor > 0L) { "Budget limit must be positive" }
        db.withTransaction {
            val existing = db.savingsBudgetDao().getBudgetById(budgetId) ?: error("Budget not found")
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                categoryId = categoryId,
                amountMinor = amountMinor,
                updatedAt = now,
                syncStatus = "PENDING"
            )
            db.savingsBudgetDao().updateBudget(updated)
            logAudit(
                entityType = "BUDGET",
                entityId = updated.id,
                action = "UPDATE",
                summary = "Edited monthly budget",
                previousMinor = existing.amountMinor,
                newMinor = updated.amountMinor,
                differenceMinor = updated.amountMinor - existing.amountMinor
            )
            enqueueSync("BUDGET", updated.id, "UPDATE")
            updated
        }
    }

    override suspend fun deleteBudget(budgetId: String): Result<Unit> = runCatching {
        db.withTransaction {
            val existing = db.savingsBudgetDao().getBudgetById(budgetId)
            db.savingsBudgetDao().deleteBudget(budgetId)
            logAudit(
                entityType = "BUDGET",
                entityId = budgetId,
                action = "DELETE",
                summary = "Deleted monthly budget",
                previousMinor = existing?.amountMinor,
                newMinor = 0L
            )
            enqueueSync("BUDGET", budgetId, "DELETE")
        }
    }

    override suspend fun reverseTransaction(transactionId: String, reason: String): Result<TransactionEntity> = runCatching {
        db.withTransaction {
            val original = db.ledgerDao().getTransactionById(transactionId) ?: error("Transaction not found")
            require(original.status != "REVERSED") { "Transaction is already reversed" }
            require(original.type != "REVERSAL") { "Cannot reverse a reversal entry" }
            val originalEntries = db.ledgerDao().getEntriesForTransaction(original.id)
            require(originalEntries.isNotEmpty()) { "No ledger entries found for transaction" }

            val now = System.currentTimeMillis()
            val reversalTx = TransactionEntity(
                id = newId(),
                type = "REVERSAL",
                categoryId = original.categoryId,
                description = "Reversal: ${original.description ?: original.type}",
                transactionDate = now,
                currencyCode = original.currencyCode,
                status = "POSTED",
                reversedTransactionId = original.id,
                createdAt = now,
                updatedAt = now
            )
            // Swap debit and credit on every leg to nullify original effect
            val reversalEntries = originalEntries.map { leg ->
                LedgerEntryEntity(
                    id = newId(),
                    transactionId = reversalTx.id,
                    accountId = leg.accountId,
                    debitMinor = leg.creditMinor,
                    creditMinor = leg.debitMinor
                )
            }
            assertBalanced(reversalEntries)
            db.ledgerDao().updateTransaction(
                original.copy(status = "REVERSED", updatedAt = now, version = original.version + 1)
            )
            db.ledgerDao().insertTransaction(reversalTx)
            db.ledgerDao().insertLedgerEntries(reversalEntries)
            logAudit(
                entityType = "TRANSACTION",
                entityId = original.id,
                action = "REVERSAL",
                summary = "Reversed ${original.type} (${original.description.orEmpty()})",
                reason = reason.ifBlank { "User requested reversal" }
            )
            enqueueSync("TRANSACTION", reversalTx.id, "INSERT")
            reversalTx
        }
    }

    override suspend fun createRecurringRule(request: RecurringRuleRequest): Result<RecurringRuleEntity> = runCatching {
        require(request.title.isNotBlank()) { "Recurring rule title cannot be empty" }
        require(request.amountMinor > 0L) { "Amount must be positive" }
        require(request.type == "INCOME" || request.type == "EXPENSE") { "Type must be INCOME or EXPENSE" }
        require(request.frequency == "DAILY" || request.frequency == "WEEKLY" || request.frequency == "MONTHLY") {
            "Frequency must be DAILY, WEEKLY, or MONTHLY"
        }
        val now = System.currentTimeMillis()
        val rule = RecurringRuleEntity(
            id = newId(),
            type = request.type,
            title = request.title.trim(),
            amountMinor = request.amountMinor,
            accountId = request.accountId,
            categoryId = request.categoryId,
            frequency = request.frequency,
            nextDate = request.nextDate,
            isActive = true,
            createdAt = now
        )
        db.withTransaction {
            db.governanceDao().insertRecurringRule(rule)
            logAudit("RECURRING_RULE", rule.id, "CREATE", "Created ${rule.frequency} ${rule.type} rule '${rule.title}'", newMinor = rule.amountMinor)
            enqueueSync("RECURRING_RULE", rule.id, "INSERT")
        }
        rule
    }

    override suspend fun setRecurringRuleActive(id: String, isActive: Boolean) {
        db.governanceDao().setRecurringRuleActive(id, isActive)
    }

    override suspend fun deleteRecurringRule(id: String) {
        db.governanceDao().deleteRecurringRule(id)
    }

    override suspend fun processDueRecurringRules(now: Long): Result<Int> = runCatching {
        var totalPosted = 0
        db.withTransaction {
            val dueRules = db.governanceDao().getDueRecurringRules(now)
            for (rule in dueRules) {
                val account = db.accountDao().getAccountById(rule.accountId) ?: continue
                var scheduledAt = rule.nextDate
                var catchUpCount = 0
                while (scheduledAt <= now && catchUpCount < 12) {
                    val tx = buildTransaction(
                        type = rule.type,
                        categoryId = rule.categoryId ?: if (rule.type == "INCOME") "cat_salary" else "cat_utilities",
                        description = "${rule.title} (${rule.frequency})",
                        transactionDate = scheduledAt,
                        currencyCode = account.currencyCode
                    )
                    val entries = if (rule.type == "INCOME") {
                        listOf(
                            LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = rule.amountMinor, creditMinor = 0L),
                            LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_INCOME_ACCOUNT, debitMinor = 0L, creditMinor = rule.amountMinor)
                        )
                    } else {
                        listOf(
                            LedgerEntryEntity(newId(), tx.id, DailyHisabDatabase.SYS_EXPENSE_ACCOUNT, debitMinor = rule.amountMinor, creditMinor = 0L),
                            LedgerEntryEntity(newId(), tx.id, account.id, debitMinor = 0L, creditMinor = rule.amountMinor)
                        )
                    }
                    postBalancedTransaction(tx, entries, "RECURRING_${rule.type}", "Auto-posted recurring '${rule.title}'")
                    totalPosted++
                    catchUpCount++
                    scheduledAt = advanceRecurringDate(scheduledAt, rule.frequency)
                }
                if (catchUpCount > 0) {
                    db.governanceDao().updateRecurringRule(rule.copy(nextDate = scheduledAt))
                }
            }
        }
        totalPosted
    }

    override suspend fun resetAccountData(baseCurrency: String): Result<Unit> = runCatching {
        ensureSeeded(baseCurrency)
        db.withTransaction {
            // Respect all FK constraints: child tables first
            db.loanDao().deleteAllLoanPayments()
            db.loanDao().deleteAllLoans()
            db.custodyDao().deleteAllCustodyTransactions()
            db.custodyDao().deleteAllCustodyPeople()
            db.savingsBudgetDao().deleteAllGoalAllocations()
            db.savingsBudgetDao().deleteAllSavingsGoals()
            db.savingsBudgetDao().deleteAllBudgets()
            db.ledgerDao().deleteAllAttachments()
            db.ledgerDao().deleteAllLedgerEntries()
            db.ledgerDao().deleteAllTransactions()
            db.governanceDao().deleteAllReminders()
            db.governanceDao().deleteAllRecurringRules()
            db.governanceDao().deleteAllSyncQueue()
            db.accountDao().deleteAllUserAccounts()

            val now = System.currentTimeMillis()
            val cashAccount = AccountEntity(
                id = newId(),
                name = "Cash",
                accountType = "ASSET",
                subtype = "CASH",
                currencyCode = baseCurrency,
                openingBalanceMinor = 0L,
                isSystemAccount = false,
                createdAt = now,
                updatedAt = now
            )
            val digitalAccount = AccountEntity(
                id = newId(),
                name = "Bank / Easypaisa",
                accountType = "ASSET",
                subtype = "BANK",
                currencyCode = baseCurrency,
                openingBalanceMinor = 0L,
                isSystemAccount = false,
                createdAt = now + 1,
                updatedAt = now + 1
            )
            db.accountDao().insertAccount(cashAccount)
            db.accountDao().insertAccount(digitalAccount)

            logAudit(
                entityType = "ACCOUNT_DATA",
                entityId = "reset",
                action = "RESET_ACCOUNT_DATA",
                summary = "Reset all financial data and recreated clean default accounts ($baseCurrency)"
            )
        }
    }

    override suspend fun wipeLocalDataForAccountDeletion(): Result<Unit> = runCatching {
        db.withTransaction {
            db.loanDao().deleteAllLoanPayments()
            db.loanDao().deleteAllLoans()
            db.custodyDao().deleteAllCustodyTransactions()
            db.custodyDao().deleteAllCustodyPeople()
            db.savingsBudgetDao().deleteAllGoalAllocations()
            db.savingsBudgetDao().deleteAllSavingsGoals()
            db.savingsBudgetDao().deleteAllBudgets()
            db.ledgerDao().deleteAllAttachments()
            db.ledgerDao().deleteAllLedgerEntries()
            db.ledgerDao().deleteAllTransactions()
            db.governanceDao().deleteAllReminders()
            db.governanceDao().deleteAllRecurringRules()
            db.governanceDao().deleteAllSyncQueue()
            db.governanceDao().deleteAllBackupRecords()
            db.governanceDao().deleteAllAuditLogs()
            db.accountDao().deleteAllUserAccounts()
            db.userDao().deleteAll()
        }
    }

    private suspend fun attachReceiptIfPresent(transactionId: String, localPath: String?) {
        if (localPath.isNullOrBlank()) return
        db.ledgerDao().insertAttachment(
            TransactionAttachmentEntity(
                id = newId(),
                transactionId = transactionId,
                filePath = localPath,
                mimeType = "image/jpeg",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private fun buildTransaction(
        type: String,
        categoryId: String?,
        description: String,
        transactionDate: Long,
        currencyCode: String
    ): TransactionEntity {
        val now = System.currentTimeMillis()
        return TransactionEntity(
            id = newId(),
            type = type,
            categoryId = categoryId,
            description = description,
            transactionDate = transactionDate,
            currencyCode = currencyCode,
            status = "POSTED",
            createdAt = now,
            updatedAt = now
        )
    }

    private fun assertBalanced(entries: List<LedgerEntryEntity>) {
        require(entries.size >= 2) { "Double-entry transaction must contain at least 2 ledger entries" }
        val totalDebit = entries.sumOf { it.debitMinor }
        val totalCredit = entries.sumOf { it.creditMinor }
        require(totalDebit > 0L && totalDebit == totalCredit) {
            "Unbalanced transaction rejected: sum(debits)=$totalDebit != sum(credits)=$totalCredit"
        }
    }

    private suspend fun postBalancedTransaction(
        tx: TransactionEntity,
        entries: List<LedgerEntryEntity>,
        auditAction: String,
        auditSummary: String
    ) {
        assertBalanced(entries)
        db.ledgerDao().insertTransaction(tx)
        db.ledgerDao().insertLedgerEntries(entries)
        logAudit(
            entityType = "TRANSACTION",
            entityId = tx.id,
            action = auditAction,
            summary = auditSummary,
            newMinor = entries.sumOf { it.debitMinor }
        )
        enqueueSync("TRANSACTION", tx.id, "INSERT")
    }

    private suspend fun logAudit(
        entityType: String,
        entityId: String,
        action: String,
        summary: String,
        previousMinor: Long? = null,
        newMinor: Long? = null,
        differenceMinor: Long? = null,
        reason: String? = null
    ) {
        db.governanceDao().insertAuditLog(
            AuditLogEntity(
                id = newId(),
                entityType = entityType,
                entityId = entityId,
                action = action,
                summary = summary,
                previousMinor = previousMinor,
                newMinor = newMinor,
                differenceMinor = differenceMinor,
                reason = reason,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun enqueueSync(entityType: String, entityId: String, operation: String) {
        db.governanceDao().insertSyncEvent(
            SyncQueueEntity(
                id = newId(),
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                syncStatus = "LOCAL_QUEUED",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    companion object {
        fun computeConvertedMinor(amountMinor: Long, exchangeRate: Double): Long {
            return (amountMinor.toDouble() * exchangeRate).roundToLong()
        }

        fun advanceRecurringDate(fromMillis: Long, frequency: String): Long {
            val cal = Calendar.getInstance().apply { timeInMillis = fromMillis }
            when (frequency) {
                "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
                "WEEKLY" -> cal.add(Calendar.DAY_OF_YEAR, 7)
                "MONTHLY" -> cal.add(Calendar.MONTH, 1)
                else -> cal.add(Calendar.MONTH, 1)
            }
            return cal.timeInMillis
        }
    }
}
