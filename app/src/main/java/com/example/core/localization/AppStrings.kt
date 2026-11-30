package com.example.core.localization

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
interface AppStrings {
    val appName: String
    val tagline: String
    val offlineFirstBadge: String
    // Onboarding
    val onboardingTitle: String
    val onboardingSubtitle: String
    val chooseLanguage: String
    val chooseCurrency: String
    val openingCashLabel: String
    val openingCashHint: String
    val yourNameLabel: String
    val yourNameHint: String
    val startOfflineCta: String
    val noAccountRequired: String
    // Bottom Nav
    val navHome: String
    val navAccounts: String
    val navLedger: String
    val navHisab: String
    val navMore: String
    // Dashboard
    val availableBalance: String
    val totalCashInAccounts: String
    val reservedForGoals: String
    val custodyHeld: String
    val monthlyIncome: String
    val monthlyExpenses: String
    val quickActions: String
    val addIncome: String
    val addExpense: String
    val transfer: String
    val adjustBalance: String
    val yourAccounts: String
    val recentActivity: String
    val seeAll: String
    val custodyAlertTitle: String
    val custodyAlertBody: String
    val dueRemindersTitle: String
    val noTransactionsYet: String
    val noTransactionsHint: String
    // Entry forms
    val amountLabel: String
    val descriptionLabel: String
    val accountLabel: String
    val fromAccountLabel: String
    val toAccountLabel: String
    val categoryLabel: String
    val actualBalanceLabel: String
    val currentRecordedBalance: String
    val differenceLabel: String
    val adjustmentReasonLabel: String
    val adjustmentReasonHint: String
    val saveAction: String
    val cancelAction: String
    val invalidAmountError: String
    val selectDifferentAccountsError: String
    val reasonRequiredError: String
    // Accounts
    val accountsTitle: String
    val addAccount: String
    val accountNameLabel: String
    val accountTypeLabel: String
    val openingBalanceLabel: String
    val typeCash: String
    val typeBank: String
    val typeMobileWallet: String
    val typeSavings: String
    val actualBalance: String
    val allocatedToGoals: String
    val availablePersonal: String
    val reconcileBalance: String
    val accountLedger: String
    val noAccountsYet: String
    // Ledger
    val ledgerTitle: String
    val searchTransactions: String
    val filterAll: String
    val filterIncome: String
    val filterExpense: String
    val filterTransfer: String
    val filterLoan: String
    val filterCustody: String
    val filterAdjustment: String
    val doubleEntryBalanced: String
    val debitLabel: String
    val creditLabel: String
    val reverseTransaction: String
    val reversedBadge: String
    val reverseConfirmTitle: String
    val reverseConfirmBody: String
    // Hisab Hub (Loans, Custody, Savings, Budgets)
    val hisabTitle: String
    val tabLoans: String
    val tabCustody: String
    val tabSavings: String
    val tabBudgets: String
    // Loans
    val loansBorrowed: String
    val loansLent: String
    val addLoan: String
    val personNameLabel: String
    val principalAmountLabel: String
    val notesLabel: String
    val recordPayment: String
    val remainingPrincipal: String
    val originalPrincipal: String
    val interestFeeLabel: String
    val paidStatus: String
    val activeStatus: String
    val noLoansYet: String
    val noLoansHint: String
    val paymentHistory: String
    // Custody (Amanat)
    val addCustodyPerson: String
    val custodyLiability: String
    val physicallyHeld: String
    val tempPersonalUse: String
    val spentForOwner: String
    val recordCustodyAction: String
    val custodyReceived: String
    val custodyReturned: String
    val custodySpentForOwner: String
    val custodyTempPersonalUse: String
    val custodyReplenished: String
    val custodyAdjustment: String
    val contactRefLabel: String
    val noCustodyYet: String
    val noCustodyHint: String
    val custodyHistory: String
    // Savings Goals
    val addSavingsGoal: String
    val goalNameLabel: String
    val targetAmountLabel: String
    val allocateMoney: String
    val releaseReservation: String
    val virtualReservationNote: String
    val noGoalsYet: String
    val noGoalsHint: String
    val allocatedLabel: String
    val targetLabel: String
    // Budgets
    val addBudget: String
    val monthlyLimitLabel: String
    val spentLabel: String
    val remainingLabel: String
    val overBudgetLabel: String
    val noBudgetsYet: String
    val noBudgetsHint: String
    // More / Reports / Reminders / Backup / Audit / Settings
    val moreTitle: String
    val reportsTitle: String
    val reportsSubtitle: String
    val remindersTitle: String
    val remindersSubtitle: String
    val auditTitle: String
    val auditSubtitle: String
    val backupTitle: String
    val backupSubtitle: String
    val settingsTitle: String
    val settingsSubtitle: String
    val netSavingsLabel: String
    val expenseByCategory: String
    val monthlyCashflow: String
    val addReminder: String
    val reminderTitleLabel: String
    val dueInDaysLabel: String
    val markDone: String
    val completedStatus: String
    val pendingStatus: String
    val noRemindersYet: String
    val auditHistoryEmpty: String
    val pendingSyncEvents: String
    val localModeActive: String
    // Backup
    val exportBackupCta: String
    val restoreBackupCta: String
    val backupPassphraseLabel: String
    val backupPassphraseHint: String
    val backupHistoryTitle: String
    val noBackupsYet: String
    val backupSuccessMsg: String
    val restoreSuccessMsg: String
    val backupSecurityNote: String
    // Settings & PIN
    val languageSetting: String
    val themeSetting: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val currencySetting: String
    val pinLockSetting: String
    val pinLockEnabled: String
    val pinLockDisabled: String
    val setPinTitle: String
    val enterPinPrompt: String
    val wrongPinError: String
    val unlockAction: String
    val profileNameSetting: String
    // Recurring Rules
    val recurringTitle: String
    val recurringSubtitle: String
    val addRecurringRule: String
    val frequencyLabel: String
    val freqDaily: String
    val freqWeekly: String
    val freqMonthly: String
    val nextDueDateLabel: String
    val runDueNow: String
    val noRecurringYet: String
    val noRecurringHint: String
    val pausedStatus: String
    val recurringPostedMsg: String
    // Receipt Attachments
    val attachReceipt: String
    val receiptAttached: String
    val removeReceipt: String
    val receiptPhotoLabel: String
    // Cross-Currency Transfers
    val exchangeRateLabel: String
    val convertedAmountLabel: String
    val valuationDateLabel: String
    val fxRateRequiredError: String
    val crossCurrencyTransferNote: String
    // Account Rename / Archive & Custom Categories
    val renameAccount: String
    val archiveAccount: String
    val unarchiveAccount: String
    val archivedAccountsTitle: String
    val archiveConfirmBody: String
    val addCustomCategory: String
    val categoryNameLabel: String
    // Notifications & Operating Mode
    val dailyAutomationSetting: String
    val dailyAutomationHint: String
    val operatingModeTitle: String
    val operatingModeDetail: String
    val notificationPermissionGranted: String
    val enableNotificationsAction: String
    // Cloud Sync & Google Sign-In
    val cloudSyncTitle: String
    val cloudModeOfflineLabel: String
    val cloudModeActiveLabel: String
    val cloudOptionalBadge: String
    val cloudConnectedBadge: String
    val cloudSyncSignedOutHint: String
    val signInWithGoogleCta: String
    val signingInLabel: String
    val signOutCta: String
    val cloudSyncNowCta: String
    val cloudSyncingLabel: String
    val cloudLoadingLabel: String
    val cloudLastSyncedLabel: String
    val cloudSyncSuccessMsg: String
    val operatingModeCloudTitle: String
    val operatingModeCloudDetail: String
    // Expense / Income Entry Screen
    val newExpenseTitle: String
    val newIncomeTitle: String
    val dateLabel: String
    val todayLabel: String
    val yesterdayLabel: String
    val pickDateAction: String
    val postExpenseAction: String
    val postIncomeAction: String
    val categoryRequiredError: String
    // Edit Loan / Custody & Dashboard Period & Onboarding Restore
    val editLoan: String
    val editCustodyPerson: String
    val personNameRequiredError: String
    val principalLessThanPaidError: String
    val thisMonthLabel: String
    val allTimeLabel: String
    val totalIncomeLabel: String
    val totalExpensesLabel: String
    val onboardingRestoreTitle: String
    val onboardingRestoreSubtitle: String
    val onboardingRestoreCta: String
    val restoringCloudDataLabel: String
    val cloudRestoredBannerMsg: String
    // Home Screen Search & Category Filter
    val homeSearchPlaceholder: String
    val allCategoriesLabel: String
    val clearFiltersAction: String
    val matchingEntriesLabel: String
    val noMatchingEntriesTitle: String
    val noMatchingEntriesHint: String
    // New 5-Tab Nav & Quick Actions
    val navExpenses: String
    val navIncome: String
    val navLoans: String
    val navProfile: String
    val quickLoan: String
    val quickGoal: String
    // Cashflow List & Entry Edit/Delete
    val allExpensesTitle: String
    val allIncomeTitle: String
    val noExpensesYet: String
    val noIncomeYet: String
    val editExpenseTitle: String
    val editIncomeTitle: String
    val updateExpenseAction: String
    val updateIncomeAction: String
    val editAction: String
    val deleteAction: String
    val deleteEntryConfirmTitle: String
    val deleteEntryConfirmBody: String
    // Loans 2-Tab, Reversal & Payment Edit/Undo/Delete
    val loansLentTabTitle: String
    val loansBorrowedTabTitle: String
    val loansLentSubtitle: String
    val loansBorrowedSubtitle: String
    val totalPaidLabel: String
    val totalReceivedLabel: String
    val recordReceipt: String
    val reverseLoanAction: String
    val reverseLoanConfirmTitle: String
    val reverseLoanConfirmBody: String
    val deleteLoanConfirmTitle: String
    val deleteLoanConfirmBody: String
    val editPaymentTitle: String
    val reversePaymentAction: String
    val reversePaymentConfirmTitle: String
    val reversePaymentConfirmBody: String
    val deletePaymentConfirmTitle: String
    val deletePaymentConfirmBody: String
    val noLentLoansHint: String
    val noBorrowedLoansHint: String
    // Accounts Edit/Delete
    val editAccount: String
    val deleteAccountAction: String
    val deleteAccountConfirmTitle: String
    val deleteAccountConfirmBody: String
    // Goals & Budgets Edit/Delete
    val goalsAndBudgetsTitle: String
    val goalsAndBudgetsSubtitle: String
    val editGoal: String
    val deleteGoalConfirmTitle: String
    val deleteGoalConfirmBody: String
    val editBudget: String
    val deleteBudgetConfirmTitle: String
    val deleteBudgetConfirmBody: String
    val goalHistoryLabel: String
    val editAllocationTitle: String
    val deleteAllocationConfirmTitle: String
    // Profile/Settings & Danger Zone
    val profileSettingsTitle: String
    val accountsMenuSubtitle: String
    val dangerZoneTitle: String
    val dangerZoneSubtitle: String
    val resetAccountDataAction: String
    val resetAccountDataTitle: String
    val resetAccountDataBody: String
    val resetConfirmWordHint: String
    val deleteUserAccountAction: String
    val deleteUserAccountTitle: String
    val deleteUserAccountBody: String
    val deleteConfirmWordHint: String
    val accountDataResetMsg: String
    val accountDeletedMsg: String
    // Category translations helper
    val categoryNames: Map<String, String>
}

