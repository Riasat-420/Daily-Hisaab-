package com.example.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CategoryEntity
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.localization.AppStrings
import com.example.core.localization.EnStrings
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.UrStrings
import com.example.ui.theme.LocalExtendedColors

enum class HomeSearchType {
    ALL,
    EXPENSE,
    INCOME
}

/**
 * Pure filter for Home screen expense & income search by keyword, entry type, and category.
 * Matches keywords case-insensitively across description, localized English/Urdu category names,
 * custom category names, account name, and entry type labels.
 */
fun filterHomeCashflowEntries(
    transactions: List<TransactionWithDetails>,
    query: String,
    selectedType: HomeSearchType,
    selectedCategoryId: String?,
    strings: AppStrings = EnStrings
): List<TransactionWithDetails> {
    val trimmedQuery = query.trim()

    return transactions.filter { item ->
        val tx = item.transaction
        val isCashflow = tx.type == "EXPENSE" || tx.type == "INCOME"
        if (!isCashflow) return@filter false

        val typeMatches = when (selectedType) {
            HomeSearchType.ALL -> true
            HomeSearchType.EXPENSE -> tx.type == "EXPENSE"
            HomeSearchType.INCOME -> tx.type == "INCOME"
        }
        if (!typeMatches) return@filter false

        val categoryMatches = selectedCategoryId == null || tx.categoryId == selectedCategoryId
        if (!categoryMatches) return@filter false

        if (trimmedQuery.isEmpty()) return@filter true

        val catId = tx.categoryId
        val activeCategoryName = catId?.let { strings.categoryNames[it] }.orEmpty()
        val enCategoryName = catId?.let { EnStrings.categoryNames[it] }.orEmpty()
        val urCategoryName = catId?.let { UrStrings.categoryNames[it] }.orEmpty()
        val rawCategoryName = item.category?.name.orEmpty()
        val localizedType = if (tx.type == "INCOME") strings.addIncome else strings.addExpense
        val enType = if (tx.type == "INCOME") EnStrings.addIncome else EnStrings.addExpense
        val urType = if (tx.type == "INCOME") UrStrings.addIncome else UrStrings.addExpense

        tx.description.orEmpty().contains(trimmedQuery, ignoreCase = true) ||
            activeCategoryName.contains(trimmedQuery, ignoreCase = true) ||
            enCategoryName.contains(trimmedQuery, ignoreCase = true) ||
            urCategoryName.contains(trimmedQuery, ignoreCase = true) ||
            rawCategoryName.contains(trimmedQuery, ignoreCase = true) ||
            item.primaryAccountName.contains(trimmedQuery, ignoreCase = true) ||
            tx.type.contains(trimmedQuery, ignoreCase = true) ||
            localizedType.contains(trimmedQuery, ignoreCase = true) ||
            enType.contains(trimmedQuery, ignoreCase = true) ||
            urType.contains(trimmedQuery, ignoreCase = true)
    }
}

@Composable
fun HomeSearchAndFilterSection(
    searchQuery: String,
    selectedType: HomeSearchType,
    selectedCategoryId: String?,
    categories: List<CategoryEntity>,
    onQueryChange: (String) -> Unit,
    onSelectType: (HomeSearchType) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val focusManager = LocalFocusManager.current
    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedType != HomeSearchType.ALL ||
        selectedCategoryId != null

    val visibleCategories = categories.filter { category ->
        when (selectedType) {
            HomeSearchType.ALL -> category.type == "EXPENSE" || category.type == "INCOME"
            HomeSearchType.EXPENSE -> category.type == "EXPENSE"
            HomeSearchType.INCOME -> category.type == "INCOME"
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = strings.homeSearchPlaceholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.homeSearchPlaceholder,
                    tint = if (hasActiveFilters) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("home_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.clearFiltersAction
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_search_input")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasActiveFilters) {
                item(key = "filter_all_reset") {
                    FilterChip(
                        selected = false,
                        onClick = {
                            focusManager.clearFocus()
                            onClearAll()
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        label = {
                            Text(
                                text = strings.clearFiltersAction,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.clearFiltersAction,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("home_search_reset_filters")
                    )
                }
            }

            item(key = "filter_type_expense") {
                val isSelected = selectedType == HomeSearchType.EXPENSE
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onSelectType(
                            if (isSelected) HomeSearchType.ALL else HomeSearchType.EXPENSE
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    label = {
                        Text(
                            text = strings.addExpense,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = if (isSelected) ext.expense else ext.expense.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        selectedContainerColor = ext.expenseContainer,
                        selectedLabelColor = ext.expense
                    ),
                    modifier = Modifier.testTag("home_filter_type_expense")
                )
            }

            item(key = "filter_type_income") {
                val isSelected = selectedType == HomeSearchType.INCOME
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onSelectType(
                            if (isSelected) HomeSearchType.ALL else HomeSearchType.INCOME
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    label = {
                        Text(
                            text = strings.addIncome,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = if (isSelected) ext.income else ext.income.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        selectedContainerColor = ext.incomeContainer,
                        selectedLabelColor = ext.income
                    ),
                    modifier = Modifier.testTag("home_filter_type_income")
                )
            }

            items(visibleCategories, key = { "cat_${it.id}" }) { category ->
                val isSelected = selectedCategoryId == category.id
                val isIncomeCat = category.type == "INCOME"
                val accentColor = if (isIncomeCat) ext.income else ext.expense
                val catLabel = localizedCategoryName(category.id, category.name)

                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onSelectCategory(if (isSelected) null else category.id)
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        selectedContainerColor = if (isIncomeCat) ext.incomeContainer else ext.expenseContainer,
                        selectedLabelColor = accentColor,
                        selectedLeadingIconColor = accentColor
                    ),
                    label = {
                        Text(
                            text = catLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                        }
                    },
                    modifier = Modifier.testTag("home_filter_category_${category.id}")
                )
            }
        }
    }
}

@Composable
fun HomeSearchResultsSummary(
    results: List<TransactionWithDetails>,
    fallbackCurrencyCode: String,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current

    val activeCurrency = results.firstOrNull()?.transaction?.currencyCode ?: fallbackCurrencyCode
    val sameCurrencyResults = results.filter { it.transaction.currencyCode == activeCurrency }
    val matchedIncomeMinor = sameCurrencyResults
        .filter { it.transaction.type == "INCOME" && it.transaction.status == "POSTED" }
        .sumOf { it.primaryAmountMinor }
    val matchedExpenseMinor = sameCurrencyResults
        .filter { it.transaction.type == "EXPENSE" && it.transaction.status == "POSTED" }
        .sumOf { it.primaryAmountMinor }

    HisabCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_search_results_summary"),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${strings.matchingEntriesLabel} (${results.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(
                onClick = onClearFilters,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("home_search_summary_clear")
            ) {
                Text(
                    text = strings.clearFiltersAction,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (matchedIncomeMinor > 0L || matchedExpenseMinor > 0L) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (matchedIncomeMinor > 0L) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.addIncome,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amountMinor = matchedIncomeMinor,
                            currencyCode = activeCurrency,
                            showSign = true,
                            color = ext.income,
                            fontSize = 14.sp
                        )
                    }
                }
                if (matchedExpenseMinor > 0L) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.addExpense,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amountMinor = -matchedExpenseMinor,
                            currencyCode = activeCurrency,
                            showSign = true,
                            color = ext.expense,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
