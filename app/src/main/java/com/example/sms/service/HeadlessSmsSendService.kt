package com.example.sms.service

import android.app.IntentService
import android.content.Intent
import android.telephony.TelephonyManager
import com.example.SonicSmsApplication
import kotlinx.coroutines.runBlocking

@Suppress("DEPRECATION")
class HeadlessSmsSendService : IntentService("HeadlessSmsSendService") {
    @Deprecated("Deprecated in Java")
    override fun onHandleIntent(intent: Intent?) {
        if (intent?.action != TelephonyManager.ACTION_RESPOND_VIA_MESSAGE) return
        val extras = intent.extras ?: return
        val message = extras.getString(Intent.EXTRA_TEXT) ?: return
        val recipient = intent.data?.schemeSpecificPart?.substringBefore("?") ?: return
        val app = applicationContext as? SonicSmsApplication ?: return
        runBlocking {
            app.container.smsRepository.sendSms(recipient, message)
        }
    }
}
