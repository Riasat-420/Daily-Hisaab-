package com.example.feature.hisab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.database.CategoryEntity
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.BorrowRequest
import com.example.core.financialengine.BudgetSummary
import com.example.core.financialengine.CustodyOperationRequest
import com.example.core.financialengine.CustodyPersonSummary
import com.example.core.financialengine.EditLoanRequest
import com.example.core.financialengine.GoalAllocationRequest
import com.example.core.financialengine.LendRequest
import com.example.core.financialengine.LoanPaymentRequest
import com.example.core.financialengine.LoanSummary
import com.example.core.financialengine.SavingsGoalSummary
import com.example.core.localization.LocalAppStrings

@Composable
fun HisabHubScreen(
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    accounts: List<AccountSummary>,
    expenseCategories: List<CategoryEntity>,
    loans: List<LoanSummary>,
    custodyPeople: List<CustodyPersonSummary>,
    savingsGoals: List<SavingsGoalSummary>,
    budgets: List<BudgetSummary>,
    defaultCurrency: String,
    onBorrow: (BorrowRequest) -> Unit,
    onLend: (LendRequest) -> Unit,
    onRepayLoan: (LoanPaymentRequest) -> Unit,
    onEditLoan: (EditLoanRequest) -> Unit,
    onAddCustodyPerson: (String, String?, String, String?) -> Unit,
    onEditCustodyPerson: (String, String, String?, String?) -> Unit,
    onRecordCustodyOp: (CustodyOperationRequest) -> Unit,
    onCreateGoal: (String, Long, String) -> Unit,
    onRecordAllocation: (GoalAllocationRequest) -> Unit,
    onAddBudget: (String, Long, String) -> Unit,
    onDeleteBudget: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val tabs = listOf(strings.tabLoans, strings.tabCustody, strings.tabSavings, strings.tabBudgets)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = strings.hisabTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTabIndex.coerceIn(0, tabs.lastIndex),
            containerColor = MaterialTheme.colorScheme.background,
            edgePadding = 16.dp
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { onSelectTab(index) },
                    text = { Text(title) },
                    modifier = Modifier.testTag("hisab_tab_$index")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                when (selectedTabIndex) {
                    0 -> LoansSection(
                        loans = loans,
                        accounts = accounts,
                        onBorrow = onBorrow,
                        onLend = onLend,
                        onRepay = onRepayLoan,
                        onEditLoan = onEditLoan
                    )
                    1 -> CustodySection(
                        custodyPeople = custodyPeople,
                        accounts = accounts,
                        defaultCurrency = defaultCurrency,
                        onAddPerson = onAddCustodyPerson,
                        onEditPerson = onEditCustodyPerson,
                        onRecordOperation = onRecordCustodyOp
                    )
                    2 -> SavingsSection(
                        goals = savingsGoals,
                        accounts = accounts,
                        defaultCurrency = defaultCurrency,
                        onCreateGoal = onCreateGoal,
                        onRecordAllocation = onRecordAllocation
                    )
                    else -> BudgetsSection(
                        budgets = budgets,
                        expenseCategories = expenseCategories,
                        defaultCurrency = defaultCurrency,
                        onAddBudget = onAddBudget,
                        onDeleteBudget = onDeleteBudget
                    )
                }
            }
        }
    }
}
