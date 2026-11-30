package com.example.feature.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.SectionHeader
import com.example.core.designsystem.StatusPill
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.EditAccountRequest
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen(
    accounts: List<AccountSummary>,
    archivedAccounts: List<AccountSummary> = emptyList(),
    transactions: List<TransactionWithDetails>,
    selectedAccountId: String?,
    defaultCurrency: String,
    onBack: (() -> Unit)? = null,
    onSelectAccount: (String?) -> Unit,
    onCreateAccount: (name: String, subtype: String, currency: String, openingMinor: Long) -> Unit,
    onUpdateAccount: (EditAccountRequest) -> Unit = {},
    onDeleteAccount: (String) -> Unit = {},
    onSetAccountArchived: (accountId: String, archived: Boolean) -> Unit = { _, _ -> },
    onEditTransaction: (TransactionWithDetails) -> Unit = {},
    onDeleteTransaction: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var editTargetAccount by remember { mutableStateOf<AccountSummary?>(null) }
    var deleteTargetAccount by remember { mutableStateOf<AccountSummary?>(null) }

    val selectedAccount = accounts.firstOrNull { it.account.id == selectedAccountId }
    if (selectedAccount != null) {
        BackHandler { onSelectAccount(null) }
        AccountDetailView(
            summary = selectedAccount,
            transactions = transactions.filter { tx ->
                tx.entries.any { it.entry.accountId == selectedAccount.account.id }
            },
            onBack = { onSelectAccount(null) },
            onEditAccount = { editTargetAccount = selectedAccount },
            onDeleteAccount = { deleteTargetAccount = selectedAccount },
            onArchive = {
                onSetAccountArchived(selectedAccount.account.id, true)
                onSelectAccount(null)
            },
            onEditTransaction = onEditTransaction,
            onDeleteTransaction = onDeleteTransaction
        )
    } else {
        if (onBack != null) {
            BackHandler { onBack() }
        }
        val groupedByCurrency = accounts.groupBy { it.account.currencyCode }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("accounts_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.cancelAction)
                            }
                        }
                        Text(
                            text = strings.accountsTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    FilledTonalButton(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("accounts_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addAccount)
                    }
                }
            }

            if (accounts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = strings.noAccountsYet,
                        subtitle = strings.tagline
                    )
                }
            } else {
                groupedByCurrency.forEach { (currencyCode, group) ->
                    item(key = "header_$currencyCode") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = currencyCode,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            MoneyText(
                                amountMinor = group.sumOf { it.actualBalanceMinor },
                                currencyCode = currencyCode,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    items(group, key = { it.account.id }) { summary ->
                        AccountSummaryCard(
                            summary = summary,
                            onClick = { onSelectAccount(summary.account.id) },
                            onEdit = { editTargetAccount = summary },
                            onDelete = { deleteTargetAccount = summary }
                        )
                    }
                }
            }

            if (archivedAccounts.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    SectionHeader(title = strings.archivedAccountsTitle)
                }
                items(archivedAccounts, key = { "archived_${it.account.id}" }) { summary ->
                    HisabCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = summary.account.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                MoneyText(
                                    amountMinor = summary.actualBalanceMinor,
                                    currencyCode = summary.account.currencyCode,
                                    fontSize = 14.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { onSetAccountArchived(summary.account.id, false) },
                                    modifier = Modifier.testTag("account_unarchive_${summary.account.id}")
                                ) {
                                    Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.unarchiveAccount)
                                }
                                IconButton(
                                    onClick = { deleteTargetAccount = summary },
                                    modifier = Modifier.testTag("account_delete_archived_${summary.account.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.deleteAccountAction,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showCreateDialog) {
        CreateAccountDialog(
            defaultCurrency = defaultCurrency,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, subtype, currency, openingMinor ->
                onCreateAccount(name, subtype, currency, openingMinor)
                showCreateDialog = false
            }
        )
    }

    editTargetAccount?.let { target ->
        EditAccountDialog(
            summary = target,
            onDismiss = { editTargetAccount = null },
            onSubmit = { req ->
                onUpdateAccount(req)
                editTargetAccount = null
            }
        )
    }

    deleteTargetAccount?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTargetAccount = null },
            title = { Text(strings.deleteAccountConfirmTitle) },
            text = { Text(strings.deleteAccountConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = target.account.id
                        deleteTargetAccount = null
                        if (selectedAccountId == targetId) {
                            onSelectAccount(null)
                        }
                        onDeleteAccount(targetId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("account_delete_confirm")
                ) { Text(strings.deleteAction) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetAccount = null }) { Text(strings.cancelAction) }
            }
        )
    }
}

