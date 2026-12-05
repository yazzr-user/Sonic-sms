package com.example.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.preferences.SonicSettings
import com.example.domain.category.DefaultCategories

object SonicNotificationManager {

    const val GROUP_KEY_MESSAGES = "com.example.SONIC_SMS_GROUP"
    const val KEY_TEXT_REPLY = "key_text_reply"

    const val CHANNEL_PERSONAL = "sonic_personal"
    const val CHANNEL_OTP = "sonic_otp"
    const val CHANNEL_BANKING = "sonic_banking"
    const val CHANNEL_ALERTS = "sonic_alerts"
    const val CHANNEL_PROMO = "sonic_promo"
    const val CHANNEL_SPAM = "sonic_spam"
    const val CHANNEL_GENERAL = "sonic_general"

    fun ensureChannelsCreated(context: Context, force: Boolean = false) {
        if (!force && FastNotificationPrefs.areChannelsInitialized(context)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val channels = listOf(
            NotificationChannel(CHANNEL_PERSONAL, context.getString(R.string.channel_personal_name), NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                setSound(defaultSound, audioAttrs)
            },
            NotificationChannel(CHANNEL_OTP, context.getString(R.string.channel_otp_name), NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 120, 80, 180)
                setSound(defaultSound, audioAttrs)
            },
            NotificationChannel(CHANNEL_BANKING, context.getString(R.string.channel_banking_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_ALERTS, context.getString(R.string.channel_alerts_name), NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                setBypassDnd(true)
            },
            NotificationChannel(CHANNEL_PROMO, context.getString(R.string.channel_promo_name), NotificationManager.IMPORTANCE_LOW).apply {
                enableVibration(false)
                setSound(null, null)
            },
            NotificationChannel(CHANNEL_SPAM, context.getString(R.string.channel_spam_name), NotificationManager.IMPORTANCE_MIN).apply {
                enableVibration(false)
                setSound(null, null)
            },
            NotificationChannel(CHANNEL_GENERAL, context.getString(R.string.channel_general_name), NotificationManager.IMPORTANCE_DEFAULT)
        )
        manager.createNotificationChannels(channels)
        FastNotificationPrefs.markChannelsInitialized(context)
    }

    fun channelIdForCategory(categoryId: String, isSpam: Boolean): String {
        if (isSpam) return CHANNEL_SPAM
        return when (categoryId) {
            DefaultCategories.PERSONAL -> CHANNEL_PERSONAL
            DefaultCategories.OTP -> CHANNEL_OTP
            DefaultCategories.BANKING, DefaultCategories.TRANSACTIONS, DefaultCategories.BILLS -> CHANNEL_BANKING
            DefaultCategories.ALERTS -> CHANNEL_ALERTS
            DefaultCategories.PROMOTIONS, DefaultCategories.OFFERS -> CHANNEL_PROMO
            DefaultCategories.SPAM, DefaultCategories.SUSPICIOUS -> CHANNEL_SPAM
            else -> CHANNEL_GENERAL
        }
    }

    /**
     * Zero-DB, zero-ContactLookup, zero-DataStore ultra-fast notification path executed immediately
     * when the SMS broadcast arrives.
     */
    fun notifyFastIncomingSms(
        context: Context,
        fast: FastNotificationPrefs.Snapshot,
        sender: String,
        body: String,
        timestamp: Long,
        threadId: Long
    ): Boolean {
        if (!fast.notificationsEnabled) return false
        if (fast.blockedSenders.contains(sender.lowercase())) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return false
            }
        }

        ensureChannelsCreated(context)
        val notifId = threadId.toInt()
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_THREAD_ID, threadId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentPendingIntent = PendingIntent.getActivity(context, notifId, openIntent, flags)

        val displayTitle = if (fast.showSender) sender else "New Message"
        val displayBody = if (fast.showPreview) body else "Tap to view message"
        val accentColor = parseAccentColor(fast.accentHex)

