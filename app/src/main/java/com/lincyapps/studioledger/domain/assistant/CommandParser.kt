package com.lincyapps.studioledger.domain.assistant

import com.lincyapps.studioledger.data.ExpenseCategory
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.data.SERVICE_CATEGORIES
import java.time.LocalDate

/**
 * Rule-based natural-language command parser. Runs fully on the phone: no model, no network.
 *
 * Pipeline: tokenize (numbers, ₹, k/lakh, Tanglish words) → pull out facts that look the same in every
 * command (phone, date, time, payment method, people count, occasion) → decide the intent from keywords →
 * build the command, matching client and service names against the user's own data (exact, then fuzzy).
 * Nothing is saved here: the UI shows the result for confirmation first.
 */
object CommandParser {

    private class Facts {
        var phone: String? = null
        var date: Long? = null
        var time: Int? = null
        var method: PayMethod? = null
        var upiApp: String? = null
        var people: Int? = null
        var occasion: String? = null
    }

    private enum class Intent { REMIND, ADD_CLIENT, ADD_SERVICE, Q_DUES, Q_INCOME, Q_NEXT, Q_DAY, QUOTE, BILL, BOOK, PAY, EXPENSE, NONE }

    // ------------------------------------------------------------------ vocabulary

    private val QUOTE_W = setOf("quote", "quotes", "quotation", "quotations", "estimate", "estimation", "proforma", "quot")
    private val BILL_W = setOf("bill", "bills", "invoice", "invoices", "billing", "invoic")
    private val BOOK_W = setOf("book", "booking", "bookings", "booked", "event", "events", "schedule", "appointment", "appointments", "reserve", "block", "slot")
    private val PAY_W = setOf("paid", "pay", "pays", "received", "receive", "recieved", "recived", "got", "payment", "payments", "credited", "sent", "transferred", "gave", "given", "collected", "deposited", "receipt", "settled", "cleared")
    private val EXP_W = setOf("spent", "spend", "spending", "expense", "expenses", "bought", "buy", "purchased", "purchase")
    private val PAY_VERBS = setOf("paid", "received", "got", "gave", "given", "collected", "credited", "sent", "transferred", "deposited")
    private val ADV_W = setOf("advance", "adv", "advanced", "token", "deposit")
    private val DISC_W = setOf("discount", "disc", "off", "less", "concession", "reduction", "minus", "deduct")
    private val FILLER = setOf("of", "rs", "amount", "is", "as", "paid", "received", "got", "given", "gave", "collected", "the", "a", "an", "payment", "already", "flat", "by", "in", "via")
    private val SEP = setOf(",", "plus", "and", "with", "also", "along", "then")
    private val COMMAND_W = setOf("make", "create", "new", "generate", "prepare", "raise", "send", "add", "please", "pls", "plz", "do", "put", "issue", "write", "draft", "save", "a", "an")

    private val STOP = setOf(
        "a", "an", "the", "for", "from", "to", "of", "on", "at", "by", "via", "in", "into", "with", "and", "or", "me", "my", "i", "im", "is", "was", "are", "were",
        "has", "have", "had", "she", "he", "they", "her", "his", "their", "them", "it", "its", "this", "that", "these", "those", "as", "ok", "okay", "hi", "hey",
        "hello", "please", "pls", "plz", "just", "only", "also", "rs", "amount", "total", "worth", "price", "rate", "charge", "charges", "fee", "fees", "cost",
        "each", "per", "akka", "anna", "ji", "madam", "mam", "maam", "sir", "sister", "sis", "dear", "mrs", "ms", "miss", "mr", "dr", "client", "clients", "x",
        "what", "who", "how", "much", "many", "when", "where", "did", "does", "do", "done", "will", "would", "can", "could", "should", "be", "been", "today",
        "tomorrow", "yesterday", "now", "then", "so", "far", "till", "until", "yet", "not", "no", "yes", "pending", "dues", "due", "balance", "owes", "owe",
        "outstanding", "unpaid", "list", "show", "tell", "give", "get", "check", "see", "find", "full", "fully", "part", "partial", "remaining", "rest", "final",
        "people", "person", "nos", "pcs", "piece", "pieces", "times", "month", "week", "year", "day", "days", "date", "time", "morning", "evening", "night",
        "afternoon", "noon", "am", "pm", "oclock", "?", ",", "there", "here", "too", "again", "more", "some", "any", "all", "everyone", "everybody", "money",
        "cash", "upi", "card", "bank", "online", "gpay", "phonepe", "paytm", "bhim", "neft", "imps", "rtgs", "transfer", "cheque", "via", "through", "using",
        "earn", "earned", "income", "collection", "next", "upcoming", "first", "last", "plus", "along", "named", "called", "name", "number", "phone", "mobile", "ph",
        "whatsapp", "contact", "new", "old", "same", "venue", "place", "location", "area", "city", "lives", "near", "client", "customer", "remind",
        "reminder", "nudge", "chase", "follow", "followup", "up", "message", "msg", "text", "wa", "studio",
    )

    private val OCCASION_MAP = mapOf(
        "bridal" to "Bridal", "bride" to "Bridal", "wedding" to "Bridal", "muhurtham" to "Bridal", "muhurtam" to "Bridal", "muhurtham" to "Bridal",
        "muhurat" to "Bridal", "muhurtha" to "Bridal", "nikah" to "Bridal", "nikkah" to "Bridal", "nikaah" to "Bridal",
        "engagement" to "Engagement", "engage" to "Engagement",
        "reception" to "Reception", "haldi" to "Haldi", "sangeet" to "Sangeet", "sangeeth" to "Sangeet",
        "party" to "Party", "birthday" to "Party", "bday" to "Party", "cocktail" to "Party",
        "shoot" to "Shoot", "photoshoot" to "Shoot", "prewedding" to "Shoot", "maternity" to "Shoot",
    )
    private val MEHENDI_CUES = setOf("function", "ceremony", "night", "event", "day", "occasion")

    private val GENERIC = setOf("makeup", "per", "hand", "hands", "service", "services", "package", "look", "the", "and", "with", "hour", "session", "full", "basic")
    private val SERVICE_NAME_STOP = setOf("per", "and", "the", "with", "for", "a", "an", "of")
    private val BEAUTY_WORDS = setOf(
        "makeup", "hair", "hairstyle", "hairstyling", "saree", "draping", "drape", "mehendi", "henna", "nail", "nails", "art", "lash", "lashes", "facial", "cleanup",
        "threading", "waxing", "wax", "pedicure", "manicure", "hd", "airbrush", "trial", "touch", "touchup", "package", "premium", "look", "glam", "makeover", "styling",
        "bun", "braid", "curls", "extension", "extensions", "dupatta", "pleating", "lehenga", "standby", "lift", "tint", "brows", "eyebrow", "skin", "bleach",
        "detan", "peel", "polish", "gel", "acrylic", "contour", "natural", "nude", "subtle", "heavy", "light", "basic", "luxury", "signature", "deluxe", "classic",
        "silver", "gold", "platinum", "diamond", "royal", "extra", "travel", "early", "outstation", "stay", "assistant", "groom",
    )

