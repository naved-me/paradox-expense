package com.expenseparadox.app.sms

import com.expenseparadox.app.data.TxType

data class ParsedSmsTransaction(
    val amount: Double,
    val type: TxType,
    val merchantRaw: String,
    val merchantNormalized: String,
    val accountHint: String,
    val snippet: String
)

object IndianSmsParser {

    private val otpOrBlockedRegex = Regex(
        """\b(otp|one[\s-]?time[\s-]?password|verification\s*code|do\s*not\s*share|mpin|cvv|pin\s*is)\b""",
        RegexOption.IGNORE_CASE
    )

    private val nonTxnRegex = Regex(
        """\b(failed|declined|unsuccessful|cancelled|canceled|insufficient\s*balance|has\s*requested|payment\s*request|collect\s*request|mandate\s*created|e-?mandate|will\s*be\s*debited|scheduled|upcoming|due\s*on|total\s*due|amount\s*due|bill\s*generated|minimum\s*due|statement\s*generated|e-?statement|outstanding|reward\s*points?|credit\s*limit|offer|cashback\s*upto|win\s*upto|loan\s*approved|pre-?approved)\b""",
        RegexOption.IGNORE_CASE
    )

    private val debitRegex = Regex(
        """\b(debited|spent|paid(?!\s+you\b)|sent(?!\s+you\b)|withdrawn|deducted|charged|purchase|txn\s*of|payment\s*of|debit)\b""",
        RegexOption.IGNORE_CASE
    )

    private val creditRegex = Regex(
        """\b(credited|received|recvd|deposited|refund(?:ed)?|reversed|cashback|salary\s*credited|amt\s*cr|credit|cr|paid\s+you|sent\s+you)\b""",
        RegexOption.IGNORE_CASE
    )

