package com.example.feature.hisab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.BudgetSummary
import com.example.core.financialengine.GoalAllocationRequest
import com.example.core.financialengine.SavingsGoalSummary
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors

@Composable
fun SavingsSection(
    goals: List<SavingsGoalSummary>,
    accounts: List<AccountSummary>,
    defaultCurrency: String,
    onCreateGoal: (name: String, targetMinor: Long, currencyCode: String) -> Unit,
    onRecordAllocation: (GoalAllocationRequest) -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var allocationTarget by remember { mutableStateOf<Pair<SavingsGoalSummary, String>?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.virtualReservationNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("savings_add_goal_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.addSavingsGoal)
            }
        }

        if (goals.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Savings,
                title = strings.noGoalsYet,
                subtitle = strings.noGoalsHint
            )
        } else {
            goals.forEach { summary ->
                val cur = summary.goal.currencyCode
                HisabCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = summary.goal.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = "${(summary.progressFraction * 100).toInt()}%",
                            containerColor = ext.incomeContainer,
                            contentColor = ext.income
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { summary.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp),
                        color = ext.income,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(strings.allocatedLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(summary.allocatedMinor, cur, color = ext.income, fontSize = 15.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(strings.targetLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(summary.goal.targetMinor, cur, fontSize = 15.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { allocationTarget = summary to "ALLOCATE" },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.allocateMoney, style = MaterialTheme.typography.labelMedium)
                        }
                        if (summary.allocatedMinor > 0L) {
                            OutlinedButton(
                                onClick = { allocationTarget = summary to "RELEASE" },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.releaseReservation, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var targetText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.addSavingsGoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.goalNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it },
                        label = { Text("${strings.targetAmountLabel} ($defaultCurrency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val minor = MoneyFormatter.parseToMinor(targetText)
                        if (name.isNotBlank() && minor != null) {
                            onCreateGoal(name, minor, defaultCurrency)
                            showCreateDialog = false
                        }
                    }
                ) { Text(strings.saveAction) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancelAction) }
            }
        )
    }

    allocationTarget?.let { (goalSummary, allocType) ->
        val matchingAccounts = accounts.filter { it.account.currencyCode == goalSummary.goal.currencyCode }
        if (matchingAccounts.isNotEmpty()) {
            GoalAllocationDialog(
                goal = goalSummary,
                allocationType = allocType,
                accounts = matchingAccounts,
                onDismiss = { allocationTarget = null },
                onSubmit = { accountId, amountMinor ->
                    onRecordAllocation(
                        GoalAllocationRequest(
                            goalId = goalSummary.goal.id,
                            accountId = accountId,
                            amountMinor = amountMinor,
                            allocationType = allocType
                        )
                    )
                    allocationTarget = null
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalAllocationDialog(
    goal: SavingsGoalSummary,
    allocationType: String,
    accounts: List<AccountSummary>,
    onDismiss: () -> Unit,
    onSubmit: (accountId: String, amountMinor: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedAccountId by remember { mutableStateOf(accounts.first().account.id) }
    var amountText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (allocationType == "ALLOCATE") "${strings.allocateMoney} · ${goal.goal.name}"
                else "${strings.releaseReservation} · ${goal.goal.name}"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.virtualReservationNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("${strings.amountLabel} (${goal.goal.currencyCode})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(strings.accountLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.account.id,
                            onClick = { selectedAccountId = acc.account.id },
                            label = { Text(acc.account.name) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = MoneyFormatter.parseToMinor(amountText)
                    if (minor != null) onSubmit(selectedAccountId, minor)
                }
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetsSection(
    budgets: List<BudgetSummary>,
    expenseCategories: List<CategoryEntity>,
    defaultCurrency: String,
    onAddBudget: (categoryId: String, amountMinor: Long, currencyCode: String) -> Unit,
    onDeleteBudget: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            FilledTonalButton(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("budgets_add_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.addBudget)
            }
        }

        if (budgets.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.PieChart,
                title = strings.noBudgetsYet,
                subtitle = strings.noBudgetsHint
            )
        } else {
            budgets.forEach { summary ->
                val cur = summary.budget.currencyCode
                val catName = localizedCategoryName(summary.categoryId, summary.categoryId)
                HisabCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(catName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (summary.isOverBudget) {
                                Text(strings.overBudgetLabel, style = MaterialTheme.typography.labelSmall, color = ext.expense)
                            }
                        }
                        IconButton(onClick = { onDeleteBudget(summary.budget.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete budget", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { summary.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp),
                        color = if (summary.isOverBudget) ext.expense else ext.income,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(strings.spentLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(summary.spentMinor, cur, color = if (summary.isOverBudget) ext.expense else MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(strings.remainingLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(summary.remainingMinor, cur, color = if (summary.remainingMinor < 0) ext.expense else ext.income, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && expenseCategories.isNotEmpty()) {
        var selectedCatId by remember { mutableStateOf(expenseCategories.first().id) }
        var limitText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addBudget) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.categoryLabel, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        expenseCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(localizedCategoryName(cat.id, cat.name)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text("${strings.monthlyLimitLabel} ($defaultCurrency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val minor = MoneyFormatter.parseToMinor(limitText)
                        if (minor != null) {
                            onAddBudget(selectedCatId, minor, defaultCurrency)
                            showAddDialog = false
                        }
                    }
                ) { Text(strings.saveAction) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(strings.cancelAction) }
            }
        )
    }
}
