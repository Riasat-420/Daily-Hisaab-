package com.example.feature.cashflow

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CategoryEntity
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.feature.entry.CashflowEntryType
import com.example.ui.theme.LocalExtendedColors
import java.util.Calendar

@Composable
fun CashflowListScreen(
    entryType: CashflowEntryType,
    transactions: List<TransactionWithDetails>,
    categories: List<CategoryEntity>,
    currencyCode: String,
    onAddNew: () -> Unit,
    onEditTransaction: (TransactionWithDetails) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current

    val isExpense = entryType == CashflowEntryType.EXPENSE
    val targetTxType = if (isExpense) "EXPENSE" else "INCOME"
    val accentColor = if (isExpense) ext.expense else ext.income
    val accentContainer = if (isExpense) ext.expenseContainer else ext.incomeContainer
    val screenTitle = if (isExpense) strings.allExpensesTitle else strings.allIncomeTitle
    val addButtonLabel = if (isExpense) strings.newExpenseTitle else strings.newIncomeTitle

    var searchQuery by rememberSaveable(targetTxType) { mutableStateOf("") }
    var selectedCategoryId by rememberSaveable(targetTxType) { mutableStateOf<String?>(null) }
    var thisMonthOnly by rememberSaveable(targetTxType) { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<TransactionWithDetails?>(null) }

    val relevantCategories = remember(categories, targetTxType) {
        categories.filter { it.type == targetTxType }
    }

    val monthStartMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val filteredTransactions = remember(
        transactions,
        targetTxType,
        searchQuery,
        selectedCategoryId,
        thisMonthOnly,
        strings
    ) {
        val q = searchQuery.trim().lowercase()
        transactions.filter { item ->
            val tx = item.transaction
            if (tx.type != targetTxType || tx.status != "POSTED") return@filter false
            if (thisMonthOnly && tx.transactionDate < monthStartMillis) return@filter false
            if (selectedCategoryId != null && tx.categoryId != selectedCategoryId) return@filter false
            if (q.isEmpty()) return@filter true

            val localizedCat = tx.categoryId?.let { strings.categoryNames[it] }.orEmpty().lowercase()
            val rawCat = item.category?.name.orEmpty().lowercase()
            val desc = tx.description.orEmpty().lowercase()
            val acc = item.primaryAccountName.lowercase()
            desc.contains(q) || localizedCat.contains(q) || rawCat.contains(q) || acc.contains(q)
        }
    }

    val totalMinor = remember(filteredTransactions, currencyCode) {
        filteredTransactions
            .filter { it.transaction.currencyCode == currencyCode }
            .sumOf { it.primaryAmountMinor }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item(key = "cashflow_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = screenTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FilledTonalButton(
                    onClick = onAddNew,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("cashflow_add_${targetTxType.lowercase()}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(addButtonLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Summary Card
        item(key = "cashflow_summary") {
            HisabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (thisMonthOnly) {
                                if (isExpense) strings.monthlyExpenses else strings.monthlyIncome
                            } else {
                                if (isExpense) strings.totalExpensesLabel else strings.totalIncomeLabel
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amountMinor = totalMinor,
                            currencyCode = currencyCode,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.testTag("cashflow_total_${targetTxType.lowercase()}")
                        )
                    }
                    StatusPill(
                        text = "${filteredTransactions.size}",
                        containerColor = accentContainer,
                        contentColor = accentColor
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !thisMonthOnly,
                        onClick = { thisMonthOnly = false },
                        label = { Text(strings.allTimeLabel) },
                        modifier = Modifier.testTag("cashflow_period_all")
                    )
                    FilterChip(
                        selected = thisMonthOnly,
                        onClick = { thisMonthOnly = true },
                        label = { Text(strings.thisMonthLabel) },
                        modifier = Modifier.testTag("cashflow_period_month")
                    )
                }
            }
        }

        // Search Bar
        item(key = "cashflow_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchTransactions) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.clearFiltersAction)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cashflow_search_${targetTxType.lowercase()}")
            )
        }

        // Category Filter Chips
        if (relevantCategories.isNotEmpty()) {
            item(key = "cashflow_categories") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "cat_all") {
                        FilterChip(
                            selected = selectedCategoryId == null,
                            onClick = { selectedCategoryId = null },
                            label = { Text(strings.allCategoriesLabel) }
                        )
                    }
                    items(relevantCategories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = {
                                selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                            },
                            label = { Text(localizedCategoryName(cat.id, cat.name)) }
                        )
                    }
                }
            }
        }

        // Entries List
        if (filteredTransactions.isEmpty()) {
            item(key = "cashflow_empty") {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = if (searchQuery.isNotBlank() || selectedCategoryId != null) {
                        strings.noMatchingEntriesTitle
                    } else if (isExpense) {
                        strings.noExpensesYet
                    } else {
                        strings.noIncomeYet
                    },
                    subtitle = if (searchQuery.isNotBlank() || selectedCategoryId != null) {
                        strings.noMatchingEntriesHint
                    } else {
                        strings.noTransactionsHint
                    }
                )
            }
        } else {
            items(filteredTransactions, key = { it.transaction.id }) { item ->
                CashflowEntryCard(
                    item = item,
                    isExpense = isExpense,
                    isUrdu = isUrdu,
                    onEdit = { onEditTransaction(item) },
                    onDelete = { deleteTarget = item }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(strings.deleteEntryConfirmTitle) },
            text = { Text(strings.deleteEntryConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(target.transaction.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("cashflow_delete_confirm")
                ) {
                    Text(strings.deleteAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(strings.cancelAction)
                }
            }
        )
    }
}

@Composable
private fun CashflowEntryCard(
    item: TransactionWithDetails,
    isExpense: Boolean,
    isUrdu: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val tx = item.transaction
    val accentColor = if (isExpense) ext.expense else ext.income
    val accentContainer = if (isExpense) ext.expenseContainer else ext.incomeContainer
    val signedAmount = if (isExpense) -item.primaryAmountMinor else item.primaryAmountMinor
    val catTitle = localizedCategoryName(tx.categoryId, item.category?.name ?: tx.type)
    val title = tx.description?.takeIf { it.isNotBlank() } ?: catTitle
    val subtitle = if (!tx.description.isNullOrBlank()) {
        "$catTitle · ${item.primaryAccountName} · ${MoneyFormatter.formatDate(tx.transactionDate, isUrdu)}"
    } else {
        "${item.primaryAccountName} · ${MoneyFormatter.formatDate(tx.transactionDate, isUrdu)}"
    }

    HisabCard(
        onClick = onEdit,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cashflow_entry_${tx.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isExpense) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    contentDescription = catTitle,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MoneyText(
                amountMinor = signedAmount,
                currencyCode = tx.currencyCode,
                showSign = true,
                color = accentColor,
                fontSize = 15.sp
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onEdit,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cashflow_edit_${tx.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.editAction,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = strings.editAction,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = onDelete,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cashflow_delete_${tx.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.deleteAction,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = strings.deleteAction,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
