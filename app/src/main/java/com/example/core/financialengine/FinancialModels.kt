package com.example.core.financialengine

import com.example.core.database.AccountEntity
import com.example.core.database.BudgetEntity
import com.example.core.database.CategoryEntity
import com.example.core.database.CustodyPersonEntity
import com.example.core.database.CustodyTransactionEntity
import com.example.core.database.LedgerEntryEntity
import com.example.core.database.LoanEntity
import com.example.core.database.LoanPaymentEntity
import com.example.core.database.SavingsGoalEntity
import com.example.core.database.TransactionAttachmentEntity
import com.example.core.database.TransactionEntity

// =========================================================================
// Service Request Models (All amounts strictly positive minor units)
// =========================================================================

data class IncomeRequest(
    val accountId: String,
    val categoryId: String,
    val amountMinor: Long,
    val description: String,
    val transactionDate: Long = System.currentTimeMillis(),
    val receiptLocalPath: String? = null
)

data class ExpenseRequest(
    val accountId: String,
    val categoryId: String,
    val amountMinor: Long,
    val description: String,
    val transactionDate: Long = System.currentTimeMillis(),
    val receiptLocalPath: String? = null
)

data class TransferRequest(
    val fromAccountId: String,
    val toAccountId: String,
    val amountMinor: Long,
    val description: String,
    val transactionDate: Long = System.currentTimeMillis(),
    val exchangeRate: Double? = null,
    val convertedTargetAmountMinor: Long? = null,
    val valuationDate: Long? = null
)

data class BorrowRequest(
    val personName: String,
    val accountId: String,
    val principalMinor: Long,
    val dueDate: Long? = null,
    val notes: String? = null,
    val transactionDate: Long = System.currentTimeMillis()
)

data class LendRequest(
    val personName: String,
    val accountId: String,
    val principalMinor: Long,
    val dueDate: Long? = null,
    val notes: String? = null,
    val transactionDate: Long = System.currentTimeMillis()
)

data class LoanPaymentRequest(
    val loanId: String,
    val accountId: String,
    val principalAmountMinor: Long,
    val interestAmountMinor: Long = 0L,
    val feeAmountMinor: Long = 0L,
    val notes: String? = null,
    val paymentDate: Long = System.currentTimeMillis()
)

data class EditLoanRequest(
    val loanId: String,
    val personName: String,
    val principalMinor: Long,
    val dueDate: Long? = null,
    val notes: String? = null
)

data class BalanceAdjustmentRequest(
    val accountId: String,
    val actualBalanceMinor: Long,
    val reason: String,
    val transactionDate: Long = System.currentTimeMillis()
)

data class CustodyOperationRequest(
    val personId: String,
    val accountId: String,
    /** RECEIVED, RETURNED, SPENT_FOR_OWNER, TEMPORARY_PERSONAL_USE, REPLENISHED, ADJUSTMENT */
    val type: String,
    val amountMinor: Long,
    val notes: String? = null,
    val date: Long = System.currentTimeMillis()
)

data class GoalAllocationRequest(
    val goalId: String,
    val accountId: String,
    val amountMinor: Long,
    /** ALLOCATE or RELEASE */
    val allocationType: String,
    val note: String? = null
)

data class RecurringRuleRequest(
    val type: String,
    val title: String,
    val amountMinor: Long,
    val accountId: String,
    val categoryId: String?,
    val frequency: String,
    val nextDate: Long
)

data class UpdateCashflowTransactionRequest(
    val transactionId: String,
    /** EXPENSE or INCOME */
    val type: String,
    val accountId: String,
    val categoryId: String,
    val amountMinor: Long,
    val description: String,
    val transactionDate: Long,
    val receiptLocalPath: String? = null
)

data class EditLoanPaymentRequest(
    val paymentId: String,
    val accountId: String,
    val principalAmountMinor: Long,
    val interestAmountMinor: Long = 0L,
    val feeAmountMinor: Long = 0L,
    val notes: String? = null,
    val paymentDate: Long = System.currentTimeMillis()
)

data class EditAccountRequest(
    val accountId: String,
    val name: String,
    val subtype: String,
    val openingBalanceMinor: Long
)

data class EditGoalAllocationRequest(
    val allocationId: String,
    val accountId: String,
    val amountMinor: Long,
    /** ALLOCATE or RELEASE */
    val allocationType: String,
    val note: String? = null
)

// =========================================================================
// Derived Financial Read Models (Never calculated in UI screens)
// =========================================================================

data class AccountSummary(
    val account: AccountEntity,
    val actualBalanceMinor: Long,
    val reservedForGoalsMinor: Long,
    val availablePersonalMinor: Long
)

data class TransactionWithDetails(
    val transaction: TransactionEntity,
    val entries: List<LedgerEntryDetail>,
    val primaryAmountMinor: Long,
    val primaryAccountName: String,
    val secondaryAccountName: String?,
    val category: CategoryEntity?,
    val isBalanced: Boolean,
    val attachments: List<TransactionAttachmentEntity> = emptyList()
)

data class LedgerEntryDetail(
    val entry: LedgerEntryEntity,
    val accountName: String,
    val isSystemAccount: Boolean
)

data class LoanSummary(
    val loan: LoanEntity,
    val paidPrincipalMinor: Long,
    val paidInterestAndFeesMinor: Long,
    val remainingPrincipalMinor: Long,
    val payments: List<LoanPaymentEntity>
)

data class CustodyPersonSummary(
    val person: CustodyPersonEntity,
    val custodyLiabilityMinor: Long,
    val physicallyHeldMinor: Long,
    val temporaryPersonalUseMinor: Long,
    val spentForOwnerMinor: Long,
    val transactions: List<CustodyTransactionEntity>
)

data class SavingsGoalSummary(
    val goal: SavingsGoalEntity,
    val allocatedMinor: Long,
    val progressFraction: Float,
    val allocations: List<com.example.core.database.GoalAllocationEntity> = emptyList()
)

data class BudgetSummary(
    val budget: BudgetEntity,
    val categoryId: String,
    val spentMinor: Long,
    val remainingMinor: Long,
    val progressFraction: Float,
    val isOverBudget: Boolean
)

data class CurrencyTotals(
    val currencyCode: String,
    val totalActualCashMinor: Long,
    val totalReservedForGoalsMinor: Long,
    val totalCustodyPhysicallyHeldMinor: Long,
    val totalCustodyPersonalUseMinor: Long,
    val availablePersonalMinor: Long,
    val monthlyIncomeMinor: Long,
    val monthlyExpenseMinor: Long,
    val allTimeIncomeMinor: Long = 0L,
    val allTimeExpenseMinor: Long = 0L,
    val availableCurrencies: List<String> = emptyList()
)

data class CategoryBreakdownItem(
    val categoryId: String,
    val amountMinor: Long,
    val shareFraction: Float
)

data class MonthlyCashflowPoint(
    val monthLabel: String,
    val incomeMinor: Long,
    val expenseMinor: Long
)

data class FinancialReportSummary(
    val currencyCode: String,
    val monthlyIncomeMinor: Long,
    val monthlyExpenseMinor: Long,
    val netCashflowMinor: Long,
    val totalBorrowedRemainingMinor: Long,
    val totalLentRemainingMinor: Long,
    val totalCustodyLiabilityMinor: Long,
    val categoryBreakdown: List<CategoryBreakdownItem>,
    val sixMonthTrend: List<MonthlyCashflowPoint>
)
