package com.example.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.AuditLogEntity
import com.example.core.database.BackupRecordEntity
import com.example.core.database.CategoryEntity
import com.example.core.database.CurrencyEntity
import com.example.core.database.DailyHisabDatabase
import com.example.core.database.RecurringRuleEntity
import com.example.core.database.ReminderEntity
import com.example.core.database.SyncQueueEntity
import com.example.core.datastore.AppPreferences
import com.example.core.datastore.UserPrefsState
import com.example.core.financialengine.AccountSummary
import com.example.core.financialengine.BackupService
import com.example.core.financialengine.BalanceAdjustmentRequest
import com.example.core.financialengine.BorrowRequest
import com.example.core.financialengine.BudgetSummary
import com.example.core.financialengine.CurrencyTotals
import com.example.core.financialengine.CustodyOperationRequest
import com.example.core.financialengine.CustodyPersonSummary
import com.example.core.financialengine.DefaultFinancialTransactionService
import com.example.core.financialengine.EditAccountRequest
import com.example.core.financialengine.EditGoalAllocationRequest
import com.example.core.financialengine.EditLoanPaymentRequest
import com.example.core.financialengine.EditLoanRequest
import com.example.core.financialengine.ExpenseRequest
import com.example.core.financialengine.FinancialReportSummary
import com.example.core.financialengine.FinancialTransactionService
import com.example.core.financialengine.GoalAllocationRequest
import com.example.core.financialengine.IncomeRequest
import com.example.core.financialengine.LendRequest
import com.example.core.financialengine.LoanPaymentRequest
import com.example.core.financialengine.LoanSummary
import com.example.core.financialengine.RecurringRuleRequest
import com.example.core.financialengine.SavingsGoalSummary
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.financialengine.TransferRequest
import com.example.core.financialengine.UpdateCashflowTransactionRequest
import com.example.core.firebase.FirebaseSyncRepository
import com.example.core.firebase.signOutGoogle
import com.example.data.repository.DailyHisabRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = DailyHisabDatabase.getInstance(application)
    private val prefs = AppPreferences(application)
    private val txService: FinancialTransactionService = DefaultFinancialTransactionService(db)
    private val repository = DailyHisabRepository(db)
    private val backupService = BackupService(application, db)

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val userPrefs: StateFlow<UserPrefsState> = prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPrefsState())

    private val activeCurrencyFlow = prefs.prefsFlow.map { it.currencyCode }.distinctUntilChanged()

    val currencies: StateFlow<List<CurrencyEntity>> = repository.currencies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val accounts: StateFlow<List<AccountSummary>> = repository.accountSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedAccounts: StateFlow<List<AccountSummary>> = repository.archivedAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<TransactionWithDetails>> = repository.transactionsWithDetails
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val loans: StateFlow<List<LoanSummary>> = repository.loanSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val custodyPeople: StateFlow<List<CustodyPersonSummary>> = repository.custodySummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalSummary>> = repository.savingsGoalSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val budgets: StateFlow<List<BudgetSummary>> = repository.budgetSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recurringRules: StateFlow<List<RecurringRuleEntity>> = repository.recurringRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val syncQueue: StateFlow<List<SyncQueueEntity>> = repository.syncQueue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val backupRecords: StateFlow<List<BackupRecordEntity>> = repository.backupRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dashboardTotals: StateFlow<CurrencyTotals> = repository.observeDashboardTotals(activeCurrencyFlow)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            CurrencyTotals("PKR", 0L, 0L, 0L, 0L, 0L, 0L, 0L)
        )

    val reportSummary: StateFlow<FinancialReportSummary> = repository.observeReportSummary(activeCurrencyFlow)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            FinancialReportSummary("PKR", 0L, 0L, 0L, 0L, 0L, 0L, emptyList(), emptyList())
        )

    init {
        viewModelScope.launch {
            txService.ensureSeeded()
            prefs.prefsFlow.collect { state ->
                if (!_prefsLoaded.value) {
                    _isUnlocked.value = !state.pinEnabled
                    _prefsLoaded.value = true
                }
            }
        }
    }

    fun verifyPin(enteredPin: String): Boolean {
        val ok = prefs.verifyPin(enteredPin, userPrefs.value.pinHash)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { prefs.setLanguage(code) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch { prefs.setCurrencyCode(code) }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { prefs.setUserName(name) }
    }

    fun enablePin(pin: String) {
        viewModelScope.launch {
            prefs.setPin(pin)
            _isUnlocked.value = true
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            prefs.disablePin()
            _isUnlocked.value = true
        }
    }

    fun completeOnboarding(
        userName: String,
        languageCode: String,
        currencyCode: String,
        openingCashMinor: Long
    ) {
        viewModelScope.launch {
            txService.createStarterAccounts(currencyCode, openingCashMinor)
            prefs.completeOnboarding(userName, languageCode, currencyCode)
        }
    }

    fun completeOnboardingFromCloud(
        userName: String,
        languageCode: String,
        currencyCode: String
    ) {
        viewModelScope.launch {
            txService.ensureSeeded(currencyCode)
            val existingUserAccounts = db.accountDao().getAllAccounts().filter { !it.isSystemAccount }
            if (existingUserAccounts.isEmpty()) {
                txService.createStarterAccounts(currencyCode, 0L)
            }
            prefs.completeOnboarding(userName, languageCode, currencyCode)
        }
    }

    fun createAccount(
        name: String,
        subtype: String,
        currencyCode: String,
        openingBalanceMinor: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            txService.createAccount(name, subtype, currencyCode, openingBalanceMinor)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Failed to create account") }
        }
    }

    fun renameAccount(accountId: String, newName: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.renameAccount(accountId, newName)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Failed to rename account") }
        }
    }

    fun updateAccount(request: EditAccountRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.updateAccount(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Failed to update account") }
        }
    }

    fun deleteAccount(accountId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.deleteAccount(accountId)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Cannot delete account") }
        }
    }

    fun setAccountArchived(accountId: String, archived: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.setAccountArchived(accountId, archived)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Failed to update account") }
        }
    }

    fun createCustomCategory(name: String, type: String, onCreated: (CategoryEntity) -> Unit = {}) {
        viewModelScope.launch {
            txService.createCustomCategory(name, type)
                .onSuccess { onCreated(it) }
                .onFailure { emitMessage(it.message ?: "Could not create category") }
        }
    }

    suspend fun saveReceiptFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = getApplication<Application>()
            val dir = File(ctx.filesDir, "receipts").apply { if (!exists()) mkdirs() }
            val dest = File(dir, "${UUID.randomUUID()}.jpg")
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest.absolutePath
        }.getOrNull()
    }

    fun addIncome(request: IncomeRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.addIncome(request)
                .onSuccess { tx ->
                    if (tx.currencyCode != userPrefs.value.currencyCode) {
                        prefs.setCurrencyCode(tx.currencyCode)
                    }
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Could not post income") }
        }
    }

    fun addExpense(request: ExpenseRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.addExpense(request)
                .onSuccess { tx ->
                    if (tx.currencyCode != userPrefs.value.currencyCode) {
                        prefs.setCurrencyCode(tx.currencyCode)
                    }
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Could not post expense") }
        }
    }

    fun updateCashflowTransaction(request: UpdateCashflowTransactionRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.updateCashflowTransaction(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not update entry") }
        }
    }

    fun deleteTransaction(transactionId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.deleteTransaction(transactionId)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not delete entry") }
        }
    }

    fun transfer(request: TransferRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.transfer(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Transfer failed") }
        }
    }

    fun adjustBalance(request: BalanceAdjustmentRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.adjustBalance(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Balance adjustment failed") }
        }
    }

    fun borrowMoney(request: BorrowRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.borrowMoney(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not record borrowed loan") }
        }
    }

    fun lendMoney(request: LendRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.lendMoney(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not record lent loan") }
        }
    }

    fun repayLoan(request: LoanPaymentRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.repayLoan(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not record loan payment") }
        }
    }

    fun updateLoan(request: EditLoanRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.updateLoan(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not update loan") }
        }
    }

    fun reverseLoan(loanId: String, reason: String = "Loan reversed", onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.reverseLoan(loanId, reason)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not reverse loan") }
        }
    }

    fun deleteLoan(loanId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.deleteLoan(loanId)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not delete loan") }
        }
    }

    fun updateLoanPayment(request: EditLoanPaymentRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.updateLoanPayment(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not update payment") }
        }
    }

    fun reverseLoanPayment(paymentId: String, reason: String = "Payment reversed", onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.reverseLoanPayment(paymentId, reason)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not undo payment") }
        }
    }

    fun deleteLoanPayment(paymentId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.deleteLoanPayment(paymentId)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not delete payment") }
        }
    }

    fun createCustodyPerson(
        name: String,
        contactRef: String?,
        currencyCode: String,
        notes: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            txService.createCustodyPerson(name, contactRef, currencyCode, notes)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not add custody person") }
        }
    }

    fun updateCustodyPerson(
        personId: String,
        name: String,
        contactRef: String?,
        notes: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            txService.updateCustodyPerson(personId, name, contactRef, notes)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not update custody person") }
        }
    }

    fun recordCustodyOperation(request: CustodyOperationRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.recordCustodyOperation(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Custody operation failed") }
        }
    }

    fun createSavingsGoal(name: String, targetMinor: Long, currencyCode: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.createSavingsGoal(name, targetMinor, currencyCode)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not create savings goal") }
        }
    }

    fun updateSavingsGoal(goalId: String, name: String, targetMinor: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.updateSavingsGoal(goalId, name, targetMinor)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not update savings goal") }
        }
    }

    fun deleteSavingsGoal(goalId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.deleteSavingsGoal(goalId)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not delete savings goal") }
        }
    }

    fun recordGoalAllocation(request: GoalAllocationRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.recordGoalAllocation(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Goal allocation failed") }
        }
    }

    fun updateGoalAllocation(request: EditGoalAllocationRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.updateGoalAllocation(request)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not update allocation") }
        }
    }

    fun deleteGoalAllocation(allocationId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.deleteGoalAllocation(allocationId)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not delete allocation") }
        }
    }

    fun addBudget(categoryId: String, amountMinor: Long, currencyCode: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.addBudget(categoryId, amountMinor, currencyCode)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not add budget") }
        }
    }

    fun updateBudget(budgetId: String, categoryId: String, amountMinor: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.updateBudget(budgetId, categoryId, amountMinor)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not update budget") }
        }
    }

    fun deleteBudget(budgetId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            txService.deleteBudget(budgetId)
                .onSuccess { onDone() }
                .onFailure { emitMessage(it.message ?: "Could not delete budget") }
        }
    }

    fun reverseTransaction(transactionId: String, reason: String) {
        viewModelScope.launch {
            txService.reverseTransaction(transactionId, reason)
                .onFailure { emitMessage(it.message ?: "Reversal failed") }
        }
    }

    fun exportBackup(uri: Uri, passphrase: String?, successMsg: String) {
        viewModelScope.launch {
            backupService.exportToUri(uri, passphrase)
                .onSuccess {
                    prefs.updateLastBackupTimestamp(it.backupDate)
                    emitMessage(successMsg)
                }
                .onFailure { emitMessage(it.message ?: "Backup export failed") }
        }
    }

    fun restoreBackup(uri: Uri, passphrase: String?, successMsg: String) {
        viewModelScope.launch {
            backupService.restoreFromUri(uri, passphrase)
                .onSuccess { emitMessage("$successMsg ($it)") }
                .onFailure { emitMessage(it.message ?: "Restore failed — check passphrase or file") }
        }
    }

    fun resetAccountData(successMsg: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val appCtx = getApplication<Application>()
            if (Firebase.auth.currentUser != null) {
                val syncRepo = FirebaseSyncRepository(appCtx, db)
                syncRepo.wipeCloudUserData(deleteUserProfileDoc = false)
            }
            txService.resetAccountData(userPrefs.value.currencyCode)
                .onSuccess {
                    emitMessage(successMsg)
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Failed to reset account data") }
        }
    }

    fun deleteAccountCompletely(successMsg: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val appCtx = getApplication<Application>()
            val currentUser = Firebase.auth.currentUser
            if (currentUser != null) {
                val syncRepo = FirebaseSyncRepository(appCtx, db)
                syncRepo.wipeCloudUserData(deleteUserProfileDoc = true)
                runCatching { currentUser.delete().await() }
                runCatching { signOutGoogle(appCtx) }
            }
            txService.wipeLocalDataForAccountDeletion()
                .onSuccess {
                    prefs.clearAllPreferences()
                    _isUnlocked.value = true
                    emitMessage(successMsg)
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Failed to delete account") }
        }
    }

    private fun emitMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }
}
