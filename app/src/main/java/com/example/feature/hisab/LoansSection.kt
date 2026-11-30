package com.example.feature.hisab

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.LoanPaymentEntity
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.StatusPill
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.BorrowRequest
import com.example.core.financialengine.EditLoanPaymentRequest
import com.example.core.financialengine.EditLoanRequest
import com.example.core.financialengine.LendRequest
import com.example.core.financialengine.LoanPaymentRequest
import com.example.core.financialengine.LoanSummary
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors
import java.util.Locale

@Composable
fun LoansScreen(
    loans: List<LoanSummary>,
    accounts: List<AccountSummary>,
    defaultCurrency: String,
    onBorrow: (BorrowRequest) -> Unit,
    onLend: (LendRequest) -> Unit,
    onRepay: (LoanPaymentRequest) -> Unit,
    onEditLoan: (EditLoanRequest) -> Unit,
    onReverseLoan: (String) -> Unit,
    onDeleteLoan: (String) -> Unit,
    onEditPayment: (EditLoanPaymentRequest) -> Unit,
    onReversePayment: (String) -> Unit,
    onDeletePayment: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current

    var selectedTab by rememberSaveable { mutableStateOf("LENT") }
    var showAddLoanDialog by remember { mutableStateOf(false) }
    var editTargetLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var paymentTargetLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var reverseTargetLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var deleteTargetLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var editTargetPayment by remember { mutableStateOf<Pair<LoanSummary, LoanPaymentEntity>?>(null) }
    var reverseTargetPayment by remember { mutableStateOf<LoanPaymentEntity?>(null) }
    var deleteTargetPayment by remember { mutableStateOf<LoanPaymentEntity?>(null) }

    val isLentTab = selectedTab == "LENT"
    val visibleLoans = remember(loans, selectedTab) {
        loans.filter { it.loan.direction == selectedTab }
    }
    val activeCurrency = visibleLoans.firstOrNull()?.loan?.currencyCode ?: defaultCurrency
    val tabLoansSameCurrency = visibleLoans.filter {
        it.loan.currencyCode == activeCurrency && it.loan.status != "REVERSED"
    }
    val totalPrincipal = tabLoansSameCurrency.sumOf { it.loan.principalMinor }
    val totalPaidOrReceived = tabLoansSameCurrency.sumOf { it.paidPrincipalMinor }
    val totalRemaining = tabLoansSameCurrency.sumOf { it.remainingPrincipalMinor }

    val tabAccent = if (isLentTab) ext.income else ext.expense
    val tabContainer = if (isLentTab) ext.incomeContainer else ext.expenseContainer

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Contextual Add Button
        item(key = "loans_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.tabLoans,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FilledTonalButton(
                    onClick = { showAddLoanDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    enabled = accounts.isNotEmpty(),
                    modifier = Modifier.testTag("loans_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.addLoan, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Clean 2-Tab Selector: Lent (Where to Get) / Borrowed (Whom to Give)
        item(key = "loans_tabs") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LoanTabButton(
                        title = strings.loansLentTabTitle,
                        subtitle = strings.loansLentSubtitle,
                        selected = isLentTab,
                        accentColor = ext.income,
                        accentContainer = ext.incomeContainer,
                        tag = "loans_tab_lent",
                        onClick = { selectedTab = "LENT" },
                        modifier = Modifier.weight(1f)
                    )
                    LoanTabButton(
                        title = strings.loansBorrowedTabTitle,
                        subtitle = strings.loansBorrowedSubtitle,
                        selected = !isLentTab,
                        accentColor = ext.expense,
                        accentContainer = ext.expenseContainer,
                        tag = "loans_tab_borrowed",
                        onClick = { selectedTab = "BORROWED" },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Tab Summary Card: Principal | Received/Paid | Remaining
        item(key = "loans_summary") {
            HisabCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.originalPrincipal,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amountMinor = totalPrincipal,
                            currencyCode = activeCurrency,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isLentTab) strings.totalReceivedLabel else strings.totalPaidLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amountMinor = totalPaidOrReceived,
                            currencyCode = activeCurrency,
                            color = ext.income,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = strings.remainingPrincipal,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            amountMinor = totalRemaining,
                            currencyCode = activeCurrency,
                            color = tabAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (visibleLoans.isEmpty()) {
            item(key = "loans_empty") {
                EmptyStateCard(
                    icon = Icons.Rounded.Handshake,
                    title = strings.noLoansYet,
                    subtitle = if (isLentTab) strings.noLentLoansHint else strings.noBorrowedLoansHint
                )
            }
        } else {
            items(visibleLoans, key = { it.loan.id }) { summary ->
                LoanDetailCard(
                    summary = summary,
                    isUrdu = isUrdu,
                    onRecordPayment = { paymentTargetLoan = summary },
                    onEditLoan = { editTargetLoan = summary },
                    onReverseLoan = { reverseTargetLoan = summary },
                    onDeleteLoan = { deleteTargetLoan = summary },
                    onEditPayment = { p -> editTargetPayment = summary to p },
                    onReversePayment = { p -> reverseTargetPayment = p },
                    onDeletePayment = { p -> deleteTargetPayment = p }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddLoanDialog && accounts.isNotEmpty()) {
        AddLoanDialog(
            initialDirection = selectedTab,
            accounts = accounts,
            onDismiss = { showAddLoanDialog = false },
            onSubmit = { direction, person, accountId, amountMinor, notes ->
                selectedTab = direction
                if (direction == "BORROWED") {
                    onBorrow(BorrowRequest(person, accountId, amountMinor, notes = notes))
                } else {
                    onLend(LendRequest(person, accountId, amountMinor, notes = notes))
                }
                showAddLoanDialog = false
            }
        )
    }

    editTargetLoan?.let { target ->
        EditLoanDialog(
            loan = target,
            onDismiss = { editTargetLoan = null },
            onSubmit = { personName, principalMinor, notes ->
                onEditLoan(
                    EditLoanRequest(
                        loanId = target.loan.id,
                        personName = personName,
                        principalMinor = principalMinor,
                        dueDate = target.loan.dueDate,
                        notes = notes
                    )
                )
                editTargetLoan = null
            }
        )
    }

    paymentTargetLoan?.let { target ->
        val matchingAccounts = accounts.filter { it.account.currencyCode == target.loan.currencyCode }
            .ifEmpty { accounts }
        if (matchingAccounts.isNotEmpty()) {
            LoanPaymentDialog(
                loan = target,
                accounts = matchingAccounts,
                onDismiss = { paymentTargetLoan = null },
                onSubmit = { accountId, principalMinor, extraMinor, notes ->
                    onRepay(
                        LoanPaymentRequest(
                            loanId = target.loan.id,
                            accountId = accountId,
                            principalAmountMinor = principalMinor,
                            feeAmountMinor = extraMinor,
                            notes = notes
                        )
                    )
                    paymentTargetLoan = null
                }
            )
        }
    }

    reverseTargetLoan?.let { target ->
        AlertDialog(
            onDismissRequest = { reverseTargetLoan = null },
            title = { Text(strings.reverseLoanConfirmTitle) },
            text = { Text(strings.reverseLoanConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onReverseLoan(target.loan.id)
                        reverseTargetLoan = null
                    },
                    modifier = Modifier.testTag("loan_reverse_confirm")
                ) { Text(strings.reverseLoanAction) }
            },
            dismissButton = {
                TextButton(onClick = { reverseTargetLoan = null }) { Text(strings.cancelAction) }
            }
        )
    }

    deleteTargetLoan?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTargetLoan = null },
            title = { Text(strings.deleteLoanConfirmTitle) },
            text = { Text(strings.deleteLoanConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLoan(target.loan.id)
                        deleteTargetLoan = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("loan_delete_confirm")
                ) { Text(strings.deleteAction) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetLoan = null }) { Text(strings.cancelAction) }
            }
        )
    }

    editTargetPayment?.let { (loanSummary, payment) ->
        val matchingAccounts = accounts.filter { it.account.currencyCode == loanSummary.loan.currencyCode }
            .ifEmpty { accounts }
        EditLoanPaymentDialog(
            loan = loanSummary,
            payment = payment,
            accounts = matchingAccounts,
            onDismiss = { editTargetPayment = null },
            onSubmit = { req ->
                onEditPayment(req)
                editTargetPayment = null
            }
        )
    }

    reverseTargetPayment?.let { payment ->
        AlertDialog(
            onDismissRequest = { reverseTargetPayment = null },
            title = { Text(strings.reversePaymentConfirmTitle) },
            text = { Text(strings.reversePaymentConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onReversePayment(payment.id)
                        reverseTargetPayment = null
                    },
                    modifier = Modifier.testTag("payment_reverse_confirm")
                ) { Text(strings.reversePaymentAction) }
            },
            dismissButton = {
                TextButton(onClick = { reverseTargetPayment = null }) { Text(strings.cancelAction) }
            }
        )
    }

    deleteTargetPayment?.let { payment ->
        AlertDialog(
            onDismissRequest = { deleteTargetPayment = null },
            title = { Text(strings.deletePaymentConfirmTitle) },
            text = { Text(strings.deletePaymentConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePayment(payment.id)
                        deleteTargetPayment = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("payment_delete_confirm")
                ) { Text(strings.deleteAction) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetPayment = null }) { Text(strings.cancelAction) }
            }
        )
    }
}

