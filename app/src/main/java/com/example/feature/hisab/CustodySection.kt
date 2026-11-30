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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.CustodyOperationRequest
import com.example.core.financialengine.CustodyPersonSummary
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.MoneyFormatter
import com.example.ui.theme.LocalExtendedColors

@Composable
fun CustodySection(
    custodyPeople: List<CustodyPersonSummary>,
    accounts: List<AccountSummary>,
    defaultCurrency: String,
    onAddPerson: (name: String, contactRef: String?, currencyCode: String, notes: String?) -> Unit,
    onEditPerson: (personId: String, name: String, contactRef: String?, notes: String?) -> Unit,
    onRecordOperation: (CustodyOperationRequest) -> Unit
) {
    val strings = LocalAppStrings.current
    val isUrdu = LocalIsUrdu.current
    val ext = LocalExtendedColors.current

    var showAddPersonDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<CustodyPersonSummary?>(null) }
    var actionTarget by remember { mutableStateOf<CustodyPersonSummary?>(null) }
    var expandedPersonId by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            FilledTonalButton(
                onClick = { showAddPersonDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("custody_add_person_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.addCustodyPerson)
            }
        }

        if (custodyPeople.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Shield,
                title = strings.noCustodyYet,
                subtitle = strings.noCustodyHint
            )
        } else {
            custodyPeople.forEach { summary ->
                val isExpanded = expandedPersonId == summary.person.id
                val cur = summary.person.currencyCode

                HisabCard(
                    onClick = { expandedPersonId = if (isExpanded) null else summary.person.id },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summary.person.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            summary.person.contactReference?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { editTarget = summary },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("custody_edit_${summary.person.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = strings.editCustodyPerson,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            FilledTonalButton(
                                onClick = { actionTarget = summary },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("custody_action_${summary.person.id}")
                            ) {
                                Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.recordCustodyAction, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Distinct 4-metric Custody Accounting Grid (Section 5.6)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustodyMetricTile(
                            label = strings.custodyLiability,
                            amountMinor = summary.custodyLiabilityMinor,
                            currencyCode = cur,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        CustodyMetricTile(
                            label = strings.physicallyHeld,
                            amountMinor = summary.physicallyHeldMinor,
                            currencyCode = cur,
                            containerColor = ext.incomeContainer,
                            valueColor = ext.income,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustodyMetricTile(
                            label = strings.tempPersonalUse,
                            amountMinor = summary.temporaryPersonalUseMinor,
                            currencyCode = cur,
                            containerColor = if (summary.temporaryPersonalUseMinor > 0L) ext.expenseContainer else MaterialTheme.colorScheme.surfaceVariant,
                            valueColor = if (summary.temporaryPersonalUseMinor > 0L) ext.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        CustodyMetricTile(
                            label = strings.spentForOwner,
                            amountMinor = summary.spentForOwnerMinor,
                            currencyCode = cur,
                            containerColor = ext.infoContainer,
                            valueColor = ext.info,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(visible = isExpanded && summary.transactions.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(strings.custodyHistory, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            summary.transactions.forEach { ct ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${custodyTypeLabel(ct.type)} · ${MoneyFormatter.formatDate(ct.date, isUrdu)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MoneyText(
                                        amountMinor = ct.amountMinor,
                                        currencyCode = cur,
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

    if (showAddPersonDialog) {
        AddCustodyPersonDialog(
            defaultCurrency = defaultCurrency,
            onDismiss = { showAddPersonDialog = false },
            onCreate = { name, contact, currency, notes ->
                onAddPerson(name, contact, currency, notes)
                showAddPersonDialog = false
            }
        )
    }

    editTarget?.let { target ->
        EditCustodyPersonDialog(
            person = target,
            onDismiss = { editTarget = null },
            onSave = { name, contact, notes ->
                onEditPerson(target.person.id, name, contact, notes)
                editTarget = null
            }
        )
    }

    actionTarget?.let { target ->
        val matchingAccounts = accounts.filter { it.account.currencyCode == target.person.currencyCode }
        if (matchingAccounts.isNotEmpty()) {
            CustodyActionDialog(
                person = target,
                accounts = matchingAccounts,
                onDismiss = { actionTarget = null },
                onSubmit = { type, accountId, amountMinor, notes ->
                    onRecordOperation(
                        CustodyOperationRequest(
                            personId = target.person.id,
                            accountId = accountId,
                            type = type,
                            amountMinor = amountMinor,
                            notes = notes
                        )
                    )
                    actionTarget = null
                }
            )
        }
    }
}

@Composable
private fun CustodyMetricTile(
    label: String,
    amountMinor: Long,
    currencyCode: String,
    containerColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MoneyText(
                amountMinor = amountMinor,
                currencyCode = currencyCode,
                color = valueColor,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun custodyTypeLabel(type: String): String {
    val s = LocalAppStrings.current
    return when (type) {
        "RECEIVED" -> s.custodyReceived
        "RETURNED" -> s.custodyReturned
        "SPENT_FOR_OWNER" -> s.custodySpentForOwner
        "TEMPORARY_PERSONAL_USE" -> s.custodyTempPersonalUse
        "REPLENISHED" -> s.custodyReplenished
        else -> s.custodyAdjustment
    }
}

@Composable
private fun AddCustodyPersonDialog(
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onCreate: (name: String, contactRef: String?, currencyCode: String, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addCustodyPerson) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text(strings.personNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text(strings.contactRefLabel) },
                    singleLine = true,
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
                    if (name.isNotBlank()) {
                        onCreate(name, contact, defaultCurrency, notes)
                    } else {
                        errorMessage = strings.personNameRequiredError
                    }
                }
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}

@Composable
private fun EditCustodyPersonDialog(
    person: CustodyPersonSummary,
    onDismiss: () -> Unit,
    onSave: (name: String, contactRef: String?, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember(person.person.id) { mutableStateOf(person.person.name) }
    var contact by remember(person.person.id) { mutableStateOf(person.person.contactReference.orEmpty()) }
    var notes by remember(person.person.id) { mutableStateOf(person.person.notes.orEmpty()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editCustodyPerson) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text(strings.personNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custody_edit_name_input")
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text(strings.contactRefLabel) },
                    singleLine = true,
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
                    if (name.isNotBlank()) {
                        onSave(name.trim(), contact.trim().ifEmpty { null }, notes.trim().ifEmpty { null })
                    } else {
                        errorMessage = strings.personNameRequiredError
                    }
                },
                modifier = Modifier.testTag("custody_edit_save_button")
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustodyActionDialog(
    person: CustodyPersonSummary,
    accounts: List<AccountSummary>,
    onDismiss: () -> Unit,
    onSubmit: (type: String, accountId: String, amountMinor: Long, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedType by remember { mutableStateOf("RECEIVED") }
    var selectedAccountId by remember { mutableStateOf(accounts.first().account.id) }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val types = listOf(
        "RECEIVED" to strings.custodyReceived,
        "RETURNED" to strings.custodyReturned,
        "SPENT_FOR_OWNER" to strings.custodySpentForOwner,
        "TEMPORARY_PERSONAL_USE" to strings.custodyTempPersonalUse,
        "REPLENISHED" to strings.custodyReplenished,
        "ADJUSTMENT" to strings.custodyAdjustment
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.recordCustodyAction} · ${person.person.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    types.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedType == key,
                            onClick = { selectedType = key },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("${strings.amountLabel} (${person.person.currencyCode})") },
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
                    if (minor != null) {
                        onSubmit(selectedType, selectedAccountId, minor, notes)
                    }
                }
            ) { Text(strings.saveAction) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelAction) }
        }
    )
}
