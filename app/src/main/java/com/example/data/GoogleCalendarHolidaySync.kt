package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale

data class ResidenceCountryOption(
    val code: String,
    val name: String,
    val flagEmoji: String,
    val calendarSlugs: List<String>,
) {
    val displayLabel: String
        get() = "$flagEmoji $name ($code)"

    fun matchesQuery(query: String): Boolean {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return true
        return code.lowercase(Locale.ROOT).contains(q) ||
            name.lowercase(Locale.ROOT).contains(q)
    }

    fun candidateCalendarIds(): List<String> {
        val rawSlugs = buildList {
            calendarSlugs.forEach { slug ->
                add(slug)
                if (!slug.endsWith(".official")) {
                    add("$slug.official")
                }
            }
            val lowerCode = code.lowercase(Locale.ROOT)
            add(lowerCode)
            add("$lowerCode.official")
        }
        return rawSlugs
            .distinct()
            .map { "en.$it#holiday@group.v.calendar.google.com" }
    }
}

object ResidenceCountryCatalog {
    // Verified Google Calendar Regional Holiday Feed Slugs (en.<slug>#holiday@group.v.calendar.google.com)
    private val KNOWN_SLUGS: Map<String, List<String>> = mapOf(
        "LK" to listOf("lk"), // Sri Lanka: includes National Holidays & Full Moon Poya Days
        "IN" to listOf("indian", "in"),
        "US" to listOf("usa", "us"),
        "GB" to listOf("uk", "gb"),
        "AU" to listOf("australian", "au"),
        "CA" to listOf("canadian", "ca"),
        "SG" to listOf("singapore", "sg"),
        "MY" to listOf("malaysia", "my"),
        "JP" to listOf("japanese", "jp"),
        "KR" to listOf("south_korea", "kr"),
        "CN" to listOf("chinese", "cn"),
        "HK" to listOf("hong_kong", "hk"),
        "TW" to listOf("taiwan", "tw"),
        "TH" to listOf("th", "thai"),
        "ID" to listOf("indonesian", "id"),
        "PH" to listOf("philippines", "ph"),
        "VN" to listOf("vietnamese", "vn"),
        "PK" to listOf("pk"),
        "BD" to listOf("bd"),
        "NP" to listOf("np"),
        "AE" to listOf("ae"),
        "SA" to listOf("saudiarabian"), // Note: en.sa is South Africa in Google Calendar
        "QA" to listOf("qa"),
        "KW" to listOf("kw"),
        "OM" to listOf("om"),
        "BH" to listOf("bh"),
        "ZA" to listOf("sa", "za"),
        "NZ" to listOf("new_zealand", "nz"),
        "IE" to listOf("irish", "ie"),
        "DE" to listOf("german", "de"),
        "FR" to listOf("french", "fr"),
        "IT" to listOf("italian", "it"),
        "ES" to listOf("spanish", "es"),
        "NL" to listOf("dutch", "nl"),
        "CH" to listOf("swiss", "ch"),
        "SE" to listOf("swedish", "se"),
        "NO" to listOf("norwegian", "no"),
        "DK" to listOf("danish", "dk"),
        "FI" to listOf("finnish", "fi"),
        "PL" to listOf("polish", "pl"),
        "PT" to listOf("portuguese", "pt"),
        "AT" to listOf("austrian", "at"),
        "BE" to listOf("be"),
        "TR" to listOf("turkish", "tr"),
        "RU" to listOf("russian", "ru"),
        "BR" to listOf("brazilian", "br"),
        "MX" to listOf("mexican", "mx"),
        "AR" to listOf("ar"),
        "CL" to listOf("cl"),
        "CO" to listOf("co"),
        "PE" to listOf("pe"),
        "EG" to listOf("eg"),
        "NG" to listOf("ng"),
        "KE" to listOf("ke"),
        "IL" to listOf("jewish", "il"),
        "MV" to listOf("mv"),
        "MM" to listOf("mm"),
        "KH" to listOf("kh"),
        "LA" to listOf("la"),
        "BN" to listOf("bn"),
        "UA" to listOf("ukrainian", "ua"),
        "GR" to listOf("greek", "gr"),
        "CZ" to listOf("czech", "cz"),
        "HU" to listOf("hungarian", "hu"),
        "RO" to listOf("romanian", "ro"),
    )

