package com.example.feature.ledger

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors

@Composable
fun TransactionsScreen(
    transactions: List<TransactionWithDetails>,
    onReverseTransaction: (transactionId: String, reason: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var expandedTxId by remember { mutableStateOf<String?>(null) }
    var confirmReverseTx by remember { mutableStateOf<TransactionWithDetails?>(null) }

    val filters = listOf(
        "ALL" to strings.filterAll,
        "INCOME" to strings.filterIncome,
        "EXPENSE" to strings.filterExpense,
        "TRANSFER" to strings.filterTransfer,
        "LOAN" to strings.filterLoan,
        "CUSTODY" to strings.filterCustody,
        "BALANCE_ADJUSTMENT" to strings.filterAdjustment
    )

    val filtered = remember(transactions, searchQuery, selectedFilter) {
        transactions.filter { item ->
            val typeOk = when (selectedFilter) {
                "ALL" -> true
                "LOAN" -> item.transaction.type.startsWith("LOAN")
                else -> item.transaction.type == selectedFilter
            }
            val queryOk = searchQuery.isBlank() ||
                item.transaction.description.orEmpty().contains(searchQuery, ignoreCase = true) ||
                item.primaryAccountName.contains(searchQuery, ignoreCase = true) ||
                item.transaction.type.contains(searchQuery, ignoreCase = true)
            typeOk && queryOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.ledgerTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchTransactions) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("ledger_filter_${key.lowercase()}")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = strings.noTransactionsYet,
                    subtitle = strings.noTransactionsHint
                )
            }
        } else {
            items(filtered, key = { it.transaction.id }) { item ->
                LedgerTransactionCard(
                    item = item,
                    expanded = expandedTxId == item.transaction.id,
                    onToggleExpand = {
                        expandedTxId = if (expandedTxId == item.transaction.id) null else item.transaction.id
                    },
                    onReverseClick = { confirmReverseTx = item }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    confirmReverseTx?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmReverseTx = null },
            title = { Text(strings.reverseConfirmTitle) },
            text = { Text(strings.reverseConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onReverseTransaction(target.transaction.id, "Reversed from ledger")
                        confirmReverseTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.reverseTransaction)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReverseTx = null }) { Text(strings.cancelAction) }
            }
        )
    }
}

@Composable
private fun LedgerTransactionCard(
    item: TransactionWithDetails,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onReverseClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current
    val tx = item.transaction

    val isExpense = tx.type == "EXPENSE" || tx.type == "LOAN_LEND"
    val isIncome = tx.type == "INCOME" || tx.type == "LOAN_BORROW"
    val amountColor = when {
        isIncome -> ext.income
        isExpense -> ext.expense
        else -> MaterialTheme.colorScheme.onSurface
    }
    val categoryTitle = localizedCategoryName(tx.categoryId, tx.type.replace("_", " "))

    HisabCard(onClick = onToggleExpand, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tx.description?.takeIf { it.isNotBlank() } ?: categoryTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (tx.status == "REVERSED") {
                        StatusPill(
                            text = strings.reversedBadge,
                            containerColor = ext.expenseContainer,
                            contentColor = ext.expense
                        )
                    }
                    if (item.attachments.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = strings.receiptPhotoLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "${item.primaryAccountName} · ${MoneyFormatter.formatDateTime(tx.transactionDate, isUrdu)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            MoneyText(
                amountMinor = if (isExpense) -item.primaryAmountMinor else item.primaryAmountMinor,
                currencyCode = tx.currencyCode,
                showSign = isIncome || isExpense,
                color = amountColor,
                fontSize = 15.sp
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ext.income,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.doubleEntryBalanced,
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.income
                    )
                }

                // Double-Entry Debit / Credit Table
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.accountLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.4f))
                    Text(strings.debitLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(strings.creditLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                }
                item.entries.forEach { leg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = leg.accountName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1.4f)
                        )
                        Text(
                            text = if (leg.entry.debitMinor > 0) MoneyFormatter.format(leg.entry.debitMinor, tx.currencyCode, isUrdu) else "—",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (leg.entry.debitMinor > 0) ext.income else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (leg.entry.creditMinor > 0) MoneyFormatter.format(leg.entry.creditMinor, tx.currencyCode, isUrdu) else "—",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (leg.entry.creditMinor > 0) ext.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (item.attachments.isNotEmpty()) {
                    item.attachments.forEach { att ->
                        val bmp = remember(att.filePath) {
                            runCatching { BitmapFactory.decodeFile(att.filePath) }.getOrNull()
                        }
                        if (bmp != null) {
                            Text(
                                text = strings.receiptPhotoLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = strings.receiptPhotoLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }

                if (tx.status == "POSTED" && tx.type != "REVERSAL") {
                    OutlinedButton(
                        onClick = onReverseClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.padding(horizontal = 3.dp))
                        Text(strings.reverseTransaction)
                    }
                }
            }
        }
    }
}
