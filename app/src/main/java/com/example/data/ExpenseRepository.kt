package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ExpenseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    fun observeExpenses(userId: String): Flow<List<Expense>> =
        db.collection("users").document(userId).collection("expenses")
            .orderBy("expenseDateMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeBudgets(userId: String): Flow<List<CategoryBudget>> =
        db.collection("users").document(userId).collection("budgets")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CategoryBudget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observePreferences(userId: String): Flow<UserPreferences?> =
        db.collection("users").document(userId).collection("settings").document("preferences")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserPreferences::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }

    fun observeSalaryPlans(userId: String): Flow<List<SalaryPlan>> =
        db.collection("users").document(userId).collection("salaryPlans")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SalaryPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeWorkSchedules(userId: String): Flow<List<WorkSchedulePlan>> =
        db.collection("users").document(userId).collection("workSchedules")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WorkSchedulePlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun addExpense(
        userId: String,
        amountCents: Long,
        merchant: String,
        description: String,
        category: ExpenseCategory,
        autoCategorized: Boolean,
        autoCategoryReason: String?,
        expenseDateMillis: Long,
        paymentMethod: PaymentMethod = PaymentMethod.UNSPECIFIED,
        cardLast4: String? = null,
    ): Result<Unit> {
        var docPath = "users/$userId/expenses"
        return try {
            val uid = requireUserId(userId)
            val cleanMerchant = merchant.trim().take(80)
            val cleanDescription = description.trim().take(200)
            val cleanReason = autoCategoryReason?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
            val cleanCardLast4 = cardLast4?.trim()?.take(10)?.takeIf { it.isNotEmpty() }
            require(amountCents in 1L..10_000_000_000_000L) { "Amount must be greater than 0" }
            require(cleanMerchant.isNotEmpty()) { "Merchant or title cannot be empty" }
            require(expenseDateMillis > 0L) { "Expense date must be valid" }

            val monthKey = DateUtils.monthKeyFromMillis(expenseDateMillis)
            val docRef = db.collection("users").document(uid).collection("expenses").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "amountCents" to amountCents,
                "merchant" to cleanMerchant,
                "description" to cleanDescription,
                "category" to category.name,
                "autoCategorized" to autoCategorized,
                "autoCategoryReason" to cleanReason,
                "paymentMethod" to if (paymentMethod != PaymentMethod.UNSPECIFIED) paymentMethod.name else null,
                "cardLast4" to cleanCardLast4,
                "expenseDateMillis" to expenseDateMillis,
                "monthKey" to monthKey,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }.mapValues { it.value!! }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateExpense(
        userId: String,
        expenseId: String,
        amountCents: Long,
        merchant: String,
        description: String,
        category: ExpenseCategory,
        autoCategorized: Boolean,
        autoCategoryReason: String?,
        expenseDateMillis: Long,
        paymentMethod: PaymentMethod = PaymentMethod.UNSPECIFIED,
        cardLast4: String? = null,
    ): Result<Unit> {
        var docPath = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank()) { "Expense ID cannot be blank" }
            val cleanMerchant = merchant.trim().take(80)
            val cleanDescription = description.trim().take(200)
            val cleanReason = autoCategoryReason?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
            val cleanCardLast4 = cardLast4?.trim()?.take(10)?.takeIf { it.isNotEmpty() }
            require(amountCents in 1L..10_000_000_000_000L) { "Amount must be greater than 0" }
            require(cleanMerchant.isNotEmpty()) { "Merchant or title cannot be empty" }
            require(expenseDateMillis > 0L) { "Expense date must be valid" }

            val monthKey = DateUtils.monthKeyFromMillis(expenseDateMillis)
            val docRef = db.collection("users").document(uid).collection("expenses").document(expenseId)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any>(
                "amountCents" to amountCents,
                "merchant" to cleanMerchant,
                "description" to cleanDescription,
                "category" to category.name,
                "autoCategorized" to autoCategorized,
                "expenseDateMillis" to expenseDateMillis,
                "monthKey" to monthKey,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanReason != null) {
                updates["autoCategoryReason"] = cleanReason
            } else {
                updates["autoCategoryReason"] = FieldValue.delete()
            }
            if (paymentMethod != PaymentMethod.UNSPECIFIED) {
                updates["paymentMethod"] = paymentMethod.name
            }
            if (cleanCardLast4 != null) {
                updates["cardLast4"] = cleanCardLast4
            }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit> {
        val docPath = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank()) { "Expense ID cannot be blank" }
            db.collection("users").document(uid).collection("expenses").document(expenseId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertBudget(
        userId: String,
        category: ExpenseCategory,
        monthlyLimitCents: Long,
        warningThresholdPercent: Int,
    ): Result<Unit> {
        val docPath = "users/$userId/budgets/${category.name}"
        return try {
            val uid = requireUserId(userId)
            require(monthlyLimitCents in 1L..10_000_000_000_000L) { "Budget limit must be positive" }
            require(warningThresholdPercent in 50..99) { "Warning threshold must be between 50% and 99%" }

            val docRef = db.collection("users").document(uid)
                .collection("budgets").document(category.name)
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "monthlyLimitCents" to monthlyLimitCents,
                        "warningThresholdPercent" to warningThresholdPercent,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.name,
                        "monthlyLimitCents" to monthlyLimitCents,
                        "warningThresholdPercent" to warningThresholdPercent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBudget(userId: String, category: ExpenseCategory): Result<Unit> {
        val docPath = "users/$userId/budgets/${category.name}"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid)
                .collection("budgets").document(category.name)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCurrencyPreference(userId: String, currency: CurrencyOption): Result<Unit> {
        val docPath = "users/$userId/settings/preferences"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("settings").document("preferences")
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "currencyCode" to currency.code,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "currencyCode" to currency.code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveResidenceCountryPreference(
        userId: String,
        countryCode: String,
        fallbackCurrency: CurrencyOption = CurrencyOption.USD,
    ): Result<Unit> {
        val cleanCode = countryCode.trim().uppercase()
        val docPath = "users/$userId/settings/preferences"
        return try {
            val uid = requireUserId(userId)
            require(cleanCode.matches(Regex("^[A-Z]{2}$"))) { "Invalid country code" }
            val docRef = db.collection("users").document(uid)
                .collection("settings").document("preferences")
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "residenceCountryCode" to cleanCode,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "currencyCode" to fallbackCurrency.code,
                        "residenceCountryCode" to cleanCode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertSalaryPlan(
        userId: String,
        monthKey: String,
        salaryCents: Long,
        savingsGoalCents: Long,
        permanent: Boolean,
    ): Result<Unit> {
        val planScope = if (permanent) SalaryPlan.PERMANENT_SCOPE else monthKey
        val docPath = "users/$userId/salaryPlans/$planScope"
        return try {
            val uid = requireUserId(userId)
            require(salaryCents in 1L..10_000_000_000_000L) { "Salary must be greater than 0" }
            require(savingsGoalCents in 0L..salaryCents) { "Savings goal must be between 0 and your salary" }
            require(monthKey.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) { "Invalid month format" }

            val colRef = db.collection("users").document(uid).collection("salaryPlans")
            val docRef = colRef.document(planScope)
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "salaryCents" to salaryCents,
                        "savingsGoalCents" to savingsGoalCents,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "planScope" to planScope,
                        "salaryCents" to salaryCents,
                        "savingsGoalCents" to savingsGoalCents,
                        "permanent" to permanent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // If user explicitly saved as Permanent, clear any month-specific override on this month so permanent applies immediately
            if (permanent) {
                val monthRef = colRef.document(monthKey)
                if (monthRef.get().await().exists()) {
                    monthRef.delete().await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSalaryPlan(userId: String, planScope: String): Result<Unit> {
        val docPath = "users/$userId/salaryPlans/$planScope"
        return try {
            val uid = requireUserId(userId)
            require(
                planScope == SalaryPlan.PERMANENT_SCOPE ||
                    planScope.matches(Regex("^[0-9]{4}-[0-9]{2}$"))
            ) { "Invalid salary plan scope" }
            db.collection("users").document(uid)
                .collection("salaryPlans").document(planScope)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavingsGoals(userId: String): Flow<List<SavingsGoal>> =
        db.collection("users").document(userId).collection("savingsGoals")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SavingsGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun upsertSavingsGoal(
        userId: String,
        goalId: String?,
        title: String,
        targetAmountCents: Long,
        savedAmountCents: Long,
        categoryIconName: String,
    ): Result<Unit> {
        val isNew = goalId.isNullOrBlank()
        val docRef = if (goalId.isNullOrBlank()) {
            db.collection("users").document(userId).collection("savingsGoals").document()
        } else {
            db.collection("users").document(userId).collection("savingsGoals").document(goalId)
        }
        val docPath = docRef.path
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Goal title cannot be empty" }
            require(targetAmountCents in 1L..10_000_000_000_000L) { "Target amount must be greater than 0" }
            require(savedAmountCents in 0L..10_000_000_000_000L) { "Saved amount cannot be negative" }

            val isCompleted = savedAmountCents >= targetAmountCents
            val cleanIconName = categoryIconName.trim().take(50).ifBlank { "savings" }
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "targetAmountCents" to targetAmountCents,
                "savedAmountCents" to savedAmountCents,
                "categoryIconName" to cleanIconName,
                "isCompleted" to isCompleted,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }.mapValues { it.value!! }).await()
            } else {
                payload.remove("userId")
                docRef.update(payload.filterValues { it != null }.mapValues { it.value!! }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSavingsGoalProgress(
        userId: String,
        goalId: String,
        savedAmountCents: Long,
    ): Result<Unit> {
        val docPath = "users/$userId/savingsGoals/$goalId"
        return try {
            val uid = requireUserId(userId)
            require(goalId.isNotBlank()) { "Goal ID cannot be blank" }
            require(savedAmountCents in 0L..10_000_000_000_000L) { "Saved amount cannot be negative" }

            val docRef = db.collection("users").document(uid).collection("savingsGoals").document(goalId)
            val snap = docRef.get().await()
            val targetCents = snap.getLong("targetAmountCents") ?: 1L
            val isCompleted = savedAmountCents >= targetCents

            docRef.update(
                mapOf(
                    "savedAmountCents" to savedAmountCents,
                    "isCompleted" to isCompleted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsGoal(userId: String, goalId: String): Result<Unit> {
        val docPath = "users/$userId/savingsGoals/$goalId"
        return try {
            val uid = requireUserId(userId)
            require(goalId.isNotBlank()) { "Goal ID cannot be blank" }
            db.collection("users").document(uid).collection("savingsGoals").document(goalId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWorkSchedule(userId: String, plan: WorkSchedulePlan): Result<Unit> {
        val cleanMonthKey = plan.monthKey.trim()
        val docPath = "users/$userId/workSchedules/$cleanMonthKey"
        return try {
            val uid = requireUserId(userId)
            require(cleanMonthKey.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) { "Invalid month format" }
            require(plan.salaryDayOfMonth in 1..31) { "Salary date must be between day 1 and 31" }
            require(plan.dailyTransportCostCents in 0L..10_000_000_000_000L) { "Transport cost out of bounds" }
            require(plan.dailyFixedCostCents in 0L..10_000_000_000_000L) { "Fixed cost out of bounds" }

            val workWeek = plan.workDaysOfWeek.filter { it in 1L..7L }.distinct().sorted()
            val extraWork = plan.extraWorkDates.filter { it in 1L..31L }.distinct().sorted()
            val offWork = plan.offWorkDates.filter { it in 1L..31L }.distinct().sorted()
            val holidays = plan.holidayDates.filter { it in 1L..31L }.distinct().sorted()
            val poya = plan.poyaDates.filter { it in 1L..31L }.distinct().sorted()
            val leaves = plan.leaveDates.filter { it in 1L..31L }.distinct().sorted()

            val docRef = db.collection("users").document(uid)
                .collection("workSchedules").document(cleanMonthKey)
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "workDaysOfWeek" to workWeek,
                        "extraWorkDates" to extraWork,
                        "offWorkDates" to offWork,
                        "holidayDates" to holidays,
                        "poyaDates" to poya,
                        "leaveDates" to leaves,
                        "salaryDayOfMonth" to plan.salaryDayOfMonth,
                        "dailyTransportCostCents" to plan.dailyTransportCostCents,
                        "dailyFixedCostCents" to plan.dailyFixedCostCents,
                        "fixedCostOnWorkDaysOnly" to plan.fixedCostOnWorkDaysOnly,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "monthKey" to cleanMonthKey,
                        "workDaysOfWeek" to workWeek,
                        "extraWorkDates" to extraWork,
                        "offWorkDates" to offWork,
                        "holidayDates" to holidays,
                        "poyaDates" to poya,
                        "leaveDates" to leaves,
                        "salaryDayOfMonth" to plan.salaryDayOfMonth,
                        "dailyTransportCostCents" to plan.dailyTransportCostCents,
                        "dailyFixedCostCents" to plan.dailyFixedCostCents,
                        "fixedCostOnWorkDaysOnly" to plan.fixedCostOnWorkDaysOnly,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkSchedule(userId: String, monthKey: String): Result<Unit> {
        val docPath = "users/$userId/workSchedules/$monthKey"
        return try {
            val uid = requireUserId(userId)
            require(monthKey.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) { "Invalid month format" }
            db.collection("users").document(uid)
                .collection("workSchedules").document(monthKey)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
