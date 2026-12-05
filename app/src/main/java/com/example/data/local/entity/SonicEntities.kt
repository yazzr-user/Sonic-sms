package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversations",
    indices = [
        Index(value = ["lastTimestamp"]),
        Index(value = ["categoryId"]),
        Index(value = ["isPinned"]),
        Index(value = ["isArchived"]),
        Index(value = ["isDeleted"]),
        Index(value = ["address"], unique = true)
    ]
)
data class ConversationEntity(
    @PrimaryKey val threadId: Long,
    val address: String,
    val displayName: String,
    val contactPhotoUri: String? = null,
    val snippet: String = "",
    val lastTimestamp: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isImportant: Boolean = false,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val isPrivateVault: Boolean = false,
    val isBlocked: Boolean = false,
    val isGroup: Boolean = false,
    val participantsJson: String = "[]",
    val categoryId: String = "personal",
    val draftText: String? = null,
    val customSoundUri: String? = null,
    val customNotificationsMuted: Boolean = false,
    val preferredSimSlot: Int = -1
)

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["threadId", "timestamp"]),
        Index(value = ["boxType"]),
        Index(value = ["categoryId"]),
        Index(value = ["isOtp"]),
        Index(value = ["isSpam"]),
        Index(value = ["isDeleted"]),
        Index(value = ["systemSmsId"])
    ]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val systemSmsId: Long? = null,
    val threadId: Long,
    val address: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
    val boxType: Int = BOX_INBOX,
    val isRead: Boolean = false,
    val isImportant: Boolean = false,
    val isDeleted: Boolean = false,
    val deliveryStatus: Int = DELIVERY_NONE,
    val simSlot: Int = -1,
    val categoryId: String = "personal",
    val isManualCategory: Boolean = false,
    val isOtp: Boolean = false,
    val otpCode: String? = null,
    val otpIssuer: String? = null,
    val otpExpiresAt: Long? = null,
    val isSpam: Boolean = false,
    val spamScore: Int = 0,
    val spamReasonsJson: String = "[]",
    val extractedAmount: Double? = null,
    val isDuplicate: Boolean = false
) {
    companion object {
        const val BOX_INBOX = 1
        const val BOX_SENT = 2
        const val BOX_DRAFT = 3
        const val BOX_OUTBOX = 4
        const val BOX_FAILED = 5

        const val DELIVERY_NONE = 0
        const val DELIVERY_SENDING = 1
        const val DELIVERY_SENT = 2
        const val DELIVERY_DELIVERED = 3
        const val DELIVERY_FAILED = 4
    }
}

@Entity(
    tableName = "categories",
    indices = [Index(value = ["sortOrder"])]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: String,
    val sortOrder: Int,
    val isEnabled: Boolean = true,
    val isHidden: Boolean = false,
    val isBuiltIn: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val soundUri: String? = null,
    val vibrationEnabled: Boolean = true,
    val vibrationPattern: String = "default"
)

@Entity(tableName = "spam_rules")
data class SpamRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleType: String, // BLOCKED_SENDER, ALLOWED_SENDER, BLOCKED_KEYWORD, CUSTOM_REGEX
    val pattern: String,
    val description: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "automation_rules",
    indices = [Index(value = ["priority"])]
)
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isEnabled: Boolean = true,
    val priority: Int = 10,
    val logicalOperator: String = "AND",
    val conditionsJson: String = "[]",
    val thenActionsJson: String = "[]",
    val elseActionsJson: String = "[]",
    val triggerCount: Int = 0,
    val lastTriggeredAt: Long? = null
)

@Entity(
    tableName = "automation_logs",
    indices = [Index(value = ["timestamp"])]
)
data class AutomationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    val ruleName: String,
    val sender: String,
    val messageSnippet: String,
    val branchExecuted: String,
    val actionsSummary: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notification_logs",
    indices = [Index(value = ["timestamp"])]
)
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threadId: Long,
    val messageId: Long,
    val sender: String,
    val previewText: String,
    val categoryId: String,
    val otpCode: String? = null,
    val wasSilenced: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "scheduled_sms",
    indices = [Index(value = ["scheduledAt"])]
)
data class ScheduledSmsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String,
    val body: String,
    val scheduledAt: Long,
    val simSlot: Int = -1,
    val status: String = "PENDING"
)

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val isQuickReply: Boolean = false
)

@Entity(tableName = "themes")
data class ThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val author: String,
    val category: String,
    val description: String,
    val isBuiltIn: Boolean = false,
    val isFavorite: Boolean = false,
    val isDownloaded: Boolean = true,
    val jsonPayload: String,
    val updatedAt: Long = System.currentTimeMillis()
)
