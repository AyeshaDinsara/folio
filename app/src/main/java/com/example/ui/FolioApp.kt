package com.example.ui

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.screens.BudgetEditSheet
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.ExpenseEntrySheet
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.TodayLedgerScreen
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

enum class FolioTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    LEDGER(R.string.nav_ledger, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    BUDGETS(R.string.nav_budgets, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    INSIGHTS(R.string.nav_insights, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            FolioAuthenticatedShell(
                currentUserId = user.uid,
                userEmail = user.email,
                userDisplayName = user.displayName,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FolioAuthenticatedShell(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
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
                    settingsStore = DataStoreUserSettingsStore(app.applicationContext),
                )
            }
        }
    )

    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val categorizationState by viewModel.categorizationState.collectAsStateWithLifecycle()
    val insightState by viewModel.insightState.collectAsStateWithLifecycle()
    val mutationError by viewModel.mutationError.collectAsStateWithLifecycle()
    val thresholdEvent by viewModel.thresholdEvent.collectAsStateWithLifecycle()
    val currencySavedEvent by viewModel.currencySavedEvent.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(FolioTab.LEDGER) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showCurrencyPickerDialog by remember { mutableStateOf(false) }

    // Expense sheet state
    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }

    // Budget sheet state
    var showBudgetSheet by remember { mutableStateOf(false) }
    var budgetInitialCategory by remember { mutableStateOf(ExpenseCategory.ENTERTAINMENT) }
    var editingBudget by remember { mutableStateOf<CategoryBudget?>(null) }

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
                            onClick = { showAccountDialog = true },
                            modifier = Modifier.testTag("account_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Account and currency settings",
                                tint = MaterialTheme.colorScheme.onSurface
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

                        FolioTab.INSIGHTS -> Unit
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
                                    modifier = contentModifier,
                                )

                                FolioTab.INSIGHTS -> InsightsScreen(
                                    data = data,
                                    insightState = insightState,
                                    onAskAdvisor = viewModel::askSpendingAdvisor,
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

    if (showAccountDialog) {
        val activeCurrency = settingsState.primaryCurrency
        val quickAsianCurrencies = remember {
            listOf(
                CurrencyOption.INR,
                CurrencyOption.JPY,
                CurrencyOption.SGD,
                CurrencyOption.CNY,
                CurrencyOption.KRW,
                CurrencyOption.THB,
                CurrencyOption.MYR,
                CurrencyOption.IDR,
                CurrencyOption.AED,
            )
        }
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("Settings & Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Signed-in Account",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = stringResource(R.string.currency_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                showAccountDialog = false
                                showCurrencyPickerDialog = true
                            }
                            .testTag("open_currency_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CurrencyExchange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${activeCurrency.code} (${activeCurrency.symbol})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${activeCurrency.currencyName} • ${if (activeCurrency.fractionDigits == 0) "Whole units" else "2 decimals"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "All (${settingsState.asianCurrencies.size + settingsState.globalCurrencies.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = "Quick switch Asian currencies (updates all inputs & budget totals):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        quickAsianCurrencies.forEach { option ->
                            val isSelected = activeCurrency == option
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.updateCurrency(option) },
                                label = { Text("${option.code} ${option.symbol}") },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier.testTag("quick_currency_${option.code.lowercase()}")
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showAccountDialog = false
                            signOut(credentialManager = credentialManager, scope = scope)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Text(stringResource(R.string.sign_out))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (showCurrencyPickerDialog) {
        val activeCurrency = settingsState.primaryCurrency
        var searchQuery by remember { mutableStateOf("") }
        val asianCurrencies = remember(searchQuery, settingsState.asianCurrencies) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) settingsState.asianCurrencies
            else settingsState.asianCurrencies.filter {
                it.code.lowercase().contains(q) ||
                    it.currencyName.lowercase().contains(q) ||
                    it.symbol.lowercase().contains(q)
            }
        }
        val globalCurrencies = remember(searchQuery, settingsState.globalCurrencies) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) settingsState.globalCurrencies
            else settingsState.globalCurrencies.filter {
                it.code.lowercase().contains(q) ||
                    it.currencyName.lowercase().contains(q) ||
                    it.symbol.lowercase().contains(q)
            }
        }

        AlertDialog(
            onDismissRequest = { showCurrencyPickerDialog = false },
            title = { Text("Primary Currency") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search Asia or global (e.g. INR, JPY, SGD)") },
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
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (asianCurrencies.isNotEmpty()) {
                            item(key = "header_asia") {
                                Text(
                                    text = "ASIA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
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
                                    text = "GLOBAL",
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
            },
            confirmButton = {
                TextButton(onClick = { showCurrencyPickerDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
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
                    modifier = Modifier.width(38.dp)
                )
                Column {
                    Text(
                        text = option.code,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = option.currencyName,
                        style = MaterialTheme.typography.bodySmall,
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
