package com.example.domain.category

import com.example.domain.otp.OtpExtractionResult
import com.example.domain.spam.SpamAnalysisResult
import java.util.Locale

data class CategorizationResult(
    val categoryId: String,
    val extractedAmount: Double?
)

object SmartCategorizer {

    private val amountRegex = Regex("""(?i)(?:rs\.?|inr|usd|eur|gbp|\$|₹|€|£)\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)""")

    private val bankingKeywords = listOf(
        "a/c", "acct", "account", "bank", "ifsc", "atm", "neft", "rtgs", "imps",
        "credit card", "debit card", "avail bal", "available balance", "min bal", "cheque"
    )
    private val transactionKeywords = listOf(
        "debited", "credited", "spent", "paid", "received", "upi", "transferred",
        "txn", "transaction", "withdrawn", "refunded", "payment of", "sent rs"
    )
    private val billsKeywords = listOf(
        "bill due", "electricity bill", "water bill", "broadband", "emi", "invoice",
        "due date", "recharge", "statement generated", "total due", "auto-pay", "autopay"
    )
    private val deliveryKeywords = listOf(
        "shipped", "out for delivery", "delivered", "tracking", "courier", "package",
        "parcel", "order #", "order id", "arriving today", "dispatch", "awb"
    )
    private val travelKeywords = listOf(
        "flight", "pnr", "boarding", "train", "railway", "hotel", "check-in",
        "itinerary", "seat no", "terminal", "gate", "airlines", "cab"
    )
    private val alertsKeywords = listOf(
        "security alert", "new login", "password changed", "unauthorized",
        "appointment", "reminder", "emergency", "weather alert", "service notice"
    )
    private val offersKeywords = listOf(
        "% off", "discount", "cashback", "coupon", "voucher", "deal", "save rs", "save $"
    )
    private val promoKeywords = listOf(
        "sale", "subscribe", "unsubscribe", "newsletter", "limited time", "shop now",
        "new arrivals", "exclusive", "promo", "offer valid"
    )

    fun extractAmount(body: String): Double? {
        val match = amountRegex.find(body) ?: return null
        val numeric = match.groupValues[1].replace(",", "")
        return numeric.toDoubleOrNull()
    }

    fun categorize(
        sender: String,
        body: String,
        isKnownContact: Boolean,
        otpResult: OtpExtractionResult,
        spamResult: SpamAnalysisResult,
        autoCategorizeEnabled: Boolean,
        otpAutoCategorize: Boolean,
        isolateUnknownSenders: Boolean
    ): CategorizationResult {
        val amount = extractAmount(body)
        if (!autoCategorizeEnabled) {
            return CategorizationResult(DefaultCategories.PERSONAL, amount)
        }

        val lowerBody = body.lowercase(Locale.US)

        if (spamResult.isSpam) {
            return CategorizationResult(DefaultCategories.SPAM, amount)
        }

        if (otpResult.isOtp && otpAutoCategorize) {
            return CategorizationResult(DefaultCategories.OTP, amount)
        }

        if (spamResult.isSuspicious) {
            return CategorizationResult(DefaultCategories.SUSPICIOUS, amount)
        }

        val category = when {
            transactionKeywords.any { lowerBody.contains(it) } && (amount != null || bankingKeywords.any { lowerBody.contains(it) }) ->
                DefaultCategories.TRANSACTIONS
            billsKeywords.any { lowerBody.contains(it) } ->
                DefaultCategories.BILLS
            bankingKeywords.any { lowerBody.contains(it) } ->
                DefaultCategories.BANKING
            deliveryKeywords.any { lowerBody.contains(it) } ->
                DefaultCategories.DELIVERY
            travelKeywords.any { lowerBody.contains(it) } ->
                DefaultCategories.TRAVEL
            alertsKeywords.any { lowerBody.contains(it) } ->
                DefaultCategories.ALERTS
            offersKeywords.any { lowerBody.contains(it) } ->
                DefaultCategories.OFFERS
            promoKeywords.any { lowerBody.contains(it) } ->
                DefaultCategories.PROMOTIONS
            isKnownContact ->
                DefaultCategories.PERSONAL
            isolateUnknownSenders && !isKnownContact ->
                DefaultCategories.UNKNOWN
            else -> DefaultCategories.PERSONAL
        }

        return CategorizationResult(category, amount)
    }
}
