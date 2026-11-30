package com.example.feature.hisab

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CategoryEntity
import com.example.core.database.GoalAllocationEntity
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.BudgetSummary
import com.example.core.financialengine.EditGoalAllocationRequest
import com.example.core.financialengine.GoalAllocationRequest
import com.example.core.financialengine.SavingsGoalSummary
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors
import java.util.Locale

@Composable
fun GoalsAndBudgetsScreen(
    goals: List<SavingsGoalSummary>,
    budgets: List<BudgetSummary>,
    accounts: List<AccountSummary>,
    expenseCategories: List<CategoryEntity>,
    defaultCurrency: String,
    onBack: () -> Unit,
    onCreateGoal: (name: String, targetMinor: Long, currencyCode: String) -> Unit,
    onUpdateGoal: (goalId: String, name: String, targetMinor: Long) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onRecordAllocation: (GoalAllocationRequest) -> Unit,
    onUpdateAllocation: (EditGoalAllocationRequest) -> Unit,
    onDeleteAllocation: (String) -> Unit,
    onAddBudget: (categoryId: String, amountMinor: Long, currencyCode: String) -> Unit,
    onUpdateBudget: (budgetId: String, categoryId: String, amountMinor: Long) -> Unit,
    onDeleteBudget: (String) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("goals_budgets_back")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.cancelAction)
                }
                Text(
                    text = strings.goalsAndBudgetsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text(strings.tabSavings) },
                    modifier = Modifier.testTag("goals_tab_savings")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text(strings.tabBudgets) },
                    modifier = Modifier.testTag("goals_tab_budgets")
                )
            }
        }

        item {
            if (selectedTab == 0) {
                SavingsSection(
                    goals = goals,
                    accounts = accounts,
                    defaultCurrency = defaultCurrency,
                    onCreateGoal = onCreateGoal,
                    onUpdateGoal = onUpdateGoal,
                    onDeleteGoal = onDeleteGoal,
                    onRecordAllocation = onRecordAllocation,
                    onUpdateAllocation = onUpdateAllocation,
                    onDeleteAllocation = onDeleteAllocation
                )
            } else {
                BudgetsSection(
                    budgets = budgets,
                    expenseCategories = expenseCategories,
                    defaultCurrency = defaultCurrency,
                    onAddBudget = onAddBudget,
                    onUpdateBudget = onUpdateBudget,
                    onDeleteBudget = onDeleteBudget
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun SavingsSection(
    goals: List<SavingsGoalSummary>,
    accounts: List<AccountSummary>,
    defaultCurrency: String,
    onCreateGoal: (name: String, targetMinor: Long, currencyCode: String) -> Unit,
    onUpdateGoal: (goalId: String, name: String, targetMinor: Long) -> Unit = { _, _, _ -> },
    onDeleteGoal: (String) -> Unit = {},
    onRecordAllocation: (GoalAllocationRequest) -> Unit,
    onUpdateAllocation: (EditGoalAllocationRequest) -> Unit = {},
    onDeleteAllocation: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var editGoalTarget by remember { mutableStateOf<SavingsGoalSummary?>(null) }
    var deleteGoalTarget by remember { mutableStateOf<SavingsGoalSummary?>(null) }
    var allocationTarget by remember { mutableStateOf<Pair<SavingsGoalSummary, String>?>(null) }
    var editAllocTarget by remember { mutableStateOf<Pair<SavingsGoalSummary, GoalAllocationEntity>?>(null) }
    var deleteAllocTarget by remember { mutableStateOf<GoalAllocationEntity?>(null) }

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
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(
                                text = "${(summary.progressFraction * 100).toInt()}%",
                                containerColor = ext.incomeContainer,
                                contentColor = ext.income
                            )
                            IconButton(
                                onClick = { editGoalTarget = summary },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("goal_edit_${summary.goal.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = strings.editGoal,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { deleteGoalTarget = summary },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("goal_delete_${summary.goal.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.deleteAction,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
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

                    if (summary.allocations.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.goalHistoryLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            summary.allocations.forEach { alloc ->
                                val isAlloc = alloc.allocationType == "ALLOCATE"
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            MoneyText(
                                                amountMinor = if (isAlloc) alloc.amountMinor else -alloc.amountMinor,
                                                currencyCode = cur,
                                                showSign = true,
                                                color = if (isAlloc) ext.income else ext.expense,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                text = MoneyFormatter.formatDate(alloc.createdAt, isUrdu),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { editAllocTarget = summary to alloc },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = strings.editAllocationTitle,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { deleteAllocTarget = alloc },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = strings.deleteAction,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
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

    editGoalTarget?.let { target ->
        var name by remember(target.goal.id) { mutableStateOf(target.goal.name) }
        var targetText by remember(target.goal.id) { mutableStateOf(formatMinor(target.goal.targetMinor)) }
        AlertDialog(
            onDismissRequest = { editGoalTarget = null },
            title = { Text(strings.editGoal) },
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
                        label = { Text("${strings.targetAmountLabel} (${target.goal.currencyCode})") },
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
                            onUpdateGoal(target.goal.id, name.trim(), minor)
                            editGoalTarget = null
                        }
                    }
                ) { Text(strings.saveAction) }
            },
            dismissButton = {
                TextButton(onClick = { editGoalTarget = null }) { Text(strings.cancelAction) }
            }
        )
    }

    deleteGoalTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteGoalTarget = null },
            title = { Text(strings.deleteGoalConfirmTitle) },
            text = { Text(strings.deleteGoalConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGoal(target.goal.id)
                        deleteGoalTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text(strings.deleteAction) }
            },
            dismissButton = {
                TextButton(onClick = { deleteGoalTarget = null }) { Text(strings.cancelAction) }
            }
        )
    }

    allocationTarget?.let { (goalSummary, allocType) ->
        val matchingAccounts = accounts.filter { it.account.currencyCode == goalSummary.goal.currencyCode }
            .ifEmpty { accounts }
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

    editAllocTarget?.let { (goalSummary, alloc) ->
        val matchingAccounts = accounts.filter { it.account.currencyCode == goalSummary.goal.currencyCode }
            .ifEmpty { accounts }
        if (matchingAccounts.isNotEmpty()) {
            var amountText by remember(alloc.id) { mutableStateOf(formatMinor(alloc.amountMinor)) }
            var selectedAccountId by remember(alloc.id) {
                mutableStateOf(
                    matchingAccounts.firstOrNull { it.account.id == alloc.accountId }?.account?.id
                        ?: matchingAccounts.first().account.id
                )
            }
            AlertDialog(
                onDismissRequest = { editAllocTarget = null },
                title = { Text(strings.editAllocationTitle) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("${strings.amountLabel} (${goalSummary.goal.currencyCode})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            matchingAccounts.forEach { acc ->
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
                            if (minor != null) {
                                onUpdateAllocation(
                                    EditGoalAllocationRequest(
                                        allocationId = alloc.id,
                                        accountId = selectedAccountId,
                                        amountMinor = minor,
                                        allocationType = alloc.allocationType,
                                        note = alloc.note
                                    )
                                )
                                editAllocTarget = null
                            }
                        }
                    ) { Text(strings.saveAction) }
                },
                dismissButton = {
                    TextButton(onClick = { editAllocTarget = null }) { Text(strings.cancelAction) }
                }
            )
        }
    }

    deleteAllocTarget?.let { alloc ->
        AlertDialog(
            onDismissRequest = { deleteAllocTarget = null },
            title = { Text(strings.deleteAllocationConfirmTitle) },
            text = { Text(strings.deleteEntryConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllocation(alloc.id)
                        deleteAllocTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text(strings.deleteAction) }
            },
            dismissButton = {
                TextButton(onClick = { deleteAllocTarget = null }) { Text(strings.cancelAction) }
            }
        )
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
    onUpdateBudget: (budgetId: String, categoryId: String, amountMinor: Long) -> Unit = { _, _, _ -> },
    onDeleteBudget: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editBudgetTarget by remember { mutableStateOf<BudgetSummary?>(null) }
    var deleteBudgetTarget by remember { mutableStateOf<BudgetSummary?>(null) }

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
                        Row {
                            IconButton(onClick = { editBudgetTarget = summary }) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.editBudget, tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { deleteBudgetTarget = summary }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteAction, tint = MaterialTheme.colorScheme.error)
                            }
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

    editBudgetTarget?.let { target ->
        var selectedCatId by remember(target.budget.id) { mutableStateOf(target.categoryId) }
        var limitText by remember(target.budget.id) { mutableStateOf(formatMinor(target.budget.amountMinor)) }
        AlertDialog(
            onDismissRequest = { editBudgetTarget = null },
            title = { Text(strings.editBudget) },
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
                        label = { Text("${strings.monthlyLimitLabel} (${target.budget.currencyCode})") },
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
                            onUpdateBudget(target.budget.id, selectedCatId, minor)
                            editBudgetTarget = null
                        }
                    }
                ) { Text(strings.saveAction) }
            },
            dismissButton = {
                TextButton(onClick = { editBudgetTarget = null }) { Text(strings.cancelAction) }
            }
        )
    }

    deleteBudgetTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteBudgetTarget = null },
            title = { Text(strings.deleteBudgetConfirmTitle) },
            text = { Text(strings.deleteBudgetConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBudget(target.budget.id)
                        deleteBudgetTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text(strings.deleteAction) }
            },
            dismissButton = {
                TextButton(onClick = { deleteBudgetTarget = null }) { Text(strings.cancelAction) }
            }
        )
    }
}

private fun formatMinor(minor: Long): String {
    return if (minor % 100L == 0L) (minor / 100L).toString()
    else String.format(Locale.US, "%.2f", minor / 100.0)
}
