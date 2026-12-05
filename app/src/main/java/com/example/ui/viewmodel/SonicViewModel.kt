package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SonicSmsApplication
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
import com.example.data.preferences.SonicSettings
import com.example.diagnostics.LatencySnapshot
import com.example.diagnostics.MemorySnapshot
import com.example.diagnostics.PerformanceDiagnostics
import com.example.diagnostics.PowerSnapshot
import com.example.domain.automation.AutomationAction
import com.example.domain.automation.AutomationCondition
import com.example.domain.automation.AutomationContext
import com.example.domain.automation.AutomationEngine
import com.example.domain.automation.AutomationOutcome
import com.example.domain.automation.AutomationSerializer
import com.example.domain.category.SmartCategorizer
import com.example.domain.otp.OtpExtractor
import com.example.domain.spam.SpamDetector
import com.example.domain.theme.SonicThemeConfig
import com.example.notification.FastNotificationPrefs
import com.example.security.SecurityManager
import com.example.sms.DefaultSmsHelper
import com.example.sms.SimHelper
import com.example.sms.SimSlotInfo
import com.example.sms.contacts.ContactInfo
import com.example.sms.contacts.ContactLookup
import com.example.worker.ScheduledSmsWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LiveBenchmarkReport(
    val engineBatchCount: Int,
    val engineTotalMs: Float,
    val engineAvgMicros: Float,
    val fastPrefReadMicros: Float,
    val dbQueryMs: Float,
    val postBenchmarkPssMb: Float,
    val postBenchmarkJavaHeapMb: Float
)

data class DiagnosticsUiState(
    val memory: MemorySnapshot? = null,
    val latency: LatencySnapshot? = null,
    val power: PowerSnapshot? = null,
    val benchmark: LiveBenchmarkReport? = null,
    val isRunningBenchmark: Boolean = false
)

enum class InboxFolder(val label: String) {
    INBOX("Inbox"),
    SENT("Sent"),
    DRAFTS("Drafts"),
    ARCHIVED("Archived"),
    DELETED("Trash"),
    PRIVATE_VAULT("Private"),
    BLOCKED("Blocked")
}

