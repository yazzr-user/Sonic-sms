package com.example.notification

import android.content.Context
import android.content.SharedPreferences
import com.example.data.preferences.SonicSettings

/**
 * Ultra-fast synchronous notification preferences mirror.
 * Avoids DataStore/JSON/Room initialization on the critical BroadcastReceiver notification path.
 */
object FastNotificationPrefs {
    private const val PREF_NAME = "sonic_fast_notif_v1"

    private const val KEY_CHANNELS_INIT = "channels_init_v1"
    private const val KEY_NOTIFS_ENABLED = "notifs_enabled"
    private const val KEY_SHOW_SENDER = "show_sender"
    private const val KEY_SHOW_PREVIEW = "show_preview"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_CUSTOM_SOUND = "custom_sound"
    private const val KEY_VIB_ENABLED = "vib_enabled"
    private const val KEY_VIB_PATTERN = "vib_pattern"
    private const val KEY_GROUPING = "grouping"
    private const val KEY_IMPORTANCE = "importance"
    private const val KEY_ACCENT_HEX = "accent_hex"
    private const val KEY_PROFILE = "profile"
    private const val KEY_HIDE_OTP = "hide_otp"
    private const val KEY_LOCK_HIDE = "lock_hide"
    private const val KEY_ACTION_REPLY = "act_reply"
    private const val KEY_ACTION_COPY_OTP = "act_copy_otp"
    private const val KEY_ACTION_COPY_MSG = "act_copy_msg"
    private const val KEY_ACTION_MARK_READ = "act_mark_read"
    private const val KEY_ACTION_DELETE = "act_delete"
    private const val KEY_BLOCKED_SET = "blocked_senders"

    data class Snapshot(
        val channelsInitialized: Boolean,
        val notificationsEnabled: Boolean,
        val showSender: Boolean,
        val showPreview: Boolean,
        val soundEnabled: Boolean,
        val customSoundUri: String,
        val vibrationEnabled: Boolean,
        val vibrationPattern: String,
        val grouping: Boolean,
        val importance: String,
        val accentHex: String,
        val activeProfile: String,
        val hideOtpInNotif: Boolean,
        val lockScreenHide: Boolean,
        val actionReply: Boolean,
        val actionCopyOtp: Boolean,
        val actionCopyMessage: Boolean,
        val actionMarkRead: Boolean,
        val actionDelete: Boolean,
        val blockedSenders: Set<String>
    )

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun areChannelsInitialized(context: Context): Boolean = prefs(context).getBoolean(KEY_CHANNELS_INIT, false)

    fun markChannelsInitialized(context: Context) {
        prefs(context).edit().putBoolean(KEY_CHANNELS_INIT, true).apply()
    }

    fun readSnapshot(context: Context): Snapshot {
        val p = prefs(context)
        return Snapshot(
            channelsInitialized = p.getBoolean(KEY_CHANNELS_INIT, false),
            notificationsEnabled = p.getBoolean(KEY_NOTIFS_ENABLED, true),
            showSender = p.getBoolean(KEY_SHOW_SENDER, true),
            showPreview = p.getBoolean(KEY_SHOW_PREVIEW, true),
            soundEnabled = p.getBoolean(KEY_SOUND_ENABLED, true),
            customSoundUri = p.getString(KEY_CUSTOM_SOUND, "default") ?: "default",
            vibrationEnabled = p.getBoolean(KEY_VIB_ENABLED, true),
            vibrationPattern = p.getString(KEY_VIB_PATTERN, "default") ?: "default",
            grouping = p.getBoolean(KEY_GROUPING, true),
            importance = p.getString(KEY_IMPORTANCE, "high") ?: "high",
            accentHex = p.getString(KEY_ACCENT_HEX, "#00E5FF") ?: "#00E5FF",
            activeProfile = p.getString(KEY_PROFILE, "Standard") ?: "Standard",
            hideOtpInNotif = p.getBoolean(KEY_HIDE_OTP, false),
            lockScreenHide = p.getBoolean(KEY_LOCK_HIDE, false),
            actionReply = p.getBoolean(KEY_ACTION_REPLY, true),
            actionCopyOtp = p.getBoolean(KEY_ACTION_COPY_OTP, true),
            actionCopyMessage = p.getBoolean(KEY_ACTION_COPY_MSG, true),
            actionMarkRead = p.getBoolean(KEY_ACTION_MARK_READ, true),
            actionDelete = p.getBoolean(KEY_ACTION_DELETE, false),
            blockedSenders = p.getStringSet(KEY_BLOCKED_SET, emptySet()) ?: emptySet()
        )
    }

    fun syncFromSettings(context: Context, s: SonicSettings) {
        prefs(context).edit()
            .putBoolean(KEY_NOTIFS_ENABLED, s.notificationsEnabled)
            .putBoolean(KEY_SHOW_SENDER, s.showSenderInNotification)
            .putBoolean(KEY_SHOW_PREVIEW, s.showPreviewInNotification)
            .putBoolean(KEY_SOUND_ENABLED, s.soundEnabled)
            .putString(KEY_CUSTOM_SOUND, s.customSoundUri)
            .putBoolean(KEY_VIB_ENABLED, s.vibrationEnabled)
            .putString(KEY_VIB_PATTERN, s.vibrationPattern)
            .putBoolean(KEY_GROUPING, s.notificationGrouping)
            .putString(KEY_IMPORTANCE, s.notificationImportance)
            .putString(KEY_ACCENT_HEX, s.notificationAccentHex)
            .putString(KEY_PROFILE, s.activeNotificationProfile)
            .putBoolean(KEY_HIDE_OTP, s.otpHideInNotifications)
            .putBoolean(KEY_LOCK_HIDE, s.lockScreenHideContent)
            .putBoolean(KEY_ACTION_REPLY, s.actionReplyEnabled)
            .putBoolean(KEY_ACTION_COPY_OTP, s.actionCopyOtpEnabled)
            .putBoolean(KEY_ACTION_COPY_MSG, s.actionCopyMessageEnabled)
            .putBoolean(KEY_ACTION_MARK_READ, s.actionMarkReadEnabled)
            .putBoolean(KEY_ACTION_DELETE, s.actionDeleteEnabled)
            .apply()
    }

    fun setBlockedSender(context: Context, normalizedAddress: String, blocked: Boolean) {
        val p = prefs(context)
        val current = HashSet(p.getStringSet(KEY_BLOCKED_SET, emptySet()) ?: emptySet())
        val key = normalizedAddress.lowercase()
        if (blocked) current.add(key) else current.remove(key)
        p.edit().putStringSet(KEY_BLOCKED_SET, current).apply()
    }

    fun replaceBlockedSenders(context: Context, addresses: Collection<String>) {
        prefs(context).edit()
            .putStringSet(KEY_BLOCKED_SET, addresses.map { it.lowercase() }.toSet())
            .apply()
    }
}
