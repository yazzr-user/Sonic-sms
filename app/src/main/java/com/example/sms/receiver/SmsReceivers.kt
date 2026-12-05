package com.example.sms.receiver

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.SonicSmsApplication
import com.example.data.local.entity.MessageEntity
import com.example.data.repository.SmsRepository
import com.example.diagnostics.PerformanceDiagnostics
import com.example.notification.FastNotificationPrefs
import com.example.notification.SonicNotificationManager
import com.example.sms.DefaultSmsHelper
import com.example.sms.SmsTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val rxStartNs = System.nanoTime()
        val rxEpochMs = System.currentTimeMillis()

        val action = intent.action ?: return
        val isDefault = DefaultSmsHelper.isDefaultSmsApp(context)

        // Avoid double processing when Sonic SMS is default SMS handler (both SMS_DELIVER and SMS_RECEIVED fire)
        if (action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION && isDefault) return
        if (action == Telephony.Sms.Intents.SMS_DELIVER_ACTION && !isDefault) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val simSlot = intent.getIntExtra("slot", intent.getIntExtra("android.telephony.extra.SLOT_INDEX", -1))
        val fastPrefs = FastNotificationPrefs.readSnapshot(context)

        // Fast-path PDU merge: zero-allocation path for common single-part SMS
        val mergedMessages: List<Triple<String, String, Long>> = if (messages.size == 1) {
            val sms = messages[0]
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "Unknown"
            val body = sms.displayMessageBody ?: ""
            val ts = sms.timestampMillis.takeIf { it > 0 } ?: rxEpochMs
            listOf(Triple(sender, body, ts))
        } else {
            val grouped = LinkedHashMap<String, StringBuilder>(2)
            var ts = rxEpochMs
            for (sms in messages) {
                val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "Unknown"
                ts = sms.timestampMillis.takeIf { it > 0 } ?: ts
                grouped.getOrPut(sender) { StringBuilder() }.append(sms.displayMessageBody ?: "")
            }
            grouped.entries.map { Triple(it.key, it.value.toString(), ts) }
        }

        // PRIORITY 1: Post notification IMMEDIATELY before touching Room DB, Contacts, OTP, Spam, or UI!
        var postedFastNotif = false
        for ((sender, body, ts) in mergedMessages) {
            val normalized = SmsRepository.normalizeAddress(sender)
            val threadId = SmsRepository.stableThreadIdForAddress(normalized)
            val posted = SonicNotificationManager.notifyFastIncomingSms(
                context = context,
                fast = fastPrefs,
                sender = normalized,
                body = body,
                timestamp = ts,
                threadId = threadId
            )
            if (posted) postedFastNotif = true
        }

        val notifyElapsedMicros = ((System.nanoTime() - rxStartNs) / 1000L).coerceAtLeast(1L)
        PerformanceDiagnostics.recordNotificationLatency(context, rxEpochMs, notifyElapsedMicros)

        // PRIORITY 2: Offload Telephony write, OTP, Spam, Categorization, Automation & Room DB asynchronously
        val app = context.applicationContext as? SonicSmsApplication ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val asyncStartNs = System.nanoTime()
            try {
                for ((sender, body, ts) in mergedMessages) {
                    if (isDefault) {
                        SmsTransport.writeReceivedToTelephonyProvider(context, sender, body, ts)
                    }
                    app.container.smsRepository.processIncomingSms(
                        sender = sender,
                        body = body,
                        timestamp = ts,
                        simSlot = simSlot,
                        prePostedFastNotification = postedFastNotif
                    )
                }
            } finally {
                val asyncMs = ((System.nanoTime() - asyncStartNs) / 1_000_000L).coerceAtLeast(1L)
                PerformanceDiagnostics.recordAsyncPipelineDuration(context, asyncMs)
                pending.finish()
            }
        }
    }
}

class MmsWapPushReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
    }
}

class SmsStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(EXTRA_MESSAGE_ID, -1L)
        if (messageId <= 0L) return
        val app = context.applicationContext as? SonicSmsApplication ?: return
        val dao = app.container.database.messageDao()

        val newStatus = when (intent.action) {
            ACTION_SMS_SENT -> if (resultCode == Activity.RESULT_OK) {
                MessageEntity.DELIVERY_SENT
            } else {
                MessageEntity.DELIVERY_FAILED
            }
            ACTION_SMS_DELIVERED -> if (resultCode == Activity.RESULT_OK) {
                MessageEntity.DELIVERY_DELIVERED
            } else {
                MessageEntity.DELIVERY_SENT
            }
            else -> return
        }

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                dao.updateDeliveryStatus(messageId, newStatus)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SMS_SENT = "com.example.SMS_SENT"
        const val ACTION_SMS_DELIVERED = "com.example.SMS_DELIVERED"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
    }
}
