package com.example

import com.example.core.database.CategoryEntity
import com.example.core.database.HisabTypeConverters
import com.example.core.database.TransactionEntity
import com.example.core.financialengine.DefaultFinancialTransactionService
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.localization.EnStrings
import com.example.core.localization.MoneyFormatter
import com.example.core.localization.UrStrings
import com.example.feature.dashboard.HomeSearchType
import com.example.feature.dashboard.filterHomeCashflowEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.UUID

class ExampleUnitTest {

    private val converters = HisabTypeConverters()

    @Test
    fun `type converters round-trip UUID and Date safely`() {
        val uuid = UUID.randomUUID()
        val encodedUuid = converters.fromUuid(uuid)
        assertEquals(uuid, converters.toUuid(encodedUuid))
        assertNull(converters.fromUuid(null))
        assertNull(converters.toUuid(null))
        assertNull(converters.toUuid("   "))

        val now = Date(1_764_428_000_000L)
        val encodedDate = converters.fromDate(now)
        assertEquals(1_764_428_000_000L, encodedDate)
        assertEquals(now, converters.toDate(encodedDate))
        assertNull(converters.fromDate(null))
        assertNull(converters.toDate(null))
    }

    @Test
    fun `parseToMinor converts PKR major and paisa strings accurately`() {
        assertEquals(2_500_000L, MoneyFormatter.parseToMinor("25000"))
        assertEquals(2_500_050L, MoneyFormatter.parseToMinor("25,000.50"))
        assertEquals(0L, MoneyFormatter.parseToMinor("0", allowZero = true))
        assertNull(MoneyFormatter.parseToMinor("0", allowZero = false))
        assertNull(MoneyFormatter.parseToMinor("-500"))
    }

    @Test
    fun `money formatter formats English and Urdu currencies safely`() {
        val enPkr = MoneyFormatter.format(2_500_000L, "PKR", isUrdu = false)
        assertTrue(enPkr.contains("Rs. 25,000"))

        val urPkr = MoneyFormatter.format(2_500_000L, "PKR", isUrdu = true)
        assertTrue(urPkr.contains("25,000"))
        assertTrue(urPkr.contains("روپے"))

        val negDiff = MoneyFormatter.format(-50_000L, "PKR", isUrdu = false, showSign = true)
        assertTrue(negDiff.contains("-Rs. 500"))
    }

    @Test
    fun `cross currency conversion computes exact integer minor units`() {
        // $100.00 (10_000 cents) at 278.50 PKR/USD = Rs. 27,850.00 (2_785_000 paisa)
        val pkrMinor = DefaultFinancialTransactionService.computeConvertedMinor(10_000L, 278.50)
        assertEquals(2_785_000L, pkrMinor)
    }

    @Test
    fun `recurring rule date advances accurately for daily weekly and monthly`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 15, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val base = cal.timeInMillis

        val dailyNext = DefaultFinancialTransactionService.advanceRecurringDate(base, "DAILY")
        val weeklyNext = DefaultFinancialTransactionService.advanceRecurringDate(base, "WEEKLY")
        val monthlyNext = DefaultFinancialTransactionService.advanceRecurringDate(base, "MONTHLY")

        assertEquals(24L * 60L * 60L * 1000L, dailyNext - base)
        assertEquals(7L * 24L * 60L * 60L * 1000L, weeklyNext - base)

