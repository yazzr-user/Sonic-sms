package com.example.sms

import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import com.example.sms.receiver.SmsStatusReceiver

object SmsTransport {

    fun sendSms(
        context: Context,
        messageId: Long,
        destinationAddress: String,
        body: String,
        simSlot: Int = -1
    ): Boolean {
        if (!DefaultSmsHelper.hasSendPermission(context)) return false
        if (destinationAddress.isBlank() || body.isBlank()) return false

        return try {
            val smsManager = resolveSmsManager(context, simSlot)
            val parts = smsManager.divideMessage(body)

            val sentIntents = ArrayList<PendingIntent>(parts.size)
            val deliveryIntents = ArrayList<PendingIntent>(parts.size)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val receiverClass = SmsStatusReceiver::class.java

            for (i in parts.indices) {
                val sentRaw = Intent(context, receiverClass)
                sentRaw.action = SmsStatusReceiver.ACTION_SMS_SENT
                sentRaw.putExtra(SmsStatusReceiver.EXTRA_MESSAGE_ID, messageId)
                val sentIntent = PendingIntent.getBroadcast(
                    context,
                    (messageId.toInt() * 100) + i,
                    sentRaw,
                    flags
                )

                val deliveredRaw = Intent(context, receiverClass)
                deliveredRaw.action = SmsStatusReceiver.ACTION_SMS_DELIVERED
                deliveredRaw.putExtra(SmsStatusReceiver.EXTRA_MESSAGE_ID, messageId)
                val deliveryIntent = PendingIntent.getBroadcast(
                    context,
                    (messageId.toInt() * 100) + 50 + i,
                    deliveredRaw,
                    flags
                )

                sentIntents.add(sentIntent)
                deliveryIntents.add(deliveryIntent)
            }

            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(
                    destinationAddress,
                    null,
                    parts,
                    sentIntents,
                    deliveryIntents
                )
            } else {
                smsManager.sendTextMessage(
                    destinationAddress,
                    null,
                    body,
                    sentIntents.first(),
                    deliveryIntents.first()
                )
            }

            if (DefaultSmsHelper.isDefaultSmsApp(context)) {
                writeSentToTelephonyProvider(context, destinationAddress, body)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun writeReceivedToTelephonyProvider(context: Context, address: String, body: String, timestamp: Long) {
        if (!DefaultSmsHelper.isDefaultSmsApp(context)) return
        try {
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, address)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, timestamp)
                put(Telephony.Sms.READ, 0)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
            }
            context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
        } catch (_: Exception) {
        }
    }

    private fun writeSentToTelephonyProvider(context: Context, address: String, body: String) {
        try {
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, address)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, System.currentTimeMillis())
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
            }
            context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
        } catch (_: Exception) {
        }
    }

    private fun resolveSmsManager(context: Context, simSlot: Int): SmsManager {
        val sims = if (simSlot >= 0) SimHelper.getActiveSims(context) else emptyList()
        val chosenSubId = sims.firstOrNull { it.slotIndex == simSlot }?.subscriptionId
        return if (chosenSubId != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java).createForSubscriptionId(chosenSubId)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getSmsManagerForSubscriptionId(chosenSubId)
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
        }
    }
}