object EnStrings : AppStrings {
    override val appName = "Daily Hisab"
    override val tagline = "Every Rupee. Every Responsibility. One Place."
    override val offlineFirstBadge = "Offline-First · Local Ledger"
    override val onboardingTitle = "Welcome to Daily Hisab"
    override val onboardingSubtitle = "Track cash, bank accounts, loans, custody (Amanat), savings goals, and budgets privately on your phone — no registration required."
    override val chooseLanguage = "Language / زبان"
    override val chooseCurrency = "Primary Currency"
    override val openingCashLabel = "Starting Cash in Hand (Optional)"
    override val openingCashHint = "e.g. 25000"
    override val yourNameLabel = "Your Name (Optional)"
    override val yourNameHint = "e.g. Ali"
    override val startOfflineCta = "Start Offline Ledger"
    override val noAccountRequired = "Works 100% offline. Your data stays on your device."
    override val navHome = "Home"
    override val navAccounts = "Accounts"
    override val navLedger = "Ledger"
    override val navHisab = "Hisab"
    override val navMore = "More"
    override val availableBalance = "Available Balance"
    override val totalCashInAccounts = "In Accounts"
    override val reservedForGoals = "Goal Reserves"
    override val custodyHeld = "Custody Held"
    override val monthlyIncome = "Monthly Income"
    override val monthlyExpenses = "Monthly Expenses"
    override val quickActions = "Quick Actions"
    override val addIncome = "Income"
    override val addExpense = "Expense"
    override val transfer = "Transfer"
    override val adjustBalance = "Reconcile"
    override val yourAccounts = "Accounts"
    override val recentActivity = "Recent Ledger"
    override val seeAll = "See all"
    override val custodyAlertTitle = "Custody (Amanat) Notice"
    override val custodyAlertBody = "Temporary personal use of custody funds needs replenishment:"
    override val dueRemindersTitle = "Pending Reminders"
    override val noTransactionsYet = "No ledger entries yet"
    override val noTransactionsHint = "Record your first income or expense to start your balanced hisab."
    override val amountLabel = "Amount"
    override val descriptionLabel = "Description / Note"
    override val accountLabel = "Account"
    override val fromAccountLabel = "From Account"
    override val toAccountLabel = "To Account"
    override val categoryLabel = "Category"
    override val actualBalanceLabel = "Actual Physical Balance"
    override val currentRecordedBalance = "Recorded Balance"
    override val differenceLabel = "Difference"
    override val adjustmentReasonLabel = "Reconciliation Reason"
    override val adjustmentReasonHint = "e.g. Cash spent but not recorded"
    override val saveAction = "Post Entry"
    override val cancelAction = "Cancel"
    override val invalidAmountError = "Enter a valid amount greater than zero"
    override val selectDifferentAccountsError = "Select two different accounts with the same currency"
    override val reasonRequiredError = "Please enter a reason for the audit log"
    override val accountsTitle = "Accounts"
    override val addAccount = "Add Account"
    override val accountNameLabel = "Account Name"
    override val accountTypeLabel = "Account Type"
    override val openingBalanceLabel = "Opening Balance"
    override val typeCash = "Cash"
    override val typeBank = "Bank Account"
    override val typeMobileWallet = "Mobile Wallet"
    override val typeSavings = "Savings Account"
    override val actualBalance = "Actual Balance"
    override val allocatedToGoals = "Reserved for Goals"
    override val availablePersonal = "Available Personal"
    override val reconcileBalance = "Adjust Balance"
    override val accountLedger = "Account Ledger"
    override val noAccountsYet = "No accounts yet"
    override val ledgerTitle = "Double-Entry Ledger"
    override val searchTransactions = "Search transactions..."
    override val filterAll = "All"
    override val filterIncome = "Income"
    override val filterExpense = "Expense"
    override val filterTransfer = "Transfer"
    override val filterLoan = "Loans"
    override val filterCustody = "Custody"
    override val filterAdjustment = "Adjustments"
    override val doubleEntryBalanced = "Balanced · ∑ Debits = ∑ Credits"
    override val debitLabel = "Debit"
    override val creditLabel = "Credit"
    override val reverseTransaction = "Reverse Entry"
    override val reversedBadge = "Reversed"
    override val reverseConfirmTitle = "Reverse Posted Entry?"
    override val reverseConfirmBody = "Accounting records are never silently deleted. This creates an equal reversal entry and preserves audit history."
    override val hisabTitle = "Responsibilities"
    override val tabLoans = "Loans"
    override val tabCustody = "Custody"
    override val tabSavings = "Savings"
    override val tabBudgets = "Budgets"
    override val loansBorrowed = "Borrowed (I Owe)"
    override val loansLent = "Lent (Owed to Me)"
    override val addLoan = "Add Loan"
    override val personNameLabel = "Person Name"
    override val principalAmountLabel = "Principal Amount"
    override val notesLabel = "Notes"
    override val recordPayment = "Record Payment"
    override val remainingPrincipal = "Remaining"
    override val originalPrincipal = "Principal"
    override val interestFeeLabel = "Interest / Fee (Optional)"
    override val paidStatus = "Settled"
    override val activeStatus = "Active"
    override val noLoansYet = "No loans recorded"
    override val noLoansHint = "Track money you borrow or lend with payment history and derived balances."
    override val paymentHistory = "Payment History"
    override val addCustodyPerson = "Add Custody Person"
    override val custodyLiability = "Custody Liability"
    override val physicallyHeld = "Physically Held"
    override val tempPersonalUse = "Personal Use"
    override val spentForOwner = "Spent for Owner"
    override val recordCustodyAction = "Record Custody Action"
    override val custodyReceived = "Received Amanat"
    override val custodyReturned = "Returned to Owner"
    override val custodySpentForOwner = "Spent for Owner"
    override val custodyTempPersonalUse = "Temp. Personal Use"
    override val custodyReplenished = "Replenished Cash"
    override val custodyAdjustment = "Custody Adjustment"
    override val contactRefLabel = "Contact / Relation (Optional)"
    override val noCustodyYet = "No custody (Amanat) records"
    override val noCustodyHint = "Separately track money held on someone else's behalf without mixing it with personal cash."
    override val custodyHistory = "Custody History"
    override val addSavingsGoal = "New Goal"
    override val goalNameLabel = "Goal Name"
    override val targetAmountLabel = "Target Amount"
    override val allocateMoney = "Reserve Funds"
    override val releaseReservation = "Release Reserve"
    override val virtualReservationNote = "Virtual reservation reduces available personal balance without changing actual bank/cash totals."
    override val noGoalsYet = "No savings goals yet"
    override val noGoalsHint = "Reserve money virtually inside your accounts for Hajj, emergency fund, or big purchases."
    override val allocatedLabel = "Reserved"
    override val targetLabel = "Target"
    override val addBudget = "Add Budget"
    override val monthlyLimitLabel = "Monthly Limit"
    override val spentLabel = "Spent"
    override val remainingLabel = "Remaining"
    override val overBudgetLabel = "Over budget"
    override val noBudgetsYet = "No budgets set"
    override val noBudgetsHint = "Set monthly category limits to monitor spending automatically."
    override val moreTitle = "Tools & Control"
    override val reportsTitle = "Financial Reports"
    override val reportsSubtitle = "Income vs expense charts & category breakdown"
    override val remindersTitle = "Reminders"
    override val remindersSubtitle = "Bills, loan due dates, and amanat alerts"
    override val auditTitle = "Audit Trail & Queue"
    override val auditSubtitle = "Every adjustment, reversal & local change log"
    override val backupTitle = "Backup & Restore"
    override val backupSubtitle = "Encrypted JSON export & local recovery"
    override val settingsTitle = "Settings"
    override val settingsSubtitle = "Language (EN/اردو), theme, currency & PIN lock"
    override val netSavingsLabel = "Net Cashflow"
    override val expenseByCategory = "Expenses by Category"
    override val monthlyCashflow = "Income vs Expenses"
    override val addReminder = "Add Reminder"
    override val reminderTitleLabel = "Reminder Title"
    override val dueInDaysLabel = "Due in (days)"
    override val markDone = "Mark Done"
    override val completedStatus = "Done"
    override val pendingStatus = "Pending"
    override val noRemindersYet = "No reminders yet"
    override val auditHistoryEmpty = "No audit records yet"
    override val pendingSyncEvents = "Local Sync Queue Events"
    override val localModeActive = "Guest / Offline Mode Active"
    override val exportBackupCta = "Export Backup File"
    override val restoreBackupCta = "Restore from File"
    override val backupPassphraseLabel = "Encryption Passphrase (Optional)"
    override val backupPassphraseHint = "Leave blank for plain JSON or enter passphrase for AES-256 encryption"
    override val backupHistoryTitle = "Backup History"
    override val noBackupsYet = "No backups exported yet"
    override val backupSuccessMsg = "Backup saved successfully"
    override val restoreSuccessMsg = "Backup restored cleanly"
    override val backupSecurityNote = "Backups use Android Storage Access Framework — zero broad storage permissions needed. Passphrase backups are encrypted with AES-256-GCM."
    override val languageSetting = "App Language"
    override val themeSetting = "Appearance"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val currencySetting = "Default Currency"
    override val pinLockSetting = "App PIN Lock"
    override val pinLockEnabled = "4-digit PIN active"
    override val pinLockDisabled = "Off"
    override val setPinTitle = "Set 4-Digit PIN"
    override val enterPinPrompt = "Enter your 4-digit PIN to unlock Daily Hisab"
    override val wrongPinError = "Incorrect PIN. Try again."
    override val unlockAction = "Unlock"
    override val profileNameSetting = "Profile Name"
    override val recurringTitle = "Recurring Rules"
    override val recurringSubtitle = "Auto-post salaries, rent, and recurring bills"
    override val addRecurringRule = "Add Rule"
    override val frequencyLabel = "Frequency"
    override val freqDaily = "Daily"
    override val freqWeekly = "Weekly"
    override val freqMonthly = "Monthly"
    override val nextDueDateLabel = "Next due"
    override val runDueNow = "Run Due Now"
    override val noRecurringYet = "No recurring rules yet"
    override val noRecurringHint = "Automate monthly salary, rent, or utility bills without missing an entry."
    override val pausedStatus = "Paused"
    override val recurringPostedMsg = "recurring entries posted"
    override val attachReceipt = "Attach Receipt Photo"
    override val receiptAttached = "Receipt attached"
    override val removeReceipt = "Remove"
    override val receiptPhotoLabel = "Receipt Photo"
    override val exchangeRateLabel = "Exchange Rate"
    override val convertedAmountLabel = "Converted Amount"
    override val valuationDateLabel = "Valuation Date"
    override val fxRateRequiredError = "Enter a valid positive exchange rate for cross-currency transfer"
    override val crossCurrencyTransferNote = "Cross-currency transfer posts linked balanced FX entries at your explicit rate."
    override val renameAccount = "Rename Account"
    override val archiveAccount = "Archive Account"
    override val unarchiveAccount = "Restore"
    override val archivedAccountsTitle = "Archived Accounts"
    override val archiveConfirmBody = "Archiving hides this account from daily entry selectors while preserving all historical ledger records."
    override val addCustomCategory = "+ Custom"
    override val categoryNameLabel = "Category Name"
    override val dailyAutomationSetting = "Daily Reminders & Auto-Post"
    override val dailyAutomationHint = "Check due recurring rules and alert for pending reminders"
    override val operatingModeTitle = "Operating Mode: Offline-First (Mode A)"
    override val operatingModeDetail = "All double-entry records stay private on this device with local change queue & encrypted SAF backups."
    override val notificationPermissionGranted = "Local alerts active"
    override val enableNotificationsAction = "Enable Alerts"
    override val cloudSyncTitle = "Firebase Cloud Sync"
    override val cloudModeOfflineLabel = "Offline-First · Local Device Only"
    override val cloudModeActiveLabel = "Cloud Sync Active · Mode B"
    override val cloudOptionalBadge = "Optional"
    override val cloudConnectedBadge = "Connected"
    override val cloudSyncSignedOutHint = "Sign in with Google to back up and sync accounts, ledger entries, loans, and reminders to your private Cloud Firestore database. Newer local records are never overwritten."
    override val signInWithGoogleCta = "Sign in with Google"
    override val signingInLabel = "Signing in..."
    override val signOutCta = "Sign Out"
    override val cloudSyncNowCta = "Sync Now"
    override val cloudSyncingLabel = "Syncing..."
    override val cloudLoadingLabel = "Connecting to cloud ledger..."
    override val cloudLastSyncedLabel = "Last cloud sync"
    override val cloudSyncSuccessMsg = "Cloud sync complete"
    override val operatingModeCloudTitle = "Operating Mode: Cloud Sync Active (Mode B)"
    override val operatingModeCloudDetail = "Offline-first Room ledger paired with private Firebase Cloud Firestore sync for your signed-in Google account."
    override val newExpenseTitle = "New Expense"
    override val newIncomeTitle = "New Income"
    override val dateLabel = "Transaction Date"
    override val todayLabel = "Today"
    override val yesterdayLabel = "Yesterday"
    override val pickDateAction = "Pick Date"
    override val postExpenseAction = "Save Expense"
    override val postIncomeAction = "Save Income"
    override val categoryRequiredError = "Please select a category"
    override val editLoan = "Edit Loan"
    override val editCustodyPerson = "Edit Person"
    override val personNameRequiredError = "Please enter a person's name"
    override val principalLessThanPaidError = "Principal cannot be less than already repaid amount"
    override val thisMonthLabel = "This Month"
    override val allTimeLabel = "All Time"
    override val totalIncomeLabel = "Total Income"
    override val totalExpensesLabel = "Total Expenses"
    override val onboardingRestoreTitle = "Returning User? Restore from Cloud"
    override val onboardingRestoreSubtitle = "Signed in before or moving to a new phone? Sign in with Google to restore all your accounts, ledger, loans, custody, and budgets automatically."
    override val onboardingRestoreCta = "Sign in with Google to Restore"
    override val restoringCloudDataLabel = "Restoring your cloud ledger..."
    override val cloudRestoredBannerMsg = "Cloud data restored"
    override val homeSearchPlaceholder = "Search expenses & income..."
    override val allCategoriesLabel = "All Categories"
    override val clearFiltersAction = "Clear"
    override val matchingEntriesLabel = "Matching entries"
    override val noMatchingEntriesTitle = "No matching entries"
    override val noMatchingEntriesHint = "Try a different keyword or clear the category filter."
    override val navExpenses = "Expenses"
    override val navIncome = "Income"
    override val navLoans = "Loans"
    override val navProfile = "Profile"
    override val quickLoan = "Loan"
    override val quickGoal = "Goal"
    override val allExpensesTitle = "Expenses"
    override val allIncomeTitle = "Income"
    override val noExpensesYet = "No expense entries yet"
    override val noIncomeYet = "No income entries yet"
    override val editExpenseTitle = "Edit Expense"
    override val editIncomeTitle = "Edit Income"
    override val updateExpenseAction = "Update Expense"
    override val updateIncomeAction = "Update Income"
    override val editAction = "Edit"
    override val deleteAction = "Delete"
    override val deleteEntryConfirmTitle = "Delete Entry?"
    override val deleteEntryConfirmBody = "This will permanently remove this entry and recalculate all account balances cleanly."
    override val loansLentTabTitle = "Lent"
    override val loansBorrowedTabTitle = "Borrowed"
    override val loansLentSubtitle = "Where to Get"
    override val loansBorrowedSubtitle = "Whom to Give"
    override val totalPaidLabel = "Paid"
    override val totalReceivedLabel = "Received"
    override val recordReceipt = "Record Receipt"
    override val reverseLoanAction = "Reverse Loan"
    override val reverseLoanConfirmTitle = "Reverse Full Loan?"
    override val reverseLoanConfirmBody = "This creates a balanced reversal entry for the remaining principal, restores your account balance, and marks the loan as Reversed."
    override val deleteLoanConfirmTitle = "Delete Loan?"
    override val deleteLoanConfirmBody = "This permanently removes this loan, all its payment records, and recalculates account balances cleanly."
    override val editPaymentTitle = "Edit Payment"
    override val reversePaymentAction = "Undo"
    override val reversePaymentConfirmTitle = "Undo Loan Payment?"
    override val reversePaymentConfirmBody = "This reverses this payment in your account ledger and restores the loan remaining balance."
    override val deletePaymentConfirmTitle = "Delete Payment?"
    override val deletePaymentConfirmBody = "This permanently deletes this payment record and recalculates the loan and account balances."
    override val noLentLoansHint = "Track money people owe you, how much you have received, and what remains."
    override val noBorrowedLoansHint = "Track money you owe others, how much you have paid back, and what remains."
    override val editAccount = "Edit Account"
    override val deleteAccountAction = "Delete Account"
    override val deleteAccountConfirmTitle = "Delete Account?"
    override val deleteAccountConfirmBody = "This permanently deletes this account. Accounts with existing transactions or loans must be archived instead."
    override val goalsAndBudgetsTitle = "Savings Goals & Budgets"
    override val goalsAndBudgetsSubtitle = "Reserve funds for goals & track monthly category limits"
    override val editGoal = "Edit Goal"
    override val deleteGoalConfirmTitle = "Delete Savings Goal?"
    override val deleteGoalConfirmBody = "This permanently removes this goal and releases all reserved funds back to your available balance."
    override val editBudget = "Edit Budget"
    override val deleteBudgetConfirmTitle = "Delete Budget?"
    override val deleteBudgetConfirmBody = "This removes the monthly spending limit for this category."
    override val goalHistoryLabel = "Reserve History"
    override val editAllocationTitle = "Edit Reserve Entry"
    override val deleteAllocationConfirmTitle = "Delete Reserve Entry?"
    override val profileSettingsTitle = "Profile & Settings"
    override val accountsMenuSubtitle = "Manage Cash, Bank / Easypaisa & custom accounts"
    override val dangerZoneTitle = "Danger Zone"
    override val dangerZoneSubtitle = "Permanent actions that cannot be undone"
    override val resetAccountDataAction = "Reset Account Data"
    override val resetAccountDataTitle = "Reset All Account Data?"
    override val resetAccountDataBody = "This will permanently delete all expenses, income, loans, goals, budgets, and custom accounts, resetting to fresh Cash and Bank / Easypaisa accounts."
    override val resetConfirmWordHint = "Type RESET to confirm"
    override val deleteUserAccountAction = "Delete Account"
    override val deleteUserAccountTitle = "Delete Your Account?"
    override val deleteUserAccountBody = "This permanently deletes all local and cloud ledger data, signs you out, and resets Daily Hisab completely."
    override val deleteConfirmWordHint = "Type DELETE to confirm"
    override val accountDataResetMsg = "Account data has been reset cleanly"
    override val accountDeletedMsg = "Account deleted"
    override val categoryNames: Map<String, String> = mapOf(
        "cat_salary" to "Salary",
        "cat_business" to "Business",
        "cat_freelance" to "Freelance",
        "cat_gift" to "Gift / Other Income",
        "cat_food" to "Food & Groceries",
        "cat_transport" to "Transport & Fuel",
        "cat_utilities" to "Bills & Utilities",
        "cat_rent" to "Rent & Housing",
        "cat_health" to "Health & Medicine",
        "cat_family" to "Family & Home",
        "cat_education" to "Education",
        "cat_charity" to "Sadaqah & Charity",
        "cat_other_expense" to "Other Expense",
        "cat_reconciliation" to "Balance Reconciliation"
    )
}

