package com.example.data

import java.util.Locale
import java.util.regex.Pattern

data class ParsedSmsTransaction(
    val smsId: String = "",
    val sender: String = "",
    val body: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val isSalaryOrIncome: Boolean = false,
    val amountCents: Long = 0L,
    val currencySymbolOrCode: String? = null,
    val merchantOrSource: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CREDIT_CARD,
    val cardLast4: String? = null,
    val suggestedCategory: ExpenseCategory = ExpenseCategory.OTHER,
    val originalDateLabel: String = "",
)

object SmsTransactionParser {

    private val AMOUNT_REGEX = Pattern.compile(
        """(?i)(?:rs\.?|inr|usd|\$|eur|€|gbp|£|lkr|aed|sar|sgd|myr|aud|cad)\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)"""
    )

    private val AMOUNT_SUFFIX_REGEX = Pattern.compile(
        """([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\s*(?:rs\.?|inr|usd|eur|gbp|lkr|aed|sar|sgd|myr)""",
        Pattern.CASE_INSENSITIVE
    )

    private val CARD_LAST4_REGEX = Pattern.compile(
        """(?i)(?:card(?:\s+no\.?)?|a/c(?:\s+no\.?)?|acct|ending(?:\s+with)?|xx|x)\s*[:#.-]?\s*([0-9]{4})\b"""
    )

    private val MERCHANT_AT_REGEX = Pattern.compile(
        """(?i)\b(?:at|to|for|vpa|info)\s+([A-Za-z0-9\s&._'-]{2,30}?)(?:\s+on|\s+ref|\s+avail|\s+bal|\s+via|\.|\n|$)"""
    )

    fun parse(
        body: String,
        sender: String = "",
        timestampMillis: Long = System.currentTimeMillis(),
        smsId: String = "",
        userCurrency: CurrencyOption = CurrencyOption.USD,
    ): ParsedSmsTransaction? {
        val lower = body.lowercase(Locale.ROOT)

        // 1. Check for salary / income credit
        val isSalaryCredit = (lower.contains("salary") || lower.contains("sal cr") || lower.contains("payroll") || lower.contains("stipend")) &&
            (lower.contains("credit") || lower.contains("deposited") || lower.contains("received"))

        // 2. Check for debit / spend / purchase
        val isDebitOrSpend = lower.contains("debited") || lower.contains("spent") || lower.contains("paid") ||
            lower.contains("purchase") || lower.contains("charged") || lower.contains("txn of") ||
            lower.contains("withdrawn") || lower.contains("payment of") || lower.contains("transaction of")

        if (!isSalaryCredit && !isDebitOrSpend) {
            return null
        }

        // 3. Extract amount
        val (amountCents, currencyCode) = extractAmountCents(body, userCurrency)
        if (amountCents <= 0L) return null

        // 4. Extract Card digits (if any)
        val cardLast4 = extractCardLast4(body)

        // 5. Determine Payment Method
        val paymentMethod = when {
            isSalaryCredit -> PaymentMethod.SALARY
            lower.contains("credit card") || lower.contains("cc ") || lower.contains("credit") -> PaymentMethod.CREDIT_CARD
            lower.contains("debit card") || lower.contains("dc ") || lower.contains("atm card") -> PaymentMethod.DEBIT_CARD
            lower.contains("card") -> PaymentMethod.CREDIT_CARD
            lower.contains("transfer") || lower.contains("neft") || lower.contains("rtgs") || lower.contains("imps") || lower.contains("upi") -> PaymentMethod.BANK_TRANSFER
            cardLast4 != null -> PaymentMethod.CREDIT_CARD
            else -> PaymentMethod.DEBIT_CARD
        }

        if (isSalaryCredit) {
            val merchant = if (lower.contains("salary")) "Salary Deposit" else "Income Credit"
            return ParsedSmsTransaction(
                smsId = smsId,
                sender = sender,
                body = body,
                timestampMillis = timestampMillis,
                isSalaryOrIncome = true,
                amountCents = amountCents,
                currencySymbolOrCode = currencyCode,
                merchantOrSource = merchant,
                paymentMethod = PaymentMethod.SALARY,
                cardLast4 = cardLast4,
                suggestedCategory = ExpenseCategory.OTHER,
            )
        }

        // 6. Extract Merchant
        val merchant = extractMerchant(body).ifBlank {
            if (cardLast4 != null) "Card Purchase (••$cardLast4)" else "Card Payment"
        }

        // 7. Suggest Category
        val category = guessCategoryFromMerchant(merchant, body)

        return ParsedSmsTransaction(
            smsId = smsId,
            sender = sender,
            body = body,
            timestampMillis = timestampMillis,
            isSalaryOrIncome = false,
            amountCents = amountCents,
            currencySymbolOrCode = currencyCode,
            merchantOrSource = merchant,
            paymentMethod = paymentMethod,
            cardLast4 = cardLast4,
            suggestedCategory = category,
        )
    }

