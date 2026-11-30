package com.example.feature.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CategoryEntity
import com.example.core.database.ReminderEntity
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.SectionHeader
import com.example.core.designsystem.StatusPill
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.CurrencyTotals
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.feature.entry.EntryMode
import com.example.ui.theme.LocalExtendedColors

@Composable
fun DashboardScreen(
    userName: String,
    currentLanguage: String,
    totals: CurrencyTotals,
    accounts: List<AccountSummary>,
    recentTransactions: List<TransactionWithDetails>,
    pendingReminders: List<ReminderEntity>,
    onToggleLanguage: () -> Unit,
    onQuickAction: (EntryMode) -> Unit,
    onAccountClick: (String) -> Unit,
    onSeeAllAccounts: () -> Unit,
    onSeeAllLedger: () -> Unit,
    onOpenCustody: () -> Unit,
    onOpenReminders: () -> Unit,
    onSelectCurrency: (String) -> Unit = {},
    categories: List<CategoryEntity> = emptyList()
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current
    var showAllTimeTotals by remember { mutableStateOf(false) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSearchTypeName by rememberSaveable { mutableStateOf(HomeSearchType.ALL.name) }
    var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedSearchType = remember(selectedSearchTypeName) {
        runCatching { HomeSearchType.valueOf(selectedSearchTypeName) }.getOrDefault(HomeSearchType.ALL)
    }

    val isSearchActive = searchQuery.isNotBlank() ||
        selectedSearchType != HomeSearchType.ALL ||
        selectedCategoryId != null

    val clearSearchFilters: () -> Unit = {
        searchQuery = ""
        selectedSearchTypeName = HomeSearchType.ALL.name
        selectedCategoryId = null
    }

    BackHandler(enabled = isSearchActive) {
        clearSearchFilters()
    }

    val filteredEntries = remember(
        recentTransactions,
        searchQuery,
        selectedSearchType,
        selectedCategoryId,
        strings
    ) {
        if (!isSearchActive) {
            emptyList()
        } else {
            filterHomeCashflowEntries(
                transactions = recentTransactions,
                query = searchQuery,
                selectedType = selectedSearchType,
                selectedCategoryId = selectedCategoryId,
                strings = strings
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (userName.isNotBlank()) "${strings.appName} · $userName" else strings.appName,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.offlineFirstBadge,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    )
                }

                Surface(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("dashboard_language_toggle")
                ) {
                    Text(
                        text = if (currentLanguage == "ur") "English" else "اردو",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }

        // 1b. Home Search & Category Filter Bar
        item(key = "home_search_bar") {
            HomeSearchAndFilterSection(
                searchQuery = searchQuery,
                selectedType = selectedSearchType,
                selectedCategoryId = selectedCategoryId,
                categories = categories,
                onQueryChange = { searchQuery = it },
                onSelectType = { newType ->
                    selectedSearchTypeName = newType.name
                    if (selectedCategoryId != null && newType != HomeSearchType.ALL) {
                        val catType = categories.firstOrNull { it.id == selectedCategoryId }?.type
                        val expectedType = if (newType == HomeSearchType.INCOME) "INCOME" else "EXPENSE"
                        if (catType != null && catType != expectedType) {
                            selectedCategoryId = null
                        }
                    }
                },
                onSelectCategory = { selectedCategoryId = it },
                onClearAll = clearSearchFilters
            )
        }

        if (isSearchActive) {
            item(key = "home_search_summary") {
                HomeSearchResultsSummary(
                    results = filteredEntries,
                    fallbackCurrencyCode = totals.currencyCode,
                    onClearFilters = clearSearchFilters
                )
            }

            if (filteredEntries.isEmpty()) {
                item(key = "home_search_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.SearchOff,
                        title = strings.noMatchingEntriesTitle,
                        subtitle = strings.noMatchingEntriesHint,
                        modifier = Modifier.testTag("home_search_empty_state")
                    )
                }
            } else {
                items(filteredEntries, key = { "search_${it.transaction.id}" }) { item ->
                    DashboardTransactionRow(item = item, onClick = onSeeAllLedger)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        } else {
        // 2. Hero Available Personal Balance Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ext.heroStart, ext.heroEnd)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.availableBalance,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        val canSwitchCurrency = totals.availableCurrencies.size > 1
                        Surface(
                            onClick = {
                                if (canSwitchCurrency) {
                                    val idx = totals.availableCurrencies.indexOf(totals.currencyCode)
                                    val next = totals.availableCurrencies[(idx + 1) % totals.availableCurrencies.size]
                                    onSelectCurrency(next)
                                }
                            },
                            enabled = canSwitchCurrency,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.testTag("dashboard_currency_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = totals.currencyCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                if (canSwitchCurrency) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = strings.currencySetting,
                                        tint = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    MoneyText(
                        amountMinor = totals.availablePersonalMinor,
                        currencyCode = totals.currencyCode,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.testTag("dashboard_available_balance")
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.16f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroSubMetric(
                            label = strings.totalCashInAccounts,
                            amountMinor = totals.totalActualCashMinor,
                            currencyCode = totals.currencyCode,
                            modifier = Modifier.weight(1f)
                        )
                        HeroSubMetric(
                            label = strings.reservedForGoals,
                            amountMinor = totals.totalReservedForGoalsMinor,
                            currencyCode = totals.currencyCode,
                            modifier = Modifier.weight(1f)
                        )
                        HeroSubMetric(
                            label = strings.custodyHeld,
                            amountMinor = totals.totalCustodyPhysicallyHeldMinor,
                            currencyCode = totals.currencyCode,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Income & Expenses Summary Cards (This Month / All Time toggle)
        item {
            val displayedIncome = if (showAllTimeTotals) totals.allTimeIncomeMinor else totals.monthlyIncomeMinor
            val displayedExpense = if (showAllTimeTotals) totals.allTimeExpenseMinor else totals.monthlyExpenseMinor
            val incomeTitle = if (showAllTimeTotals) strings.totalIncomeLabel else strings.monthlyIncome
            val expenseTitle = if (showAllTimeTotals) strings.totalExpensesLabel else strings.monthlyExpenses

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !showAllTimeTotals,
                        onClick = { showAllTimeTotals = false },
                        label = { Text(strings.thisMonthLabel, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("dashboard_period_month")
                    )
                    FilterChip(
                        selected = showAllTimeTotals,
                        onClick = { showAllTimeTotals = true },
                        label = { Text(strings.allTimeLabel, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("dashboard_period_all")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HisabCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(ext.incomeContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = incomeTitle,
                                    tint = ext.income,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = incomeTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        MoneyText(
                            amountMinor = displayedIncome,
                            currencyCode = totals.currencyCode,
                            fontSize = 18.sp,
                            color = ext.income,
                            modifier = Modifier.testTag("dashboard_income_total")
                        )
                    }

                    HisabCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(ext.expenseContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = expenseTitle,
                                    tint = ext.expense,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = expenseTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        MoneyText(
                            amountMinor = displayedExpense,
                            currencyCode = totals.currencyCode,
                            fontSize = 18.sp,
                            color = ext.expense,
                            modifier = Modifier.testTag("dashboard_expense_total")
                        )
                    }
                }
            }
        }

        // 4. Quick Actions Row (4 primary actions)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.quickActions)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = strings.addIncome,
                        icon = Icons.Rounded.Add,
                        containerColor = ext.incomeContainer,
                        contentColor = ext.income,
                        onClick = { onQuickAction(EntryMode.INCOME) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_income")
                    )
                    QuickActionTile(
                        label = strings.addExpense,
                        icon = Icons.Rounded.Remove,
                        containerColor = ext.expenseContainer,
                        contentColor = ext.expense,
                        onClick = { onQuickAction(EntryMode.EXPENSE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_expense")
                    )
                    QuickActionTile(
                        label = strings.transfer,
                        icon = Icons.Rounded.SwapHoriz,
                        containerColor = ext.infoContainer,
                        contentColor = ext.info,
                        onClick = { onQuickAction(EntryMode.TRANSFER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_transfer")
                    )
                    QuickActionTile(
                        label = strings.adjustBalance,
                        icon = Icons.Rounded.Tune,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = { onQuickAction(EntryMode.ADJUSTMENT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_adjust_balance")
                    )
                }
            }
        }

        // 5. Custody Temporary Personal Use Alert (if any)
        if (totals.totalCustodyPersonalUseMinor > 0L) {
            item {
                HisabCard(
                    onClick = onOpenCustody,
                    containerColor = ext.custodyWarningContainer,
                    borderColor = ext.custodyWarning.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = strings.custodyAlertTitle,
                            tint = ext.custodyWarning,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.custodyAlertTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.custodyAlertBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        MoneyText(
                            amountMinor = totals.totalCustodyPersonalUseMinor,
                            currencyCode = totals.currencyCode,
                            color = ext.expense,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // 6. Pending Reminders Banner (if any)
        if (pendingReminders.isNotEmpty()) {
            item {
                HisabCard(
                    onClick = onOpenReminders,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = strings.dueRemindersTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.dueRemindersTitle} (${pendingReminders.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = pendingReminders.first().title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 7. Accounts Horizontal Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = strings.yourAccounts,
                    actionLabel = strings.seeAll,
                    onActionClick = onSeeAllAccounts
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(accounts, key = { it.account.id }) { summary ->
                        val icon = when (summary.account.subtype) {
                            "BANK" -> Icons.Rounded.AccountBalance
                            "MOBILE_WALLET" -> Icons.Rounded.Payments
                            else -> Icons.Rounded.AccountBalanceWallet
                        }
                        HisabCard(
                            onClick = { onAccountClick(summary.account.id) },
                            modifier = Modifier.width(176.dp),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = summary.account.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            MoneyText(
                                amountMinor = summary.actualBalanceMinor,
                                currencyCode = summary.account.currencyCode,
                                fontSize = 17.sp
                            )
                            if (summary.reservedForGoalsMinor > 0L) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${strings.availablePersonal}: ${
                                        MoneyFormatter.format(
                                            summary.availablePersonalMinor,
                                            summary.account.currencyCode,
                                            isUrdu
                                        )
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Recent Activity
        item {
            SectionHeader(
                title = strings.recentActivity,
                actionLabel = strings.seeAll,
                onActionClick = onSeeAllLedger
            )
        }

        if (recentTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = strings.noTransactionsYet,
                    subtitle = strings.noTransactionsHint
                )
            }
        } else {
            items(recentTransactions.take(6), key = { it.transaction.id }) { item ->
                DashboardTransactionRow(item = item, onClick = onSeeAllLedger)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HeroSubMetric(
    label: String,
    amountMinor: Long,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MoneyText(
            amountMinor = amountMinor,
            currencyCode = currencyCode,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(56.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DashboardTransactionRow(
    item: TransactionWithDetails,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val isUrdu = LocalIsUrdu.current
    val tx = item.transaction

    val isPositive = tx.type == "INCOME" || tx.type == "LOAN_BORROW"
    val isExpense = tx.type == "EXPENSE" || tx.type == "LOAN_LEND"
    val tintColor = when {
        isPositive -> ext.income
        isExpense -> ext.expense
        tx.type == "CUSTODY" -> ext.custodyWarning
        else -> ext.info
    }
    val bgColor = when {
        isPositive -> ext.incomeContainer
        isExpense -> ext.expenseContainer
        tx.type == "CUSTODY" -> ext.custodyWarningContainer
        else -> ext.infoContainer
    }
    val signedAmount = if (isExpense) -item.primaryAmountMinor else item.primaryAmountMinor
    val catTitle = localizedCategoryName(
        tx.categoryId,
        item.category?.name ?: tx.type.replace("_", " ")
    )
    val hasCustomDescription = !tx.description.isNullOrBlank()
    val subtitleText = if (hasCustomDescription) {
        "$catTitle · ${item.primaryAccountName} · ${MoneyFormatter.formatDate(tx.transactionDate, isUrdu)}"
    } else {
        "${item.primaryAccountName} · ${MoneyFormatter.formatDate(tx.transactionDate, isUrdu)}"
    }

    HisabCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isPositive -> Icons.Rounded.ArrowDownward
                        isExpense -> Icons.Rounded.ArrowUpward
                        tx.type == "TRANSFER" -> Icons.Rounded.SwapHoriz
                        else -> Icons.Rounded.Tune
                    },
                    contentDescription = catTitle,
                    tint = tintColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tx.description?.takeIf { it.isNotBlank() } ?: catTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tx.status == "REVERSED") {
                        StatusPill(
                            text = strings.reversedBadge,
                            containerColor = ext.expenseContainer,
                            contentColor = ext.expense
                        )
                    }
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MoneyText(
                amountMinor = signedAmount,
                currencyCode = tx.currencyCode,
                showSign = isPositive || isExpense,
                color = tintColor,
                fontSize = 15.sp
            )
        }
    }
}
