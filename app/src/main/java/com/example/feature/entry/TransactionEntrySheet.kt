package com.example.feature.entry

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CategoryEntity
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.BalanceAdjustmentRequest
import com.example.core.financialengine.DefaultFinancialTransactionService
import com.example.core.financialengine.ExpenseRequest
import com.example.core.financialengine.IncomeRequest
import com.example.core.financialengine.TransferRequest
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors
import kotlinx.coroutines.launch

enum class EntryMode {
    INCOME, EXPENSE, TRANSFER, ADJUSTMENT
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEntrySheet(
    initialMode: EntryMode,
    preselectedAccountId: String? = null,
    accounts: List<AccountSummary>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onCreateCategory: (name: String, type: String, onCreated: (CategoryEntity) -> Unit) -> Unit = { _, _, _ -> },
    onSaveReceiptUri: suspend (Uri) -> String? = { null },
    onSubmitIncome: (IncomeRequest) -> Unit,
    onSubmitExpense: (ExpenseRequest) -> Unit,
    onSubmitTransfer: (TransferRequest) -> Unit,
    onSubmitAdjustment: (BalanceAdjustmentRequest) -> Unit
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(initialMode) }
    var selectedAccountId by remember {
        mutableStateOf(preselectedAccountId ?: accounts.firstOrNull()?.account?.id.orEmpty())
    }
    var toAccountId by remember {
        mutableStateOf(
            accounts.firstOrNull { it.account.id != selectedAccountId }?.account?.id
                ?: accounts.firstOrNull()?.account?.id.orEmpty()
        )
    }
    val relevantCategories = remember(mode, categories) {
        when (mode) {
            EntryMode.INCOME -> categories.filter { it.type == "INCOME" }
            EntryMode.EXPENSE -> categories.filter { it.type == "EXPENSE" }
            else -> emptyList()
        }
    }
    var selectedCategoryId by remember(mode, relevantCategories) {
        mutableStateOf(relevantCategories.firstOrNull()?.id.orEmpty())
    }
    var amountText by remember { mutableStateOf("") }
    var descriptionText by remember { mutableStateOf("") }
    var reasonText by remember { mutableStateOf("") }
    var fxRateText by remember { mutableStateOf("") }
    var receiptLocalPath by remember { mutableStateOf<String?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val selectedAccount = accounts.firstOrNull { it.account.id == selectedAccountId }
    val toAccount = accounts.firstOrNull { it.account.id == toAccountId }
    val currency = selectedAccount?.account?.currencyCode ?: "PKR"
    val isCrossCurrency = mode == EntryMode.TRANSFER &&
        selectedAccount != null &&
        toAccount != null &&
        selectedAccount.account.id != toAccount.account.id &&
        selectedAccount.account.currencyCode != toAccount.account.currencyCode

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                receiptLocalPath = onSaveReceiptUri(uri)
            }
        }
    }

    val receiptBitmap = remember(receiptLocalPath) {
        receiptLocalPath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode Switcher Row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modes = listOf(
                    EntryMode.INCOME to strings.addIncome,
                    EntryMode.EXPENSE to strings.addExpense,
                    EntryMode.TRANSFER to strings.transfer,
                    EntryMode.ADJUSTMENT to strings.adjustBalance
                )
                modes.forEach { (itemMode, label) ->
                    FilterChip(
                        selected = mode == itemMode,
                        onClick = {
                            mode = itemMode
                            errorText = null
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("entry_mode_${itemMode.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (itemMode == EntryMode.EXPENSE) ext.expenseContainer else MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = if (itemMode == EntryMode.EXPENSE) ext.expense else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            // Account Selector
            Text(
                text = if (mode == EntryMode.TRANSFER) strings.fromAccountLabel else strings.accountLabel,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { accSummary ->
                    FilterChip(
                        selected = selectedAccountId == accSummary.account.id,
                        onClick = {
                            selectedAccountId = accSummary.account.id
                            errorText = null
                        },
                        label = { Text("${accSummary.account.name} (${accSummary.account.currencyCode})") },
                        modifier = Modifier.testTag("entry_account_${accSummary.account.id}")
                    )
                }
            }

            if (mode == EntryMode.TRANSFER) {
                Text(
                    text = strings.toAccountLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { accSummary ->
                        FilterChip(
                            selected = toAccountId == accSummary.account.id,
                            onClick = {
                                toAccountId = accSummary.account.id
                                errorText = null
                            },
                            label = { Text("${accSummary.account.name} (${accSummary.account.currencyCode})") },
                            modifier = Modifier.testTag("entry_to_account_${accSummary.account.id}")
                        )
                    }
                }
            }

            // Manual Balance Adjustment Live Preview
            if (mode == EntryMode.ADJUSTMENT && selectedAccount != null) {
                val parsedActual = MoneyFormatter.parseToMinor(amountText, allowZero = true)
                val diff = parsedActual?.let { it - selectedAccount.actualBalanceMinor }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.currentRecordedBalance, style = MaterialTheme.typography.bodyMedium)
                            MoneyText(
                                amountMinor = selectedAccount.actualBalanceMinor,
                                currencyCode = currency,
                                fontSize = 15.sp
                            )
                        }
                        if (diff != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.differenceLabel, style = MaterialTheme.typography.bodyMedium)
                                MoneyText(
                                    amountMinor = diff,
                                    currencyCode = currency,
                                    showSign = true,
                                    fontSize = 15.sp,
                                    color = if (diff >= 0) ext.income else ext.expense
                                )
                            }
                        }
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorText = null
                },
                label = {
                    Text(
                        if (mode == EntryMode.ADJUSTMENT) "${strings.actualBalanceLabel} ($currency)"
                        else "${strings.amountLabel} ($currency)"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_amount_input")
            )

            // Cross-currency Exchange Rate & Converted Preview
            if (isCrossCurrency && selectedAccount != null && toAccount != null) {
                val parsedSource = MoneyFormatter.parseToMinor(amountText)
                val parsedRate = fxRateText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
                val convertedMinor = if (parsedSource != null && parsedRate != null) {
                    DefaultFinancialTransactionService.computeConvertedMinor(parsedSource, parsedRate)
                } else null

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CurrencyExchange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.crossCurrencyTransferNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = fxRateText,
                            onValueChange = {
                                fxRateText = it
                                errorText = null
                            },
                            label = {
                                Text(
                                    "${strings.exchangeRateLabel} (1 ${selectedAccount.account.currencyCode} -> ${toAccount.account.currencyCode})"
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("entry_fx_rate_input")
                        )
                        if (convertedMinor != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.convertedAmountLabel, style = MaterialTheme.typography.bodyMedium)
                                MoneyText(
                                    amountMinor = convertedMinor,
                                    currencyCode = toAccount.account.currencyCode,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = "${strings.valuationDateLabel}: ${
                                MoneyFormatter.formatDate(System.currentTimeMillis(), isUrdu)
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Category Chips (Income / Expense) + Custom Category Creation
            if (mode == EntryMode.INCOME || mode == EntryMode.EXPENSE) {
                Text(
                    text = strings.categoryLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    relevantCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(localizedCategoryName(cat.id, cat.name)) },
                            modifier = Modifier.testTag("entry_category_${cat.id}")
                        )
                    }
                    AssistChip(
                        onClick = { showAddCategoryDialog = true },
                        label = { Text(strings.addCustomCategory) },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("entry_add_category")
                    )
                }
            }

            // Description or Reconciliation Reason
            if (mode == EntryMode.ADJUSTMENT) {
                OutlinedTextField(
                    value = reasonText,
                    onValueChange = {
                        reasonText = it
                        errorText = null
                    },
                    label = { Text(strings.adjustmentReasonLabel) },
                    placeholder = { Text(strings.adjustmentReasonHint) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("entry_reason_input")
                )
            } else {
                OutlinedTextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    label = { Text(strings.descriptionLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("entry_description_input")
                )
            }

            // Zero-permission Receipt Photo Picker (Income / Expense)
            if (mode == EntryMode.INCOME || mode == EntryMode.EXPENSE) {
                if (receiptBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                bitmap = receiptBitmap.asImageBitmap(),
                                contentDescription = strings.receiptPhotoLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = strings.receiptAttached,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { receiptLocalPath = null },
                                modifier = Modifier.testTag("entry_remove_receipt")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.removeReceipt)
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            pickPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("entry_attach_receipt")
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.attachReceipt)
                    }
                }
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("entry_cancel_button")
                ) {
                    Text(strings.cancelAction)
                }
                Button(
                    onClick = {
                        when (mode) {
                            EntryMode.INCOME -> {
                                val minor = MoneyFormatter.parseToMinor(amountText)
                                if (minor == null || selectedAccountId.isEmpty()) {
                                    errorText = strings.invalidAmountError
                                } else {
                                    onSubmitIncome(
                                        IncomeRequest(
                                            accountId = selectedAccountId,
                                            categoryId = selectedCategoryId.ifEmpty { "cat_salary" },
                                            amountMinor = minor,
                                            description = descriptionText,
                                            receiptLocalPath = receiptLocalPath
                                        )
                                    )
                                }
                            }
                            EntryMode.EXPENSE -> {
                                val minor = MoneyFormatter.parseToMinor(amountText)
                                if (minor == null || selectedAccountId.isEmpty()) {
                                    errorText = strings.invalidAmountError
                                } else {
                                    onSubmitExpense(
                                        ExpenseRequest(
                                            accountId = selectedAccountId,
                                            categoryId = selectedCategoryId.ifEmpty { "cat_other_expense" },
                                            amountMinor = minor,
                                            description = descriptionText,
                                            receiptLocalPath = receiptLocalPath
                                        )
                                    )
                                }
                            }
                            EntryMode.TRANSFER -> {
                                val minor = MoneyFormatter.parseToMinor(amountText)
                                val fromAcc = accounts.firstOrNull { it.account.id == selectedAccountId }
                                val toAcc = accounts.firstOrNull { it.account.id == toAccountId }
                                val sameCurrency = fromAcc != null && toAcc != null &&
                                    fromAcc.account.currencyCode == toAcc.account.currencyCode
                                val rate = fxRateText.trim().toDoubleOrNull()
                                when {
                                    minor == null -> errorText = strings.invalidAmountError
                                    fromAcc == null || toAcc == null || fromAcc.account.id == toAcc.account.id ->
                                        errorText = strings.selectDifferentAccountsError
                                    !sameCurrency && (rate == null || rate <= 0.0) ->
                                        errorText = strings.fxRateRequiredError
                                    else -> {
                                        val now = System.currentTimeMillis()
                                        val converted = if (!sameCurrency && rate != null) {
                                            DefaultFinancialTransactionService.computeConvertedMinor(minor, rate)
                                        } else null
                                        onSubmitTransfer(
                                            TransferRequest(
                                                fromAccountId = fromAcc.account.id,
                                                toAccountId = toAcc.account.id,
                                                amountMinor = minor,
                                                description = descriptionText,
                                                exchangeRate = if (sameCurrency) null else rate,
                                                convertedTargetAmountMinor = converted,
                                                valuationDate = if (sameCurrency) null else now
                                            )
                                        )
                                    }
                                }
                            }
                            EntryMode.ADJUSTMENT -> {
                                val actualMinor = MoneyFormatter.parseToMinor(amountText, allowZero = true)
                                when {
                                    actualMinor == null || selectedAccountId.isEmpty() ->
                                        errorText = strings.invalidAmountError
                                    reasonText.isBlank() ->
                                        errorText = strings.reasonRequiredError
                                    else -> onSubmitAdjustment(
                                        BalanceAdjustmentRequest(
                                            accountId = selectedAccountId,
                                            actualBalanceMinor = actualMinor,
                                            reason = reasonText
                                        )
                                    )
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(50.dp)
                        .testTag("entry_save_button")
                ) {
                    Text(strings.saveAction, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showAddCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        val targetType = if (mode == EntryMode.INCOME) "INCOME" else "EXPENSE"
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text(strings.categoryLabel) },
            text = {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    label = { Text(strings.categoryNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_category_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            onCreateCategory(newCatName, targetType) { created ->
                                selectedCategoryId = created.id
                            }
                            showAddCategoryDialog = false
                        }
                    },
                    modifier = Modifier.testTag("custom_category_confirm")
                ) {
                    Text(strings.saveAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text(strings.cancelAction) }
            }
        )
    }
}

