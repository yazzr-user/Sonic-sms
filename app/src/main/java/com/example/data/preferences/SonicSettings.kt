package com.example.data.preferences

import androidx.compose.runtime.Immutable
import org.json.JSONObject

@Immutable
data class SonicSettings(
    // 1. General
    val confirmBeforeSend: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val timestampFormat24h: Boolean = false,
    val defaultSimSlot: Int = -1,

    // 2. Inbox
    val showContactAvatars: Boolean = true,
    val markReadOnOpen: Boolean = true,
    val groupSmsEnabled: Boolean = true,
    val swipeLeftAction: String = "archive", // archive, delete, mark_read, pin
    val swipeRightAction: String = "pin",    // archive, delete, mark_read, pin
    val paginationPageSize: Int = 40,

    // 3. Smart Categories
    val autoCategorizationEnabled: Boolean = true,
    val isolateUnknownSenders: Boolean = true,
    val showCategoryBar: Boolean = true,

    // 4. OTP Manager
    val otpDetectionEnabled: Boolean = true,
    val otpAutoCategorize: Boolean = true,
    val otpAutoCopy: Boolean = false,
    val otpShowNotificationCopyAction: Boolean = true,
    val otpHideInNotifications: Boolean = false,
    val otpMaskCodeInList: Boolean = false,
    val otpCustomExpiryMinutes: Int = 10,
    val otpHighPriorityNotification: Boolean = true,
    val otpSoundUri: String = "default",
    val otpVibrationPattern: String = "double",
    val otpAutoDeleteExpired: Boolean = false,
    val otpAutoDeleteAfterHours: Int = 24,

    // 5. Spam Protection
    val spamDetectionEnabled: Boolean = true,
    val blockRepeatedMessages: Boolean = true,
    val suspiciousUrlCheck: Boolean = true,
    val phishingKeywordCheck: Boolean = true,
    val flagUnknownSenders: Boolean = true,
    val spamNotificationBehavior: String = "silent", // silent, hide, alert
    val onlineSenderIntelligenceEnabled: Boolean = false,
    val onlineLookupEndpoint: String = "",

    // 6. Notifications
    val notificationsEnabled: Boolean = true,
    val notificationImportance: String = "high", // high, default, low
    val notificationGrouping: Boolean = true,
    val showSenderInNotification: Boolean = true,
    val showPreviewInNotification: Boolean = true,
    val soundEnabled: Boolean = true,
    val customSoundUri: String = "default",
    val vibrationEnabled: Boolean = true,
    val vibrationPattern: String = "default", // default, short, double, pulse, off
    val dndBypassImportant: Boolean = false,
    val flashNotificationEnabled: Boolean = false,
    val notificationAccentHex: String = "#00E5FF",
    val activeNotificationProfile: String = "Standard", // Standard, Focus, Night, Work
    val actionReplyEnabled: Boolean = true,
    val actionCopyOtpEnabled: Boolean = true,
    val actionCopyMessageEnabled: Boolean = true,
    val actionMarkReadEnabled: Boolean = true,
    val actionDeleteEnabled: Boolean = false,

    // 7. Automation
    val automationEnabled: Boolean = true,
    val autoReplyEnabled: Boolean = false,

    // 8–10. Appearance, Theme & Chat Customization
    val activeThemeId: String = "liquid_glass_aurora",
    val themeMode: String = "liquid_glass", // liquid_glass, dark, amoled, light, custom

    // 11–12. Privacy & Security
    val biometricLockEnabled: Boolean = false,
    val appPinHash: String = "",
    val appPinSalt: String = "",
    val lockScreenHideContent: Boolean = false,
    val privateVaultProtected: Boolean = true,
    val autoLockTimeoutSeconds: Int = 60,

    // 14–15. Storage & Performance
    val lowPerformanceMode: Boolean = false,
    val autoCacheCleanupEnabled: Boolean = true
) {
    val isAppLockConfigured: Boolean
        get() = biometricLockEnabled || appPinHash.isNotBlank()

    fun toJson(): String {
        return JSONObject().apply {
            put("confirmBeforeSend", confirmBeforeSend)
            put("hapticFeedbackEnabled", hapticFeedbackEnabled)
            put("timestampFormat24h", timestampFormat24h)
            put("defaultSimSlot", defaultSimSlot)
            put("showContactAvatars", showContactAvatars)
            put("markReadOnOpen", markReadOnOpen)
            put("groupSmsEnabled", groupSmsEnabled)
            put("swipeLeftAction", swipeLeftAction)
            put("swipeRightAction", swipeRightAction)
            put("paginationPageSize", paginationPageSize)
            put("autoCategorizationEnabled", autoCategorizationEnabled)
            put("isolateUnknownSenders", isolateUnknownSenders)
            put("showCategoryBar", showCategoryBar)
            put("otpDetectionEnabled", otpDetectionEnabled)
            put("otpAutoCategorize", otpAutoCategorize)
            put("otpAutoCopy", otpAutoCopy)
            put("otpShowNotificationCopyAction", otpShowNotificationCopyAction)
            put("otpHideInNotifications", otpHideInNotifications)
            put("otpMaskCodeInList", otpMaskCodeInList)
            put("otpCustomExpiryMinutes", otpCustomExpiryMinutes)
            put("otpHighPriorityNotification", otpHighPriorityNotification)
            put("otpSoundUri", otpSoundUri)
            put("otpVibrationPattern", otpVibrationPattern)
            put("otpAutoDeleteExpired", otpAutoDeleteExpired)
            put("otpAutoDeleteAfterHours", otpAutoDeleteAfterHours)
            put("spamDetectionEnabled", spamDetectionEnabled)
            put("blockRepeatedMessages", blockRepeatedMessages)
            put("suspiciousUrlCheck", suspiciousUrlCheck)
            put("phishingKeywordCheck", phishingKeywordCheck)
            put("flagUnknownSenders", flagUnknownSenders)
            put("spamNotificationBehavior", spamNotificationBehavior)
            put("onlineSenderIntelligenceEnabled", onlineSenderIntelligenceEnabled)
            put("onlineLookupEndpoint", onlineLookupEndpoint)
            put("notificationsEnabled", notificationsEnabled)
            put("notificationImportance", notificationImportance)
            put("notificationGrouping", notificationGrouping)
            put("showSenderInNotification", showSenderInNotification)
            put("showPreviewInNotification", showPreviewInNotification)
            put("soundEnabled", soundEnabled)
            put("customSoundUri", customSoundUri)
            put("vibrationEnabled", vibrationEnabled)
            put("vibrationPattern", vibrationPattern)
            put("dndBypassImportant", dndBypassImportant)
            put("flashNotificationEnabled", flashNotificationEnabled)
            put("notificationAccentHex", notificationAccentHex)
            put("activeNotificationProfile", activeNotificationProfile)
            put("actionReplyEnabled", actionReplyEnabled)
            put("actionCopyOtpEnabled", actionCopyOtpEnabled)
            put("actionCopyMessageEnabled", actionCopyMessageEnabled)
            put("actionMarkReadEnabled", actionMarkReadEnabled)
            put("actionDeleteEnabled", actionDeleteEnabled)
            put("automationEnabled", automationEnabled)
            put("autoReplyEnabled", autoReplyEnabled)
            put("activeThemeId", activeThemeId)
            put("themeMode", themeMode)
            put("biometricLockEnabled", biometricLockEnabled)
            put("appPinHash", appPinHash)
            put("appPinSalt", appPinSalt)
            put("lockScreenHideContent", lockScreenHideContent)
            put("privateVaultProtected", privateVaultProtected)
            put("autoLockTimeoutSeconds", autoLockTimeoutSeconds)
            put("lowPerformanceMode", lowPerformanceMode)
            put("autoCacheCleanupEnabled", autoCacheCleanupEnabled)
        }.toString()
    }

    companion object {
        fun fromJson(raw: String?): SonicSettings {
            if (raw.isNullOrBlank()) return SonicSettings()
            return try {
                val obj = JSONObject(raw)
                val defaults = SonicSettings()
                SonicSettings(
                    confirmBeforeSend = obj.optBoolean("confirmBeforeSend", defaults.confirmBeforeSend),
                    hapticFeedbackEnabled = obj.optBoolean("hapticFeedbackEnabled", defaults.hapticFeedbackEnabled),
                    timestampFormat24h = obj.optBoolean("timestampFormat24h", defaults.timestampFormat24h),
                    defaultSimSlot = obj.optInt("defaultSimSlot", defaults.defaultSimSlot),
                    showContactAvatars = obj.optBoolean("showContactAvatars", defaults.showContactAvatars),
                    markReadOnOpen = obj.optBoolean("markReadOnOpen", defaults.markReadOnOpen),
                    groupSmsEnabled = obj.optBoolean("groupSmsEnabled", defaults.groupSmsEnabled),
                    swipeLeftAction = obj.optString("swipeLeftAction", defaults.swipeLeftAction),
                    swipeRightAction = obj.optString("swipeRightAction", defaults.swipeRightAction),
                    paginationPageSize = obj.optInt("paginationPageSize", defaults.paginationPageSize),
                    autoCategorizationEnabled = obj.optBoolean("autoCategorizationEnabled", defaults.autoCategorizationEnabled),
                    isolateUnknownSenders = obj.optBoolean("isolateUnknownSenders", defaults.isolateUnknownSenders),
                    showCategoryBar = obj.optBoolean("showCategoryBar", defaults.showCategoryBar),
                    otpDetectionEnabled = obj.optBoolean("otpDetectionEnabled", defaults.otpDetectionEnabled),
                    otpAutoCategorize = obj.optBoolean("otpAutoCategorize", defaults.otpAutoCategorize),
                    otpAutoCopy = obj.optBoolean("otpAutoCopy", defaults.otpAutoCopy),
                    otpShowNotificationCopyAction = obj.optBoolean("otpShowNotificationCopyAction", defaults.otpShowNotificationCopyAction),
                    otpHideInNotifications = obj.optBoolean("otpHideInNotifications", defaults.otpHideInNotifications),
                    otpMaskCodeInList = obj.optBoolean("otpMaskCodeInList", defaults.otpMaskCodeInList),
                    otpCustomExpiryMinutes = obj.optInt("otpCustomExpiryMinutes", defaults.otpCustomExpiryMinutes),
                    otpHighPriorityNotification = obj.optBoolean("otpHighPriorityNotification", defaults.otpHighPriorityNotification),
                    otpSoundUri = obj.optString("otpSoundUri", defaults.otpSoundUri),
                    otpVibrationPattern = obj.optString("otpVibrationPattern", defaults.otpVibrationPattern),
                    otpAutoDeleteExpired = obj.optBoolean("otpAutoDeleteExpired", defaults.otpAutoDeleteExpired),
                    otpAutoDeleteAfterHours = obj.optInt("otpAutoDeleteAfterHours", defaults.otpAutoDeleteAfterHours),
                    spamDetectionEnabled = obj.optBoolean("spamDetectionEnabled", defaults.spamDetectionEnabled),
                    blockRepeatedMessages = obj.optBoolean("blockRepeatedMessages", defaults.blockRepeatedMessages),
                    suspiciousUrlCheck = obj.optBoolean("suspiciousUrlCheck", defaults.suspiciousUrlCheck),
                    phishingKeywordCheck = obj.optBoolean("phishingKeywordCheck", defaults.phishingKeywordCheck),
                    flagUnknownSenders = obj.optBoolean("flagUnknownSenders", defaults.flagUnknownSenders),
                    spamNotificationBehavior = obj.optString("spamNotificationBehavior", defaults.spamNotificationBehavior),
                    onlineSenderIntelligenceEnabled = obj.optBoolean("onlineSenderIntelligenceEnabled", defaults.onlineSenderIntelligenceEnabled),
                    onlineLookupEndpoint = obj.optString("onlineLookupEndpoint", defaults.onlineLookupEndpoint),
                    notificationsEnabled = obj.optBoolean("notificationsEnabled", defaults.notificationsEnabled),
                    notificationImportance = obj.optString("notificationImportance", defaults.notificationImportance),
                    notificationGrouping = obj.optBoolean("notificationGrouping", defaults.notificationGrouping),
                    showSenderInNotification = obj.optBoolean("showSenderInNotification", defaults.showSenderInNotification),
                    showPreviewInNotification = obj.optBoolean("showPreviewInNotification", defaults.showPreviewInNotification),
                    soundEnabled = obj.optBoolean("soundEnabled", defaults.soundEnabled),
                    customSoundUri = obj.optString("customSoundUri", defaults.customSoundUri),
                    vibrationEnabled = obj.optBoolean("vibrationEnabled", defaults.vibrationEnabled),
                    vibrationPattern = obj.optString("vibrationPattern", defaults.vibrationPattern),
                    dndBypassImportant = obj.optBoolean("dndBypassImportant", defaults.dndBypassImportant),
                    flashNotificationEnabled = obj.optBoolean("flashNotificationEnabled", defaults.flashNotificationEnabled),
                    notificationAccentHex = obj.optString("notificationAccentHex", defaults.notificationAccentHex),
                    activeNotificationProfile = obj.optString("activeNotificationProfile", defaults.activeNotificationProfile),
                    actionReplyEnabled = obj.optBoolean("actionReplyEnabled", defaults.actionReplyEnabled),
                    actionCopyOtpEnabled = obj.optBoolean("actionCopyOtpEnabled", defaults.actionCopyOtpEnabled),
                    actionCopyMessageEnabled = obj.optBoolean("actionCopyMessageEnabled", defaults.actionCopyMessageEnabled),
                    actionMarkReadEnabled = obj.optBoolean("actionMarkReadEnabled", defaults.actionMarkReadEnabled),
                    actionDeleteEnabled = obj.optBoolean("actionDeleteEnabled", defaults.actionDeleteEnabled),
                    automationEnabled = obj.optBoolean("automationEnabled", defaults.automationEnabled),
                    autoReplyEnabled = obj.optBoolean("autoReplyEnabled", defaults.autoReplyEnabled),
                    activeThemeId = obj.optString("activeThemeId", defaults.activeThemeId),
                    themeMode = obj.optString("themeMode", defaults.themeMode),
                    biometricLockEnabled = obj.optBoolean("biometricLockEnabled", defaults.biometricLockEnabled),
                    appPinHash = obj.optString("appPinHash", defaults.appPinHash),
                    appPinSalt = obj.optString("appPinSalt", defaults.appPinSalt),
                    lockScreenHideContent = obj.optBoolean("lockScreenHideContent", defaults.lockScreenHideContent),
                    privateVaultProtected = obj.optBoolean("privateVaultProtected", defaults.privateVaultProtected),
                    autoLockTimeoutSeconds = obj.optInt("autoLockTimeoutSeconds", defaults.autoLockTimeoutSeconds),
                    lowPerformanceMode = obj.optBoolean("lowPerformanceMode", defaults.lowPerformanceMode),
                    autoCacheCleanupEnabled = obj.optBoolean("autoCacheCleanupEnabled", defaults.autoCacheCleanupEnabled)
                )
            } catch (_: Exception) {
                SonicSettings()
            }
        }
    }
}
