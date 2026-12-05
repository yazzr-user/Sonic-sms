package com.example

import com.example.domain.otp.OtpExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpExtractorTest {

    @Test
    fun `extracts 6 digit otp even when message contains currency and card digits`() {
        val body = "Rs. 4500.00 spent on card ending in 9812 at 12:30. Use OTP 739204 to authorize. Valid for 5 minutes."
        val res = OtpExtractor.extract("HDFCBK", body, receivedTimestamp = 1_000_000L)
        assertTrue(res.isOtp)
        assertEquals("739204", res.code)
        assertEquals(1_000_000L + 5 * 60_000L, res.expiresAtMillis)
    }

    @Test
    fun `extracts alphanumeric verification code`() {
        val body = "G-492817 is your Google verification code. Do not share it with anyone."
        val res = OtpExtractor.extract("GOOGLE", body)
        assertTrue(res.isOtp)
        assertEquals("G-492817", res.code)
        assertEquals("Google", res.issuer)
    }

    @Test
    fun `does not misclassify regular balance or phone number message as otp`() {
        val body = "Your order #998124 has been delivered. Call 1800-555-0199 for help."
        val res = OtpExtractor.extract("DELIVR", body)
        assertFalse(res.isOtp)
    }

    @Test
    fun `uses custom expiry fallback when message lacks duration`() {
        val res = OtpExtractor.extract("AUTHY", "Your login code is 8841", receivedTimestamp = 10_000L, defaultExpiryMinutes = 15)
        assertTrue(res.isOtp)
        assertEquals("8841", res.code)
        assertNotNull(res.expiresAtMillis)
        assertEquals(10_000L + 15 * 60_000L, res.expiresAtMillis)
    }
}