@OptIn(ExperimentalCoroutinesApi::class)
class SonicViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SonicSmsApplication
    val smsRepo = app.container.smsRepository
    val settingsRepo = app.container.settingsRepository
    val themeRepo = app.container.themeRepository

    val settings: StateFlow<SonicSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SonicSettings())

    val themeConfig: StateFlow<SonicThemeConfig> = themeRepo.activeThemeConfig
        .stateIn(viewModelScope, SharingStarted.Eagerly, SonicThemeConfig())

    private val _selectedFolder = MutableStateFlow(InboxFolder.INBOX)
    val selectedFolder: StateFlow<InboxFolder> = _selectedFolder.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("all")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _pageMultiplier = MutableStateFlow(1)
    private val _threadMessageLimit = MutableStateFlow(60)
    val threadMessageLimit: StateFlow<Int> = _threadMessageLimit.asStateFlow()

    private val _otpSearchQuery = MutableStateFlow("")
    val otpSearchQuery: StateFlow<String> = _otpSearchQuery.asStateFlow()

    private val _isDefaultSmsApp = MutableStateFlow(DefaultSmsHelper.isDefaultSmsApp(application))
    val isDefaultSmsApp: StateFlow<Boolean> = _isDefaultSmsApp.asStateFlow()

    private val _activeSims = MutableStateFlow<List<SimSlotInfo>>(emptyList())
    val activeSims: StateFlow<List<SimSlotInfo>> = _activeSims.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactInfo>>(emptyList())
    val contacts: StateFlow<List<ContactInfo>> = _contacts.asStateFlow()
    private var contactsLoaded = false

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _isPrivateVaultUnlocked = MutableStateFlow(false)
    val isPrivateVaultUnlocked: StateFlow<Boolean> = _isPrivateVaultUnlocked.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _diagnostics = MutableStateFlow(DiagnosticsUiState())
    val diagnostics: StateFlow<DiagnosticsUiState> = _diagnostics.asStateFlow()

    val categories: StateFlow<List<CategoryEntity>> = smsRepo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryCounts: StateFlow<Map<String, Int>> = smsRepo.observeCategoryCounts()
        .map { list -> list.associate { it.categoryId to it.count } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val inboxConversations: StateFlow<List<ConversationEntity>> = combine(
        _selectedFolder,
        _selectedCategoryFilter,
        _searchQuery,
        _pageMultiplier,
        settings
    ) { folder, cat, query, mult, s ->
        Triple(folder, cat, query to (s.paginationPageSize * mult))
    }.flatMapLatest { (folder, cat, queryAndLimit) ->
        val (query, limit) = queryAndLimit
        when {
            query.isNotBlank() -> smsRepo.searchConversations(query)
            folder == InboxFolder.ARCHIVED -> smsRepo.observeArchived()
            folder == InboxFolder.DELETED -> smsRepo.observeDeletedConversations()
            folder == InboxFolder.PRIVATE_VAULT -> smsRepo.observePrivateVault()
            folder == InboxFolder.BLOCKED -> smsRepo.observeBlockedConversations()
            folder == InboxFolder.DRAFTS -> smsRepo.observeDrafts()
            else -> smsRepo.observeInbox(cat, limit)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sentMessages: StateFlow<List<MessageEntity>> = smsRepo.observeSentMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedMessages: StateFlow<List<MessageEntity>> = smsRepo.observeDeletedMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchMatchingMessages: StateFlow<List<MessageEntity>> = combine(
        _searchQuery,
        _selectedCategoryFilter
    ) { q, cat -> q to cat }.flatMapLatest { (q, cat) ->
        if (q.isBlank()) kotlinx.coroutines.flow.flowOf(emptyList())
        else smsRepo.searchMessages(q, cat)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val otpMessages: StateFlow<List<MessageEntity>> = _otpSearchQuery
        .flatMapLatest { q -> smsRepo.observeOtpMessages(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spamMessages: StateFlow<List<MessageEntity>> = smsRepo.observeSpamMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spamRules: StateFlow<List<SpamRuleEntity>> = smsRepo.observeSpamRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationRules: StateFlow<List<AutomationRuleEntity>> = smsRepo.observeAutomationRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationLogs: StateFlow<List<AutomationLogEntity>> = smsRepo.observeAutomationLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationLogs: StateFlow<List<NotificationLogEntity>> = smsRepo.observeNotificationLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduledSmsList: StateFlow<List<ScheduledSmsEntity>> = smsRepo.observeScheduledSms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<TemplateEntity>> = smsRepo.observeTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themes: StateFlow<List<ThemeEntity>> = themeRepo.allThemes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalUnreadCount: StateFlow<Int> = smsRepo.observeTotalUnreadCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalMessageCount: StateFlow<Int> = smsRepo.observeTotalMessageCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val spamCount: StateFlow<Int> = smsRepo.observeSpamCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val otpCount: StateFlow<Int> = smsRepo.observeOtpCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        refreshSystemState()
    }

    fun refreshSystemState() {
        _isDefaultSmsApp.value = DefaultSmsHelper.isDefaultSmsApp(app)
        viewModelScope.launch(Dispatchers.IO) {
            _activeSims.value = SimHelper.getActiveSims(app)
            if (DefaultSmsHelper.hasReadSmsPermission(app)) {
                smsRepo.syncFromSystemTelephony()
            }
        }
    }

    fun ensureContactsLoaded() {
        if (contactsLoaded) return
        viewModelScope.launch(Dispatchers.IO) {
            if (ContactLookup.hasContactsPermission(app)) {
                _contacts.value = ContactLookup.loadAllContacts(app)
                contactsLoaded = true
            }
        }
    }

    fun refreshDiagnostics() {
        viewModelScope.launch(Dispatchers.IO) {
            _diagnostics.value = _diagnostics.value.copy(
                memory = PerformanceDiagnostics.captureMemorySnapshot(app),
                latency = PerformanceDiagnostics.captureLatencySnapshot(app),
                power = PerformanceDiagnostics.capturePowerSnapshot(app)
            )
        }
    }

    fun runLivePerformanceBenchmark() {
        if (_diagnostics.value.isRunningBenchmark) return
        viewModelScope.launch(Dispatchers.Default) {
            _diagnostics.value = _diagnostics.value.copy(isRunningBenchmark = true)
            val samples = listOf(
                "AMZNIN" to "Your Amazon OTP is 648291. Valid for 10 minutes. Do not share with anyone.",
                "HDFCBK" to "Alert: Rs.4,500 debited from A/c XX8841 via UPI Ref 32910421. Avl bal Rs.42,100.",
                "+15551234567" to "Hey! Are we still on for coffee around 4pm today?",
                "PROMO-AD" to "MEGA SALE 60% OFF! Click http://bit.ly/deal-xyz to claim prize now! Reply STOP",
                "DELIVR" to "Your package #AWB99210 is out for delivery today."
            )
            val iterations = 500
            val engineStart = System.nanoTime()
            for (i in 0 until iterations) {
                val (sender, body) = samples[i % samples.size]
                val otp = OtpExtractor.extract(sender, body)
                val spam = SpamDetector.analyze(sender, body, isKnownContact = (i % 5 == 2), recentDuplicateCount = 0, customRules = emptyList())
                SmartCategorizer.categorize(sender, body, (i % 5 == 2), otp, spam, true, true, true)
            }
            val engineTotalNs = (System.nanoTime() - engineStart).coerceAtLeast(1L)

            val prefStart = System.nanoTime()
            for (i in 0 until 20) {
                FastNotificationPrefs.readSnapshot(app)
            }
            val prefAvgUs = ((System.nanoTime() - prefStart) / 20_000f)

            val dbStart = System.nanoTime()
            smsRepo.observeInbox("all", 40).first()
            val dbMs = (System.nanoTime() - dbStart) / 1_000_000f

            val mem = PerformanceDiagnostics.captureMemorySnapshot(app)
            val lat = PerformanceDiagnostics.captureLatencySnapshot(app)
            val pwr = PerformanceDiagnostics.capturePowerSnapshot(app)

            _diagnostics.value = DiagnosticsUiState(
                memory = mem,
                latency = lat,
                power = pwr,
                benchmark = LiveBenchmarkReport(
                    engineBatchCount = iterations,
                    engineTotalMs = engineTotalNs / 1_000_000f,
                    engineAvgMicros = (engineTotalNs / iterations) / 1_000f,
                    fastPrefReadMicros = prefAvgUs,
                    dbQueryMs = dbMs,
                    postBenchmarkPssMb = mem.totalPssMb,
                    postBenchmarkJavaHeapMb = mem.javaHeapMb
                ),
                isRunningBenchmark = false
            )
        }
    }

    fun syncDeviceSmsNow() {
        viewModelScope.launch {
            val count = smsRepo.syncFromSystemTelephony(300)
            showMessage(if (count > 0) "Synced $count SMS messages from device" else "SMS inbox is up to date")
        }
    }

    fun selectFolder(folder: InboxFolder) {
        _selectedFolder.value = folder
    }

    fun selectCategoryFilter(categoryId: String) {
        _selectedCategoryFilter.value = categoryId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateOtpSearchQuery(query: String) {
        _otpSearchQuery.value = query
    }

    fun loadMoreConversations() {
        _pageMultiplier.value += 1
    }

    fun resetThreadPagination() {
        _threadMessageLimit.value = 60
    }

    fun loadMoreMessagesForThread() {
        _threadMessageLimit.value += 60
    }

    fun observeConversation(threadId: Long): Flow<ConversationEntity?> =
        smsRepo.observeConversation(threadId)

    fun observeMessagesForThread(threadId: Long): Flow<List<MessageEntity>> =
        _threadMessageLimit.flatMapLatest { limit -> smsRepo.observeMessages(threadId, limit) }

    fun sendSms(address: String, body: String, simSlot: Int = -1, existingThreadId: Long? = null, onSent: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val result = smsRepo.sendSms(address, body, simSlot, existingThreadId)
            result.onSuccess { tid ->
                onSent(tid)
                showMessage("Message sent")
            }.onFailure { err ->
                showMessage(err.message ?: "Failed to send message")
            }
        }
    }

    fun sendGroupSms(addresses: List<String>, body: String, simSlot: Int = -1, onSent: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val result = smsRepo.sendGroupSms(addresses, body, simSlot)
            result.onSuccess { tid ->
                onSent(tid)
                showMessage("Group message sent")
            }.onFailure { err ->
                showMessage(err.message ?: "Failed to send group message")
            }
        }
    }

    fun scheduleSms(address: String, body: String, triggerAtMillis: Long, simSlot: Int = -1) {
        viewModelScope.launch {
            smsRepo.scheduleSms(address, body, triggerAtMillis, simSlot)
            ScheduledSmsWorker.enqueueAt(app, triggerAtMillis)
            showMessage("SMS scheduled")
        }
    }

    fun cancelScheduledSms(id: Long) {
        viewModelScope.launch {
            smsRepo.cancelScheduledSms(id)
            showMessage("Scheduled SMS cancelled")
        }
    }

    fun saveDraft(threadId: Long?, address: String, text: String) {
        viewModelScope.launch {
            smsRepo.saveDraft(threadId, address, text)
        }
    }

    fun markThreadRead(threadId: Long) {
        viewModelScope.launch { smsRepo.markThreadRead(threadId) }
    }

    fun markThreadUnread(threadId: Long) {
        viewModelScope.launch { smsRepo.markThreadUnread(threadId) }
    }

    fun togglePinned(conv: ConversationEntity) {
        viewModelScope.launch { smsRepo.setPinned(conv.threadId, !conv.isPinned) }
    }

    fun toggleImportant(conv: ConversationEntity) {
        viewModelScope.launch { smsRepo.setImportant(conv.threadId, !conv.isImportant) }
    }

    fun toggleArchived(conv: ConversationEntity) {
        viewModelScope.launch { smsRepo.setArchived(conv.threadId, !conv.isArchived) }
    }

    fun togglePrivateVault(conv: ConversationEntity) {
        viewModelScope.launch {
            val moveIn = !conv.isPrivateVault
            smsRepo.setPrivateVault(conv.threadId, moveIn)
            showMessage(if (moveIn) "Moved to Private Vault" else "Removed from Private Vault")
        }
    }

    fun updateContactNotificationSettings(threadId: Long, soundUri: String?, muted: Boolean) {
        viewModelScope.launch {
            smsRepo.updateConversationNotificationSettings(threadId, soundUri, muted)
            showMessage("Contact notification settings saved")
        }
    }

    fun deleteConversation(threadId: Long, permanent: Boolean = false) {
        viewModelScope.launch {
            if (permanent) smsRepo.hardDeleteConversation(threadId) else smsRepo.softDeleteConversation(threadId)
            showMessage(if (permanent) "Permanently deleted" else "Moved to Trash")
        }
    }

    fun restoreConversation(threadId: Long) {
        viewModelScope.launch {
            smsRepo.restoreConversation(threadId)
            showMessage("Conversation restored")
        }
    }

    fun bulkDeleteMessages(ids: List<Long>) {
        viewModelScope.launch {
            smsRepo.bulkDeleteMessages(ids)
            showMessage("Deleted ${ids.size} messages")
        }
    }

    fun blockSender(threadId: Long, address: String, block: Boolean) {
        viewModelScope.launch {
            smsRepo.blockSender(threadId, address, block)
            showMessage(if (block) "Sender blocked" else "Sender unblocked")
        }
    }

    fun setConversationCategory(threadId: Long, categoryId: String) {
        viewModelScope.launch { smsRepo.setConversationCategory(threadId, categoryId) }
    }

    fun setMessageCategory(messageId: Long, categoryId: String) {
        viewModelScope.launch { smsRepo.setMessageCategory(messageId, categoryId) }
    }

    fun setMessageImportant(messageId: Long, important: Boolean) {
        viewModelScope.launch { smsRepo.setMessageImportant(messageId, important) }
    }

    fun copyText(label: String, text: String) {
        smsRepo.copyToClipboard(label, text)
        showMessage("$label copied")
    }

    fun deleteExpiredOtpsNow() {
        viewModelScope.launch {
            val removed = smsRepo.deleteExpiredOtps(settings.value.otpAutoDeleteAfterHours)
            showMessage("Removed $removed old OTP messages")
        }
    }

    // Categories management
    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch {
            smsRepo.saveCategory(category)
            showMessage("Category saved")
        }
    }

    fun moveCategoryOrder(category: CategoryEntity, delta: Int) {
        viewModelScope.launch {
            val list = categories.value.toMutableList()
            val idx = list.indexOfFirst { it.id == category.id }
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx != -1 && idx != target) {
                val item = list.removeAt(idx)
                list.add(target, item)
                smsRepo.reorderCategories(list)
            }
        }
    }

    fun deleteCustomCategory(id: String) {
        viewModelScope.launch { smsRepo.deleteCustomCategory(id) }
    }

    // Spam rules
    fun addSpamRule(type: String, pattern: String, description: String) {
        if (pattern.isBlank()) return
        viewModelScope.launch {
            smsRepo.addSpamRule(SpamRuleEntity(ruleType = type, pattern = pattern.trim(), description = description.trim()))
            showMessage("Spam rule added")
        }
    }

    fun toggleSpamRule(rule: SpamRuleEntity) {
        viewModelScope.launch { smsRepo.updateSpamRule(rule.copy(isEnabled = !rule.isEnabled)) }
    }

    fun deleteSpamRule(id: Long) {
        viewModelScope.launch { smsRepo.deleteSpamRule(id) }
    }

    // Automation rules & dry-run test
    fun saveAutomationRule(rule: AutomationRuleEntity) {
        viewModelScope.launch {
            smsRepo.saveAutomationRule(rule)
            showMessage("Automation rule saved")
        }
    }

    fun deleteAutomationRule(id: Long) {
        viewModelScope.launch { smsRepo.deleteAutomationRule(id) }
    }

    fun clearAutomationLogs() {
        viewModelScope.launch { smsRepo.clearAutomationLogs() }
    }

    fun testAutomationRule(
        rule: AutomationRuleEntity,
        sampleSender: String,
        sampleBody: String
    ): AutomationOutcome {
        val otp = OtpExtractor.extract(sampleSender, sampleBody)
        val spam = SpamDetector.analyze(sampleSender, sampleBody, isKnownContact = false, recentDuplicateCount = 0, customRules = emptyList())
        val cat = SmartCategorizer.categorize(
            sender = sampleSender,
            body = sampleBody,
            isKnownContact = false,
            otpResult = otp,
            spamResult = spam,
            autoCategorizeEnabled = true,
            otpAutoCategorize = true,
            isolateUnknownSenders = true
        )
        return AutomationEngine.evaluateRules(
            rules = listOf(rule.copy(isEnabled = true)),
            context = AutomationContext(
                sender = sampleSender,
                displayName = sampleSender,
                body = sampleBody,
                categoryId = cat.categoryId,
                isOtp = otp.isOtp,
                otpCode = otp.code,
                isSpam = spam.isSpam,
                extractedAmount = cat.extractedAmount
            ),
            allowAutoReply = settings.value.autoReplyEnabled
        )
    }

    // Templates
    fun saveTemplate(title: String, body: String, isQuickReply: Boolean) {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            smsRepo.saveTemplate(TemplateEntity(title = title.trim(), body = body.trim(), isQuickReply = isQuickReply))
            showMessage("Template saved")
        }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch { smsRepo.deleteTemplate(id) }
    }

    // Settings & Theme
    fun updateSettings(transform: (SonicSettings) -> SonicSettings) {
        viewModelScope.launch { settingsRepo.updateSettings(transform) }
    }

    fun updateThemeConfig(transform: (SonicThemeConfig) -> SonicThemeConfig) {
        viewModelScope.launch { themeRepo.updateLiveConfig(transform) }
    }

    fun applyTheme(entity: ThemeEntity) {
        viewModelScope.launch {
            if (themeRepo.applyTheme(entity)) {
                showMessage("Applied ${entity.name}")
            }
        }
    }

    fun saveCustomThemePreset(name: String) {
        viewModelScope.launch {
            themeRepo.saveCustomPreset(name, themeConfig.value)
            showMessage("Saved preset \"$name\"")
        }
    }

    fun duplicateTheme(entity: ThemeEntity) {
        viewModelScope.launch {
            themeRepo.duplicateTheme(entity)
            showMessage("Duplicated ${entity.name}")
        }
    }

    fun downloadGalleryTheme(entity: ThemeEntity) {
        viewModelScope.launch {
            themeRepo.markDownloaded(entity)
            themeRepo.applyTheme(entity.copy(isDownloaded = true))
            showMessage("Downloaded & applied ${entity.name}")
        }
    }

    fun toggleFavoriteTheme(entity: ThemeEntity) {
        viewModelScope.launch { themeRepo.toggleFavorite(entity.id, entity.isFavorite) }
    }

    fun deleteTheme(id: String) {
        viewModelScope.launch {
            themeRepo.deleteTheme(id)
            showMessage("Theme removed")
        }
    }

    fun restoreDefaultTheme() {
        viewModelScope.launch {
            themeRepo.restoreDefaultTheme()
            showMessage("Restored default Liquid Aurora theme")
        }
    }

    fun importThemeJson(rawJson: String) {
        viewModelScope.launch {
            val res = themeRepo.importSmsThemeJson(rawJson)
            res.onSuccess { entity ->
                themeRepo.applyTheme(entity)
                showMessage("Imported & applied ${entity.name}")
            }.onFailure {
                showMessage("Invalid .smsTheme file")
            }
        }
    }

    fun shareActiveTheme(onIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val intent = themeRepo.createShareThemeIntent(themeConfig.value)
            onIntentReady(Intent.createChooser(intent, "Share .smsTheme"))
        }
    }

    // Security & PIN
    fun setAppPin(pin: String) {
        val salt = SecurityManager.generateSalt()
        val hash = SecurityManager.hashPin(pin, salt)
        updateSettings { it.copy(appPinHash = hash, appPinSalt = salt) }
        showMessage("App PIN enabled")
    }

    fun clearAppPin() {
        updateSettings { it.copy(appPinHash = "", appPinSalt = "", biometricLockEnabled = false) }
        showMessage("App lock disabled")
    }

    fun verifyPin(pin: String): Boolean {
        val s = settings.value
        val ok = SecurityManager.verifyPin(pin, s.appPinHash, s.appPinSalt)
        if (ok) {
            _isUnlocked.value = true
            _isPrivateVaultUnlocked.value = true
        }
        return ok
    }

    fun unlockViaBiometric() {
        _isUnlocked.value = true
        _isPrivateVaultUnlocked.value = true
    }

    fun lockNow() {
        _isUnlocked.value = false
        _isPrivateVaultUnlocked.value = false
    }

    // Backup, Restore, Storage & Privacy
    fun exportBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            onReady(smsRepo.exportBackupJson())
        }
    }

    fun importBackup(rawJson: String) {
        viewModelScope.launch {
            val res = smsRepo.importBackupJson(rawJson)
            res.onSuccess { count -> showMessage("Restored $count messages from backup") }
                .onFailure { showMessage("Backup restore failed: invalid file") }
        }
    }

    fun exportConversation(threadId: Long, onIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val text = smsRepo.exportConversationAsText(threadId)
            val intent = SecurityManager.createTextShareIntent(
                app,
                "sonic_sms_thread_$threadId.txt",
                text,
                "Sonic SMS Conversation"
            )
            onIntentReady(Intent.createChooser(intent, "Export Conversation"))
        }
    }

    fun clearNotificationLogs() {
        viewModelScope.launch {
            smsRepo.clearNotificationHistory()
            showMessage("Notification history cleared")
        }
    }

    fun clearLocalIntelligenceData() {
        viewModelScope.launch {
            smsRepo.clearLocalIntelligenceData()
            showMessage("Local intelligence & spam rules cleared")
        }
    }

    fun clearAllLocalMessages() {
        viewModelScope.launch {
            smsRepo.clearAllLocalMessages()
            showMessage("Local message cache cleared")
        }
    }

    fun runCacheCleanup() {
        viewModelScope.launch {
            val count = smsRepo.cleanupCacheAndOldLogs()
            showMessage("Cleaned $count old cache items")
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun consumeMessage() {
        _snackbarMessage.value = null
    }

    fun createSampleConditionsJson(conditions: List<AutomationCondition>) =
        AutomationSerializer.conditionsToJson(conditions)

    fun createSampleActionsJson(actions: List<AutomationAction>) =
        AutomationSerializer.actionsToJson(actions)
}