    private val PRIORITY_CODES = listOf("LK", "IN", "US", "GB", "SG", "MY", "AU", "CA", "AE", "JP")

    val allCountries: List<ResidenceCountryOption> by lazy {
        val raw = Locale.getISOCountries()
            .filter { it.length == 2 }
            .map { iso ->
                val upper = iso.uppercase(Locale.US)
                val name = Locale.Builder().setRegion(upper).build().getDisplayCountry(Locale.ENGLISH)
                    .ifBlank { upper }
                val normalizedSlug = name.lowercase(Locale.ROOT)
                    .replace("&", "and")
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                val slugs = buildList {
                    KNOWN_SLUGS[upper]?.let { addAll(it) }
                    add(upper.lowercase(Locale.ROOT))
                    if (normalizedSlug.isNotBlank()) add(normalizedSlug)
                }.distinct()

                ResidenceCountryOption(
                    code = upper,
                    name = name,
                    flagEmoji = countryCodeToFlag(upper),
                    calendarSlugs = slugs,
                )
            }
            .sortedBy { it.name }

        val prioritySet = PRIORITY_CODES.toSet()
        val priorityItems = PRIORITY_CODES.mapNotNull { code -> raw.firstOrNull { it.code == code } }
        val remaining = raw.filterNot { it.code in prioritySet }
        priorityItems + remaining
    }

    fun fromCode(raw: String?): ResidenceCountryOption? {
        val clean = raw?.trim()?.uppercase(Locale.US)?.takeIf { it.length == 2 } ?: return null
        return allCountries.firstOrNull { it.code == clean }
    }

    fun defaultForUser(currency: CurrencyOption): ResidenceCountryOption {
        val currencyCountry = when (currency) {
            CurrencyOption.LKR -> "LK"
            CurrencyOption.INR -> "IN"
            CurrencyOption.NPR -> "NP"
            CurrencyOption.BDT -> "BD"
            CurrencyOption.PKR -> "PK"
            CurrencyOption.MVR -> "MV"
            CurrencyOption.SGD -> "SG"
            CurrencyOption.MYR -> "MY"
            CurrencyOption.THB -> "TH"
            CurrencyOption.IDR -> "ID"
            CurrencyOption.PHP -> "PH"
            CurrencyOption.VND -> "VN"
            CurrencyOption.JPY -> "JP"
            CurrencyOption.KRW -> "KR"
            CurrencyOption.CNY -> "CN"
            CurrencyOption.HKD -> "HK"
            CurrencyOption.TWD -> "TW"
            CurrencyOption.AED -> "AE"
            CurrencyOption.SAR -> "SA"
            CurrencyOption.QAR -> "QA"
            CurrencyOption.KWD -> "KW"
            CurrencyOption.OMR -> "OM"
            CurrencyOption.BHD -> "BH"
            CurrencyOption.GBP -> "GB"
            CurrencyOption.AUD -> "AU"
            CurrencyOption.CAD -> "CA"
            CurrencyOption.NZD -> "NZ"
            CurrencyOption.CHF -> "CH"
            CurrencyOption.ZAR -> "ZA"
            CurrencyOption.BRL -> "BR"
            CurrencyOption.MXN -> "MX"
            else -> null
        }
        if (currencyCountry != null) {
            fromCode(currencyCountry)?.let { return it }
        }
        val localeCountry = Locale.getDefault().country
        fromCode(localeCountry)?.let { return it }
        return fromCode("US") ?: allCountries.first()
    }

