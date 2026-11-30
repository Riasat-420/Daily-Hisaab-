package com.example.data.repository

import com.example.core.database.AuditLogEntity
import com.example.core.database.BackupRecordEntity
import com.example.core.database.BudgetEntity
import com.example.core.database.CategoryEntity
import com.example.core.database.CurrencyEntity
import com.example.core.database.DailyHisabDatabase
import com.example.core.database.RecurringRuleEntity
import com.example.core.database.ReminderEntity
import com.example.core.database.SyncQueueEntity
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.BudgetSummary
import com.example.core.financialengine.CategoryBreakdownItem
import com.example.core.financialengine.CurrencyTotals
import com.example.core.financialengine.CustodyPersonSummary
import com.example.core.financialengine.FinancialReportSummary
import com.example.core.financialengine.LedgerEntryDetail
import com.example.core.financialengine.LoanSummary
import com.example.core.financialengine.MonthlyCashflowPoint
import com.example.core.financialengine.SavingsGoalSummary
import com.example.core.financialengine.TransactionWithDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class DailyHisabRepository(
    private val db: DailyHisabDatabase
) {
    val currencies: Flow<List<CurrencyEntity>> = db.coreConfigDao().observeCurrencies()
    val categories: Flow<List<CategoryEntity>> = db.coreConfigDao().observeCategories()
    val reminders: Flow<List<ReminderEntity>> = db.governanceDao().observeReminders()
    val recurringRules: Flow<List<RecurringRuleEntity>> = db.governanceDao().observeRecurringRules()
    val auditLogs: Flow<List<AuditLogEntity>> = db.governanceDao().observeAuditLogs()
    val syncQueue: Flow<List<SyncQueueEntity>> = db.governanceDao().observeSyncQueue()
    val backupRecords: Flow<List<BackupRecordEntity>> = db.governanceDao().observeBackupRecords()

    /**
     * Derives actual ledger balances, virtual goal reservations, and available personal balances
     * for every user-facing account.
     */
    val accountSummaries: Flow<List<AccountSummary>> = combine(
        db.accountDao().observeUserAccounts(),
        db.ledgerDao().observeAllLedgerEntries(),
        db.savingsBudgetDao().observeGoalAllocations()
    ) { accounts, entries, allocations ->
        val deltaByAccount = entries.groupBy { it.accountId }
            .mapValues { (_, list) -> list.sumOf { it.debitMinor - it.creditMinor } }

        val reservedByAccount = allocations.groupBy { it.accountId }
            .mapValues { (_, list) ->
                list.sumOf { if (it.allocationType == "ALLOCATE") it.amountMinor else -it.amountMinor }
                    .coerceAtLeast(0L)
            }

        accounts.map { account ->
            val actual = account.openingBalanceMinor + (deltaByAccount[account.id] ?: 0L)
            val reserved = reservedByAccount[account.id] ?: 0L
            AccountSummary(
                account = account,
                actualBalanceMinor = actual,
                reservedForGoalsMinor = reserved,
                availablePersonalMinor = actual - reserved
            )
        }
    }

    val archivedAccounts: Flow<List<AccountSummary>> = combine(
        db.accountDao().observeArchivedAccounts(),
        db.ledgerDao().observeAllLedgerEntries(),
        db.savingsBudgetDao().observeGoalAllocations()
    ) { accounts, entries, allocations ->
        val deltaByAccount = entries.groupBy { it.accountId }
            .mapValues { (_, list) -> list.sumOf { it.debitMinor - it.creditMinor } }

        val reservedByAccount = allocations.groupBy { it.accountId }
            .mapValues { (_, list) ->
                list.sumOf { if (it.allocationType == "ALLOCATE") it.amountMinor else -it.amountMinor }
                    .coerceAtLeast(0L)
            }

        accounts.map { account ->
            val actual = account.openingBalanceMinor + (deltaByAccount[account.id] ?: 0L)
            val reserved = reservedByAccount[account.id] ?: 0L
            AccountSummary(
                account = account,
                actualBalanceMinor = actual,
                reservedForGoalsMinor = reserved,
                availablePersonalMinor = actual - reserved
            )
        }
    }

    /**
     * Full double-entry transaction feed with debit/credit legs, receipt attachments, and balance verification.
     */
    val transactionsWithDetails: Flow<List<TransactionWithDetails>> = combine(
        db.ledgerDao().observeTransactions(),
        db.ledgerDao().observeAllLedgerEntries(),
        db.accountDao().observeAllAccounts(),
        db.coreConfigDao().observeCategories(),
        db.ledgerDao().observeAllAttachments()
    ) { transactions, entries, accounts, categories, attachments ->
        val accountMap = accounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }
        val entriesByTx = entries.groupBy { it.transactionId }
        val attachmentsByTx = attachments.groupBy { it.transactionId }

        transactions.map { tx ->
            val txEntries = entriesByTx[tx.id].orEmpty()
            val details = txEntries.map { e ->
                val acc = accountMap[e.accountId]
                LedgerEntryDetail(
                    entry = e,
                    accountName = acc?.name ?: e.accountId,
                    isSystemAccount = acc?.isSystemAccount ?: true
                )
            }
            val totalDebit = txEntries.sumOf { it.debitMinor }
            val totalCredit = txEntries.sumOf { it.creditMinor }
            val userLegs = details.filter { !it.isSystemAccount }
            val primaryAccount = userLegs.firstOrNull()?.accountName
                ?: details.firstOrNull()?.accountName.orEmpty()
            val secondaryAccount = userLegs.getOrNull(1)?.accountName

            TransactionWithDetails(
                transaction = tx,
                entries = details,
                primaryAmountMinor = totalDebit,
                primaryAccountName = primaryAccount,
                secondaryAccountName = secondaryAccount,
                category = tx.categoryId?.let { categoryMap[it] },
                isBalanced = totalDebit > 0L && totalDebit == totalCredit,
                attachments = attachmentsByTx[tx.id].orEmpty()
            )
        }
    }

    /**
     * Loans with remaining principal strictly derived from posted loan_payments.
     */
    val loanSummaries: Flow<List<LoanSummary>> = combine(
        db.loanDao().observeLoans(),
        db.loanDao().observeAllLoanPayments()
    ) { loans, payments ->
        val byLoan = payments.groupBy { it.loanId }
        loans.map { loan ->
            val loanPayments = byLoan[loan.id].orEmpty()
            val paidPrincipal = loanPayments.sumOf { it.principalAmountMinor }
            val paidExtras = loanPayments.sumOf { it.interestAmountMinor + it.feeAmountMinor }
            val remaining = (loan.principalMinor - paidPrincipal).coerceAtLeast(0L)
            LoanSummary(
                loan = loan,
                paidPrincipalMinor = paidPrincipal,
                paidInterestAndFeesMinor = paidExtras,
                remainingPrincipalMinor = remaining,
                payments = loanPayments
            )
        }
    }

    /**
     * Custody (Amanat) people with distinct Liability, Physically Held, Personal Use, and Spent for Owner.
     */
    val custodySummaries: Flow<List<CustodyPersonSummary>> = combine(
        db.custodyDao().observeCustodyPeople(),
        db.custodyDao().observeCustodyTransactions()
    ) { people, txs ->
        val byPerson = txs.groupBy { it.personId }
        people.map { person ->
            val personTxs = byPerson[person.id].orEmpty()
            var received = 0L
            var returned = 0L
            var spentForOwner = 0L
            var tempUse = 0L
            var replenished = 0L
            var adjustment = 0L

            personTxs.forEach { t ->
                when (t.type) {
                    "RECEIVED" -> received += t.amountMinor
                    "RETURNED" -> returned += t.amountMinor
                    "SPENT_FOR_OWNER" -> spentForOwner += t.amountMinor
                    "TEMPORARY_PERSONAL_USE" -> tempUse += t.amountMinor
                    "REPLENISHED" -> replenished += t.amountMinor
                    "ADJUSTMENT" -> adjustment += t.amountMinor
                }
            }

            val liability = (received - returned - spentForOwner + adjustment).coerceAtLeast(0L)
            val personalUse = (tempUse - replenished).coerceAtLeast(0L)
            val physicallyHeld = (liability - personalUse).coerceAtLeast(0L)

            CustodyPersonSummary(
                person = person,
                custodyLiabilityMinor = liability,
                physicallyHeldMinor = physicallyHeld,
                temporaryPersonalUseMinor = personalUse,
                spentForOwnerMinor = spentForOwner,
                transactions = personTxs
            )
        }
    }

    /**
     * Savings goals with derived virtual reservations.
     */
    val savingsGoalSummaries: Flow<List<SavingsGoalSummary>> = combine(
        db.savingsBudgetDao().observeSavingsGoals(),
        db.savingsBudgetDao().observeGoalAllocations()
    ) { goals, allocations ->
        val byGoal = allocations.groupBy { it.goalId }
        goals.map { goal ->
            val allocated = byGoal[goal.id].orEmpty().sumOf {
                if (it.allocationType == "ALLOCATE") it.amountMinor else -it.amountMinor
            }.coerceAtLeast(0L)
            val progress = if (goal.targetMinor > 0L) {
                (allocated.toFloat() / goal.targetMinor.toFloat()).coerceIn(0f, 1f)
            } else 0f
            SavingsGoalSummary(goal = goal, allocatedMinor = allocated, progressFraction = progress)
        }
    }

    /**
     * Budgets paired with live current-month posted expense spend per category & currency.
     */
    val budgetSummaries: Flow<List<BudgetSummary>> = combine(
        db.savingsBudgetDao().observeBudgets(),
        transactionsWithDetails
    ) { budgets, txs ->
        val monthStart = startOfCurrentMonthMillis()
        val monthlyExpenses = txs.filter {
            it.transaction.type == "EXPENSE" &&
                it.transaction.status == "POSTED" &&
                it.transaction.transactionDate >= monthStart
        }

        budgets.map { budget ->
            val spent = monthlyExpenses
                .filter {
                    it.transaction.categoryId == budget.categoryId &&
                        it.transaction.currencyCode == budget.currencyCode
                }
                .sumOf { it.primaryAmountMinor }
            val remaining = budget.amountMinor - spent
            val fraction = if (budget.amountMinor > 0L) {
                (spent.toFloat() / budget.amountMinor.toFloat()).coerceIn(0f, 1.5f)
            } else 0f
            BudgetSummary(
                budget = budget,
                categoryId = budget.categoryId,
                spentMinor = spent,
                remainingMinor = remaining,
                progressFraction = fraction.coerceIn(0f, 1f),
                isOverBudget = spent > budget.amountMinor
            )
        }
    }

    /**
     * Multi-currency-safe dashboard totals for the active base currency (never mixes currencies).
     * Automatically falls back to the first available account currency if no accounts exist in the selected base currency.
     */
    fun observeDashboardTotals(currencyCodeFlow: Flow<String>): Flow<CurrencyTotals> = combine(
        currencyCodeFlow,
        accountSummaries,
        custodySummaries,
        transactionsWithDetails
    ) { currency, accounts, custodies, txs ->
        val availableCurrencies = accounts.map { it.account.currencyCode }.distinct()
        val effectiveCurrency = when {
            accounts.any { it.account.currencyCode == currency } -> currency
            availableCurrencies.isNotEmpty() -> availableCurrencies.first()
            else -> currency
        }

        val currencyAccounts = accounts.filter { it.account.currencyCode == effectiveCurrency }
        val totalActual = currencyAccounts.sumOf { it.actualBalanceMinor }
        val totalReserved = currencyAccounts.sumOf { it.reservedForGoalsMinor }

        val currencyCustodies = custodies.filter { it.person.currencyCode == effectiveCurrency }
        val totalCustodyHeld = currencyCustodies.sumOf { it.physicallyHeldMinor }
        val totalCustodyPersonalUse = currencyCustodies.sumOf { it.temporaryPersonalUseMinor }

        val availablePersonal = totalActual - totalReserved - totalCustodyHeld

        val postedCurrencyTxs = txs.filter {
            it.transaction.currencyCode == effectiveCurrency &&
                it.transaction.status == "POSTED"
        }
        val monthStart = startOfCurrentMonthMillis()
        val monthlyTxs = postedCurrencyTxs.filter { it.transaction.transactionDate >= monthStart }
        val monthlyIncome = monthlyTxs.filter { it.transaction.type == "INCOME" }.sumOf { it.primaryAmountMinor }
        val monthlyExpense = monthlyTxs.filter { it.transaction.type == "EXPENSE" }.sumOf { it.primaryAmountMinor }
        val allTimeIncome = postedCurrencyTxs.filter { it.transaction.type == "INCOME" }.sumOf { it.primaryAmountMinor }
        val allTimeExpense = postedCurrencyTxs.filter { it.transaction.type == "EXPENSE" }.sumOf { it.primaryAmountMinor }

        CurrencyTotals(
            currencyCode = effectiveCurrency,
            totalActualCashMinor = totalActual,
            totalReservedForGoalsMinor = totalReserved,
            totalCustodyPhysicallyHeldMinor = totalCustodyHeld,
            totalCustodyPersonalUseMinor = totalCustodyPersonalUse,
            availablePersonalMinor = availablePersonal,
            monthlyIncomeMinor = monthlyIncome,
            monthlyExpenseMinor = monthlyExpense,
            allTimeIncomeMinor = allTimeIncome,
            allTimeExpenseMinor = allTimeExpense,
            availableCurrencies = availableCurrencies
        )
    }

    /**
     * Financial report analytics for the active currency (6-month trend + expense category breakdown).
     */
    fun observeReportSummary(currencyCodeFlow: Flow<String>): Flow<FinancialReportSummary> = combine(
        currencyCodeFlow,
        accountSummaries,
        transactionsWithDetails,
        loanSummaries,
        custodySummaries
    ) { currency, accounts, txs, loans, custodies ->
        val effectiveCurrency = when {
            accounts.any { it.account.currencyCode == currency } -> currency
            accounts.isNotEmpty() -> accounts.first().account.currencyCode
            else -> currency
        }
        val postedCurrencyTxs = txs.filter {
            it.transaction.currencyCode == effectiveCurrency && it.transaction.status == "POSTED"
        }
        val monthStart = startOfCurrentMonthMillis()
        val thisMonthTxs = postedCurrencyTxs.filter { it.transaction.transactionDate >= monthStart }
        val monthlyIncome = thisMonthTxs.filter { it.transaction.type == "INCOME" }.sumOf { it.primaryAmountMinor }
        val monthlyExpense = thisMonthTxs.filter { it.transaction.type == "EXPENSE" }.sumOf { it.primaryAmountMinor }

        val categoryTotals = thisMonthTxs
            .filter { it.transaction.type == "EXPENSE" }
            .groupBy { it.transaction.categoryId ?: "cat_other_expense" }
            .mapValues { (_, list) -> list.sumOf { it.primaryAmountMinor } }
            .entries
            .sortedByDescending { it.value }

        val breakdown = categoryTotals.map { (catId, amt) ->
            CategoryBreakdownItem(
                categoryId = catId,
                amountMinor = amt,
                shareFraction = if (monthlyExpense > 0L) amt.toFloat() / monthlyExpense.toFloat() else 0f
            )
        }

        // Build last 6 months trend
        val monthFmt = SimpleDateFormat("MMM", Locale.US)
        val trend = (5 downTo 0).map { offset ->
            val calStart = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MONTH, -offset)
            }
            val startMs = calStart.timeInMillis
            val calEnd = (calStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
            val endMs = calEnd.timeInMillis
            val bucket = postedCurrencyTxs.filter {
                it.transaction.transactionDate in startMs until endMs
            }
            MonthlyCashflowPoint(
                monthLabel = monthFmt.format(Date(startMs)),
                incomeMinor = bucket.filter { it.transaction.type == "INCOME" }.sumOf { it.primaryAmountMinor },
                expenseMinor = bucket.filter { it.transaction.type == "EXPENSE" }.sumOf { it.primaryAmountMinor }
            )
        }

        val borrowedRemaining = loans
            .filter { it.loan.currencyCode == effectiveCurrency && it.loan.direction == "BORROWED" }
            .sumOf { it.remainingPrincipalMinor }
        val lentRemaining = loans
            .filter { it.loan.currencyCode == effectiveCurrency && it.loan.direction == "LENT" }
            .sumOf { it.remainingPrincipalMinor }
        val custodyLiability = custodies
            .filter { it.person.currencyCode == effectiveCurrency }
            .sumOf { it.custodyLiabilityMinor }

        FinancialReportSummary(
            currencyCode = effectiveCurrency,
            monthlyIncomeMinor = monthlyIncome,
            monthlyExpenseMinor = monthlyExpense,
            netCashflowMinor = monthlyIncome - monthlyExpense,
            totalBorrowedRemainingMinor = borrowedRemaining,
            totalLentRemainingMinor = lentRemaining,
            totalCustodyLiabilityMinor = custodyLiability,
            categoryBreakdown = breakdown,
            sixMonthTrend = trend
        )
    }

    suspend fun addBudget(categoryId: String, amountMinor: Long, currencyCode: String) {
        val now = System.currentTimeMillis()
        val budget = BudgetEntity(
            id = UUID.randomUUID().toString(),
            categoryId = categoryId,
            amountMinor = amountMinor,
            currencyCode = currencyCode,
            period = "MONTHLY",
            createdAt = now,
            updatedAt = now
        )
        db.savingsBudgetDao().insertBudget(budget)
    }

    suspend fun deleteBudget(budgetId: String) {
        db.savingsBudgetDao().deleteBudget(budgetId)
    }

    suspend fun addReminder(
        title: String,
        notes: String?,
        amountMinor: Long?,
        currencyCode: String,
        dueDate: Long
    ): ReminderEntity {
        val now = System.currentTimeMillis()
        val reminder = ReminderEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            notes = notes?.trim()?.ifEmpty { null },
            amountMinor = amountMinor,
            currencyCode = currencyCode,
            dueDate = dueDate,
            status = "PENDING",
            createdAt = now,
            updatedAt = now
        )
        db.governanceDao().insertReminder(reminder)
        return reminder
    }

    suspend fun toggleReminderDone(reminder: ReminderEntity) {
        val newStatus = if (reminder.status == "DONE") "PENDING" else "DONE"
        db.governanceDao().updateReminderStatus(reminder.id, newStatus, System.currentTimeMillis())
    }

    suspend fun deleteReminder(id: String) {
        db.governanceDao().deleteReminder(id)
    }

    private fun startOfCurrentMonthMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
