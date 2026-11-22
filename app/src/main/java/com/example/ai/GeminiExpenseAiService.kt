package com.example.ai

import android.util.Log
import com.example.data.ExpenseCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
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
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = CATEGORIZER_MODEL_ID,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = categorizationSchema
            }
        )
    }

    suspend fun categorizeExpense(
        merchantInput: String,
        descriptionInput: String,
        amountHint: String?,
    ): Result<CategorizationSuggestion> = withContext(Dispatchers.IO) {
        try {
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
            Result.failure(IllegalStateException("Auto-categorization timed out. You can still pick a category below.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Auto-categorization failed", e)
            Result.failure(IllegalStateException(formatAiError(e, "Could not auto-categorize right now."), e))
        }
    }

    companion object {
        const val CATEGORIZER_MODEL_ID = "gemini-3.5-flash-lite"

        fun formatAiError(error: Throwable, fallbackMessage: String): String {
            if (error is TimeoutCancellationException) {
                return "Request timed out. Please check your connection and try again."
            }
            val raw = generateSequence(error) { it.cause }
                .mapNotNull { it.localizedMessage ?: it.message }
                .firstOrNull { it.isNotBlank() }
                ?.trim()
                .orEmpty()

            if (raw.isEmpty()) return fallbackMessage
            val lower = raw.lowercase()
            return when {
                lower.contains("403") || lower.contains("app check") || lower.contains("attestation") ->
                    "Firebase App Check attestation failed (HTTP 403): $raw"
                lower.contains("429") || lower.contains("quota") || lower.contains("resource_exhausted") ->
                    "Gemini quota temporarily exceeded. Please wait a moment and try again."
                lower.contains("unable to resolve host") || lower.contains("failed to connect") || lower.contains("network") ->
                    "Network error while contacting Gemini. Check your internet connection and retry."
                else -> raw
            }
        }
    }
}
