package com.example.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.localization.EnStrings
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.UrStrings
import com.example.feature.accounts.AccountsScreen
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.entry.EntryMode
import com.example.feature.entry.TransactionEntrySheet
import com.example.feature.hisab.HisabHubScreen
import com.example.feature.ledger.TransactionsScreen
import com.example.feature.more.MoreHubScreen
import com.example.feature.more.MoreSubScreen
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.pin.PinLockScreen
import com.example.feature.splash.SplashScreen
import com.example.ui.theme.DailyHisabTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class MainTab(
    val tag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("nav_home", Icons.Rounded.Home, Icons.Outlined.Home),
    ACCOUNTS("nav_accounts", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    LEDGER("nav_ledger", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    HISAB("nav_hisab", Icons.Rounded.Handshake, Icons.Outlined.Handshake),
    MORE("nav_more", Icons.Rounded.GridView, Icons.Outlined.GridView)
}

@Composable
fun DailyHisabApp(
    viewModel: MainViewModel = viewModel()
) {
    val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()

    var splashDone by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(650L)
        splashDone = true
    }

    val isUrdu = prefs.languageCode == "ur"
    val strings = if (isUrdu) UrStrings else EnStrings
    val darkTheme = when (prefs.themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalIsUrdu provides isUrdu
    ) {
        DailyHisabTheme(darkTheme = darkTheme, isUrdu = isUrdu) {
            if (!prefsLoaded || !splashDone) {
                SplashScreen()
                return@DailyHisabTheme
            }

            if (!prefs.onboardingCompleted) {
                OnboardingScreen(
                    currentLanguage = prefs.languageCode,
                    onLanguageSelected = { viewModel.setLanguage(it) },
                    onComplete = { name, lang, currency, openingCash ->
                        viewModel.completeOnboarding(name, lang, currency, openingCash)
                    }
                )
                return@DailyHisabTheme
            }

            if (prefs.pinEnabled && !isUnlocked) {
                PinLockScreen(onVerifyPin = { viewModel.verifyPin(it) })
                return@DailyHisabTheme
            }

            DailyHisabMainShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun DailyHisabMainShell(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val totals by viewModel.dashboardTotals.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val archivedAccounts by viewModel.archivedAccounts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val loans by viewModel.loans.collectAsStateWithLifecycle()
    val custodyPeople by viewModel.custodyPeople.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val recurringRules by viewModel.recurringRules.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val syncQueue by viewModel.syncQueue.collectAsStateWithLifecycle()
    val backupRecords by viewModel.backupRecords.collectAsStateWithLifecycle()
    val reportSummary by viewModel.reportSummary.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var hisabTabIndex by remember { mutableIntStateOf(0) }
    var moreSubScreen by remember { mutableStateOf(MoreSubScreen.HUB) }

    var entrySheetMode by remember { mutableStateOf<EntryMode?>(null) }
    var entryPreselectedAccountId by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val shellScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Handle Android system back button cleanly across tabs & subviews
    BackHandler(enabled = selectedAccountId != null || currentTab != MainTab.HOME) {
        when {
            currentTab == MainTab.ACCOUNTS && selectedAccountId != null -> selectedAccountId = null
            currentTab == MainTab.MORE && moreSubScreen != MoreSubScreen.HUB -> moreSubScreen = MoreSubScreen.HUB
            else -> currentTab = MainTab.HOME
        }
    }

    val tabLabels = mapOf(
        MainTab.HOME to strings.navHome,
        MainTab.ACCOUNTS to strings.navAccounts,
        MainTab.LEDGER to strings.navLedger,
        MainTab.HISAB to strings.navHisab,
        MainTab.MORE to strings.navMore
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                currentTab = tab
                                if (tab != MainTab.ACCOUNTS) selectedAccountId = null
                                if (tab != MainTab.MORE) moreSubScreen = MoreSubScreen.HUB
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tabLabels[tab]
                                )
                            },
                            label = { Text(tabLabels[tab].orEmpty()) },
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (currentTab == MainTab.HOME || currentTab == MainTab.LEDGER) {
                        FloatingActionButton(
                            onClick = {
                                entryPreselectedAccountId = null
                                entrySheetMode = EntryMode.EXPENSE
                            },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_quick_entry")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.addExpense)
                        }
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab
                                        if (tab != MainTab.ACCOUNTS) selectedAccountId = null
                                        if (tab != MainTab.MORE) moreSubScreen = MoreSubScreen.HUB
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabels[tab]
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabels[tab].orEmpty(),
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                    ) {
                        when (currentTab) {
                            MainTab.HOME -> DashboardScreen(
                                userName = prefs.userName,
                                currentLanguage = prefs.languageCode,
                                totals = totals,
                                accounts = accounts,
                                recentTransactions = transactions,
                                pendingReminders = reminders.filter { it.status == "PENDING" },
                                onToggleLanguage = {
                                    viewModel.setLanguage(if (prefs.languageCode == "ur") "en" else "ur")
                                },
                                onQuickAction = { mode ->
                                    entryPreselectedAccountId = null
                                    entrySheetMode = mode
                                },
                                onAccountClick = { accId ->
                                    selectedAccountId = accId
                                    currentTab = MainTab.ACCOUNTS
                                },
                                onSeeAllAccounts = {
                                    selectedAccountId = null
                                    currentTab = MainTab.ACCOUNTS
                                },
                                onSeeAllLedger = { currentTab = MainTab.LEDGER },
                                onOpenCustody = {
                                    hisabTabIndex = 1
                                    currentTab = MainTab.HISAB
                                },
                                onOpenReminders = {
                                    moreSubScreen = MoreSubScreen.REMINDERS
                                    currentTab = MainTab.MORE
                                }
                            )

                            MainTab.ACCOUNTS -> AccountsScreen(
                                accounts = accounts,
                                archivedAccounts = archivedAccounts,
                                transactions = transactions,
                                selectedAccountId = selectedAccountId,
                                defaultCurrency = prefs.currencyCode,
                                onSelectAccount = { selectedAccountId = it },
                                onCreateAccount = { name, subtype, currency, opening ->
                                    viewModel.createAccount(name, subtype, currency, opening)
                                },
                                onRenameAccount = { id, newName ->
                                    viewModel.renameAccount(id, newName)
                                },
                                onSetAccountArchived = { id, archived ->
                                    viewModel.setAccountArchived(id, archived)
                                },
                                onAdjustAccountBalance = { accId ->
                                    entryPreselectedAccountId = accId
                                    entrySheetMode = EntryMode.ADJUSTMENT
                                }
                            )

                            MainTab.LEDGER -> TransactionsScreen(
                                transactions = transactions,
                                onReverseTransaction = { id, reason ->
                                    viewModel.reverseTransaction(id, reason)
                                }
                            )

                            MainTab.HISAB -> HisabHubScreen(
                                selectedTabIndex = hisabTabIndex,
                                onSelectTab = { hisabTabIndex = it },
                                accounts = accounts,
                                expenseCategories = categories.filter { it.type == "EXPENSE" },
                                loans = loans,
                                custodyPeople = custodyPeople,
                                savingsGoals = savingsGoals,
                                budgets = budgets,
                                defaultCurrency = prefs.currencyCode,
                                onBorrow = { viewModel.borrowMoney(it) },
                                onLend = { viewModel.lendMoney(it) },
                                onRepayLoan = { viewModel.repayLoan(it) },
                                onAddCustodyPerson = { n, c, cur, notes ->
                                    viewModel.createCustodyPerson(n, c, cur, notes)
                                },
                                onRecordCustodyOp = { viewModel.recordCustodyOperation(it) },
                                onCreateGoal = { n, t, cur -> viewModel.createSavingsGoal(n, t, cur) },
                                onRecordAllocation = { viewModel.recordGoalAllocation(it) },
                                onAddBudget = { cat, amt, cur -> viewModel.addBudget(cat, amt, cur) },
                                onDeleteBudget = { viewModel.deleteBudget(it) }
                            )

                            MainTab.MORE -> MoreHubScreen(
                                activeSubScreen = moreSubScreen,
                                onNavigateSubScreen = { moreSubScreen = it },
                                prefs = prefs,
                                report = reportSummary,
                                accounts = accounts,
                                categories = categories,
                                recurringRules = recurringRules,
                                reminders = reminders,
                                auditLogs = auditLogs,
                                syncQueue = syncQueue,
                                backupRecords = backupRecords,
                                onCreateRecurringRule = { viewModel.createRecurringRule(it) },
                                onToggleRecurringRule = { id, active -> viewModel.toggleRecurringRule(id, active) },
                                onDeleteRecurringRule = { viewModel.deleteRecurringRule(it) },
                                onRunDueRecurringNow = {
                                    viewModel.runDueRecurringRulesNow { count ->
                                        shellScope.launch {
                                            snackbarHostState.showSnackbar("$count ${strings.recurringPostedMsg}")
                                        }
                                    }
                                },
                                onAddReminder = { title, notes, amt, cur, due ->
                                    viewModel.addReminder(title, notes, amt, cur, due)
                                },
                                onToggleReminder = { viewModel.toggleReminderDone(it) },
                                onDeleteReminder = { viewModel.deleteReminder(it) },
                                onExportBackup = { uri, pass ->
                                    viewModel.exportBackup(uri, pass, strings.backupSuccessMsg)
                                },
                                onRestoreBackup = { uri, pass ->
                                    viewModel.restoreBackup(uri, pass, strings.restoreSuccessMsg)
                                },
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onThemeChange = { viewModel.setThemeMode(it) },
                                onCurrencyChange = { viewModel.setCurrencyCode(it) },
                                onUserNameChange = { viewModel.setUserName(it) },
                                onEnablePin = { viewModel.enablePin(it) },
                                onDisablePin = { viewModel.disablePin() },
                                onDailyAutomationChange = { viewModel.setDailyAutomationEnabled(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    entrySheetMode?.let { activeMode ->
        if (accounts.isNotEmpty()) {
            TransactionEntrySheet(
                initialMode = activeMode,
                preselectedAccountId = entryPreselectedAccountId,
                accounts = accounts,
                categories = categories,
                onDismiss = { entrySheetMode = null },
                onCreateCategory = { name, type, onCreated ->
                    viewModel.createCustomCategory(name, type, onCreated)
                },
                onSaveReceiptUri = { uri -> viewModel.saveReceiptFromUri(uri) },
                onSubmitIncome = { req ->
                    viewModel.addIncome(req) { entrySheetMode = null }
                },
                onSubmitExpense = { req ->
                    viewModel.addExpense(req) { entrySheetMode = null }
                },
                onSubmitTransfer = { req ->
                    viewModel.transfer(req) { entrySheetMode = null }
                },
                onSubmitAdjustment = { req ->
                    viewModel.adjustBalance(req) { entrySheetMode = null }
                }
            )
        }
    }
}
