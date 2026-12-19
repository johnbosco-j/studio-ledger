package com.lincyapps.studioledger.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountInWordsTest {

    @Test fun zero() = assertEquals("Rupees Zero Only", AmountInWords.rupees(0))

    @Test fun smallNumbers() {
        assertEquals("One", AmountInWords.number(1))
        assertEquals("Nineteen", AmountInWords.number(19))
        assertEquals("Twenty", AmountInWords.number(20))
        assertEquals("Forty Two", AmountInWords.number(42))
        assertEquals("One Hundred One", AmountInWords.number(101))
    }

    @Test fun indianGroupings() {
        assertEquals("One Thousand", AmountInWords.number(1000))
        assertEquals("One Lakh", AmountInWords.number(1_00_000))
        assertEquals("One Crore Twenty Five Lakh", AmountInWords.number(1_25_00_000))
        assertEquals(
            "Ninety Nine Crore Ninety Nine Lakh Ninety Nine Thousand Nine Hundred Ninety Nine",
            AmountInWords.number(99_99_99_999),
        )
        assertEquals("One Hundred Crore", AmountInWords.number(100_00_00_000))
    }

    @Test fun rupeesAndPaise() {
        assertEquals("Rupees Twelve Thousand Five Hundred Fifty and Fifty Paise Only", AmountInWords.rupees(12550_50))
        assertEquals("Rupees Fifteen Thousand Only", AmountInWords.rupees(15000_00))
        assertEquals("Rupees Zero and Five Paise Only", AmountInWords.rupees(5))
    }

    @Test fun negativeUsesAbsoluteValue() = assertEquals("Rupees One Hundred Only", AmountInWords.rupees(-100_00))
}
