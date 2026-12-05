package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AutomationLogEntity
import com.example.data.local.entity.AutomationRuleEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.NotificationLogEntity
import com.example.data.local.entity.ScheduledSmsEntity
import com.example.data.local.entity.SpamRuleEntity
import com.example.data.local.entity.TemplateEntity
import com.example.data.local.entity.ThemeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query(
        """
        SELECT * FROM conversations
        WHERE isDeleted = 0 AND isArchived = 0 AND isPrivateVault = 0 AND isBlocked = 0
        AND (:categoryFilter = 'all' OR categoryId = :categoryFilter)
        ORDER BY isPinned DESC, lastTimestamp DESC
        LIMIT :limit
        """
    )
    fun observeInboxConversations(categoryFilter: String, limit: Int): Flow<List<ConversationEntity>>

    @Query(
        """
        SELECT * FROM conversations
        WHERE isDeleted = 0 AND isArchived = 1 AND isPrivateVault = 0
        ORDER BY lastTimestamp DESC
        """
    )
    fun observeArchivedConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isDeleted = 1 ORDER BY lastTimestamp DESC")
    fun observeDeletedConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isPrivateVault = 1 AND isDeleted = 0 ORDER BY lastTimestamp DESC")
    fun observePrivateVaultConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isBlocked = 1 AND isDeleted = 0 ORDER BY lastTimestamp DESC")
    fun observeBlockedConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE draftText IS NOT NULL AND draftText != '' AND isDeleted = 0 ORDER BY lastTimestamp DESC")
    fun observeDraftConversations(): Flow<List<ConversationEntity>>

    @Query(
        """
        SELECT * FROM conversations
        WHERE isDeleted = 0 AND isPrivateVault = 0
        AND (displayName LIKE '%' || :query || '%' OR address LIKE '%' || :query || '%' OR snippet LIKE '%' || :query || '%')
        ORDER BY isPinned DESC, lastTimestamp DESC
        LIMIT 80
        """
    )
    fun searchConversations(query: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE threadId = :threadId LIMIT 1")
    suspend fun getByThreadId(threadId: Long): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE threadId = :threadId LIMIT 1")
    fun observeByThreadId(threadId: Long): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE address = :address LIMIT 1")
    suspend fun getByAddress(address: String): ConversationEntity?

    @Query("SELECT * FROM conversations")
    suspend fun getAllSnapshot(): List<ConversationEntity>

    @Query("SELECT COALESCE(SUM(unreadCount), 0) FROM conversations WHERE isDeleted = 0 AND isArchived = 0 AND isPrivateVault = 0 AND isBlocked = 0")
    fun observeTotalUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(conversation: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(conversations: List<ConversationEntity>)

    @Query("UPDATE conversations SET isPinned = :pinned WHERE threadId = :threadId")
    suspend fun setPinned(threadId: Long, pinned: Boolean)

    @Query("UPDATE conversations SET isImportant = :important WHERE threadId = :threadId")
    suspend fun setImportant(threadId: Long, important: Boolean)

    @Query("UPDATE conversations SET isArchived = :archived WHERE threadId = :threadId")
    suspend fun setArchived(threadId: Long, archived: Boolean)

    @Query("UPDATE conversations SET isDeleted = :deleted WHERE threadId = :threadId")
    suspend fun setDeleted(threadId: Long, deleted: Boolean)

    @Query("UPDATE conversations SET isPrivateVault = :inVault WHERE threadId = :threadId")
    suspend fun setPrivateVault(threadId: Long, inVault: Boolean)

    @Query("UPDATE conversations SET isBlocked = :blocked WHERE threadId = :threadId")
    suspend fun setBlocked(threadId: Long, blocked: Boolean)

    @Query("UPDATE conversations SET unreadCount = :unreadCount WHERE threadId = :threadId")
    suspend fun setUnreadCount(threadId: Long, unreadCount: Int)

    @Query("UPDATE conversations SET categoryId = :categoryId WHERE threadId = :threadId")
    suspend fun setCategory(threadId: Long, categoryId: String)

    @Query("UPDATE conversations SET draftText = :draft WHERE threadId = :threadId")
    suspend fun setDraft(threadId: Long, draft: String?)

    @Query("UPDATE conversations SET customSoundUri = :soundUri, customNotificationsMuted = :muted WHERE threadId = :threadId")
    suspend fun updateNotificationOverrides(threadId: Long, soundUri: String?, muted: Boolean)

    @Query("DELETE FROM conversations WHERE threadId = :threadId")
    suspend fun hardDelete(threadId: Long)

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()
}

@Dao
interface MessageDao {
    @Query(
        """
        SELECT * FROM messages
        WHERE threadId = :threadId AND isDeleted = 0
        ORDER BY timestamp DESC
        LIMIT :limit
        """
    )
    fun observeMessagesForThread(threadId: Long, limit: Int): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE boxType = 2 AND isDeleted = 0 ORDER BY timestamp DESC LIMIT :limit")
    fun observeSentMessages(limit: Int): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isDeleted = 1 ORDER BY timestamp DESC LIMIT :limit")
    fun observeDeletedMessages(limit: Int): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isOtp = 1 AND isDeleted = 0 ORDER BY timestamp DESC LIMIT :limit")
    fun observeOtpMessages(limit: Int): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT * FROM messages
        WHERE isOtp = 1 AND isDeleted = 0
        AND (body LIKE '%' || :query || '%' OR address LIKE '%' || :query || '%' OR otpCode LIKE '%' || :query || '%' OR otpIssuer LIKE '%' || :query || '%')
        ORDER BY timestamp DESC
        """
    )
    fun searchOtpMessages(query: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isSpam = 1 AND isDeleted = 0 ORDER BY timestamp DESC LIMIT :limit")
    fun observeSpamMessages(limit: Int): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT * FROM messages
        WHERE isDeleted = 0
        AND (body LIKE '%' || :query || '%' OR address LIKE '%' || :query || '%')
        AND (:categoryId = 'all' OR categoryId = :categoryId)
        ORDER BY timestamp DESC
        LIMIT 100
        """
    )
    fun searchMessages(query: String, categoryId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE systemSmsId = :systemId LIMIT 1")
    suspend fun getBySystemId(systemId: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE threadId = :threadId AND isDeleted = 0 ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestForThread(threadId: Long): MessageEntity?

    @Query("SELECT COUNT(*) FROM messages WHERE address = :address AND body = :body AND timestamp > :sinceTimestamp")
    suspend fun countRecentMatchingMessages(address: String, body: String, sinceTimestamp: Long): Int

    @Query("SELECT COUNT(*) FROM messages WHERE isDeleted = 0")
    fun observeTotalMessageCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE isSpam = 1 AND isDeleted = 0")
    fun observeSpamCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE isOtp = 1 AND isDeleted = 0")
    fun observeOtpCount(): Flow<Int>

    @Query("SELECT categoryId, COUNT(*) as count FROM messages WHERE isDeleted = 0 GROUP BY categoryId")
    fun observeCategoryCounts(): Flow<List<CategoryCountProjection>>

    @Query("SELECT * FROM messages WHERE isDeleted = 0 ORDER BY timestamp DESC")
    suspend fun getAllMessagesSnapshot(): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<MessageEntity>)

    @Update
    suspend fun update(message: MessageEntity)

    @Query("UPDATE messages SET isRead = 1 WHERE threadId = :threadId")
    suspend fun markThreadRead(threadId: Long)

    @Query("UPDATE messages SET isRead = 0 WHERE threadId = :threadId")
    suspend fun markThreadUnread(threadId: Long)

    @Query("UPDATE messages SET deliveryStatus = :status WHERE id = :id")
    suspend fun updateDeliveryStatus(id: Long, status: Int)

    @Query("UPDATE messages SET categoryId = :categoryId, isManualCategory = 1 WHERE id = :messageId")
    suspend fun setManualCategory(messageId: Long, categoryId: String)

    @Query("UPDATE messages SET isImportant = :important WHERE id = :messageId")
    suspend fun setImportant(messageId: Long, important: Boolean)

    @Query("UPDATE messages SET isDeleted = 1 WHERE id IN (:ids)")
    suspend fun softDeleteByIds(ids: List<Long>)

    @Query("UPDATE messages SET isDeleted = 1 WHERE threadId = :threadId")
    suspend fun softDeleteByThread(threadId: Long)

    @Query("DELETE FROM messages WHERE id IN (:ids)")
    suspend fun hardDeleteByIds(ids: List<Long>)

    @Query("DELETE FROM messages WHERE isOtp = 1 AND timestamp < :cutoffTimestamp")
    suspend fun deleteExpiredOtpsBefore(cutoffTimestamp: Long): Int

    @Query("DELETE FROM messages WHERE isDeleted = 1 AND timestamp < :cutoffTimestamp")
    suspend fun purgeOldDeletedBefore(cutoffTimestamp: Long): Int

    @Query("DELETE FROM messages")
    suspend fun deleteAll()
}

data class CategoryCountProjection(
    val categoryId: String,
    val count: Int
)

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    suspend fun getAllSnapshot(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomCategory(id: String)
}

@Dao
interface SpamRuleDao {
    @Query("SELECT * FROM spam_rules ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SpamRuleEntity>>

    @Query("SELECT * FROM spam_rules WHERE isEnabled = 1")
    suspend fun getEnabledSnapshot(): List<SpamRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: SpamRuleEntity): Long

    @Update
    suspend fun update(rule: SpamRuleEntity)

    @Query("DELETE FROM spam_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM spam_rules")
    suspend fun deleteAll()
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automation_rules ORDER BY priority ASC, id ASC")
    fun observeRules(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules WHERE isEnabled = 1 ORDER BY priority ASC, id ASC")
    suspend fun getEnabledRulesSnapshot(): List<AutomationRuleEntity>

    @Query("SELECT * FROM automation_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeLogs(): Flow<List<AutomationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AutomationRuleEntity): Long

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteRule(id: Long)

    @Query("UPDATE automation_rules SET triggerCount = triggerCount + 1, lastTriggeredAt = :timestamp WHERE id = :id")
    suspend fun recordTrigger(id: Long, timestamp: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AutomationLogEntity)

    @Query("DELETE FROM automation_logs")
    suspend fun clearLogs()
}

@Dao
interface NotificationLogDao {
    @Query("SELECT * FROM notification_logs ORDER BY timestamp DESC LIMIT 150")
    fun observeLogs(): Flow<List<NotificationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: NotificationLogEntity)

    @Query("DELETE FROM notification_logs WHERE timestamp < :cutoff")
    suspend fun pruneBefore(cutoff: Long): Int

    @Query("DELETE FROM notification_logs")
    suspend fun clearAll()
}

@Dao
interface ScheduledSmsDao {
    @Query("SELECT * FROM scheduled_sms ORDER BY scheduledAt ASC")
    fun observeAll(): Flow<List<ScheduledSmsEntity>>

    @Query("SELECT * FROM scheduled_sms WHERE status = 'PENDING' AND scheduledAt <= :now")
    suspend fun getDueMessages(now: Long): List<ScheduledSmsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ScheduledSmsEntity): Long

    @Query("UPDATE scheduled_sms SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM scheduled_sms WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates ORDER BY id ASC")
    fun observeAll(): Flow<List<TemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: TemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<TemplateEntity>)

    @Query("DELETE FROM templates WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ThemeDao {
    @Query("SELECT * FROM themes ORDER BY isBuiltIn DESC, updatedAt DESC")
    fun observeAll(): Flow<List<ThemeEntity>>

    @Query("SELECT * FROM themes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ThemeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(theme: ThemeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(themes: List<ThemeEntity>)

    @Query("UPDATE themes SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("DELETE FROM themes WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomOrImported(id: String)
}
