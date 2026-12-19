package com.lincyapps.studioledger.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MoneyTest {

    @Test fun indianGrouping() {
        assertEquals("0", Money.groupIndian(0))
        assertEquals("999", Money.groupIndian(999))
        assertEquals("1,000", Money.groupIndian(1000))
        assertEquals("12,34,567", Money.groupIndian(1234567))
        assertEquals("1,00,00,000", Money.groupIndian(10000000))
    }

    @Test fun formatting() {
        assertEquals("₹0", Money.format(0))
        assertEquals("₹1,25,000", Money.format(1_25_000_00))
        assertEquals("₹1,25,000.00", Money.format(1_25_000_00, alwaysDecimals = true))
        assertEquals("₹1,25,000.50", Money.format(1_25_000_50))
        assertEquals("₹0.05", Money.format(5))
        assertEquals("-₹1.50", Money.format(-150))
        assertEquals("1,000", Money.format(1000_00, symbol = false))
    }

    @Test fun parsing() {
        assertEquals(125050L, Money.parse("1,250.5"))
        assertEquals(0L, Money.parse(""))
        assertEquals(10000L, Money.parse("₹ 99.999"))
        assertNull(Money.parse("abc"))
        assertNull(Money.parse("-5"))
    }

    @Test fun inputRoundTrip() {
        assertEquals("", Money.toInput(0))
        assertEquals("5", Money.toInput(500))
        assertEquals("1250.50", Money.toInput(125050))
        assertEquals(125050L, Money.parse(Money.toInput(125050)))
    }

    @Test fun basisPoints() {
        assertEquals("18", Money.bpToText(1800))
        assertEquals("2.5", Money.bpToText(250))
        assertEquals("18.25", Money.bpToText(1825))
        assertEquals(1800L, Money.parseBp("18%"))
        assertEquals(250L, Money.parseBp("2.5"))
        assertNull(Money.parseBp("x"))
    }

    @Test fun dates() {
        val d = LocalDate.of(2025, 4, 1).toEpochDay()
        assertEquals("01 Apr 2025", Dates.format(d))
        assertEquals("", Dates.format(null))
        assertEquals("12:00 AM", Dates.time(0))
        assertEquals("1:05 PM", Dates.time(13 * 60 + 5))
        assertEquals("12:30 PM", Dates.time(12 * 60 + 30))
        assertEquals("10:00 AM – 1:00 PM", Dates.timeRange(600, 780))
    }
}
