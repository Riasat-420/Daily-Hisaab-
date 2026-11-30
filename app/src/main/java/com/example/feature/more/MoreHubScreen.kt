package com.example.feature.more

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.database.AuditLogEntity
import com.example.core.database.BackupRecordEntity
import com.example.core.database.CategoryEntity
import com.example.core.database.RecurringRuleEntity
import com.example.core.database.ReminderEntity
import com.example.core.database.SyncQueueEntity
import com.example.core.datastore.UserPrefsState
import com.example.core.designsystem.HisabCard
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.FinancialReportSummary
import com.example.core.financialengine.RecurringRuleRequest
import com.example.core.localization.LocalAppStrings

enum class MoreSubScreen {
    HUB, REPORTS, RECURRING, REMINDERS, AUDIT, BACKUP, SETTINGS
}

@Composable
fun MoreHubScreen(
    activeSubScreen: MoreSubScreen,
    onNavigateSubScreen: (MoreSubScreen) -> Unit,
    prefs: UserPrefsState,
    report: FinancialReportSummary,
    accounts: List<AccountSummary>,
    categories: List<CategoryEntity>,
    recurringRules: List<RecurringRuleEntity>,
    reminders: List<ReminderEntity>,
    auditLogs: List<AuditLogEntity>,
    syncQueue: List<SyncQueueEntity>,
    backupRecords: List<BackupRecordEntity>,
    cloudSyncBridge: CloudSyncUiBridge,
    onCreateRecurringRule: (RecurringRuleRequest) -> Unit,
    onToggleRecurringRule: (String, Boolean) -> Unit,
    onDeleteRecurringRule: (String) -> Unit,
    onRunDueRecurringNow: () -> Unit,
    onAddReminder: (String, String?, Long?, String, Long) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onExportBackup: (Uri, String?) -> Unit,
    onRestoreBackup: (Uri, String?) -> Unit,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onUserNameChange: (String) -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onDailyAutomationChange: (Boolean) -> Unit
) {
    if (activeSubScreen != MoreSubScreen.HUB) {
        BackHandler { onNavigateSubScreen(MoreSubScreen.HUB) }
    }

    when (activeSubScreen) {
        MoreSubScreen.REPORTS -> ReportsScreen(
            report = report,
            onBack = { onNavigateSubScreen(MoreSubScreen.HUB) }
        )
        MoreSubScreen.RECURRING -> RecurringRulesScreen(
            rules = recurringRules,
            accounts = accounts,
            categories = categories,
            onCreateRule = onCreateRecurringRule,
            onToggleActive = onToggleRecurringRule,
            onDeleteRule = onDeleteRecurringRule,
            onRunDueNow = onRunDueRecurringNow,
            onBack = { onNavigateSubScreen(MoreSubScreen.HUB) }
        )
        MoreSubScreen.REMINDERS -> RemindersScreen(
            reminders = reminders,
            defaultCurrency = prefs.currencyCode,
            onAddReminder = onAddReminder,
            onToggleDone = onToggleReminder,
            onDelete = onDeleteReminder,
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
            onDailyAutomationChange = onDailyAutomationChange,
            onBack = { onNavigateSubScreen(MoreSubScreen.HUB) }
        )
        MoreSubScreen.HUB -> {
            val strings = LocalAppStrings.current
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = strings.moreTitle,
                        style = MaterialTheme.typography.headlineMedium,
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
                        icon = Icons.Rounded.BarChart,
                        title = strings.reportsTitle,
                        subtitle = strings.reportsSubtitle,
                        tag = "more_reports",
                        onClick = { onNavigateSubScreen(MoreSubScreen.REPORTS) }
                    )
                }
                item {
                    MoreMenuRow(
                        icon = Icons.Rounded.Repeat,
                        title = strings.recurringTitle,
                        subtitle = strings.recurringSubtitle,
                        tag = "more_recurring",
                        onClick = { onNavigateSubScreen(MoreSubScreen.RECURRING) }
                    )
                }
                item {
                    MoreMenuRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = strings.remindersTitle,
                        subtitle = strings.remindersSubtitle,
                        tag = "more_reminders",
                        onClick = { onNavigateSubScreen(MoreSubScreen.REMINDERS) }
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
                        icon = Icons.Rounded.Backup,
                        title = strings.backupTitle,
                        subtitle = strings.backupSubtitle,
                        tag = "more_backup",
                        onClick = { onNavigateSubScreen(MoreSubScreen.BACKUP) }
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
            }
        }
    }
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
