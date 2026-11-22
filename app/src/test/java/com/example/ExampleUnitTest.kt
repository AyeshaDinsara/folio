package com.example

import com.example.auth.AuthValidator
import com.example.auth.EmailAlreadyInUseException
import com.example.auth.mapFirebaseAuthError
import com.example.data.CurrencyOption
import com.example.data.CurrencyRegion
import com.example.data.InMemoryUserSettingsStore
import com.example.data.MoneyFormatter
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
}
