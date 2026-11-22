package com.example.ai

import android.util.Log
import com.example.data.BudgetProgress
import com.example.data.CurrencyOption
import com.example.data.DateUtils
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.MoneyFormatter
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiExpenseAi"

data class CategorizationSuggestion(
    val category: ExpenseCategory,
    val normalizedMerchant: String,
    val reason: String,
)

class GeminiExpenseAiService {

    private val categorizationSchema = Schema.obj(
        properties = mapOf(
            "category" to Schema.enumeration(
                values = ExpenseCategory.entries.map { it.name },
                description = "Best matching spending category for the expense"
            ),
            "normalizedMerchant" to Schema.string(
                description = "Clean short merchant or expense title (1 to 40 characters)"
            ),
            "reason" to Schema.string(
                description = "Short explanation (under 80 characters) why this category fits"
            ),
        )
    )

    // Ultra-fast model for automatic expense categorization with structured JSON schema
    private val categorizerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = categorizationSchema
            }
        )
    }

    // Deep reasoning model with ThinkingLevel.HIGH and no maxOutputTokens cap for complex financial insights
    private val advisorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            }
        )
    }

    suspend fun categorizeExpense(
        merchantInput: String,
        descriptionInput: String,
        amountHint: String?,
    ): Result<CategorizationSuggestion> {
        return try {
            val combined = buildString {
                if (merchantInput.isNotBlank()) append("Merchant/Title: ${merchantInput.trim()}. ")
                if (descriptionInput.isNotBlank()) append("Description: ${descriptionInput.trim()}. ")
                if (!amountHint.isNullOrBlank()) append("Amount: ${amountHint.trim()}.")
            }
            require(combined.isNotBlank()) { "Enter a merchant or description to categorize." }

            val prompt = """
                Classify this daily personal expense into exactly one category from the allowed enum:
                GROCERIES (supermarkets, produce, pantry staples),
                DINING (restaurants, cafes, coffee, bars, delivery food),
                TRANSPORT (ride-share, transit, fuel, parking, flights, tolls),
                UTILITIES (electric, water, gas, internet, phone bill),
                ENTERTAINMENT (movies, concerts, games, events, hobbies),
                SHOPPING (clothing, electronics, retail stores, home goods),
                HEALTH (pharmacy, doctor, dentist, gym, wellness),
                HOUSING (rent, mortgage, home maintenance, cleaning),
                SUBSCRIPTIONS (streaming apps, software, memberships),
                OTHER (anything else).
                Also return a clean short normalizedMerchant title (if only description was provided, extract the cleanest short label) and a concise reason under 80 chars.
                Expense input: $combined
            """.trimIndent()

            val response = withTimeout(30_000L) {
                categorizerModel.generateContent(prompt)
            }
            val rawJson = response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Categorizer returned an empty response.")

            val json = JSONObject(rawJson)
            val category = ExpenseCategory.fromRaw(json.optString("category", "OTHER"))
            val normalizedMerchant = json.optString("normalizedMerchant", merchantInput)
                .trim()
                .ifBlank { merchantInput.trim() }
                .take(80)
            val reason = json.optString("reason", "Matched by spending description")
                .trim()
                .take(120)

            Result.success(
                CategorizationSuggestion(
                    category = category,
                    normalizedMerchant = normalizedMerchant,
                    reason = reason,
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Auto-categorization timed out", e)
            Result.failure(IllegalStateException("Auto-categorization timed out. You can still pick a category below."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Auto-categorization failed", e)
            Result.failure(e)
        }
    }

    fun streamFinancialInsight(
        userQuestion: String,
        monthKey: String,
        currency: CurrencyOption,
        monthExpenses: List<Expense>,
        budgetProgress: List<BudgetProgress>,
    ): Flow<String> = flow {
        val monthLabel = DateUtils.formatMonthLabel(monthKey)
        val totalSpentCents = monthExpenses.sumOf { it.amountCents }
        val categoryTotals = monthExpenses
            .groupBy { it.categoryEnum }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }
            .entries
            .sortedByDescending { it.value }

        val categoryBreakdown = if (categoryTotals.isEmpty()) {
            "No expenses recorded yet for $monthLabel."
        } else {
            categoryTotals.joinToString("\n") { (cat, cents) ->
                "- ${cat.displayName}: ${MoneyFormatter.formatCents(cents, currency)} (${monthExpenses.count { it.categoryEnum == cat }} entries)"
            }
        }

        val budgetSummary = if (budgetProgress.isEmpty()) {
            "No monthly category budgets configured yet."
        } else {
            budgetProgress.joinToString("\n") { bp ->
                "- ${bp.category.displayName}: spent ${MoneyFormatter.formatCents(bp.spentCents, currency)} of ${MoneyFormatter.formatCents(bp.budget.monthlyLimitCents, currency)} (${bp.percentUsed}%, status=${bp.severity.name})"
            }
        }

        val recentEntries = monthExpenses.take(18).joinToString("\n") { exp ->
            "- ${DateUtils.formatShortDate(exp.expenseDateMillis)} | ${exp.merchant} (${exp.categoryEnum.displayName}): ${MoneyFormatter.formatCents(exp.amountCents, currency)}${if (exp.description.isNotBlank()) " — ${exp.description}" else ""}"
        }

        val prompt = """
            You are Folio's personal finance analyst. Give clear, practical, number-backed advice tailored strictly to this user's data. Keep formatting clean using short bullet points and crisp section headings without verbose filler.

            Month: $monthLabel
            Currency: ${currency.code}
            Month-to-date total spent: ${MoneyFormatter.formatCents(totalSpentCents, currency)}

            Spending by Category:
            $categoryBreakdown

            Monthly Category Budgets:
            $budgetSummary

            Recent Transactions:
            $recentEntries

            User Question:
            $userQuestion
        """.trimIndent()

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            advisorModel.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    accumulated.append(text)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Gemini returned an empty analysis.")
        }
    }
}
