package com.lincyapps.studioledger.domain.assistant

import com.lincyapps.studioledger.data.ExpenseCategory
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.domain.assistant.ParsedCommand.AddClient
import com.lincyapps.studioledger.domain.assistant.ParsedCommand.AddExpense
import com.lincyapps.studioledger.domain.assistant.ParsedCommand.AddService
import com.lincyapps.studioledger.domain.assistant.ParsedCommand.NewBill
import com.lincyapps.studioledger.domain.assistant.ParsedCommand.NewBooking
import com.lincyapps.studioledger.domain.assistant.ParsedCommand.Query
import com.lincyapps.studioledger.domain.assistant.ParsedCommand.RecordPayment
import com.lincyapps.studioledger.domain.assistant.ParsedCommand.Remind
import com.lincyapps.studioledger.domain.assistant.ParsedCommand.Unknown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.LocalDate

class CommandParserTest {

    // Saturday, 19 Dec 2026
    private val today = LocalDate.of(2026, 12, 19).toEpochDay()
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

    private val ctx = ParseContext(
        clients = listOf(
            CtxClient("c-priya", "Priya Raman", "9840011111"),
            CtxClient("c-meena", "Meena", "9840022222"),
            CtxClient("c-divya", "Divya Shankar", ""),
            CtxClient("c-anu1", "Anu Krishnan", "9840033333"),
            CtxClient("c-anu2", "Anu Mathew", "9840044444"),
        ),
        services = listOf(
            CtxService("s-bridal", "Bridal Makeup", "Makeup", 15_000_00),
            CtxService("s-hd", "HD Makeup", "Makeup", 8_000_00),
            CtxService("s-party", "Party Makeup", "Makeup", 3_500_00),
            CtxService("s-eng", "Engagement Makeup", "Makeup", 7_000_00),
            CtxService("s-trial", "Trial Makeup", "Makeup", 2_000_00),
            CtxService("s-hair", "Hairstyling", "Hair", 2_000_00),
            CtxService("s-saree", "Saree Draping", "Draping", 800_00),
            CtxService("s-mehendi", "Mehendi (per hand)", "Mehendi", 1_000_00),
            CtxService("s-premium", "Premium Bridal Package", "Makeup", 25_000_00),
            CtxService("s-travel", "Travel / outstation", "Add-ons", 1_500_00, isAddOn = true),
        ),
        today = today,
    )

    private fun p(s: String) = CommandParser.parse(s, ctx)
    private inline fun <reified T> parseAs(s: String): T {
        val r = p(s)
        if (r !is T) fail("\"$s\" parsed as $r, expected ${T::class.simpleName}")
        return r as T
    }
    private fun existing(r: ClientRef?, id: String) {
        assertTrue("expected $id, got $r", r is ClientRef.Existing && r.id == id)
    }

    // ---------------- bills ----------------

    @Test fun billWithAdvanceAndUpiApp() {
        val b = parseAs<NewBill>("bill Priya bridal makeup 15000 advance 5000 gpay")
        existing(b.client, "c-priya")
        assertEquals(1, b.items.size)
        assertEquals("Bridal Makeup", b.items[0].desc)
        assertEquals("s-bridal", b.items[0].serviceId)
        assertEquals(15_000_00L, b.items[0].ratePaise)
        assertEquals(5_000_00L, b.advancePaise)
        assertEquals(PayMethod.UPI, b.method)
        assertEquals("GPay", b.upiApp)
        assertEquals("Bridal", b.occasion)
        assertEquals(false, b.quotation)
    }

    @Test fun quotationWithKAndQuantity() {
        val b = parseAs<NewBill>("quotation for Divya premium bride 20k plus 2 saree draping")
        assertTrue(b.quotation)
        existing(b.client, "c-divya")
        assertEquals(2, b.items.size)
        assertEquals("s-premium", b.items[0].serviceId)
        assertEquals(20_000_00L, b.items[0].ratePaise)
        assertEquals("s-saree", b.items[1].serviceId)
        assertEquals(2, b.items[1].qty)
        assertEquals(800_00L, b.items[1].ratePaise)   // catalogue rate when no price is said
    }

    @Test fun makeABillTypedWithRupeeSymbolAndCommas() {
        val b = parseAs<NewBill>("make a bill for Meena party makeup ₹3,500 and hairstyling")
        existing(b.client, "c-meena")
        assertEquals(listOf("s-party", "s-hair"), b.items.map { it.serviceId })
        assertEquals(listOf(3_500_00L, 2_000_00L), b.items.map { it.ratePaise })
    }

