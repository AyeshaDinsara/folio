package com.example

import com.example.ai.GeminiExpenseAiService
import com.example.auth.AuthValidator
import com.example.auth.EmailAlreadyInUseException
import com.example.auth.mapFirebaseAuthError
import com.example.data.CurrencyOption
import com.example.data.CurrencyRegion
import com.example.data.InMemoryUserSettingsStore
import com.example.data.MoneyFormatter
import com.example.data.SalaryCashflowCalculator
import com.example.data.SalaryPlan
import com.example.ui.theme.AppThemeSettings
import com.example.ui.theme.BlogColorPalettes
import com.example.ui.theme.ThemeColorUtils
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.argbLong
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun asianCurrenciesList_containsExpectedCurrencies() {
        val asianCodes = CurrencyOption.asianEntries.map { it.code }.toSet()
        val expected = setOf(
            "INR", "JPY", "CNY", "KRW", "SGD", "HKD", "TWD",
            "AED", "SAR", "QAR", "THB", "MYR", "IDR", "PHP",
            "VND", "PKR", "BDT", "LKR", "NPR"
        )
        assertEquals(expected, asianCodes)
        assertTrue(CurrencyOption.asianEntries.all { it.region == CurrencyRegion.ASIA })
        assertTrue(CurrencyOption.globalEntries.all { it.region == CurrencyRegion.GLOBAL })
    }

    @Test
    fun globalCurrenciesCatalog_coversEveryRegionWithUniqueCodesAndCountrySearch() {
        val all = CurrencyOption.entries
        assertTrue("Expected full world currency catalog, got ${all.size}", all.size >= 150)
        assertEquals("Currency codes must be unique", all.size, all.map { it.code }.toSet().size)
        assertTrue(all.all { it.countries.isNotBlank() && it.subRegion.isNotBlank() })

        // Verify country-based lookup matches every continent
        assertTrue(all.any { it == CurrencyOption.BRL && it.matchesQuery("Brazil") })
        assertTrue(all.any { it == CurrencyOption.CHF && it.matchesQuery("Switzerland") })
        assertTrue(all.any { it == CurrencyOption.NGN && it.matchesQuery("Nigeria") })
        assertTrue(all.any { it == CurrencyOption.AUD && it.matchesQuery("Australia") })
        assertTrue(all.any { it == CurrencyOption.EUR && it.matchesQuery("Germany") })
        assertTrue(all.any { it == CurrencyOption.XOF && it.matchesQuery("Senegal") })
        assertTrue(all.any { it == CurrencyOption.ZAR && it.matchesQuery("South Africa") })
        assertTrue(all.any { it == CurrencyOption.KZT && it.matchesQuery("Kazakhstan") })
        assertTrue(all.any { it == CurrencyOption.OMR && it.matchesQuery("Oman") })
    }

    @Test
    fun moneyFormatter_formatsAsianCurrenciesWithCleanSymbols() {
        assertEquals("₹1,250.50", MoneyFormatter.formatCents(125050L, CurrencyOption.INR))
        assertEquals("¥10,000", MoneyFormatter.formatCents(1_000_000L, CurrencyOption.JPY))
        assertEquals("₩25,000", MoneyFormatter.formatCents(2_500_000L, CurrencyOption.KRW))
        assertEquals("₫500,000", MoneyFormatter.formatCents(50_000_000L, CurrencyOption.VND))
        assertEquals("S$100.00", MoneyFormatter.formatCents(10000L, CurrencyOption.SGD))
        assertEquals("RM 250.00", MoneyFormatter.formatCents(25000L, CurrencyOption.MYR))
        assertEquals("Rp 500,000.00", MoneyFormatter.formatCents(50_000_000L, CurrencyOption.IDR))
        assertEquals("QR 250.00", MoneyFormatter.formatCents(25000L, CurrencyOption.QAR))
        assertEquals("-¥1,500", MoneyFormatter.formatCents(-150_000L, CurrencyOption.JPY))
        assertEquals("-S$45.25", MoneyFormatter.formatCents(-4525L, CurrencyOption.SGD))
    }

    @Test
    fun moneyFormatter_formatsWorldDecimalAndZeroDecimalCurrencies() {
        assertEquals("C$250.50", MoneyFormatter.formatCents(25050L, CurrencyOption.CAD))
        assertEquals("CHF 180.00", MoneyFormatter.formatCents(18000L, CurrencyOption.CHF))
        assertEquals("R$420.75", MoneyFormatter.formatCents(42075L, CurrencyOption.BRL))
        assertEquals("₦15,000.00", MoneyFormatter.formatCents(1_500_000L, CurrencyOption.NGN))
        assertEquals("CLP$12,500", MoneyFormatter.formatCents(1_250_000L, CurrencyOption.CLP))
        assertEquals("CFA 5,000", MoneyFormatter.formatCents(500_000L, CurrencyOption.XOF))
        assertEquals("Nu. 300.00", MoneyFormatter.formatCents(30000L, CurrencyOption.BTN))
    }

    @Test
    fun moneyFormatter_parsesAndFormatsInputsByCurrencyPrecision() {
        assertEquals(150_000L, MoneyFormatter.parseAmountToCents("1500", CurrencyOption.JPY))
        assertEquals("1500", MoneyFormatter.centsToInputString(150_000L, CurrencyOption.JPY))

        assertEquals(12345L, MoneyFormatter.parseAmountToCents("123.45", CurrencyOption.SGD))
        assertEquals("123.45", MoneyFormatter.centsToInputString(12345L, CurrencyOption.SGD))
        assertEquals("120", MoneyFormatter.centsToInputString(12000L, CurrencyOption.SGD))

        assertNull(MoneyFormatter.parseAmountToCents("0", CurrencyOption.INR))
        assertNull(MoneyFormatter.parseAmountToCents("", CurrencyOption.USD))
    }

    @Test
    fun currencyOption_fromCodeResolvesCaseInsensitivelyWithUsdFallback() {
        assertEquals(CurrencyOption.SGD, CurrencyOption.fromCode("sgd"))
        assertEquals(CurrencyOption.JPY, CurrencyOption.fromCode(" JPY "))
        assertEquals(CurrencyOption.BRL, CurrencyOption.fromCode("brl"))
        assertEquals(CurrencyOption.CHF, CurrencyOption.fromCode(" chf "))
        assertEquals(CurrencyOption.USD, CurrencyOption.fromCode("UNKNOWN"))
        assertEquals(CurrencyOption.USD, CurrencyOption.fromCode(null))
    }

    @Test
    fun userSettingsStore_persistsPrimaryCurrencyUpdates() = runTest {
        val store = InMemoryUserSettingsStore()
        assertNull(store.observePrimaryCurrency("user_1").first())

        store.savePrimaryCurrency("user_1", CurrencyOption.INR)
        assertEquals(CurrencyOption.INR, store.observePrimaryCurrency("user_1").first())

        store.savePrimaryCurrency("user_1", CurrencyOption.JPY)
        assertEquals(CurrencyOption.JPY, store.observePrimaryCurrency("user_1").first())
    }

    @Test
    fun authValidator_validatesSignInAndSignUpInputs() {
        assertTrue(AuthValidator.isValidEmail("user@example.com"))
        assertFalse(AuthValidator.isValidEmail("invalid-email"))

        assertNull(AuthValidator.validateSignIn("user@example.com", "secret"))
        assertNotNull(AuthValidator.validateSignIn("bad", "secret"))
        assertNotNull(AuthValidator.validateSignIn("user@example.com", ""))

        assertNull(AuthValidator.validateSignUp("Ayesha", "user@example.com", "StrongPass1", "StrongPass1"))
        assertNotNull(AuthValidator.validateSignUp("Ayesha", "user@example.com", "short", "short"))
        assertNotNull(AuthValidator.validateSignUp("Ayesha", "user@example.com", "StrongPass1", "Different1"))
    }

    @Test
    fun mapFirebaseAuthError_mapsDuplicateEmailToSwitchableException() {
        val mapped = mapFirebaseAuthError(
            IllegalStateException("The email address is already in use by another account.")
        )
        assertTrue(mapped is EmailAlreadyInUseException)
        assertTrue(mapped.message!!.contains("Sign In"))
    }

    @Test
    fun blogColorPalettes_includeInspoAiBlogCombinationsWithAccessibleSchemes() {
        val ids = BlogColorPalettes.all.map { it.id }.toSet()
        assertEquals(
            setOf(
                "charcoal_electric_blue",
                "offwhite_coral",
                "white_deep_indigo",
                "sage_neutrals",
                "folio_emerald",
            ),
            ids
        )
        assertEquals(0xFF3B82F6L, BlogColorPalettes.CHARCOAL_ELECTRIC_BLUE.primaryHex)
        assertEquals(0xFFF97316L, BlogColorPalettes.OFFWHITE_CORAL.primaryHex)
        assertEquals(0xFF4F46E5L, BlogColorPalettes.WHITE_DEEP_INDIGO.primaryHex)
        assertEquals(0xFF2D6A4FL, BlogColorPalettes.SAGE_NEUTRALS.primaryHex)

        BlogColorPalettes.all.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val scheme = ThemeColorUtils.buildMaterialColorScheme(palette, dark)
                assertTrue(
                    "Low background contrast for ${palette.id} dark=$dark",
                    ThemeColorUtils.contrastRatio(scheme.onBackground.argbLong, scheme.background.argbLong) >= 4.5
                )
                assertTrue(
                    "Low surface contrast for ${palette.id} dark=$dark",
                    ThemeColorUtils.contrastRatio(scheme.onSurface.argbLong, scheme.surface.argbLong) >= 4.5
                )
            }
        }
    }

    @Test
    fun themeColorUtils_parsesHexConvertsHsvAndSerializesCustomPalettes() {
        assertEquals(0xFF3B82F6L, ThemeColorUtils.parseHexColor("#3B82F6"))
        assertEquals(0xFFF97316L, ThemeColorUtils.parseHexColor("f97316"))
        assertNull(ThemeColorUtils.parseHexColor("#12345"))
        assertNull(ThemeColorUtils.parseHexColor("#ZZZZZZ"))
        assertEquals("#3B82F6", ThemeColorUtils.formatHex(0xFF3B82F6L))

        val (h, s, v) = ThemeColorUtils.argbToHsv(0xFF3B82F6L)
        val roundTripped = ThemeColorUtils.hsvToArgb(h, s, v)
        assertEquals("#3B82F6", ThemeColorUtils.formatHex(roundTripped))

        val custom = ThemeColorUtils.buildCustomPalette(
            id = "custom_1",
            name = "Ocean | 100%",
            primaryHex = 0xFF0EA5E9L,
            secondaryHex = 0xFFF59E0BL,
            backgroundHex = 0xFF090D16L,
            surfaceHex = 0xFF151C2CL,
        )
        assertTrue(custom.isCustom)
        assertEquals(true, custom.preferredDarkMode)

        val encoded = ThemeColorUtils.serializeCustomPalettes(listOf(custom))
        val decoded = ThemeColorUtils.deserializeCustomPalettes(encoded)
        assertEquals(listOf(custom), decoded)
    }

    @Test
    fun userSettingsStore_persistsThemeModeBlogPalettesAndCustomPalettes() = runTest {
        val store = InMemoryUserSettingsStore()
        assertEquals(AppThemeSettings(), store.observeThemeSettings().first())

        store.selectPalette(BlogColorPalettes.CHARCOAL_ELECTRIC_BLUE)
        var current = store.observeThemeSettings().first()
        assertEquals(BlogColorPalettes.CHARCOAL_ELECTRIC_BLUE.id, current.selectedPaletteId)
        assertEquals(ThemeMode.DARK, current.themeMode)

        store.saveThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, store.observeThemeSettings().first().themeMode)

        val custom = ThemeColorUtils.buildCustomPalette(
            id = "custom_sunset",
            name = "Warm Sunset",
            primaryHex = 0xFFF97316L,
            secondaryHex = 0xFFEAB308L,
            backgroundHex = 0xFFFFF7EDL,
            surfaceHex = 0xFFFFFFFFL,
        )
        store.saveCustomPalette(custom)
        current = store.observeThemeSettings().first()
        assertEquals("custom_sunset", current.selectedPaletteId)
        assertEquals(ThemeMode.LIGHT, current.themeMode)
        assertEquals(custom, current.activePalette)

        store.deleteCustomPalette("custom_sunset")
        current = store.observeThemeSettings().first()
        assertTrue(current.customPalettes.isEmpty())
        assertEquals(BlogColorPalettes.FOLIO_EMERALD.id, current.selectedPaletteId)
    }

    @Test
    fun salaryCashflowCalculator_resolvesPermanentAndMonthSpecificPlansAndSavings() {
        val permanentPlan = SalaryPlan(
            id = SalaryPlan.PERMANENT_SCOPE,
            userId = "user_1",
            planScope = SalaryPlan.PERMANENT_SCOPE,
            salaryCents = 5_000_000L, // ₹50,000.00
            savingsGoalCents = 1_000_000L, // ₹10,000.00
            permanent = true,
        )
        val novOverride = SalaryPlan(
            id = "2026-11",
            userId = "user_1",
            planScope = "2026-11",
            salaryCents = 6_000_000L, // ₹60,000.00 bonus month
            savingsGoalCents = 1_500_000L, // ₹15,000.00
            permanent = false,
        )

        // Month without override inherits permanent plan
        val decSummary = SalaryCashflowCalculator.calculate(
            plans = listOf(permanentPlan, novOverride),
            monthKey = "2026-12",
            spentCents = 1_200_000L, // ₹12,000.00 spent
        )
        assertNotNull(decSummary)
        assertTrue(decSummary!!.activePlan.permanent)
        assertEquals(4_000_000L, decSummary.spendableAllowanceCents) // 50k - 10k
        assertEquals(2_800_000L, decSummary.remainingToSpendCents) // 40k - 12k
        assertEquals(3_800_000L, decSummary.projectedSavingsCents) // 50k - 12k
        assertEquals(30, decSummary.percentOfAllowanceSpent)
        assertFalse(decSummary.isDippingIntoSavings)

        // Month with override uses override
        val novSummary = SalaryCashflowCalculator.calculate(
            plans = listOf(permanentPlan, novOverride),
            monthKey = "2026-11",
            spentCents = 4_800_000L, // ₹48,000.00 spent vs ₹45,000 allowance
        )
        assertNotNull(novSummary)
        assertFalse(novSummary!!.activePlan.permanent)
        assertEquals(4_500_000L, novSummary.spendableAllowanceCents)
        assertEquals(-300_000L, novSummary.remainingToSpendCents)
        assertEquals(1_200_000L, novSummary.projectedSavingsCents)
        assertTrue(novSummary.isDippingIntoSavings)

        // Month with no plans returns null
        assertNull(
            SalaryCashflowCalculator.calculate(
                plans = emptyList(),
                monthKey = "2026-11",
                spentCents = 1000L,
            )
        )
    }

    @Test
    fun moneyFormatter_parsesOptionalNonNegativeSavingsAmounts() {
        assertEquals(0L, MoneyFormatter.parseOptionalNonNegativeAmountToCents("", CurrencyOption.INR))
        assertEquals(0L, MoneyFormatter.parseOptionalNonNegativeAmountToCents("0", CurrencyOption.INR))
        assertEquals(500_000L, MoneyFormatter.parseOptionalNonNegativeAmountToCents("5000", CurrencyOption.INR))
        assertEquals(500_000L, MoneyFormatter.parseOptionalNonNegativeAmountToCents("5000", CurrencyOption.JPY))
        assertNull(MoneyFormatter.parseOptionalNonNegativeAmountToCents("-100", CurrencyOption.INR))
        assertNull(MoneyFormatter.parseOptionalNonNegativeAmountToCents("abc", CurrencyOption.USD))
    }

    @Test
    fun geminiExpenseAiService_usesSupportedFastModelAndFormatsErrors() {
        assertEquals("gemini-3.5-flash-lite", GeminiExpenseAiService.CATEGORIZER_MODEL_ID)
    }

    @Test
    fun geminiExpenseAiService_formatsErrorsClearly() {
        assertTrue(
            GeminiExpenseAiService.formatAiError(
                IllegalStateException("HTTP 403 App Check token rejected"),
                "fallback"
            ).contains("HTTP 403")
        )
        assertTrue(
            GeminiExpenseAiService.formatAiError(
                IllegalStateException("429 RESOURCE_EXHAUSTED"),
                "fallback"
            ).contains("quota", ignoreCase = true)
        )
        assertEquals(
            "fallback",
            GeminiExpenseAiService.formatAiError(IllegalStateException(""), "fallback")
        )
    }
}
