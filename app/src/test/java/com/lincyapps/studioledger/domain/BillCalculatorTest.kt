package com.lincyapps.studioledger.domain

import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillLine
import com.lincyapps.studioledger.data.DiscountMode
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.data.Payment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillCalculatorTest {

    private fun line(rate: Long, qty: Int = 1, mode: DiscountMode = DiscountMode.NONE, v: Long = 0, desc: String = "Bridal Makeup") =
        BillLine(id = "l$rate$qty", description = desc, qty = qty, ratePaise = rate, lineDiscMode = mode, lineDiscValue = v)

    private fun bill(vararg lines: BillLine, block: Bill.() -> Bill = { this }) =
        Bill(id = "b", issueDate = 0, clientId = "c", lines = lines.toList(), gstEnabled = false, roundOff = true).block()

    @Test fun pctRoundsHalfUp() {
        assertEquals(180L, pct(1000, 1800))
        assertEquals(1L, pct(5, 1000))   // 0.5 → 1
        assertEquals(0L, pct(4, 1000))   // 0.4 → 0
    }

    @Test fun simpleTotalsWithoutTax() {
        val t = BillCalculator.compute(bill(line(1000_00, 2), line(500_00)))
        assertEquals(2500_00L, t.subtotal)
        assertEquals(2500_00L, t.grossTotal)
        assertEquals(0L, t.tax)
        assertEquals(0L, t.roundOff)
        assertEquals(2500_00L, t.grandTotal)
        assertEquals(PayStatus.UNPAID, t.payStatus)
        assertEquals(2500_00L, t.balance)
    }

    @Test fun lineDiscountsPctAndFlat() {
        val t = BillCalculator.compute(bill(line(1500_00, 1, DiscountMode.PCT, 1000), line(1000_00, 1, DiscountMode.FLAT, 5000_00)))
        assertEquals(150_00L, t.lines[0].discount)
        assertEquals(1350_00L, t.lines[0].net)
        // flat discount is capped at the line gross
        assertEquals(1000_00L, t.lines[1].discount)
        assertEquals(0L, t.lines[1].net)
        assertEquals(1150_00L, t.lineDiscountTotal)
        assertEquals(1350_00L, t.subtotal)
    }

    @Test fun billDiscountPctAndFlatCap() {
        val pctBill = BillCalculator.compute(bill(line(2000_00)) { copy(discountMode = DiscountMode.PCT, discountValue = 500) })
        assertEquals(100_00L, pctBill.billDiscount)
        assertEquals(1900_00L, pctBill.grandTotal)
        val flat = BillCalculator.compute(bill(line(2000_00)) { copy(discountMode = DiscountMode.FLAT, discountValue = 9999_00) })
        assertEquals(2000_00L, flat.billDiscount)
        assertEquals(0L, flat.grandTotal)
    }

    @Test fun gstExclusiveIntraStateSplitsCgstSgst() {
        val t = BillCalculator.compute(bill(line(10000_00)) { copy(gstEnabled = true, gstRateBp = 1800, placeOfSupplyStateCode = "29") }, "29")
        assertEquals(10000_00L, t.taxable)
        assertEquals(1800_00L, t.tax)
        assertEquals(900_00L, t.cgst)
        assertEquals(900_00L, t.sgst)
        assertEquals(0L, t.igst)
        assertTrue(t.intraState)
        assertEquals(11800_00L, t.grandTotal)
    }

    @Test fun oddTaxPaiseGoesToSgst() {
        val t = BillCalculator.compute(bill(line(1003)) { copy(gstEnabled = true, gstRateBp = 1800, roundOff = false) })
        assertEquals(181L, t.tax)
        assertEquals(90L, t.cgst)
        assertEquals(91L, t.sgst)
    }

    @Test fun gstInterStateUsesIgst() {
        val t = BillCalculator.compute(bill(line(10000_00)) { copy(gstEnabled = true, gstRateBp = 1800, placeOfSupplyStateCode = "27") }, "29")
        assertFalse(t.intraState)
        assertEquals(1800_00L, t.igst)
        assertEquals(0L, t.cgst + t.sgst)
    }

    @Test fun gstInclusiveBacksOutTax() {
        val t = BillCalculator.compute(bill(line(11800_00)) { copy(gstEnabled = true, gstRateBp = 1800, gstInclusive = true) })
        assertEquals(10000_00L, t.taxable)
        assertEquals(1800_00L, t.tax)
        assertEquals(11800_00L, t.grandTotal)
    }

    @Test fun roundOffToNearestRupee() {
        assertEquals(1001_00L, BillCalculator.roundToRupee(1000_50))
        assertEquals(1000_00L, BillCalculator.roundToRupee(1000_49))
        val up = BillCalculator.compute(bill(line(1000_50)))
        assertEquals(50L, up.roundOff)
        assertEquals(1001_00L, up.grandTotal)
        val down = BillCalculator.compute(bill(line(1000_49)))
        assertEquals(-49L, down.roundOff)
        val off = BillCalculator.compute(bill(line(1000_49)) { copy(roundOff = false) })
        assertEquals(0L, off.roundOff)
        assertEquals(1000_49L, off.grandTotal)
    }

    @Test fun paymentsAndTrialCreditDriveStatus() {
        val base = bill(line(2000_00))
        val partial = BillCalculator.compute(base.copy(payments = listOf(
            Payment(id = "p1", date = 0, amountPaise = 500_00, kind = PayKind.ADVANCE),
            Payment(id = "p2", date = 0, amountPaise = 200_00, kind = PayKind.TRIAL_CREDIT),
        )))
        assertEquals(200_00L, partial.trialCredit)
        assertEquals(500_00L, partial.paidExcludingTrial)
        assertEquals(700_00L, partial.paidTotal)
        assertEquals(1300_00L, partial.balance)
        assertEquals(PayStatus.PARTIAL, partial.payStatus)

        val paid = BillCalculator.compute(base.copy(payments = listOf(Payment(id = "p", date = 0, amountPaise = 2000_00))))
        assertEquals(0L, paid.balance)
        assertEquals(PayStatus.PAID, paid.payStatus)

        val over = BillCalculator.compute(base.copy(payments = listOf(Payment(id = "p", date = 0, amountPaise = 2500_00))))
        assertEquals(PayStatus.OVERPAID, over.payStatus)
    }

    @Test fun validateCatchesProblems() {
        assertTrue(BillCalculator.validate(bill()).contains("Add at least one item."))
        val errs = BillCalculator.validate(bill(line(100_00, 0, desc = " ")))
        assertTrue(errs.any { it.contains("description") })
        assertTrue(errs.any { it.contains("quantity") })
        val tooMuch = bill(line(100_00)).copy(payments = listOf(Payment(id = "p", date = 0, amountPaise = 200_00)))
        assertTrue(BillCalculator.validate(tooMuch).any { it.contains("more than the grand total") })
        val badPct = bill(line(100_00, 1, DiscountMode.PCT, 15000))
        assertTrue(BillCalculator.validate(badPct).any { it.contains("discount %") })
    }

    @Test fun validBillHasNoErrors() {
        assertTrue(BillCalculator.validate(bill(line(15000_00), line(2000_00, 2))).isEmpty())
    }
}