        val monthlyCal = Calendar.getInstance().apply { timeInMillis = monthlyNext }
        assertEquals(Calendar.FEBRUARY, monthlyCal.get(Calendar.MONTH))
        assertEquals(15, monthlyCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `app strings initialize cleanly in English and Urdu`() {
        assertEquals("Daily Hisab", EnStrings.appName)
        assertEquals("ڈیلی حساب", UrStrings.appName)
        assertTrue(EnStrings.homeSearchPlaceholder.isNotBlank())
        assertTrue(UrStrings.homeSearchPlaceholder.isNotBlank())
    }

    @Test
    fun `home cashflow search filters expense and income by keyword and category`() {
        val now = 1_764_428_000_000L
        val foodCat = CategoryEntity("cat_food", "Food & Groceries", "EXPENSE", null, "food", true, now, now)
        val salaryCat = CategoryEntity("cat_salary", "Salary", "INCOME", null, "salary", true, now, now)
        val customCat = CategoryEntity("cat_gym", "Gym Membership", "EXPENSE", null, "custom", false, now, now)

        val sampleTransactions = listOf(
            TransactionWithDetails(
                transaction = TransactionEntity("tx1", "EXPENSE", "cat_food", "Biryani lunch", now, "PKR", "POSTED", null, now, now),
                entries = emptyList(),
                primaryAmountMinor = 120_000L,
                primaryAccountName = "Cash",
                secondaryAccountName = null,
                category = foodCat,
                isBalanced = true
            ),
            TransactionWithDetails(
                transaction = TransactionEntity("tx2", "INCOME", "cat_salary", "November payroll", now, "PKR", "POSTED", null, now, now),
                entries = emptyList(),
                primaryAmountMinor = 15_000_000L,
                primaryAccountName = "Meezan Bank",
                secondaryAccountName = null,
                category = salaryCat,
                isBalanced = true
            ),
            TransactionWithDetails(
                transaction = TransactionEntity("tx3", "EXPENSE", "cat_gym", "Monthly pass", now, "PKR", "POSTED", null, now, now),
                entries = emptyList(),
                primaryAmountMinor = 500_000L,
                primaryAccountName = "JazzCash",
                secondaryAccountName = null,
                category = customCat,
                isBalanced = true
            ),
            TransactionWithDetails(
                transaction = TransactionEntity("tx4", "TRANSFER", null, "Cash to bank", now, "PKR", "POSTED", null, now, now),
                entries = emptyList(),
                primaryAmountMinor = 200_000L,
                primaryAccountName = "Cash",
                secondaryAccountName = "Meezan Bank",
                category = null,
                isBalanced = true
            )
        )

        // Excludes TRANSFER entries even when query matches
        val allCashflow = filterHomeCashflowEntries(sampleTransactions, "", HomeSearchType.ALL, null)
        assertEquals(listOf("tx1", "tx2", "tx3"), allCashflow.map { it.transaction.id })

        // Keyword match against description
        val biryani = filterHomeCashflowEntries(sampleTransactions, "biryani", HomeSearchType.ALL, null)
        assertEquals(listOf("tx1"), biryani.map { it.transaction.id })

        // Keyword match against localized category name (both English and Urdu)
        val groceriesEn = filterHomeCashflowEntries(sampleTransactions, "groceries", HomeSearchType.ALL, null)
        assertEquals(listOf("tx1"), groceriesEn.map { it.transaction.id })
        val salaryUr = filterHomeCashflowEntries(sampleTransactions, "تنخواہ", HomeSearchType.ALL, null, UrStrings)
        assertEquals(listOf("tx2"), salaryUr.map { it.transaction.id })

        // Keyword match against custom category name
        val gym = filterHomeCashflowEntries(sampleTransactions, "gym", HomeSearchType.ALL, null)
        assertEquals(listOf("tx3"), gym.map { it.transaction.id })

        // Filter by category chip
        val byCategory = filterHomeCashflowEntries(sampleTransactions, "", HomeSearchType.ALL, "cat_salary")
        assertEquals(listOf("tx2"), byCategory.map { it.transaction.id })

        // Filter by type + keyword combined
        val expenseCash = filterHomeCashflowEntries(sampleTransactions, "cash", HomeSearchType.EXPENSE, null)
        assertEquals(listOf("tx1", "tx3"), expenseCash.map { it.transaction.id })
        val incomeOnly = filterHomeCashflowEntries(sampleTransactions, "", HomeSearchType.INCOME, null)
        assertEquals(listOf("tx2"), incomeOnly.map { it.transaction.id })
    }
}