    private val MONTHS = mapOf(
        "jan" to 1, "january" to 1, "feb" to 2, "february" to 2, "febuary" to 2, "mar" to 3, "march" to 3, "apr" to 4, "april" to 4, "may" to 5,
        "jun" to 6, "june" to 6, "jul" to 7, "july" to 7, "aug" to 8, "august" to 8, "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10, "nov" to 11, "november" to 11, "dec" to 12, "december" to 12,
    )
    private val WEEKDAYS = mapOf(
        "mon" to 1, "monday" to 1, "tue" to 2, "tues" to 2, "tuesday" to 2, "wed" to 3, "wednesday" to 3, "thu" to 4, "thur" to 4, "thurs" to 4,
        "thursday" to 4, "fri" to 5, "friday" to 5, "sat" to 6, "saturday" to 6, "sun" to 7, "sunday" to 7,
    )
    private val DAY_RE = Regex("^(\\d{1,2})(st|nd|rd|th)?$")
    private val YEAR_RE = Regex("^(20\\d\\d)$")
    private val NUMDATE_RE = Regex("^(\\d{1,2})[/-](\\d{1,2})(?:[/-](\\d{2}|\\d{4}))?$")
    private val DOTDATE_RE = Regex("^(\\d{1,2})\\.(\\d{1,2})\\.(\\d{2}|\\d{4})$")
    private val TIME_RE = Regex("^(\\d{1,2})(?:[:.](\\d{2}))?$")
    private val AM_W = setOf("am", "morning")
    private val PM_W = setOf("pm", "evening", "night", "afternoon", "noon")

    private val PEOPLE_W = setOf("people", "members", "ladies", "guests", "heads", "girls", "family", "bridesmaids", "faces", "member", "guest")

    private val QUERY_VOCAB = setOf(
        "what", "is", "are", "my", "i", "have", "do", "does", "any", "anything", "show", "list", "me", "the", "for", "on", "booking", "bookings", "event",
        "events", "schedule", "appointments", "appointment", "work", "works", "plan", "plans", "programs", "program", "function", "functions", "this", "week",
        "there", "all", "please", "tell", "see", "check", "how", "many", "of", "?", ",", "got", "who", "clients", "client", "a", "in", "it", "give", "get",
        "lineup", "line", "up", "agenda", "am", "busy", "free", "booked", "whats", "today", "tomorrow", "s", "pls", "next", "coming", "jobs", "job", "slots",
    )

    private val EXPENSE_CATS: List<Pair<ExpenseCategory, Set<String>>> = listOf(
        ExpenseCategory.TRAVEL to setOf("travel", "travelling", "traveling", "petrol", "diesel", "fuel", "uber", "ola", "rapido", "auto", "cab", "taxi", "bus", "train", "flight", "parking", "toll", "metro", "bike", "transport", "conveyance", "trip", "ticket", "tickets"),
        ExpenseCategory.ASSISTANT to setOf("assistant", "assistants", "helper", "helpers", "staff", "salary", "salaries", "wages", "wage", "hairstylist", "stylist", "team", "draper", "freelancer"),
        ExpenseCategory.STAY to setOf("stay", "hotel", "room", "lodge", "food", "lunch", "dinner", "breakfast", "tea", "coffee", "snacks", "meal", "meals", "accommodation"),
        ExpenseCategory.MARKETING to setOf("ads", "ad", "advertisement", "advertising", "instagram", "insta", "facebook", "marketing", "promotion", "promo", "boost", "visiting", "printing", "banner", "website", "domain", "reels", "influencer"),
        ExpenseCategory.RENT to setOf("rent", "electricity", "eb", "current", "power", "wifi", "internet", "broadband", "recharge", "maintenance", "water", "gas", "bills"),
        ExpenseCategory.KIT to setOf("kit", "products", "product", "lipstick", "lipsticks", "foundation", "brush", "brushes", "lashes", "glue", "palette", "mac", "sephora", "nykaa", "primer", "concealer", "cosmetics", "supplies", "stock", "hairspray", "pins", "accessories", "wipes", "sponge", "sponges", "spray", "makeup", "kajal", "eyeliner", "mascara", "serum", "moisturiser", "moisturizer", "sunscreen", "blush", "highlighter", "remover", "tissues", "clips"),
    )
    private val UTILITY_BILL = Regex("\\b(electricity|eb|current|light|power|wifi|internet|broadband|phone|mobile|gas|water|rent|recharge|maintenance) bills?\\b")

    // ------------------------------------------------------------------ entry

    fun parse(text: String, ctx: ParseContext): ParsedCommand {
        val toks = TextKit.tokenize(text)
        if (toks.none { it.isWord || it.isNumber }) return unknown(ctx)
        val f = Facts()
        f.phone = extractPhone(toks)
        f.date = extractDate(toks, ctx.today)
        f.time = extractTime(toks)
        extractMethod(toks, f)
        f.people = extractPeople(toks)
        f.occasion = detectOccasion(toks)

        val vocab = serviceVocab(ctx)
        val intent = detectIntent(toks, f, ctx, vocab)
        return when (intent) {
            Intent.REMIND -> {
                markWords(toks, setOf("remind", "reminder", "nudge", "chase", "follow", "followup", "up", "send", "message", "whatsapp"))
                val c = resolveClient(toks, ctx, f.phone, vocab, allowNew = false)
                if (c == null) ParsedCommand.Query(QueryKind.DUES) else ParsedCommand.Remind(c)
            }
            Intent.ADD_CLIENT -> buildAddClient(toks, f)
            Intent.ADD_SERVICE -> buildAddService(toks)
            Intent.Q_DUES -> {
                val c = resolveClient(toks, ctx, f.phone, vocab, allowNew = false)
                if (c != null) ParsedCommand.Query(QueryKind.CLIENT_DUES, c) else ParsedCommand.Query(QueryKind.DUES)
            }
            Intent.Q_INCOME -> ParsedCommand.Query(QueryKind.MONTH_INCOME)
            Intent.Q_NEXT -> ParsedCommand.Query(QueryKind.NEXT_BOOKING)
            Intent.Q_DAY -> {
                val free = toks.filter { !it.used }.map { it.low }
                when {
                    "week" in free && f.date == null -> ParsedCommand.Query(QueryKind.WEEK)
                    f.date == ctx.today -> ParsedCommand.Query(QueryKind.TODAY)
                    f.date == ctx.today + 1 -> ParsedCommand.Query(QueryKind.TOMORROW)
                    f.date != null -> ParsedCommand.Query(QueryKind.DATE, date = f.date)
                    else -> ParsedCommand.Query(QueryKind.WEEK)
                }
            }
            Intent.QUOTE -> buildBill(toks, f, ctx, vocab, quotation = true)
            Intent.BILL -> buildBill(toks, f, ctx, vocab, quotation = false)
            Intent.BOOK -> buildBooking(toks, f, ctx, vocab)
            Intent.PAY -> buildPayment(toks, f, ctx, vocab)
            Intent.EXPENSE -> buildExpense(toks, f)
            Intent.NONE -> fallback(toks, f, ctx, vocab)
        }
    }

