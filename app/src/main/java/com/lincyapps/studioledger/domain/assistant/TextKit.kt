package com.lincyapps.studioledger.domain.assistant

/** One word of the user's sentence. [low] is the normalised lowercase form; [raw] keeps the user's casing. */
internal class Tok(val raw: String, val low: String) {
    var used = false
    /** Paise if this token is a number (multipliers like k / lakh already applied). */
    var money: Long? = null
    /** Plain numeric value, before money scaling. */
    var num: Double? = null
    /** True when the number carried a money marker (rs, ₹, k, lakh, thousand, /-). */
    var marked = false
    val isNumber get() = num != null
    val isWord get() = low.isNotEmpty() && low.all { it.isLetter() }
    override fun toString() = "$low${if (used) "*" else ""}"
}

internal object TextKit {

    // Tanglish / shorthand / misspellings → canonical words. Values may be several words.
    private val SYNONYMS: Map<String, String> = buildMap {
        listOf("nalaiku", "naalaiku", "nalaikku", "naalaikku", "nalaikki", "naalai", "nalai", "tmrw", "tmw", "tmr", "tomo", "2moro", "2morrow", "tommorow", "tomorow", "tommorrow", "tomorroe")
            .forEach { put(it, "tomorrow") }
        listOf("inniku", "innaiku", "innikku", "innaikku", "indru", "inaiku", "tdy", "2day", "tday").forEach { put(it, "today") }
        listOf("ku", "kku", "kkum", "ukku").forEach { put(it, "for") }
        listOf("kitta", "kitte", "kittendhu", "kittaerundhu", "kitterundhu", "kittayirundhu", "kittairundhu").forEach { put(it, "from") }
        listOf("vanthuchu", "vandhuchu", "vandhathu", "vanthathu", "vanthudichu", "vandhudichu", "kuduthanga", "koduthanga", "kuduthaanga", "koduthaanga", "kuduthaa", "kuduthaga", "kuduthanga", "anupunanga", "anupinanga", "potanga", "pottanga")
            .forEach { put(it, "received") }
        listOf("evlo", "evvalavu", "evalavu", "evlavu", "yevlo").forEach { put(it, "how much") }
        listOf("yaaru", "yaar", "yar").forEach { put(it, "who") }
        listOf("baaki", "baki", "bakki", "baakki", "meedhi").forEach { put(it, "balance") }
        listOf("maasam", "masam", "maasa").forEach { put(it, "month") }
        listOf("intha", "indha", "inda").forEach { put(it, "this") }
        listOf("kalyanam", "kalyaanam", "marriage", "shaadi", "shadi", "vivah").forEach { put(it, "wedding") }
        listOf("nichayathartham", "nichayadhartham", "nichayam", "nischayam", "roka", "sagai").forEach { put(it, "engagement") }
        listOf("selavu", "selvu", "selavau", "kharcha", "karcha").forEach { put(it, "spent") }
        listOf("vaanginen", "vanginen", "vaangunen", "vangunen").forEach { put(it, "bought") }
        listOf("kaalai", "kalai", "kaalaila", "kalaila", "mrng", "morng", "morn", "subah").forEach { put(it, "morning") }
        listOf("saayangalam", "sayangalam", "saayanthiram", "sayanthiram", "evng", "evening", "eve", "shaam").forEach { put(it, "evening") }
        listOf("raathiri", "rathiri", "raatri").forEach { put(it, "night") }
        listOf("enna", "yenna", "kya").forEach { put(it, "what") }
        listOf("irukku", "iruku", "irukka", "irukkaa", "iruka", "hai").forEach { put(it, "is") }
        listOf("podu", "pannu", "panu", "poodu", "pannunga", "podunga", "karo", "banao", "bana").forEach { put(it, "please") }
        listOf("manjal").forEach { put(it, "haldi") }
        listOf("mehndi", "mehandi", "mehanthi", "maruthani", "marudhani").forEach { put(it, "mehendi") }
        listOf("sari", "saaree", "saari", "sare").forEach { put(it, "saree") }
        listOf("googlepay", "gpay", "gp").forEach { put(it, "gpay") }
        listOf("phonepay", "phonepe", "fonepe").forEach { put(it, "phonepe") }
        listOf("rupees", "rupee", "rs", "inr", "bucks", "ruba", "roobai", "rubai").forEach { put(it, "rs") }
        listOf("lac", "lacs", "lakhs", "lakh").forEach { put(it, "lakh") }
        put("thousands", "thousand"); put("hundreds", "hundred")
        put("makeup", "makeup"); put("mua", "makeup")
        put("whos", "who is"); put("whats", "what is"); put("todays", "today"); put("tomorrows", "tomorrow")
        put("ppl", "people"); put("persons", "people"); put("pax", "people")
        put("customer", "client"); put("customers", "clients")
        put("oclock", "oclock"); put("o'clock", "oclock")
    }

