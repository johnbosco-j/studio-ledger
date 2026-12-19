package com.lincyapps.studioledger.domain

import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillLine
import com.lincyapps.studioledger.data.DiscountMode
import com.lincyapps.studioledger.data.PayKind

/** Half-up percentage of a paise amount, bp = basis points (1800 = 18%). */
fun pct(amount: Long, bp: Long): Long = (amount * bp + 5000) / 10000

enum class PayStatus(val label: String) { UNPAID("UNPAID"), PARTIAL("PARTIAL"), PAID("PAID"), OVERPAID("OVERPAID") }

data class LineTotals(val gross: Long, val discount: Long, val net: Long)

data class BillTotals(
    val lines: List<LineTotals>,
    val lineDiscountTotal: Long,
    val subtotal: Long,          // Σ net of lines (after line discounts)
    val grossTotal: Long,        // Σ gross of lines
    val billDiscount: Long,
    val discountTotal: Long,     // line + bill discount
    val afterDiscount: Long,
    val taxable: Long,
    val tax: Long,
    val cgst: Long,
    val sgst: Long,
    val igst: Long,
    val intraState: Boolean,
    val total: Long,
    val roundOff: Long,
    val grandTotal: Long,
    val trialCredit: Long,
    val paidExcludingTrial: Long,
    val paidTotal: Long,         // includes trial credit
    val balance: Long,
    val payStatus: PayStatus,
)

object BillCalculator {

    fun line(l: BillLine): LineTotals {
        val gross = l.ratePaise * l.qty
        val d = when (l.lineDiscMode) {
            DiscountMode.NONE -> 0L
            DiscountMode.PCT -> pct(gross, l.lineDiscValue.coerceIn(0, 10000))
            DiscountMode.FLAT -> l.lineDiscValue.coerceIn(0, gross)
        }
        return LineTotals(gross, d, gross - d)
    }

    /**
     * @param businessStateCode used to decide CGST+SGST (same state / blank) vs IGST.
     */
    fun compute(bill: Bill, businessStateCode: String = ""): BillTotals {
        val lts = bill.lines.map { line(it) }
        val lineDisc = lts.sumOf { it.discount }
        val gross = lts.sumOf { it.gross }
        val subtotal = lts.sumOf { it.net }
        val bdisc = when (bill.discountMode) {
            DiscountMode.NONE -> 0L
            DiscountMode.PCT -> pct(subtotal, bill.discountValue.coerceIn(0, 10000))
            DiscountMode.FLAT -> bill.discountValue.coerceIn(0, subtotal)
        }
        val after = subtotal - bdisc
        val rate = bill.gstRateBp.toLong().coerceAtLeast(0)
        val (taxable, tax) = when {
            !bill.gstEnabled || rate == 0L -> after to 0L
            bill.gstInclusive -> {
                val t = (after * 10000 + (10000 + rate) / 2) / (10000 + rate)
                t to (after - t)
            }
            else -> after to pct(after, rate)
        }
        val pos = bill.placeOfSupplyStateCode.trim()
        val biz = businessStateCode.trim()
        val intra = pos.isEmpty() || biz.isEmpty() || pos == biz
        val cgst = if (intra) tax / 2 else 0L
        val sgst = if (intra) tax - cgst else 0L
        val igst = if (intra) 0L else tax
        val total = taxable + tax
        val roundOff = if (bill.roundOff) roundToRupee(total) - total else 0L
        val grand = total + roundOff
        val trial = bill.payments.filter { it.kind == PayKind.TRIAL_CREDIT }.sumOf { it.amountPaise }
        val paidOther = bill.payments.filter { it.kind != PayKind.TRIAL_CREDIT }.sumOf { it.amountPaise }
        val paid = trial + paidOther
        val balance = grand - paid
        val status = when {
            paid == 0L && grand > 0 -> PayStatus.UNPAID
            balance > 0 -> PayStatus.PARTIAL
            balance == 0L -> PayStatus.PAID
            else -> PayStatus.OVERPAID
        }
        return BillTotals(
            lines = lts, lineDiscountTotal = lineDisc, subtotal = subtotal, grossTotal = gross,
            billDiscount = bdisc, discountTotal = lineDisc + bdisc, afterDiscount = after,
            taxable = taxable, tax = tax, cgst = cgst, sgst = sgst, igst = igst, intraState = intra,
            total = total, roundOff = roundOff, grandTotal = grand, trialCredit = trial,
            paidExcludingTrial = paidOther, paidTotal = paid, balance = balance, payStatus = status,
        )
    }

    /** Nearest whole rupee (half-up). */
    fun roundToRupee(p: Long): Long = Math.floorDiv(p + 50, 100L) * 100

    /** Returns a list of human-readable problems; empty = valid. */
    fun validate(bill: Bill, businessStateCode: String = ""): List<String> {
        val errs = mutableListOf<String>()
        if (bill.lines.isEmpty()) errs += "Add at least one item."
        bill.lines.forEachIndexed { i, l ->
            val n = i + 1
            if (l.description.isBlank()) errs += "Item $n needs a description."
            if (l.qty !in 1..999) errs += "Item $n: quantity must be 1–999."
            if (l.ratePaise < 0 || l.ratePaise > 10_00_000_00L) errs += "Item $n: rate must be between ₹0 and ₹10,00,000."
            if (l.lineDiscMode == DiscountMode.PCT && l.lineDiscValue !in 0..10000) errs += "Item $n: discount % must be 0–100."
            if (l.lineDiscMode == DiscountMode.FLAT && l.lineDiscValue > l.ratePaise * l.qty) errs += "Item $n: discount cannot exceed the item amount."
        }
        if (bill.discountMode == DiscountMode.PCT && bill.discountValue !in 0..10000) errs += "Bill discount % must be 0–100."
        val t = compute(bill, businessStateCode)
        if (bill.discountMode == DiscountMode.FLAT && bill.discountValue > t.subtotal) errs += "Bill discount cannot exceed the subtotal."
        if (bill.lines.isNotEmpty() && t.grandTotal <= 0) errs += "Grand total must be more than ₹0."
        if (t.balance < 0) errs += "Payments received are more than the grand total."
        return errs
    }
}
