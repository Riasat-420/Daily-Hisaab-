package com.example

import com.example.core.database.HisabTypeConverters
import com.example.core.financialengine.DefaultFinancialTransactionService
import com.example.core.localization.MoneyFormatter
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
}