    // ------------------------------------------------------------------ intent

    private fun detectIntent(toks: List<Tok>, f: Facts, ctx: ParseContext, vocab: Set<String>): Intent {
        val all = " " + toks.joinToString(" ") { it.low } + " "
        val freeToks = toks.filter { !it.used }
        val free = " " + freeToks.joinToString(" ") { it.low } + " "
        val hasMoney = freeToks.any { it.money != null && (it.marked || (it.num ?: 0.0) >= 10) }

        if (Regex("\\b(remind|reminder|nudge|chase|follow up|followup)\\b").containsMatchIn(all)) return Intent.REMIND
        if (Regex("\\b(add|new|create|save|register)( a| an| new| one)? (client|contact|bride|groom)\\b").containsMatchIn(all) ||
            Regex("^ (client|contact) ").containsMatchIn(all) && !hasMoney) return Intent.ADD_CLIENT
        if (Regex("\\b(add|new|create)( a| an| new| one)? (service|product|package|item|addon|add on|treatment)\\b").containsMatchIn(all)) return Intent.ADD_SERVICE

        if (!hasMoney) {
            if (Regex("\\b(who owes|owes|owe|pending|dues|due|outstanding|not paid|hasnt paid|havent paid|didnt pay|not yet paid|yet to pay|to collect|unpaid|balance)\\b").containsMatchIn(free) &&
                !Regex("^ (book|add event|schedule) ").containsMatchIn(all)
            ) return Intent.Q_DUES
            val incomeWords = Regex("\\b(income|earn|earned|earning|earnings|revenue|sales|profit|collection|collections|collected|made|business|turnover)\\b").containsMatchIn(free)
            val howMuch = Regex("\\b(how much|total)\\b").containsMatchIn(free)
            if (incomeWords && (howMuch || free.contains(" month ") || free.contains(" this ")) ||
                howMuch && Regex("\\b(month|spent|spend|spending|expenses?)\\b").containsMatchIn(free)
            ) return Intent.Q_INCOME
            if (Regex("\\bnext (booking|bookings|event|events|appointment|function|work|client|program|job)\\b|\\bupcoming\\b|\\bwhat is next\\b").containsMatchIn(free)) return Intent.Q_NEXT
            val residue = freeToks.filter { it.low !in QUERY_VOCAB }
            if (residue.isEmpty() && (f.date != null || free.contains(" week "))) return Intent.Q_DAY
        }

        // earliest command keyword wins
        val utility = UTILITY_BILL.find(all)
        for ((idx, t) in toks.withIndex()) {
            val w = t.low
            when {
                w in BILL_W && utility != null -> return Intent.EXPENSE
                w in QUOTE_W -> return Intent.QUOTE
                w in BILL_W -> return Intent.BILL
                w in BOOK_W && !(w == "block" && idx > 0 && toks[idx - 1].low == "a") -> return Intent.BOOK
                w in EXP_W -> return Intent.EXPENSE
                w in PAY_W -> {
                    // "paid 500 for petrol" is money going out, not coming in
                    val client = resolveClient(toks, ctx, f.phone, vocab, allowNew = false, mark = false)
                    if (client == null && expenseCategory(toks) != null) return Intent.EXPENSE
                    return Intent.PAY
                }
            }
        }
        return Intent.NONE
    }

    private fun fallback(toks: List<Tok>, f: Facts, ctx: ParseContext, vocab: Set<String>): ParsedCommand {
        val hasMoney = toks.any { !it.used && it.money != null }
        val client = resolveClient(toks, ctx, f.phone, vocab, allowNew = false, mark = false)
        return when {
            client != null && hasMoney -> buildPayment(toks, f, ctx, vocab)
            hasMoney && expenseCategory(toks) != null -> buildExpense(toks, f)
            client is ClientRef.Existing -> ParsedCommand.Query(QueryKind.CLIENT_DUES, client)
            else -> unknown(ctx)
        }
    }

    fun examples(ctx: ParseContext): List<String> {
        val name = ctx.clients.firstOrNull()?.name?.split(" ")?.firstOrNull() ?: "Priya"
        val svc = ctx.services.firstOrNull { !it.isAddOn }
        val bill = if (svc != null) "bill $name ${svc.name.lowercase()} ${svc.ratePaise / 100}" else "bill $name bridal makeup 15000"
        return listOf(bill, "$name paid 2000 by gpay", "who owes me")
    }

    private fun unknown(ctx: ParseContext) = ParsedCommand.Unknown(examples(ctx))

    // ------------------------------------------------------------------ builders

    private fun buildBill(toks: List<Tok>, f: Facts, ctx: ParseContext, vocab: Set<String>, quotation: Boolean): ParsedCommand {
        val all = toks.joinToString(" ") { it.low }
        val paidFull = Regex("\\b(fully paid|full paid|paid full|paid in full|full payment|full amount paid|settled|paid fully)\\b").containsMatchIn(all)
        val advance = extractAdvance(toks, payVerbsToo = true)
        val discount = extractDiscount(toks)
        markWords(toks, QUOTE_W + BILL_W + setOf("fully", "full", "settled"))
        val client = resolveClient(toks, ctx, f.phone, vocab, allowNew = true)
        markWords(toks, COMMAND_W + PAY_VERBS + BOOK_W)
        var items = parseItems(toks, ctx, f)
        if (f.people != null && items.size == 1 && items[0].qty == 1) items = listOf(items[0].copy(qty = f.people!!))
        val adv = advance ?: if (paidFull && !quotation) {
            val gross = items.sumOf { (it.ratePaise ?: 0) * it.qty }
            val disc = discount?.let { if (it.percent) (gross * it.value + 5000) / 10000 else it.value } ?: 0
            (gross - disc).takeIf { it > 0 }
        } else null
        return ParsedCommand.NewBill(
            client = client, items = items, discount = discount, advancePaise = adv,
            method = f.method, upiApp = f.upiApp,
            occasion = f.occasion, date = f.date, quotation = quotation,
        )
    }

