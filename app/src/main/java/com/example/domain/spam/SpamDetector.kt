package com.example.domain.spam

import com.example.data.local.entity.SpamRuleEntity
import java.util.Locale

data class SpamAnalysisResult(
    val isSpam: Boolean,
    val isSuspicious: Boolean,
    val score: Int,
    val reasons: List<String>
)

object SpamDetector {

    private val urlRegex = Regex("""(?i)\b((?:https?://|www\.)[^\s<>"{}|\\^`\[\]]+|[a-z0-9-]+\.(?:xyz|top|click|loan|tk|ml|ga|cf|gq|info|biz)(?:/[^\s]*)?)\b""")
    private val rawIpUrlRegex = Regex("""https?://\d{1,3}(?:\.\d{1,3}){3}""")
    private val shortenerDomains = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "rb.gy", "cutt.ly",
        "ow.ly", "is.gd", "buff.ly", "rebrand.ly", "shorturl.at", "tiny.cc"
    )
    private val suspiciousTlds = setOf(".xyz", ".top", ".click", ".loan", ".tk", ".ml", ".ga", ".cf", ".gq")

    private val customRegexCache = object : LinkedHashMap<String, Regex>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Regex>?): Boolean = size > 32
    }

    @Synchronized
    fun clearRegexCache() {
        customRegexCache.clear()
    }

    @Synchronized
    private fun getCompiledRegex(pattern: String): Regex? {
        customRegexCache[pattern]?.let { return it }
        return runCatching { Regex(pattern, RegexOption.IGNORE_CASE) }.getOrNull()?.also {
            customRegexCache[pattern] = it
        }
    }

    private val phishingPhrases = listOf(
        "kyc suspended" to 32,
        "account will be blocked" to 34,
        "account suspended" to 30,
        "verify immediately" to 28,
        "urgent action required" to 28,
        "click here to claim" to 35,
        "won a lottery" to 40,
        "lottery winner" to 40,
        "claim your prize" to 36,
        "unclaimed reward" to 32,
        "update your pan" to 34,
        "pan card update" to 32,
        "electricity will be disconnected" to 36,
        "customs clearance fee" to 34,
        "tax refund pending" to 30,
        "share your otp" to 45,
        "confirm your pin" to 38
    )

    private val promoSignals = listOf(
        "unsubscribe", "reply stop", "opt out", "flat 50%", "flat 60%", "flat 70%",
        "limited time offer", "mega sale", "promo code", "coupon code", "shop now",
        "pre-approved loan", "instant loan", "apply now", "zero interest"
    )

    private val lookalikeBrands = listOf("paypa1", "amaz0n", "g00gle", "micr0soft", "app1e", "hdfc-kyc", "sbi-kyc", "icici-verify")

    /**
     * Evaluates SMS spam & phishing risk strictly offline.
     * Note: Never trusts a message merely because the sender ID looks like a familiar brand.
     */
    fun analyze(
        sender: String,
        body: String,
        isKnownContact: Boolean,
        recentDuplicateCount: Int,
        customRules: List<SpamRuleEntity>,
        checkUrls: Boolean = true,
        checkPhishingKeywords: Boolean = true,
        checkRepeated: Boolean = true,
        flagUnknownSenders: Boolean = true
    ): SpamAnalysisResult {
        val reasons = mutableListOf<String>()
        var score = 0
        val lowerBody = body.lowercase(Locale.US)
        val lowerSender = sender.lowercase(Locale.US)

        // 1. Check explicit user allowlist first (except still surface explicit malicious URLs as caution)
        val isExplicitlyAllowed = customRules.any {
            it.isEnabled && it.ruleType == "ALLOWED_SENDER" &&
                (lowerSender == it.pattern.lowercase(Locale.US) || lowerSender.contains(it.pattern.lowercase(Locale.US)))
        }

        // 2. Check explicit user blocklist & custom keyword/regex rules
        for (rule in customRules) {
            if (!rule.isEnabled) continue
            when (rule.ruleType) {
                "BLOCKED_SENDER" -> {
                    val pat = rule.pattern.lowercase(Locale.US)
                    if (lowerSender == pat || lowerSender.contains(pat)) {
                        score += 85
                        reasons += "Matches your blocked sender rule (${rule.pattern})"
                    }
                }
                "BLOCKED_KEYWORD" -> {
                    if (lowerBody.contains(rule.pattern.lowercase(Locale.US))) {
                        score += 65
                        reasons += "Contains blocked keyword \"${rule.pattern}\""
                    }
                }
                "CUSTOM_REGEX" -> {
                    val matched = getCompiledRegex(rule.pattern)?.containsMatchIn(body) == true
                    if (matched) {
                        score += 70
                        reasons += "Matches custom spam rule: ${rule.description.ifBlank { rule.pattern }}"
                    }
                }
            }
        }

        // 3. Suspicious URL & lookalike domain inspection (runs even if sender name looks familiar!)
        if (checkUrls) {
            val urls = urlRegex.findAll(body).map { it.value.lowercase(Locale.US) }.toList()
            if (urls.isNotEmpty()) {
                for (url in urls) {
                    if (rawIpUrlRegex.containsMatchIn(url)) {
                        score += 45
                        reasons += "Contains raw IP address link (elevated phishing risk)"
                    }
                    if (url.contains("xn--")) {
                        score += 40
                        reasons += "Contains Punycode/IDN homograph link"
                    }
                    if (shortenerDomains.any { url.contains(it) }) {
                        score += 24
                        reasons += "Contains shortened URL hiding final destination"
                    }
                    if (suspiciousTlds.any { url.contains(it) }) {
                        score += 26
                        reasons += "Contains link with high-risk domain extension"
                    }
                    if (lookalikeBrands.any { url.contains(it) }) {
                        score += 48
                        reasons += "Contains lookalike brand URL"
                    }
                    if (url.startsWith("http://")) {
                        score += 14
                        reasons += "Contains unencrypted http:// link"
                    }
                }
            }
        }

        // 4. Phishing & social engineering keyword signals (calibrated, never claiming certainty alone)
        if (checkPhishingKeywords) {
            val matchedPhrases = phishingPhrases.filter { (phrase, _) -> lowerBody.contains(phrase) }
            if (matchedPhrases.isNotEmpty()) {
                val phraseScore = matchedPhrases.sumOf { it.second }.coerceAtMost(55)
                score += phraseScore
                reasons += "Contains urgency/verification phrasing often seen in phishing (${matchedPhrases.first().first})"
            }
        }

        // 5. Promotional / bulk marketing signals
        val matchedPromos = promoSignals.count { lowerBody.contains(it) }
        if (matchedPromos > 0) {
            score += (matchedPromos * 14).coerceAtMost(38)
            reasons += "Contains bulk promotional marketing signals"
        }

        // 6. Repeated / flood message detection
        if (checkRepeated && recentDuplicateCount >= 2) {
            score += 36
            reasons += "Identical message received repeatedly ($recentDuplicateCount+ times recently)"
        }

        // 7. Unknown sender context (never trusts familiar sender IDs automatically)
        if (flagUnknownSenders && !isKnownContact && !isExplicitlyAllowed) {
            if (score >= 15) {
                score += 10
                reasons += "Sent from an unverified / unknown sender"
            }
        }

        // Apply allowlist dampening if user explicitly trusted sender and no severe phishing URL was found
        if (isExplicitlyAllowed && score < 60) {
            score = 0
            reasons.clear()
        }

        val clampedScore = score.coerceIn(0, 100)
        val isSpam = clampedScore >= 60
        val isSuspicious = clampedScore in 28..59

        return SpamAnalysisResult(
            isSpam = isSpam,
            isSuspicious = isSuspicious,
            score = clampedScore,
            reasons = reasons.distinct()
        )
    }

    fun extractUrls(body: String): List<String> {
        return urlRegex.findAll(body).map { it.value }.distinct().toList()
    }
}
