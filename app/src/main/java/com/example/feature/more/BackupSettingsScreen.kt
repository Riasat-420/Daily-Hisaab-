package com.example.feature.more

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.database.BackupRecordEntity
import com.example.core.datastore.UserPrefsState
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.SectionHeader
import com.example.core.designsystem.StatusPill
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.core.notifications.HisabNotificationHelper
import com.example.ui.theme.LocalExtendedColors

@Composable
fun BackupScreen(
    backupRecords: List<BackupRecordEntity>,
    cloudSyncBridge: CloudSyncUiBridge,
    onExportBackup: (Uri, String?) -> Unit,
    onRestoreBackup: (Uri, String?) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current
    var passphrase by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri, passphrase.ifBlank { null })
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreBackup(uri, passphrase.ifBlank { null })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(strings.backupTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }

        item {
            CloudSyncSectionCard(bridge = cloudSyncBridge)
        }

        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = ext.income, modifier = Modifier.size(20.dp))
                    Text(strings.localModeActive, style = MaterialTheme.typography.titleSmall, color = ext.income)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.backupSecurityNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text(strings.backupPassphraseLabel) },
                    placeholder = { Text(strings.backupPassphraseHint) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_passphrase_input")
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val ts = System.currentTimeMillis()
                            exportLauncher.launch("daily_hisab_backup_$ts.json")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("backup_export_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportBackupCta, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("backup_restore_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.restoreBackupCta, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item { SectionHeader(title = strings.backupHistoryTitle) }

        if (backupRecords.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Backup,
                    title = strings.noBackupsYet,
                    subtitle = strings.backupSubtitle
                )
            }
        } else {
            items(backupRecords, key = { it.id }) { rec ->
                HisabCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = MoneyFormatter.formatDateTime(rec.backupDate, isUrdu),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${rec.recordCount} records · ${rec.backupLocation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = if (rec.isEncrypted) "AES-256" else "JSON",
                            containerColor = if (rec.isEncrypted) ext.incomeContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (rec.isEncrypted) ext.income else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPrefsState,
    cloudSyncBridge: CloudSyncUiBridge,
    pendingSyncCount: Int = 0,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onUserNameChange: (String) -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onDailyAutomationChange: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val context = LocalContext.current
    var nameInput by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var showPinDialog by remember { mutableStateOf(false) }
    var notifGranted by remember { mutableStateOf(HisabNotificationHelper.hasNotificationPermission(context)) }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { notifGranted = it }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(strings.settingsTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }

        // Language
        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.languageSetting, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = prefs.languageCode == "en",
                        onClick = { onLanguageChange("en") },
                        label = { Text("English") },
                        modifier = Modifier.testTag("settings_lang_en")
                    )
                    FilterChip(
                        selected = prefs.languageCode == "ur",
                        onClick = { onLanguageChange("ur") },
                        label = { Text("اردو (RTL)") },
                        modifier = Modifier.testTag("settings_lang_ur")
                    )
                }
            }
        }

        // Theme
        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.themeSetting, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "SYSTEM" to strings.themeSystem,
                        "LIGHT" to strings.themeLight,
                        "DARK" to strings.themeDark
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = prefs.themeMode == key,
                            onClick = { onThemeChange(key) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("settings_theme_${key.lowercase()}")
                        )
                    }
                }
            }
        }

        // Base Currency
        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.currencySetting, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PKR", "USD", "SAR", "AED", "GBP", "EUR").forEach { code ->
                        FilterChip(
                            selected = prefs.currencyCode == code,
                            onClick = { onCurrencyChange(code) },
                            label = { Text(code) },
                            modifier = Modifier.testTag("settings_currency_$code")
                        )
                    }
                }
            }
        }

        // Profile Name
        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.profileNameSetting, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onUserNameChange(nameInput) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(strings.saveAction)
                    }
                }
            }
        }

        // Optional PIN Lock
        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.pinLockSetting, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (prefs.pinEnabled) strings.pinLockEnabled else strings.pinLockDisabled,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.pinEnabled,
                        onCheckedChange = { checked ->
                            if (checked) showPinDialog = true else onDisablePin()
                        },
                        modifier = Modifier.testTag("settings_pin_switch")
                    )
                }
            }
        }

        // Daily Automation & Local Reminder Notifications
        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.dailyAutomationSetting, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = strings.dailyAutomationHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.dailyAutomationEnabled,
                        onCheckedChange = { enabled ->
                            onDailyAutomationChange(enabled)
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        modifier = Modifier.testTag("settings_automation_switch")
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Spacer(Modifier.height(8.dp))
                    if (notifGranted) {
                        StatusPill(
                            text = strings.notificationPermissionGranted,
                            containerColor = ext.incomeContainer,
                            contentColor = ext.income
                        )
                    } else {
                        TextButton(
                            onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        ) {
                            Text(strings.enableNotificationsAction)
                        }
                    }
                }
            }
        }

        // Cloud Account & Operating Mode
        item {
            CloudSyncSectionCard(bridge = cloudSyncBridge)
        }

        item {
            val isCloudConnected = cloudSyncBridge is CloudSyncUiBridge.SignedIn
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isCloudConnected) strings.operatingModeCloudTitle else strings.operatingModeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = ext.income
                        )
                        Text(
                            text = if (isCloudConnected) strings.operatingModeCloudDetail else strings.operatingModeDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = "$pendingSyncCount",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(strings.setPinTitle) },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pin.length >= 4) {
                            onEnablePin(pin)
                            showPinDialog = false
                        }
                    }
                ) { Text(strings.saveAction) }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text(strings.cancelAction) }
            }
        )
    }
}