    private fun buildBooking(toks: List<Tok>, f: Facts, ctx: ParseContext, vocab: Set<String>): ParsedCommand {
        val makeInvoice = toks.any { it.low in BILL_W }
        val advance = extractAdvance(toks, payVerbsToo = true)
        val venue = extractVenue(toks, vocab)
        markWords(toks, BOOK_W + BILL_W + setOf("add"))
        val client = resolveClient(toks, ctx, f.phone, vocab, allowNew = true)
        markWords(toks, COMMAND_W + PAY_VERBS)
        // service and price from whatever is left
        val words = toks.filter { !it.used && it.isWord && it.low !in STOP && it.low !in COMMAND_W && it.low !in SEP }
        val spoken = words.filter { OCCASION_MAP[it.low] == null || it.low in vocab }
        val match = if (words.isNotEmpty()) matchService(words.map { it.low }, ctx.services) else null
        val rateTok = toks.firstOrNull { !it.used && it.money != null && (it.marked || (it.num ?: 0.0) >= 100) }
        rateTok?.used = true
        val serviceText = when {
            match != null -> match.desc
            spoken.isNotEmpty() -> TextKit.titleCase(spoken.map { it.raw })
            else -> null
        }
        return ParsedCommand.NewBooking(
            client = client, date = f.date, startMin = f.time, occasion = f.occasion,
            serviceText = serviceText, serviceId = match?.service?.id,
            ratePaise = rateTok?.money ?: match?.service?.ratePaise?.takeIf { it > 0 },
            advancePaise = advance, method = f.method, upiApp = f.upiApp, venue = venue, people = f.people, makeInvoice = makeInvoice,
        )
    }

    private fun buildPayment(toks: List<Tok>, f: Facts, ctx: ParseContext, vocab: Set<String>): ParsedCommand {
        markWords(toks, PAY_W + ADV_W + BILL_W + setOf("balance", "final", "part", "full"))
        val client = resolveClient(toks, ctx, f.phone, vocab, allowNew = true)
        val amt = toks.firstOrNull { !it.used && it.money != null && (it.marked || (it.num ?: 0.0) >= 1) }
        amt?.used = true
        return ParsedCommand.RecordPayment(client, amt?.money, f.method, f.upiApp, f.date)
    }

    private fun buildExpense(toks: List<Tok>, f: Facts): ParsedCommand {
        val cat = expenseCategory(toks) ?: ExpenseCategory.OTHER
        markWords(toks, EXP_W + PAY_W + setOf("on", "for", "to", "the", "some", "rs"))
        val amt = toks.firstOrNull { !it.used && it.money != null }
        amt?.used = true
        val noteWords = toks.filter { !it.used && it.isWord && it.low !in STOP && it.low !in COMMAND_W }
        val note = if (noteWords.isEmpty()) cat.label else TextKit.titleCase(noteWords.map { it.raw }).replaceFirstChar { it.uppercaseChar() }
        return ParsedCommand.AddExpense(amt?.money, cat, note, f.method, f.date)
    }

    private val CLIENT_STOP = setOf(
        "from", "in", "at", "area", "city", "place", "location", "lives", "phone", "ph", "mobile", "number", "no", "mob", "contact", "cell", "whatsapp", "note", "notes",
        "allergic", "allergy", "skin", "prefers", "likes", ",", "named", "called", "is", "her", "his", "name", "with", "and", "she", "he", "who", "near",
    )
    private val AREA_CUES = setOf("from", "in", "at", "area", "city", "place", "location", "lives", "near")
    private val NOTE_CUES = setOf("note", "notes", "allergic", "allergy", "skin", "prefers", "likes", "remarks")

    private fun buildAddClient(toks: List<Tok>, f: Facts): ParsedCommand {
        // mark the command phrase
        val kwIdx = toks.indexOfFirst { it.low in setOf("client", "contact", "bride", "groom") }.coerceAtLeast(0)
        for (i in 0..kwIdx) if (toks[i].low in setOf("add", "new", "create", "save", "register", "a", "one", "client", "contact", "bride", "groom") || i == kwIdx) toks[i].used = true
        // notes: from a cue to the end
        var notes: String? = null
        val noteIdx = toks.indexOfFirst { !it.used && it.low in NOTE_CUES }
        if (noteIdx >= 0) {
            val keepCue = toks[noteIdx].low in setOf("allergic", "allergy", "skin", "prefers", "likes")
            val words = toks.subList(if (keepCue) noteIdx else noteIdx + 1, toks.size).filter { !it.used && it.low != "," }
            if (words.isNotEmpty()) notes = words.joinToString(" ") { it.raw }.replaceFirstChar { it.uppercaseChar() }
            for (i in noteIdx until toks.size) toks[i].used = true
        }
        // name: words right after the keyword
        val name = ArrayList<Tok>()
        var i = kwIdx + 1
        while (i < toks.size && toks[i].low in setOf("named", "called", "name", "is", ",")) { toks[i].used = true; i++ }
        while (i < toks.size && name.size < 4) {
            val t = toks[i]
            if (t.used || !t.isWord || t.low in CLIENT_STOP) break
            name.add(t); t.used = true; i++
        }
        if (name.isEmpty()) {
            // "Kavya new client 98400…": take words before the keyword
            toks.take(maxOf(kwIdx, 0)).filter { !it.used && it.isWord && it.low !in STOP && it.low !in COMMAND_W }.take(3).forEach { name.add(it); it.used = true }
        }
        // area: after a cue, else words left after the phone number
        var area: String? = null
        val cue = toks.indexOfFirst { !it.used && it.low in AREA_CUES }
        val areaWords = ArrayList<Tok>()
        if (cue >= 0) {
            toks[cue].used = true
            var j = cue + 1
            while (j < toks.size && areaWords.size < 4) {
                val t = toks[j]
                if (t.used || !(t.isWord || t.isNumber) || t.low in CLIENT_STOP) break
                areaWords.add(t); t.used = true; j++
            }
        } else {
            toks.filter { !it.used && it.isWord && it.low !in STOP && it.low !in COMMAND_W && it.low !in CLIENT_STOP }.take(4).forEach { areaWords.add(it); it.used = true }
        }
        if (areaWords.isNotEmpty()) area = TextKit.titleCase(areaWords.map { it.raw })
        return ParsedCommand.AddClient(TextKit.titleCase(name.map { it.raw }), f.phone, area, notes)
    }

    private val SVC_STOP = setOf("for", "at", "rs", "price", "rate", "of", "is", "cost", "costs", "charge", "charges", "called", "named", "a", "an", "the", "as", "please", "pls", "category", "under", "add", "new", "create", "with", "priced", "only", "each", "service", "product", "item", "treatment", ",")