    private fun extractAmountCents(body: String, userCurrency: CurrencyOption): Pair<Long, String?> {
        val matcher = AMOUNT_REGEX.matcher(body)
        if (matcher.find()) {
            val rawNum = matcher.group(1)?.replace(",", "")
            val parsed = rawNum?.toDoubleOrNull()
            if (parsed != null && parsed > 0.0) {
                val fullMatch = matcher.group(0) ?: ""
                val currencyFound = detectCurrencySymbol(fullMatch) ?: userCurrency.code
                val cents = if (userCurrency.fractionDigits == 0) {
                    Math.round(parsed * 100.0)
                } else {
                    Math.round(parsed * 100.0)
                }
                return cents to currencyFound
            }
        }

        val suffixMatcher = AMOUNT_SUFFIX_REGEX.matcher(body)
        if (suffixMatcher.find()) {
            val rawNum = suffixMatcher.group(1)?.replace(",", "")
            val parsed = rawNum?.toDoubleOrNull()
            if (parsed != null && parsed > 0.0) {
                return Math.round(parsed * 100.0) to userCurrency.code
            }
        }

        return 0L to null
    }

    private fun detectCurrencySymbol(match: String): String? {
        val lower = match.lowercase(Locale.ROOT)
        return when {
            lower.contains("$") || lower.contains("usd") -> "USD"
            lower.contains("₹") || lower.contains("inr") || lower.contains("rs") -> "INR"
            lower.contains("€") || lower.contains("eur") -> "EUR"
            lower.contains("£") || lower.contains("gbp") -> "GBP"
            lower.contains("lkr") -> "LKR"
            lower.contains("aed") -> "AED"
            lower.contains("sar") -> "SAR"
            lower.contains("sgd") -> "SGD"
            lower.contains("myr") -> "MYR"
            else -> null
        }
    }

    private fun extractCardLast4(body: String): String? {
        val matcher = CARD_LAST4_REGEX.matcher(body)
        return if (matcher.find()) {
            matcher.group(1)?.trim()
        } else {
            null
        }
    }

    private fun extractMerchant(body: String): String {
        val matcher = MERCHANT_AT_REGEX.matcher(body)
        if (matcher.find()) {
            val candidate = matcher.group(1)?.trim()?.replace(Regex("""[^a-zA-Z0-9\s&._'-]"""), "")?.trim()
            if (!candidate.isNullOrBlank() && candidate.length >= 2 && !candidate.equals("your", ignoreCase = true) && !candidate.equals("an", ignoreCase = true)) {
                return candidate.take(40)
            }
        }
        return ""
    }