    private fun countryCodeToFlag(code: String): String {
        if (code.length != 2 || !code[0].isLetter() || !code[1].isLetter()) return ""
        val first = Character.codePointAt(code, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(code, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }
}

data class CalendarHolidayEvent(
    val dayOfMonth: Int,
    val title: String,
    val isPoyaDay: Boolean,
    val isObservance: Boolean = false,
)

data class CalendarSyncResult(
    val countryCode: String,
    val countryName: String,
    val monthKey: String,
    val sourceCalendarId: String,
    val events: List<CalendarHolidayEvent>,
    val syncedAtMillis: Long,
)

object CalendarEventStorageCodec {
    fun encode(events: List<CalendarHolidayEvent>): String {
        if (events.isEmpty()) return ""
        return events.joinToString("\n") { ev ->
            val safeTitle = ev.title.replace("|", "/").replace("\n", " ").trim()
            "${ev.dayOfMonth}|${if (ev.isPoyaDay) 1 else 0}|${if (ev.isObservance) 1 else 0}|$safeTitle"
        }
    }

    fun decode(raw: String?): List<CalendarHolidayEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|", limit = 4)
                if (parts.size < 4) return@mapNotNull null
                val day = parts[0].toIntOrNull()?.takeIf { it in 1..31 } ?: return@mapNotNull null
                val isPoya = parts[1] == "1"
                val isObs = parts[2] == "1"
                val title = parts[3].trim()
                if (title.isEmpty()) return@mapNotNull null
                CalendarHolidayEvent(
                    dayOfMonth = day,
                    title = title,
                    isPoyaDay = isPoya,
                    isObservance = isObs,
                )
            }
            .sortedBy { it.dayOfMonth }
            .toList()
    }
}

object GoogleCalendarIcsParser {
    private val DATE_DIGITS_REGEX = Regex("""(\d{8})""")

    fun parseEventsForMonth(
        icsContent: String,
        monthKey: String,
        includeObservances: Boolean = false,
    ): List<CalendarHolidayEvent> {
        val parts = monthKey.split("-")
        val targetYear = parts.getOrNull(0)?.toIntOrNull() ?: return emptyList()
        val targetMonth = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 } ?: return emptyList()

        // RFC 5545 line unfolding (CRLF or LF followed by space/tab)
        val unfolded = icsContent
            .replace("\r\n ", "")
            .replace("\r\n\t", "")
            .replace("\n ", "")
            .replace("\n\t", "")

        val lines = unfolded.lines()
        val collected = linkedMapOf<Int, CalendarHolidayEvent>()

        var inEvent = false
        var dtStartRaw: String? = null
        var dtEndRaw: String? = null
        var summaryRaw = ""
        var descriptionRaw = ""

        fun commitEvent() {
            val startCal = parseDateDigits(dtStartRaw) ?: return
            val title = unescapeIcsText(summaryRaw).trim()
            if (title.isEmpty()) return
            val desc = unescapeIcsText(descriptionRaw).trim()

            val isPoya = title.contains("poya", ignoreCase = true) ||
                desc.contains("poya", ignoreCase = true)
            val hasOfficialKeyword = desc.contains("public", ignoreCase = true) ||
                desc.contains("bank", ignoreCase = true) ||
                desc.contains("national", ignoreCase = true) ||
                desc.contains("mercantile", ignoreCase = true) ||
                desc.contains("federal", ignoreCase = true) ||
                desc.contains("statutory", ignoreCase = true) ||
                desc.contains("gazetted", ignoreCase = true)
            val isPureObservance = desc.contains("observance", ignoreCase = true) &&
                !hasOfficialKeyword &&
                !isPoya

            if (!includeObservances && isPureObservance) return

            val endCal = parseDateDigits(dtEndRaw)
            val daySpan = if (endCal != null && endCal.timeInMillis > startCal.timeInMillis) {
                val rawDays = ((endCal.timeInMillis - startCal.timeInMillis) / 86_400_000L).toInt()
                // In iCalendar VALUE=DATE, DTEND is exclusive; date-only 1-day event has diff=1.
                rawDays.coerceIn(1, 14)
            } else {
                1
            }

            val cursor = startCal.clone() as Calendar
            for (offset in 0 until daySpan) {
                if (offset > 0) cursor.add(Calendar.DAY_OF_MONTH, 1)
                val evYear = cursor.get(Calendar.YEAR)
                val evMonth = cursor.get(Calendar.MONTH) + 1
                if (evYear == targetYear && evMonth == targetMonth) {
                    val dom = cursor.get(Calendar.DAY_OF_MONTH)
                    val existing = collected[dom]
                    collected[dom] = if (existing == null) {
                        CalendarHolidayEvent(
                            dayOfMonth = dom,
                            title = title,
                            isPoyaDay = isPoya,
                            isObservance = isPureObservance,
                        )
                    } else {
                        val combinedTitle = if (existing.title.contains(title, ignoreCase = true)) {
                            existing.title
                        } else {
                            "${existing.title} • $title"
                        }
                        existing.copy(
                            title = combinedTitle,
                            isPoyaDay = existing.isPoyaDay || isPoya,
                            isObservance = existing.isObservance && isPureObservance,
                        )
                    }
                }
            }
        }

