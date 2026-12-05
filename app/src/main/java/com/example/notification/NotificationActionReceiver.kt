package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.RemoteInput
import com.example.SonicSmsApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? SonicSmsApplication ?: return
        val repo = app.container.smsRepository
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        val threadId = intent.getLongExtra(EXTRA_THREAD_ID, -1L)

        when (intent.action) {
            ACTION_COPY_OTP -> {
                val code = intent.getStringExtra(EXTRA_OTP_CODE).orEmpty()
                if (code.isNotBlank()) {
                    repo.copyToClipboard("OTP Code", code)
                    Toast.makeText(context, "Copied OTP $code", Toast.LENGTH_SHORT).show()
                }
                if (notifId != -1) SonicNotificationManager.cancelNotification(context, notifId)
            }
            ACTION_COPY_MESSAGE -> {
                val body = intent.getStringExtra(EXTRA_MESSAGE_BODY).orEmpty()
                if (body.isNotBlank()) {
                    repo.copyToClipboard("SMS Message", body)
                    Toast.makeText(context, "Copied message", Toast.LENGTH_SHORT).show()
                }
            }
            ACTION_MARK_READ -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (threadId > 0) repo.markThreadRead(threadId)
                    } finally {
                        if (notifId != -1) SonicNotificationManager.cancelNotification(context, notifId)
                        pending.finish()
                    }
                }
            }
            ACTION_DELETE_MESSAGE -> {
                val msgId = intent.getLongExtra(EXTRA_MESSAGE_ID, -1L)
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (msgId > 0) repo.bulkDeleteMessages(listOf(msgId))
                    } finally {
                        if (notifId != -1) SonicNotificationManager.cancelNotification(context, notifId)
                        pending.finish()
                    }
                }
            }
            ACTION_REPLY -> {
                val address = intent.getStringExtra(EXTRA_ADDRESS).orEmpty()
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(SonicNotificationManager.KEY_TEXT_REPLY)
                    ?.toString()
                    ?.trim()
                    .orEmpty()
                if (address.isNotBlank() && replyText.isNotBlank()) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            repo.sendSms(address, replyText, existingThreadId = threadId.takeIf { it > 0 })
                            if (threadId > 0) repo.markThreadRead(threadId)
                        } finally {
                            if (notifId != -1) SonicNotificationManager.cancelNotification(context, notifId)
                            pending.finish()
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_COPY_OTP = "com.example.ACTION_COPY_OTP"
        const val ACTION_COPY_MESSAGE = "com.example.ACTION_COPY_MESSAGE"
        const val ACTION_MARK_READ = "com.example.ACTION_MARK_READ"
        const val ACTION_DELETE_MESSAGE = "com.example.ACTION_DELETE_MESSAGE"
        const val ACTION_REPLY = "com.example.ACTION_REPLY"

        const val EXTRA_OTP_CODE = "extra_otp_code"
        const val EXTRA_MESSAGE_BODY = "extra_message_body"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
        const val EXTRA_THREAD_ID = "extra_thread_id"
        const val EXTRA_ADDRESS = "extra_address"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
