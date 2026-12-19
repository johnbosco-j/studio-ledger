package com.lincyapps.studioledger.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class NumberingTest {
    private val fy = BillSettings(resetMode = ResetMode.FINANCIAL_YEAR)
    private fun inv(n: String) = Bill(id = n, number = n, issueDate = 0, clientId = "c")

    @Test fun fyKeyBoundaries() {
        assertEquals("25-26", Numbering.fyKey(LocalDate.of(2026, 3, 31)))
        assertEquals("26-27", Numbering.fyKey(LocalDate.of(2026, 4, 1)))
        assertEquals("26-27", Numbering.fyKey(LocalDate.of(2027, 1, 19)))
    }

    @Test fun firstUseStartsAtOneAndRemembersPeriod() {
        val (n, s) = Numbering.allocate(AppData(settings = fy), fy, Numbering.Series.INVOICE, LocalDate.of(2026, 12, 19))
        assertEquals("INV/26-27/0001", n)
        assertEquals("26-27", s.lastResetKey)
        assertEquals(2, s.nextInvoiceNo)
    }

    @Test fun newFinancialYearRestartsAtOneAndArchivesOld() {
        val s0 = fy.copy(lastResetKey = "26-27", nextInvoiceNo = 42, nextReceiptNo = 9)
        val (n, s) = Numbering.allocate(AppData(settings = s0), s0, Numbering.Series.INVOICE, LocalDate.of(2027, 4, 1))
        assertEquals("INV/27-28/0001", n)
        assertEquals(42, s.periodCounters["INVOICE|26-27"])
        assertEquals(9, s.periodCounters["RECEIPT|26-27"])
        assertEquals(1, s.nextReceiptNo)
    }

    @Test fun backDatedBillUsesItsOwnYearAndNeverClashes() {
        val s0 = fy.copy(lastResetKey = "27-28", nextInvoiceNo = 5, periodCounters = mapOf("INVOICE|26-27" to 42))
        val d = AppData(settings = s0, bills = listOf(inv("INV/26-27/0042")))
        val (n, s) = Numbering.allocate(d, s0, Numbering.Series.INVOICE, LocalDate.of(2027, 3, 31))
        assertEquals("INV/26-27/0043", n)          // 0042 already used → skips
        assertEquals(44, s.periodCounters["INVOICE|26-27"])
        assertEquals(5, s.nextInvoiceNo)           // current year untouched
    }

    @Test fun neverResetModeIsSimpleSequence() {
        val s0 = BillSettings(resetMode = ResetMode.NEVER, nextInvoiceNo = 7)
        val (n, _) = Numbering.allocate(AppData(settings = s0), s0, Numbering.Series.INVOICE, LocalDate.of(2027, 4, 1))
        assertEquals("INV-0007", n)
    }

    @Test fun skipsNumbersAlreadyUsed() {
        val s0 = fy.copy(lastResetKey = "26-27", nextInvoiceNo = 3)
        val d = AppData(settings = s0, bills = listOf(inv("INV/26-27/0003"), inv("INV/26-27/0004")))
        assertEquals("INV/26-27/0005", Numbering.allocate(d, s0, Numbering.Series.INVOICE, LocalDate.of(2026, 12, 1)).first)
    }
}