    private fun buildAddService(toks: List<Tok>): ParsedCommand {
        val all = " " + toks.joinToString(" ") { it.low } + " "
        val isAddOn = Regex("\\b(addon|add on|extra)\\b").containsMatchIn(all.replaceFirst(Regex("\\b(add|new|create)( a| an| new| one)? "), " "))
        // mark the command phrase ("add service", "new add on", "add a package")
        val m = Regex("\\b(add|new|create)( a| an| new| one)? (service|product|package|item|addon|add on|treatment)\\b").find(all)
        if (m != null) {
            val phraseWords = m.value.trim().split(" ").size
            val startWord = all.substring(0, m.range.first).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
            for (k in startWord until (startWord + phraseWords).coerceAtMost(toks.size)) {
                // "package" is also part of names like "Bridal package": keep it only when it is the command word
                toks[k].used = true
            }
        }
        // explicit category
        var category: String? = null
        val catIdx = toks.indexOfFirst { !it.used && it.low in setOf("category", "under") }
        if (catIdx >= 0 && catIdx + 1 < toks.size) {
            val c = SERVICE_CATEGORIES.firstOrNull { it.lowercase() == toks[catIdx + 1].low }
            if (c != null) { category = c; toks[catIdx].used = true; toks[catIdx + 1].used = true }
        }
        val rate = toks.firstOrNull { !it.used && it.money != null && (it.marked || (it.num ?: 0.0) >= 10) }
        rate?.used = true
        val nameToks = toks.filter { !it.used && it.low !in SVC_STOP && !(it.isNumber) && it.low !in setOf("addon", "extra") && !(it.low == "on" && isAddOn) }
        val name = TextKit.titleCase(nameToks.map { it.raw })
        val low = nameToks.map { it.low }
        if (category == null) category = when {
            isAddOn -> "Add-ons"
            low.any { TextKit.stem(it) == "hair" || it in setOf("bun", "braid", "curls", "blowdry", "extensions", "extension") } -> "Hair"
            low.any { it == "saree" || TextKit.stem(it) == "draping" || it in setOf("dupatta", "pleating") } -> "Draping"
            low.any { TextKit.stem(it) == "mehendi" } -> "Mehendi"
            low.any { TextKit.stem(it) == "nail" || it in setOf("manicure", "pedicure", "gel", "acrylic") } -> "Nails"
            low.any { it in setOf("facial", "skin", "cleanup", "peel", "bleach", "wax", "waxing", "threading", "detan", "glow") } -> "Skin"
            low.any { it in setOf("groom", "beard", "men", "mens", "shave") } -> "Grooming"
            low.any { it in setOf("makeup", "lash", "lashes", "hd", "airbrush", "bridal", "glam", "look", "trial", "brows", "eyebrow", "tint") } -> "Makeup"
            else -> null
        }
        return ParsedCommand.AddService(name, rate?.money, category, isAddOn)
    }

    // ------------------------------------------------------------------ fact extraction

    private fun extractPhone(toks: List<Tok>): String? {
        for (i in toks.indices) {
            val t = toks[i]
            if (t.used) continue
            val d = t.low.filter { it.isDigit() }
            if (d.length != t.low.length - t.low.count { it == '-' }) continue
            val ph = when {
                d.length == 10 && d[0] in '6'..'9' -> d
                d.length == 12 && d.startsWith("91") && d[2] in '6'..'9' -> d.drop(2)
                d.length == 11 && d.startsWith("0") && d[1] in '6'..'9' -> d.drop(1)
                else -> null
            }
            if (ph != null) { t.used = true; return ph }
            // "98400 12345" (two halves) or "91 98400 12345"
            if (d.length == 5 && i + 1 < toks.size && toks[i + 1].low.length == 5 && toks[i + 1].low.all { it.isDigit() } && d[0] in '6'..'9') {
                t.used = true; toks[i + 1].used = true
                if (i > 0 && toks[i - 1].low == "91") toks[i - 1].used = true
                return d + toks[i + 1].low
            }
            if (d == "91" && i + 1 < toks.size) continue
        }
        return null
    }

    private fun inferDate(d: Int, m: Int, y: Int?, today: Long): Long? {
        val t = LocalDate.ofEpochDay(today)
        val year = when {
            y == null -> null
            y < 100 -> 2000 + y
            else -> y
        }
        return runCatching {
            if (year != null) LocalDate.of(year, m, d).toEpochDay()
            else {
                val c = LocalDate.of(t.year, m, d)
                // dates more than two months back roll to next year ("19 jan" said in December)
                if (c.toEpochDay() < today - 60) LocalDate.of(t.year + 1, m, d).toEpochDay() else c.toEpochDay()
            }
        }.getOrNull()
    }

    private fun extractDate(toks: List<Tok>, today: Long): Long? {
        fun dayOf(t: Tok?): Int? = t?.takeIf { !it.used }?.let { DAY_RE.matchEntire(it.low) }?.groupValues?.get(1)?.toInt()?.takeIf { it in 1..31 }
        fun yearOf(t: Tok?): Int? = t?.takeIf { !it.used }?.let { YEAR_RE.matchEntire(it.low) }?.groupValues?.get(1)?.toInt()
        for (i in toks.indices) {
            val t = toks[i]
            if (t.used) continue
            when (t.low) {
                "today", "tonight" -> { t.used = true; return today }
                "tomorrow" -> { t.used = true; return today + 1 }
                "dayaftertomorrow" -> { t.used = true; return today + 2 }
                "yesterday" -> { t.used = true; return today - 1 }
            }
            (NUMDATE_RE.matchEntire(t.low) ?: DOTDATE_RE.matchEntire(t.low))?.let { m ->
                val d = m.groupValues[1].toInt(); val mo = m.groupValues[2].toInt()
                val y = m.groupValues[3].takeIf { it.isNotEmpty() }?.toInt()
                if (d in 1..31 && mo in 1..12) {
                    val r = inferDate(d, mo, y, today)
                    if (r != null) { t.used = true; return r }
                }
            }
            val month = MONTHS[t.low]
            if (month != null) {
                val next = toks.getOrNull(i + 1)
                val prev = toks.getOrNull(i - 1)
                val prev2 = toks.getOrNull(i - 2)
                // MONTH day [year]
                val dn = dayOf(next)
                if (dn != null) {
                    val y = yearOf(toks.getOrNull(i + 2))
                    val r = inferDate(dn, month, y, today)
                    if (r != null) {
                        t.used = true; next!!.used = true; if (y != null) toks[i + 2].used = true
                        return r
                    }
                }
                // day [of] MONTH [year]
                val dp = dayOf(prev) ?: if (prev?.low == "of") dayOf(prev2) else null
                if (dp != null) {
                    val y = yearOf(next)
                    val r = inferDate(dp, month, y, today)
                    if (r != null) {
                        t.used = true; prev!!.used = true; if (prev.low == "of") prev2!!.used = true; if (y != null) next!!.used = true
                        return r
                    }
                }
            }
            val wd = WEEKDAYS[t.low]
            if (wd != null) {
                val mod = toks.getOrNull(i - 1)?.low
                val todayDow = LocalDate.ofEpochDay(today).dayOfWeek.value
                val delta = (wd - todayDow + 7) % 7
                val add = when (mod) {
                    "this" -> delta
                    "next" -> { val d = if (delta == 0) 7 else delta; if (todayDow + d <= 7) d + 7 else d }
                    else -> if (delta == 0) 7 else delta
                }
                t.used = true
                if (mod in setOf("this", "next", "coming", "upcoming")) toks[i - 1].used = true
                return today + add
            }
            // "on the 19th"
            val ord = Regex("^(\\d{1,2})(st|nd|rd|th)$").matchEntire(t.low)
            val monthNear = listOf(i - 1, i + 1, i + 2).any { MONTHS.containsKey(toks.getOrNull(it)?.low) }
            if (ord != null && !monthNear) {
                val d = ord.groupValues[1].toInt()
                val now = LocalDate.ofEpochDay(today)
                val r = runCatching {
                    val c = now.withDayOfMonth(d)
                    if (c.toEpochDay() < today) c.plusMonths(1).withDayOfMonth(d).toEpochDay() else c.toEpochDay()
                }.getOrNull()
                if (r != null) { t.used = true; return r }
            }
        }
        return null
    }