    @Test fun invoiceNewClientWithDiscountPercent() {
        val b = parseAs<NewBill>("invoice Kavya engagement makeup 7000 10% discount")
        assertTrue(b.client is ClientRef.New)
        assertEquals("Kavya", (b.client as ClientRef.New).name)
        assertEquals(DiscountDraft(true, 1000), b.discount)
        assertEquals("s-eng", b.items.single().serviceId)
    }

    @Test fun flatDiscountAndSlashDashAmount() {
        val b = parseAs<NewBill>("bill Meena bridal makeup 18000/- discount 1000 cash")
        assertEquals(18_000_00L, b.items.single().ratePaise)
        assertEquals(DiscountDraft(false, 1_000_00), b.discount)
        assertEquals(PayMethod.CASH, b.method)
    }

    @Test fun lakhAmounts() {
        assertEquals(1_50_000_00L, parseAs<NewBill>("bill Priya bridal package 1.5 lakh").items.single().ratePaise)
        assertEquals(2_50_000_00L, parseAs<NewBill>("bill Priya bridal makeup 2.5L").items.single().ratePaise)
        assertEquals(15_000_00L, parseAs<NewBill>("bill Priya bridal makeup 15 thousand").items.single().ratePaise)
        assertEquals(2_000_00L, parseAs<NewBill>("bill Priya trial rs 2000").items.single().ratePaise)
        assertEquals(2_000_00L, parseAs<NewBill>("bill Priya trial rs.2000").items.single().ratePaise)
    }

    @Test fun quantityWithXSuffixAndPeople() {
        val b = parseAs<NewBill>("bill Meena saree draping x3")
        assertEquals(3, b.items.single().qty)
        val p = parseAs<NewBill>("bill Divya party makeup for 3 people 3000")
        assertEquals(3, p.items.single().qty)
        assertEquals(3_000_00L, p.items.single().ratePaise)
    }

    @Test fun estimateWithEventDate() {
        val b = parseAs<NewBill>("estimate for Divya bridal makeup on 19th january 2027")
        assertTrue(b.quotation)
        assertEquals(day(2027, 1, 19), b.date)
        assertEquals(15_000_00L, b.items.single().ratePaise)
    }

    @Test fun billFullyPaidSetsAdvanceToTotal() {
        val b = parseAs<NewBill>("bill Meena party makeup 3500 fully paid phonepe")
        assertEquals(3_500_00L, b.advancePaise)
        assertEquals("PhonePe", b.upiApp)
    }

    @Test fun ambiguousFirstName() {
        val b = parseAs<NewBill>("bill Anu hd makeup 8000")
        assertTrue(b.client is ClientRef.Ambiguous)
        assertEquals(setOf("c-anu1", "c-anu2"), (b.client as ClientRef.Ambiguous).candidates.map { it.id }.toSet())
        existing(parseAs<NewBill>("bill Anu Mathew hd makeup").client, "c-anu2")
    }

    @Test fun fuzzyClientName() {
        existing(parseAs<NewBill>("bill Pria bridal makeup 15000").client, "c-priya")
        existing(parseAs<RecordPayment>("Meenaa paid 2000").client, "c-meena")
    }

    @Test fun phoneNumberPicksClient() {
        existing(parseAs<RecordPayment>("received 4000 from 98400 44444").client, "c-anu2")
    }

    @Test fun tanglishBill() {
        val b = parseAs<NewBill>("Divya ku bridal makeup bill podu 18000")
        existing(b.client, "c-divya")
        assertEquals(18_000_00L, b.items.single().ratePaise)
    }

    // ---------------- bookings ----------------

    @Test fun bookingWithDateServiceRateAdvance() {
        val b = parseAs<NewBooking>("book Moni 19 Jan reception HD makeup 15000 advance 2000")
        assertTrue(b.client is ClientRef.New)
        assertEquals("Moni", (b.client as ClientRef.New).name)
        assertEquals(day(2027, 1, 19), b.date)
        assertEquals("Reception", b.occasion)
        assertEquals("s-hd", b.serviceId)
        assertEquals(15_000_00L, b.ratePaise)
        assertEquals(2_000_00L, b.advancePaise)
        assertEquals(false, b.makeInvoice)
    }

    @Test fun addEventWithTimeVenueAndWeekday() {
        val b = parseAs<NewBooking>("add event Priya next friday 6:30pm sangeet at Savera Hotel")
        existing(b.client, "c-priya")
        assertEquals(day(2026, 12, 25), b.date)
        assertEquals(18 * 60 + 30, b.startMin)
        assertEquals("Sangeet", b.occasion)
        assertEquals("Savera Hotel", b.venue)
    }

