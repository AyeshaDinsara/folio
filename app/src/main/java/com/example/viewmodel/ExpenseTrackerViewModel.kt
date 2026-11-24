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
import com.example.data.CalendarHolidayEvent
import com.example.data.CategoryBudget
import com.example.data.CurrencyOption
import com.example.data.DateUtils
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRepository
import com.example.data.GoogleCalendarSyncService
import com.example.data.InMemoryUserSettingsStore
import com.example.data.MoneyFormatter
import com.example.data.ResidenceCountryCatalog
import com.example.data.ResidenceCountryOption
import com.example.data.SalaryCashflowCalculator
import com.example.data.SalaryCashflowSummary
import com.example.data.SalaryPlan
import com.example.data.SavingsGoal
import com.example.data.UserPreferences
import com.example.data.UserSettingsStore
import com.example.data.ParsedSmsTransaction
import com.example.data.WorkDayStatus
import com.example.data.WorkScheduleCalculator
import com.example.data.WorkSchedulePlan
import com.example.data.WorkScheduleSummary
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlinx.coroutines.flow.flatMapLatest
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

data class SettingsUiState(
    val primaryCurrency: CurrencyOption = CurrencyOption.USD,
    val residenceCountry: ResidenceCountryOption = ResidenceCountryCatalog.defaultForUser(CurrencyOption.USD),
    val asianCurrencies: List<CurrencyOption> = CurrencyOption.asianEntries,
    val globalCurrencies: List<CurrencyOption> = CurrencyOption.globalEntries,
    val isSavingCurrency: Boolean = false,
)