    private fun extractTime(toks: List<Tok>): Int? {
        for (i in toks.indices) {
            val t = toks[i]
            if (t.used) continue
            val m = TIME_RE.matchEntire(t.low) ?: continue
            var h = m.groupValues[1].toInt()
            val min = m.groupValues[2].takeIf { it.isNotEmpty() }?.toInt() ?: 0
            if (h > 23 || min > 59) continue
            // look ahead past "in the" / "oclock"
            var j = i + 1
            val skipped = ArrayList<Tok>()
            while (j < toks.size && toks[j].low in setOf("in", "the", "oclock") && skipped.size < 3) { skipped.add(toks[j]); j++ }
            val after = toks.getOrNull(j)?.takeIf { !it.used }?.low
            val before = toks.getOrNull(i - 1)?.takeIf { !it.used }?.low
            val isAm: Boolean? = when {
                after in AM_W -> true
                after in PM_W -> false
                before in AM_W -> true
                before in PM_W -> false
                else -> null
            }
            val oclock = skipped.any { it.low == "oclock" }
            val hasColon = t.low.contains(':')
            if (isAm != null) {
                if (h > 12) { /* 24h with a word: trust the number */ }
                else if (isAm && h == 12) h = 0
                else if (!isAm && h < 12) h += 12
                t.used = true; skipped.forEach { it.used = true }
                if (after in AM_W || after in PM_W) toks[j].used = true else toks[i - 1].used = true
                return h * 60 + min
            }
            if ((before == "at" || oclock || hasColon) && h in 0..23 && !(t.marked)) {
                if (h <= 12 && !hasColon || h <= 12 && hasColon && before == "at") {
                    // artists start early: 5–11 → morning, 12 → noon, 1–4 → afternoon
                    h = when (h) { in 5..11 -> h; 12 -> 12; else -> h + 12 }
                }
                t.used = true; skipped.forEach { it.used = true }
                if (before == "at") toks[i - 1].used = true
                return h * 60 + min
            }
        }
        return null
    }

    private fun extractMethod(toks: List<Tok>, f: Facts) {
        for (i in toks.indices) {
            val t = toks[i]
            if (t.used) continue
            val r: Pair<PayMethod, String?>? = when (t.low) {
                "gpay" -> PayMethod.UPI to "GPay"
                "phonepe" -> PayMethod.UPI to "PhonePe"
                "paytm" -> PayMethod.UPI to "Paytm"
                "bhim" -> PayMethod.UPI to "BHIM"
                "upi", "online", "qr", "scan", "scanner" -> PayMethod.UPI to null
                "cash", "liquid" -> PayMethod.CASH to null
                "card", "swipe", "pos" -> PayMethod.CARD to null
                "credit", "debit" -> if (toks.getOrNull(i + 1)?.low == "card") { toks[i + 1].used = true; PayMethod.CARD to null } else null
                "bank", "neft", "imps", "rtgs", "netbanking", "transfer" -> PayMethod.BANK_TRANSFER to null
                "cheque" -> PayMethod.OTHER to null
                else -> null
            }
            if (r != null) {
                t.used = true
                if (toks.getOrNull(i + 1)?.low in setOf("transfer", "account")) toks[i + 1].used = true
                if (toks.getOrNull(i - 1)?.low in setOf("by", "via", "through", "in", "on", "using", "thru")) toks[i - 1].used = true
                if (f.method == null || (f.method == PayMethod.UPI && f.upiApp == null && r.second != null)) { f.method = r.first; f.upiApp = r.second ?: f.upiApp }
            }
        }
    }

    private fun extractPeople(toks: List<Tok>): Int? {
        for (i in toks.indices) {
            val t = toks[i]
            if (t.used || t.marked) continue
            val n = t.num ?: continue
            if (n != Math.floor(n) || n < 1 || n > 60) continue
            val next = toks.getOrNull(i + 1)?.low
            if (next in PEOPLE_W || next == "people") {
                t.used = true; toks[i + 1].used = true
                if (toks.getOrNull(i - 1)?.low == "for") toks[i - 1].used = true
                return n.toInt()
            }
        }
        return null
    }

    private fun detectOccasion(toks: List<Tok>): String? {
        for (i in toks.indices) {
            val w = toks[i].low
            OCCASION_MAP[w]?.let { return it }
            if (w == "mehendi" && (toks.getOrNull(i + 1)?.low in MEHENDI_CUES)) return "Mehendi"
        }
        return null
    }

    private fun findMoneyNear(toks: List<Tok>, i: Int, dir: Int): Pair<Tok, List<Tok>>? {
        var j = i + dir
        val skipped = ArrayList<Tok>()
        while (j in toks.indices && skipped.size < 3) {
            val u = toks[j]
            if (!u.used && u.money != null) return u to skipped
            if (u.low in FILLER || (u.used && u.money == null)) { skipped.add(u); j += dir; continue }
            break
        }
        return null
    }

    private fun extractAdvance(toks: List<Tok>, payVerbsToo: Boolean): Long? {
        for (i in toks.indices) {
            val t = toks[i]
            if (t.used || t.low !in ADV_W) continue
            val moneyCount = toks.count { !it.used && it.money != null }
            val hit = findMoneyNear(toks, i, +1) ?: if (moneyCount >= 2) findMoneyNear(toks, i, -1) else null
            t.used = true
            if (hit != null) {
                hit.first.used = true
                hit.second.forEach { if (it.low in FILLER) it.used = true }
                return hit.first.money
            }
        }
        if (payVerbsToo) for (i in toks.indices) {
            val t = toks[i]
            if (t.used || t.low !in PAY_VERBS) continue
            val hit = findMoneyNear(toks, i, +1) ?: continue
            t.used = true; hit.first.used = true
            hit.second.forEach { if (it.low in FILLER) it.used = true }
            return hit.first.money
        }
        return null
    }

