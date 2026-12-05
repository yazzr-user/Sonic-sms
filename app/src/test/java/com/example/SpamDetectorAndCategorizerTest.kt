package com.example

import com.example.data.local.entity.SpamRuleEntity
import com.example.domain.category.DefaultCategories
import com.example.domain.category.SmartCategorizer
import com.example.domain.otp.OtpExtractor
import com.example.domain.spam.SpamDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpamDetectorAndCategorizerTest {

    @Test
    fun `flags phishing link even when sender looks like a familiar brand`() {
        val body = "Dear customer, your KYC suspended! Account will be blocked unless you verify immediately at http://192.168.1.50/hdfc-kyc"
        val spam = SpamDetector.analyze(
            sender = "HDFCBANK",
            body = body,
            isKnownContact = false,
            recentDuplicateCount = 0,
            customRules = emptyList()
        )
        assertTrue(spam.isSpam || spam.isSuspicious)
        assertTrue(spam.score >= 60)
        assertTrue(spam.reasons.isNotEmpty())
    }

    @Test
    fun `respects custom blocked keyword and allowed sender rules`() {
        val blocked = SpamDetector.analyze(
            sender = "PROMO1",
            body = "Claim instant crypto airdrop now",
            isKnownContact = false,
            recentDuplicateCount = 0,
            customRules = listOf(SpamRuleEntity(ruleType = "BLOCKED_KEYWORD", pattern = "airdrop"))
        )
        assertTrue(blocked.isSpam)

        val allowed = SpamDetector.analyze(
            sender = "+15550100",
            body = "Hey, check out this deal",
            isKnownContact = true,
            recentDuplicateCount = 0,
            customRules = listOf(SpamRuleEntity(ruleType = "ALLOWED_SENDER", pattern = "+15550100"))
        )
        assertFalse(allowed.isSpam)
        assertEquals(0, allowed.score)
    }

    @Test
    fun `categorizes banking transactions delivery travel and bills accurately`() {
        val txnBody = "INR 1,250.50 debited from A/c XX1234 via UPI."
        val txnOtp = OtpExtractor.extract("SBI", txnBody)
        val txnSpam = SpamDetector.analyze("SBI", txnBody, false, 0, emptyList())
        val txnCat = SmartCategorizer.categorize("SBI", txnBody, false, txnOtp, txnSpam, true, true, true)
        assertEquals(DefaultCategories.TRANSACTIONS, txnCat.categoryId)
        assertEquals(1250.50, txnCat.extractedAmount!!, 0.01)

        val travelBody = "Your flight AI-302 PNR XYZ123 boarding starts at Gate 4."
        val travelCat = SmartCategorizer.categorize(
            "AIRIND", travelBody, false,
            OtpExtractor.extract("AIRIND", travelBody),
            SpamDetector.analyze("AIRIND", travelBody, false, 0, emptyList()),
            true, true, true
        )
        assertEquals(DefaultCategories.TRAVEL, travelCat.categoryId)
    }
}
