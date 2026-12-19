package com.lincyapps.studioledger.data

import java.time.LocalDate

/** Document numbering per accounting period. Pure (no Android), unit-tested. */
object Numbering {
    fun fyKey(date: LocalDate): String {
        val start = if (date.monthValue >= 4) date.year else date.year - 1
        return "%02d-%02d".format(start % 100, (start + 1) % 100)
    }

    fun periodKey(s: BillSettings, date: LocalDate): String = when (s.resetMode) {
        ResetMode.NEVER -> ""
        ResetMode.FINANCIAL_YEAR -> fyKey(date)
        ResetMode.CALENDAR_YEAR -> date.year.toString()
    }

    fun format(s: BillSettings, prefix: String, seq: Int, date: LocalDate): String {
        val padded = seq.toString().padStart(s.padWidth.coerceIn(1, 8), '0')
        val key = periodKey(s, date)
        return if (key.isEmpty()) "$prefix-$padded" else "$prefix/$key/$padded"
    }

    enum class Series { INVOICE, QUOTE, RECEIPT }

    private fun prefixOf(s: BillSettings, series: Series) = when (series) {
        Series.INVOICE -> s.invoicePrefix; Series.QUOTE -> s.quotePrefix; Series.RECEIPT -> s.receiptPrefix
    }
    private fun currentNext(s: BillSettings, series: Series) = when (series) {
        Series.INVOICE -> s.nextInvoiceNo; Series.QUOTE -> s.nextQuoteNo; Series.RECEIPT -> s.nextReceiptNo
    }
    private fun withCurrentNext(s: BillSettings, series: Series, v: Int) = when (series) {
        Series.INVOICE -> s.copy(nextInvoiceNo = v); Series.QUOTE -> s.copy(nextQuoteNo = v); Series.RECEIPT -> s.copy(nextReceiptNo = v)
    }
    private fun counterKey(series: Series, period: String) = "${series.name}|$period"

    private fun usedNumbers(d: AppData, series: Series): Set<String> = when (series) {
        Series.INVOICE -> d.bills.filter { it.type == BillType.INVOICE }.mapNotNull { it.number }.toSet()
        Series.QUOTE -> d.bills.filter { it.type == BillType.QUOTATION }.mapNotNull { it.number }.toSet()
        Series.RECEIPT -> d.bills.flatMap { b -> b.payments.mapNotNull { it.receiptNo } }.toSet()
    }

    /** Compare period keys: "25-26" < "26-27", "2026" < "2027". */
    private fun periodOrder(k: String): Int = k.substringBefore('-').toIntOrNull() ?: 0

    /**
     * Next number for a series, per accounting period (financial year April–March by default).
     * - Date in the current period → the settings counter (what Bill settings shows and edits).
     * - Date in a later period → the old period's counter is archived and the series restarts at 1.
     * - Back-dated into an earlier period → that period's own archived counter, so numbers never clash.
     * Numbers are never reused: if a number already exists it skips ahead.
     */
    fun allocate(d: AppData, settings: BillSettings, series: Series, date: LocalDate): Pair<String, BillSettings> {
        var s = settings
        val key = periodKey(s, date)
        val used = usedNumbers(d, series)
        val prefix = prefixOf(s, series)
        fun fmt(n: Int) = format(s, prefix, n, date)

        val isCurrent = s.resetMode == ResetMode.NEVER || s.lastResetKey.isEmpty() || key == s.lastResetKey
        if (isCurrent) {
            if (s.resetMode != ResetMode.NEVER && s.lastResetKey.isEmpty()) s = s.copy(lastResetKey = key)
            var n = currentNext(s, series)
            while (fmt(n) in used) n++
            return fmt(n) to withCurrentNext(s, series, n + 1)
        }
        if (periodOrder(key) > periodOrder(s.lastResetKey)) {
            // new period starts: archive every series' counter for the old period, restart at 1
            val old = s.lastResetKey
            val archived = s.periodCounters +
                mapOf(counterKey(Series.INVOICE, old) to s.nextInvoiceNo, counterKey(Series.QUOTE, old) to s.nextQuoteNo, counterKey(Series.RECEIPT, old) to s.nextReceiptNo)
            s = s.copy(lastResetKey = key, periodCounters = archived, nextInvoiceNo = 1, nextQuoteNo = 1, nextReceiptNo = 1)
            var n = 1
            while (fmt(n) in used) n++
            return fmt(n) to withCurrentNext(s, series, n + 1)
        }
        // back-dated into an earlier period
        val ck = counterKey(series, key)
        var n = s.periodCounters[ck] ?: 1
        while (fmt(n) in used) n++
        return fmt(n) to s.copy(periodCounters = s.periodCounters + (ck to n + 1))
    }

}
