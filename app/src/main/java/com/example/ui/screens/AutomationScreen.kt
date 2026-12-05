package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.AutomationRuleEntity
import com.example.domain.automation.ActionType
import com.example.domain.automation.AutomationAction
import com.example.domain.automation.AutomationCondition
import com.example.domain.automation.AutomationOutcome
import com.example.domain.automation.AutomationSerializer
import com.example.domain.automation.ConditionType
import com.example.ui.theme.GlassBadgeChip
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.viewmodel.SonicViewModel

@Composable
fun AutomationScreen(viewModel: SonicViewModel) {
    val sonic = LocalSonicTheme.current
    val rules by viewModel.automationRules.collectAsStateWithLifecycle()
    val logs by viewModel.automationLogs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Rules, 1 = History, 2 = Tester
    var editingRule by remember { mutableStateOf<AutomationRuleEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("IF / ELSE Automation", style = MaterialTheme.typography.headlineMedium, color = sonic.onSurface)
                    Text("Visual zero-code message rules engine", style = MaterialTheme.typography.labelSmall, color = sonic.primary)
                }
                Button(
                    onClick = { editingRule = null; showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = sonic.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("create_automation_rule_btn")
                ) {
                    Icon(Icons.Filled.Add, null, tint = Color(0xFF04101A), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Rule", color = Color(0xFF04101A), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LiquidGlassSurface(cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Automation Engine Active", fontWeight = FontWeight.SemiBold, color = sonic.onSurface, fontSize = 14.sp)
                        Text("Allow Auto-Reply: ${if (settings.autoReplyEnabled) "ON" else "OFF (Safe)"}", color = sonic.onSurfaceMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = settings.automationEnabled,
                        onCheckedChange = { enabled -> viewModel.updateSettings { it.copy(automationEnabled = enabled) } }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedTab == 0, onClick = { selectedTab = 0 }, label = { Text("Rules (${rules.size})") })
                FilterChip(selected = selectedTab == 1, onClick = { selectedTab = 1 }, label = { Text("History (${logs.size})") })
                FilterChip(selected = selectedTab == 2, onClick = { selectedTab = 2 }, label = { Text("Rule Tester") })
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 100.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (selectedTab) {
                    0 -> {
                        if (rules.isEmpty()) {
                            item {
                                EmptyFolderCard(
                                    title = "No Automation Rules Yet",
                                    subtitle = "Tap + New Rule to build IF/ELSE workflows for OTPs, banking alerts, spam, or VIP contacts."
                                )
                            }
                        } else {
                            items(rules, key = { it.id }) { rule ->
                                val conds = remember(rule.conditionsJson) { AutomationSerializer.conditionsFromJson(rule.conditionsJson) }
                                val thenActs = remember(rule.thenActionsJson) { AutomationSerializer.actionsFromJson(rule.thenActionsJson) }
                                val elseActs = remember(rule.elseActionsJson) { AutomationSerializer.actionsFromJson(rule.elseActionsJson) }

                                LiquidGlassSurface {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(rule.name, fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                                Text(
                                                    "Priority ${rule.priority} • ${rule.logicalOperator} • Triggered ${rule.triggerCount}x",
                                                    color = sonic.onSurfaceMuted,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Switch(
                                                checked = rule.isEnabled,
                                                onCheckedChange = { enabled ->
                                                    viewModel.saveAutomationRule(rule.copy(isEnabled = enabled))
                                                }
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "IF (${rule.logicalOperator}): " + conds.joinToString { "${it.type.label} ${it.value}".trim() },
                                            color = sonic.primary,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            "THEN: " + thenActs.joinToString { "${it.type.label} ${it.value}".trim() },
                                            color = Color(0xFF10B981),
                                            fontSize = 12.sp
                                        )
                                        if (elseActs.isNotEmpty()) {
                                            Text(
                                                "ELSE: " + elseActs.joinToString { "${it.type.label} ${it.value}".trim() },
                                                color = Color(0xFFF59E0B),
                                                fontSize = 12.sp
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                            IconButton(onClick = { editingRule = rule; showCreateDialog = true }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit rule", tint = sonic.primary)
                                            }
                                            IconButton(onClick = { viewModel.deleteAutomationRule(rule.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete rule", tint = Color(0xFFEF4444))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (logs.isEmpty()) {
                            item {
                                EmptyFolderCard(
                                    title = "No Automation History",
                                    subtitle = "Every rule execution will appear here with the branch and actions taken."
                                )
                            }
                        } else {
                            item {
                                OutlinedButton(onClick = { viewModel.clearAutomationLogs() }) {
                                    Text("Clear History")
                                }
                            }
                            items(logs, key = { it.id }) { log ->
                                LiquidGlassSurface {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(log.ruleName, fontWeight = FontWeight.Bold, color = sonic.onSurface)
                                            GlassBadgeChip(text = log.branchExecuted, color = sonic.primary)
                                        }
                                        Text("${log.sender}: ${log.messageSnippet}", color = sonic.onSurfaceMuted, fontSize = 12.sp)
                                        Text("Actions: ${log.actionsSummary}", color = Color(0xFF10B981), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            RuleTesterCard(rules = rules, onRunTest = { rule, sender, body ->
                                viewModel.testAutomationRule(rule, sender, body)
                            })
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AutomationRuleEditorDialog(
            initialRule = editingRule,
            onSave = { rule ->
                viewModel.saveAutomationRule(rule)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@Composable
private fun RuleTesterCard(
    rules: List<AutomationRuleEntity>,
    onRunTest: (AutomationRuleEntity, String, String) -> AutomationOutcome
) {
    val sonic = LocalSonicTheme.current
    var sampleSender by remember { mutableStateOf("HDFCBK") }
    var sampleBody by remember { mutableStateOf("Rs. 2500 debited from your account. OTP is 492817.") }
    var selectedRuleIndex by remember { mutableIntStateOf(0) }
    var testResult by remember { mutableStateOf<AutomationOutcome?>(null) }

    LiquidGlassSurface {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, null, tint = sonic.primary)
                Spacer(Modifier.width(8.dp))
                Text("Dry-Run Rule Sandbox", style = MaterialTheme.typography.titleMedium, color = sonic.onSurface)
            }
            if (rules.isEmpty()) {
                Text("Create at least one automation rule to test it here.", color = sonic.onSurfaceMuted)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(rules.size) { idx ->
                        FilterChip(
                            selected = selectedRuleIndex == idx,
                            onClick = { selectedRuleIndex = idx },
                            label = { Text(rules[idx].name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = sampleSender,
                    onValueChange = { sampleSender = it },
                    label = { Text("Sample Sender") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sampleBody,
                    onValueChange = { sampleBody = it },
                    label = { Text("Sample Message Body") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val rule = rules.getOrNull(selectedRuleIndex) ?: return@Button
                        testResult = onRunTest(rule, sampleSender, sampleBody)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = sonic.primary),
                    modifier = Modifier.fillMaxWidth().testTag("run_rule_test_btn")
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color(0xFF04101A))
                    Spacer(Modifier.width(6.dp))
                    Text("Simulate Rule", color = Color(0xFF04101A), fontWeight = FontWeight.Bold)
                }

                testResult?.let { res ->
                    LiquidGlassSurface(cornerRadius = 14.dp, isHighlighted = res.matchedRuleIds.isNotEmpty()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (res.matchedRuleIds.isNotEmpty()) "Matched IF Branch" else "Condition False -> ELSE / No-op",
                                fontWeight = FontWeight.Bold,
                                color = if (res.matchedRuleIds.isNotEmpty()) Color(0xFF10B981) else Color(0xFFF59E0B)
                            )
                            res.logs.forEach { trace ->
                                Text(
                                    text = "${trace.ruleName} [${if (trace.matchedIfBranch) "THEN" else "ELSE"}]: " +
                                        trace.executedActions.joinToString { it.type.label },
                                    fontSize = 12.sp,
                                    color = sonic.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutomationRuleEditorDialog(
    initialRule: AutomationRuleEntity?,
    onSave: (AutomationRuleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialRule?.name ?: "") }
    var priorityText by remember { mutableStateOf((initialRule?.priority ?: 10).toString()) }
    var logicalOp by remember { mutableStateOf(initialRule?.logicalOperator ?: "AND") }

    val conditions = remember {
        mutableStateListOf<AutomationCondition>().apply {
            val loaded = initialRule?.let { AutomationSerializer.conditionsFromJson(it.conditionsJson) }.orEmpty()
            if (loaded.isEmpty()) add(AutomationCondition(ConditionType.CONTAINS, "")) else addAll(loaded)
        }
    }
    val thenActions = remember {
        mutableStateListOf<AutomationAction>().apply {
            val loaded = initialRule?.let { AutomationSerializer.actionsFromJson(it.thenActionsJson) }.orEmpty()
            if (loaded.isEmpty()) add(AutomationAction(ActionType.MARK_IMPORTANT, "")) else addAll(loaded)
        }
    }
    val elseActions = remember {
        mutableStateListOf<AutomationAction>().apply {
            val loaded = initialRule?.let { AutomationSerializer.actionsFromJson(it.elseActionsJson) }.orEmpty()
            addAll(loaded)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialRule == null) "Create Automation Rule" else "Edit Rule") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(420.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Rule Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rule_name_input")
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = priorityText,
                            onValueChange = { priorityText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Priority") },
                            singleLine = true,
                            modifier = Modifier.width(100.dp)
                        )
                        FilterChip(selected = logicalOp == "AND", onClick = { logicalOp = "AND" }, label = { Text("AND") })
                        FilterChip(selected = logicalOp == "OR", onClick = { logicalOp = "OR" }, label = { Text("OR") })
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("IF Conditions", fontWeight = FontWeight.Bold)
                        TextButton(onClick = { conditions.add(AutomationCondition(ConditionType.CONTAINS, "")) }) {
                            Text("+ Condition")
                        }
                    }
                }

                items(conditions.size) { idx ->
                    val cond = conditions[idx]
                    Column {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(ConditionType.entries) { cType ->
                                FilterChip(
                                    selected = cond.type == cType,
                                    onClick = { conditions[idx] = cond.copy(type = cType) },
                                    label = { Text(cType.label, fontSize = 10.sp) }
                                )
                            }
                        }
                        if (cond.type.requiresValue) {
                            OutlinedTextField(
                                value = cond.value,
                                onValueChange = { conditions[idx] = cond.copy(value = it) },
                                label = { Text("Condition value") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("THEN Actions", fontWeight = FontWeight.Bold)
                        TextButton(onClick = { thenActions.add(AutomationAction(ActionType.SILENCE_NOTIFICATION, "")) }) {
                            Text("+ Action")
                        }
                    }
                }

                items(thenActions.size) { idx ->
                    val act = thenActions[idx]
                    Column {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(ActionType.entries) { aType ->
                                FilterChip(
                                    selected = act.type == aType,
                                    onClick = { thenActions[idx] = act.copy(type = aType) },
                                    label = { Text(aType.label, fontSize = 10.sp) }
                                )
                            }
                        }
                        if (act.type.requiresValue) {
                            OutlinedTextField(
                                value = act.value,
                                onValueChange = { thenActions[idx] = act.copy(value = it) },
                                label = { Text("Action value (e.g., categoryId, text)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ELSE Actions (Optional)", fontWeight = FontWeight.Bold)
                        TextButton(onClick = { elseActions.add(AutomationAction(ActionType.TRIGGER_NOTIFICATION, "")) }) {
                            Text("+ Else Action")
                        }
                    }
                }

                items(elseActions.size) { idx ->
                    val act = elseActions[idx]
                    Column {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(ActionType.entries) { aType ->
                                FilterChip(
                                    selected = act.type == aType,
                                    onClick = { elseActions[idx] = act.copy(type = aType) },
                                    label = { Text(aType.label, fontSize = 10.sp) }
                                )
                            }
                        }
                        if (act.type.requiresValue) {
                            OutlinedTextField(
                                value = act.value,
                                onValueChange = { elseActions[idx] = act.copy(value = it) },
                                label = { Text("Else action value") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanName = name.trim().ifBlank { "Custom Rule" }
                onSave(
                    AutomationRuleEntity(
                        id = initialRule?.id ?: 0L,
                        name = cleanName,
                        isEnabled = initialRule?.isEnabled ?: true,
                        priority = priorityText.toIntOrNull() ?: 10,
                        logicalOperator = logicalOp,
                        conditionsJson = AutomationSerializer.conditionsToJson(conditions),
                        thenActionsJson = AutomationSerializer.actionsToJson(thenActions),
                        elseActionsJson = AutomationSerializer.actionsToJson(elseActions),
                        triggerCount = initialRule?.triggerCount ?: 0,
                        lastTriggeredAt = initialRule?.lastTriggeredAt
                    )
                )
            }) {
                Text("Save Rule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
