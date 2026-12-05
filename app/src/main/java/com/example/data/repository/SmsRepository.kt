package com.example.data.repository

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.Telephony
import com.example.data.local.SonicDatabase
import com.example.data.local.entity.AutomationLogEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.NotificationLogEntity
import com.example.data.local.entity.ScheduledSmsEntity
import com.example.data.local.entity.SpamRuleEntity
import com.example.data.local.entity.TemplateEntity
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SonicSettings
import com.example.domain.automation.AutomationContext
import com.example.domain.automation.AutomationEngine
import com.example.domain.category.DefaultCategories
import com.example.domain.category.SmartCategorizer
import com.example.domain.otp.OtpExtractor
import com.example.domain.spam.OptionalSenderIntelligenceClient
import com.example.domain.spam.SpamDetector
import com.example.notification.FastNotificationPrefs
import com.example.notification.SonicNotificationManager
import com.example.sms.DefaultSmsHelper
import com.example.sms.SmsTransport
import com.example.sms.contacts.ContactLookup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

class SmsRepository(
    private val context: Context,
    private val db: SonicDatabase,
    private val settingsRepo: SettingsRepository
) {
    private val conversationDao = db.conversationDao()
    private val messageDao = db.messageDao()
    private val categoryDao = db.categoryDao()
    private val spamRuleDao = db.spamRuleDao()
    private val automationDao = db.automationDao()
    private val notificationLogDao = db.notificationLogDao()
    private val scheduledSmsDao = db.scheduledSmsDao()
    private val templateDao = db.templateDao()

    fun observeInbox(categoryFilter: String, limit: Int): Flow<List<ConversationEntity>> =
        conversationDao.observeInboxConversations(categoryFilter, limit)

    fun observeArchived(): Flow<List<ConversationEntity>> =
        conversationDao.observeArchivedConversations()

    fun observeDeletedConversations(): Flow<List<ConversationEntity>> =
        conversationDao.observeDeletedConversations()

    fun observeDeletedMessages(limit: Int = 100): Flow<List<MessageEntity>> =
        messageDao.observeDeletedMessages(limit)

    fun observePrivateVault(): Flow<List<ConversationEntity>> =
        conversationDao.observePrivateVaultConversations()

    fun observeBlockedConversations(): Flow<List<ConversationEntity>> =
        conversationDao.observeBlockedConversations()

    fun observeDrafts(): Flow<List<ConversationEntity>> =
        conversationDao.observeDraftConversations()

    fun observeSentMessages(limit: Int = 100): Flow<List<MessageEntity>> =
        messageDao.observeSentMessages(limit)

    fun observeConversation(threadId: Long): Flow<ConversationEntity?> =
        conversationDao.observeByThreadId(threadId)

    fun observeMessages(threadId: Long, limit: Int = 150): Flow<List<MessageEntity>> =
        messageDao.observeMessagesForThread(threadId, limit)

    fun observeOtpMessages(query: String, limit: Int = 150): Flow<List<MessageEntity>> =
        if (query.isBlank()) messageDao.observeOtpMessages(limit) else messageDao.searchOtpMessages(query)

    fun observeSpamMessages(limit: Int = 150): Flow<List<MessageEntity>> =
        messageDao.observeSpamMessages(limit)

    fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        conversationDao.searchConversations(query)

    fun searchMessages(query: String, categoryId: String): Flow<List<MessageEntity>> =
        messageDao.searchMessages(query, categoryId)

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()
    fun observeSpamRules(): Flow<List<SpamRuleEntity>> = spamRuleDao.observeAll()
    fun observeAutomationRules() = automationDao.observeRules()
    fun observeAutomationLogs() = automationDao.observeLogs()
    fun observeNotificationLogs() = notificationLogDao.observeLogs()
    fun observeScheduledSms() = scheduledSmsDao.observeAll()
    fun observeTemplates() = templateDao.observeAll()
    fun observeTotalUnreadCount(): Flow<Int> = conversationDao.observeTotalUnreadCount()
    fun observeTotalMessageCount(): Flow<Int> = messageDao.observeTotalMessageCount()
    fun observeSpamCount(): Flow<Int> = messageDao.observeSpamCount()
    fun observeOtpCount(): Flow<Int> = messageDao.observeOtpCount()
    fun observeCategoryCounts() = messageDao.observeCategoryCounts()

    /**
     * Core incoming SMS pipeline: Contact -> OTP -> Spam -> Categorizer -> Automation -> Room -> Notification
     */
    suspend fun processIncomingSms(
        sender: String,
        body: String,
        timestamp: Long = System.currentTimeMillis(),
        simSlot: Int = -1,
        systemSmsId: Long? = null,
        suppressNotification: Boolean = false,
        prePostedFastNotification: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val settings = settingsRepo.getSettingsSnapshot()
        val normalizedAddress = normalizeAddress(sender)
        val contact = ContactLookup.lookupByAddress(context, normalizedAddress)

        // 1. OTP Extraction
        val otpResult = if (settings.otpDetectionEnabled) {
            OtpExtractor.extract(
                sender = normalizedAddress,
                body = body,
                receivedTimestamp = timestamp,
                defaultExpiryMinutes = settings.otpCustomExpiryMinutes
            )
        } else {
            com.example.domain.otp.OtpExtractionResult(false, null, null, null, 0f)
        }

        // 2. Duplicate / Repeated check
        val recentCount = messageDao.countRecentMatchingMessages(
            address = normalizedAddress,
            body = body,
            sinceTimestamp = timestamp - 24 * 60 * 60 * 1000L
        )
        val isDuplicate = recentCount > 0

        // 3. Spam & Fraud Detection (Offline-first + optional opt-in sender hash lookup)
        val spamRules = spamRuleDao.getEnabledSnapshot()
        var spamResult = if (settings.spamDetectionEnabled) {
            SpamDetector.analyze(
                sender = normalizedAddress,
                body = body,
                isKnownContact = contact.isKnownContact,
                recentDuplicateCount = recentCount,
                customRules = spamRules,
                checkUrls = settings.suspiciousUrlCheck,
                checkPhishingKeywords = settings.phishingKeywordCheck,
                checkRepeated = settings.blockRepeatedMessages,
                flagUnknownSenders = settings.flagUnknownSenders
            )
        } else {
            com.example.domain.spam.SpamAnalysisResult(false, false, 0, emptyList())
        }

        if (settings.spamDetectionEnabled &&
            settings.onlineSenderIntelligenceEnabled &&
            settings.onlineLookupEndpoint.isNotBlank() &&
            !contact.isKnownContact
        ) {
            val rep = OptionalSenderIntelligenceClient.lookupSenderHash(
                sender = normalizedAddress,
                endpointUrl = settings.onlineLookupEndpoint
            )
            if (rep != null && rep.flaggedAsSpam) {
                val updatedReasons = spamResult.reasons + "Community intelligence flagged sender (${rep.label ?: "spam"})"
                val newScore = (spamResult.score + 45).coerceAtMost(100)
                spamResult = spamResult.copy(
                    isSpam = newScore >= 60,
                    isSuspicious = newScore in 28..59,
                    score = newScore,
                    reasons = updatedReasons.distinct()
                )
            }
        }

        // 4. Smart Categorization
        val catResult = SmartCategorizer.categorize(
            sender = normalizedAddress,
            body = body,
            isKnownContact = contact.isKnownContact,
            otpResult = otpResult,
            spamResult = spamResult,
            autoCategorizeEnabled = settings.autoCategorizationEnabled,
            otpAutoCategorize = settings.otpAutoCategorize,
            isolateUnknownSenders = settings.isolateUnknownSenders
        )

        var finalCategoryId = catResult.categoryId
        var isImportant = false
        var silenceNotification = false
        var overrideSoundUri: String? = null
        var shouldBlockSender = false

        // 5. Automation Engine Evaluation
        if (settings.automationEnabled && !suppressNotification) {
            val rules = automationDao.getEnabledRulesSnapshot()
            val autoOutcome = AutomationEngine.evaluateRules(
                rules = rules,
                context = AutomationContext(
                    sender = normalizedAddress,
                    displayName = contact.displayName,
                    body = body,
                    categoryId = finalCategoryId,
                    isOtp = otpResult.isOtp,
                    otpCode = otpResult.code,
                    isSpam = spamResult.isSpam,
                    extractedAmount = catResult.extractedAmount,
                    timestampMillis = timestamp
                ),
                allowAutoReply = settings.autoReplyEnabled
            )
            autoOutcome.overrideCategoryId?.let { finalCategoryId = it }
            if (autoOutcome.markImportant) isImportant = true
            if (autoOutcome.silenceNotification) silenceNotification = true
            if (autoOutcome.customSoundUri != null) overrideSoundUri = autoOutcome.customSoundUri
            if (autoOutcome.blockSender) shouldBlockSender = true

            // Auto-copy OTP via automation or global setting
            val codeToCopy = autoOutcome.copyOtpCode ?: if (settings.otpAutoCopy && otpResult.isOtp) otpResult.code else null
            if (!codeToCopy.isNullOrBlank()) {
                copyToClipboard("OTP Code", codeToCopy)
            }

            // Record automation execution traces
            autoOutcome.logs.forEach { trace ->
                automationDao.recordTrigger(trace.ruleId, timestamp)
                automationDao.insertLog(
                    AutomationLogEntity(
                        ruleId = trace.ruleId,
                        ruleName = trace.ruleName,
                        sender = contact.displayName,
                        messageSnippet = body.take(80),
                        branchExecuted = if (trace.matchedIfBranch) "THEN" else "ELSE",
                        actionsSummary = trace.executedActions.joinToString { it.type.label },
                        timestamp = timestamp
                    )
                )
            }

            // Execute Auto-Reply ONLY if explicitly enabled and permitted
            if (!autoOutcome.autoReplyText.isNullOrBlank() &&
                settings.autoReplyEnabled &&
                DefaultSmsHelper.hasSendPermission(context)
            ) {
                sendSms(normalizedAddress, autoOutcome.autoReplyText, simSlot)
            }
        } else if (settings.otpAutoCopy && otpResult.isOtp && !otpResult.code.isNullOrBlank() && !suppressNotification) {
            copyToClipboard("OTP Code", otpResult.code)
        }

        // 6. Upsert Conversation & Insert Message
        val existingConv = conversationDao.getByAddress(normalizedAddress)
        val threadId = existingConv?.threadId ?: stableThreadIdForAddress(normalizedAddress)
        val isBlocked = existingConv?.isBlocked == true || shouldBlockSender || (spamResult.isSpam && spamResult.score >= 85)
        if (shouldBlockSender && existingConv?.isBlocked != true) {
            spamRuleDao.insert(
                SpamRuleEntity(
                    ruleType = "BLOCKED_SENDER",
                    pattern = normalizedAddress,
                    description = "Blocked by automation rule"
                )
            )
            FastNotificationPrefs.setBlockedSender(context, normalizedAddress, true)
        }

        val updatedConv = ConversationEntity(
            threadId = threadId,
            address = normalizedAddress,
            displayName = contact.displayName,
            contactPhotoUri = contact.photoUri ?: existingConv?.contactPhotoUri,
            snippet = body,
            lastTimestamp = maxOf(timestamp, existingConv?.lastTimestamp ?: 0L),
            unreadCount = (existingConv?.unreadCount ?: 0) + 1,
            isPinned = existingConv?.isPinned ?: false,
            isImportant = existingConv?.isImportant == true || isImportant,
            isArchived = existingConv?.isArchived ?: false,
            isDeleted = false,
            isPrivateVault = existingConv?.isPrivateVault ?: false,
            isBlocked = isBlocked,
            isGroup = existingConv?.isGroup ?: false,
            participantsJson = existingConv?.participantsJson ?: "[]",
            categoryId = finalCategoryId,
            draftText = existingConv?.draftText,
            customSoundUri = existingConv?.customSoundUri,
            customNotificationsMuted = existingConv?.customNotificationsMuted ?: false,
            preferredSimSlot = if (simSlot >= 0) simSlot else existingConv?.preferredSimSlot ?: -1
        )
        conversationDao.upsert(updatedConv)

        val reasonsArray = JSONArray().apply { spamResult.reasons.forEach { put(it) } }.toString()
        val messageId = messageDao.insert(
            MessageEntity(
                systemSmsId = systemSmsId,
                threadId = threadId,
                address = normalizedAddress,
                body = body,
                timestamp = timestamp,
                boxType = MessageEntity.BOX_INBOX,
                isRead = false,
                isImportant = isImportant,
                deliveryStatus = MessageEntity.DELIVERY_NONE,
                simSlot = simSlot,
                categoryId = finalCategoryId,
                isOtp = otpResult.isOtp,
                otpCode = otpResult.code,
                otpIssuer = otpResult.issuer,
                otpExpiresAt = otpResult.expiresAtMillis,
                isSpam = spamResult.isSpam,
                spamScore = spamResult.score,
                spamReasonsJson = reasonsArray,
                extractedAmount = catResult.extractedAmount,
                isDuplicate = isDuplicate
            )
        )

        // 7. Dispatch Notification & Log Notification History
        if (!suppressNotification) {
            val categoryEntity = categoryDao.getById(finalCategoryId)
            val effectiveSilenced = silenceNotification ||
                updatedConv.customNotificationsMuted ||
                isBlocked ||
                (categoryEntity?.notificationsEnabled == false) ||
                (spamResult.isSpam && settings.spamNotificationBehavior == "hide")

            notificationLogDao.insert(
                NotificationLogEntity(
                    threadId = threadId,
                    messageId = messageId,
                    sender = contact.displayName,
                    previewText = if (otpResult.isOtp && settings.otpHideInNotifications) "Verification code received" else body.take(120),
                    categoryId = finalCategoryId,
                    otpCode = otpResult.code,
                    wasSilenced = effectiveSilenced,
                    timestamp = timestamp
                )
            )

            if (!effectiveSilenced && settings.notificationsEnabled) {
                SonicNotificationManager.notifyIncomingMessage(
                    context = context,
                    settings = settings,
                    category = categoryEntity,
                    conversation = updatedConv,
                    messageId = messageId,
                    body = body,
                    otpCode = otpResult.code,
                    isSpam = spamResult.isSpam,
                    overrideSoundUri = overrideSoundUri ?: updatedConv.customSoundUri,
                    updateSilentlyInPlace = prePostedFastNotification
                )
            } else if (prePostedFastNotification) {
                SonicNotificationManager.cancelNotification(context, threadId.toInt())
            }
        } else if (prePostedFastNotification) {
            SonicNotificationManager.cancelNotification(context, threadId.toInt())
        }

        messageId
    }

    suspend fun sendSms(
        address: String,
        body: String,
        simSlot: Int = -1,
        existingThreadId: Long? = null
    ): Result<Long> = withContext(Dispatchers.IO) {
        val cleanAddress = normalizeAddress(address)
        val cleanBody = body.trim()
        if (cleanAddress.isBlank()) return@withContext Result.failure(IllegalArgumentException("Recipient required"))
        if (cleanBody.isBlank()) return@withContext Result.failure(IllegalArgumentException("Message cannot be empty"))

        val now = System.currentTimeMillis()
        val contact = ContactLookup.lookupByAddress(context, cleanAddress)
        val existingConv = existingThreadId?.let { conversationDao.getByThreadId(it) } ?: conversationDao.getByAddress(cleanAddress)
        val threadId = existingConv?.threadId ?: stableThreadIdForAddress(cleanAddress)

        val messageId = messageDao.insert(
            MessageEntity(
                threadId = threadId,
                address = cleanAddress,
                body = cleanBody,
                timestamp = now,
                boxType = MessageEntity.BOX_SENT,
                isRead = true,
                deliveryStatus = if (DefaultSmsHelper.hasSendPermission(context)) {
                    MessageEntity.DELIVERY_SENDING
                } else {
                    MessageEntity.DELIVERY_FAILED
                },
                simSlot = simSlot,
                categoryId = existingConv?.categoryId ?: DefaultCategories.PERSONAL
            )
        )

        conversationDao.upsert(
            ConversationEntity(
                threadId = threadId,
                address = cleanAddress,
                displayName = existingConv?.displayName ?: contact.displayName,
                contactPhotoUri = existingConv?.contactPhotoUri ?: contact.photoUri,
                snippet = cleanBody,
                lastTimestamp = now,
                unreadCount = 0,
                isPinned = existingConv?.isPinned ?: false,
                isImportant = existingConv?.isImportant ?: false,
                isArchived = false,
                isDeleted = false,
                isPrivateVault = existingConv?.isPrivateVault ?: false,
                isBlocked = existingConv?.isBlocked ?: false,
                isGroup = existingConv?.isGroup ?: false,
                participantsJson = existingConv?.participantsJson ?: "[]",
                categoryId = existingConv?.categoryId ?: DefaultCategories.PERSONAL,
                draftText = null,
                customSoundUri = existingConv?.customSoundUri,
                customNotificationsMuted = existingConv?.customNotificationsMuted ?: false,
                preferredSimSlot = if (simSlot >= 0) simSlot else existingConv?.preferredSimSlot ?: -1
            )
        )

        val sent = SmsTransport.sendSms(context, messageId, cleanAddress, cleanBody, simSlot)
        if (!sent) {
            messageDao.updateDeliveryStatus(messageId, MessageEntity.DELIVERY_FAILED)
        }
        Result.success(threadId)
    }

    suspend fun sendGroupSms(
        addresses: List<String>,
        body: String,
        simSlot: Int = -1
    ): Result<Long> = withContext(Dispatchers.IO) {
        val cleanList = addresses.map { normalizeAddress(it) }.filter { it.isNotBlank() }.distinct()
        if (cleanList.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Recipients required"))
        if (cleanList.size == 1) return@withContext sendSms(cleanList.first(), body, simSlot)

        val groupKey = cleanList.sorted().joinToString(",")
        val threadId = stableThreadIdForAddress(groupKey)
        val now = System.currentTimeMillis()
        val displayTitle = cleanList.joinToString(", ") { ContactLookup.lookupByAddress(context, it).displayName }

        conversationDao.upsert(
            ConversationEntity(
                threadId = threadId,
                address = groupKey,
                displayName = displayTitle,
                snippet = body.trim(),
                lastTimestamp = now,
                unreadCount = 0,
                isGroup = true,
                participantsJson = JSONArray(cleanList).toString(),
                categoryId = DefaultCategories.PERSONAL
            )
        )

        val msgId = messageDao.insert(
            MessageEntity(
                threadId = threadId,
                address = groupKey,
                body = body.trim(),
                timestamp = now,
                boxType = MessageEntity.BOX_SENT,
                isRead = true,
                deliveryStatus = MessageEntity.DELIVERY_SENDING,
                simSlot = simSlot,
                categoryId = DefaultCategories.PERSONAL
            )
        )

        var anySent = false
        cleanList.forEach { recipient ->
            if (SmsTransport.sendSms(context, msgId, recipient, body.trim(), simSlot)) {
                anySent = true
            }
        }
        if (!anySent) {
            messageDao.updateDeliveryStatus(msgId, MessageEntity.DELIVERY_FAILED)
        }
        Result.success(threadId)
    }

    suspend fun syncFromSystemTelephony(maxMessages: Int = 250): Int = withContext(Dispatchers.IO) {
        if (!DefaultSmsHelper.hasReadSmsPermission(context)) return@withContext 0
        var imported = 0
        try {
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.THREAD_ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.READ,
                Telephony.Sms.TYPE
            )
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                while (cursor.moveToNext() && imported < maxMessages) {
                    val sysId = cursor.getLong(0)
                    if (messageDao.getBySystemId(sysId) != null) continue
                    val address = cursor.getString(2).orEmpty().ifBlank { "Unknown" }
                    val body = cursor.getString(3).orEmpty()
                    val date = cursor.getLong(4)
                    val isRead = cursor.getInt(5) == 1
                    val type = cursor.getInt(6)

                    if (type == Telephony.Sms.MESSAGE_TYPE_INBOX) {
                        val id = processIncomingSms(
                            sender = address,
                            body = body,
                            timestamp = date,
                            systemSmsId = sysId,
                            suppressNotification = true
                        )
                        if (isRead) {
                            messageDao.getById(id)?.let { msg ->
                                messageDao.markThreadRead(msg.threadId)
                                conversationDao.setUnreadCount(msg.threadId, 0)
                            }
                        }
                    } else {
                        val normalized = normalizeAddress(address)
                        val threadId = stableThreadIdForAddress(normalized)
                        val contact = ContactLookup.lookupByAddress(context, normalized)
                        val existing = conversationDao.getByThreadId(threadId)
                        if (existing == null || date > existing.lastTimestamp) {
                            conversationDao.upsert(
                                ConversationEntity(
                                    threadId = threadId,
                                    address = normalized,
                                    displayName = contact.displayName,
                                    contactPhotoUri = contact.photoUri,
                                    snippet = body,
                                    lastTimestamp = date,
                                    unreadCount = existing?.unreadCount ?: 0,
                                    categoryId = existing?.categoryId ?: DefaultCategories.PERSONAL
                                )
                            )
                        }
                        messageDao.insert(
                            MessageEntity(
                                systemSmsId = sysId,
                                threadId = threadId,
                                address = normalized,
                                body = body,
                                timestamp = date,
                                boxType = if (type == Telephony.Sms.MESSAGE_TYPE_DRAFT) MessageEntity.BOX_DRAFT else MessageEntity.BOX_SENT,
                                isRead = true,
                                deliveryStatus = MessageEntity.DELIVERY_SENT,
                                categoryId = existing?.categoryId ?: DefaultCategories.PERSONAL
                            )
                        )
                    }
                    imported++
                }
            }
        } catch (_: Exception) {
        }
        imported
    }

    suspend fun saveDraft(threadId: Long?, address: String, draftText: String) = withContext(Dispatchers.IO) {
        val cleanAddress = normalizeAddress(address)
        val tid = threadId ?: stableThreadIdForAddress(cleanAddress)
        val existing = conversationDao.getByThreadId(tid)
        if (existing != null) {
            conversationDao.setDraft(tid, draftText.ifBlank { null })
        } else if (cleanAddress.isNotBlank() && draftText.isNotBlank()) {
            val contact = ContactLookup.lookupByAddress(context, cleanAddress)
            conversationDao.upsert(
                ConversationEntity(
                    threadId = tid,
                    address = cleanAddress,
                    displayName = contact.displayName,
                    snippet = "Draft: ${draftText.take(60)}",
                    lastTimestamp = System.currentTimeMillis(),
                    draftText = draftText
                )
            )
        }
    }

    suspend fun markThreadRead(threadId: Long) = withContext(Dispatchers.IO) {
        messageDao.markThreadRead(threadId)
        conversationDao.setUnreadCount(threadId, 0)
    }

    suspend fun markThreadUnread(threadId: Long) = withContext(Dispatchers.IO) {
        messageDao.markThreadUnread(threadId)
        conversationDao.setUnreadCount(threadId, 1)
    }

    suspend fun setPinned(threadId: Long, pinned: Boolean) = conversationDao.setPinned(threadId, pinned)
    suspend fun setImportant(threadId: Long, important: Boolean) = conversationDao.setImportant(threadId, important)
    suspend fun setArchived(threadId: Long, archived: Boolean) = conversationDao.setArchived(threadId, archived)
    suspend fun setPrivateVault(threadId: Long, inVault: Boolean) = conversationDao.setPrivateVault(threadId, inVault)
    suspend fun updateConversationNotificationSettings(threadId: Long, soundUri: String?, muted: Boolean) =
        conversationDao.updateNotificationOverrides(threadId, soundUri, muted)

    suspend fun softDeleteConversation(threadId: Long) = withContext(Dispatchers.IO) {
        conversationDao.setDeleted(threadId, true)
        messageDao.softDeleteByThread(threadId)
    }

    suspend fun restoreConversation(threadId: Long) = withContext(Dispatchers.IO) {
        conversationDao.setDeleted(threadId, false)
    }

    suspend fun hardDeleteConversation(threadId: Long) = withContext(Dispatchers.IO) {
        messageDao.softDeleteByThread(threadId)
        conversationDao.hardDelete(threadId)
    }

    suspend fun bulkDeleteMessages(messageIds: List<Long>) = withContext(Dispatchers.IO) {
        if (messageIds.isNotEmpty()) {
            messageDao.softDeleteByIds(messageIds)
        }
    }

    suspend fun blockSender(threadId: Long, address: String, block: Boolean) = withContext(Dispatchers.IO) {
        val normalized = normalizeAddress(address)
        conversationDao.setBlocked(threadId, block)
        FastNotificationPrefs.setBlockedSender(context, normalized, block)
        if (block) {
            spamRuleDao.insert(
                SpamRuleEntity(
                    ruleType = "BLOCKED_SENDER",
                    pattern = normalized,
                    description = "Blocked from conversation"
                )
            )
        } else {
            val rules = spamRuleDao.getEnabledSnapshot()
            rules.filter { it.ruleType == "BLOCKED_SENDER" && it.pattern.equals(normalized, ignoreCase = true) }
                .forEach { spamRuleDao.deleteById(it.id) }
        }
    }

    suspend fun setConversationCategory(threadId: Long, categoryId: String) =
        conversationDao.setCategory(threadId, categoryId)

    suspend fun setMessageCategory(messageId: Long, categoryId: String) = withContext(Dispatchers.IO) {
        messageDao.setManualCategory(messageId, categoryId)
        messageDao.getById(messageId)?.let { msg ->
            conversationDao.setCategory(msg.threadId, categoryId)
        }
    }

    suspend fun setMessageImportant(messageId: Long, important: Boolean) =
        messageDao.setImportant(messageId, important)

    suspend fun scheduleSms(address: String, body: String, scheduledAt: Long, simSlot: Int = -1): Long =
        scheduledSmsDao.insert(
            ScheduledSmsEntity(
                address = normalizeAddress(address),
                body = body.trim(),
                scheduledAt = scheduledAt,
                simSlot = simSlot
            )
        )

    suspend fun cancelScheduledSms(id: Long) = scheduledSmsDao.updateStatus(id, "CANCELLED")

    suspend fun processDueScheduledSms() = withContext(Dispatchers.IO) {
        val due = scheduledSmsDao.getDueMessages(System.currentTimeMillis())
        due.forEach { item ->
            val res = sendSms(item.address, item.body, item.simSlot)
            scheduledSmsDao.updateStatus(item.id, if (res.isSuccess) "SENT" else "FAILED")
        }
    }

    suspend fun saveCategory(category: CategoryEntity) = categoryDao.upsert(category)
    suspend fun reorderCategories(ordered: List<CategoryEntity>) = categoryDao.upsertAll(
        ordered.mapIndexed { idx, cat -> cat.copy(sortOrder = idx) }
    )
    suspend fun deleteCustomCategory(id: String) = categoryDao.deleteCustomCategory(id)

    suspend fun addSpamRule(rule: SpamRuleEntity) = withContext(Dispatchers.IO) {
        spamRuleDao.insert(rule)
        syncBlockedSendersFastPrefs()
    }

    suspend fun updateSpamRule(rule: SpamRuleEntity) = withContext(Dispatchers.IO) {
        spamRuleDao.update(rule)
        syncBlockedSendersFastPrefs()
    }

    suspend fun deleteSpamRule(id: Long) = withContext(Dispatchers.IO) {
        spamRuleDao.deleteById(id)
        syncBlockedSendersFastPrefs()
    }

    private suspend fun syncBlockedSendersFastPrefs() {
        val blocked = spamRuleDao.getEnabledSnapshot()
            .filter { it.ruleType == "BLOCKED_SENDER" }
            .map { normalizeAddress(it.pattern) }
        FastNotificationPrefs.replaceBlockedSenders(context, blocked)
    }

    suspend fun saveAutomationRule(rule: com.example.data.local.entity.AutomationRuleEntity) =
        automationDao.upsertRule(rule)
    suspend fun deleteAutomationRule(id: Long) = automationDao.deleteRule(id)
    suspend fun clearAutomationLogs() = automationDao.clearLogs()

    suspend fun saveTemplate(template: TemplateEntity) = templateDao.insert(template)
    suspend fun deleteTemplate(id: Long) = templateDao.deleteById(id)

    suspend fun clearNotificationHistory() = notificationLogDao.clearAll()

    suspend fun deleteExpiredOtps(olderThanHours: Int): Int = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - (olderThanHours.coerceAtLeast(1) * 3_600_000L)
        messageDao.deleteExpiredOtpsBefore(cutoff)
    }

    suspend fun clearLocalIntelligenceData() = withContext(Dispatchers.IO) {
        spamRuleDao.deleteAll()
        automationDao.clearLogs()
        notificationLogDao.clearAll()
    }

    suspend fun clearAllLocalMessages() = withContext(Dispatchers.IO) {
        messageDao.deleteAll()
        conversationDao.deleteAll()
    }

    suspend fun cleanupCacheAndOldLogs(): Int = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - 30L * 24 * 3600_000L
        val purgedMsgs = messageDao.purgeOldDeletedBefore(cutoff)
        val purgedLogs = notificationLogDao.pruneBefore(cutoff)
        context.cacheDir.listFiles()?.forEach { file ->
            if (file.name == "exports") {
                file.listFiles()?.forEach { exp ->
                    if (System.currentTimeMillis() - exp.lastModified() > 24 * 3600_000L) {
                        exp.delete()
                    }
                }
            }
        }
        purgedMsgs + purgedLogs
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val conversations = conversationDao.getAllSnapshot()
        val messages = messageDao.getAllMessagesSnapshot()
        val categories = categoryDao.getAllSnapshot()
        val rules = spamRuleDao.getEnabledSnapshot()

        val root = JSONObject()
        root.put("format", "sonic_sms_backup_v1")
        root.put("exportedAt", System.currentTimeMillis())

        val convArr = JSONArray()
        conversations.forEach { c ->
            convArr.put(JSONObject().apply {
                put("threadId", c.threadId)
                put("address", c.address)
                put("displayName", c.displayName)
                put("snippet", c.snippet)
                put("lastTimestamp", c.lastTimestamp)
                put("unreadCount", c.unreadCount)
                put("isPinned", c.isPinned)
                put("isImportant", c.isImportant)
                put("isArchived", c.isArchived)
                put("isPrivateVault", c.isPrivateVault)
                put("isBlocked", c.isBlocked)
                put("categoryId", c.categoryId)
            })
        }
        root.put("conversations", convArr)

        val msgArr = JSONArray()
        messages.forEach { m ->
            msgArr.put(JSONObject().apply {
                put("threadId", m.threadId)
                put("address", m.address)
                put("body", m.body)
                put("timestamp", m.timestamp)
                put("boxType", m.boxType)
                put("isRead", m.isRead)
                put("isImportant", m.isImportant)
                put("categoryId", m.categoryId)
                put("isOtp", m.isOtp)
                put("otpCode", m.otpCode ?: "")
                put("isSpam", m.isSpam)
                put("spamScore", m.spamScore)
            })
        }
        root.put("messages", msgArr)

        val catArr = JSONArray()
        categories.forEach { cat ->
            catArr.put(JSONObject().apply {
                put("id", cat.id)
                put("name", cat.name)
                put("iconKey", cat.iconKey)
                put("colorHex", cat.colorHex)
                put("sortOrder", cat.sortOrder)
                put("isEnabled", cat.isEnabled)
                put("isHidden", cat.isHidden)
                put("isBuiltIn", cat.isBuiltIn)
            })
        }
        root.put("categories", catArr)

        val ruleArr = JSONArray()
        rules.forEach { r ->
            ruleArr.put(JSONObject().apply {
                put("ruleType", r.ruleType)
                put("pattern", r.pattern)
                put("description", r.description)
            })
        }
        root.put("spamRules", ruleArr)
        root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        return@withContext try {
            val root = JSONObject(rawJson)
            if (root.optString("format") != "sonic_sms_backup_v1") {
                return@withContext Result.failure(IllegalArgumentException("Unsupported backup format"))
            }
            val convArr = root.optJSONArray("conversations") ?: JSONArray()
            val convs = (0 until convArr.length()).map { i ->
                val o = convArr.getJSONObject(i)
                ConversationEntity(
                    threadId = o.getLong("threadId"),
                    address = o.getString("address"),
                    displayName = o.optString("displayName", o.getString("address")),
                    snippet = o.optString("snippet", ""),
                    lastTimestamp = o.optLong("lastTimestamp", System.currentTimeMillis()),
                    unreadCount = o.optInt("unreadCount", 0),
                    isPinned = o.optBoolean("isPinned", false),
                    isImportant = o.optBoolean("isImportant", false),
                    isArchived = o.optBoolean("isArchived", false),
                    isPrivateVault = o.optBoolean("isPrivateVault", false),
                    isBlocked = o.optBoolean("isBlocked", false),
                    categoryId = o.optString("categoryId", DefaultCategories.PERSONAL)
                )
            }
            conversationDao.upsertAll(convs)

            val msgArr = root.optJSONArray("messages") ?: JSONArray()
            val msgs = (0 until msgArr.length()).map { i ->
                val o = msgArr.getJSONObject(i)
                MessageEntity(
                    threadId = o.getLong("threadId"),
                    address = o.getString("address"),
                    body = o.getString("body"),
                    timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                    boxType = o.optInt("boxType", MessageEntity.BOX_INBOX),
                    isRead = o.optBoolean("isRead", true),
                    isImportant = o.optBoolean("isImportant", false),
                    categoryId = o.optString("categoryId", DefaultCategories.PERSONAL),
                    isOtp = o.optBoolean("isOtp", false),
                    otpCode = o.optString("otpCode").takeIf { it.isNotBlank() },
                    isSpam = o.optBoolean("isSpam", false),
                    spamScore = o.optInt("spamScore", 0)
                )
            }
            messageDao.insertAll(msgs)
            Result.success(msgs.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportConversationAsText(threadId: Long): String = withContext(Dispatchers.IO) {
        val conv = conversationDao.getByThreadId(threadId)
        val msgs = messageDao.getAllMessagesSnapshot().filter { it.threadId == threadId }.sortedBy { it.timestamp }
        buildString {
            appendLine("Sonic SMS Conversation Export")
            appendLine("Contact: ${conv?.displayName ?: "Unknown"} (${conv?.address ?: ""})")
            appendLine("Messages: ${msgs.size}")
            appendLine("----------------------------------------")
            msgs.forEach { m ->
                val dir = if (m.boxType == MessageEntity.BOX_SENT) "You" else (conv?.displayName ?: m.address)
                val time = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                    .format(java.util.Date(m.timestamp))
                appendLine("[$time] $dir: ${m.body}")
            }
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    companion object {
        fun normalizeAddress(address: String): String {
            val trimmed = address.trim()
            return if (trimmed.any { it.isLetter() }) trimmed else trimmed.replace(Regex("[\\s()-]"), "")
        }

        fun stableThreadIdForAddress(address: String): Long {
            return abs(address.lowercase().hashCode().toLong()).coerceAtLeast(1L)
        }
    }
}
