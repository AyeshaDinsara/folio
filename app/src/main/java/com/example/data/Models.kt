package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatDining
import com.example.ui.theme.CatEntertainment
import com.example.ui.theme.CatGroceries
import com.example.ui.theme.CatHealth
import com.example.ui.theme.CatHousing
import com.example.ui.theme.CatOther
import com.example.ui.theme.CatShopping
import com.example.ui.theme.CatSubscriptions
import com.example.ui.theme.CatTransport
import com.example.ui.theme.CatUtilities
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class ExpenseCategory(
    val displayName: String,
    val icon: ImageVector,
    val accentColor: Color,
    val sampleHint: String,
) {
    GROCERIES("Groceries", Icons.Rounded.ShoppingCart, CatGroceries, "Trader Joe's, Whole Foods, fresh produce"),
    DINING("Dining", Icons.Rounded.Restaurant, CatDining, "Restaurants, coffee shops, takeout"),
    TRANSPORT("Transport", Icons.Rounded.DirectionsCar, CatTransport, "Uber, transit pass, gas, parking"),
    UTILITIES("Utilities", Icons.Rounded.ElectricBolt, CatUtilities, "Electricity, water, internet, mobile"),
    ENTERTAINMENT("Entertainment", Icons.Rounded.Movie, CatEntertainment, "Movies, concerts, games, events"),
    SHOPPING("Shopping", Icons.Rounded.ShoppingBag, CatShopping, "Apparel, electronics, home goods"),
    HEALTH("Health", Icons.Rounded.Favorite, CatHealth, "Pharmacy, clinic, gym, wellness"),
    HOUSING("Housing", Icons.Rounded.Home, CatHousing, "Rent, repairs, household supplies"),
    SUBSCRIPTIONS("Subscriptions", Icons.Rounded.Repeat, CatSubscriptions, "Streaming, cloud storage, memberships"),
    OTHER("Other", Icons.Rounded.Category, CatOther, "Miscellaneous expenses");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory {
            if (raw.isNullOrBlank()) return OTHER
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: OTHER
        }
    }
}

