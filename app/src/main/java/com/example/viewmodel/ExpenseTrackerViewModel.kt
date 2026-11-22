package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CategorizationSuggestion
import com.example.ai.GeminiExpenseAiService
import com.example.data.AlertSeverity
import com.example.data.BudgetAlert
import com.example.data.BudgetProgress
import com.example.data.BudgetThresholdEvent
import com.example.data.CategoryBudget
import com.example.data.CurrencyOption
import com.example.data.DateUtils
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRepository
import com.example.data.InMemoryUserSettingsStore
import com.example.data.MoneyFormatter
import com.example.data.UserPreferences
import com.example.data.UserSettingsStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface CategorizationUiState {
    data object Idle : CategorizationUiState
    data object Loading : CategorizationUiState
    data class Suggested(val suggestion: CategorizationSuggestion) : CategorizationUiState
    data class Error(val message: String) : CategorizationUiState
}

sealed interface InsightUiState {
    data object Idle : InsightUiState
    data object Loading : InsightUiState
    data class Streaming(val text: String) : InsightUiState
    data class Success(val text: String) : InsightUiState
    data class Error(val message: String) : InsightUiState
}

data class SettingsUiState(
    val primaryCurrency: CurrencyOption = CurrencyOption.USD,
    val asianCurrencies: List<CurrencyOption> = CurrencyOption.asianEntries,
    val globalCurrencies: List<CurrencyOption> = CurrencyOption.globalEntries,
    val isSavingCurrency: Boolean = false,
)

data class FolioDashboardData(
    val selectedMonthKey: String,
    val currency: CurrencyOption,
    val allExpenses: List<Expense>,
    val monthExpenses: List<Expense>,
    val todayTotalCents: Long,
    val monthTotalCents: Long,
    val budgets: List<CategoryBudget>,
    val budgetProgressList: List<BudgetProgress>,
    val activeAlerts: List<BudgetAlert>,
    val totalMonthlyBudgetCents: Long,
)

