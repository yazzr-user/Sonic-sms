package com.example

import com.example.data.local.entity.AutomationRuleEntity
import com.example.domain.automation.ActionType
import com.example.domain.automation.AutomationAction
import com.example.domain.automation.AutomationCondition
import com.example.domain.automation.AutomationContext
import com.example.domain.automation.AutomationEngine
import com.example.domain.automation.AutomationSerializer
import com.example.domain.automation.ConditionType
import com.example.domain.theme.BuiltInThemes
import com.example.domain.theme.SonicThemeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationAndThemeTest {

    @Test
    fun `automation engine evaluates IF ELSE branches and amount conditions`() {
        val rule = AutomationRuleEntity(
            id = 1L,
            name = "High Spend Alert",
            isEnabled = true,
            priority = 1,
            logicalOperator = "AND",
            conditionsJson = AutomationSerializer.conditionsToJson(
                listOf(
                    AutomationCondition(ConditionType.CONTAINS, "debited"),
                    AutomationCondition(ConditionType.AMOUNT_GREATER_THAN, "1000")
                )
            ),
            thenActionsJson = AutomationSerializer.actionsToJson(
                listOf(
                    AutomationAction(ActionType.MARK_IMPORTANT),
                    AutomationAction(ActionType.CATEGORIZE, "alerts")
                )
            ),
            elseActionsJson = AutomationSerializer.actionsToJson(
                listOf(AutomationAction(ActionType.SILENCE_NOTIFICATION))
            )
        )

        val highSpend = AutomationEngine.evaluateRules(
            listOf(rule),
            AutomationContext("BANK", "Bank", "Rs 5000 debited", "transactions", false, null, false, 5000.0),
            allowAutoReply = false
        )
        assertTrue(highSpend.markImportant)
        assertEquals("alerts", highSpend.overrideCategoryId)
        assertFalse(highSpend.silenceNotification)

        val lowSpend = AutomationEngine.evaluateRules(
            listOf(rule),
            AutomationContext("BANK", "Bank", "Rs 50 debited", "transactions", false, null, false, 50.0),
            allowAutoReply = false
        )
        assertFalse(lowSpend.markImportant)
        assertTrue(lowSpend.silenceNotification)
    }

    @Test
    fun `smsTheme JSON roundtrips cleanly and rejects invalid payloads`() {
        val original = BuiltInThemes.liquidGlassAurora.copy(
            name = "Custom Test Glass",
            primaryHex = "#FF00AA",
            blurIntensity = 28f
        )
        val json = original.toJson()
        val parsed = SonicThemeConfig.fromJson(json)
        assertNotNull(parsed)
        assertEquals("Custom Test Glass", parsed?.name)
        assertEquals("#FF00AA", parsed?.primaryHex)
        assertEquals(28f, parsed?.blurIntensity ?: 0f, 0.01f)

        assertNull(SonicThemeConfig.fromJson("{invalid json"))
        assertNull(SonicThemeConfig.fromJson("""{"primaryHex":"#123456"}""")) // missing required name
    }
}
