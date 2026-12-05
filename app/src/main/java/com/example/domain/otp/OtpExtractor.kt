package com.example.domain.otp

import java.util.Locale
import kotlin.math.abs

data class OtpExtractionResult(
    val isOtp: Boolean,
    val code: String?,
    val issuer: String?,
    val expiresAtMillis: Long?,
    val confidence: Float
)

object OtpExtractor {

    private val otpIntentKeywords = listOf(
        "otp", "one time password", "one-time password", "verification code",
        "verify", "passcode", "security code", "auth code", "login code",
        "2fa", "two-factor", "confirmation code", "pin is", "code is",
        "use code", "enter code", "do not share", "valid for", "expires in",
        "secret code", "access code", "txn password", "mpin"
    )

    private val negativeContextWords = listOf(
        "rs", "inr", "usd", "eur", "gbp", "$", "₹", "€", "£",
        "amount", "balance", "bal", "debited", "credited", "paid",
        "order", "tracking", "awb", "ref", "txn", "a/c", "acct", "account",
        "card ending", "ending in", "call", "helpline", "toll free", "customer care"
    )

    // Matches 4-8 digit codes or hyphenated/alphanumeric 5-8 char verification codes containing at least one digit
    private val candidateRegex = Regex("""\b([A-Za-z]{1,3}-\d{4,7}|\d{4,8}|(?=[A-Za-z0-9]*\d)[A-Za-z0-9]{5,8})\b""")
    private val expiryMinutesRegex = Regex("""(?i)(?:valid\s+for|expires?\s+in|expiring\s+in)\s+(\d{1,3})\s*(min|mins|minute|minutes|sec|secs|second|seconds|hr|hrs|hour|hours)""")
    private val phoneLikeRegex = Regex("""(?:\+?\d{1,3}[-.\s]?)?\(?\d{3}\)?[-.\s]?\d{3}[-.\s]?\d{4}""")
    private val explicitPattern = Regex("""(?i)\b([A-Z]-?\d{5,7}|\d{4,8})\s+is\s+your\b""")
    private val yearTokenRegex = Regex("""20[2-3]\d""")
    private val brandInBodyRegex = Regex("""(?i)\byour\s+([A-Z][A-Za-z0-9&.]{1,20})\s+(?:otp|verification|security|login|auth|passcode|code)\b""")
    private val senderPrefixRegex = Regex("""^[A-Z]{2}-""")
    private val genericBrandWords = setOf("one", "sms", "text", "account")

