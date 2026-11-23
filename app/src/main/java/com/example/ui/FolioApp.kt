package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.data.DataStoreUserSettingsStore
import com.example.data.UserSettingsStore
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.GeminiExpenseAiService
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.AlertSeverity
import com.example.data.BudgetProgress
import com.example.data.CategoryBudget
import com.example.data.CurrencyOption
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRepository
import com.example.data.MoneyFormatter
import com.example.data.ResidenceCountryCatalog
import com.example.data.ResidenceCountryOption
import com.example.data.SavingsGoal
import com.example.ui.screens.BudgetEditSheet
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.ExpenseEntrySheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SalaryPlanSheet
import com.example.ui.screens.SavingsGoalEditSheet
import com.example.ui.screens.ThemeCustomizerSheet
import com.example.ui.screens.TodayLedgerScreen
import com.example.ui.screens.WorkScheduleEditSheet
import com.example.ui.screens.WorkScheduleScreen
import com.example.ui.theme.AppThemeSettings
import com.example.viewmodel.DataUiState
import com.example.viewmodel.ExpenseTrackerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

enum class FolioTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    LEDGER(R.string.nav_ledger, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    BUDGETS(R.string.nav_budgets, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    WORK(R.string.nav_work, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    PROFILE(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person),
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(
    auth: FirebaseAuth = Firebase.auth,
    settingsStore: UserSettingsStore? = null,
    themeSettings: AppThemeSettings? = null,
) {
    val context = LocalContext.current
    val resolvedSettingsStore = settingsStore ?: remember(context) {
        DataStoreUserSettingsStore(context.applicationContext)
    }
    val observedThemeSettings by resolvedSettingsStore.observeThemeSettings().collectAsStateWithLifecycle(
        initialValue = AppThemeSettings()
    )
    val activeThemeSettings = themeSettings ?: observedThemeSettings
    val scope = rememberCoroutineScope()
    var showThemeSheet by remember { mutableStateOf(false) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    val observedUserCurrency by resolvedSettingsStore
        .observePrimaryCurrency(user?.uid.orEmpty())
        .collectAsStateWithLifecycle(initialValue = CurrencyOption.USD)
    val previewCurrency = observedUserCurrency ?: CurrencyOption.USD

    if (user == null) {
        AuthScreen(
            onAuthSuccess = {},
            onOpenThemeCustomizer = { showThemeSheet = true },
        )
    } else {
        key(user.uid) {
            FolioAuthenticatedShell(
                currentUserId = user.uid,
                userEmail = user.email,
                userDisplayName = user.displayName,
                settingsStore = resolvedSettingsStore,
                themeSettings = activeThemeSettings,
                onOpenThemeCustomizer = { showThemeSheet = true },
            )
        }
    }

    if (showThemeSheet) {
        ThemeCustomizerSheet(
            themeSettings = activeThemeSettings,
            previewCurrency = previewCurrency,
            onSelectThemeMode = { mode ->
                scope.launch { resolvedSettingsStore.saveThemeMode(mode) }
            },
            onSelectPalette = { palette ->
                scope.launch { resolvedSettingsStore.selectPalette(palette) }
            },
            onSaveCustomPalette = { customPalette ->
                scope.launch { resolvedSettingsStore.saveCustomPalette(customPalette) }
            },
            onDeleteCustomPalette = { paletteId ->
                scope.launch { resolvedSettingsStore.deleteCustomPalette(paletteId) }
            },
            onDismiss = { showThemeSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolioAuthenticatedShell(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
    settingsStore: UserSettingsStore,
    themeSettings: AppThemeSettings,
    onOpenThemeCustomizer: () -> Unit,
) {
    val viewModel: ExpenseTrackerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ExpenseTrackerViewModel(
                    repository = ExpenseRepository(db),
                    aiService = GeminiExpenseAiService(),
                    currentUserId = currentUserId,
                    settingsStore = settingsStore,
                )
            }
        }
    )

    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val categorizationState by viewModel.categorizationState.collectAsStateWithLifecycle()
    val mutationError by viewModel.mutationError.collectAsStateWithLifecycle()
    val thresholdEvent by viewModel.thresholdEvent.collectAsStateWithLifecycle()
    val currencySavedEvent by viewModel.currencySavedEvent.collectAsStateWithLifecycle()
    val isSyncingCalendar by viewModel.isSyncingCalendar.collectAsStateWithLifecycle()
    val calendarSyncMessage by viewModel.calendarSyncMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(FolioTab.LEDGER) }
    var showCurrencyPickerDialog by remember { mutableStateOf(false) }
    var showCountryPickerDialog by remember { mutableStateOf(false) }

    // Expense sheet state
    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }

    // Budget sheet state
    var showBudgetSheet by remember { mutableStateOf(false) }
    var budgetInitialCategory by remember { mutableStateOf(ExpenseCategory.ENTERTAINMENT) }
    var editingBudget by remember { mutableStateOf<CategoryBudget?>(null) }

    // Salary & savings plan sheet state
    var showSalaryPlanSheet by remember { mutableStateOf(false) }

    // Work schedule & daily costs sheet state
    var showWorkScheduleSheet by remember { mutableStateOf(false) }

    // Savings goal sheet state
    var showSavingsGoalSheet by remember { mutableStateOf(false) }
    var editingSavingsGoal by remember { mutableStateOf<SavingsGoal?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentData = (dashboardState as? DataUiState.Success)?.data

    // Show immediate budget warning / exceeded alert notification after saving an expense
    LaunchedEffect(thresholdEvent) {
        val event = thresholdEvent ?: return@LaunchedEffect
        val currency = currentData?.currency ?: CurrencyOption.USD
        val message = if (event.severity == AlertSeverity.EXCEEDED) {
            "Alert: ${event.category.displayName} exceeded monthly budget (${event.percentUsed}% — ${MoneyFormatter.formatCents(event.spentCents, currency)} / ${MoneyFormatter.formatCents(event.limitCents, currency)})."
        } else {
            "Heads up: ${event.category.displayName} reached ${event.percentUsed}% of its ${MoneyFormatter.formatCents(event.limitCents, currency)} monthly budget."
        }
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Long,
        )
        viewModel.dismissThresholdEvent()
    }

    LaunchedEffect(mutationError) {
        val err = mutationError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = err, duration = SnackbarDuration.Short)
        viewModel.clearMutationError()
    }

    LaunchedEffect(currencySavedEvent) {
        val savedCurrency = currencySavedEvent ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = "Primary currency saved: ${savedCurrency.code} (${savedCurrency.symbol})",
            duration = SnackbarDuration.Short
        )
        viewModel.dismissCurrencySavedEvent()
    }

    LaunchedEffect(calendarSyncMessage) {
        val msg = calendarSyncMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = msg,
            duration = SnackbarDuration.Short
        )
        viewModel.dismissCalendarSyncMessage()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val alertCount = currentData?.activeAlerts?.size ?: 0
        val activeCurrency = settingsState.primaryCurrency

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    actions = {
                        TextButton(
                            onClick = { showCurrencyPickerDialog = true },
                            modifier = Modifier.testTag("topbar_currency_button")
                        ) {
                            Text(
                                text = "${activeCurrency.code} ${activeCurrency.symbol}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenThemeCustomizer,
                            modifier = Modifier.testTag("topbar_theme_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "App theme and colors",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        FolioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == FolioTab.BUDGETS && alertCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text(alertCount.toString()) }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentData != null) {
                    when (currentTab) {
                        FolioTab.LEDGER -> {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    editingExpense = null
                                    viewModel.resetCategorizationState()
                                    showExpenseSheet = true
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null
                                    )
                                },
                                text = { Text(stringResource(R.string.add_expense)) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("primary_fab")
                            )
                        }

                        FolioTab.BUDGETS -> {
                            FloatingActionButton(
                                onClick = {
                                    val unconfigured = ExpenseCategory.entries.firstOrNull { cat ->
                                        currentData.budgets.none { it.categoryEnum == cat }
                                    } ?: ExpenseCategory.ENTERTAINMENT
                                    budgetInitialCategory = unconfigured
                                    editingBudget = currentData.budgets.firstOrNull { it.categoryEnum == unconfigured }
                                    showBudgetSheet = true
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("primary_fab")
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_set_budget_cap),
                                    contentDescription = stringResource(R.string.set_budget),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        FolioTab.WORK -> {
                            FloatingActionButton(
                                onClick = { showWorkScheduleSheet = true },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("primary_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditCalendar,
                                    contentDescription = "Edit work schedule"
                                )
                            }
                        }

                        FolioTab.PROFILE -> Unit
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FolioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == FolioTab.BUDGETS && alertCount > 0) {
                                        BadgedBox(badge = { Badge { Text(alertCount.toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val state = dashboardState) {
                        DataUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        is DataUiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        is DataUiState.Success -> {
                            val data = state.data
                            val contentModifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)

                            when (currentTab) {
                                FolioTab.LEDGER -> TodayLedgerScreen(
                                    data = data,
                                    selectedCategoryFilter = categoryFilter,
                                    onSelectCategoryFilter = viewModel::selectCategoryFilter,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onEditExpense = { expense ->
                                        editingExpense = expense
                                        viewModel.resetCategorizationState()
                                        showExpenseSheet = true
                                    },
                                    onOpenBudgets = { currentTab = FolioTab.BUDGETS },
                                    onEditSalaryPlan = { showSalaryPlanSheet = true },
                                    onAddSavingsGoal = {
                                        editingSavingsGoal = null
                                        showSavingsGoalSheet = true
                                    },
                                    onEditSavingsGoal = { goal ->
                                        editingSavingsGoal = goal
                                        showSavingsGoalSheet = true
                                    },
                                    onUpdateGoalProgress = { goalId, newSavedCents ->
                                        val clampedCents = newSavedCents.coerceIn(0L, 10_000_000_000_000L)
                                        val goal = data.savingsGoals.firstOrNull { it.id == goalId }
                                        viewModel.updateSavingsGoalProgress(goalId, clampedCents)
                                        if (goal != null && clampedCents >= goal.targetAmountCents && !goal.isCompleted) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = "Goal completed: ${goal.title}!",
                                                    duration = SnackbarDuration.Short,
                                                )
                                            }
                                        }
                                    },
                                    modifier = contentModifier,
                                )

                                FolioTab.BUDGETS -> BudgetsScreen(
                                    data = data,
                                    onAddBudget = { cat ->
                                        budgetInitialCategory = cat
                                        editingBudget = data.budgets.firstOrNull { it.categoryEnum == cat }
                                        showBudgetSheet = true
                                    },
                                    onEditBudget = { progress: BudgetProgress ->
                                        budgetInitialCategory = progress.category
                                        editingBudget = progress.budget
                                        showBudgetSheet = true
                                    },
                                    onEditSalaryPlan = { showSalaryPlanSheet = true },
                                    modifier = contentModifier,
                                )

                                FolioTab.WORK -> WorkScheduleScreen(
                                    data = data,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onOpenScheduleEditor = { showWorkScheduleSheet = true },
                                    onUpdateDayStatus = viewModel::updateWorkDayStatus,
                                    onUpdateSalaryDate = viewModel::updateSalaryDate,
                                    isSyncingCalendar = isSyncingCalendar,
                                    onSyncGoogleCalendar = { includeObservances ->
                                        viewModel.syncGoogleCalendarHolidays(
                                            includeObservances = includeObservances
                                        )
                                    },
                                    onOpenCountryPicker = { showCountryPickerDialog = true },
                                    modifier = contentModifier,
                                )

                                FolioTab.PROFILE -> ProfileScreen(
                                    userDisplayName = userDisplayName,
                                    userEmail = userEmail,
                                    data = data,
                                    settingsState = settingsState,
                                    themeSettings = themeSettings,
                                    onSelectCurrency = viewModel::updateCurrency,
                                    onOpenCurrencyPicker = { showCurrencyPickerDialog = true },
                                    onOpenCountryPicker = { showCountryPickerDialog = true },
                                    onOpenThemeCustomizer = onOpenThemeCustomizer,
                                    onEditSalaryPlan = { showSalaryPlanSheet = true },
                                    onOpenBudgets = { currentTab = FolioTab.BUDGETS },
                                    onSignOut = {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    },
                                    modifier = contentModifier,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseSheet && currentData != null) {
        ExpenseEntrySheet(
            editingExpense = editingExpense,
            currency = currentData.currency,
            categorizationState = categorizationState,
            onAutoCategorize = { merchant, desc, amountInput ->
                viewModel.requestAutoCategorize(merchant, desc, amountInput, currentData.currency)
            },
            onSave = { amountCents, merchant, desc, category, autoCat, reason, dateMillis ->
                viewModel.saveExpense(
                    editingExpense = editingExpense,
                    amountCents = amountCents,
                    merchant = merchant,
                    description = desc,
                    category = category,
                    autoCategorized = autoCat,
                    autoCategoryReason = reason,
                    expenseDateMillis = dateMillis,
                    onSaved = {
                        showExpenseSheet = false
                        editingExpense = null
                    }
                )
            },
            onDelete = { expenseId ->
                viewModel.deleteExpense(expenseId)
                showExpenseSheet = false
                editingExpense = null
            },
            onDismiss = {
                showExpenseSheet = false
                editingExpense = null
            }
        )
    }

    if (showBudgetSheet && currentData != null) {
        BudgetEditSheet(
            initialCategory = budgetInitialCategory,
            existingBudget = editingBudget,
            configuredCategories = currentData.budgets.map { it.categoryEnum }.toSet(),
            currency = currentData.currency,
            onSave = { category, limitCents, warningPct ->
                viewModel.upsertBudget(
                    category = category,
                    monthlyLimitCents = limitCents,
                    warningThresholdPercent = warningPct,
                    onSaved = {
                        showBudgetSheet = false
                        editingBudget = null
                    }
                )
            },
            onDelete = { category ->
                viewModel.deleteBudget(
                    category = category,
                    onDeleted = {
                        showBudgetSheet = false
                        editingBudget = null
                    }
                )
            },
            onDismiss = {
                showBudgetSheet = false
                editingBudget = null
            }
        )
    }

    if (showSalaryPlanSheet && currentData != null) {
        SalaryPlanSheet(
            selectedMonthKey = currentData.selectedMonthKey,
            currency = currentData.currency,
            existingSummary = currentData.salaryCashflow,
            monthSpentCents = currentData.monthTotalCents,
            onSave = { salaryCents, savingsGoalCents, permanent ->
                viewModel.upsertSalaryPlan(
                    salaryCents = salaryCents,
                    savingsGoalCents = savingsGoalCents,
                    permanent = permanent,
                    onSaved = {
                        showSalaryPlanSheet = false
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = if (permanent) {
                                    "Permanent monthly salary & savings plan saved."
                                } else {
                                    "Salary & savings plan saved for ${com.example.data.DateUtils.formatMonthLabel(currentData.selectedMonthKey)}."
                                },
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                )
            },
            onDelete = { planScope ->
                viewModel.deleteSalaryPlan(
                    planScope = planScope,
                    onDeleted = {
                        showSalaryPlanSheet = false
                    }
                )
            },
            onDismiss = { showSalaryPlanSheet = false },
        )
    }

    if (showWorkScheduleSheet && currentData != null) {
        WorkScheduleEditSheet(
            monthKey = currentData.selectedMonthKey,
            existingPlan = currentData.workSchedule.plan,
            currency = currentData.currency,
            onSave = { updatedPlan ->
                viewModel.saveWorkSchedule(
                    plan = updatedPlan,
                    onSaved = {
                        showWorkScheduleSheet = false
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = "Work & daily cost schedule saved for ${com.example.data.DateUtils.formatMonthLabel(currentData.selectedMonthKey)}.",
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                )
            },
            onDismiss = { showWorkScheduleSheet = false },
        )
    }

    if (showSavingsGoalSheet && currentData != null) {
        SavingsGoalEditSheet(
            goal = editingSavingsGoal,
            currency = currentData.currency,
            onSave = { goalId, title, targetCents, savedCents, iconName ->
                viewModel.upsertSavingsGoal(
                    goalId = goalId,
                    title = title,
                    targetAmountCents = targetCents,
                    savedAmountCents = savedCents,
                    categoryIconName = iconName,
                    onSaved = {
                        showSavingsGoalSheet = false
                        editingSavingsGoal = null
                        scope.launch {
                            val msg = if (savedCents >= targetCents) {
                                "Goal completed: $title!"
                            } else if (goalId == null) {
                                "Savings goal created: $title"
                            } else {
                                "Savings goal updated: $title"
                            }
                            snackbarHostState.showSnackbar(
                                message = msg,
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                )
            },
            onDelete = { goalId ->
                viewModel.deleteSavingsGoal(goalId)
                showSavingsGoalSheet = false
                editingSavingsGoal = null
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Savings goal removed.",
                        duration = SnackbarDuration.Short,
                    )
                }
            },
            onDismiss = {
                showSavingsGoalSheet = false
                editingSavingsGoal = null
            }
        )
    }

    if (showCurrencyPickerDialog) {
        val activeCurrency = settingsState.primaryCurrency
        var searchQuery by remember { mutableStateOf("") }
        var selectedSubRegion by remember { mutableStateOf<String?>(null) }
        val subRegions = remember {
            listOf("Asia", "Middle East", "Europe", "Americas", "Africa", "Oceania")
        }
        val asianCurrencies = remember(searchQuery, selectedSubRegion, settingsState.asianCurrencies) {
            settingsState.asianCurrencies.filter { option ->
                (selectedSubRegion == null || option.subRegion == selectedSubRegion) &&
                    option.matchesQuery(searchQuery)
            }
        }
        val globalCurrencies = remember(searchQuery, selectedSubRegion, settingsState.globalCurrencies) {
            settingsState.globalCurrencies.filter { option ->
                (selectedSubRegion == null || option.subRegion == selectedSubRegion) &&
                    option.matchesQuery(searchQuery)
            }
        }

        AlertDialog(
            onDismissRequest = { showCurrencyPickerDialog = false },
            title = { Text("Global Currencies (${CurrencyOption.entries.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search country, code, or currency") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("currency_search_input"),
                        shape = MaterialTheme.shapes.small
                    )
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "region_all") {
                            androidx.compose.material3.FilterChip(
                                selected = selectedSubRegion == null,
                                onClick = { selectedSubRegion = null },
                                label = { Text("All") },
                                modifier = Modifier.testTag("currency_region_all")
                            )
                        }
                        items(subRegions, key = { it }) { region ->
                            androidx.compose.material3.FilterChip(
                                selected = selectedSubRegion == region,
                                onClick = {
                                    selectedSubRegion = if (selectedSubRegion == region) null else region
                                },
                                label = { Text(region) },
                                modifier = Modifier.testTag("currency_region_${region.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                    if (asianCurrencies.isEmpty() && globalCurrencies.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching country or currency found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (asianCurrencies.isNotEmpty()) {
                                item(key = "header_asia") {
                                    Text(
                                        text = "POPULAR IN ASIA (${asianCurrencies.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                                    )
                                }
                                items(asianCurrencies, key = { it.code }) { option ->
                                    CurrencyOptionRow(
                                        option = option,
                                        selected = activeCurrency == option,
                                        onClick = {
                                            viewModel.updateCurrency(option)
                                            showCurrencyPickerDialog = false
                                        }
                                    )
                                }
                            }
                            if (globalCurrencies.isNotEmpty()) {
                                item(key = "header_global") {
                                    if (asianCurrencies.isNotEmpty()) {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                    }
                                    Text(
                                        text = "WORLDWIDE CURRENCIES (${globalCurrencies.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                                    )
                                }
                                items(globalCurrencies, key = { it.code }) { option ->
                                    CurrencyOptionRow(
                                        option = option,
                                        selected = activeCurrency == option,
                                        onClick = {
                                            viewModel.updateCurrency(option)
                                            showCurrencyPickerDialog = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCurrencyPickerDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showCountryPickerDialog) {
        ResidenceCountryPickerDialog(
            activeCountry = settingsState.residenceCountry,
            onSelectCountry = { country ->
                viewModel.updateResidenceCountry(country)
                showCountryPickerDialog = false
            },
            onDismiss = { showCountryPickerDialog = false },
        )
    }
}

@Composable
private fun ResidenceCountryPickerDialog(
    activeCountry: ResidenceCountryOption,
    onSelectCountry: (ResidenceCountryOption) -> Unit,
    onDismiss: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredCountries = remember(searchQuery) {
        ResidenceCountryCatalog.allCountries.filter { it.matchesQuery(searchQuery) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Country of Residence") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Select your country so Folio syncs matching Google Calendar holidays & Poya days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search country or ISO code (e.g. LK, India)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("country_search_input"),
                    shape = MaterialTheme.shapes.small
                )
                if (filteredCountries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching country found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredCountries, key = { it.code }) { country ->
                            val selected = country.code == activeCountry.code
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectCountry(country) }
                                    .testTag("country_${country.code.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = country.flagEmoji.ifBlank { country.code },
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = country.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = country.code,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun CurrencyOptionRow(
    option: CurrencyOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag("currency_${option.code.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = option.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.width(46.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = option.code,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• ${option.subRegion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = option.currencyName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    if (option.countries.isNotBlank()) {
                        Text(
                            text = option.countries,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (selected) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