class ExpenseTrackerViewModel(
    private val repository: ExpenseRepository,
    private val aiService: GeminiExpenseAiService,
    private val currentUserId: String,
    private val settingsStore: UserSettingsStore = InMemoryUserSettingsStore(),
) : ViewModel() {

    private val _selectedMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<ExpenseCategory?>(null)
    val selectedCategoryFilter: StateFlow<ExpenseCategory?> = _selectedCategoryFilter.asStateFlow()

    private val _categorizationState = MutableStateFlow<CategorizationUiState>(CategorizationUiState.Idle)
    val categorizationState: StateFlow<CategorizationUiState> = _categorizationState.asStateFlow()

    private val _insightState = MutableStateFlow<InsightUiState>(InsightUiState.Idle)
    val insightState: StateFlow<InsightUiState> = _insightState.asStateFlow()

    private val _mutationError = MutableStateFlow<String?>(null)
    val mutationError: StateFlow<String?> = _mutationError.asStateFlow()

    private val _thresholdEvent = MutableStateFlow<BudgetThresholdEvent?>(null)
    val thresholdEvent: StateFlow<BudgetThresholdEvent?> = _thresholdEvent.asStateFlow()

    private val _pendingCurrency = MutableStateFlow<CurrencyOption?>(null)
    private val _isSavingCurrency = MutableStateFlow(false)
    private val _currencySavedEvent = MutableStateFlow<CurrencyOption?>(null)
    val currencySavedEvent: StateFlow<CurrencyOption?> = _currencySavedEvent.asStateFlow()

    private var categorizeJob: Job? = null
    private var insightJob: Job? = null

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private val localCurrencyFlow: StateFlow<CurrencyOption?> =
        settingsStore.observePrimaryCurrency(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null,
            )

    private val cloudPreferencesFlow: StateFlow<UserPreferences?> =
        repository.observePreferences(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing preferences stream", root)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null,
            )

    val settingsState: StateFlow<SettingsUiState> = combine(
        localCurrencyFlow,
        cloudPreferencesFlow,
        _pendingCurrency,
        _isSavingCurrency,
    ) { localCurrency, cloudPrefs, pendingCurrency, isSaving ->
        val resolved = pendingCurrency ?: localCurrency ?: cloudPrefs?.currencyEnum ?: CurrencyOption.USD
        SettingsUiState(
            primaryCurrency = resolved,
            asianCurrencies = CurrencyOption.asianEntries,
            globalCurrencies = CurrencyOption.globalEntries,
            isSavingCurrency = isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SettingsUiState(),
    )

    init {
        viewModelScope.launch {
            var lastCloudCurrency: CurrencyOption? = null
            cloudPreferencesFlow
                .filterNotNull()
                .map { it.currencyEnum }
                .distinctUntilChanged()
                .collect { cloudCurrency ->
                    val localCurrency = settingsStore.observePrimaryCurrency(currentUserId).first()
                    val shouldAdoptCloud = localCurrency == null ||
                        (lastCloudCurrency != null && lastCloudCurrency != cloudCurrency)
                    if (_pendingCurrency.value == null && shouldAdoptCloud) {
                        settingsStore.savePrimaryCurrency(currentUserId, cloudCurrency)
                    }
                    lastCloudCurrency = cloudCurrency
                }
        }
    }

    val dashboardState: StateFlow<DataUiState<FolioDashboardData>> = combine(
        repository.observeExpenses(currentUserId),
        repository.observeBudgets(currentUserId),
        settingsState,
        _selectedMonthKey,
    ) { expenses, budgets, settings, monthKey ->
        val currency = settings.primaryCurrency
        val nowMillis = System.currentTimeMillis()
        val monthExpenses = expenses.filter { it.monthKey == monthKey }
        val todayTotalCents = expenses
            .filter { DateUtils.isSameDay(it.expenseDateMillis, nowMillis) }
            .sumOf { it.amountCents }
        val monthTotalCents = monthExpenses.sumOf { it.amountCents }

        val spentByCategory = monthExpenses
            .groupBy { it.categoryEnum }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }

        val progressList = budgets
            .map { budget ->
                val cat = budget.categoryEnum
                val spent = spentByCategory[cat] ?: 0L
                val limit = budget.monthlyLimitCents.coerceAtLeast(1L)
                val percent = ((spent * 100.0) / limit).toInt()
                val severity = when {
                    spent >= limit -> AlertSeverity.EXCEEDED
                    percent >= budget.warningThresholdPercent -> AlertSeverity.APPROACHING
                    else -> AlertSeverity.HEALTHY
                }
                BudgetProgress(
                    budget = budget,
                    category = cat,
                    spentCents = spent,
                    remainingCents = limit - spent,
                    percentUsed = percent,
                    severity = severity,
                )
            }
            .sortedWith(
                compareByDescending<BudgetProgress> { it.severity.ordinal }
                    .thenByDescending { it.percentUsed }
            )

        val alerts = progressList
            .filter { it.severity != AlertSeverity.HEALTHY }
            .map { bp ->
                BudgetAlert(
                    category = bp.category,
                    severity = bp.severity,
                    spentCents = bp.spentCents,
                    limitCents = bp.budget.monthlyLimitCents,
                    percentUsed = bp.percentUsed,
                    warningThresholdPercent = bp.budget.warningThresholdPercent,
                )
            }

        val totalBudgetCents = budgets.sumOf { it.monthlyLimitCents }

        FolioDashboardData(
            selectedMonthKey = monthKey,
            currency = currency,
            allExpenses = expenses,
            monthExpenses = monthExpenses,
            todayTotalCents = todayTotalCents,
            monthTotalCents = monthTotalCents,
            budgets = budgets,
            budgetProgressList = progressList,
            activeAlerts = alerts,
            totalMonthlyBudgetCents = totalBudgetCents,
        )
    }
        .map<FolioDashboardData, DataUiState<FolioDashboardData>> { DataUiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing dashboard streams", root)
            emit(DataUiState.Error(root.message ?: "Unable to sync your expense ledger."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading,
        )

    fun shiftMonth(delta: Int) {
        _selectedMonthKey.value = DateUtils.shiftMonthKey(_selectedMonthKey.value, delta)
    }

    fun selectCategoryFilter(category: ExpenseCategory?) {
        _selectedCategoryFilter.value = if (_selectedCategoryFilter.value == category) null else category
    }

    fun clearMutationError() {
        _mutationError.value = null
    }

    fun dismissThresholdEvent() {
        _thresholdEvent.value = null
    }

    fun dismissCurrencySavedEvent() {
        _currencySavedEvent.value = null
    }

    fun resetCategorizationState() {
        categorizeJob?.cancel()
        _categorizationState.value = CategorizationUiState.Idle
    }

    fun requestAutoCategorize(
        merchant: String,
        description: String,
        amountInput: String,
        currency: CurrencyOption,
    ) {
        if (merchant.isBlank() && description.isBlank()) {
            _categorizationState.value = CategorizationUiState.Error(
                "Enter a merchant name or spending description first."
            )
            return
        }
        categorizeJob?.cancel()
        categorizeJob = viewModelScope.launch {
            _categorizationState.value = CategorizationUiState.Loading
            val amountCents = MoneyFormatter.parseAmountToCents(amountInput, currency)
            val amountHint = amountCents?.let { MoneyFormatter.formatCents(it, currency) }
            val result = aiService.categorizeExpense(
                merchantInput = merchant,
                descriptionInput = description,
                amountHint = amountHint,
            )
            result.fold(
                onSuccess = { suggestion ->
                    _categorizationState.value = CategorizationUiState.Suggested(suggestion)
                },
                onFailure = { error ->
                    _categorizationState.value = CategorizationUiState.Error(
                        error.message ?: "Could not auto-categorize right now."
                    )
                }
            )
        }
    }

    fun saveExpense(
        editingExpense: Expense?,
        amountCents: Long,
        merchant: String,
        description: String,
        category: ExpenseCategory,
        autoCategorized: Boolean,
        autoCategoryReason: String?,
        expenseDateMillis: Long,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            val currentData = (dashboardState.value as? DataUiState.Success)?.data
            val previousSpentInCategory = currentData?.monthExpenses
                ?.filter { it.categoryEnum == category && it.id != editingExpense?.id }
                ?.sumOf { it.amountCents } ?: 0L

            val result = if (editingExpense == null) {
                repository.addExpense(
                    userId = currentUserId,
                    amountCents = amountCents,
                    merchant = merchant,
                    description = description,
                    category = category,
                    autoCategorized = autoCategorized,
                    autoCategoryReason = autoCategoryReason,
                    expenseDateMillis = expenseDateMillis,
                )
            } else {
                repository.updateExpense(
                    userId = currentUserId,
                    expenseId = editingExpense.id,
                    amountCents = amountCents,
                    merchant = merchant,
                    description = description,
                    category = category,
                    autoCategorized = autoCategorized,
                    autoCategoryReason = autoCategoryReason,
                    expenseDateMillis = expenseDateMillis,
                )
            }

            result.fold(
                onSuccess = {
                    val savedMonthKey = DateUtils.monthKeyFromMillis(expenseDateMillis)
                    if (currentData != null && savedMonthKey == currentData.selectedMonthKey) {
                        val budget = currentData.budgets.firstOrNull { it.categoryEnum == category }
                        if (budget != null && budget.monthlyLimitCents > 0L) {
                            val newSpent = previousSpentInCategory + amountCents
                            val percent = ((newSpent * 100.0) / budget.monthlyLimitCents).toInt()
                            val severity = when {
                                newSpent >= budget.monthlyLimitCents -> AlertSeverity.EXCEEDED
                                percent >= budget.warningThresholdPercent -> AlertSeverity.APPROACHING
                                else -> AlertSeverity.HEALTHY
                            }
                            if (severity != AlertSeverity.HEALTHY) {
                                _thresholdEvent.value = BudgetThresholdEvent(
                                    category = category,
                                    severity = severity,
                                    spentCents = newSpent,
                                    limitCents = budget.monthlyLimitCents,
                                    percentUsed = percent,
                                )
                            }
                        }
                    }
                    onSaved()
                },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to save expense."
                }
            )
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(currentUserId, expenseId).onFailure { error ->
                _mutationError.value = error.localizedMessage ?: "Failed to delete expense."
            }
        }
    }

    fun upsertBudget(
        category: ExpenseCategory,
        monthlyLimitCents: Long,
        warningThresholdPercent: Int,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.upsertBudget(
                userId = currentUserId,
                category = category,
                monthlyLimitCents = monthlyLimitCents,
                warningThresholdPercent = warningThresholdPercent,
            ).fold(
                onSuccess = { onSaved() },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to save budget."
                }
            )
        }
    }

    fun deleteBudget(category: ExpenseCategory, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteBudget(currentUserId, category).fold(
                onSuccess = { onDeleted() },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to remove budget."
                }
            )
        }
    }

    fun updateCurrency(currency: CurrencyOption) {
        viewModelScope.launch {
            _pendingCurrency.value = currency
            _isSavingCurrency.value = true
            settingsStore.savePrimaryCurrency(currentUserId, currency)
            val result = repository.saveCurrencyPreference(currentUserId, currency)
            _isSavingCurrency.value = false
            _pendingCurrency.value = null
            result.fold(
                onSuccess = {
                    _currencySavedEvent.value = currency
                },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Saved locally; cloud sync pending."
                }
            )
        }
    }

    fun askSpendingAdvisor(question: String) {
        val currentData = (dashboardState.value as? DataUiState.Success)?.data
        if (currentData == null) {
            _insightState.value = InsightUiState.Error("Wait for your ledger to finish loading first.")
            return
        }
        val trimmedQuestion = question.trim()
        if (trimmedQuestion.isEmpty()) {
            _insightState.value = InsightUiState.Error("Enter a question or pick an analysis prompt.")
            return
        }

        insightJob?.cancel()
        insightJob = viewModelScope.launch {
            _insightState.value = InsightUiState.Loading
            var lastText = ""
            try {
                aiService.streamFinancialInsight(
                    userQuestion = trimmedQuestion,
                    monthKey = currentData.selectedMonthKey,
                    currency = currentData.currency,
                    monthExpenses = currentData.monthExpenses,
                    budgetProgress = currentData.budgetProgressList,
                ).collect { text ->
                    lastText = text
                    _insightState.value = InsightUiState.Streaming(text)
                }
                if (lastText.isNotBlank()) {
                    _insightState.value = InsightUiState.Success(lastText)
                } else {
                    _insightState.value = InsightUiState.Error("No insight returned. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI financial advisor failed", e)
                _insightState.value = InsightUiState.Error(
                    e.localizedMessage ?: "Unable to generate insight right now."
                )
            }
        }
    }

    private companion object {
        const val TAG = "ExpenseTrackerVM"
    }
}
