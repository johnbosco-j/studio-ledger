package com.lincyapps.studioledger.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Money {
    /** ₹1,25,000 or ₹1,25,000.50 (Indian grouping). */
    fun format(paise: Long, alwaysDecimals: Boolean = false, symbol: Boolean = true): String {
        val neg = paise < 0
        val abs = Math.abs(paise)
        val rupees = abs / 100
        val p = abs % 100
        val s = groupIndian(rupees)
        val dec = if (alwaysDecimals || p != 0L) "." + p.toString().padStart(2, '0') else ""
        return (if (neg) "-" else "") + (if (symbol) "₹" else "") + s + dec
    }

    fun groupIndian(n: Long): String {
        val s = n.toString()
        if (s.length <= 3) return s
        val last3 = s.takeLast(3)
        var rest = s.dropLast(3)
        val parts = ArrayList<String>()
        while (rest.length > 2) { parts.add(0, rest.takeLast(2)); rest = rest.dropLast(2) }
        if (rest.isNotEmpty()) parts.add(0, rest)
        return parts.joinToString(",") + "," + last3
    }

    /** Parse user text "1,250.5" → paise. Returns null for invalid. */
    fun parse(text: String): Long? {
        val t = text.replace(",", "").replace("₹", "").trim()
        if (t.isEmpty()) return 0
        val bd = t.toBigDecimalOrNull() ?: return null
        if (bd.signum() < 0) return null
        return bd.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).toLong()
    }

    /** paise → editable text without grouping: "1250" or "1250.50". */
    fun toInput(paise: Long): String {
        if (paise == 0L) return ""
        val r = paise / 100; val p = paise % 100
        return if (p == 0L) r.toString() else "$r.${p.toString().padStart(2, '0')}"
    }

    fun bpToText(bp: Long): String {
        val whole = bp / 100; val frac = bp % 100
        return if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0').trimEnd('0')}"
    }

    fun parseBp(text: String): Long? {
        val t = text.replace("%", "").trim()
        if (t.isEmpty()) return 0
        val bd = t.toBigDecimalOrNull() ?: return null
        return bd.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).toLong()
    }
}

object Dates {
    private val dFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val shortFmt = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)
    private val dayFmt = DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.ENGLISH)
    fun today(): Long = LocalDate.now().toEpochDay()
    fun format(epochDay: Long?): String = epochDay?.let { LocalDate.ofEpochDay(it).format(dFmt) } ?: ""
    fun short(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(shortFmt)
    fun day(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dayFmt)
    fun time(min: Int?): String {
        if (min == null) return ""
        val h = min / 60; val m = min % 60
        val ap = if (h < 12) "AM" else "PM"
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "%d:%02d %s".format(h12, m, ap)
    }
    fun timeRange(start: Int?, end: Int?): String = when {
        start == null -> ""
        end == null -> time(start)
        else -> time(start) + " – " + time(end)
    }
    fun compact(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.BASIC_ISO_DATE)
}