    fun guessCategoryFromMerchant(merchant: String, body: String): ExpenseCategory {
        val combined = "$merchant $body".lowercase(Locale.ROOT)
        return when {
            combined.contains("uber") || combined.contains("lyft") || combined.contains("grab") ||
                combined.contains("ola") || combined.contains("fuel") || combined.contains("petrol") ||
                combined.contains("shell") || combined.contains("chevron") || combined.contains("transit") ||
                combined.contains("metro") || combined.contains("parking") || combined.contains("flight") ||
                combined.contains("airline") -> ExpenseCategory.TRANSPORT

            combined.contains("starbucks") || combined.contains("mcdonald") || combined.contains("burger") ||
                combined.contains("cafe") || combined.contains("coffee") || combined.contains("restaurant") ||
                combined.contains("pizza") || combined.contains("swiggy") || combined.contains("zomato") ||
                combined.contains("doordash") || combined.contains("eats") || combined.contains("dining") -> ExpenseCategory.DINING

            combined.contains("grocery") || combined.contains("supermarket") || combined.contains("trader joe") ||
                combined.contains("whole foods") || combined.contains("walmart") || combined.contains("costco") ||
                combined.contains("keells") || combined.contains("cargills") || combined.contains("tesco") ||
                combined.contains("spencer") -> ExpenseCategory.GROCERIES

            combined.contains("netflix") || combined.contains("spotify") || combined.contains("youtube") ||
                combined.contains("prime") || combined.contains("apple.com") || combined.contains("google *") ||
                combined.contains("disney") || combined.contains("hulu") || combined.contains("icloud") -> ExpenseCategory.SUBSCRIPTIONS

            combined.contains("electric") || combined.contains("water") || combined.contains("gas bill") ||
                combined.contains("utility") || combined.contains("airtel") || combined.contains("jio") ||
                combined.contains("dialog") || combined.contains("verizon") || combined.contains("at&t") ||
                combined.contains("internet") || combined.contains("broadband") -> ExpenseCategory.UTILITIES

            combined.contains("amazon") || combined.contains("flipkart") || combined.contains("target") ||
                combined.contains("zara") || combined.contains("h&m") || combined.contains("ebay") ||
                combined.contains("aliexpress") || combined.contains("shopping") -> ExpenseCategory.SHOPPING

            combined.contains("pharmacy") || combined.contains("hospital") || combined.contains("clinic") ||
                combined.contains("chemist") || combined.contains("cvs") || combined.contains("walgreens") ||
                combined.contains("health") || combined.contains("medical") -> ExpenseCategory.HEALTH

            combined.contains("cinema") || combined.contains("movie") || combined.contains("theatre") ||
                combined.contains("concert") || combined.contains("gaming") || combined.contains("steam") ||
                combined.contains("playstation") -> ExpenseCategory.ENTERTAINMENT

            combined.contains("rent") || combined.contains("mortgage") || combined.contains("housing") ||
                combined.contains("maintenance") -> ExpenseCategory.HOUSING

            else -> ExpenseCategory.OTHER
        }
    }

    val sampleBankSmsTemplates = listOf(
        SampleSmsTemplate(
            title = "Chase Credit Card Spend",
            sampleText = "Chase Alert: You made a $48.50 purchase on Credit Card ending in 4321 at Whole Foods on Nov 23. Avail credit $4,500.",
        ),
        SampleSmsTemplate(
            title = "Salary Deposit Credit",
            sampleText = "Bank Alert: Your account XX7890 has been credited with USD 4,500.00 on 25-Nov towards SALARY. Available Balance: $6,200.00.",
        ),
        SampleSmsTemplate(
            title = "HDFC Debit Card Dining",
            sampleText = "Alert: INR 1,250.00 spent on your Debit Card XX8899 at Starbucks Coffee on 23-Nov-2026. Avail Bal: INR 45,200.00.",
        ),
        SampleSmsTemplate(
            title = "Uber Transport Card Spend",
            sampleText = "Payment alert: USD 24.25 paid to Uber via Credit Card ending 1234 on 23-Nov. Ref #992384.",
        ),
        SampleSmsTemplate(
            title = "Netflix Subscription Debit",
            sampleText = "Your Card ending 5566 was charged $15.99 at Netflix.com for recurring subscription on 23-Nov.",
        ),
    )
}

data class SampleSmsTemplate(
    val title: String,
    val sampleText: String,
)