@Composable
private fun AccountSummaryCard(
    summary: AccountSummary,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val icon = when (summary.account.subtype) {
        "BANK" -> Icons.Rounded.AccountBalance
        "MOBILE_WALLET" -> Icons.Rounded.Payments
        "SAVINGS" -> Icons.Rounded.Savings
        else -> Icons.Rounded.AccountBalanceWallet
    }
    val typeLabel = when (summary.account.subtype) {
        "BANK" -> strings.typeBank
        "MOBILE_WALLET" -> strings.typeMobileWallet
        "SAVINGS" -> strings.typeSavings
        else -> strings.typeCash
    }

    HisabCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_card_${summary.account.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    contentDescription = typeLabel,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.account.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$typeLabel · ${summary.account.currencyCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(
                    amountMinor = summary.actualBalanceMinor,
                    currencyCode = summary.account.currencyCode,
                    fontSize = 16.sp
                )
                if (summary.reservedForGoalsMinor > 0L) {
                    Text(
                        text = "${strings.allocatedToGoals}: ${
                            MoneyFormatter.format(
                                summary.reservedForGoalsMinor,
                                summary.account.currencyCode,
                                LocalIsUrdu.current
                            )
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("account_edit_${summary.account.id}")
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = strings.editAccount,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("account_delete_${summary.account.id}")
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deleteAccountAction,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AccountDetailView(
    summary: AccountSummary,
    transactions: List<TransactionWithDetails>,
    onBack: () -> Unit,
    onEditAccount: () -> Unit,
    onDeleteAccount: () -> Unit,
    onArchive: () -> Unit,
    onEditTransaction: (TransactionWithDetails) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current
    var showArchiveDialog by remember { mutableStateOf(false) }
    var deleteTxTarget by remember { mutableStateOf<TransactionWithDetails?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("account_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.cancelAction)
                    }
                    Text(
                        text = summary.account.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditAccount,
                        modifier = Modifier.testTag("account_detail_edit")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.editAccount, tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = { showArchiveDialog = true },
                        modifier = Modifier.testTag("account_detail_archive")
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = strings.archiveAccount)
                    }
                    IconButton(
                        onClick = onDeleteAccount,
                        modifier = Modifier.testTag("account_detail_delete")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteAccountAction, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.actualBalance, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                MoneyText(
                    amountMinor = summary.actualBalanceMinor,
                    currencyCode = summary.account.currencyCode,
                    fontSize = 28.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(strings.allocatedToGoals, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(summary.reservedForGoalsMinor, summary.account.currencyCode, fontSize = 15.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(strings.availablePersonal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(summary.availablePersonalMinor, summary.account.currencyCode, fontSize = 15.sp, color = ext.income)
                    }
                }
            }
        }

        item {
            SectionHeader(title = strings.accountLedger)
        }

        if (transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = strings.noTransactionsYet,
                    subtitle = strings.noTransactionsHint
                )
            }
        } else {
            items(transactions, key = { it.transaction.id }) { item ->
                val leg = item.entries.firstOrNull { it.entry.accountId == summary.account.id }
                val delta = (leg?.entry?.debitMinor ?: 0L) - (leg?.entry?.creditMinor ?: 0L)
                val isCashflowEditable = (item.transaction.type == "INCOME" || item.transaction.type == "EXPENSE") &&
                    item.transaction.status == "POSTED"

                HisabCard(
                    onClick = if (isCashflowEditable) { { onEditTransaction(item) } } else null,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.transaction.description?.takeIf { it.isNotBlank() }
                                    ?: item.category?.name
                                    ?: item.transaction.type,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = MoneyFormatter.formatDate(item.transaction.transactionDate, isUrdu),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        MoneyText(
                            amountMinor = delta,
                            currencyCode = item.transaction.currencyCode,
                            showSign = true,
                            color = if (delta >= 0) ext.income else ext.expense,
                            fontSize = 15.sp
                        )
                        if (isCashflowEditable) {
                            IconButton(
                                onClick = { onEditTransaction(item) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.editAction, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { deleteTxTarget = item },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteAction, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text(strings.archiveAccount) },
            text = { Text(strings.archiveConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showArchiveDialog = false
                        onArchive()
                    }
                ) { Text(strings.archiveAccount) }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveDialog = false }) { Text(strings.cancelAction) }
            }
        )
    }

    deleteTxTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTxTarget = null },
            title = { Text(strings.deleteEntryConfirmTitle) },
            text = { Text(strings.deleteEntryConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(target.transaction.id)
                        deleteTxTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text(strings.deleteAction) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTxTarget = null }) { Text(strings.cancelAction) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditAccountDialog(
    summary: AccountSummary,
    onDismiss: () -> Unit,
    onSubmit: (EditAccountRequest) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember(summary.account.id) { mutableStateOf(summary.account.name) }
    var subtype by remember(summary.account.id) { mutableStateOf(summary.account.subtype) }
    var openingText by remember(summary.account.id) {
        val minor = summary.account.openingBalanceMinor
        val formatted = if (minor % 100L == 0L) (minor / 100L).toString()
        else String.format(Locale.US, "%.2f", minor / 100.0)
        mutableStateOf(formatted)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editAccount) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.accountNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_account_name_input")
                )
                Text(strings.accountTypeLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "CASH" to strings.typeCash,
                        "BANK" to strings.typeBank,
                        "MOBILE_WALLET" to strings.typeMobileWallet,
                        "SAVINGS" to strings.typeSavings
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = subtype == key,
                            onClick = { subtype = key },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { openingText = it },
                    label = { Text("${strings.openingBalanceLabel} (${summary.account.currencyCode})") },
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
                    if (name.isNotBlank()) {
                        val opening = MoneyFormatter.parseToMinor(openingText, allowZero = true) ?: 0L
                        onSubmit(
                            EditAccountRequest(
                                accountId = summary.account.id,
                                name = name.trim(),
                                subtype = subtype,
                                openingBalanceMinor = opening
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("edit_account_save")
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateAccountDialog(
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onCreate: (name: String, subtype: String, currency: String, openingMinor: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var subtype by remember { mutableStateOf("BANK") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var openingText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addAccount) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.accountNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_account_name_input")
                )
                Text(strings.accountTypeLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "CASH" to strings.typeCash,
                        "BANK" to strings.typeBank,
                        "MOBILE_WALLET" to strings.typeMobileWallet,
                        "SAVINGS" to strings.typeSavings
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = subtype == key,
                            onClick = { subtype = key },
                            label = { Text(label) }
                        )
                    }
                }
                Text(strings.chooseCurrency, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PKR", "USD", "SAR", "AED", "GBP").forEach { code ->
                        FilterChip(
                            selected = currency == code,
                            onClick = { currency = code },
                            label = { Text(code) }
                        )
                    }
                }
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { openingText = it },
                    label = { Text("${strings.openingBalanceLabel} ($currency)") },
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
                    if (name.isNotBlank()) {
                        val opening = MoneyFormatter.parseToMinor(openingText, allowZero = true) ?: 0L
                        onCreate(name, subtype, currency, opening)
                    }
                },
                modifier = Modifier.testTag("create_account_confirm")
            ) {
                Text(strings.saveAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}
