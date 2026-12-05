package com.example.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat

data class SimSlotInfo(
    val subscriptionId: Int,
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String
)

object SimHelper {

    fun getActiveSims(context: Context): List<SimSlotInfo> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return emptyList()
        }
        return try {
            val manager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                ?: return emptyList()
            val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                manager.activeSubscriptionInfoList
            } else {
                @Suppress("DEPRECATION")
                manager.activeSubscriptionInfoList
            }
            list?.map { info ->
                SimSlotInfo(
                    subscriptionId = info.subscriptionId,
                    slotIndex = info.simSlotIndex,
                    displayName = info.displayName?.toString().orEmpty().ifBlank { "SIM ${info.simSlotIndex + 1}" },
                    carrierName = info.carrierName?.toString().orEmpty()
                )
            } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
