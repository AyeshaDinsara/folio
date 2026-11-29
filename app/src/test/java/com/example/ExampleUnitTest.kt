package com.example

import com.example.ads.AdMobTestConfig
import com.example.ai.GeminiExpenseAiService
import com.example.auth.AuthValidator
import com.example.auth.EmailAlreadyInUseException
import com.example.auth.mapFirebaseAuthError
import com.example.data.CalendarEventStorageCodec
import com.example.data.CalendarHolidayEvent
import com.example.data.CurrencyOption
import com.example.data.CurrencyRegion
import com.example.data.GoogleCalendarIcsParser
import com.example.data.InMemoryUserSettingsStore
import com.example.data.MonetizationDefaults
import com.example.data.MoneyFormatter
import com.example.data.PremiumPerk
import com.example.data.ResidenceCountryCatalog
import com.example.data.SalaryCashflowCalculator
import com.example.data.SalaryPlan
import com.example.data.SubscriptionPlan
import com.example.data.UnlockResult
import com.example.data.WorkDayStatus
import com.example.data.WorkScheduleCalculator
import com.example.data.WorkSchedulePlan
import com.example.ui.theme.AppThemeSettings
import java.util.Calendar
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

    @Test
    fun workScheduleCalculator_computesWorkDaysHolidaysPoyaLeavesSalaryCountdownAndDailyCosts() {
        // November 2026 has 30 days. Nov 1 2026 = Sun. Mon..Fri count = 21 workdays.
        // Mark Holiday (Nov 10 Tue), Poya Day (Nov 24 Tue), Personal Leave (Nov 18 Wed),
        // Extra Off (Nov 20 Fri) => 21 - 4 = 17 working days.
        val plan = WorkSchedulePlan(
            id = "2026-11",
            userId = "user_1",
            monthKey = "2026-11",
            workDaysOfWeek = listOf(1L, 2L, 3L, 4L, 5L),
            holidayDates = listOf(10L),
            poyaDates = listOf(24L),
            leaveDates = listOf(18L),
            offWorkDates = listOf(20L),
            salaryDayOfMonth = 25,
            dailyTransportCostCents = 0L,
            dailyFixedCostCents = 50_000L, // 500 fixed cost per working day
            fixedCostOnWorkDaysOnly = true,
        )
        val nowNov23 = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 23, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val summary = WorkScheduleCalculator.calculate(
            plans = listOf(plan),
            monthKey = "2026-11",
            nowMillis = nowNov23,
        )

        assertEquals(30, summary.daysInMonth)
        assertEquals(17, summary.totalWorkDaysInMonth)
        assertEquals(1, summary.holidayDaysCount)
        assertEquals(1, summary.poyaDaysCount)
        assertEquals(1, summary.leaveDaysCount)
        assertEquals(10, summary.noWorkDaysCount) // 9 weekend days + Nov 20 off
        // Salary day = Nov 25 -> 2 calendar days left from Nov 23 (Nov 23 Mon is work, Nov 24 Tue is Poya)
        assertEquals(2, summary.daysUntilNextSalary)
        assertEquals(1, summary.workDaysUntilNextSalary)
        // Remaining workdays from Nov 23..Nov 30: Nov 23(Work), 24(Poya), 25(Work), 26(Work), 27(Work), 28(Sat), 29(Sun), 30(Work) = 5
        assertEquals(5, summary.remainingWorkDaysInMonth)
        assertEquals(12, summary.completedWorkDaysInMonth)

        // Single fixed cost applied only to working days: 17 * 50,000 = 850,000; remaining 5 * 50,000 = 250,000
        assertEquals(0L, summary.monthlyTransportCostCents)
        assertEquals(850_000L, summary.monthlyFixedCostCents)
        assertEquals(850_000L, summary.monthlyCombinedCostCents)
        assertEquals(250_000L, summary.remainingCombinedCostCents)

        // Day status override test
        val updated = plan.withDayOverride(dayOfMonth = 24, targetStatus = WorkDayStatus.WORK)
        assertTrue(24L !in updated.poyaDates)
        assertTrue(24L in updated.extraWorkDates)
    }

    @Test
    fun googleCalendarIcsParser_detectsPoyaDaysPublicHolidaysAndObservances() {
        val sampleIcs = """
            BEGIN:VCALENDAR
            VERSION:2.0
            BEGIN:VEVENT
            DTSTART;VALUE=DATE:20261124
            DTEND;VALUE=DATE:20261125
            SUMMARY:Il Full Moon Poya 
             Day
            DESCRIPTION:Public holiday and Full Moon Poya Day in Sri Lanka
            END:VEVENT
            BEGIN:VEVENT
            DTSTART;VALUE=DATE:20261108
            DTEND;VALUE=DATE:20261109
            SUMMARY:Deepavali Festival Day
            DESCRIPTION:Public and Bank Holiday
            END:VEVENT
            BEGIN:VEVENT
            DTSTART;VALUE=DATE:20261119
            DTEND;VALUE=DATE:20261120
            SUMMARY:Special Observance Day
            DESCRIPTION:Observance
            END:VEVENT
            BEGIN:VEVENT
            DTSTART;VALUE=DATE:20261225
            DTEND;VALUE=DATE:20261226
            SUMMARY:Christmas Day
            DESCRIPTION:Public holiday
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val officialOnly = GoogleCalendarIcsParser.parseEventsForMonth(
            icsContent = sampleIcs,
            monthKey = "2026-11",
            includeObservances = false,
        )
        assertEquals(2, officialOnly.size)
        assertEquals(8, officialOnly[0].dayOfMonth)
        assertEquals("Deepavali Festival Day", officialOnly[0].title)
        assertFalse(officialOnly[0].isPoyaDay)

        assertEquals(24, officialOnly[1].dayOfMonth)
        assertEquals("Il Full Moon Poya Day", officialOnly[1].title)
        assertTrue(officialOnly[1].isPoyaDay)

        val withObservances = GoogleCalendarIcsParser.parseEventsForMonth(
            icsContent = sampleIcs,
            monthKey = "2026-11",
            includeObservances = true,
        )
        assertEquals(3, withObservances.size)
        assertTrue(withObservances.any { it.dayOfMonth == 19 && it.isObservance })
    }

    @Test
    fun residenceCountryCatalog_andEventCodec_resolveSlugsDefaultsAndRoundTrip() {
        val lk = ResidenceCountryCatalog.fromCode("lk")
        assertNotNull(lk)
        assertTrue(lk!!.candidateCalendarIds().first().startsWith("en.lk#"))

        val sa = ResidenceCountryCatalog.fromCode("SA")
        assertNotNull(sa)
        assertTrue(sa!!.candidateCalendarIds().first().startsWith("en.saudiarabian#"))

        val za = ResidenceCountryCatalog.fromCode("ZA")
        assertNotNull(za)
        assertTrue(za!!.candidateCalendarIds().first().startsWith("en.sa#"))

        assertEquals("LK", ResidenceCountryCatalog.defaultForUser(CurrencyOption.LKR).code)
        assertEquals("IN", ResidenceCountryCatalog.defaultForUser(CurrencyOption.INR).code)

        val events = listOf(
            CalendarHolidayEvent(8, "Deepavali Festival Day", isPoyaDay = false, isObservance = false),
            CalendarHolidayEvent(24, "Il Full Moon Poya Day", isPoyaDay = true, isObservance = false),
        )
        val encoded = CalendarEventStorageCodec.encode(events)
        val decoded = CalendarEventStorageCodec.decode(encoded)
        assertEquals(events, decoded)
    }

    @Test
    fun workScheduleCalculator_edgeCasesAndCalculations() {
        // Test leap year February 2024 (29 days) vs non-leap February 2026 (28 days)
        val feb2026Summary = WorkScheduleCalculator.calculate(
            plans = emptyList(),
            monthKey = "2026-02",
            nowMillis = Calendar.getInstance().apply { set(2026, Calendar.FEBRUARY, 10, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        )
        assertEquals(28, feb2026Summary.daysInMonth)
        assertEquals(
            feb2026Summary.daysInMonth,
            feb2026Summary.totalWorkDaysInMonth + feb2026Summary.noWorkDaysCount +
                feb2026Summary.holidayDaysCount + feb2026Summary.poyaDaysCount + feb2026Summary.leaveDaysCount
        )

        val feb2024Summary = WorkScheduleCalculator.calculate(
            plans = emptyList(),
            monthKey = "2024-02",
            nowMillis = Calendar.getInstance().apply { set(2024, Calendar.FEBRUARY, 10, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        )
        assertEquals(29, feb2024Summary.daysInMonth)

        // Test cost consistency and sum breakdown
        val customPlan = WorkSchedulePlan(
            monthKey = "2026-03",
            salaryDayOfMonth = 25,
            dailyFixedCostCents = 100_000L,
            holidayDates = listOf(5L),
            poyaDates = listOf(15L),
            leaveDates = listOf(20L),
            offWorkDates = listOf(12L),
        )
        val marchSummary = WorkScheduleCalculator.calculate(
            plans = listOf(customPlan),
            monthKey = "2026-03",
            nowMillis = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 15, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        )
        assertEquals(31, marchSummary.daysInMonth)
        assertEquals(
            marchSummary.daysInMonth,
            marchSummary.totalWorkDaysInMonth + marchSummary.noWorkDaysCount +
                marchSummary.holidayDaysCount + marchSummary.poyaDaysCount + marchSummary.leaveDaysCount
        )
        assertEquals(
            marchSummary.monthlyCombinedCostCents,
            marchSummary.dailyWorkDayCombinedCostCents * marchSummary.totalWorkDaysInMonth
        )

        // Test workDaysUntilNextSalary strictly excludes Sundays, Poya, Holidays, and Leaves
        val novPlan = WorkSchedulePlan(
            monthKey = "2026-11",
            salaryDayOfMonth = 25,
            dailyFixedCostCents = 20_000L,
            holidayDates = listOf(10L),
            poyaDates = listOf(24L),
            leaveDates = listOf(18L),
        )
        // From Sunday Nov 22 (Sun = no work, Mon Nov 23 = work, Tue Nov 24 = Poya no work, Wed Nov 25 = salary):
        val sunNov22 = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 22, 10, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val sunSummary = WorkScheduleCalculator.calculate(listOf(novPlan), "2026-11", nowMillis = sunNov22)
        assertEquals(3, sunSummary.daysUntilNextSalary)
        assertEquals(1, sunSummary.workDaysUntilNextSalary) // Only Mon Nov 23 is work
        assertEquals(20_000L, sunSummary.workDaysUntilNextSalaryCostCents)

        // From Tue Nov 24 (Poya day before salary):
        val tueNov24 = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 24, 10, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val tueSummary = WorkScheduleCalculator.calculate(listOf(novPlan), "2026-11", nowMillis = tueNov24)
        assertEquals(1, tueSummary.daysUntilNextSalary)
        assertEquals(0, tueSummary.workDaysUntilNextSalary) // 0 work days left
        assertEquals(0L, tueSummary.workDaysUntilNextSalaryCostCents)

        // From Wed Nov 25 (Salary Day itself):
        val wedNov25 = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 25, 10, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val wedSummary = WorkScheduleCalculator.calculate(listOf(novPlan), "2026-11", nowMillis = wedNov25)
        assertEquals(0, wedSummary.daysUntilNextSalary)
        assertEquals(0, wedSummary.workDaysUntilNextSalary)

        // Test Google Calendar synced events automatically merged into calculate
        val syncedEvents = mapOf(
            15 to CalendarHolidayEvent(15, "Special Holiday", isPoyaDay = false),
            24 to CalendarHolidayEvent(24, "Full Moon Poya", isPoyaDay = true),
        )
        val syncedSummary = WorkScheduleCalculator.calculate(
            plans = emptyList(),
            monthKey = "2026-11",
            nowMillis = sunNov22,
            syncedCalendarEvents = syncedEvents
        )
        assertEquals(1, syncedSummary.poyaDaysCount)
        assertEquals(1, syncedSummary.holidayDaysCount)
        assertEquals(1, syncedSummary.workDaysUntilNextSalary) // Excludes Nov 24 Poya automatically
    }

    @Test
    fun coinWalletAndUnlockFlow_unlocksPresetThemesCustomStudioAndPerksAcrossSessions() = runTest {
        val store = InMemoryUserSettingsStore()
        val uid = "user_coins"

        var state = store.observeMonetizationState(uid).first()
        assertEquals(0, state.coinBalance)
        assertTrue(state.isPaletteUnlocked(BlogColorPalettes.FOLIO_EMERALD.id))
        assertFalse(state.isPaletteUnlocked(BlogColorPalettes.CHARCOAL_ELECTRIC_BLUE.id))
        assertFalse(state.canUseCustomThemeBuilder)
        assertFalse(state.isPerkUnlocked(PremiumPerk.UNLIMITED_SAVINGS_GOALS))

        // Insufficient coins before watching ads
        val failResult = store.unlockPresetThemeWithCoins(uid, BlogColorPalettes.CHARCOAL_ELECTRIC_BLUE.id)
        assertTrue(failResult is UnlockResult.InsufficientCoins)
        assertEquals(10, (failResult as UnlockResult.InsufficientCoins).requiredCoins)

        // Watch 2 rewarded ads (+5 each = 10 coins) -> unlock preset theme
        store.addCoins(uid, MonetizationDefaults.REWARDED_AD_COIN_REWARD)
        store.addCoins(uid, MonetizationDefaults.REWARDED_AD_COIN_REWARD)
        assertEquals(10, store.observeMonetizationState(uid).first().coinBalance)

        val themeUnlock = store.unlockPresetThemeWithCoins(uid, BlogColorPalettes.CHARCOAL_ELECTRIC_BLUE.id)
        assertEquals(UnlockResult.Unlocked(remainingCoins = 0, alreadyUnlocked = false), themeUnlock)
        assertTrue(store.observeMonetizationState(uid).first().isPaletteUnlocked(BlogColorPalettes.CHARCOAL_ELECTRIC_BLUE.id))

        // Duplicate unlock does not double-charge
        val duplicateUnlock = store.unlockPresetThemeWithCoins(uid, BlogColorPalettes.CHARCOAL_ELECTRIC_BLUE.id)
        assertEquals(UnlockResult.Unlocked(remainingCoins = 0, alreadyUnlocked = true), duplicateUnlock)

        // Add 30 coins -> unlock Custom Color Studio (15) + Unlimited Savings Goals (15)
        store.addCoins(uid, 30)
        assertEquals(
            UnlockResult.Unlocked(remainingCoins = 15, alreadyUnlocked = false),
            store.unlockCustomThemeBuilderWithCoins(uid)
        )
        assertEquals(
            UnlockResult.Unlocked(remainingCoins = 0, alreadyUnlocked = false),
            store.unlockPerkWithCoins(uid, PremiumPerk.UNLIMITED_SAVINGS_GOALS)
        )
        state = store.observeMonetizationState(uid).first()
        assertTrue(state.canUseCustomThemeBuilder)
        assertTrue(state.isPerkUnlocked(PremiumPerk.UNLIMITED_SAVINGS_GOALS))
        assertFalse(state.isPerkUnlocked(PremiumPerk.UNLIMITED_BUDGET_CATEGORIES))
    }

    @Test
    fun subscriptionPlansAndProfilePersistence_unlockEverythingAndResetCleanly() = runTest {
        val store = InMemoryUserSettingsStore()
        val uid = "user_sub"

        store.saveProfileDisplayName(uid, "Kavindu")
        store.saveProfilePhotoPath(uid, "/data/user/0/app/files/profile_avatar_1.webp")

        assertEquals("$0.99", SubscriptionPlan.SIX_MONTHS.priceLabel)
        assertEquals("$1.99", SubscriptionPlan.TWELVE_MONTHS.priceLabel)
        assertEquals("Best Value", SubscriptionPlan.TWELVE_MONTHS.badgeText)

        val now = System.currentTimeMillis()
        store.activateSubscription(uid, SubscriptionPlan.TWELVE_MONTHS, nowMillis = now)
        val subscribed = store.observeMonetizationState(uid).first()
        assertTrue(subscribed.isSubscriptionActive(nowMillis = now + 1_000_000L))
        assertEquals(MonetizationDefaults.SUBSCRIPTION_BONUS_COINS, subscribed.coinBalance)
        assertTrue(subscribed.canUseCustomThemeBuilder)
        BlogColorPalettes.all.forEach { palette ->
            assertTrue(subscribed.isPaletteUnlocked(palette.id))
        }
        PremiumPerk.entries.forEach { perk ->
            assertTrue(subscribed.isPerkUnlocked(perk))
        }

        // Developer reset restores free state without wiping profile name/photo
        store.resetMonetizationTestState(uid)
        val reset = store.observeMonetizationState(uid).first()
        assertEquals(0, reset.coinBalance)
        assertEquals(SubscriptionPlan.FREE, reset.subscriptionPlan)
        assertFalse(reset.canUseCustomThemeBuilder)
        assertEquals("Kavindu", reset.displayNameOverride)
        assertEquals("/data/user/0/app/files/profile_avatar_1.webp", reset.profilePhotoPath)
    }

    @Test
    fun adMobTestConfig_usesOfficialGoogleTestIds() {
        assertEquals("ca-app-pub-3940256099942544~3347511713", AdMobTestConfig.TEST_APP_ID)
        assertEquals("ca-app-pub-3940256099942544/5224354917", AdMobTestConfig.TEST_REWARDED_AD_UNIT_ID)
    }
}