    fun extract(
        sender: String,
        body: String,
        receivedTimestamp: Long = System.currentTimeMillis(),
        defaultExpiryMinutes: Int = 10
    ): OtpExtractionResult {
        val lowerBody = body.lowercase(Locale.US)
        val hasOtpKeyword = otpIntentKeywords.any { lowerBody.contains(it) }
        if (!hasOtpKeyword && !explicitPattern.containsMatchIn(body)) {
            return OtpExtractionResult(false, null, null, null, 0f)
        }

        val phoneMatches = phoneLikeRegex.findAll(body).map { it.range }.toList()
        val matches = candidateRegex.findAll(body).toList()
        if (matches.isEmpty()) {
            return OtpExtractionResult(false, null, null, null, 0f)
        }

        var bestCandidate: String? = null
        var bestScore = -100f

        for (match in matches) {
            val rawToken = match.value
            val cleanToken = if (rawToken.indexOf(' ') >= 0) rawToken.replace(" ", "") else rawToken
            // Skip tokens inside 10-digit phone numbers
            val insidePhone = phoneMatches.any { range ->
                match.range.first >= range.first && match.range.last <= range.last && cleanToken.length >= 7
            }
            if (insidePhone) continue

            // Skip pure words without digits (already ensured by regex, double check)
            if (cleanToken.none { it.isDigit() }) continue
            val startIdx = match.range.first
            val endIdx = match.range.last + 1
            val windowBefore = lowerBody.substring((startIdx - 32).coerceAtLeast(0), startIdx)
            val windowAfter = lowerBody.substring(endIdx, (endIdx + 24).coerceAtMost(lowerBody.length))
            val beforeText = windowBefore

            if (yearTokenRegex.matches(cleanToken) &&
                !windowBefore.contains("code") &&
                !windowBefore.contains("otp") &&
                !windowBefore.contains("pin")
            ) {
                continue
            }

            // Skip if directly prefixed by currency or account masking like "XX1234" or "$4500"
            val immediatePrefix = beforeText.takeLast(6)
            if (immediatePrefix.contains("$") || immediatePrefix.contains("₹") ||
                immediatePrefix.contains("xx") || immediatePrefix.contains("rs.") ||
                immediatePrefix.endsWith("/") || immediatePrefix.endsWith(":") && windowBefore.contains("time")
            ) {
                continue
            }

            var score = 0f

            // Digit-only length preferences (6 digits is canonical OTP)
            val digitsOnly = cleanToken.all { it.isDigit() }
            score += when {
                digitsOnly && cleanToken.length == 6 -> 35f
                digitsOnly && cleanToken.length == 4 -> 26f
                digitsOnly && cleanToken.length == 5 -> 24f
                digitsOnly && cleanToken.length in 7..8 -> 20f
                cleanToken.contains("-") && cleanToken.count { it.isDigit() } >= 5 -> 30f
                else -> 12f
            }

            // Proximity to positive OTP keywords
            for (kw in otpIntentKeywords) {
                val idxBefore = windowBefore.lastIndexOf(kw)
                if (idxBefore >= 0) {
                    val dist = windowBefore.length - idxBefore
                    score += (45f - dist.coerceAtMost(30)).coerceAtLeast(15f)
                }
                val idxAfter = windowAfter.indexOf(kw)
                if (idxAfter >= 0) {
                    score += (30f - idxAfter.coerceAtMost(20)).coerceAtLeast(10f)
                }
            }

            // Proximity to negative non-OTP keywords (amounts, card digits, order IDs)
            for (neg in negativeContextWords) {
                if (windowBefore.takeLast(14).contains(neg)) {
                    score -= 35f
                }
            }

            // Prefer isolated tokens surrounded by whitespace or punctuation
            val charBefore = if (match.range.first > 0) body[match.range.first - 1] else ' '
            val charAfter = if (match.range.last + 1 < body.length) body[match.range.last + 1] else ' '
            if (charBefore.isWhitespace() || charBefore in listOf(':', '-', '#', '[')) score += 6f
            if (charAfter.isWhitespace() || charAfter in listOf('.', ',', '!', ']', ')')) score += 6f

            // Penalize date/time slashes or colons like 12:30 or 12/05
            if (charBefore == ':' && cleanToken.length == 2 || charAfter == ':' && cleanToken.length <= 2) score -= 40f
            if (charBefore == '/' || charAfter == '/') score -= 35f

            if (score > bestScore) {
                bestScore = score
                bestCandidate = cleanToken
            }
        }

        if (bestCandidate == null || bestScore < 20f) {
            return OtpExtractionResult(false, null, null, null, 0f)
        }

        val issuer = inferIssuer(sender, body)
        val expiresAt = inferExpiry(body, receivedTimestamp, defaultExpiryMinutes)
        val confidence = (bestScore / 100f).coerceIn(0.45f, 0.99f)

        return OtpExtractionResult(
            isOtp = true,
            code = bestCandidate,
            issuer = issuer,
            expiresAtMillis = expiresAt,
            confidence = confidence
        )
    }

    private fun inferIssuer(sender: String, body: String): String {
        val brandInBody = brandInBodyRegex.find(body)?.groupValues?.getOrNull(1)
        if (!brandInBody.isNullOrBlank() && brandInBody.lowercase(Locale.US) !in genericBrandWords) {
            return brandInBody
        }
        val cleanSender = sender.replace(senderPrefixRegex, "").trim()
        return cleanSender.ifBlank { sender }
    }

    private fun inferExpiry(body: String, receivedTimestamp: Long, defaultMinutes: Int): Long {
        val match = expiryMinutesRegex.find(body)
        if (match != null) {
            val value = match.groupValues[1].toLongOrNull() ?: defaultMinutes.toLong()
            val unit = match.groupValues[2].lowercase(Locale.US)
            val durationMs = when {
                unit.startsWith("sec") -> value * 1000L
                unit.startsWith("hr") || unit.startsWith("hour") -> value * 3_600_000L
                else -> value * 60_000L
            }
            return receivedTimestamp + durationMs
        }
        return receivedTimestamp + (defaultMinutes.coerceAtLeast(1) * 60_000L)
    }
}
