package com.example.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.ArrowCircleUp
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowCircleDown
import androidx.compose.material.icons.rounded.ArrowCircleUp
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.database.DailyHisabDatabase
import com.example.core.financialengine.TransactionWithDetails
import com.example.core.firebase.CloudSyncViewModel
import com.example.core.firebase.FirebaseSyncRepository
import com.example.core.firebase.attemptAutoSignIn
import com.example.core.firebase.authStateFlow
import com.example.core.firebase.onGoogleSignInClicked
import com.example.core.firebase.signOutGoogle
import com.example.core.localization.EnStrings
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.LocalIsUrdu
import com.example.core.localization.UrStrings
import com.example.feature.cashflow.CashflowListScreen
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.entry.CashflowEntryType
import com.example.feature.entry.ExpenseIncomeEntryScreen
import com.example.feature.hisab.LoansScreen
import com.example.feature.more.CloudSyncUiBridge
import com.example.feature.more.MoreHubScreen
import com.example.feature.more.MoreSubScreen
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.pin.PinLockScreen
import com.example.feature.splash.SplashScreen
import com.example.ui.theme.DailyHisabTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class MainTab(
    val tag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("nav_home", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPENSES("nav_expenses", Icons.Rounded.ArrowCircleUp, Icons.Outlined.ArrowCircleUp),
    INCOME("nav_income", Icons.Rounded.ArrowCircleDown, Icons.Outlined.ArrowCircleDown),
    LOANS("nav_loans", Icons.Rounded.Handshake, Icons.Outlined.Handshake),
    PROFILE("nav_profile", Icons.Rounded.Person, Icons.Outlined.Person)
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
                val context = LocalContext.current
                val onboardingScope = androidx.compose.runtime.rememberCoroutineScope()
                var isRestoring by remember { mutableStateOf(false) }
                var restoreError by remember { mutableStateOf<String?>(null) }

                OnboardingScreen(
                    currentLanguage = prefs.languageCode,
                    isRestoringFromCloud = isRestoring,
                    restoreError = restoreError,
                    onLanguageSelected = { viewModel.setLanguage(it) },
                    onSignInAndRestore = {
                        if (!isRestoring) {
                            onboardingScope.launch {
                                isRestoring = true
                                restoreError = null
                                onGoogleSignInClicked(
                                    activityContext = context,
                                    onAuthSuccess = { user ->
                                        onboardingScope.launch {
                                            val appCtx = context.applicationContext
                                            val repo = FirebaseSyncRepository(
                                                context = appCtx,
                                                db = DailyHisabDatabase.getInstance(appCtx)
                                            )
                                            val syncResult = repo.syncBidirectional(
                                                displayName = user.displayName.orEmpty(),
                                                email = user.email,
                                                languageCode = prefs.languageCode,
                                                currencyCode = prefs.currencyCode
                                            )
                                            isRestoring = false
                                            syncResult
                                                .onSuccess { summary ->
                                                    val profile = summary.restoredProfile
                                                    val restoredName = profile?.displayName?.takeIf { it.isNotBlank() }
                                                        ?: user.displayName.orEmpty()
                                                    val restoredLang = profile?.languageCode?.takeIf { it == "en" || it == "ur" }
                                                        ?: prefs.languageCode
                                                    val restoredCurrency = profile?.currencyCode?.takeIf { it.length in 3..5 }
                                                        ?: prefs.currencyCode
                                                    viewModel.completeOnboardingFromCloud(
                                                        userName = restoredName,
                                                        languageCode = restoredLang,
                                                        currencyCode = restoredCurrency
                                                    )
                                                }
                                                .onFailure { err ->
                                                    restoreError = err.message ?: "Could not restore cloud data."
                                                }
                                        }
                                    },
                                    onAuthCancelled = {
                                        isRestoring = false
                                    },
                                    onAuthError = { msg ->
                                        isRestoring = false
                                        restoreError = msg
                                    }
                                )
                            }
                        }
                    },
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
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val syncQueue by viewModel.syncQueue.collectAsStateWithLifecycle()
    val backupRecords by viewModel.backupRecords.collectAsStateWithLifecycle()
    val reportSummary by viewModel.reportSummary.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var profileSubScreen by remember { mutableStateOf(MoreSubScreen.HUB) }

    // Full-screen Expense / Income entry state (supports both Create & Edit)
    var activeCashflowEntryType by remember { mutableStateOf<CashflowEntryType?>(null) }
    var editingTransaction by remember { mutableStateOf<TransactionWithDetails?>(null) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val shellScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Observe Firebase Auth reactively; offline-first mode runs cleanly when currentUser == null.
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var isSigningIn by remember { mutableStateOf(false) }
    var isSigningOut by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Silent auto sign-in for returning Google users without blocking offline experience
    LaunchedEffect(Unit) {
        attemptAutoSignIn(context)
    }

    // Tear down Firestore listeners BEFORE revoking Firebase Auth token
    LaunchedEffect(isSigningOut) {
        if (isSigningOut) {
            signOutGoogle(context)
            isSigningOut = false
        }
    }

    // Tear down Firestore listeners BEFORE deleting account & wiping data
    LaunchedEffect(isDeletingAccount) {
        if (isDeletingAccount) {
            viewModel.deleteAccountCompletely(strings.accountDeletedMsg) {
                isDeletingAccount = false
            }
        }
    }

    // Gate CloudSyncViewModel strictly behind key(user.uid) so zero Firestore listeners exist while signed out
    val activeUser = if (isSigningOut || isDeletingAccount) null else currentUser
    val cloudSyncBridge: CloudSyncUiBridge = if (activeUser == null) {
        CloudSyncUiBridge.SignedOut(
            isSigningIn = isSigningIn,
            authError = authError,
            onSignInWithGoogle = {
                if (!isSigningIn) {
                    shellScope.launch {
                        isSigningIn = true
                        authError = null
                        onGoogleSignInClicked(
                            activityContext = context,
                            onAuthSuccess = {
                                isSigningIn = false
                                authError = null
                            },
                            onAuthCancelled = {
                                isSigningIn = false
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                authError = msg
                            }
                        )
                    }
                }
            }
        )
    } else {
        key(activeUser.uid) {
            val appContext = context.applicationContext
            val cloudViewModel: CloudSyncViewModel = viewModel(
                key = "cloud_sync_${activeUser.uid}",
                factory = viewModelFactory {
                    initializer {
                        CloudSyncViewModel(
                            repository = FirebaseSyncRepository(
                                context = appContext,
                                db = DailyHisabDatabase.getInstance(appContext)
                            ),
                            userId = activeUser.uid
                        )
                    }
                }
            )
            val cloudDataState by cloudViewModel.cloudState.collectAsStateWithLifecycle()
            val isSyncing by cloudViewModel.isSyncing.collectAsStateWithLifecycle()
            val lastSyncResult by cloudViewModel.lastSyncResult.collectAsStateWithLifecycle()
            val syncError by cloudViewModel.syncError.collectAsStateWithLifecycle()
            val hasCompletedInitialSync by cloudViewModel.hasCompletedInitialSync.collectAsStateWithLifecycle()

            // Compute lightweight local data fingerprint to auto-sync any local mutation in background
            val localChangeFingerprint = remember(
                syncQueue,
                accounts,
                transactions,
                loans,
                savingsGoals,
                budgets
            ) {
                val pendingQueue = syncQueue.count { it.syncStatus != "SYNCED" }
                val accStamp = accounts.sumOf { it.account.updatedAt }
                val txStamp = transactions.sumOf { it.transaction.updatedAt }
                val loanStamp = loans.sumOf { it.loan.updatedAt + it.payments.size }
                val goalStamp = savingsGoals.sumOf { it.goal.updatedAt + it.allocatedMinor + it.allocations.size }
                val budgetStamp = budgets.sumOf { it.budget.updatedAt }
                "$pendingQueue|$accStamp|$txStamp|$loanStamp|$goalStamp|$budgetStamp"
            }
            var lastAutoSyncedFingerprint by remember(activeUser.uid) { mutableStateOf("") }

            // 1. Automatic bidirectional sync immediately on sign-in / app launch
            LaunchedEffect(activeUser.uid) {
                cloudViewModel.syncNow(
                    displayName = prefs.userName.ifBlank { activeUser.displayName.orEmpty() },
                    email = activeUser.email,
                    languageCode = prefs.languageCode,
                    currencyCode = prefs.currencyCode,
                    silent = true
                ) { result ->
                    result.onSuccess { summary ->
                        lastAutoSyncedFingerprint = localChangeFingerprint
                        if (summary.pulledCount > 0) {
                            shellScope.launch {
                                snackbarHostState.showSnackbar(
                                    "${strings.cloudRestoredBannerMsg} (↓${summary.pulledCount})"
                                )
                            }
                        }
                    }
                }
            }

            // 2. Debounced automatic background cloud sync whenever local data changes
            LaunchedEffect(activeUser.uid, localChangeFingerprint, hasCompletedInitialSync) {
                if (hasCompletedInitialSync && localChangeFingerprint != lastAutoSyncedFingerprint) {
                    delay(1_200L)
                    cloudViewModel.syncNow(
                        displayName = prefs.userName.ifBlank { activeUser.displayName.orEmpty() },
                        email = activeUser.email,
                        languageCode = prefs.languageCode,
                        currencyCode = prefs.currencyCode,
                        silent = true
                    ) { result ->
                        if (result.isSuccess) {
                            lastAutoSyncedFingerprint = localChangeFingerprint
                        }
                    }
                }
            }

            CloudSyncUiBridge.SignedIn(
                displayName = activeUser.displayName?.takeIf { it.isNotBlank() }
                    ?: prefs.userName.ifBlank { strings.appName },
                email = activeUser.email,
                dataState = cloudDataState,
                isSyncing = isSyncing,
                lastSyncResult = lastSyncResult,
                syncError = syncError,
                onSyncNow = {
                    cloudViewModel.syncNow(
                        displayName = prefs.userName.ifBlank { activeUser.displayName.orEmpty() },
                        email = activeUser.email,
                        languageCode = prefs.languageCode,
                        currencyCode = prefs.currencyCode
                    ) { result ->
                        result.onSuccess { summary ->
                            shellScope.launch {
                                snackbarHostState.showSnackbar(
                                    "${strings.cloudSyncSuccessMsg} (↑${summary.pushedCount} ↓${summary.pulledCount})"
                                )
                            }
                        }
                    }
                },
                onSignOut = {
                    isSigningOut = true
                }
            )
        }
    }

    val showFullEntryScreen = (activeCashflowEntryType != null || editingTransaction != null) &&
        accounts.isNotEmpty()

    if (showFullEntryScreen) {
        ExpenseIncomeEntryScreen(
            initialType = activeCashflowEntryType ?: CashflowEntryType.EXPENSE,
            editingTransaction = editingTransaction,
            accounts = accounts,
            categories = categories,
            onBack = {
                activeCashflowEntryType = null
                editingTransaction = null
            },
            onCreateCategory = { name, type, onCreated ->
                viewModel.createCustomCategory(name, type, onCreated)
            },
            onSaveReceiptUri = { uri -> viewModel.saveReceiptFromUri(uri) },
            onSubmitIncome = { req ->
                viewModel.addIncome(req) {
                    activeCashflowEntryType = null
                    editingTransaction = null
                }
            },
            onSubmitExpense = { req ->
                viewModel.addExpense(req) {
                    activeCashflowEntryType = null
                    editingTransaction = null
                }
            },
            onUpdateTransaction = { req ->
                viewModel.updateCashflowTransaction(req) {
                    activeCashflowEntryType = null
                    editingTransaction = null
                }
            },
            onDeleteTransaction = { txId ->
                viewModel.deleteTransaction(txId) {
                    activeCashflowEntryType = null
                    editingTransaction = null
                }
            }
        )
        return
    }

    // Handle Android system back button cleanly across tabs & subviews
    BackHandler(enabled = selectedAccountId != null || currentTab != MainTab.HOME || profileSubScreen != MoreSubScreen.HUB) {
        when {
            currentTab == MainTab.PROFILE && profileSubScreen == MoreSubScreen.ACCOUNTS && selectedAccountId != null -> {
                selectedAccountId = null
            }
            currentTab == MainTab.PROFILE && profileSubScreen != MoreSubScreen.HUB -> {
                profileSubScreen = MoreSubScreen.HUB
            }
            else -> currentTab = MainTab.HOME
        }
    }

    val tabLabels = mapOf(
        MainTab.HOME to strings.navHome,
        MainTab.EXPENSES to strings.navExpenses,
        MainTab.INCOME to strings.navIncome,
        MainTab.LOANS to strings.navLoans,
        MainTab.PROFILE to strings.navProfile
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
                                if (tab != MainTab.PROFILE) {
                                    profileSubScreen = MoreSubScreen.HUB
                                    selectedAccountId = null
                                }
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
                    if (currentTab == MainTab.HOME) {
                        FloatingActionButton(
                            onClick = {
                                editingTransaction = null
                                activeCashflowEntryType = CashflowEntryType.EXPENSE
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
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            currentTab = tab
                                            if (tab != MainTab.PROFILE) {
                                                profileSubScreen = MoreSubScreen.HUB
                                                selectedAccountId = null
                                            }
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
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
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
                                onToggleLanguage = {
                                    viewModel.setLanguage(if (prefs.languageCode == "ur") "en" else "ur")
                                },
                                onAddCashflow = { type ->
                                    editingTransaction = null
                                    activeCashflowEntryType = type
                                },
                                onOpenLoans = {
                                    currentTab = MainTab.LOANS
                                },
                                onOpenGoals = {
                                    profileSubScreen = MoreSubScreen.GOALS_BUDGETS
                                    currentTab = MainTab.PROFILE
                                },
                                onAccountClick = { accId ->
                                    selectedAccountId = accId
                                    profileSubScreen = MoreSubScreen.ACCOUNTS
                                    currentTab = MainTab.PROFILE
                                },
                                onSeeAllAccounts = {
                                    selectedAccountId = null
                                    profileSubScreen = MoreSubScreen.ACCOUNTS
                                    currentTab = MainTab.PROFILE
                                },
                                onSeeAllExpenses = {
                                    currentTab = MainTab.EXPENSES
                                },
                                onEditTransaction = { tx ->
                                    editingTransaction = tx
                                    activeCashflowEntryType = if (tx.transaction.type == "INCOME") {
                                        CashflowEntryType.INCOME
                                    } else {
                                        CashflowEntryType.EXPENSE
                                    }
                                },
                                onDeleteTransaction = { txId ->
                                    viewModel.deleteTransaction(txId)
                                },
                                onSelectCurrency = { code ->
                                    viewModel.setCurrencyCode(code)
                                },
                                categories = categories
                            )

                            MainTab.EXPENSES -> CashflowListScreen(
                                entryType = CashflowEntryType.EXPENSE,
                                transactions = transactions,
                                categories = categories,
                                currencyCode = prefs.currencyCode,
                                onAddNew = {
                                    editingTransaction = null
                                    activeCashflowEntryType = CashflowEntryType.EXPENSE
                                },
                                onEditTransaction = { tx ->
                                    editingTransaction = tx
                                    activeCashflowEntryType = CashflowEntryType.EXPENSE
                                },
                                onDeleteTransaction = { txId ->
                                    viewModel.deleteTransaction(txId)
                                }
                            )

                            MainTab.INCOME -> CashflowListScreen(
                                entryType = CashflowEntryType.INCOME,
                                transactions = transactions,
                                categories = categories,
                                currencyCode = prefs.currencyCode,
                                onAddNew = {
                                    editingTransaction = null
                                    activeCashflowEntryType = CashflowEntryType.INCOME
                                },
                                onEditTransaction = { tx ->
                                    editingTransaction = tx
                                    activeCashflowEntryType = CashflowEntryType.INCOME
                                },
                                onDeleteTransaction = { txId ->
                                    viewModel.deleteTransaction(txId)
                                }
                            )

                            MainTab.LOANS -> LoansScreen(
                                loans = loans,
                                accounts = accounts,
                                defaultCurrency = prefs.currencyCode,
                                onBorrow = { viewModel.borrowMoney(it) },
                                onLend = { viewModel.lendMoney(it) },
                                onRepay = { viewModel.repayLoan(it) },
                                onEditLoan = { viewModel.updateLoan(it) },
                                onReverseLoan = { viewModel.reverseLoan(it) },
                                onDeleteLoan = { viewModel.deleteLoan(it) },
                                onEditPayment = { viewModel.updateLoanPayment(it) },
                                onReversePayment = { viewModel.reverseLoanPayment(it) },
                                onDeletePayment = { viewModel.deleteLoanPayment(it) }
                            )

                            MainTab.PROFILE -> MoreHubScreen(
                                activeSubScreen = profileSubScreen,
                                onNavigateSubScreen = { profileSubScreen = it },
                                prefs = prefs,
                                report = reportSummary,
                                accounts = accounts,
                                archivedAccounts = archivedAccounts,
                                selectedAccountId = selectedAccountId,
                                onSelectAccount = { selectedAccountId = it },
                                transactions = transactions,
                                categories = categories,
                                savingsGoals = savingsGoals,
                                budgets = budgets,
                                auditLogs = auditLogs,
                                syncQueue = syncQueue,
                                backupRecords = backupRecords,
                                cloudSyncBridge = cloudSyncBridge,
                                onCreateAccount = { name, subtype, currency, opening ->
                                    viewModel.createAccount(name, subtype, currency, opening)
                                },
                                onUpdateAccount = { viewModel.updateAccount(it) },
                                onDeleteAccount = { viewModel.deleteAccount(it) },
                                onSetAccountArchived = { id, archived ->
                                    viewModel.setAccountArchived(id, archived)
                                },
                                onEditTransaction = { tx ->
                                    editingTransaction = tx
                                    activeCashflowEntryType = if (tx.transaction.type == "INCOME") {
                                        CashflowEntryType.INCOME
                                    } else {
                                        CashflowEntryType.EXPENSE
                                    }
                                },
                                onDeleteTransaction = { txId ->
                                    viewModel.deleteTransaction(txId)
                                },
                                onCreateGoal = { n, t, cur -> viewModel.createSavingsGoal(n, t, cur) },
                                onUpdateGoal = { id, n, t -> viewModel.updateSavingsGoal(id, n, t) },
                                onDeleteGoal = { viewModel.deleteSavingsGoal(it) },
                                onRecordAllocation = { viewModel.recordGoalAllocation(it) },
                                onUpdateAllocation = { viewModel.updateGoalAllocation(it) },
                                onDeleteAllocation = { viewModel.deleteGoalAllocation(it) },
                                onAddBudget = { cat, amt, cur -> viewModel.addBudget(cat, amt, cur) },
                                onUpdateBudget = { id, cat, amt -> viewModel.updateBudget(id, cat, amt) },
                                onDeleteBudget = { viewModel.deleteBudget(it) },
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
                                onResetAccountData = {
                                    viewModel.resetAccountData(strings.accountDataResetMsg) {
                                        profileSubScreen = MoreSubScreen.HUB
                                        selectedAccountId = null
                                        currentTab = MainTab.HOME
                                    }
                                },
                                onDeleteUserAccount = {
                                    isDeletingAccount = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