object UrStrings : AppStrings {
    override val appName = "ڈیلی حساب"
    override val tagline = "ہر روپیہ۔ ہر ذمہ داری۔ ایک جگہ۔"
    override val offlineFirstBadge = "آف لائن فرسٹ · مقامی کھاتہ"
    override val onboardingTitle = "ڈیلی حساب میں خوش آمدید"
    override val onboardingSubtitle = "نقد رقم، بینک اکاؤنٹس، قرضے، امانت، بچت کے اہداف اور بجٹ اپنے فون پر مکمل پرائیویسی کے ساتھ سنبھالیں — اکاؤنٹ بنانے کی ضرورت نہیں۔"
    override val chooseLanguage = "زبان / Language"
    override val chooseCurrency = "بنیادی کرنسی"
    override val openingCashLabel = "ابتدائی نقد رقم (اختیاری)"
    override val openingCashHint = "مثلاً 25000"
    override val yourNameLabel = "آپ کا نام (اختیاری)"
    override val yourNameHint = "مثلاً علی"
    override val startOfflineCta = "آف لائن کھاتہ شروع کریں"
    override val noAccountRequired = "مکمل طور پر آف لائن چلتا ہے۔ آپ کا ڈیٹا آپ کے فون میں محفوظ ہے۔"
    override val navHome = "ہوم"
    override val navAccounts = "اکاؤنٹس"
    override val navLedger = "کھاتہ"
    override val navHisab = "حساب"
    override val navMore = "مزید"
    override val availableBalance = "دستیاب رقم"
    override val totalCashInAccounts = "اکاؤنٹس میں کل"
    override val reservedForGoals = "اہداف کے لیے مختص"
    override val custodyHeld = "امانت کی رقم"
    override val monthlyIncome = "ماہانہ آمدنی"
    override val monthlyExpenses = "ماہانہ اخراجات"
    override val quickActions = "فوری اندراج"
    override val addIncome = "آمدنی"
    override val addExpense = "خرچ"
    override val transfer = "منتقلی"
    override val adjustBalance = "ایڈجسٹ"
    override val yourAccounts = "اکاؤنٹس"
    override val recentActivity = "حالیہ اندراجات"
    override val seeAll = "سب دیکھیں"
    override val custodyAlertTitle = "امانت کی یاد دہانی"
    override val custodyAlertBody = "امانت سے ذاتی استعمال کی رقم واپس جمع کرنی باقی ہے:"
    override val dueRemindersTitle = "باقی یاد دہانیاں"
    override val noTransactionsYet = "ابھی کوئی اندراج نہیں ہے"
    override val noTransactionsHint = "اپنا متوازن حساب شروع کرنے کے لیے پہلی آمدنی یا خرچ درج کریں۔"
    override val amountLabel = "رقم"
    override val descriptionLabel = "تفصیل / نوٹ"
    override val accountLabel = "اکاؤنٹ"
    override val fromAccountLabel = "کس اکاؤنٹ سے"
    override val toAccountLabel = "کس اکاؤنٹ میں"
    override val categoryLabel = "کیٹیگری"
    override val actualBalanceLabel = "اصل موجود بیلنس"
    override val currentRecordedBalance = "درج شدہ بیلنس"
    override val differenceLabel = "فرق"
    override val adjustmentReasonLabel = "تبدیلی کی وجہ"
    override val adjustmentReasonHint = "مثلاً نقد خرچ ہوا مگر درج نہیں کیا گیا"
    override val saveAction = "محفوظ کریں"
    override val cancelAction = "منسوخ"
    override val invalidAmountError = "صفر سے زیادہ درست رقم درج کریں"
    override val selectDifferentAccountsError = "ایک ہی کرنسی کے دو مختلف اکاؤنٹس منتخب کریں"
    override val reasonRequiredError = "آڈٹ ریکارڈ کے لیے وجہ درج کرنا ضروری ہے"
    override val accountsTitle = "اکاؤنٹس"
    override val addAccount = "نیا اکاؤنٹ"
    override val accountNameLabel = "اکاؤنٹ کا نام"
    override val accountTypeLabel = "اکاؤنٹ کی قسم"
    override val openingBalanceLabel = "ابتدائی بیلنس"
    override val typeCash = "نقد رقم"
    override val typeBank = "بینک اکاؤنٹ"
    override val typeMobileWallet = "موبائل والٹ"
    override val typeSavings = "بچت اکاؤنٹ"
    override val actualBalance = "اصل بیلنس"
    override val allocatedToGoals = "اہداف کے لیے مختص"
    override val availablePersonal = "ذاتی دستیاب رقم"
    override val reconcileBalance = "بیلنس ایڈجسٹ کریں"
    override val accountLedger = "اکاؤنٹ کا کھاتہ"
    override val noAccountsYet = "کوئی اکاؤنٹ موجود نہیں"
    override val ledgerTitle = "ڈبل انٹری کھاتہ"
    override val searchTransactions = "اندراج تلاش کریں..."
    override val filterAll = "سب"
    override val filterIncome = "آمدنی"
    override val filterExpense = "خرچ"
    override val filterTransfer = "منتقلی"
    override val filterLoan = "قرضے"
    override val filterCustody = "امانت"
    override val filterAdjustment = "ایڈجسٹمنٹ"
    override val doubleEntryBalanced = "متوازن · ڈیبٹ = کریڈٹ"
    override val debitLabel = "ڈیبٹ"
    override val creditLabel = "کریڈٹ"
    override val reverseTransaction = "اندراج ریورس کریں"
    override val reversedBadge = "ریورس شدہ"
    override val reverseConfirmTitle = "کیا یہ اندراج ریورس کریں؟"
    override val reverseConfirmBody = "مالی ریکارڈ خاموشی سے حذف نہیں کیا جاتا۔ اس سے برابر کا ریورس اندراج بنے گا اور آڈٹ ہسٹری محفوظ رہے گی۔"
    override val hisabTitle = "ذمہ داریاں"
    override val tabLoans = "قرضے"
    override val tabCustody = "امانت"
    override val tabSavings = "بچت"
    override val tabBudgets = "بجٹ"
    override val loansBorrowed = "لیا گیا قرض"
    override val loansLent = "دیا گیا قرض"
    override val addLoan = "نیا قرض"
    override val personNameLabel = "فرد کا نام"
    override val principalAmountLabel = "اصل رقم"
    override val notesLabel = "نوٹس"
    override val recordPayment = "ادائیگی درج کریں"
    override val remainingPrincipal = "باقی رقم"
    override val originalPrincipal = "اصل رقم"
    override val interestFeeLabel = "اضافی فیس / منافع (اختیاری)"
    override val paidStatus = "مکمل ادا"
    override val activeStatus = "جاری"
    override val noLoansYet = "کوئی قرض درج نہیں ہے"
    override val noLoansHint = "لیے گئے یا دیے گئے قرضے اور ان کی اقساط کا مکمل حساب رکھیں۔"
    override val paymentHistory = "ادائیگیوں کی تفصیل"
    override val addCustodyPerson = "امانت کا اندراج"
    override val custodyLiability = "کل ذمہ داری"
    override val physicallyHeld = "پاس موجود رقم"
    override val tempPersonalUse = "ذاتی عارضی استعمال"
    override val spentForOwner = "مالک کی طرف سے خرچ"
    override val recordCustodyAction = "امانت کی کارروائی"
    override val custodyReceived = "امانت وصول ہوئی"
    override val custodyReturned = "مالک کو واپس کی"
    override val custodySpentForOwner = "مالک کے لیے خرچ کیا"
    override val custodyTempPersonalUse = "عارضی ذاتی استعمال"
    override val custodyReplenished = "رقم واپس جمع کی"
    override val custodyAdjustment = "امانت ایڈجسٹمنٹ"
    override val contactRefLabel = "رابطہ / رشتہ (اختیاری)"
    override val noCustodyYet = "کوئی امانت درج نہیں ہے"
    override val noCustodyHint = "کسی اور کی رکھی ہوئی رقم کو اپنی ذاتی رقم سے الگ رکھیں۔"
    override val custodyHistory = "امانت کی تفصیل"
    override val addSavingsGoal = "نیا ہدف"
    override val goalNameLabel = "ہدف کا نام"
    override val targetAmountLabel = "مطلوبہ رقم"
    override val allocateMoney = "رقم مختص کریں"
    override val releaseReservation = "مختص رقم آزاد کریں"
    override val virtualReservationNote = "ورچوئل مختص رقم صرف دستیاب ذاتی بیلنس کم کرتی ہے، اصل اکاؤنٹ بیلنس نہیں بدلتی۔"
    override val noGoalsYet = "کوئی بچت کا ہدف نہیں ہے"
    override val noGoalsHint = "ایمرجنسی فنڈ، حج یا بڑے اخراجات کے لیے رقم مختص کریں۔"
    override val allocatedLabel = "مختص"
    override val targetLabel = "ہدف"
    override val addBudget = "نیا بجٹ"
    override val monthlyLimitLabel = "ماہانہ حد"
    override val spentLabel = "خرچ شدہ"
    override val remainingLabel = "باقی"
    override val overBudgetLabel = "حد سے زیادہ"
    override val noBudgetsYet = "کوئی بجٹ مقرر نہیں"
    override val noBudgetsHint = "ماہانہ اخراجات پر نظر رکھنے کے لیے کیٹیگری کی حد مقرر کریں۔"
    override val moreTitle = "مزید اور ترتیبات"
    override val reportsTitle = "مالی رپورٹس"
    override val reportsSubtitle = "آمدنی بمقابلہ اخراجات اور کیٹیگری تجزیہ"
    override val remindersTitle = "یاد دہانیاں"
    override val remindersSubtitle = "بلز، قرض اور امانت کی تاریخیں"
    override val auditTitle = "آڈٹ لاگ اور کیو"
    override val auditSubtitle = "ہر ایڈجسٹمنٹ اور تبدیلی کا مکمل ریکارڈ"
    override val backupTitle = "بیک اپ اور بحالی"
    override val backupSubtitle = "محفوظ JSON بیک اپ اور ریکوری"
    override val settingsTitle = "ترتیبات"
    override val settingsSubtitle = "زبان، تھیم، کرنسی اور پن لاک"
    override val netSavingsLabel = "خالص بچت"
    override val expenseByCategory = "کیٹیگری کے مطابق اخراجات"
    override val monthlyCashflow = "آمدنی بمقابلہ اخراجات"
    override val addReminder = "نئی یاد دہانی"
    override val reminderTitleLabel = "یاد دہانی کا عنوان"
    override val dueInDaysLabel = "کتنے دن بعد"
    override val markDone = "مکمل کریں"
    override val completedStatus = "مکمل"
    override val pendingStatus = "باقی"
    override val noRemindersYet = "کوئی یاد دہانی نہیں ہے"
    override val auditHistoryEmpty = "ابھی کوئی آڈٹ ریکارڈ نہیں"
    override val pendingSyncEvents = "مقامی سنک کیو اندراجات"
    override val localModeActive = "آف لائن / گیسٹ موڈ فعال ہے"
    override val exportBackupCta = "بیک اپ فائل محفوظ کریں"
    override val restoreBackupCta = "بیک اپ سے بحال کریں"
    override val backupPassphraseLabel = "خفیہ پاس ورڈ (اختیاری)"
    override val backupPassphraseHint = "سادہ JSON کے لیے خالی چھوڑیں یا AES-256 انکرپشن کے لیے پاس ورڈ لکھیں"
    override val backupHistoryTitle = "بیک اپ ہسٹری"
    override val noBackupsYet = "ابھی کوئی بیک اپ محفوظ نہیں کیا گیا"
    override val backupSuccessMsg = "بیک اپ کامیابی سے محفوظ ہو گیا"
    override val restoreSuccessMsg = "ڈیٹا کامیابی سے بحال ہو گیا"
    override val backupSecurityNote = "بیک اپ اینڈرائیڈ SAF کے ذریعے محفوظ ہوتا ہے۔ پاس ورڈ کے ساتھ AES-256-GCM انکرپشن استعمال ہوتی ہے۔"
    override val languageSetting = "ایپ کی زبان"
    override val themeSetting = "ظاہری شکل"
    override val themeSystem = "سسٹم"
    override val themeLight = "ہلکا"
    override val themeDark = "تاریک"
    override val currencySetting = "بنیادی کرنسی"
    override val pinLockSetting = "پن لاک"
    override val pinLockEnabled = "4 ہندسوں کا پن فعال ہے"
    override val pinLockDisabled = "بند"
    override val setPinTitle = "4 ہندسوں کا پن مقرر کریں"
    override val enterPinPrompt = "ڈیلی حساب کھولنے کے لیے 4 ہندسوں کا پن درج کریں"
    override val wrongPinError = "غلط پن۔ دوبارہ کوشش کریں۔"
    override val unlockAction = "کھولیں"
    override val profileNameSetting = "پروفائل کا نام"
    override val recurringTitle = "مکرر اندراجات"
    override val recurringSubtitle = "تنخواہ، کرایہ اور بلز کا خودکار اندراج"
    override val addRecurringRule = "نیا اصول"
    override val frequencyLabel = "دورانیہ"
    override val freqDaily = "روزانہ"
    override val freqWeekly = "ہفتہ وار"
    override val freqMonthly = "ماہانہ"
    override val nextDueDateLabel = "اگلی تاریخ"
    override val runDueNow = "ابھی چلائیں"
    override val noRecurringYet = "کوئی مکرر اندراج نہیں ہے"
    override val noRecurringHint = "ماہانہ تنخواہ، کرایہ یا بلز کا خودکار شیڈول بنائیں۔"
    override val pausedStatus = "رکا ہوا"
    override val recurringPostedMsg = "مکرر اندراجات کھاتے میں شامل ہو گئے"
    override val attachReceipt = "رسید کی تصویر منسلک کریں"
    override val receiptAttached = "رسید منسلک ہے"
    override val removeReceipt = "ہٹائیں"
    override val receiptPhotoLabel = "رسید کی تصویر"
    override val exchangeRateLabel = "شرح تبادلہ (Rate)"
    override val convertedAmountLabel = "تبدیل شدہ رقم"
    override val valuationDateLabel = "اندراج کی تاریخ"
    override val fxRateRequiredError = "مختلف کرنسیوں کی منتقلی کے لیے درست شرح تبادلہ درج کریں"
    override val crossCurrencyTransferNote = "مختلف کرنسیوں کی منتقلی آپ کی مقررہ شرح پر متوازن FX اندراجات کے ذریعے محفوظ ہوتی ہے۔"
    override val renameAccount = "اکاؤنٹ کا نام بدلیں"
    override val archiveAccount = "اکاؤنٹ آرکائیو کریں"
    override val unarchiveAccount = "بحال کریں"
    override val archivedAccountsTitle = "آرکائیو شدہ اکاؤنٹس"
    override val archiveConfirmBody = "آرکائیو کرنے سے یہ اکاؤنٹ فوری فہرست سے چھپ جائے گا، لیکن تمام پرانا کھاتہ محفوظ رہے گا۔"
    override val addCustomCategory = "+ نئی قسم"
    override val categoryNameLabel = "کیٹیگری کا نام"
    override val dailyAutomationSetting = "روزانہ یاد دہانیاں اور خودکار اندراج"
    override val dailyAutomationHint = "مقررہ مکرر بلز اور یاد دہانیوں کی اطلاع دیں"
    override val operatingModeTitle = "طریقہ کار: آف لائن فرسٹ (Mode A)"
    override val operatingModeDetail = "تمام ڈبل انٹری ریکارڈز آپ کے فون میں مقامی کیو اور انکرپٹڈ بیک اپ کے ساتھ محفوظ ہیں۔"
    override val notificationPermissionGranted = "اطلاعات فعال ہیں"
    override val enableNotificationsAction = "اطلاعات آن کریں"
    override val cloudSyncTitle = "فائر بیس کلاؤڈ سنک"
    override val cloudModeOfflineLabel = "آف لائن فرسٹ · صرف اس فون پر"
    override val cloudModeActiveLabel = "کلاؤڈ سنک فعال ہے · Mode B"
    override val cloudOptionalBadge = "اختیاری"
    override val cloudConnectedBadge = "منسلک"
    override val cloudSyncSignedOutHint = "اپنے اکاؤنٹس، کھاتہ، قرضے اور یاد دہانیوں کو نجی کلاؤڈ فائر اسٹور میں محفوظ اور سنک کرنے کے لیے گوگل سے سائن ان کریں۔ نیا مقامی ریکارڈ کبھی ضائع نہیں ہوگا۔"
    override val signInWithGoogleCta = "گوگل سے سائن ان کریں"
    override val signingInLabel = "سائن ان ہو رہا ہے..."
    override val signOutCta = "سائن آؤٹ"
    override val cloudSyncNowCta = "ابھی سنک کریں"
    override val cloudSyncingLabel = "سنک ہو رہا ہے..."
    override val cloudLoadingLabel = "کلاؤڈ کھاتہ سے رابطہ ہو رہا ہے..."
    override val cloudLastSyncedLabel = "آخری کلاؤڈ سنک"
    override val cloudSyncSuccessMsg = "کلاؤڈ سنک مکمل ہو گیا"
    override val operatingModeCloudTitle = "طریقہ کار: کلاؤڈ سنک فعال (Mode B)"
    override val operatingModeCloudDetail = "آف لائن مقامی کھاتہ آپ کے گوگل اکاؤنٹ کے نجی فائر اسٹور کلاؤڈ کے ساتھ منسلک ہے۔"
    override val newExpenseTitle = "نیا خرچ"
    override val newIncomeTitle = "نئی آمدنی"
    override val dateLabel = "اندراج کی تاریخ"
    override val todayLabel = "آج"
    override val yesterdayLabel = "کل"
    override val pickDateAction = "تاریخ منتخب کریں"
    override val postExpenseAction = "خرچ محفوظ کریں"
    override val postIncomeAction = "آمدنی محفوظ کریں"
    override val categoryRequiredError = "براہ کرم کیٹیگری منتخب کریں"
    override val editLoan = "قرض میں ترمیم"
    override val editCustodyPerson = "فرد میں ترمیم"
    override val personNameRequiredError = "براہ کرم فرد کا نام درج کریں"
    override val principalLessThanPaidError = "اصل رقم پہلے سے ادا شدہ رقم سے کم نہیں ہو سکتی"
    override val thisMonthLabel = "اس ماہ"
    override val allTimeLabel = "مکمل ریکارڈ"
    override val totalIncomeLabel = "کل آمدنی"
    override val totalExpensesLabel = "کل اخراجات"
    override val onboardingRestoreTitle = "پہلے سے استعمال کر چکے ہیں؟ ڈیٹا بحال کریں"
    override val onboardingRestoreSubtitle = "نئے فون پر منتقل ہو رہے ہیں یا ایپ دوبارہ انسٹال کی ہے؟ گوگل سے سائن ان کر کے اپنے تمام اکاؤنٹس، کھاتہ، قرضے اور امانت فوراً بحال کریں۔"
    override val onboardingRestoreCta = "گوگل سے ڈیٹا بحال کریں"
    override val restoringCloudDataLabel = "کلاؤڈ ڈیٹا بحال ہو رہا ہے..."
    override val cloudRestoredBannerMsg = "کلاؤڈ ڈیٹا بحال ہو گیا"
    override val homeSearchPlaceholder = "اخراجات اور آمدنی تلاش کریں..."
    override val allCategoriesLabel = "تمام کیٹیگریز"
    override val clearFiltersAction = "صاف کریں"
    override val matchingEntriesLabel = "ملتے جلتے اندراجات"
    override val noMatchingEntriesTitle = "کوئی ملتا جلتا اندراج نہیں"
    override val noMatchingEntriesHint = "کوئی اور لفظ آزمائیں یا کیٹیگری فلٹر صاف کریں۔"
    override val navExpenses = "اخراجات"
    override val navIncome = "آمدنی"
    override val navLoans = "قرضے"
    override val navProfile = "پروفائل"
    override val quickLoan = "قرض"
    override val quickGoal = "ہدف"
    override val allExpensesTitle = "اخراجات"
    override val allIncomeTitle = "آمدنی"
    override val noExpensesYet = "ابھی کوئی خرچ درج نہیں ہے"
    override val noIncomeYet = "ابھی کوئی آمدنی درج نہیں ہے"
    override val editExpenseTitle = "خرچ میں ترمیم"
    override val editIncomeTitle = "آمدنی میں ترمیم"
    override val updateExpenseAction = "خرچ اپ ڈیٹ کریں"
    override val updateIncomeAction = "آمدنی اپ ڈیٹ کریں"
    override val editAction = "ترمیم"
    override val deleteAction = "حذف"
    override val deleteEntryConfirmTitle = "اندراج حذف کریں؟"
    override val deleteEntryConfirmBody = "یہ اندراج مستقل طور پر حذف ہو جائے گا اور تمام اکاؤنٹ بیلنس دوبارہ درست ہو جائیں گے۔"
    override val loansLentTabTitle = "دیا گیا"
    override val loansBorrowedTabTitle = "لیا گیا"
    override val loansLentSubtitle = "وصول کرنی ہے"
    override val loansBorrowedSubtitle = "ادا کرنی ہے"
    override val totalPaidLabel = "ادا شدہ"
    override val totalReceivedLabel = "وصول شدہ"
    override val recordReceipt = "وصولی درج کریں"
    override val reverseLoanAction = "قرض ریورس کریں"
    override val reverseLoanConfirmTitle = "مکمل قرض ریورس کریں؟"
    override val reverseLoanConfirmBody = "اس سے باقی رقم کا متوازن ریورس اندراج بنے گا، اکاؤنٹ بیلنس بحال ہوگا اور قرض ریورس شدہ ہو جائے گا۔"
    override val deleteLoanConfirmTitle = "قرض حذف کریں؟"
    override val deleteLoanConfirmBody = "یہ قرض اور اس کی تمام ادائیگیاں مستقل حذف ہو جائیں گی اور اکاؤنٹ بیلنس دوبارہ شمار ہوں گے۔"
    override val editPaymentTitle = "ادائیگی میں ترمیم"
    override val reversePaymentAction = "واپس"
    override val reversePaymentConfirmTitle = "ادائیگی ریورس کریں؟"
    override val reversePaymentConfirmBody = "یہ ادائیگی کھاتے میں ریورس ہو جائے گی اور قرض کی باقی رقم بحال ہو جائے گی۔"
    override val deletePaymentConfirmTitle = "ادائیگی حذف کریں؟"
    override val deletePaymentConfirmBody = "یہ ادائیگی مستقل طور پر حذف ہو جائے گی اور قرض و اکاؤنٹ بیلنس دوبارہ درست ہو جائیں گے۔"
    override val noLentLoansHint = "لوگوں سے وصول کرنی والی رقم، وصول شدہ اقساط اور باقی رقم کا حساب رکھیں۔"
    override val noBorrowedLoansHint = "لوگوں کو ادا کرنی والی رقم، ادا شدہ اقساط اور باقی رقم کا حساب رکھیں۔"
    override val editAccount = "اکاؤنٹ میں ترمیم"
    override val deleteAccountAction = "اکاؤنٹ حذف کریں"
    override val deleteAccountConfirmTitle = "اکاؤنٹ حذف کریں؟"
    override val deleteAccountConfirmBody = "یہ اکاؤنٹ مستقل طور پر حذف ہو جائے گا۔ جن اکاؤنٹس میں اندراجات موجود ہوں انہیں آرکائیو کیا جا سکتا ہے۔"
    override val goalsAndBudgetsTitle = "بچت کے اہداف اور بجٹ"
    override val goalsAndBudgetsSubtitle = "اہداف کے لیے رقم مختص کریں اور ماہانہ بجٹ کی حد رکھیں"
    override val editGoal = "ہدف میں ترمیم"
    override val deleteGoalConfirmTitle = "بچت کا ہدف حذف کریں؟"
    override val deleteGoalConfirmBody = "یہ ہدف مستقل حذف ہو جائے گا اور مختص رقم آپ کے دستیاب بیلنس میں واپس آ جائے گی۔"
    override val editBudget = "بجٹ میں ترمیم"
    override val deleteBudgetConfirmTitle = "بجٹ حذف کریں؟"
    override val deleteBudgetConfirmBody = "اس کیٹیگری کی ماہانہ خرچ کی حد ہٹا دی جائے گی۔"
    override val goalHistoryLabel = "مختص رقم کی تفصیل"
    override val editAllocationTitle = "مختص اندراج میں ترمیم"
    override val deleteAllocationConfirmTitle = "مختص اندراج حذف کریں؟"
    override val profileSettingsTitle = "پروفائل اور ترتیبات"
    override val accountsMenuSubtitle = "نقد، بینک / ایزی پیسہ اور نئے اکاؤنٹس کا انتظام"
    override val dangerZoneTitle = "حساس کارروائیاں"
    override val dangerZoneSubtitle = "مستقل اقدامات جو واپس نہیں ہو سکتے"
    override val resetAccountDataAction = "اکاؤنٹ ڈیٹا ری سیٹ کریں"
    override val resetAccountDataTitle = "تمام اکاؤنٹ ڈیٹا ری سیٹ کریں؟"
    override val resetAccountDataBody = "تمام اخراجات، آمدنی، قرضے، اہداف، بجٹ اور اضافی اکاؤنٹس مستقل حذف ہو جائیں گے اور صرف نقد اور بینک / ایزی پیسہ باقی رہیں گے۔"
    override val resetConfirmWordHint = "تصدیق کے لیے RESET لکھیں"
    override val deleteUserAccountAction = "اکاؤنٹ حذف کریں"
    override val deleteUserAccountTitle = "اپنا اکاؤنٹ حذف کریں؟"
    override val deleteUserAccountBody = "تمام مقامی اور کلاؤڈ ڈیٹا مستقل حذف ہو جائے گا، آپ سائن آؤٹ ہو جائیں گے اور ڈیلی حساب مکمل طور پر ری سیٹ ہو جائے گا۔"
    override val deleteConfirmWordHint = "تصدیق کے لیے DELETE لکھیں"
    override val accountDataResetMsg = "اکاؤنٹ کا ڈیٹا صاف کر دیا گیا ہے"
    override val accountDeletedMsg = "اکاؤنٹ حذف کر دیا گیا ہے"
    override val categoryNames: Map<String, String> = mapOf(
        "cat_salary" to "تنخواہ",
        "cat_business" to "کاروبار",
        "cat_freelance" to "فری لانسنگ",
        "cat_gift" to "تحفہ / دیگر آمدنی",
        "cat_food" to "کھانا اور راشن",
        "cat_transport" to "سفر اور پیٹرول",
        "cat_utilities" to "بلز اور یوٹیلیٹیز",
        "cat_rent" to "کرایہ اور گھر",
        "cat_health" to "صحت اور ادویات",
        "cat_family" to "گھر اور خاندان",
        "cat_education" to "تعلیم",
        "cat_charity" to "صدقہ اور خیرات",
        "cat_other_expense" to "دیگر اخراجات",
        "cat_reconciliation" to "بیلنس ایڈجسٹمنٹ"
    )
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnStrings }
val LocalIsUrdu = staticCompositionLocalOf { false }
