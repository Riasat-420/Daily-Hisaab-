package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.DailyHisabDatabase
import com.example.core.financialengine.BorrowRequest
import com.example.core.financialengine.CustodyOperationRequest
import com.example.core.financialengine.DefaultFinancialTransactionService
import com.example.core.financialengine.EditAccountRequest
import com.example.core.financialengine.EditLoanPaymentRequest
import com.example.core.financialengine.EditLoanRequest
import com.example.core.financialengine.ExpenseRequest
import com.example.core.financialengine.IncomeRequest
import com.example.core.financialengine.LendRequest
import com.example.core.financialengine.LoanPaymentRequest
import com.example.core.financialengine.UpdateCashflowTransactionRequest
import com.example.data.repository.DailyHisabRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var db: DailyHisabDatabase
    private lateinit var service: DefaultFinancialTransactionService
    private lateinit var repository: DailyHisabRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, DailyHisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        service = DefaultFinancialTransactionService(db)
        repository = DailyHisabRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Daily Hisab", appName)
    }

    @Test
    fun `adding income and expense updates dashboard hero totals and falls back cleanly on currency mismatch`() = runBlocking {
        service.createStarterAccounts("PKR", openingCashMinor = 100_000L) // Rs. 1,000
        val cashAccount = db.accountDao().getAllAccounts().first { !it.isSystemAccount }

        service.addIncome(
            IncomeRequest(
                accountId = cashAccount.id,
                categoryId = "cat_salary",
                amountMinor = 500_000L, // Rs. 5,000
                description = "Monthly Salary"
            )
        ).getOrThrow()

        service.addExpense(
            ExpenseRequest(
                accountId = cashAccount.id,
                categoryId = "cat_food",
                amountMinor = 150_000L, // Rs. 1,500
                description = "Groceries"
            )
        ).getOrThrow()

        // Verify direct PKR currency totals
        val pkrTotals = repository.observeDashboardTotals(flowOf("PKR")).first()
        assertEquals("PKR", pkrTotals.currencyCode)
        assertEquals(450_000L, pkrTotals.totalActualCashMinor) // 1,000 + 5,000 - 1,500 = 4,500
        assertEquals(450_000L, pkrTotals.availablePersonalMinor)
        assertEquals(500_000L, pkrTotals.monthlyIncomeMinor)
        assertEquals(150_000L, pkrTotals.monthlyExpenseMinor)
        assertEquals(500_000L, pkrTotals.allTimeIncomeMinor)
        assertEquals(150_000L, pkrTotals.allTimeExpenseMinor)

        // Verify fallback when base currency setting was changed to USD while accounts remain PKR
        val fallbackTotals = repository.observeDashboardTotals(flowOf("USD")).first()
        assertEquals("PKR", fallbackTotals.currencyCode)
        assertEquals(450_000L, fallbackTotals.availablePersonalMinor)
        assertEquals(500_000L, fallbackTotals.monthlyIncomeMinor)
        assertEquals(150_000L, fallbackTotals.monthlyExpenseMinor)
    }

    @Test
    fun `editing a loan updates person principal and keeps double-entry ledger balanced`() = runBlocking {
        service.createStarterAccounts("PKR", openingCashMinor = 100_000L)
        val cashAccount = db.accountDao().getAllAccounts().first { !it.isSystemAccount }

        service.borrowMoney(
            BorrowRequest(
                personName = "Ahmed",
                accountId = cashAccount.id,
                principalMinor = 200_000L, // Rs. 2,000
                notes = "Initial note"
            )
        ).getOrThrow()

        val createdLoan = db.loanDao().getAllLoans().single()
        assertEquals("Ahmed", createdLoan.personName)
        assertEquals(200_000L, createdLoan.principalMinor)

        // Repay Rs. 500
        service.repayLoan(
            LoanPaymentRequest(
                loanId = createdLoan.id,
                accountId = cashAccount.id,
                principalAmountMinor = 50_000L
            )
        ).getOrThrow()

        // Edit loan: rename person, increase principal to Rs. 3,000, update notes
        val updated = service.updateLoan(
            EditLoanRequest(
                loanId = createdLoan.id,
                personName = "Ahmed Khan",
                principalMinor = 300_000L,
                notes = "Updated loan terms"
            )
        ).getOrThrow()

        assertEquals("Ahmed Khan", updated.personName)
        assertEquals(300_000L, updated.principalMinor)
        assertEquals("Updated loan terms", updated.notes)
        assertEquals("ACTIVE", updated.status)

        // Reject lowering principal below already-repaid Rs. 500
        val invalidEdit = service.updateLoan(
            EditLoanRequest(
                loanId = createdLoan.id,
                personName = "Ahmed Khan",
                principalMinor = 20_000L
            )
        )
        assertTrue(invalidEdit.isFailure)

        // Verify double-entry balance: opening 1,000 + borrowed 2,000 - repaid 500 + edit delta 1,000 = 3,500
        val totals = repository.observeDashboardTotals(flowOf("PKR")).first()
        assertEquals(350_000L, totals.totalActualCashMinor)

        // Verify every posted transaction is strictly balanced
        val txs = repository.transactionsWithDetails.first()
        assertTrue(txs.isNotEmpty())
        assertTrue(txs.all { it.isBalanced })
    }

    @Test
    fun `editing custody person succeeds without violating foreign key constraint`() = runBlocking {
        service.createStarterAccounts("PKR", openingCashMinor = 100_000L)
        val cashAccount = db.accountDao().getAllAccounts().first { !it.isSystemAccount }

        val person = service.createCustodyPerson("Bilal", "0300-111", "PKR", "Family amanat").getOrThrow()
        service.recordCustodyOperation(
            CustodyOperationRequest(
                personId = person.id,
                accountId = cashAccount.id,
                type = "RECEIVED",
                amountMinor = 50_000L
            )
        ).getOrThrow()

        val updated = service.updateCustodyPerson(
            personId = person.id,
            name = "Bilal Ahmed",
            contactRef = "0300-222",
            notes = "Updated contact"
        ).getOrThrow()

        assertEquals("Bilal Ahmed", updated.name)
        assertEquals("0300-222", updated.contactReference)
        val summaries = repository.custodySummaries.first()
        assertEquals(50_000L, summaries.single().custodyLiabilityMinor)
    }

    @Test
    fun `starter accounts create Cash and Bank or Easypaisa by default and support edit and delete`() = runBlocking {
        service.createStarterAccounts("PKR", openingCashMinor = 100_000L)
        val userAccounts = db.accountDao().getAllAccounts().filter { !it.isSystemAccount }
        assertEquals(2, userAccounts.size)
        assertTrue(userAccounts.any { it.name == "Cash" })
        assertTrue(userAccounts.any { it.name.contains("Easypaisa") })

        val bankAcc = userAccounts.first { it.name.contains("Easypaisa") }
        val renamed = service.updateAccount(
            EditAccountRequest(
                accountId = bankAcc.id,
                name = "HBL Bank",
                subtype = "BANK",
                openingBalanceMinor = 50_000L
            )
        ).getOrThrow()
        assertEquals("HBL Bank", renamed.name)

        service.deleteAccount(renamed.id).getOrThrow()
        val remaining = db.accountDao().getAllAccounts().filter { !it.isSystemAccount }
        assertEquals(1, remaining.size)
    }

    @Test
    fun `editing and deleting expense recalculates balances cleanly`() = runBlocking {
        service.createStarterAccounts("PKR", openingCashMinor = 500_000L)
        val cashAccount = db.accountDao().getAllAccounts().first { !it.isSystemAccount }

        val tx = service.addExpense(
            ExpenseRequest(
                accountId = cashAccount.id,
                categoryId = "cat_food",
                amountMinor = 100_000L,
                description = "Lunch"
            )
        ).getOrThrow()

        var totals = repository.observeDashboardTotals(flowOf("PKR")).first()
        assertEquals(400_000L, totals.totalActualCashMinor)

        // Edit expense from Rs. 1,000 to Rs. 2,500
        service.updateCashflowTransaction(
            UpdateCashflowTransactionRequest(
                transactionId = tx.id,
                type = "EXPENSE",
                accountId = cashAccount.id,
                categoryId = "cat_transport",
                amountMinor = 250_000L,
                description = "Fuel refill",
                transactionDate = System.currentTimeMillis()
            )
        ).getOrThrow()

        totals = repository.observeDashboardTotals(flowOf("PKR")).first()
        assertEquals(250_000L, totals.totalActualCashMinor)
        assertEquals(250_000L, totals.allTimeExpenseMinor)

        // Delete expense -> balance returns to opening Rs. 5,000
        service.deleteTransaction(tx.id).getOrThrow()
        totals = repository.observeDashboardTotals(flowOf("PKR")).first()
        assertEquals(500_000L, totals.totalActualCashMinor)
        assertEquals(0L, totals.allTimeExpenseMinor)
    }

    @Test
    fun `loan payment edit undo delete and full loan reversal keep balances accurate`() = runBlocking {
        service.createStarterAccounts("PKR", openingCashMinor = 1_000_000L) // Rs. 10,000
        val cashAccount = db.accountDao().getAllAccounts().first { !it.isSystemAccount }

        // Lend Rs. 4,000 -> cash becomes Rs. 6,000
        service.lendMoney(
            LendRequest(
                personName = "Usman",
                accountId = cashAccount.id,
                principalMinor = 400_000L
            )
        ).getOrThrow()
        val loan = db.loanDao().getAllLoans().single()
        assertEquals(600_000L, repository.observeDashboardTotals(flowOf("PKR")).first().totalActualCashMinor)

        // Receive Rs. 1,000 -> cash becomes Rs. 7,000
        service.repayLoan(
            LoanPaymentRequest(
                loanId = loan.id,
                accountId = cashAccount.id,
                principalAmountMinor = 100_000L
            )
        ).getOrThrow()
        val payment = db.loanDao().getPaymentsForLoan(loan.id).single()
        assertEquals(700_000L, repository.observeDashboardTotals(flowOf("PKR")).first().totalActualCashMinor)

        // Edit payment to Rs. 1,500 -> cash becomes Rs. 7,500
        service.updateLoanPayment(
            EditLoanPaymentRequest(
                paymentId = payment.id,
                accountId = cashAccount.id,
                principalAmountMinor = 150_000L,
                paymentDate = payment.paymentDate,
                notes = "Updated receipt"
            )
        ).getOrThrow()
        assertEquals(750_000L, repository.observeDashboardTotals(flowOf("PKR")).first().totalActualCashMinor)

        // Reverse (undo) payment -> cash drops back to Rs. 6,000
        service.reverseLoanPayment(payment.id, reason = "Wrong payment entry").getOrThrow()
        assertEquals(600_000L, repository.observeDashboardTotals(flowOf("PKR")).first().totalActualCashMinor)
        assertTrue(db.loanDao().getPaymentsForLoan(loan.id).isEmpty())

        // Full loan reversal -> remaining Rs. 4,000 returned, cash back to Rs. 10,000, status REVERSED
        service.reverseLoan(loan.id, reason = "Loan cancelled").getOrThrow()
        assertEquals(1_000_000L, repository.observeDashboardTotals(flowOf("PKR")).first().totalActualCashMinor)
        val reversedLoan = db.loanDao().getLoanById(loan.id)!!
        assertEquals("REVERSED", reversedLoan.status)
        assertEquals(0L, repository.loanSummaries.first().single().remainingPrincipalMinor)

        // Delete loan cleanly -> balance remains Rs. 10,000
        service.deleteLoan(loan.id).getOrThrow()
        assertTrue(db.loanDao().getAllLoans().isEmpty())
        assertEquals(1_000_000L, repository.observeDashboardTotals(flowOf("PKR")).first().totalActualCashMinor)
    }

    @Test
    fun `reset account data clears ledger and recreates fresh starter accounts`() = runBlocking {
        service.createStarterAccounts("PKR", openingCashMinor = 300_000L)
        val cashAccount = db.accountDao().getAllAccounts().first { !it.isSystemAccount }
        service.addExpense(
            ExpenseRequest(
                accountId = cashAccount.id,
                categoryId = "cat_food",
                amountMinor = 50_000L,
                description = "Coffee"
            )
        ).getOrThrow()

        service.resetAccountData("PKR").getOrThrow()

        val userAccounts = db.accountDao().getAllAccounts().filter { !it.isSystemAccount }
        assertEquals(2, userAccounts.size)
        assertEquals(0L, repository.observeDashboardTotals(flowOf("PKR")).first().totalActualCashMinor)
        assertTrue(db.ledgerDao().getAllTransactions().isEmpty())
    }
}