    private val NUMBER_WORDS = mapOf(
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
        "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14, "fifteen" to 15, "sixteen" to 16, "seventeen" to 17,
        "eighteen" to 18, "nineteen" to 19, "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50, "sixty" to 60,
        "seventy" to 70, "eighty" to 80, "ninety" to 90,
    )

    private val MULTIPLIERS = mapOf("k" to 1_000.0, "thousand" to 1_000.0, "hundred" to 100.0, "lakh" to 100_000.0, "l" to 100_000.0, "crore" to 10_000_000.0, "cr" to 10_000_000.0)

    /** Text → tokens, with numbers parsed and money multipliers merged. */
    fun tokenize(text: String): List<Tok> {
        var s = " $text "
        s = s.replace(Regex("\\+\\s*91(?=[\\s-]*\\d)"), " 91")
        s = s.replace("₹", " rs ").replace("×", " x ").replace("+", " plus ").replace("&", " and ").replace("%", " % ").replace("@", " at ")
        s = s.replace("’", "'").replace("‘", "'")
        s = s.replace(Regex("(?<=\\d),(?=\\d)"), "")
        s = s.replace("/-", " rs ")
        s = s.replace(Regex("(?i)\\b(rs|inr)\\.?(?=\\d)"), "rs ")
        s = s.replace(Regex("(?i)\\brs\\."), "rs ")
        s = s.replace(Regex("(?i)\\ba\\.\\s?m\\b\\.?"), "am").replace(Regex("(?i)\\bp\\.\\s?m\\b\\.?"), "pm")
        s = s.replace(Regex("(?i)(\\d)(k|l|lakhs?|lacs?|thousand|rs|am|pm|x|hrs?|nos)\\b"), "$1 $2")
        s = s.replace(Regex("(?i)\\bx(\\d)"), "x $1")
        s = s.replace(Regex("(?i)'s\\b"), "")
        s = s.replace("'", "")
        s = s.replace(Regex("[,;]"), " , ").replace("?", " ? ").replace("!", " ")
        s = s.replace(Regex("(?<!\\d)\\.|\\.(?!\\d)"), " ")
        s = s.replace(Regex("(?<!\\d):|:(?!\\d)"), " ")
        s = s.replace(Regex("(?<!\\d)[-/]|[-/](?!\\d)"), " ")
        s = s.replace(Regex("[()\\[\\]{}\"*#~_|<>=]"), " ")
        s = s.replace(Regex("(?i)\\bmake\\s+up\\b"), "makeup")
        s = s.replace(Regex("(?i)\\bphone\\s+pe\\b"), "phonepe").replace(Regex("(?i)\\b(google|g)\\s+pay\\b"), "gpay")
        s = s.replace(Regex("(?i)\\bday\\s+after\\s+tomorrow\\b"), "dayaftertomorrow")
        s = s.replace(Regex("(?i)\\bo\\s+clock\\b"), "oclock")

        val words = s.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val out = ArrayList<Tok>()
        var i = 0
        while (i < words.size) {
            val raw = words[i]
            val low = raw.lowercase()
            // number words: "twenty five" → 25
            val nw = NUMBER_WORDS[low]
            if (nw != null) {
                var v = nw
                if (nw >= 20 && nw % 10 == 0 && i + 1 < words.size) {
                    val n2 = NUMBER_WORDS[words[i + 1].lowercase()]
                    if (n2 != null && n2 < 10) { v += n2; i++ }
                }
                out.add(Tok(raw, v.toString())); i++; continue
            }
            val syn = SYNONYMS[low]
            if (syn != null) syn.split(" ").forEach { out.add(Tok(if (syn.contains(' ')) it else raw, it)) }
            else out.add(Tok(raw, low))
            i++
        }
        mergeNumbers(out)
        return out.filter { !(it.low == "rs" && it.used) }
    }

