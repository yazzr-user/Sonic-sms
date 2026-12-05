package com.example.sms.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.telephony.TelephonyManager
import com.example.SonicSmsApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Lightweight non-persistent Service for RESPOND_VIA_MESSAGE quick replies.
 * Stops immediately after dispatching the SMS so zero background RAM is retained.
 */
class HeadlessSmsSendService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != TelephonyManager.ACTION_RESPOND_VIA_MESSAGE) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val message = intent.extras?.getString(Intent.EXTRA_TEXT)
        val recipient = intent.data?.schemeSpecificPart?.substringBefore("?")
        val app = applicationContext as? SonicSmsApplication

        if (message.isNullOrBlank() || recipient.isNullOrBlank() || app == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        serviceScope.launch {
            try {
                app.container.smsRepository.sendSms(recipient, message)
            } finally {
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
