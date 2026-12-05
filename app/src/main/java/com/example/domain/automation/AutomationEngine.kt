package com.example.domain.automation

import com.example.data.local.entity.AutomationRuleEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

enum class ConditionType(val label: String, val requiresValue: Boolean = true) {
    CONTAINS("Message contains"),
    NOT_CONTAINS("Message does not contain"),
    EXACT_MATCH("Exact match"),
    SENDER_MATCHES("Sender matches"),
    SENDER_NOT_MATCHES("Sender does not match"),
    CATEGORY_EQUALS("Category equals"),
    OTP_DETECTED("OTP detected", requiresValue = false),
    SPAM_DETECTED("Spam detected", requiresValue = false),
    AMOUNT_GREATER_THAN("Message amount >"),
    AMOUNT_LESS_THAN("Message amount <"),
    TIME_RANGE("Time range (HH:mm-HH:mm)"),
    SPECIFIC_CONTACT("Specific contact"),
    DAY_OF_WEEK("Received on day (MON,TUE...)")
}

enum class ActionType(val label: String, val requiresValue: Boolean = false) {
    COPY_OTP("Copy OTP"),
    CATEGORIZE("Categorize message", requiresValue = true),
    MARK_IMPORTANT("Mark as important"),
    SILENCE_NOTIFICATION("Silence notification"),
    CHANGE_SOUND("Change notification sound", requiresValue = true),
    BLOCK_SENDER("Block sender"),
    MOVE_TO_CATEGORY("Move to custom category", requiresValue = true),
    DISPLAY_ALERT("Display custom alert", requiresValue = true),
    AUTO_REPLY("Auto-reply with approved text", requiresValue = true),
    SAVE_MESSAGE("Save / bookmark message"),
    TRIGGER_NOTIFICATION("Trigger high-priority notification", requiresValue = true)
}

data class AutomationCondition(
    val type: ConditionType,
    val value: String = ""
)

data class AutomationAction(
    val type: ActionType,
    val value: String = ""
)