        val priority = when (fast.importance) {
            "high" -> NotificationCompat.PRIORITY_HIGH
            "low" -> NotificationCompat.PRIORITY_LOW
            else -> NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_PERSONAL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setWhen(timestamp)
            .setShowWhen(true)
            .setColor(accentColor)
            .setPriority(priority)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setVisibility(
                if (fast.lockScreenHide) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC
            )

        if (fast.grouping) {
            builder.setGroup(GROUP_KEY_MESSAGES)
        }
        if (!fast.soundEnabled) {
            builder.setSilent(true)
        } else if (fast.customSoundUri != "default" && fast.customSoundUri.isNotBlank()) {
            runCatching { Uri.parse(fast.customSoundUri) }.getOrNull()?.let { builder.setSound(it) }
        }

        if (fast.actionReply) {
            val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY).setLabel("Reply to $displayTitle").build()
            val replyPending = PendingIntent.getBroadcast(
                context,
                (notifId * 10) + 2,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_REPLY
                    putExtra(NotificationActionReceiver.EXTRA_ADDRESS, sender)
                    putExtra(NotificationActionReceiver.EXTRA_THREAD_ID, threadId)
                    putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            builder.addAction(
                NotificationCompat.Action.Builder(0, context.getString(R.string.action_reply), replyPending)
                    .addRemoteInput(remoteInput)
                    .build()
            )
        }

        if (fast.actionMarkRead) {
            val markReadPending = PendingIntent.getBroadcast(
                context,
                (notifId * 10) + 3,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_MARK_READ
                    putExtra(NotificationActionReceiver.EXTRA_THREAD_ID, threadId)
                    putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                },
                flags
            )
            builder.addAction(0, context.getString(R.string.action_mark_read), markReadPending)
        }

        NotificationManagerCompat.from(context).notify(notifId, builder.build())