    @Test fun scheduleMorningTimeAndNumericDate() {
        val b = parseAs<NewBooking>("schedule Meena 5.30 morning 19-01-2027 muhurtham bridal makeup")
        assertEquals(5 * 60 + 30, b.startMin)
        assertEquals(day(2027, 1, 19), b.date)
        assertEquals("Bridal", b.occasion)
        assertEquals("s-bridal", b.serviceId)
        assertEquals(15_000_00L, b.ratePaise)
    }

    @Test fun bookingEveningFirstThisSundayAndInvoice() {
        val b = parseAs<NewBooking>("book Divya this sunday evening 6 nikah and make invoice")
        assertEquals(day(2026, 12, 20), b.date)
        assertEquals(18 * 60, b.startMin)
        assertEquals("Bridal", b.occasion)
        assertTrue(b.makeInvoice)
    }

    @Test fun bookingTomorrowSlashDateAndPeople() {
        val b = parseAs<NewBooking>("booking for Meena tomorrow 6 am party makeup for 4 people")
        assertEquals(today + 1, b.date)
        assertEquals(6 * 60, b.startMin)
        assertEquals(4, b.people)
        assertEquals("s-party", b.serviceId)
        assertEquals(day(2027, 1, 5), parseAs<NewBooking>("book Priya 5/1 engagement").date)
        assertEquals(day(2027, 2, 14), parseAs<NewBooking>("book Priya feb 14 engagement").date)
        assertEquals(today + 2, parseAs<NewBooking>("book Priya day after tomorrow trial").date)
    }

    @Test fun tanglishTomorrowBooking() {
        val b = parseAs<NewBooking>("nalaiku Meena ku booking 7 am haldi")
        assertEquals(today + 1, b.date)
        assertEquals(7 * 60, b.startMin)
        assertEquals("Haldi", b.occasion)
        existing(b.client, "c-meena")
    }

    // ---------------- clients / services / expenses ----------------

    @Test fun addClientWithPhoneAndArea() {
        val c = parseAs<AddClient>("add client Kavya 9840012345 Ambattur")
        assertEquals("Kavya", c.name)
        assertEquals("9840012345", c.phone)
        assertEquals("Ambattur", c.area)
    }

    @Test fun newCustomerWithPlus91AreaCueAndNotes() {
        val c = parseAs<AddClient>("new customer Lakshmi Narayanan +91 98400 55555 from Anna Nagar allergic to latex")
        assertEquals("Lakshmi Narayanan", c.name)
        assertEquals("9840055555", c.phone)
        assertEquals("Anna Nagar", c.area)
        assertEquals("Allergic to latex", c.notes)
    }

    @Test fun addService() {
        val s = parseAs<AddService>("add service Lash lift 1200")
        assertEquals("Lash Lift", s.name)
        assertEquals(1_200_00L, s.ratePaise)
        assertEquals("Makeup", s.category)
        assertEquals(false, s.isAddOn)
    }

    @Test fun addProductAndPackageAndAddOn() {
        val p = parseAs<AddService>("add product hair extensions 2500")
        assertEquals("Hair Extensions", p.name)
        assertEquals("Hair", p.category)
        val pk = parseAs<AddService>("new package Silver bridal 30k")
        assertEquals("Silver Bridal", pk.name)
        assertEquals(30_000_00L, pk.ratePaise)
        val a = parseAs<AddService>("add an add-on early morning start 1000")
        assertTrue(a.isAddOn)
        assertEquals("Add-ons", a.category)
        assertEquals("Early Morning Start", a.name)
    }

    @Test fun expenses() {
        val e = parseAs<AddExpense>("spent 800 on travel")
        assertEquals(80_000L, e.amountPaise)
        assertEquals(ExpenseCategory.TRAVEL, e.category)
        assertEquals("Travel", e.note)
        val k = parseAs<AddExpense>("bought lashes and glue 1,250 gpay yesterday")
        assertEquals(ExpenseCategory.KIT, k.category)
        assertEquals(1_250_00L, k.amountPaise)
        assertEquals(today - 1, k.date)
        assertEquals(PayMethod.UPI, k.method)
        val r = parseAs<AddExpense>("paid electricity bill 1200")
        assertEquals(ExpenseCategory.RENT, r.category)
        val a = parseAs<AddExpense>("paid assistant 1500 cash")
        assertEquals(ExpenseCategory.ASSISTANT, a.category)
        assertEquals(ExpenseCategory.STAY, parseAs<AddExpense>("expense hotel stay 2,000").category)
    }

    // ---------------- payments ----------------

    @Test fun paymentByPhonePe() {
        val r = parseAs<RecordPayment>("Priya paid 3000 by phonepe")
        existing(r.client, "c-priya")
        assertEquals(3_000_00L, r.amountPaise)
        assertEquals(PayMethod.UPI, r.method)
        assertEquals("PhonePe", r.upiApp)
    }

