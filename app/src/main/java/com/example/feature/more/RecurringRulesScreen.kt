package com.example.feature.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CategoryEntity
import com.example.core.database.RecurringRuleEntity
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.RecurringRuleRequest
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors

@Composable
fun RecurringRulesScreen(
    rules: List<RecurringRuleEntity>,
    accounts: List<AccountSummary>,
    categories: List<CategoryEntity>,
    onCreateRule: (RecurringRuleRequest) -> Unit,
    onToggleActive: (id: String, active: Boolean) -> Unit,
    onDeleteRule: (String) -> Unit,
    onRunDueNow: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    val accountMap = remember(accounts) { accounts.associateBy { it.account.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("recurring_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = strings.recurringTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    enabled = accounts.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("recurring_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.addRecurringRule)
                }
            }
        }

        if (rules.isNotEmpty()) {
            item {
                OutlinedButton(
                    onClick = onRunDueNow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("recurring_run_due")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.runDueNow)
                }
            }
        }

        if (rules.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Repeat,
                    title = strings.noRecurringYet,
                    subtitle = strings.noRecurringHint
                )
            }
        } else {
            items(rules, key = { it.id }) { rule ->
                val account = accountMap[rule.accountId]?.account
                val currency = account?.currencyCode ?: "PKR"
                val isIncome = rule.type == "INCOME"
                val freqLabel = when (rule.frequency) {
                    "DAILY" -> strings.freqDaily
                    "WEEKLY" -> strings.freqWeekly
                    else -> strings.freqMonthly
                }
                HisabCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = rule.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                StatusPill(
                                    text = freqLabel,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (!rule.isActive) {
                                    StatusPill(
                                        text = strings.pausedStatus,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "${account?.name.orEmpty()} · ${strings.nextDueDateLabel}: ${
                                    MoneyFormatter.formatDate(rule.nextDate, isUrdu)
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                amountMinor = if (isIncome) rule.amountMinor else -rule.amountMinor,
                                currencyCode = currency,
                                showSign = true,
                                fontSize = 15.sp,
                                color = if (isIncome) ext.income else ext.expense
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = rule.isActive,
                                onCheckedChange = { onToggleActive(rule.id, it) }
                            )
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && accounts.isNotEmpty()) {
        AddRecurringRuleDialog(
            accounts = accounts,
            categories = categories,
            onDismiss = { showAddDialog = false },
            onConfirm = { req ->
                onCreateRule(req)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRecurringRuleDialog(
    accounts: List<AccountSummary>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (RecurringRuleRequest) -> Unit
) {
    val strings = LocalAppStrings.current
    var type by remember { mutableStateOf("EXPENSE") }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(accounts.first().account.id) }
    val filteredCats = remember(type, categories) { categories.filter { it.type == type } }
    var selectedCategoryId by remember(type, filteredCats) {
        mutableStateOf(filteredCats.firstOrNull()?.id)
    }
    var frequency by remember { mutableStateOf("MONTHLY") }
    var startDaysText by remember { mutableStateOf("0") }

    val selectedAcc = accounts.firstOrNull { it.account.id == selectedAccountId } ?: accounts.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addRecurringRule) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == "EXPENSE",
                        onClick = { type = "EXPENSE" },
                        label = { Text(strings.addExpense) }
                    )
                    FilterChip(
                        selected = type == "INCOME",
                        onClick = { type = "INCOME" },
                        label = { Text(strings.addIncome) }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.reminderTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("${strings.amountLabel} (${selectedAcc.account.currencyCode})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_amount_input")
                )
                Text(strings.accountLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.account.id,
                            onClick = { selectedAccountId = acc.account.id },
                            label = { Text("${acc.account.name} (${acc.account.currencyCode})") }
                        )
                    }
                }
                if (filteredCats.isNotEmpty()) {
                    Text(strings.categoryLabel, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredCats.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(localizedCategoryName(cat.id, cat.name)) }
                            )
                        }
                    }
                }
                Text(strings.frequencyLabel, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "DAILY" to strings.freqDaily,
                        "WEEKLY" to strings.freqWeekly,
                        "MONTHLY" to strings.freqMonthly
                    ).forEach { (freq, label) ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = startDaysText,
                    onValueChange = { startDaysText = it.filter(Char::isDigit) },
                    label = { Text(strings.dueInDaysLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = MoneyFormatter.parseToMinor(amountText)
                    if (title.isNotBlank() && minor != null) {
                        val days = startDaysText.toLongOrNull() ?: 0L
                        val nextDue = System.currentTimeMillis() + days * 24L * 60L * 60L * 1000L
                        onConfirm(
                            RecurringRuleRequest(
                                type = type,
                                title = title,
                                amountMinor = minor,
                                accountId = selectedAccountId,
                                categoryId = selectedCategoryId,
                                frequency = frequency,
                                nextDate = nextDue
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("recurring_save_button")
            ) {
                Text(strings.saveAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}
