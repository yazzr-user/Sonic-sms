package com.example.sms.receiver

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.SonicSmsApplication
import com.example.data.local.entity.MessageEntity
import com.example.sms.DefaultSmsHelper
import com.example.sms.SmsTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val isDefault = DefaultSmsHelper.isDefaultSmsApp(context)

        // Avoid double processing when Sonic SMS is default SMS handler (both SMS_DELIVER and SMS_RECEIVED fire)
        if (action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION && isDefault) return
        if (action == Telephony.Sms.Intents.SMS_DELIVER_ACTION && !isDefault) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val simSlot = intent.getIntExtra("slot", intent.getIntExtra("android.telephony.extra.SLOT_INDEX", -1))
        val groupedBySender = LinkedHashMap<String, StringBuilder>()
        var timestamp = System.currentTimeMillis()

        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "Unknown"
            timestamp = sms.timestampMillis.takeIf { it > 0 } ?: timestamp
            groupedBySender.getOrPut(sender) { StringBuilder() }.append(sms.displayMessageBody ?: "")
        }

        val app = context.applicationContext as? SonicSmsApplication ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for ((sender, bodyBuilder) in groupedBySender) {
                    val fullBody = bodyBuilder.toString()
                    if (isDefault) {
                        SmsTransport.writeReceivedToTelephonyProvider(context, sender, fullBody, timestamp)
                    }
                    app.container.smsRepository.processIncomingSms(
                        sender = sender,
                        body = fullBody,
                        timestamp = timestamp,
                        simSlot = simSlot
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class MmsWapPushReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Required receiver component for Android Default SMS Role eligibility.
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
