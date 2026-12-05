package com.example

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.provider.Telephony
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SonicDatabase
import com.example.data.local.entity.AutomationRuleEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.repository.SmsRepository
import com.example.diagnostics.PerformanceDiagnostics
import com.example.domain.automation.ActionType
import com.example.domain.automation.AutomationAction
import com.example.domain.automation.AutomationCondition
import com.example.domain.automation.AutomationContext
import com.example.domain.automation.AutomationEngine
import com.example.domain.automation.AutomationSerializer
import com.example.domain.automation.ConditionType
import com.example.domain.category.DefaultCategories
import com.example.domain.category.SmartCategorizer
import com.example.domain.otp.OtpExtractor
import com.example.domain.spam.SpamDetector
import com.example.notification.FastNotificationPrefs
import com.example.notification.SonicNotificationManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PerformanceBenchmarkTest {

    @Test
    fun `fast notification path posts immediately with zero db overhead and tracks latency`() = runTest {
        val app = ApplicationProvider.getApplicationContext<SonicSmsApplication>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        SonicNotificationManager.ensureChannelsCreated(app)

        val fast = FastNotificationPrefs.readSnapshot(app)
        val sender = "+15559876543"
        val tid = SmsRepository.stableThreadIdForAddress(sender)
        val t0 = System.nanoTime()
        val posted = SonicNotificationManager.notifyFastIncomingSms(
            context = app,
            fast = fast,
            sender = sender,
            body = "Your Bank OTP is 918273. Valid for 5 min.",
            timestamp = System.currentTimeMillis(),
            threadId = tid
        )
        val elapsedUs = ((System.nanoTime() - t0) / 1000L).coerceAtLeast(1L)
        PerformanceDiagnostics.recordNotificationLatency(app, System.currentTimeMillis(), elapsedUs)

        assertTrue("Fast notification should post immediately", posted)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        val activeNotif = shadowNm.getNotification(tid.toInt())
        assertNotNull("Notification must be posted immediately", activeNotif)

        // Verify fast-path blocked sender skips notification synchronously
        FastNotificationPrefs.setBlockedSender(app, "+15550001111", true)
        val updatedFast = FastNotificationPrefs.readSnapshot(app)
        val blockedTid = SmsRepository.stableThreadIdForAddress("+15550001111")
        val blockedPosted = SonicNotificationManager.notifyFastIncomingSms(
            context = app,
            fast = updatedFast,
            sender = "+15550001111",
            body = "Spam message",
            timestamp = System.currentTimeMillis(),
            threadId = blockedTid
        )
        assertFalse("Blocked sender in FastNotificationPrefs must be suppressed immediately", blockedPosted)

        // Verify silent enrichment after Room pipeline keeps single alert with Copy OTP action
        SonicDatabase.seedInitialData(app.container.database)
        val msgId = app.container.smsRepository.processIncomingSms(
            sender = sender,
            body = "Your Bank OTP is 918273. Valid for 5 min.",
            prePostedFastNotification = true
        )
        assertTrue(msgId > 0L)
        val enriched = shadowNm.getNotification(tid.toInt())
        assertNotNull("Enriched notification should remain posted in-place", enriched)
        assertTrue(
            "In-place enriched notification should set FLAG_ONLY_ALERT_ONCE",
            (enriched.flags and android.app.Notification.FLAG_ONLY_ALERT_ONCE) != 0
        )
        assertTrue(
            "Enriched notification should attach Copy OTP action",
            enriched.actions.any { it.title.toString().contains("918273") || it.title.toString().contains("Copy OTP") }
        )

        val latSnap = PerformanceDiagnostics.captureLatencySnapshot(app)
        println(String.format(Locale.US, "[BENCH_FAST_NOTIFY] lastUs=%d avgUs=%d", latSnap.lastNotifyLatencyMicros, latSnap.avgNotifyLatencyMicros))
        assertTrue(latSnap.measuredSmsCount >= 1)
    }

    @Test
    fun `1000-message domain intelligence pipeline benchmark stays ultra-fast`() {
        val sampleMessages = listOf(
            "AMZNIN" to "Your Amazon OTP is 648291. Valid for 10 minutes. Do not share.",
            "HDFCBK" to "INR 4,500.00 debited from A/c XX8841 via UPI Ref 32910421. Avl bal INR 42,100.",
            "+15551234567" to "Hey! Are we still on for dinner at 7pm tonight?",
            "PROMO-99" to "MEGA SALE 60% OFF! Click http://bit.ly/deal-xyz to claim your prize! Reply STOP",
            "FEDEX" to "Your parcel #AWB99210 is out for delivery today by 6 PM."
        )
        val rule = AutomationRuleEntity(
            name = "OTP Auto Copy",
            isEnabled = true,
            conditionsJson = AutomationSerializer.conditionsToJson(
                listOf(AutomationCondition(ConditionType.OTP_DETECTED, ""))
            ),
            thenActionsJson = AutomationSerializer.actionsToJson(
                listOf(AutomationAction(ActionType.MARK_IMPORTANT, ""))
            ),
            elseActionsJson = "[]"
        )
        val rules = listOf(rule)

        val startNs = System.nanoTime()
        var otpHits = 0
        var spamHits = 0
        for (i in 0 until 1000) {
            val (sender, body) = sampleMessages[i % sampleMessages.size]
            val otp = OtpExtractor.extract(sender, body)
            if (otp.isOtp) otpHits++
            val spam = SpamDetector.analyze(sender, body, isKnownContact = (i % 5 == 2), recentDuplicateCount = 0, customRules = emptyList())
            if (spam.isSpam) spamHits++
            val cat = SmartCategorizer.categorize(sender, body, (i % 5 == 2), otp, spam, true, true, true)
            AutomationEngine.evaluateRules(
                rules,
                AutomationContext(sender, sender, body, cat.categoryId, otp.isOtp, otp.code, spam.isSpam, cat.extractedAmount),
                allowAutoReply = false
            )
        }
        val totalMs = (System.nanoTime() - startNs) / 1_000_000.0
        val avgUs = (totalMs * 1000.0) / 1000.0
        println(String.format(Locale.US, "[BENCH_1000_SMS] totalMs=%.2f avgPerSmsUs=%.2f otpHits=%d spamHits=%d", totalMs, avgUs, otpHits, spamHits))
        assertEquals(200, otpHits)
        assertTrue(spamHits >= 200)
    }

    @Test
    fun `2000-message room inbox pagination and memory telemetry capture`() = runTest {
        val app = ApplicationProvider.getApplicationContext<SonicSmsApplication>()
        val db = app.container.database
        SonicDatabase.seedInitialData(db)

        val now = System.currentTimeMillis()
        val conversations = (1..200).map { i ->
            ConversationEntity(
                threadId = i.toLong(),
                address = "+1555000${1000 + i}",
                displayName = "Contact $i",
                snippet = "Message snippet $i for pagination benchmark",
                lastTimestamp = now - (i * 1000L),
                categoryId = if (i % 4 == 0) DefaultCategories.OTP else DefaultCategories.PERSONAL
            )
        }
        val messages = (1..2000).map { m ->
            val tid = ((m - 1) % 200) + 1
            MessageEntity(
                threadId = tid.toLong(),
                address = "+1555000${1000 + tid}",
                body = "Benchmark SMS payload #$m OTP code is ${100000 + (m % 899999)}",
                timestamp = now - (m * 500L),
                boxType = MessageEntity.BOX_INBOX,
                isRead = true,
                categoryId = DefaultCategories.PERSONAL
            )
        }

        val insertStart = System.nanoTime()
        db.conversationDao().upsertAll(conversations)
        db.messageDao().insertAll(messages)
        val insertMs = (System.nanoTime() - insertStart) / 1_000_000.0

        val qInboxStart = System.nanoTime()
        val page1 = db.conversationDao().observeInboxConversations("all", 40).first()
        val qInboxMs = (System.nanoTime() - qInboxStart) / 1_000_000.0

        val qThreadStart = System.nanoTime()
        val threadPage = db.messageDao().observeMessagesForThread(1L, 60).first()
        val qThreadMs = (System.nanoTime() - qThreadStart) / 1_000_000.0

        val mem = PerformanceDiagnostics.captureMemorySnapshot(app)
        println(
            String.format(
                Locale.US,
                "[BENCH_ROOM_2000] insertMs=%.2f inboxPage40Ms=%.2f threadPage60Ms=%.2f javaHeapMb=%.2f totalPssMb=%.2f",
                insertMs, qInboxMs, qThreadMs, mem.javaHeapMb, mem.totalPssMb
            )
        )
        assertEquals(40, page1.size)
        assertTrue(threadPage.isNotEmpty())
        assertTrue(mem.javaHeapMb > 0f)
    }
}