    private fun extractDiscount(toks: List<Tok>): DiscountDraft? {
        for (i in toks.indices) {
            val t = toks[i]
            if (t.used || t.low !in DISC_W) continue
            // forward: "discount 10%", "discount of rs 500"
            var j = i + 1
            while (j < toks.size && toks[j].low in setOf("of", "rs", "flat", "is", "a")) j++
            val fwd = toks.getOrNull(j)?.takeIf { !it.used && it.num != null }
            val target: Tok?
            var pctTok: Tok? = null
            if (fwd != null) {
                target = fwd
                toks.getOrNull(j + 1)?.takeIf { it.low in setOf("%", "percent", "pc", "percentage") }?.let { pctTok = it }
            } else {
                // backward: "10% off", "500 less"
                var k = i - 1
                val p = toks.getOrNull(k)?.takeIf { it.low in setOf("%", "percent", "pc", "percentage") }
                if (p != null) { pctTok = p; k-- }
                target = toks.getOrNull(k)?.takeIf { !it.used && it.num != null }
            }
            if (target == null) { if (t.low == "discount") t.used = true; continue }
            t.used = true; target.used = true; pctTok?.used = true
            for (k in minOf(i, toks.indexOf(target))..maxOf(i, toks.indexOf(target))) if (toks[k].low in setOf("of", "rs", "flat", "is", "a")) toks[k].used = true
            return if (pctTok != null) DiscountDraft(true, Math.round((target.num ?: 0.0) * 100)) else DiscountDraft(false, target.money ?: 0)
        }
        return null
    }

    private fun extractVenue(toks: List<Tok>, vocab: Set<String>): String? {
        for (i in toks.indices) {
            val t = toks[i]
            if (t.used || t.low !in setOf("at", "venue", "location", "place")) continue
            val words = ArrayList<Tok>()
            var j = i + 1
            if (toks.getOrNull(j)?.low in setOf("is", "the")) j++
            while (j < toks.size && words.size < 5) {
                val u = toks[j]
                if (u.used || u.low in SEP || u.low in setOf("for", "on", "by", "with", "from", "advance", "adv", "rs", "paid", "and", "to") || OCCASION_MAP.containsKey(u.low) || u.low in vocab) break
                if (u.isNumber && u.money != null && (u.marked || (u.num ?: 0.0) >= 100)) break
                words.add(u); j++
            }
            if (words.isNotEmpty() && words.any { it.isWord }) {
                t.used = true; words.forEach { it.used = true }
                if (j - i > words.size + 1) toks[i + 1].used = true
                return TextKit.titleCase(words.map { it.raw })
            }
        }
        return null
    }

    private fun expenseCategory(toks: List<Tok>): ExpenseCategory? {
        val words = toks.map { it.low }
        for ((cat, set) in EXPENSE_CATS) if (words.any { it in set }) return cat
        if (UTILITY_BILL.containsMatchIn(" " + words.joinToString(" ") + " ")) return ExpenseCategory.RENT
        return null
    }

    private fun markWords(toks: List<Tok>, words: Set<String>) { toks.forEach { if (it.low in words) it.used = true } }

    // ------------------------------------------------------------------ clients

    private val NAME_PRE = setOf("for", "from", "to", "client", "bill", "invoice", "book", "remind", "quote", "quotation", "estimate", "booking", "of", "by")
    private val NAME_POST = setOf("paid", "gave", "sent", "has", "owes", "balance", "for", "transferred", "pending", "booking", "bill")

    private fun serviceVocab(ctx: ParseContext): Set<String> {
        val s = HashSet<String>(BEAUTY_WORDS)
        ctx.services.forEach { svc -> TextKit.nameWords(svc.name).forEach { s.add(it); s.add(TextKit.stem(it)) } }
        return s
    }

    private fun isNameCandidate(t: Tok): Boolean =
        !t.used && t.isWord && t.low.length >= 2 && t.low !in STOP && t.low !in COMMAND_W && t.low !in QUOTE_W && t.low !in BILL_W && t.low !in BOOK_W &&
            t.low !in PAY_W && t.low !in EXP_W && t.low !in ADV_W && t.low !in DISC_W && t.low !in SEP && !OCCASION_MAP.containsKey(t.low) &&
            !MONTHS.containsKey(t.low) && !WEEKDAYS.containsKey(t.low) && t.low !in PEOPLE_W && t.low != "mehendi"

    /**
     * Find who the sentence is about. Order: phone number → exact full name → exact single name word (first or last)
     * → fuzzy match of the likely name span (Levenshtein) → new client from that span.
     * With [mark] = false nothing is consumed (used for intent peeking).
     */
    private fun resolveClient(toks: List<Tok>, ctx: ParseContext, phone: String?, vocab: Set<String>, allowNew: Boolean, mark: Boolean = true): ClientRef? {
        if (phone != null) {
            ctx.clients.firstOrNull { it.phone.filter(Char::isDigit).takeLast(10) == phone }?.let { return ClientRef.Existing(it.id, it.name) }
        }
        val cands = toks.withIndex().filter { (_, t) -> isNameCandidate(t) }
        // exact: full name sequence, then any single word of a saved name
        data class Hit(val client: CtxClient, val score: Int, val toks: List<Tok>)
        val hits = ArrayList<Hit>()
        for (c in ctx.clients) {
            val nw = TextKit.nameWords(c.name)
            if (nw.isEmpty()) continue
            var best: Hit? = null
            if (nw.size >= 2) {
                for (i in 0..toks.size - nw.size) {
                    val seq = toks.subList(i, i + nw.size)
                    if (seq.all { !it.used } && seq.map { it.low } == nw) { best = Hit(c, 10 + nw.size, seq); break }
                }
            }
            if (best == null) {
                for ((_, t) in cands) {
                    if (t.low.length >= 3 && t.low in nw && (t.low == nw[0] || t.low !in vocab)) {
                        val s = if (t.low == nw[0]) 5 else 4
                        if (best == null || s > best.score) best = Hit(c, s, listOf(t))
                    }
                }
            }
            if (best != null) hits.add(best)
        }
        if (hits.isNotEmpty()) {
            val top = hits.maxOf { it.score }
            val tops = hits.filter { it.score == top }
            if (mark) tops.flatMap { it.toks }.forEach { it.used = true }
            return if (tops.size == 1) ClientRef.Existing(tops[0].client.id, tops[0].client.name)
            else ClientRef.Ambiguous(tops.map { it.client }, tops[0].toks.joinToString(" ") { it.raw })
        }
        // likely name span
        val spanCands = cands.filter { (_, t) -> t.low !in vocab && TextKit.stem(t.low) !in vocab }
        if (spanCands.isEmpty()) return null
        val start = spanCands.firstOrNull { (i, _) -> toks.getOrNull(i - 1)?.low in NAME_PRE || toks.getOrNull(i + 1)?.low in NAME_POST } ?: spanCands.first()
        val span = arrayListOf(start.value)
        var k = start.index + 1
        while (span.size < 3 && k < toks.size) {
            val t = toks[k]
            if (!isNameCandidate(t) || t.low in vocab || !t.raw[0].isUpperCase() || !span.last().raw[0].isUpperCase()) break
            span.add(t); k++
        }
        // fuzzy
        var bestD = Int.MAX_VALUE
        val fuzzy = ArrayList<CtxClient>()
        for (c in ctx.clients) {
            val nw = TextKit.nameWords(c.name)
            var d = nw.mapNotNull { TextKit.nameDistanceOk(span[0].low, it) }.minOrNull()
            if (span.size > 1) TextKit.nameDistanceOk(span.joinToString(" ") { it.low }, nw.joinToString(" "))?.let { d = minOf(d ?: it, it) }
            if (d == null) continue
            if (d < bestD) { bestD = d; fuzzy.clear(); fuzzy.add(c) } else if (d == bestD) fuzzy.add(c)
        }
        if (fuzzy.isNotEmpty()) {
            if (mark) span.forEach { it.used = true }
            return if (fuzzy.size == 1) ClientRef.Existing(fuzzy[0].id, fuzzy[0].name) else ClientRef.Ambiguous(fuzzy, span.joinToString(" ") { it.raw })
        }
        if (!allowNew) return null
        if (mark) span.forEach { it.used = true }
        return ClientRef.New(TextKit.titleCase(span.map { it.raw }), phone)
    }