    @Test fun gotCashFrom() {
        val r = parseAs<RecordPayment>("got 5k cash from Meena")
        existing(r.client, "c-meena")
        assertEquals(5_000_00L, r.amountPaise)
        assertEquals(PayMethod.CASH, r.method)
    }

    @Test fun receivedBankTransferAndGooglePay() {
        val r = parseAs<RecordPayment>("received 10,000 from Divya by bank transfer")
        assertEquals(PayMethod.BANK_TRANSFER, r.method)
        assertEquals(10_000_00L, r.amountPaise)
        val g = parseAs<RecordPayment>("payment 2500 Meena google pay")
        assertEquals("GPay", g.upiApp)
    }

    @Test fun tanglishPayment() {
        val r = parseAs<RecordPayment>("Priya kitta 5000 vanthuchu gpay")
        existing(r.client, "c-priya")
        assertEquals(5_000_00L, r.amountPaise)
        assertEquals("GPay", r.upiApp)
    }

    @Test fun bareNameAndAmountIsPayment() {
        val r = parseAs<RecordPayment>("Meena 2000 paytm")
        existing(r.client, "c-meena")
        assertEquals("Paytm", r.upiApp)
    }

    // ---------------- questions ----------------

    @Test fun duesQueries() {
        assertEquals(QueryKind.DUES, parseAs<Query>("who owes me").kind)
        assertEquals(QueryKind.DUES, parseAs<Query>("pending payments").kind)
        assertEquals(QueryKind.DUES, parseAs<Query>("show dues").kind)
        val q = parseAs<Query>("how much does Priya owe")
        assertEquals(QueryKind.CLIENT_DUES, q.kind)
        existing(q.client, "c-priya")
        assertEquals(QueryKind.CLIENT_DUES, parseAs<Query>("Meena balance").kind)
    }

    @Test fun dayQueries() {
        assertEquals(QueryKind.TODAY, parseAs<Query>("today bookings").kind)
        assertEquals(QueryKind.TODAY, parseAs<Query>("what's on today?").kind)
        assertEquals(QueryKind.TOMORROW, parseAs<Query>("tomorrow's bookings").kind)
        assertEquals(QueryKind.TOMORROW, parseAs<Query>("nalaiku enna booking").kind)
        assertEquals(QueryKind.WEEK, parseAs<Query>("how many bookings this week").kind)
        val d = parseAs<Query>("am I free on 19 jan")
        assertEquals(QueryKind.DATE, d.kind)
        assertEquals(day(2027, 1, 19), d.date)
        assertEquals(QueryKind.NEXT_BOOKING, parseAs<Query>("when is my next booking").kind)
    }

    @Test fun incomeQueries() {
        assertEquals(QueryKind.MONTH_INCOME, parseAs<Query>("how much did I earn this month").kind)
        assertEquals(QueryKind.MONTH_INCOME, parseAs<Query>("this month income").kind)
        assertEquals(QueryKind.MONTH_INCOME, parseAs<Query>("how much did I spend this month").kind)
    }

    @Test fun remind() {
        existing(parseAs<Remind>("remind Priya").client, "c-priya")
        existing(parseAs<Remind>("send reminder to Meena on whatsapp").client, "c-meena")
        assertEquals(QueryKind.DUES, parseAs<Query>("remind everyone").kind)
    }

    @Test fun unknownGivesExamples() {
        val u = parseAs<Unknown>("hello there")
        assertEquals(3, u.hints.size)
        assertTrue(u.hints[0].startsWith("bill Priya"))
        assertTrue(p("") is Unknown)
    }

    // ---------------- building blocks ----------------

    @Test fun serviceFuzzyMatching() {
        assertEquals("s-saree", CommandParser.matchService(listOf("sari", "drapping"), ctx.services)?.service?.id)
        assertEquals("s-hair", CommandParser.matchService(listOf("hair"), ctx.services)?.service?.id)
        assertEquals("s-mehendi", CommandParser.matchService(listOf("mehndi", "hands"), ctx.services)?.service?.id)
        assertNull(CommandParser.matchService(listOf("makeup"), ctx.services))
    }

    @Test fun levenshtein() {
        assertEquals(1, TextKit.levenshtein("priya", "pria"))
        assertEquals(2, TextKit.levenshtein("meena", "mina"))
        assertEquals(0, TextKit.levenshtein("a", "a"))
    }

    @Test fun lastYearRollover() {
        // "10 dec" said on 19 Dec is recent past (expenses); "19 jan" is next year.
        assertEquals(day(2026, 12, 10), parseAs<AddExpense>("spent 500 on petrol 10 dec").date)
    }
}
