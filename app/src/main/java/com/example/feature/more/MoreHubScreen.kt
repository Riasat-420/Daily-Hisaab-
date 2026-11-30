package com.example.feature.more

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.database.AuditLogEntity
import com.example.core.database.BackupRecordEntity
import com.example.core.database.CategoryEntity
import com.example.core.database.SyncQueueEntity
import com.example.core.datastore.UserPrefsState
import com.example.core.designsystem.HisabCard
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.BudgetSummary
import com.example.core.financialengine.EditAccountRequest
import com.example.core.financialengine.EditGoalAllocationRequest
import com.example.core.financialengine.FinancialReportSummary
import com.example.core.financialengine.GoalAllocationRequest
import com.example.core.financialengine.SavingsGoalSummary
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.localization.LocalAppStrings
import com.example.feature.accounts.AccountsScreen
import com.example.feature.hisab.GoalsAndBudgetsScreen

enum class MoreSubScreen {
    HUB, ACCOUNTS, GOALS_BUDGETS, REPORTS, AUDIT, BACKUP, SETTINGS
}

@Composable
fun MoreHubScreen(
    activeSubScreen: MoreSubScreen,
    onNavigateSubScreen: (MoreSubScreen) -> Unit,
    prefs: UserPrefsState,
    report: FinancialReportSummary,
    accounts: List<AccountSummary>,
    archivedAccounts: List<AccountSummary>,
    selectedAccountId: String?,
    onSelectAccount: (String?) -> Unit,
    transactions: List<TransactionWithDetails>,
    categories: List<CategoryEntity>,
    savingsGoals: List<SavingsGoalSummary>,
    budgets: List<BudgetSummary>,
    auditLogs: List<AuditLogEntity>,
    syncQueue: List<SyncQueueEntity>,
    backupRecords: List<BackupRecordEntity>,
    cloudSyncBridge: CloudSyncUiBridge,
    onCreateAccount: (name: String, subtype: String, currency: String, openingMinor: Long) -> Unit,
    onUpdateAccount: (EditAccountRequest) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onSetAccountArchived: (String, Boolean) -> Unit,
    onEditTransaction: (TransactionWithDetails) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onCreateGoal: (name: String, targetMinor: Long, currencyCode: String) -> Unit,
    onUpdateGoal: (goalId: String, name: String, targetMinor: Long) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onRecordAllocation: (GoalAllocationRequest) -> Unit,
    onUpdateAllocation: (EditGoalAllocationRequest) -> Unit,
    onDeleteAllocation: (String) -> Unit,
    onAddBudget: (categoryId: String, amountMinor: Long, currencyCode: String) -> Unit,
    onUpdateBudget: (budgetId: String, categoryId: String, amountMinor: Long) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onExportBackup: (Uri, String?) -> Unit,
    onRestoreBackup: (Uri, String?) -> Unit,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onUserNameChange: (String) -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onResetAccountData: () -> Unit,
    onDeleteUserAccount: () -> Unit
) {
    if (activeSubScreen != MoreSubScreen.HUB) {
        BackHandler {
            if (activeSubScreen == MoreSubScreen.ACCOUNTS && selectedAccountId != null) {
                onSelectAccount(null)
            } else {
                onNavigateSubScreen(MoreSubScreen.HUB)
            }
        }
    }

    when (activeSubScreen) {
        MoreSubScreen.ACCOUNTS -> AccountsScreen(
            accounts = accounts,
            archivedAccounts = archivedAccounts,
            transactions = transactions,
            selectedAccountId = selectedAccountId,
            defaultCurrency = prefs.currencyCode,
            onBack = {
                onSelectAccount(null)
                onNavigateSubScreen(MoreSubScreen.HUB)
            },
            onSelectAccount = onSelectAccount,
            onCreateAccount = onCreateAccount,
            onUpdateAccount = onUpdateAccount,
            onDeleteAccount = onDeleteAccount,
            onSetAccountArchived = onSetAccountArchived,
            onEditTransaction = onEditTransaction,
            onDeleteTransaction = onDeleteTransaction
        )
        MoreSubScreen.GOALS_BUDGETS -> GoalsAndBudgetsScreen(
            goals = savingsGoals,
            budgets = budgets,
            accounts = accounts,
            expenseCategories = categories.filter { it.type == "EXPENSE" },
            defaultCurrency = prefs.currencyCode,
            onBack = { onNavigateSubScreen(MoreSubScreen.HUB) },
            onCreateGoal = onCreateGoal,
            onUpdateGoal = onUpdateGoal,
            onDeleteGoal = onDeleteGoal,
            onRecordAllocation = onRecordAllocation,
            onUpdateAllocation = onUpdateAllocation,
            onDeleteAllocation = onDeleteAllocation,
            onAddBudget = onAddBudget,
            onUpdateBudget = onUpdateBudget,
            onDeleteBudget = onDeleteBudget
        )
        MoreSubScreen.REPORTS -> ReportsScreen(
            report = report,
            onBack = { onNavigateSubScreen(MoreSubScreen.HUB) }
        )
        MoreSubScreen.AUDIT -> AuditLogScreen(
            auditLogs = auditLogs,
            syncQueue = syncQueue,
            defaultCurrency = prefs.currencyCode,
            onBack = { onNavigateSubScreen(MoreSubScreen.HUB) }
        )
        MoreSubScreen.BACKUP -> BackupScreen(
            backupRecords = backupRecords,
            cloudSyncBridge = cloudSyncBridge,
            onExportBackup = onExportBackup,
            onRestoreBackup = onRestoreBackup,
            onBack = { onNavigateSubScreen(MoreSubScreen.HUB) }
        )
        MoreSubScreen.SETTINGS -> SettingsScreen(
            prefs = prefs,
            cloudSyncBridge = cloudSyncBridge,
            pendingSyncCount = syncQueue.count { it.syncStatus != "SYNCED" },
            onLanguageChange = onLanguageChange,
            onThemeChange = onThemeChange,
            onCurrencyChange = onCurrencyChange,
            onUserNameChange = onUserNameChange,
            onEnablePin = onEnablePin,
            onDisablePin = onDisablePin,
            onBack = { onNavigateSubScreen(MoreSubScreen.HUB) }
        )
        MoreSubScreen.HUB -> {
            val strings = LocalAppStrings.current
            var showResetDialog by remember { mutableStateOf(false) }
            var showDeleteAccountDialog by remember { mutableStateOf(false) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = strings.profileSettingsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                item {
                    CloudStatusCompactBanner(
                        bridge = cloudSyncBridge,
                        onClick = { onNavigateSubScreen(MoreSubScreen.BACKUP) }
                    )
                }
                item {
                    MoreMenuRow(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = strings.accountsTitle,
                        subtitle = strings.accountsMenuSubtitle,
                        tag = "profile_accounts",
                        onClick = {
                            onSelectAccount(null)
                            onNavigateSubScreen(MoreSubScreen.ACCOUNTS)
                        }
                    )
                }
                item {
                    MoreMenuRow(
                        icon = Icons.Rounded.Savings,
                        title = strings.goalsAndBudgetsTitle,
                        subtitle = strings.goalsAndBudgetsSubtitle,
                        tag = "profile_goals_budgets",
                        onClick = { onNavigateSubScreen(MoreSubScreen.GOALS_BUDGETS) }
                    )
                }
                item {
                    MoreMenuRow(
                        icon = Icons.Rounded.BarChart,
                        title = strings.reportsTitle,
                        subtitle = strings.reportsSubtitle,
                        tag = "more_reports",
                        onClick = { onNavigateSubScreen(MoreSubScreen.REPORTS) }
                    )
                }
                item {
                    MoreMenuRow(
                        icon = Icons.Rounded.Backup,
                        title = strings.backupTitle,
                        subtitle = strings.backupSubtitle,
                        tag = "more_backup",
                        onClick = { onNavigateSubScreen(MoreSubScreen.BACKUP) }
                    )
                }
                item {
                    MoreMenuRow(
                        icon = Icons.Rounded.History,
                        title = strings.auditTitle,
                        subtitle = strings.auditSubtitle,
                        tag = "more_audit",
                        onClick = { onNavigateSubScreen(MoreSubScreen.AUDIT) }
                    )
                }
                item {
                    MoreMenuRow(
                        icon = Icons.Rounded.Settings,
                        title = strings.settingsTitle,
                        subtitle = strings.settingsSubtitle,
                        tag = "more_settings",
                        onClick = { onNavigateSubScreen(MoreSubScreen.SETTINGS) }
                    )
                }

                // Danger Zone: Reset Account Data & Delete Account (Red Buttons with Typed Confirmation)
                item {
                    Spacer(Modifier.height(6.dp))
                    HisabCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = strings.dangerZoneTitle,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = strings.dangerZoneTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = strings.dangerZoneSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = { showResetDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("danger_reset_data_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.resetAccountDataAction, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(Modifier.height(10.dp))

                        Button(
                            onClick = { showDeleteAccountDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("danger_delete_account_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.deleteUserAccountAction, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }

            if (showResetDialog) {
                TypedDangerConfirmDialog(
                    title = strings.resetAccountDataTitle,
                    body = strings.resetAccountDataBody,
                    requiredKeyword = "RESET",
                    hint = strings.resetConfirmWordHint,
                    confirmLabel = strings.resetAccountDataAction,
                    inputTag = "reset_confirm_input",
                    confirmTag = "reset_confirm_submit",
                    onDismiss = { showResetDialog = false },
                    onConfirm = {
                        showResetDialog = false
                        onResetAccountData()
                    }
                )
            }

            if (showDeleteAccountDialog) {
                TypedDangerConfirmDialog(
                    title = strings.deleteUserAccountTitle,
                    body = strings.deleteUserAccountBody,
                    requiredKeyword = "DELETE",
                    hint = strings.deleteConfirmWordHint,
                    confirmLabel = strings.deleteUserAccountAction,
                    inputTag = "delete_account_confirm_input",
                    confirmTag = "delete_account_confirm_submit",
                    onDismiss = { showDeleteAccountDialog = false },
                    onConfirm = {
                        showDeleteAccountDialog = false
                        onDeleteUserAccount()
                    }
                )
            }
        }
    }
}

@Composable
private fun TypedDangerConfirmDialog(
    title: String,
    body: String,
    requiredKeyword: String,
    hint: String,
    confirmLabel: String,
    inputTag: String,
    confirmTag: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val strings = LocalAppStrings.current
    var typedValue by remember { mutableStateOf("") }
    val isMatch = typedValue.trim().equals(requiredKeyword, ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = body, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = typedValue,
                    onValueChange = { typedValue = it },
                    label = { Text(hint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(inputTag)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = isMatch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag(confirmTag)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    HisabCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
