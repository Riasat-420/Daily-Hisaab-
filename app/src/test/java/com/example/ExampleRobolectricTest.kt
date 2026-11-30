package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.DailyHisabDatabase
import com.example.core.financialengine.BorrowRequest
import com.example.core.financialengine.CustodyOperationRequest
import com.example.core.financialengine.DefaultFinancialTransactionService
import com.example.core.financialengine.EditLoanRequest
import com.example.core.financialengine.ExpenseRequest
import com.example.core.financialengine.IncomeRequest
import com.example.core.financialengine.LoanPaymentRequest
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
}
