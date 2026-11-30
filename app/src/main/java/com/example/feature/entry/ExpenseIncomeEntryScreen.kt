package com.example.feature.entry

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CategoryEntity
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.ExpenseRequest
import com.example.core.financialengine.IncomeRequest
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.financialengine.UpdateCashflowTransactionRequest
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.PlusJakartaSansFamily
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

enum class CashflowEntryType {
    EXPENSE, INCOME
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseIncomeEntryScreen(
    initialType: CashflowEntryType = CashflowEntryType.EXPENSE,
    preselectedAccountId: String? = null,
    editingTransaction: TransactionWithDetails? = null,
    accounts: List<AccountSummary>,
    categories: List<CategoryEntity>,
    onBack: () -> Unit,
    onCreateCategory: (name: String, type: String, onCreated: (CategoryEntity) -> Unit) -> Unit = { _, _, _ -> },
    onSaveReceiptUri: suspend (Uri) -> String? = { null },
    onSubmitIncome: (IncomeRequest) -> Unit,
    onSubmitExpense: (ExpenseRequest) -> Unit,
    onUpdateTransaction: (UpdateCashflowTransactionRequest) -> Unit = {},
    onDeleteTransaction: (String) -> Unit = {}
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current
    val scope = rememberCoroutineScope()

    val isEditMode = editingTransaction != null
    val initialEditType = when (editingTransaction?.transaction?.type) {
        "INCOME" -> CashflowEntryType.INCOME
        "EXPENSE" -> CashflowEntryType.EXPENSE
        else -> initialType
    }
    val initialEditAccountId = editingTransaction?.entries
        ?.firstOrNull { !it.isSystemAccount }
        ?.entry?.accountId
        ?: preselectedAccountId
        ?: accounts.firstOrNull()?.account?.id.orEmpty()
    val initialEditAmountText = editingTransaction?.primaryAmountMinor?.let { minor ->
        if (minor % 100L == 0L) (minor / 100L).toString()
        else String.format(java.util.Locale.US, "%.2f", minor / 100.0)
    }.orEmpty()

    var entryType by remember(editingTransaction?.transaction?.id) { mutableStateOf(initialEditType) }
    var selectedAccountId by remember(editingTransaction?.transaction?.id) {
        mutableStateOf(initialEditAccountId)
    }
    var amountText by remember(editingTransaction?.transaction?.id) { mutableStateOf(initialEditAmountText) }
    var selectedDateMillis by remember(editingTransaction?.transaction?.id) {
        mutableLongStateOf(editingTransaction?.transaction?.transactionDate ?: System.currentTimeMillis())
    }
    var descriptionText by remember(editingTransaction?.transaction?.id) {
        mutableStateOf(editingTransaction?.transaction?.description.orEmpty())
    }
    var receiptLocalPath by remember(editingTransaction?.transaction?.id) {
        mutableStateOf<String?>(editingTransaction?.attachments?.firstOrNull()?.filePath)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val relevantCategories = remember(entryType, categories) {
        val target = if (entryType == CashflowEntryType.INCOME) "INCOME" else "EXPENSE"
        categories.filter { it.type == target }
    }
    var selectedCategoryId by remember(editingTransaction?.transaction?.id, entryType) {
        val preselected = editingTransaction?.transaction?.categoryId
            ?.takeIf { id -> relevantCategories.any { it.id == id } }
        mutableStateOf(preselected ?: relevantCategories.firstOrNull()?.id.orEmpty())
    }
    LaunchedEffect(entryType, relevantCategories) {
        if (relevantCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = relevantCategories.firstOrNull()?.id.orEmpty()
        }
    }

    val selectedAccount = accounts.firstOrNull { it.account.id == selectedAccountId }
    val currency = selectedAccount?.account?.currencyCode ?: "PKR"

    val isExpense = entryType == CashflowEntryType.EXPENSE
    val accentColor by animateColorAsState(
        targetValue = if (isExpense) ext.expense else ext.income,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "entryAccent"
    )
    val accentContainer by animateColorAsState(
        targetValue = if (isExpense) ext.expenseContainer else ext.incomeContainer,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "entryAccentContainer"
    )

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

    val todayMillis = remember { System.currentTimeMillis() }
    val yesterdayMillis = remember { todayMillis - 86_400_000L }
    val isToday = isSameCalendarDay(selectedDateMillis, todayMillis)
    val isYesterday = isSameCalendarDay(selectedDateMillis, yesterdayMillis)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when {
                                isEditMode && isExpense -> strings.editExpenseTitle
                                isEditMode -> strings.editIncomeTitle
                                isExpense -> strings.newExpenseTitle
                                else -> strings.newIncomeTitle
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.doubleEntryBalanced,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("entry_screen_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.cancelAction
                        )
                    }
                },
                actions = {
                    if (isEditMode && editingTransaction != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("entry_screen_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.deleteAction,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(visible = errorText != null) {
                            Text(
                                text = errorText.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Button(
                            onClick = {
                                val minor = MoneyFormatter.parseToMinor(amountText)
                                when {
                                    minor == null || selectedAccountId.isEmpty() -> {
                                        errorText = strings.invalidAmountError
                                    }
                                    selectedCategoryId.isEmpty() -> {
                                        errorText = strings.categoryRequiredError
                                    }
                                    isEditMode && editingTransaction != null -> {
                                        onUpdateTransaction(
                                            UpdateCashflowTransactionRequest(
                                                transactionId = editingTransaction.transaction.id,
                                                type = if (isExpense) "EXPENSE" else "INCOME",
                                                accountId = selectedAccountId,
                                                categoryId = selectedCategoryId,
                                                amountMinor = minor,
                                                description = descriptionText.trim(),
                                                transactionDate = selectedDateMillis,
                                                receiptLocalPath = receiptLocalPath
                                            )
                                        )
                                    }
                                    isExpense -> {
                                        onSubmitExpense(
                                            ExpenseRequest(
                                                accountId = selectedAccountId,
                                                categoryId = selectedCategoryId,
                                                amountMinor = minor,
                                                description = descriptionText.trim(),
                                                transactionDate = selectedDateMillis,
                                                receiptLocalPath = receiptLocalPath
                                            )
                                        )
                                    }
                                    else -> {
                                        onSubmitIncome(
                                            IncomeRequest(
                                                accountId = selectedAccountId,
                                                categoryId = selectedCategoryId,
                                                amountMinor = minor,
                                                description = descriptionText.trim(),
                                                transactionDate = selectedDateMillis,
                                                receiptLocalPath = receiptLocalPath
                                            )
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = androidx.compose.ui.graphics.Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("entry_screen_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isEditMode && isExpense -> strings.updateExpenseAction
                                    isEditMode -> strings.updateIncomeAction
                                    isExpense -> strings.postExpenseAction
                                    else -> strings.postIncomeAction
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Segmented Expense / Income Switcher
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EntryTypeSegment(
                            label = strings.addExpense,
                            icon = Icons.Rounded.ArrowUpward,
                            selected = isExpense,
                            activeColor = ext.expense,
                            activeContainer = ext.expenseContainer,
                            tag = "entry_type_expense",
                            onClick = {
                                entryType = CashflowEntryType.EXPENSE
                                errorText = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        EntryTypeSegment(
                            label = strings.addIncome,
                            icon = Icons.Rounded.ArrowDownward,
                            selected = !isExpense,
                            activeColor = ext.income,
                            activeContainer = ext.incomeContainer,
                            tag = "entry_type_income",
                            onClick = {
                                entryType = CashflowEntryType.INCOME
                                errorText = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 2. Expressive Hero Amount Card with Quick Presets
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.35f)),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        accentContainer.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.surface
                                    )
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.amountLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            StatusPill(
                                text = currency,
                                containerColor = accentContainer,
                                contentColor = accentColor
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isExpense) "−" else "+",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accentColor
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (amountText.isEmpty()) {
                                    Text(
                                        text = "0.00",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = PlusJakartaSansFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                }
                                BasicTextField(
                                    value = amountText,
                                    onValueChange = { raw ->
                                        val cleaned = sanitizeDecimalInput(raw)
                                        amountText = cleaned
                                        errorText = null
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    cursorBrush = SolidColor(accentColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("entry_screen_amount_input")
                                )
                            }
                            if (amountText.isNotEmpty()) {
                                IconButton(
                                    onClick = { amountText = "" },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.removeReceipt,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = accentColor.copy(alpha = 0.18f))

                        // Quick Increment Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(100, 500, 1000, 5000).forEach { preset ->
                                Surface(
                                    onClick = {
                                        val current = amountText.toDoubleOrNull() ?: 0.0
                                        val next = current + preset
                                        amountText = if (next % 1.0 == 0.0) {
                                            next.toLong().toString()
                                        } else {
                                            String.format(java.util.Locale.US, "%.2f", next)
                                        }
                                        errorText = null
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .testTag("entry_preset_$preset")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "+$preset",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Date Selector Card (Quick Chips + Material 3 DatePickerDialog)
                HisabCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(accentContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = strings.dateLabel,
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = strings.dateLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = MoneyFormatter.formatDate(selectedDateMillis, isUrdu),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("entry_screen_selected_date")
                                )
                            }
                        }
                        TextButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("entry_screen_pick_date_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditCalendar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.pickDateAction, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isToday,
                            onClick = { selectedDateMillis = System.currentTimeMillis() },
                            label = { Text(strings.todayLabel) },
                            modifier = Modifier.testTag("entry_date_today"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentContainer,
                                selectedLabelColor = accentColor
                            )
                        )
                        FilterChip(
                            selected = isYesterday,
                            onClick = { selectedDateMillis = System.currentTimeMillis() - 86_400_000L },
                            label = { Text(strings.yesterdayLabel) },
                            modifier = Modifier.testTag("entry_date_yesterday"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentContainer,
                                selectedLabelColor = accentColor
                            )
                        )
                    }
                }

                // 4. Category Selector with Visual Icons & Custom Category Creation
                HisabCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.categoryLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        AssistChip(
                            onClick = { showAddCategoryDialog = true },
                            label = { Text(strings.addCustomCategory) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("entry_screen_add_category")
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        relevantCategories.forEach { cat ->
                            val selected = selectedCategoryId == cat.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedCategoryId = cat.id
                                    errorText = null
                                },
                                shape = RoundedCornerShape(999.dp),
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIconFor(cat.id),
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                label = { Text(localizedCategoryName(cat.id, cat.name)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = accentColor,
                                    selectedLabelColor = androidx.compose.ui.graphics.Color.White,
                                    selectedLeadingIconColor = androidx.compose.ui.graphics.Color.White
                                ),
                                border = null,
                                modifier = Modifier.testTag("entry_screen_category_${cat.id}")
                            )
                        }
                    }
                }

                // 5. Account Selector Row with Live Balances
                HisabCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.accountLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(accounts, key = { it.account.id }) { accSummary ->
                            val isSelected = selectedAccountId == accSummary.account.id
                            Surface(
                                onClick = {
                                    selectedAccountId = accSummary.account.id
                                    errorText = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accentContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .widthIn(min = 140.dp)
                                    .testTag("entry_screen_account_${accSummary.account.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = accSummary.account.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    MoneyText(
                                        amountMinor = accSummary.availablePersonalMinor,
                                        currencyCode = accSummary.account.currencyCode,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Description / Note & Receipt Attachment
                HisabCard(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = descriptionText,
                        onValueChange = { descriptionText = it },
                        label = { Text(strings.descriptionLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("entry_screen_description_input")
                    )

                    Spacer(Modifier.height(12.dp))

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
                                    modifier = Modifier.testTag("entry_screen_remove_receipt")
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
                                .testTag("entry_screen_attach_receipt")
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.attachReceipt)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = toUtcStartOfDay(selectedDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDateMillis = fromUtcDatePickerToLocalNoon(utcMillis)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("entry_date_picker_confirm")
                ) {
                    Text(strings.saveAction, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancelAction)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showAddCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        val targetType = if (isExpense) "EXPENSE" else "INCOME"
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
                        .testTag("entry_screen_custom_category_input")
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
                    modifier = Modifier.testTag("entry_screen_custom_category_save")
                ) {
                    Text(strings.saveAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text(strings.cancelAction)
                }
            }
        )
    }

    if (showDeleteConfirm && editingTransaction != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteEntryConfirmTitle) },
            text = { Text(strings.deleteEntryConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteTransaction(editingTransaction.transaction.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("entry_screen_delete_confirm")
                ) {
                    Text(strings.deleteAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancelAction)
                }
            }
        )
    }
}

@Composable
private fun EntryTypeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: androidx.compose.ui.graphics.Color,
    activeContainer: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeColor else androidx.compose.ui.graphics.Color.Transparent,
        label = "segBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface,
        label = "segContent"
    )

    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag(tag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor
        )
    }
}

private fun sanitizeDecimalInput(raw: String): String {
    val filtered = raw.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    if (firstDot == -1) return filtered.take(12)
    val integerPart = filtered.substring(0, firstDot).take(10)
    val decimalPart = filtered.substring(firstDot + 1).replace(".", "").take(2)
    return "$integerPart.$decimalPart"
}

private fun isSameCalendarDay(aMillis: Long, bMillis: Long): Boolean {
    val calA = Calendar.getInstance().apply { timeInMillis = aMillis }
    val calB = Calendar.getInstance().apply { timeInMillis = bMillis }
    return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
        calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
}

private fun toUtcStartOfDay(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH)
        )
    }.timeInMillis
}

private fun fromUtcDatePickerToLocalNoon(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            12,
            0,
            0
        )
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun categoryIconFor(categoryId: String): ImageVector = when (categoryId) {
    "cat_salary" -> Icons.Rounded.Payments
    "cat_business" -> Icons.Rounded.Storefront
    "cat_freelance" -> Icons.Rounded.LaptopMac
    "cat_gift" -> Icons.Rounded.CardGiftcard
    "cat_food" -> Icons.Rounded.Restaurant
    "cat_transport" -> Icons.Rounded.DirectionsCar
    "cat_utilities" -> Icons.Rounded.Receipt
    "cat_rent" -> Icons.Rounded.Home
    "cat_health" -> Icons.Rounded.LocalHospital
    "cat_family" -> Icons.Rounded.People
    "cat_education" -> Icons.Rounded.School
    "cat_charity" -> Icons.Rounded.VolunteerActivism
    else -> Icons.Rounded.Category
}
