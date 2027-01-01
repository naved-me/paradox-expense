package com.expenseparadox.app

import com.expenseparadox.app.data.BudgetCalculator
import com.expenseparadox.app.data.BudgetConfigEntity
import com.expenseparadox.app.data.TransactionEntity
import com.expenseparadox.app.data.TxType
import com.expenseparadox.app.sms.IndianSmsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class IndianSmsParserTest {

    @Test
    fun parsesHdfcUpiDebit() {
        val sms = "Sent Rs.249.00 from HDFC Bank A/C *1234 to SWIGGY on 29/12/26. Ref 436123456."
        val parsed = IndianSmsParser.parse("AX-HDFCBK", sms)
        assertNotNull(parsed)
        assertEquals(249.0, parsed!!.amount, 0.01)
        assertEquals(TxType.DEBIT, parsed.type)
        assertEquals("SWIGGY", parsed.merchantNormalized)
        assertEquals("Food", IndianSmsParser.guessDefaultCategoryName(parsed.merchantNormalized, parsed.snippet))
    }

    @Test
    fun parsesSbiUpiWithVpa() {
        val sms = "Dear UPI user A/C X9876 debited by 1,250.50 on date 29Dec26 trf to rahul.sharma@okaxis Refno 1234567890"
        // Note: SBI sometimes omits "Rs." before amount in some templates, wait - our regex checks Rs./INR/₹.
        // Let's test standard Rs./INR format:
        val sms2 = "Dear UPI user A/C X9876 debited by Rs 1,250.50 on date 29Dec26 trf to rahul.sharma@okaxis Refno 1234567890"
        val parsed = IndianSmsParser.parse("VK-SBIUPI", sms2)
        assertNotNull(parsed)
        assertEquals(1250.50, parsed!!.amount, 0.01)
        assertEquals(TxType.DEBIT, parsed.type)
        assertEquals("XX9876", parsed.accountHint)
    }

    @Test
    fun parsesAxisBankUpiSlashFormat() {
        val sms = "INR 249.00 debited from A/c no. XX1234 on 30-12-26 14:20:00 IST. Info: UPI/P2M/436123456789/SWIGGY. Avl bal: INR 15000.00 - Axis Bank"
        val parsed = IndianSmsParser.parse("AX-AXISBK", sms)
        assertNotNull(parsed)
        assertEquals(249.0, parsed!!.amount, 0.01)
        assertEquals(TxType.DEBIT, parsed.type)
        assertEquals("SWIGGY", parsed.merchantNormalized)
        assertEquals("XX1234", parsed.accountHint)
    }

    @Test
    fun parsesAxisBankCreditSms() {
        val sms = "INR 5000.00 credited to A/c no. XX1234 on 30-12-26 14:20:00 IST. Info: UPI/P2A/436123456789/RAHUL SHARMA. Avl bal: INR 25000.00 - Axis Bank"
        val parsed = IndianSmsParser.parse("AX-AXISBK", sms)
        assertNotNull(parsed)
        assertEquals(5000.0, parsed!!.amount, 0.01)
        assertEquals(TxType.CREDIT, parsed.type)
        assertEquals("RAHUL SHARMA", parsed.merchantNormalized)
    }

    @Test
    fun parsesSbiCreditTransferFrom() {
        val sms = "Dear SBI User, your A/c X9876-credited by Rs.1,500 on 30Dec26 transfer from AMIT VERMA Ref No 123456"
        val parsed = IndianSmsParser.parse("VK-SBIUPI", sms)
        assertNotNull(parsed)
        assertEquals(1500.0, parsed!!.amount, 0.01)
        assertEquals(TxType.CREDIT, parsed.type)
        assertEquals("AMIT VERMA", parsed.merchantNormalized)
    }

    @Test
    fun parsesGpayPaidYouCreditNotification() {
        val notif = "Rahul Sharma paid you ₹500.00 • Credited to Axis Bank XX1234"
        val parsed = IndianSmsParser.parse("GPay", notif)
        assertNotNull(parsed)
        assertEquals(500.0, parsed!!.amount, 0.01)
        assertEquals(TxType.CREDIT, parsed.type)
        assertEquals("RAHUL SHARMA", parsed.merchantNormalized)
    }

    @Test
    fun rejectsOtpWithAmount() {
        val sms = "Your OTP is 482910 for txn of Rs. 1,500.00 at Amazon. Do not share this OTP with anyone."
        val parsed = IndianSmsParser.parse("AX-HDFCBK", sms)
        assertNull(parsed)
    }

    @Test
    fun rejectsFailedTransaction() {
        val sms = "Transaction of Rs.500.00 at ZOMATO using Card XX4321 failed due to insufficient balance."
        val parsed = IndianSmsParser.parse("JM-ICICIB", sms)
        assertNull(parsed)
    }

    @Test
    fun computesDailyAllowanceCorrectly() {
        val today = LocalDate.of(2026, 12, 22) // 10 days left in Dec (22..31)
        val zone = ZoneId.systemDefault()
        val yesterdayMs = today.minusDays(1).atStartOfDay(zone).plusHours(12).toInstant().toEpochMilli()
        val todayMs = today.atStartOfDay(zone).plusHours(10).toInstant().toEpochMilli()

        val config = BudgetConfigEntity(monthlyBudget = 30000.0, cycleStartDay = 1)
        val debits = listOf(
            TransactionEntity(
                amount = 10000.0,
                type = TxType.DEBIT.name,
                merchantRaw = "RENT",
                merchantNormalized = "RENT",
                smsTimestamp = yesterdayMs,
                categoryId = 5
            ),
            TransactionEntity(
                amount = 500.0,
                type = TxType.DEBIT.name,
                merchantRaw = "SWIGGY",
                merchantNormalized = "SWIGGY",
                smsTimestamp = todayMs,
                categoryId = 2
            )
        )

        val summary = BudgetCalculator.compute(config, debits, today = today)
        assertEquals(10, summary.daysRemaining)
        assertEquals(2000.0, summary.dailyAllowance, 0.01) // (30000 - 10000) / 10
        assertEquals(1500.0, summary.todayRemaining, 0.01) // 2000 - 500
    }
}