    private val amountRegex = Regex(
        """(?:rs\.?|inr|₹)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val fallbackAmountRegex = Regex(
        """(?:debited|credited|spent|paid|received|recvd|withdrawn|deducted|paid\s+you|sent\s+you)\s+(?:with|by|of|for)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val vpaRegex = Regex(
        """([a-zA-Z0-9._\-]+@[a-zA-Z0-9]+)""",
        RegexOption.IGNORE_CASE
    )

    // Matches Axis / HDFC / ICICI / Kotak UPI slash format:
    // e.g. "UPI/P2M/436123456/SWIGGY" or "UPI/436123456/RAHUL SHARMA" or "Info: UPI/P2A/123456/CHAI"
    private val upiSlashMerchantRegex = Regex(
        """UPI/(?:(?:P2M|P2A|P2P|DR|CR)/)?(?:\d{6,}/)?([A-Za-z0-9._\- &*]{2,40}?)(?=/|\s+(?:on|via|ref|avl|bal|not|if)\b|[.,;\n]|$)""",
        RegexOption.IGNORE_CASE
    )

    private val infoKeywordRegex = Regex(
        """(?:info|remarks?|desc(?:ription)?|vpa|merchant)\s*[:\-]\s*([A-Za-z0-9@._\- &/*]{2,45}?)(?=\s+(?:on|via|ref|avl|bal|not|if)\b|[.,;\n]|$)""",
        RegexOption.IGNORE_CASE
    )

    private val merchantAfterKeywordRegex = Regex(
        """(?:to|at|towards)\s+([A-Za-z0-9@._\- &/*]{2,40}?)(?=\s+(?:on|via|ref|upi|avl|bal|not|if|for|from|to)\b|[.,;\n]|$)""",
        RegexOption.IGNORE_CASE
    )

    private val creditFromKeywordRegex = Regex(
        """\bfrom\s+([A-Za-z0-9@._\- &/*]{2,40}?)(?=\s+(?:on|via|ref|upi|avl|bal|not|if|for|to)\b|[.,;\n]|$)""",
        RegexOption.IGNORE_CASE
    )

    // Matches GPay / PhonePe notification: "Rahul Sharma paid you ₹500" or "Amit sent you ₹250"
    private val paidYouSenderRegex = Regex(
        """^([A-Za-z0-9._\- &]{2,40}?)\s+(?:paid|sent)\s+you\b""",
        RegexOption.IGNORE_CASE
    )

    private val accountRegex = Regex(
        """(?:a/c(?:\s*no\.?)?|acct|account|card(?:\s*no\.?)?|xx+|x{2,})\s*[x*.\-]*([0-9]{3,4})\b""",
        RegexOption.IGNORE_CASE
    )

    private val bankOrNoiseMerchantRegex = Regex(
        """^(?:axis\s*bank|hdfc\s*bank|icici\s*bank|sbi|kotak|a/?c\s*no\.?.*|x+\d+|rs\.?|inr|upi)$""",
        RegexOption.IGNORE_CASE
    )

    fun parse(address: String, body: String): ParsedSmsTransaction? {
        if (body.isBlank()) return null
        val cleaned = body.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()

        // Never treat OTPs or failed/promotional/due messages as transactions
        if (otpOrBlockedRegex.containsMatchIn(cleaned)) return null
        if (nonTxnRegex.containsMatchIn(cleaned)) return null

        val isDebit = debitRegex.containsMatchIn(cleaned)
        val isCredit = creditRegex.containsMatchIn(cleaned)
        if (!isDebit && !isCredit) return null

        val type = when {
            isDebit && !isCredit -> TxType.DEBIT
            isCredit && !isDebit -> TxType.CREDIT
            else -> {
                val debitIdx = debitRegex.find(cleaned)?.range?.first ?: Int.MAX_VALUE
                val creditIdx = creditRegex.find(cleaned)?.range?.first ?: Int.MAX_VALUE
                if (debitIdx <= creditIdx) TxType.DEBIT else TxType.CREDIT
            }
        }

        val amountMatch = amountRegex.find(cleaned) ?: fallbackAmountRegex.find(cleaned) ?: return null
        val amountStr = amountMatch.groupValues[1].replace(",", "")
        val amount = amountStr.toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        val vpa = vpaRegex.find(cleaned)?.groupValues?.get(1)?.trim()
        val upiSlash = upiSlashMerchantRegex.find(cleaned)?.groupValues?.get(1)?.trim()
            ?.let { cleanExtractedMerchant(it) }
        val infoMerchant = infoKeywordRegex.find(cleaned)?.groupValues?.get(1)?.trim()
            ?.let { cleanExtractedMerchant(it) }
        val kwMerchant = merchantAfterKeywordRegex.find(cleaned)?.groupValues?.get(1)?.trim()
            ?.let { cleanExtractedMerchant(it) }
        val paidYouSender = if (type == TxType.CREDIT) {
            paidYouSenderRegex.find(cleaned)?.groupValues?.get(1)?.trim()
                ?.let { cleanExtractedMerchant(it) }
        } else null
        val creditFromMerchant = if (type == TxType.CREDIT) {
            creditFromKeywordRegex.find(cleaned)?.groupValues?.get(1)?.trim()
                ?.let { cleanExtractedMerchant(it) }
        } else null

        val merchantRaw = listOfNotNull(
            upiSlash?.takeIf { isUsefulMerchant(it) },
            vpa?.takeIf { isUsefulMerchant(it) },
            infoMerchant?.takeIf { isUsefulMerchant(it) },
            paidYouSender?.takeIf { isUsefulMerchant(it) },
            creditFromMerchant?.takeIf { isUsefulMerchant(it) },
            kwMerchant?.takeIf { isUsefulMerchant(it) },
            address.takeIf { it.isNotBlank() }
        ).firstOrNull()?.take(48) ?: "Unknown"

        val merchantNormalized = normalizeMerchant(merchantRaw)
        val accountHint = accountRegex.find(cleaned)?.groupValues?.get(1)?.let { "XX$it" } ?: ""
        val snippet = cleaned.take(160)

        return ParsedSmsTransaction(
            amount = amount,
            type = type,
            merchantRaw = merchantRaw,
            merchantNormalized = merchantNormalized,
            accountHint = accountHint,
            snippet = snippet
        )
    }

    private fun cleanExtractedMerchant(raw: String): String {
        return raw
            .replace(Regex("""^(?:UPI|P2M|P2A|P2P|IMPS|NEFT|RTGS)/+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^\d{6,}/+"""), "")
            .trim(' ', '-', '/', ':', '.')
    }

    private fun isUsefulMerchant(candidate: String): Boolean {
        val trimmed = candidate.trim()
        if (trimmed.length < 2) return false
        if (trimmed.all { it.isDigit() || it == 'X' || it == 'x' || it == '*' || it == '.' || it == ',' }) return false
        if (trimmed.startsWith("rs", ignoreCase = true) || trimmed.startsWith("inr", ignoreCase = true) || trimmed.startsWith("₹")) return false
        if (bankOrNoiseMerchantRegex.matches(trimmed)) return false
        return true
    }

    fun normalizeMerchant(raw: String): String {
        return raw.uppercase()
            .replace(Regex("""[^A-Z0-9@._\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun guessDefaultCategoryName(merchantNormalized: String, snippet: String): String? {
        val haystack = "$merchantNormalized ${snippet.uppercase()}"
        return builtInKeywords.entries.firstOrNull { (keyword, _) ->
            haystack.contains(keyword)
        }?.value
    }

    private val builtInKeywords = linkedMapOf(
        // Food
        "SWIGGY" to "Food",
        "ZOMATO" to "Food",
        "DOMINOS" to "Food",
        "PIZZA" to "Food",
        "MCDONALD" to "Food",
        "KFC" to "Food",
        "STARBUCKS" to "Food",
        "CAFE" to "Food",
        "BAKERY" to "Food",
        "RESTAURANT" to "Food",
        "BIRYANI" to "Food",
        "CHAI" to "Food",

        // Groceries
        "BLINKIT" to "Groceries",
        "ZEPTO" to "Groceries",
        "INSTAMART" to "Groceries",
        "BIGBASKET" to "Groceries",
        "BBDAILY" to "Groceries",
        "DMART" to "Groceries",
        "RELIANCE SMART" to "Groceries",
        "JIOMART" to "Groceries",
        "MILKBASKET" to "Groceries",

        // Travel
        "UBER" to "Travel",
        "OLA" to "Travel",
        "RAPIDO" to "Travel",
        "NAMMA YATRI" to "Travel",
        "IRCTC" to "Travel",
        "MAKEMYTRIP" to "Travel",
        "GOIBIBO" to "Travel",
        "INDIGO" to "Travel",
        "REDBUS" to "Travel",
        "FASTAG" to "Travel",
        "PETROL" to "Travel",
        "INDIAN OIL" to "Travel",
        "BPCL" to "Travel",
        "HPCL" to "Travel",
        "METRO" to "Travel",

        // Bills & Utilities
        "AIRTEL" to "Bills & Utilities",
        "JIO" to "Bills & Utilities",
        "VODAFONE" to "Bills & Utilities",
        "VI " to "Bills & Utilities",
        "BSNL" to "Bills & Utilities",
        "BESCOM" to "Bills & Utilities",
        "TATAPOWER" to "Bills & Utilities",
        "ADANI ELEC" to "Bills & Utilities",
        "ELECTRICITY" to "Bills & Utilities",
        "BROADBAND" to "Bills & Utilities",
        "ACT FIBER" to "Bills & Utilities",
        "RECHARGE" to "Bills & Utilities",
        "GAS" to "Bills & Utilities",

        // Shopping
        "AMAZON" to "Shopping",
        "FLIPKART" to "Shopping",
        "MYNTRA" to "Shopping",
        "AJIO" to "Shopping",
        "NYKAA" to "Shopping",
        "MEESHO" to "Shopping",
        "DECATHLON" to "Shopping",
        "CROMA" to "Shopping",

        // Health
        "APOLLO" to "Health",
        "PHARMEASY" to "Health",
        "1MG" to "Health",
        "NETMEDS" to "Health",
        "PHARMACY" to "Health",
        "MEDICAL" to "Health",
        "HOSPITAL" to "Health",
        "CLINIC" to "Health",

        // Entertainment
        "NETFLIX" to "Entertainment",
        "SPOTIFY" to "Entertainment",
        "HOTSTAR" to "Entertainment",
        "PRIME VIDEO" to "Entertainment",
        "BOOKMYSHOW" to "Entertainment",
        "PVR" to "Entertainment",
        "INOX" to "Entertainment",
        "STEAM" to "Entertainment"
    )
}