data class AutomationContext(
    val sender: String,
    val displayName: String,
    val body: String,
    val categoryId: String,
    val isOtp: Boolean,
    val otpCode: String?,
    val isSpam: Boolean,
    val extractedAmount: Double?,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AutomationOutcome(
    val matchedRuleIds: List<Long> = emptyList(),
    val overrideCategoryId: String? = null,
    val markImportant: Boolean = false,
    val silenceNotification: Boolean = false,
    val customSoundUri: String? = null,
    val blockSender: Boolean = false,
    val copyOtpCode: String? = null,
    val customAlertMessage: String? = null,
    val autoReplyText: String? = null,
    val triggerHighPriorityNotificationText: String? = null,
    val logs: List<RuleExecutionTrace> = emptyList()
)

data class RuleExecutionTrace(
    val ruleId: Long,
    val ruleName: String,
    val matchedIfBranch: Boolean,
    val executedActions: List<AutomationAction>
)

object AutomationSerializer {
    fun conditionsToJson(conditions: List<AutomationCondition>): String {
        val arr = JSONArray()
        conditions.forEach {
            arr.put(JSONObject().apply {
                put("type", it.type.name)
                put("value", it.value)
            })
        }
        return arr.toString()
    }

    fun conditionsFromJson(raw: String): List<AutomationCondition> {
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val type = runCatching { ConditionType.valueOf(obj.getString("type")) }.getOrNull() ?: return@mapNotNull null
                AutomationCondition(type, obj.optString("value", ""))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun actionsToJson(actions: List<AutomationAction>): String {
        val arr = JSONArray()
        actions.forEach {
            arr.put(JSONObject().apply {
                put("type", it.type.name)
                put("value", it.value)
            })
        }
        return arr.toString()
    }

    fun actionsFromJson(raw: String): List<AutomationAction> {
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val type = runCatching { ActionType.valueOf(obj.getString("type")) }.getOrNull() ?: return@mapNotNull null
                AutomationAction(type, obj.optString("value", ""))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

object AutomationEngine {

    fun evaluateRules(
        rules: List<AutomationRuleEntity>,
        context: AutomationContext,
        allowAutoReply: Boolean
    ): AutomationOutcome {
        val sortedRules = rules.filter { it.isEnabled }.sortedBy { it.priority }
        var overrideCategoryId: String? = null
        var markImportant = false
        var silenceNotification = false
        var customSoundUri: String? = null
        var blockSender = false
        var copyOtpCode: String? = null
        var customAlertMessage: String? = null
        var autoReplyText: String? = null
        var triggerNotifText: String? = null
        val matchedIds = mutableListOf<Long>()
        val traces = mutableListOf<RuleExecutionTrace>()

        for (rule in sortedRules) {
            val conditions = AutomationSerializer.conditionsFromJson(rule.conditionsJson)
            if (conditions.isEmpty()) continue

            val matched = evaluateConditionList(conditions, rule.logicalOperator, context)
            val actions = if (matched) {
                AutomationSerializer.actionsFromJson(rule.thenActionsJson)
            } else {
                AutomationSerializer.actionsFromJson(rule.elseActionsJson)
            }

            if (actions.isEmpty()) continue
            if (matched) matchedIds += rule.id

            val executed = mutableListOf<AutomationAction>()
            for (action in actions) {
                when (action.type) {
                    ActionType.COPY_OTP -> {
                        if (!context.otpCode.isNullOrBlank()) {
                            copyOtpCode = context.otpCode
                            executed += action
                        }
                    }
                    ActionType.CATEGORIZE, ActionType.MOVE_TO_CATEGORY -> {
                        if (action.value.isNotBlank()) {
                            overrideCategoryId = action.value
                            executed += action
                        }
                    }
                    ActionType.MARK_IMPORTANT, ActionType.SAVE_MESSAGE -> {
                        markImportant = true
                        executed += action
                    }
                    ActionType.SILENCE_NOTIFICATION -> {
                        silenceNotification = true
                        executed += action
                    }
                    ActionType.CHANGE_SOUND -> {
                        if (action.value.isNotBlank()) {
                            customSoundUri = action.value
                            executed += action
                        }
                    }
                    ActionType.BLOCK_SENDER -> {
                        blockSender = true
                        silenceNotification = true
                        executed += action
                    }
                    ActionType.DISPLAY_ALERT -> {
                        if (action.value.isNotBlank()) {
                            customAlertMessage = action.value
                            executed += action
                        }
                    }
                    ActionType.AUTO_REPLY -> {
                        if (allowAutoReply && action.value.isNotBlank()) {
                            autoReplyText = action.value
                            executed += action
                        }
                    }
                    ActionType.TRIGGER_NOTIFICATION -> {
                        silenceNotification = false
                        triggerNotifText = action.value.ifBlank { "Automation triggered: ${rule.name}" }
                        executed += action
                    }
                }
            }

            if (executed.isNotEmpty()) {
                traces += RuleExecutionTrace(
                    ruleId = rule.id,
                    ruleName = rule.name,
                    matchedIfBranch = matched,
                    executedActions = executed
                )
            }
        }

        return AutomationOutcome(
            matchedRuleIds = matchedIds,
            overrideCategoryId = overrideCategoryId,
            markImportant = markImportant,
            silenceNotification = silenceNotification,
            customSoundUri = customSoundUri,
            blockSender = blockSender,
            copyOtpCode = copyOtpCode,
            customAlertMessage = customAlertMessage,
            autoReplyText = autoReplyText,
            triggerHighPriorityNotificationText = triggerNotifText,
            logs = traces
        )
    }

    fun evaluateConditionList(
        conditions: List<AutomationCondition>,
        logicalOperator: String,
        context: AutomationContext
    ): Boolean {
        return if (logicalOperator.equals("OR", ignoreCase = true)) {
            conditions.any { evaluateSingleCondition(it, context) }
        } else {
            conditions.all { evaluateSingleCondition(it, context) }
        }
    }

    fun evaluateSingleCondition(condition: AutomationCondition, context: AutomationContext): Boolean {
        val value = condition.value.trim()
        val lowerBody = context.body.lowercase(Locale.US)
        val lowerSender = context.sender.lowercase(Locale.US)
        val lowerDisplay = context.displayName.lowercase(Locale.US)
        val lowerVal = value.lowercase(Locale.US)

        return when (condition.type) {
            ConditionType.CONTAINS -> lowerVal.isNotEmpty() && lowerBody.contains(lowerVal)
            ConditionType.NOT_CONTAINS -> lowerVal.isNotEmpty() && !lowerBody.contains(lowerVal)
            ConditionType.EXACT_MATCH -> context.body.trim().equals(value, ignoreCase = true)
            ConditionType.SENDER_MATCHES, ConditionType.SPECIFIC_CONTACT ->
                lowerVal.isNotEmpty() && (lowerSender.contains(lowerVal) || lowerDisplay.contains(lowerVal))
            ConditionType.SENDER_NOT_MATCHES ->
                lowerVal.isNotEmpty() && !lowerSender.contains(lowerVal) && !lowerDisplay.contains(lowerVal)
            ConditionType.CATEGORY_EQUALS ->
                context.categoryId.equals(value, ignoreCase = true)
            ConditionType.OTP_DETECTED -> context.isOtp
            ConditionType.SPAM_DETECTED -> context.isSpam
            ConditionType.AMOUNT_GREATER_THAN -> {
                val threshold = value.toDoubleOrNull() ?: return false
                (context.extractedAmount ?: return false) > threshold
            }
            ConditionType.AMOUNT_LESS_THAN -> {
                val threshold = value.toDoubleOrNull() ?: return false
                (context.extractedAmount ?: return false) < threshold
            }
            ConditionType.TIME_RANGE -> isWithinTimeRange(value, context.timestampMillis)
            ConditionType.DAY_OF_WEEK -> isMatchingDayOfWeek(value, context.timestampMillis)
        }
    }

    private fun isWithinTimeRange(range: String, timestampMillis: Long): Boolean {
        val parts = range.split("-")
        if (parts.size != 2) return false
        val start = runCatching { LocalTime.parse(parts[0].trim()) }.getOrNull() ?: return false
        val end = runCatching { LocalTime.parse(parts[1].trim()) }.getOrNull() ?: return false
        val now = Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault()).toLocalTime()
        return if (!start.isAfter(end)) {
            !now.isBefore(start) && !now.isAfter(end)
        } else {
            // Overnight wrap e.g. 22:00-07:00
            !now.isBefore(start) || !now.isAfter(end)
        }
    }

    private fun isMatchingDayOfWeek(daysCsv: String, timestampMillis: Long): Boolean {
        val currentDay = Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault()).dayOfWeek
        val shortName = when (currentDay) {
            DayOfWeek.MONDAY -> "MON"
            DayOfWeek.TUESDAY -> "TUE"
            DayOfWeek.WEDNESDAY -> "WED"
            DayOfWeek.THURSDAY -> "THU"
            DayOfWeek.FRIDAY -> "FRI"
            DayOfWeek.SATURDAY -> "SAT"
            DayOfWeek.SUNDAY -> "SUN"
        }
        val tokens = daysCsv.uppercase(Locale.US).split(",", " ", "|").map { it.trim() }.filter { it.isNotEmpty() }
        return tokens.any { it == shortName || it == currentDay.name }
    }
}