@Composable
private fun LoanTabButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    accentContainer: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentContainer else androidx.compose.ui.graphics.Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accentColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LoanDetailCard(
    summary: LoanSummary,
    isUrdu: Boolean,
    onRecordPayment: () -> Unit,
    onEditLoan: () -> Unit,
    onReverseLoan: () -> Unit,
    onDeleteLoan: () -> Unit,
    onEditPayment: (LoanPaymentEntity) -> Unit,
    onReversePayment: (LoanPaymentEntity) -> Unit,
    onDeletePayment: (LoanPaymentEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val isBorrowed = summary.loan.direction == "BORROWED"
    val isReversed = summary.loan.status == "REVERSED"
    val isSettled = !isReversed && summary.remainingPrincipalMinor == 0L
    val progress = when {
        isReversed -> 1f
        summary.loan.principalMinor > 0 -> {
            (summary.paidPrincipalMinor.toFloat() / summary.loan.principalMinor.toFloat()).coerceIn(0f, 1f)
        }
        else -> 1f
    }

    HisabCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("loan_card_${summary.loan.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.loan.personName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                summary.loan.notes?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                StatusPill(
                    text = when {
                        isReversed -> strings.reversedBadge
                        isSettled -> strings.paidStatus
                        else -> strings.activeStatus
                    },
                    containerColor = when {
                        isReversed -> MaterialTheme.colorScheme.surfaceVariant
                        isSettled -> ext.incomeContainer
                        else -> ext.expenseContainer
                    },
                    contentColor = when {
                        isReversed -> MaterialTheme.colorScheme.onSurfaceVariant
                        isSettled -> ext.income
                        else -> ext.expense
                    }
                )
                IconButton(
                    onClick = onEditLoan,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("loan_edit_${summary.loan.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = strings.editLoan,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDeleteLoan,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("loan_delete_${summary.loan.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.deleteAction,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Principal / Paid or Received / Remaining metrics row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.originalPrincipal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MoneyText(summary.loan.principalMinor, summary.loan.currencyCode, fontSize = 14.sp)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isBorrowed) strings.totalPaidLabel else strings.totalReceivedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MoneyText(summary.paidPrincipalMinor, summary.loan.currencyCode, color = ext.income, fontSize = 14.sp)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(strings.remainingPrincipal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MoneyText(
                    amountMinor = summary.remainingPrincipalMinor,
                    currencyCode = summary.loan.currencyCode,
                    color = if (isReversed) MaterialTheme.colorScheme.onSurfaceVariant else if (isBorrowed) ext.expense else ext.income,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = if (isReversed) MaterialTheme.colorScheme.outline else if (isBorrowed) ext.expense else ext.income,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        // Action Buttons Row (Record Payment/Receipt + Reverse Full Loan)
        if (!isReversed) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (summary.remainingPrincipalMinor > 0L) {
                    FilledTonalButton(
                        onClick = onRecordPayment,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("loan_repay_${summary.loan.id}")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBorrowed) strings.recordPayment else strings.recordReceipt,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onReverseLoan,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("loan_reverse_${summary.loan.id}")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.reverseLoanAction, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Inline Payment Entries List (Always visible when payments exist)
        if (summary.payments.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.paymentHistory,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                summary.payments.forEach { payment ->
                    val totalAmount = payment.principalAmountMinor + payment.interestAmountMinor + payment.feeAmountMinor
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                MoneyText(
                                    amountMinor = totalAmount,
                                    currencyCode = summary.loan.currencyCode,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ext.income
                                )
                                Text(
                                    text = buildString {
                                        append(MoneyFormatter.formatDate(payment.paymentDate, isUrdu))
                                        payment.notes?.takeIf { it.isNotBlank() }?.let {
                                            append(" · ")
                                            append(it)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onEditPayment(payment) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("payment_edit_${payment.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = strings.editPaymentTitle,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onReversePayment(payment) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("payment_undo_${payment.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = strings.reversePaymentAction,
                                        tint = ext.custodyWarning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeletePayment(payment) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("payment_delete_${payment.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.deleteAction,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddLoanDialog(
    initialDirection: String,
    accounts: List<AccountSummary>,
    onDismiss: () -> Unit,
    onSubmit: (direction: String, person: String, accountId: String, amountMinor: Long, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var direction by remember { mutableStateOf(initialDirection) }
    var personName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(accounts.first().account.id) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addLoan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = direction == "LENT",
                        onClick = { direction = "LENT" },
                        label = { Text("${strings.loansLentTabTitle} (${strings.loansLentSubtitle})") }
                    )
                    FilterChip(
                        selected = direction == "BORROWED",
                        onClick = { direction = "BORROWED" },
                        label = { Text("${strings.loansBorrowedTabTitle} (${strings.loansBorrowedSubtitle})") }
                    )
                }
                OutlinedTextField(
                    value = personName,
                    onValueChange = {
                        personName = it
                        errorMessage = null
                    },
                    label = { Text(strings.personNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_add_person_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMessage = null
                    },
                    label = { Text(strings.principalAmountLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_add_amount_input")
                )
                Text(strings.accountLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.account.id,
                            onClick = { selectedAccountId = acc.account.id },
                            label = { Text("${acc.account.name} (${acc.account.currencyCode})") }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = MoneyFormatter.parseToMinor(amountText)
                    when {
                        personName.isBlank() -> errorMessage = strings.personNameRequiredError
                        minor == null -> errorMessage = strings.invalidAmountError
                        else -> onSubmit(direction, personName, selectedAccountId, minor, notes)
                    }
                },
                modifier = Modifier.testTag("loan_add_save_button")
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}

@Composable
private fun EditLoanDialog(
    loan: LoanSummary,
    onDismiss: () -> Unit,
    onSubmit: (personName: String, principalMinor: Long, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var personName by remember(loan.loan.id) { mutableStateOf(loan.loan.personName) }
    var amountText by remember(loan.loan.id) {
        mutableStateOf(formatMinorForEditInput(loan.loan.principalMinor))
    }
    var notes by remember(loan.loan.id) { mutableStateOf(loan.loan.notes.orEmpty()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editLoan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = personName,
                    onValueChange = {
                        personName = it
                        errorMessage = null
                    },
                    label = { Text(strings.personNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_edit_person_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMessage = null
                    },
                    label = { Text("${strings.principalAmountLabel} (${loan.loan.currencyCode})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_edit_amount_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_edit_notes_input")
                )
                errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = MoneyFormatter.parseToMinor(amountText)
                    when {
                        personName.isBlank() -> errorMessage = strings.personNameRequiredError
                        minor == null -> errorMessage = strings.invalidAmountError
                        minor < loan.paidPrincipalMinor -> errorMessage = strings.principalLessThanPaidError
                        else -> onSubmit(personName.trim(), minor, notes.trim().ifEmpty { null })
                    }
                },
                modifier = Modifier.testTag("loan_edit_save_button")
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoanPaymentDialog(
    loan: LoanSummary,
    accounts: List<AccountSummary>,
    onDismiss: () -> Unit,
    onSubmit: (accountId: String, principalMinor: Long, extraMinor: Long, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val isBorrowed = loan.loan.direction == "BORROWED"
    var principalText by remember { mutableStateOf(formatMinorForEditInput(loan.remainingPrincipalMinor)) }
    var extraText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(accounts.first().account.id) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${if (isBorrowed) strings.recordPayment else strings.recordReceipt} · ${loan.loan.personName}")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = principalText,
                    onValueChange = {
                        principalText = it
                        errorMessage = null
                    },
                    label = { Text("${strings.principalAmountLabel} (${loan.loan.currencyCode})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = extraText,
                    onValueChange = { extraText = it },
                    label = { Text(strings.interestFeeLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(strings.accountLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.account.id,
                            onClick = { selectedAccountId = acc.account.id },
                            label = { Text(acc.account.name) }
                        )
                    }
                }
                errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val principal = MoneyFormatter.parseToMinor(principalText)
                    val extra = MoneyFormatter.parseToMinor(extraText, allowZero = true) ?: 0L
                    when {
                        principal == null -> errorMessage = strings.invalidAmountError
                        principal > loan.remainingPrincipalMinor -> errorMessage = strings.invalidAmountError
                        else -> onSubmit(selectedAccountId, principal, extra, notes.trim().ifEmpty { null })
                    }
                }
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditLoanPaymentDialog(
    loan: LoanSummary,
    payment: LoanPaymentEntity,
    accounts: List<AccountSummary>,
    onDismiss: () -> Unit,
    onSubmit: (EditLoanPaymentRequest) -> Unit
) {
    val strings = LocalAppStrings.current
    var principalText by remember(payment.id) {
        mutableStateOf(formatMinorForEditInput(payment.principalAmountMinor))
    }
    var extraText by remember(payment.id) {
        val extra = payment.interestAmountMinor + payment.feeAmountMinor
        mutableStateOf(if (extra > 0L) formatMinorForEditInput(extra) else "")
    }
    var notes by remember(payment.id) { mutableStateOf(payment.notes.orEmpty()) }
    var selectedAccountId by remember(payment.id) {
        mutableStateOf(
            accounts.firstOrNull { it.account.id == payment.accountId }?.account?.id
                ?: accounts.first().account.id
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val maxPrincipalAllowed = loan.remainingPrincipalMinor + payment.principalAmountMinor

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.editPaymentTitle} · ${loan.loan.personName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = principalText,
                    onValueChange = {
                        principalText = it
                        errorMessage = null
                    },
                    label = { Text("${strings.principalAmountLabel} (${loan.loan.currencyCode})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = extraText,
                    onValueChange = { extraText = it },
                    label = { Text(strings.interestFeeLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(strings.accountLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.account.id,
                            onClick = { selectedAccountId = acc.account.id },
                            label = { Text(acc.account.name) }
                        )
                    }
                }
                errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val principal = MoneyFormatter.parseToMinor(principalText)
                    val extra = MoneyFormatter.parseToMinor(extraText, allowZero = true) ?: 0L
                    when {
                        principal == null -> errorMessage = strings.invalidAmountError
                        principal > maxPrincipalAllowed -> errorMessage = strings.invalidAmountError
                        else -> onSubmit(
                            EditLoanPaymentRequest(
                                paymentId = payment.id,
                                accountId = selectedAccountId,
                                principalAmountMinor = principal,
                                feeAmountMinor = extra,
                                notes = notes.trim().ifEmpty { null },
                                paymentDate = payment.paymentDate
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("payment_edit_save")
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}

private fun formatMinorForEditInput(minor: Long): String {
    return if (minor % 100L == 0L) {
        (minor / 100L).toString()
    } else {
        String.format(Locale.US, "%.2f", minor / 100.0)
    }
}