data class FolioDashboardData(
    val selectedMonthKey: String,
    val currency: CurrencyOption,
    val residenceCountry: ResidenceCountryOption = ResidenceCountryCatalog.defaultForUser(currency),
    val allExpenses: List<Expense>,
    val monthExpenses: List<Expense>,
    val todayTotalCents: Long,
    val monthTotalCents: Long,
    val budgets: List<CategoryBudget>,
    val budgetProgressList: List<BudgetProgress>,
    val activeAlerts: List<BudgetAlert>,
    val totalMonthlyBudgetCents: Long,
    val salaryPlans: List<SalaryPlan> = emptyList(),
    val salaryCashflow: SalaryCashflowSummary? = null,
    val workSchedule: WorkScheduleSummary = WorkScheduleCalculator.calculate(emptyList(), selectedMonthKey),
    val syncedCalendarEvents: Map<Int, CalendarHolidayEvent> = emptyMap(),
    val savingsGoals: List<SavingsGoal> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseTrackerViewModel(
    private val repository: ExpenseRepository,
    private val aiService: GeminiExpenseAiService,
    private val currentUserId: String,
    private val settingsStore: UserSettingsStore = InMemoryUserSettingsStore(),
    private val calendarSyncService: GoogleCalendarSyncService = GoogleCalendarSyncService(),
) : ViewModel() {

    private val _selectedMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<ExpenseCategory?>(null)
    val selectedCategoryFilter: StateFlow<ExpenseCategory?> = _selectedCategoryFilter.asStateFlow()

    private val _categorizationState = MutableStateFlow<CategorizationUiState>(CategorizationUiState.Idle)
    val categorizationState: StateFlow<CategorizationUiState> = _categorizationState.asStateFlow()

    private val _mutationError = MutableStateFlow<String?>(null)
    val mutationError: StateFlow<String?> = _mutationError.asStateFlow()

    private val _thresholdEvent = MutableStateFlow<BudgetThresholdEvent?>(null)
    val thresholdEvent: StateFlow<BudgetThresholdEvent?> = _thresholdEvent.asStateFlow()

    private val _pendingCurrency = MutableStateFlow<CurrencyOption?>(null)
    private val _isSavingCurrency = MutableStateFlow(false)
    private val _currencySavedEvent = MutableStateFlow<CurrencyOption?>(null)
    val currencySavedEvent: StateFlow<CurrencyOption?> = _currencySavedEvent.asStateFlow()

    private val _pendingCountryCode = MutableStateFlow<String?>(null)
    private val _isSyncingCalendar = MutableStateFlow(false)
    val isSyncingCalendar: StateFlow<Boolean> = _isSyncingCalendar.asStateFlow()
    private val _calendarSyncMessage = MutableStateFlow<String?>(null)
    val calendarSyncMessage: StateFlow<String?> = _calendarSyncMessage.asStateFlow()

    private val _incomingSmsEvent = MutableStateFlow<ParsedSmsTransaction?>(null)
    val incomingSmsEvent: StateFlow<ParsedSmsTransaction?> = _incomingSmsEvent.asStateFlow()

    private val _smsSyncMessage = MutableStateFlow<String?>(null)
    val smsSyncMessage: StateFlow<String?> = _smsSyncMessage.asStateFlow()

    private var categorizeJob: Job? = null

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

    private val localCountryFlow: StateFlow<String?> =
        settingsStore.observeResidenceCountry(currentUserId)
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
        localCountryFlow,
        cloudPreferencesFlow,
        _pendingCurrency,
        _pendingCountryCode,
        _isSavingCurrency,
    ) { values ->
        val localCurrency = values[0] as CurrencyOption?
        val localCountry = values[1] as String?
        val cloudPrefs = values[2] as UserPreferences?
        val pendingCurrency = values[3] as CurrencyOption?
        val pendingCountry = values[4] as String?
        val isSaving = values[5] as Boolean

        val resolvedCurrency = pendingCurrency ?: localCurrency ?: cloudPrefs?.currencyEnum ?: CurrencyOption.USD
        val resolvedCountryCode = pendingCountry
            ?: localCountry
            ?: cloudPrefs?.residenceCountryCode?.takeIf { it.length == 2 }
        val resolvedCountry = ResidenceCountryCatalog.fromCode(resolvedCountryCode)
            ?: ResidenceCountryCatalog.defaultForUser(resolvedCurrency)

        SettingsUiState(
            primaryCurrency = resolvedCurrency,
            residenceCountry = resolvedCountry,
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
        viewModelScope.launch {
            var lastCloudCountry: String? = null
            cloudPreferencesFlow
                .filterNotNull()
                .map { it.residenceCountryCode.trim().uppercase() }
                .distinctUntilChanged()
                .collect { cloudCountry ->
                    if (cloudCountry.length != 2) return@collect
                    val localCountry = settingsStore.observeResidenceCountry(currentUserId).first()
                    val shouldAdoptCloud = localCountry == null ||
                        (lastCloudCountry != null && lastCloudCountry != cloudCountry)
                    if (_pendingCountryCode.value == null && shouldAdoptCloud) {
                        settingsStore.saveResidenceCountry(currentUserId, cloudCountry)
                    }
                    lastCloudCountry = cloudCountry
                }
        }
        viewModelScope.launch {
            _selectedMonthKey.collect { monthKey ->
                val existing = settingsStore.observeSyncedCalendarEvents(currentUserId, monthKey).first()
                if (existing.isEmpty() && !_isSyncingCalendar.value) {
                    syncGoogleCalendarHolidays(monthKey = monthKey)
                }
            }
        }
    }

    private data class LedgerSyncBundle(
        val expenses: List<Expense>,
        val budgets: List<CategoryBudget>,
        val salaryPlans: List<SalaryPlan>,
        val workSchedules: List<WorkSchedulePlan>,
    )

    private val syncedCalendarEventsFlow: StateFlow<List<CalendarHolidayEvent>> =
        _selectedMonthKey
            .flatMapLatest { monthKey ->
                settingsStore.observeSyncedCalendarEvents(currentUserId, monthKey)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList(),
            )

    val dashboardState: StateFlow<DataUiState<FolioDashboardData>> = combine(
        combine(
            repository.observeExpenses(currentUserId),
            repository.observeBudgets(currentUserId),
            repository.observeSalaryPlans(currentUserId),
            repository.observeWorkSchedules(currentUserId),
            repository.observeSavingsGoals(currentUserId),
        ) { expenses, budgets, salaryPlans, workSchedules, savingsGoals ->
            Triple(LedgerSyncBundle(expenses, budgets, salaryPlans, workSchedules), workSchedules, savingsGoals)
        },
        settingsState,
        _selectedMonthKey,
        syncedCalendarEventsFlow,
    ) { triple, settings, monthKey, syncedEvents ->
        val bundle = triple.first
        val workSchedules = triple.second
        val savingsGoals = triple.third
        val expenses = bundle.expenses
        val budgets = bundle.budgets
        val salaryPlans = bundle.salaryPlans
        val currency = settings.primaryCurrency
        val residenceCountry = settings.residenceCountry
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
        val salaryCashflow = SalaryCashflowCalculator.calculate(
            plans = salaryPlans,
            monthKey = monthKey,
            spentCents = monthTotalCents,
        )
        val workSchedule = WorkScheduleCalculator.calculate(
            plans = workSchedules,
            monthKey = monthKey,
            nowMillis = nowMillis,
            syncedCalendarEvents = syncedEvents.associateBy { it.dayOfMonth },
        )

        FolioDashboardData(
            selectedMonthKey = monthKey,
            currency = currency,
            residenceCountry = residenceCountry,
            allExpenses = expenses,
            monthExpenses = monthExpenses,
            todayTotalCents = todayTotalCents,
            monthTotalCents = monthTotalCents,
            budgets = budgets,
            budgetProgressList = progressList,
            activeAlerts = alerts,
            totalMonthlyBudgetCents = totalBudgetCents,
            salaryPlans = salaryPlans,
            salaryCashflow = salaryCashflow,
            workSchedule = workSchedule,
            syncedCalendarEvents = syncedEvents.associateBy { it.dayOfMonth },
            savingsGoals = savingsGoals,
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

    fun dismissCalendarSyncMessage() {
        _calendarSyncMessage.value = null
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

    fun upsertSalaryPlan(
        salaryCents: Long,
        savingsGoalCents: Long,
        permanent: Boolean,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            val monthKey = _selectedMonthKey.value
            repository.upsertSalaryPlan(
                userId = currentUserId,
                monthKey = monthKey,
                salaryCents = salaryCents,
                savingsGoalCents = savingsGoalCents,
                permanent = permanent,
            ).fold(
                onSuccess = { onSaved() },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to save salary & savings plan."
                }
            )
        }
    }

    fun deleteSalaryPlan(planScope: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteSalaryPlan(currentUserId, planScope).fold(
                onSuccess = { onDeleted() },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to remove salary plan."
                }
            )
        }
    }

    fun saveWorkSchedule(plan: WorkSchedulePlan, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveWorkSchedule(currentUserId, plan).fold(
                onSuccess = { onSaved() },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to save work schedule."
                }
            )
        }
    }

    fun updateWorkDayStatus(dayOfMonth: Int, targetStatus: WorkDayStatus?) {
        val currentData = (dashboardState.value as? DataUiState.Success)?.data ?: return
        val updatedPlan = currentData.workSchedule.plan
            .copy(userId = currentUserId, monthKey = currentData.selectedMonthKey)
            .withDayOverride(dayOfMonth = dayOfMonth, targetStatus = targetStatus)
        saveWorkSchedule(updatedPlan)
    }

    fun updateSalaryDate(dayOfMonth: Int) {
        val currentData = (dashboardState.value as? DataUiState.Success)?.data ?: return
        val updatedPlan = currentData.workSchedule.plan.copy(
            userId = currentUserId,
            monthKey = currentData.selectedMonthKey,
            salaryDayOfMonth = dayOfMonth.coerceIn(1, 31),
        )
        saveWorkSchedule(updatedPlan)
    }

    fun deleteWorkSchedule(monthKey: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteWorkSchedule(currentUserId, monthKey).fold(
                onSuccess = { onDeleted() },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to reset work schedule."
                }
            )
        }
    }

    fun updateResidenceCountry(
        country: ResidenceCountryOption,
        autoSyncCurrentMonth: Boolean = true,
    ) {
        viewModelScope.launch {
            _pendingCountryCode.value = country.code
            settingsStore.saveResidenceCountry(currentUserId, country.code)
            val fallbackCurrency = settingsState.value.primaryCurrency
            val result = repository.saveResidenceCountryPreference(
                userId = currentUserId,
                countryCode = country.code,
                fallbackCurrency = fallbackCurrency,
            )
            _pendingCountryCode.value = null
            result.onFailure { error ->
                _mutationError.value = error.localizedMessage ?: "Saved country locally; cloud sync pending."
            }
            if (autoSyncCurrentMonth) {
                syncGoogleCalendarHolidays(
                    monthKey = _selectedMonthKey.value,
                    countryOverride = country,
                )
            } else {
                _calendarSyncMessage.value = "Country of residence set to ${country.name} (${country.code})."
            }
        }
    }

    fun syncGoogleCalendarHolidays(
        monthKey: String = _selectedMonthKey.value,
        includeObservances: Boolean = false,
        countryOverride: ResidenceCountryOption? = null,
    ) {
        if (_isSyncingCalendar.value) return
        viewModelScope.launch {
            _isSyncingCalendar.value = true
            val country = countryOverride ?: settingsState.value.residenceCountry
            val syncResult = calendarSyncService.fetchHolidaysForMonth(
                country = country,
                monthKey = monthKey,
                includeObservances = includeObservances,
            )
            syncResult.fold(
                onSuccess = { fetched ->
                    val previousSynced = settingsStore
                        .observeSyncedCalendarEvents(currentUserId, monthKey)
                        .first()
                    val previousHolidayDays = previousSynced.filterNot { it.isPoyaDay }.map { it.dayOfMonth.toLong() }.toSet()
                    val previousPoyaDays = previousSynced.filter { it.isPoyaDay }.map { it.dayOfMonth.toLong() }.toSet()

                    settingsStore.saveSyncedCalendarEvents(currentUserId, monthKey, fetched.events)

                    val currentData = (dashboardState.value as? DataUiState.Success)?.data
                    val basePlan = currentData?.workSchedule?.plan
                        ?: WorkSchedulePlan.defaultForMonth(monthKey, currentUserId)

                    val leaveSet = basePlan.leaveDateSet.map { it.toLong() }.toSet()
                    val newPoyaDays = fetched.events.filter { it.isPoyaDay }.map { it.dayOfMonth.toLong() }.toSet()
                    val newHolidayDays = fetched.events.filterNot { it.isPoyaDay }.map { it.dayOfMonth.toLong() }.toSet()

                    // Preserve manual holidays/poya not belonging to the prior sync, replace prior country's auto-synced ones
                    val manualHolidays = basePlan.holidayDates.filterNot { it in previousHolidayDays || it in previousPoyaDays }
                    val manualPoya = basePlan.poyaDates.filterNot { it in previousPoyaDays || it in previousHolidayDays }

                    val mergedPoya = (manualPoya + newPoyaDays)
                        .filterNot { it in leaveSet }
                        .distinct()
                        .sorted()
                    val mergedHolidays = (manualHolidays + newHolidayDays)
                        .filterNot { it in mergedPoya || it in leaveSet }
                        .distinct()
                        .sorted()
                    val cleanedExtraWork = basePlan.extraWorkDates.filterNot { it in mergedPoya || it in mergedHolidays }

                    val updatedPlan = basePlan.copy(
                        userId = currentUserId,
                        monthKey = monthKey,
                        extraWorkDates = cleanedExtraWork,
                        holidayDates = mergedHolidays,
                        poyaDates = mergedPoya,
                    )

                    repository.saveWorkSchedule(currentUserId, updatedPlan).fold(
                        onSuccess = {
                            val monthLabel = DateUtils.formatMonthLabel(monthKey)
                            val poyaCount = fetched.events.count { it.isPoyaDay }
                            val holidayCount = fetched.events.count { !it.isPoyaDay }
                            _calendarSyncMessage.value = if (fetched.events.isEmpty()) {
                                "Google Calendar checked for ${country.name} ($monthLabel): no public holidays or Poya days found."
                            } else {
                                "Synced ${country.name} Google Calendar ($monthLabel): $holidayCount holiday(s) & $poyaCount Poya day(s)."
                            }
                        },
                        onFailure = { err ->
                            _mutationError.value = err.localizedMessage ?: "Fetched calendar events, but failed to save schedule."
                        }
                    )
                },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage
                        ?: "Could not sync Google Calendar for ${country.name}."
                }
            )
            _isSyncingCalendar.value = false
        }
    }

    fun upsertSavingsGoal(
        goalId: String?,
        title: String,
        targetAmountCents: Long,
        savedAmountCents: Long,
        categoryIconName: String,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.upsertSavingsGoal(
                userId = currentUserId,
                goalId = goalId,
                title = title,
                targetAmountCents = targetAmountCents,
                savedAmountCents = savedAmountCents,
                categoryIconName = categoryIconName,
            ).fold(
                onSuccess = { onSaved() },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to save savings goal."
                }
            )
        }
    }

    fun updateSavingsGoalProgress(goalId: String, savedAmountCents: Long) {
        viewModelScope.launch {
            repository.updateSavingsGoalProgress(currentUserId, goalId, savedAmountCents).onFailure { error ->
                _mutationError.value = error.localizedMessage ?: "Failed to update savings progress."
            }
        }
    }

    fun deleteSavingsGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(currentUserId, goalId).onFailure { error ->
                _mutationError.value = error.localizedMessage ?: "Failed to delete savings goal."
            }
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

    private companion object {
        const val TAG = "ExpenseTrackerVM"
    }
}