enum class CurrencyRegion {
    GLOBAL,
    ASIA,
}

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    val currencyName: String,
    val region: CurrencyRegion,
    val fractionDigits: Int = 2,
    val quickBudgetPresets: List<Long> = listOf(100L, 250L, 500L, 1000L),
    val displayLabel: String = "$code ($symbol)",
) {
    USD("USD", "$", "US Dollar", CurrencyRegion.GLOBAL),
    EUR("EUR", "€", "Euro", CurrencyRegion.GLOBAL),
    GBP("GBP", "£", "British Pound", CurrencyRegion.GLOBAL),

    // Asian Currencies
    INR("INR", "₹", "Indian Rupee", CurrencyRegion.ASIA, 2, listOf(2000L, 5000L, 10000L, 25000L)),
    JPY("JPY", "¥", "Japanese Yen", CurrencyRegion.ASIA, 0, listOf(10000L, 25000L, 50000L, 100000L)),
    CNY("CNY", "¥", "Chinese Yuan", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L)),
    KRW("KRW", "₩", "South Korean Won", CurrencyRegion.ASIA, 0, listOf(100000L, 250000L, 500000L, 1000000L)),
    SGD("SGD", "S$", "Singapore Dollar", CurrencyRegion.ASIA, 2, listOf(100L, 250L, 500L, 1000L)),
    HKD("HKD", "HK$", "Hong Kong Dollar", CurrencyRegion.ASIA, 2, listOf(1000L, 2500L, 5000L, 10000L)),
    TWD("TWD", "NT$", "New Taiwan Dollar", CurrencyRegion.ASIA, 2, listOf(3000L, 6000L, 15000L, 30000L)),
    AED("AED", "د.إ", "UAE Dirham", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L)),
    SAR("SAR", "﷼", "Saudi Riyal", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L)),
    QAR("QAR", "QR", "Qatari Riyal", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L)),
    THB("THB", "฿", "Thai Baht", CurrencyRegion.ASIA, 2, listOf(3000L, 7500L, 15000L, 30000L)),
    MYR("MYR", "RM", "Malaysian Ringgit", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L)),
    IDR("IDR", "Rp", "Indonesian Rupiah", CurrencyRegion.ASIA, 2, listOf(500000L, 1000000L, 2500000L, 5000000L)),
    PHP("PHP", "₱", "Philippine Peso", CurrencyRegion.ASIA, 2, listOf(2500L, 5000L, 15000L, 30000L)),
    VND("VND", "₫", "Vietnamese Dong", CurrencyRegion.ASIA, 0, listOf(1000000L, 2500000L, 5000000L, 10000000L)),
    PKR("PKR", "₨", "Pakistani Rupee", CurrencyRegion.ASIA, 2, listOf(5000L, 15000L, 30000L, 75000L)),
    BDT("BDT", "৳", "Bangladeshi Taka", CurrencyRegion.ASIA, 2, listOf(3000L, 7500L, 15000L, 30000L)),
    LKR("LKR", "Rs", "Sri Lankan Rupee", CurrencyRegion.ASIA, 2, listOf(5000L, 15000L, 30000L, 75000L)),
    NPR("NPR", "रू", "Nepalese Rupee", CurrencyRegion.ASIA, 2, listOf(3000L, 7500L, 15000L, 30000L));

    val samplePlaceholder: String
        get() = if (fractionDigits == 0) "0" else "0.00"

    companion object {
        val asianEntries: List<CurrencyOption>
            get() = entries.filter { it.region == CurrencyRegion.ASIA }

        val globalEntries: List<CurrencyOption>
            get() = entries.filter { it.region == CurrencyRegion.GLOBAL }

        fun fromCode(raw: String?): CurrencyOption {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: USD
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amountCents: Long = 0L,
    val merchant: String = "",
    val description: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val autoCategorized: Boolean = false,
    val autoCategoryReason: String? = null,
    val expenseDateMillis: Long = 0L,
    val monthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ExpenseCategory
        get() = ExpenseCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class CategoryBudget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val monthlyLimitCents: Long = 0L,
    val warningThresholdPercent: Int = 80,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ExpenseCategory
        get() = ExpenseCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    val userId: String = "",
    val currencyCode: String = CurrencyOption.USD.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val currencyEnum: CurrencyOption
        get() = CurrencyOption.fromCode(currencyCode)
}

enum class AlertSeverity {
    HEALTHY,
    APPROACHING,
    EXCEEDED,
}

data class BudgetProgress(
    val budget: CategoryBudget,
    val category: ExpenseCategory,
    val spentCents: Long,
    val remainingCents: Long,
    val percentUsed: Int,
    val severity: AlertSeverity,
)

data class BudgetAlert(
    val category: ExpenseCategory,
    val severity: AlertSeverity,
    val spentCents: Long,
    val limitCents: Long,
    val percentUsed: Int,
    val warningThresholdPercent: Int,
)

data class BudgetThresholdEvent(
    val category: ExpenseCategory,
    val severity: AlertSeverity,
    val spentCents: Long,
    val limitCents: Long,
    val percentUsed: Int,
)

object MoneyFormatter {
    private val usSymbols = DecimalFormatSymbols(Locale.US)
    private val integerFormatter = ThreadLocal.withInitial { DecimalFormat("#,##0", usSymbols) }
    private val decimalFormatter = ThreadLocal.withInitial { DecimalFormat("#,##0.00", usSymbols) }

    private fun needsSpaceAfterSymbol(currency: CurrencyOption): Boolean {
        val lastChar = currency.symbol.lastOrNull() ?: return false
        return lastChar.isLetter() ||
            currency == CurrencyOption.AED ||
            currency == CurrencyOption.SAR ||
            currency == CurrencyOption.NPR
    }

    private fun attachSymbol(formattedNumber: String, currency: CurrencyOption): String {
        val separator = if (needsSpaceAfterSymbol(currency)) " " else ""
        return "${currency.symbol}$separator$formattedNumber"
    }

    fun formatCents(amountCents: Long, currency: CurrencyOption): String {
        val isNegative = amountCents < 0L
        val absCents = if (isNegative) -amountCents else amountCents
        val formattedNumber = if (currency.fractionDigits == 0) {
            val wholeUnits = (absCents / 100.0).roundToLong()
            integerFormatter.get()!!.format(wholeUnits)
        } else {
            decimalFormatter.get()!!.format(absCents / 100.0)
        }
        val withSymbol = attachSymbol(formattedNumber, currency)
        return if (isNegative) "-$withSymbol" else withSymbol
    }

    fun formatMajor(amountMajor: Long, currency: CurrencyOption): String {
        val formattedNumber = integerFormatter.get()!!.format(amountMajor)
        return attachSymbol(formattedNumber, currency)
    }

    fun formatSignedCents(amountCents: Long, currency: CurrencyOption): String =
        formatCents(amountCents, currency)

    fun parseAmountToCents(raw: String, currency: CurrencyOption = CurrencyOption.USD): Long? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed <= 0.0 || parsed > 100_000_000_000.0) return null
        val cents = if (currency.fractionDigits == 0) {
            val wholeUnits = parsed.roundToLong()
            if (wholeUnits <= 0L) return null
            wholeUnits * 100L
        } else {
            (parsed * 100.0).roundToLong()
        }
        return if (cents in 1L..10_000_000_000_000L) cents else null
    }

    fun centsToInputString(amountCents: Long, currency: CurrencyOption = CurrencyOption.USD): String {
        if (amountCents <= 0L) return ""
        return if (currency.fractionDigits == 0) {
            (amountCents / 100.0).roundToLong().toString()
        } else if (amountCents % 100L == 0L) {
            (amountCents / 100L).toString()
        } else {
            String.format(Locale.US, "%.2f", amountCents / 100.0)
        }
    }
}