        for (rawLine in lines) {
            val line = rawLine.trimEnd('\r')
            when {
                line == "BEGIN:VEVENT" -> {
                    inEvent = true
                    dtStartRaw = null
                    dtEndRaw = null
                    summaryRaw = ""
                    descriptionRaw = ""
                }

                line == "END:VEVENT" -> {
                    if (inEvent) {
                        commitEvent()
                    }
                    inEvent = false
                }

                inEvent -> {
                    val colonIdx = line.indexOf(':')
                    if (colonIdx > 0) {
                        val propPart = line.substring(0, colonIdx)
                        val valuePart = line.substring(colonIdx + 1)
                        val propName = propPart.substringBefore(';').uppercase(Locale.US)
                        when (propName) {
                            "DTSTART" -> dtStartRaw = valuePart
                            "DTEND" -> dtEndRaw = valuePart
                            "SUMMARY" -> summaryRaw = valuePart
                            "DESCRIPTION" -> descriptionRaw = valuePart
                        }
                    }
                }
            }
        }

        return collected.values.sortedBy { it.dayOfMonth }
    }

    private fun parseDateDigits(raw: String?): Calendar? {
        if (raw.isNullOrBlank()) return null
        val match = DATE_DIGITS_REGEX.find(raw) ?: return null
        val digits = match.groupValues[1]
        val y = digits.substring(0, 4).toIntOrNull() ?: return null
        val m = digits.substring(4, 6).toIntOrNull() ?: return null
        val d = digits.substring(6, 8).toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun unescapeIcsText(raw: String): String {
        return raw
            .replace("\\n", " ")
            .replace("\\N", " ")
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\\\", "\\")
    }
}

open class GoogleCalendarSyncService {
    open suspend fun fetchHolidaysForMonth(
        country: ResidenceCountryOption,
        monthKey: String,
        includeObservances: Boolean = false,
    ): Result<CalendarSyncResult> = withContext(Dispatchers.IO) {
        val candidateIds = country.candidateCalendarIds()
        var lastError: Throwable? = null

        for (calendarId in candidateIds) {
            try {
                val encodedId = URLEncoder.encode(calendarId, "UTF-8")
                val feedUrl = "https://calendar.google.com/calendar/ical/$encodedId/public/basic.ics"
                val icsText = downloadIcsFeed(feedUrl)
                if (icsText != null && icsText.contains("BEGIN:VCALENDAR")) {
                    val events = GoogleCalendarIcsParser.parseEventsForMonth(
                        icsContent = icsText,
                        monthKey = monthKey,
                        includeObservances = includeObservances,
                    )
                    return@withContext Result.success(
                        CalendarSyncResult(
                            countryCode = country.code,
                            countryName = country.name,
                            monthKey = monthKey,
                            sourceCalendarId = calendarId,
                            events = events,
                            syncedAtMillis = System.currentTimeMillis(),
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }

        Result.failure(
            IllegalStateException(
                lastError?.localizedMessage
                    ?: "Could not fetch Google Calendar holidays for ${country.name}. Check your internet connection or try another country."
            )
        )
    }

    private fun downloadIcsFeed(initialUrl: String): String? {
        var currentUrl = initialUrl
        repeat(4) {
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 15_000
                requestMethod = "GET"
                setRequestProperty("Accept", "text/calendar, text/plain, */*")
                setRequestProperty("User-Agent", "FolioAndroid/1.0")
            }
            try {
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location") ?: return null
                    currentUrl = URL(URL(currentUrl), location).toString()
                } else if (code == HttpURLConnection.HTTP_OK) {
                    BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                        return reader.readText()
                    }
                } else {
                    return null
                }
            } finally {
                connection.disconnect()
            }
        }
        return null
    }
}