        if (fast.vibrationEnabled && fast.vibrationPattern != "off") {
            triggerCustomVibration(context, fast.vibrationPattern)
        }
        return true
    }

    /**
     * Post-async enrichment: updates an already-displayed notification silently (setOnlyAlertOnce = true)
     * with resolved Contact Name, Copy OTP action, or cancels if Spam/Profile/Automation silenced it.
     */
    fun notifyIncomingMessage(
        context: Context,
        settings: SonicSettings,
        category: CategoryEntity?,
        conversation: ConversationEntity,
        messageId: Long,
        body: String,
        otpCode: String?,
        isSpam: Boolean,
        overrideSoundUri: String? = null,
        updateSilentlyInPlace: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val catId = category?.id ?: conversation.categoryId
        val silencedByProfile = when (settings.activeNotificationProfile) {
            "Focus" -> catId in listOf(DefaultCategories.PROMOTIONS, DefaultCategories.OFFERS, DefaultCategories.SPAM)
            "Night" -> catId !in listOf(DefaultCategories.OTP, DefaultCategories.ALERTS) && !conversation.isImportant
            "Work" -> catId in listOf(DefaultCategories.PROMOTIONS, DefaultCategories.OFFERS)
            else -> false
        }
        if (silencedByProfile) {
            if (updateSilentlyInPlace) cancelNotification(context, conversation.threadId.toInt())
            return
        }

        ensureChannelsCreated(context)
        val channelId = channelIdForCategory(catId, isSpam)
        val notifId = conversation.threadId.toInt()
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_THREAD_ID, conversation.threadId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentPendingIntent = PendingIntent.getActivity(context, notifId, openIntent, flags)

        val displayTitle = if (settings.showSenderInNotification) conversation.displayName else "New Message"
        val displayBody = when {
            !otpCode.isNullOrBlank() && settings.otpHideInNotifications -> "Verification code received (hidden for privacy)"
            !settings.showPreviewInNotification -> "Tap to view message"
            else -> body
        }

        val accentColor = parseAccentColor(settings.notificationAccentHex)
        val priority = when {
            !otpCode.isNullOrBlank() && settings.otpHighPriorityNotification -> NotificationCompat.PRIORITY_MAX
            isSpam && settings.spamNotificationBehavior == "silent" -> NotificationCompat.PRIORITY_MIN
            settings.notificationImportance == "high" -> NotificationCompat.PRIORITY_HIGH
            settings.notificationImportance == "low" -> NotificationCompat.PRIORITY_LOW
            else -> NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setColor(accentColor)
            .setPriority(priority)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(updateSilentlyInPlace)
            .setVisibility(
                if (settings.lockScreenHideContent || (settings.otpHideInNotifications && !otpCode.isNullOrBlank())) {
                    NotificationCompat.VISIBILITY_PRIVATE
                } else {
                    NotificationCompat.VISIBILITY_PUBLIC
                }
            )

        if (settings.notificationGrouping) {
            builder.setGroup(GROUP_KEY_MESSAGES)
        }

        if (updateSilentlyInPlace || (isSpam && settings.spamNotificationBehavior == "silent") || !settings.soundEnabled) {
            builder.setSilent(true)
        } else {
            val soundToPlay = overrideSoundUri ?: category?.soundUri ?: settings.customSoundUri
            if (soundToPlay != "default" && soundToPlay.isNotBlank()) {
                runCatching { Uri.parse(soundToPlay) }.getOrNull()?.let { builder.setSound(it) }
            }
        }

        if (!otpCode.isNullOrBlank() && settings.otpShowNotificationCopyAction && settings.actionCopyOtpEnabled) {
            val copyOtpIntent = PendingIntent.getBroadcast(
                context,
                (messageId.toInt() * 10) + 1,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_COPY_OTP
                    putExtra(NotificationActionReceiver.EXTRA_OTP_CODE, otpCode)
                    putExtra(NotificationActionReceiver.EXTRA_THREAD_ID, conversation.threadId)
                    putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                },
                flags
            )
            val label = if (settings.otpHideInNotifications) "Copy OTP" else "Copy $otpCode"
            builder.addAction(0, label, copyOtpIntent)
        }

        if (settings.actionReplyEnabled && !isSpam) {
            val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
                .setLabel("Reply to ${conversation.displayName}")
                .build()
            val replyPendingIntent = PendingIntent.getBroadcast(
                context,
                (messageId.toInt() * 10) + 2,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_REPLY
                    putExtra(NotificationActionReceiver.EXTRA_ADDRESS, conversation.address)
                    putExtra(NotificationActionReceiver.EXTRA_THREAD_ID, conversation.threadId)
                    putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            builder.addAction(
                NotificationCompat.Action.Builder(0, context.getString(R.string.action_reply), replyPendingIntent)
                    .addRemoteInput(remoteInput)
                    .build()
            )
        }

        if (settings.actionMarkReadEnabled) {
            val markReadIntent = PendingIntent.getBroadcast(
                context,
                (messageId.toInt() * 10) + 3,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_MARK_READ
                    putExtra(NotificationActionReceiver.EXTRA_THREAD_ID, conversation.threadId)
                    putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                },
                flags
            )
            builder.addAction(0, context.getString(R.string.action_mark_read), markReadIntent)
        }

        if (settings.actionCopyMessageEnabled && otpCode.isNullOrBlank()) {
            val copyMsgIntent = PendingIntent.getBroadcast(
                context,
                (messageId.toInt() * 10) + 4,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_COPY_MESSAGE
                    putExtra(NotificationActionReceiver.EXTRA_MESSAGE_BODY, body)
                    putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                },
                flags
            )
            builder.addAction(0, context.getString(R.string.action_copy_message), copyMsgIntent)
        }

        if (settings.actionDeleteEnabled) {
            val deleteIntent = PendingIntent.getBroadcast(
                context,
                (messageId.toInt() * 10) + 5,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_DELETE_MESSAGE
                    putExtra(NotificationActionReceiver.EXTRA_MESSAGE_ID, messageId)
                    putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                },
                flags
            )
            builder.addAction(0, context.getString(R.string.action_delete), deleteIntent)
        }

        NotificationManagerCompat.from(context).notify(notifId, builder.build())

        if (!updateSilentlyInPlace && settings.vibrationEnabled && !(isSpam && settings.spamNotificationBehavior == "silent")) {
            val patternKey = if (!otpCode.isNullOrBlank()) settings.otpVibrationPattern else (category?.vibrationPattern ?: settings.vibrationPattern)
            triggerCustomVibration(context, patternKey)
        }
    }

    fun triggerCustomVibration(context: Context, patternKey: String) {
        if (patternKey == "off") return
        val timings = when (patternKey) {
            "short" -> longArrayOf(0, 90)
            "double" -> longArrayOf(0, 120, 80, 150)
            "pulse" -> longArrayOf(0, 80, 60, 80, 60, 140)
            else -> longArrayOf(0, 180)
        }
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1))
        } catch (_: Exception) {
        }
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    private fun parseAccentColor(hex: String): Int {
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            0xFF00E5FF.toInt()
        }
    }
}
