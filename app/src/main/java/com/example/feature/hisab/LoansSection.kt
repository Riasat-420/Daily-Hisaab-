package com.example.feature.hisab

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.StatusPill
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.BorrowRequest
import com.example.core.financialengine.LendRequest
import com.example.core.financialengine.LoanPaymentRequest
import com.example.core.financialengine.LoanSummary
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors

@Composable
fun LoansSection(
    loans: List<LoanSummary>,
    accounts: List<AccountSummary>,
    onBorrow: (BorrowRequest) -> Unit,
    onLend: (LendRequest) -> Unit,
    onRepay: (LoanPaymentRequest) -> Unit
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current

    var directionFilter by remember { mutableStateOf("BORROWED") }
    var showAddLoanDialog by remember { mutableStateOf(false) }
    var paymentTargetLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var expandedLoanId by remember { mutableStateOf<String?>(null) }

    val visibleLoans = loans.filter { it.loan.direction == directionFilter }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = directionFilter == "BORROWED",
                    onClick = { directionFilter = "BORROWED" },
                    label = { Text(strings.loansBorrowed) },
                    modifier = Modifier.testTag("loans_filter_borrowed")
                )
                FilterChip(
                    selected = directionFilter == "LENT",
                    onClick = { directionFilter = "LENT" },
                    label = { Text(strings.loansLent) },
                    modifier = Modifier.testTag("loans_filter_lent")
                )
            }
            FilledTonalButton(
                onClick = { showAddLoanDialog = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("loans_add_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.addLoan, style = MaterialTheme.typography.labelLarge)
            }
        }

        if (visibleLoans.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Handshake,
                title = strings.noLoansYet,
                subtitle = strings.noLoansHint
            )
        } else {
            visibleLoans.forEach { summary ->
                val isBorrowed = summary.loan.direction == "BORROWED"
                val progress = if (summary.loan.principalMinor > 0) {
                    (summary.paidPrincipalMinor.toFloat() / summary.loan.principalMinor.toFloat()).coerceIn(0f, 1f)
                } else 1f
                val isExpanded = expandedLoanId == summary.loan.id

                HisabCard(
                    onClick = { expandedLoanId = if (isExpanded) null else summary.loan.id },
                    modifier = Modifier.fillMaxWidth()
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
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.originalPrincipal}: ${
                                    MoneyFormatter.format(summary.loan.principalMinor, summary.loan.currencyCode, isUrdu)
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = if (summary.remainingPrincipalMinor == 0L) strings.paidStatus else strings.activeStatus,
                            containerColor = if (summary.remainingPrincipalMinor == 0L) ext.incomeContainer else ext.expenseContainer,
                            contentColor = if (summary.remainingPrincipalMinor == 0L) ext.income else ext.expense
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = if (isBorrowed) ext.expense else ext.income,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(strings.remainingPrincipal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(
                                amountMinor = summary.remainingPrincipalMinor,
                                currencyCode = summary.loan.currencyCode,
                                color = if (isBorrowed) ext.expense else ext.income,
                                fontSize = 17.sp
                            )
                        }
                        if (summary.remainingPrincipalMinor > 0L) {
                            FilledTonalButton(
                                onClick = { paymentTargetLoan = summary },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("loan_repay_${summary.loan.id}")
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.recordPayment)
                            }
                        }
                    }

                    AnimatedVisibility(visible = isExpanded && summary.payments.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(strings.paymentHistory, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            summary.payments.forEach { payment ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = MoneyFormatter.formatDate(payment.paymentDate, isUrdu),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    MoneyText(
                                        amountMinor = payment.principalAmountMinor + payment.interestAmountMinor + payment.feeAmountMinor,
                                        currencyCode = summary.loan.currencyCode,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddLoanDialog && accounts.isNotEmpty()) {
        AddLoanDialog(
            initialDirection = directionFilter,
            accounts = accounts,
            onDismiss = { showAddLoanDialog = false },
            onSubmit = { direction, person, accountId, amountMinor, notes ->
                if (direction == "BORROWED") {
                    onBorrow(BorrowRequest(person, accountId, amountMinor, notes = notes))
                } else {
                    onLend(LendRequest(person, accountId, amountMinor, notes = notes))
                }
                showAddLoanDialog = false
            }
        )
    }

    paymentTargetLoan?.let { target ->
        val matchingAccounts = accounts.filter { it.account.currencyCode == target.loan.currencyCode }
        if (matchingAccounts.isNotEmpty()) {
            LoanPaymentDialog(
                loan = target,
                accounts = matchingAccounts,
                onDismiss = { paymentTargetLoan = null },
                onSubmit = { accountId, principalMinor, extraMinor ->
                    onRepay(
                        LoanPaymentRequest(
                            loanId = target.loan.id,
                            accountId = accountId,
                            principalAmountMinor = principalMinor,
                            feeAmountMinor = extraMinor
                        )
                    )
                    paymentTargetLoan = null
                }
            )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addLoan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = direction == "BORROWED",
                        onClick = { direction = "BORROWED" },
                        label = { Text(strings.loansBorrowed) }
                    )
                    FilterChip(
                        selected = direction == "LENT",
                        onClick = { direction = "LENT" },
                        label = { Text(strings.loansLent) }
                    )
                }
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = { Text(strings.personNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(strings.principalAmountLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = MoneyFormatter.parseToMinor(amountText)
                    if (personName.isNotBlank() && minor != null) {
                        onSubmit(direction, personName, selectedAccountId, minor, notes)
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
private fun LoanPaymentDialog(
    loan: LoanSummary,
    accounts: List<AccountSummary>,
    onDismiss: () -> Unit,
    onSubmit: (accountId: String, principalMinor: Long, extraMinor: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    var principalText by remember { mutableStateOf((loan.remainingPrincipalMinor / 100).toString()) }
    var extraText by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(accounts.first().account.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.recordPayment} · ${loan.loan.personName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it },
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val principal = MoneyFormatter.parseToMinor(principalText)
                    val extra = MoneyFormatter.parseToMinor(extraText, allowZero = true) ?: 0L
                    if (principal != null) {
                        onSubmit(selectedAccountId, principal, extra)
                    }
                }
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}
