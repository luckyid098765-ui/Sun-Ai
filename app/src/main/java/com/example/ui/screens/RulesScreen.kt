package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BlockRuleEntity
import com.example.i18n.SunLocalizedStrings
import com.example.model.RuleCategory
import com.example.model.RuleType
import com.example.ui.theme.GuardianMint
import com.example.ui.theme.SolarAmber

@Composable
fun RulesScreen(
    strings: SunLocalizedStrings,
    rules: List<BlockRuleEntity>,
    onAddRule: (String, RuleType, RuleCategory) -> Unit,
    onToggleRule: (Int, Boolean) -> Unit,
    onDeleteRule: (Int) -> Unit,
    contentPadding: PaddingValues
) {
    var selectedType by remember { mutableStateOf(RuleType.BLOCKED_DOMAIN) }
    var filterText by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(rules, selectedType, filterText) {
        rules.filter { entity ->
            entity.ruleType == selectedType.value &&
                (filterText.isBlank() || entity.pattern.contains(filterText.trim(), ignoreCase = true))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.rulesTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.rulesSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == RuleType.BLOCKED_DOMAIN,
                        onClick = { selectedType = RuleType.BLOCKED_DOMAIN },
                        label = { Text(strings.ruleTabDomains) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("rule_tab_domains")
                    )
                    FilterChip(
                        selected = selectedType == RuleType.BLOCKED_KEYWORD,
                        onClick = { selectedType = RuleType.BLOCKED_KEYWORD },
                        label = { Text(strings.ruleTabKeywords) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("rule_tab_keywords")
                    )
                    FilterChip(
                        selected = selectedType == RuleType.ALLOW_DOMAIN,
                        onClick = { selectedType = RuleType.ALLOW_DOMAIN },
                        label = { Text(strings.ruleTabAllow) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("rule_tab_allow")
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    placeholder = { Text(strings.addRulePlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rule_filter_input")
                )
            }

            items(filtered, key = { it.id }) { rule ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = when (RuleType.fromValue(rule.ruleType)) {
                                RuleType.BLOCKED_DOMAIN -> Icons.Filled.Language
                                RuleType.BLOCKED_KEYWORD -> Icons.Filled.Lock
                                RuleType.ALLOW_DOMAIN -> Icons.Filled.VerifiedUser
                            },
                            contentDescription = null,
                            tint = if (rule.ruleType == RuleType.ALLOW_DOMAIN.value) GuardianMint else SolarAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.pattern,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rule.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (rule.isSystemRule) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = strings.systemRuleTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (!rule.isSystemRule) {
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete rule",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { onToggleRule(rule.id, it) },
                            modifier = Modifier.testTag("rule_switch_${rule.id}")
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                )
                .testTag("add_rule_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = strings.addRule)
        }
    }

    if (showAddDialog) {
        var newPattern by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addRule) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (selectedType) {
                            RuleType.BLOCKED_DOMAIN -> strings.ruleTabDomains
                            RuleType.BLOCKED_KEYWORD -> strings.ruleTabKeywords
                            RuleType.ALLOW_DOMAIN -> strings.ruleTabAllow
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedTextField(
                        value = newPattern,
                        onValueChange = { newPattern = it },
                        placeholder = { Text(strings.addRulePlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_rule_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val category = when (selectedType) {
                            RuleType.ALLOW_DOMAIN -> RuleCategory.SAFE
                            RuleType.BLOCKED_KEYWORD -> RuleCategory.SEARCH
                            RuleType.BLOCKED_DOMAIN -> RuleCategory.CUSTOM
                        }
                        onAddRule(newPattern, selectedType, category)
                        showAddDialog = false
                    },
                    enabled = newPattern.isNotBlank(),
                    modifier = Modifier.testTag("save_rule_button")
                ) {
                    Text(strings.saveRule)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