object DateUtils {
    private val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    private val monthDisplayFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val shortDateFormat = SimpleDateFormat("EEE, MMM d", Locale.US)

    fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String {
        return synchronized(monthKeyFormat) { monthKeyFormat.format(Date(nowMillis)) }
    }

    fun monthKeyFromMillis(millis: Long): String {
        return synchronized(monthKeyFormat) { monthKeyFormat.format(Date(millis)) }
    }

    fun formatMonthLabel(monthKey: String): String {
        return try {
            val parsed = synchronized(monthKeyFormat) { monthKeyFormat.parse(monthKey) }
            if (parsed != null) {
                synchronized(monthDisplayFormat) { monthDisplayFormat.format(parsed) }
            } else {
                monthKey
            }
        } catch (_: Exception) {
            monthKey
        }
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val cal = Calendar.getInstance()
        val parsed = try {
            synchronized(monthKeyFormat) { monthKeyFormat.parse(monthKey) }
        } catch (_: Exception) {
            null
        }
        if (parsed != null) {
            cal.time = parsed
        }
        cal.add(Calendar.MONTH, deltaMonths)
        return synchronized(monthKeyFormat) { monthKeyFormat.format(cal.time) }
    }

    fun dayStartMillis(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun isSameDay(millisA: Long, millisB: Long): Boolean {
        return dayStartMillis(millisA) == dayStartMillis(millisB)
    }

    fun formatDayGroupLabel(dayMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (isSameDay(dayMillis, nowMillis)) return "Today"
        val yesterday = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis
        if (isSameDay(dayMillis, yesterday)) return "Yesterday"
        return synchronized(shortDateFormat) { shortDateFormat.format(Date(dayMillis)) }
    }

    fun formatShortDate(millis: Long): String {
        return synchronized(shortDateFormat) { shortDateFormat.format(Date(millis)) }
    }
}
