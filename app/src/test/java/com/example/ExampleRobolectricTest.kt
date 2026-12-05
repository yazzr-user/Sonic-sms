package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SonicDatabase
import com.example.domain.category.DefaultCategories
import com.example.notification.SonicNotificationManager
import com.example.security.SecurityManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Sonic SMS", appName)
    }

    @Test
    fun `incoming sms pipeline extracts otp categorizes and persists in room`() = runTest {
        val app = ApplicationProvider.getApplicationContext<SonicSmsApplication>()
        SonicDatabase.seedInitialData(app.container.database)
        val repo = app.container.smsRepository

        val msgId = repo.processIncomingSms(
            sender = "AMZNIN",
            body = "Your Amazon OTP is 648291. Valid for 10 minutes.",
            suppressNotification = true
        )
        assertTrue(msgId > 0L)

        val otps = repo.observeOtpMessages("").first()
        assertTrue(otps.any { it.otpCode == "648291" })

        val inbox = repo.observeInbox("all", 50).first()
        val amazonConv = inbox.firstOrNull { it.address == "AMZNIN" }
        assertTrue(amazonConv != null)
        assertEquals(DefaultCategories.OTP, amazonConv?.categoryId)
    }

    @Test
    fun `pin hashing and notification channel setup work reliably`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SonicNotificationManager.ensureChannelsCreated(context)

        val salt = SecurityManager.generateSalt()
        val hash = SecurityManager.hashPin("4829", salt)
        assertTrue(SecurityManager.verifyPin("4829", hash, salt))
        assertFalse(SecurityManager.verifyPin("0000", hash, salt))
    }
}