    private val NUM_RE = Regex("^\\d+(\\.\\d+)?$")

    private fun mergeNumbers(toks: MutableList<Tok>) {
        var i = 0
        while (i < toks.size) {
            val t = toks[i]
            if (NUM_RE.matches(t.low)) {
                var v = t.low.toDouble()
                var marked = false
                // "2 thousand 500"-style and plain multipliers
                if (i + 1 < toks.size) {
                    val m = MULTIPLIERS[toks[i + 1].low]
                    // "l" only counts as lakh right after a number
                    if (m != null) {
                        val word = toks[i + 1].low
                        v *= m; marked = true; toks.removeAt(i + 1)
                        // "2 thousand 500" → 2500 (only spelled-out multipliers, only hundreds)
                        if (word != "k" && word != "l" && i + 1 < toks.size && NUM_RE.matches(toks[i + 1].low) && m >= 1000) {
                            val add = toks[i + 1].low.toDouble()
                            if (add >= 100 && add < m) { v += add; toks.removeAt(i + 1) }
                        }
                    }
                }
                if (i > 0 && toks[i - 1].low == "rs") { marked = true; toks[i - 1].used = true }
                if (i + 1 < toks.size && toks[i + 1].low == "rs") { marked = true; toks[i + 1].used = true }
                t.num = v
                t.marked = marked
                t.money = Math.round(v * 100)
            }
            i++
        }
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }

    private val STEMS = mapOf(
        "bride" to "bridal", "brides" to "bridal", "bridal" to "bridal",
        "drape" to "draping", "draping" to "draping", "drapping" to "draping", "drap" to "draping", "drappings" to "draping", "drapes" to "draping",
        "hairstyle" to "hair", "hairstyling" to "hair", "hairdo" to "hair", "hairstyles" to "hair", "hairstylist" to "hair", "hair" to "hair",
        "lashes" to "lash", "lash" to "lash", "eyelash" to "lash", "eyelashes" to "lash",
        "nails" to "nail", "nail" to "nail",
        "mehendi" to "mehendi", "henna" to "mehendi",
        "engage" to "engagement", "engagement" to "engagement",
        "airbrushed" to "airbrush",
        "facials" to "facial",
        "hands" to "hand",
        "sarees" to "saree", "sari" to "saree", "saari" to "saree", "saaree" to "saree", "sarree" to "saree",
        "mehndi" to "mehendi", "mehandi" to "mehendi", "mehindi" to "mehendi",
    )

    fun stem(w: String): String = STEMS[w] ?: if (w.length > 4 && w.endsWith("s") && !w.endsWith("ss")) w.dropLast(1) else w

    /** Fuzzy word equality for catalogue matching. */
    fun similar(a: String, b: String): Boolean {
        if (a == b) return true
        val sa = stem(a); val sb = stem(b)
        if (sa == sb) return true
        val minLen = minOf(sa.length, sb.length)
        if (minLen < 3) return false
        if (minLen >= 4 && (sa.startsWith(sb) || sb.startsWith(sa)) && minLen * 10 >= maxOf(sa.length, sb.length) * 6) return true
        val d = levenshtein(sa, sb)
        return if (maxOf(sa.length, sb.length) >= 7) d <= 2 else if (minLen >= 4) d <= 1 else false
    }

    /** Fuzzy equality for people's names: Levenshtein ≤ 1 for short names, ≤ 2 from five letters. */
    fun nameDistanceOk(a: String, b: String): Int? {
        val d = levenshtein(a, b)
        // Short names allow one typo; longer names two, but only if the first letter matches
        // (so "Kavya" never becomes "Divya").
        val allowed = when {
            minOf(a.length, b.length) <= 5 -> 1
            a.firstOrNull() == b.firstOrNull() -> 2
            else -> 1
        }
        return if (d <= allowed) d else null
    }

    fun titleCase(words: List<String>): String = words.joinToString(" ") { w ->
        if (w.isEmpty()) w
        else if (w.length <= 3 && w.all { it.isUpperCase() || it.isDigit() }) w
        else if (w.any { it.isUpperCase() }) w
        else w.replaceFirstChar { it.uppercaseChar() }
    }

    fun nameWords(name: String): List<String> = name.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 2 }
}
