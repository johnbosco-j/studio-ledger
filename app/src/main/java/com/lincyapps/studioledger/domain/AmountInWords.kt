package com.lincyapps.studioledger.domain

object AmountInWords {
    private val ones = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
        "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen",
    )
    private val tens = arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")

    private fun twoDigits(n: Int): String = when {
        n < 20 -> ones[n]
        else -> tens[n / 10] + if (n % 10 != 0) " " + ones[n % 10] else ""
    }

    private fun threeDigits(n: Int): String {
        val h = n / 100; val r = n % 100
        val parts = mutableListOf<String>()
        if (h > 0) parts += ones[h] + " Hundred"
        if (r > 0) parts += twoDigits(r)
        return parts.joinToString(" ")
    }

    /** Indian numbering: Crore, Lakh, Thousand, Hundred. */
    fun number(n: Long): String {
        if (n == 0L) return "Zero"
        var x = n
        val parts = mutableListOf<String>()
        val crore = x / 1_00_00_000; x %= 1_00_00_000
        val lakh = x / 1_00_000; x %= 1_00_000
        val thousand = x / 1000; x %= 1000
        if (crore > 0) parts += number(crore) + " Crore"
        if (lakh > 0) parts += twoDigits(lakh.toInt()) + " Lakh"
        if (thousand > 0) parts += twoDigits(thousand.toInt()) + " Thousand"
        if (x > 0) parts += threeDigits(x.toInt())
        return parts.joinToString(" ")
    }

    /** "Rupees Twelve Thousand Five Hundred and Fifty Paise Only" */
    fun rupees(paise: Long): String {
        val abs = Math.abs(paise)
        val r = abs / 100; val p = (abs % 100).toInt()
        val sb = StringBuilder("Rupees ").append(number(r))
        if (p > 0) sb.append(" and ").append(twoDigits(p)).append(" Paise")
        sb.append(" Only")
        return sb.toString()
    }
}