    // ------------------------------------------------------------------ services / items

    data class ServiceMatch(val service: CtxService, val desc: String, val full: Boolean)

    /** Best catalogue service for the spoken words, or null. Exposed for tests. */
    fun matchService(words: List<String>, services: List<CtxService>): ServiceMatch? {
        val spoken = words.filter { it.length >= 2 && it !in STOP && it !in COMMAND_W }
        if (spoken.isEmpty()) return null
        var best: Triple<CtxService, Double, Int>? = null
        var bestExtras: List<String> = emptyList()
        for (s in services) {
            val st = TextKit.nameWords(s.name).filter { it !in SERVICE_NAME_STOP }
            if (st.isEmpty()) continue
            val matchedS = st.filter { w -> spoken.any { TextKit.similar(it, w) } }
            val significant = matchedS.any { it !in GENERIC } || (st.all { it in GENERIC } && matchedS.size == st.size)
            if (!significant) continue
            val matchedSpoken = spoken.filter { sp -> st.any { TextKit.similar(sp, it) } }
            val considered = spoken.filter { it in matchedSpoken || !OCCASION_MAP.containsKey(it) }
            val cov = matchedS.size.toDouble() / st.size
            val prec = if (considered.isEmpty()) 1.0 else matchedSpoken.size.toDouble() / considered.size
            val score = cov * 0.65 + prec * 0.35
            if (score < 0.55) continue
            if (best == null || score > best.second + 1e-9 || (Math.abs(score - best.second) < 1e-9 && matchedS.size > best.third)) {
                best = Triple(s, score, matchedS.size)
                bestExtras = spoken.filter { it !in matchedSpoken && !OCCASION_MAP.containsKey(it) && it !in GENERIC }
            }
        }
        val b = best ?: return null
        val desc = if (bestExtras.isEmpty()) b.first.name else b.first.name + " (" + TextKit.titleCase(bestExtras) + ")"
        return ServiceMatch(b.first, desc, bestExtras.isEmpty())
    }

    private val ITEM_SKIP = STOP + COMMAND_W + QUOTE_W + BILL_W + setOf("x", "nos", "pcs", "each", "per")

    private fun isPriceTok(t: Tok) = t.money != null && (t.marked || (t.num ?: 0.0) >= 50 || (t.num ?: 0.0) != Math.floor(t.num ?: 0.0))

    private fun parseItems(toks: List<Tok>, ctx: ParseContext, f: Facts): List<ItemDraft> {
        // split into segments: separators, consumed tokens, and "text … price" boundaries
        val segs = ArrayList<MutableList<Tok>>()
        var cur = ArrayList<Tok>()
        fun close() { if (cur.isNotEmpty()) segs.add(cur); cur = ArrayList() }
        for (t in toks) {
            if (t.used || t.low in SEP) { close(); continue }
            cur.add(t)
            if (isPriceTok(t) && cur.any { it.isWord && it.low !in ITEM_SKIP }) close()
        }
        close()

        val items = ArrayList<ItemDraft>()
        val catalogueRated = HashSet<Int>()   // items whose rate came from the catalogue, not from the user
        for (seg in segs) {
            var qty: Int? = null
            var price: Long? = null
            val words = ArrayList<Tok>()
            var i = 0
            while (i < seg.size) {
                val t = seg[i]
                val next = seg.getOrNull(i + 1)
                when {
                    t.low == "x" && next?.num != null -> { qty = next.num!!.toInt(); i++ }
                    t.num != null && next?.low == "x" -> { qty = t.num!!.toInt(); i++ }
                    t.num != null && !isPriceTok(t) && qty == null -> qty = t.num!!.toInt()
                    t.money != null && price == null -> price = t.money
                    t.money != null -> {}
                    t.isWord && t.low !in ITEM_SKIP -> words.add(t)
                }
                i++
            }
            seg.forEach { it.used = true }
            val q = (qty ?: 1).coerceIn(1, 999)
            if (words.isEmpty()) {
                if (price == null) continue
                val last = items.lastOrNull()
                val lastIdx = items.size - 1
                if (last != null && (last.ratePaise == null || lastIdx in catalogueRated)) {
                    items[lastIdx] = last.copy(ratePaise = price); catalogueRated.remove(lastIdx)
                }
                else items.add(ItemDraft(defaultDesc(f.occasion, ctx), defaultService(f.occasion, ctx)?.id, q, price))
                continue
            }
            val m = matchService(words.map { it.low }, ctx.services)
            if (m != null) {
                if (price == null) catalogueRated.add(items.size)
                items.add(ItemDraft(m.desc, m.service.id, if (qty == null && f.people != null) f.people!! else q, price ?: m.service.ratePaise.takeIf { it > 0 }))
            }
            else {
                val onlyOccasion = words.all { OCCASION_MAP.containsKey(it.low) }
                val desc = if (onlyOccasion) defaultDesc(OCCASION_MAP[words[0].low], ctx) else TextKit.titleCase(words.map { it.raw })
                items.add(ItemDraft(desc, if (onlyOccasion) defaultService(OCCASION_MAP[words[0].low], ctx)?.id else null, q, price))
            }
        }
        if (items.isEmpty() && f.occasion != null) {
            val s = defaultService(f.occasion, ctx)
            items.add(ItemDraft(s?.name ?: "${f.occasion} makeup", s?.id, f.people ?: 1, s?.ratePaise?.takeIf { it > 0 }))
        }
        return items
    }

    private fun defaultService(occasion: String?, ctx: ParseContext): CtxService? =
        occasion?.let { matchService(listOf(it.lowercase()), ctx.services)?.takeIf { m -> m.full }?.service }

    private fun defaultDesc(occasion: String?, ctx: ParseContext): String =
        defaultService(occasion, ctx)?.name ?: occasion?.let { "$it makeup" } ?: "Service"
}
