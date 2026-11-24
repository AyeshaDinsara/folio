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
    val countries: String = "",
    val subRegion: String = if (region == CurrencyRegion.ASIA) "Asia" else "Global",
    val displayLabel: String = "$code ($symbol)",
) {
    // Major Global Reserve & Common Currencies
    USD(
        "USD", "$", "US Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L),
        "United States, Ecuador, El Salvador, Timor-Leste, Marshall Islands, Micronesia, Palau, Panama, Puerto Rico", "Americas"
    ),
    EUR(
        "EUR", "€", "Euro", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L),
        "Austria, Belgium, Croatia, Cyprus, Estonia, Finland, France, Germany, Greece, Ireland, Italy, Latvia, Lithuania, Luxembourg, Malta, Netherlands, Portugal, Slovakia, Slovenia, Spain, Andorra, Kosovo, Monaco, Montenegro, San Marino, Vatican City", "Europe"
    ),
    GBP(
        "GBP", "£", "British Pound", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L),
        "United Kingdom, Guernsey, Isle of Man, Jersey", "Europe"
    ),

    // Asian Quick-Switch Currencies (kept in CurrencyRegion.ASIA)
    INR("INR", "₹", "Indian Rupee", CurrencyRegion.ASIA, 2, listOf(2000L, 5000L, 10000L, 25000L), "India, Bhutan", "Asia"),
    JPY("JPY", "¥", "Japanese Yen", CurrencyRegion.ASIA, 0, listOf(10000L, 25000L, 50000L, 100000L), "Japan", "Asia"),
    CNY("CNY", "¥", "Chinese Yuan", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L), "China", "Asia"),
    KRW("KRW", "₩", "South Korean Won", CurrencyRegion.ASIA, 0, listOf(100000L, 250000L, 500000L, 1000000L), "South Korea", "Asia"),
    SGD("SGD", "S$", "Singapore Dollar", CurrencyRegion.ASIA, 2, listOf(100L, 250L, 500L, 1000L), "Singapore, Brunei", "Asia"),
    HKD("HKD", "HK$", "Hong Kong Dollar", CurrencyRegion.ASIA, 2, listOf(1000L, 2500L, 5000L, 10000L), "Hong Kong", "Asia"),
    TWD("TWD", "NT$", "New Taiwan Dollar", CurrencyRegion.ASIA, 2, listOf(3000L, 6000L, 15000L, 30000L), "Taiwan", "Asia"),
    AED("AED", "د.إ", "UAE Dirham", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L), "United Arab Emirates", "Middle East"),
    SAR("SAR", "﷼", "Saudi Riyal", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L), "Saudi Arabia", "Middle East"),
    QAR("QAR", "QR", "Qatari Riyal", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L), "Qatar", "Middle East"),
    THB("THB", "฿", "Thai Baht", CurrencyRegion.ASIA, 2, listOf(3000L, 7500L, 15000L, 30000L), "Thailand", "Asia"),
    MYR("MYR", "RM", "Malaysian Ringgit", CurrencyRegion.ASIA, 2, listOf(500L, 1000L, 2500L, 5000L), "Malaysia", "Asia"),
    IDR("IDR", "Rp", "Indonesian Rupiah", CurrencyRegion.ASIA, 2, listOf(500000L, 1000000L, 2500000L, 5000000L), "Indonesia", "Asia"),
    PHP("PHP", "₱", "Philippine Peso", CurrencyRegion.ASIA, 2, listOf(2500L, 5000L, 15000L, 30000L), "Philippines", "Asia"),
    VND("VND", "₫", "Vietnamese Dong", CurrencyRegion.ASIA, 0, listOf(1000000L, 2500000L, 5000000L, 10000000L), "Vietnam", "Asia"),
    PKR("PKR", "₨", "Pakistani Rupee", CurrencyRegion.ASIA, 2, listOf(5000L, 15000L, 30000L, 75000L), "Pakistan", "Asia"),
    BDT("BDT", "৳", "Bangladeshi Taka", CurrencyRegion.ASIA, 2, listOf(3000L, 7500L, 15000L, 30000L), "Bangladesh", "Asia"),
    LKR("LKR", "Rs", "Sri Lankan Rupee", CurrencyRegion.ASIA, 2, listOf(5000L, 15000L, 30000L, 75000L), "Sri Lanka", "Asia"),
    NPR("NPR", "रू", "Nepalese Rupee", CurrencyRegion.ASIA, 2, listOf(3000L, 7500L, 15000L, 30000L), "Nepal", "Asia"),

    // All World Currencies (ISO-4217 A–Z)
    AFN("AFN", "؋", "Afghan Afghani", CurrencyRegion.GLOBAL, 2, listOf(2000L, 5000L, 10000L, 25000L), "Afghanistan", "Asia"),
    ALL("ALL", "Lek", "Albanian Lek", CurrencyRegion.GLOBAL, 2, listOf(5000L, 15000L, 30000L, 75000L), "Albania", "Europe"),
    AMD("AMD", "֏", "Armenian Dram", CurrencyRegion.GLOBAL, 2, listOf(20000L, 50000L, 100000L, 250000L), "Armenia", "Asia"),
    ANG("ANG", "ƒ", "Netherlands Antillean Guilder", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Curaçao, Sint Maarten", "Americas"),
    AOA("AOA", "Kz", "Angolan Kwanza", CurrencyRegion.GLOBAL, 2, listOf(25000L, 50000L, 100000L, 250000L), "Angola", "Africa"),
    ARS("ARS", "AR$", "Argentine Peso", CurrencyRegion.GLOBAL, 2, listOf(25000L, 50000L, 100000L, 250000L), "Argentina", "Americas"),
    AUD("AUD", "A$", "Australian Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Australia, Kiribati, Nauru, Tuvalu", "Oceania"),
    AWG("AWG", "ƒ", "Aruban Florin", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Aruba", "Americas"),
    AZN("AZN", "₼", "Azerbaijani Manat", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Azerbaijan", "Asia"),
    BAM("BAM", "KM", "Bosnia-Herzegovina Convertible Mark", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Bosnia and Herzegovina", "Europe"),
    BBD("BBD", "Bds$", "Barbadian Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Barbados", "Americas"),
    BGN("BGN", "лв", "Bulgarian Lev", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Bulgaria", "Europe"),
    BHD("BHD", "BD", "Bahraini Dinar", CurrencyRegion.GLOBAL, 2, listOf(50L, 100L, 250L, 500L), "Bahrain", "Middle East"),
    BIF("BIF", "FBu", "Burundian Franc", CurrencyRegion.GLOBAL, 0, listOf(50000L, 100000L, 250000L, 500000L), "Burundi", "Africa"),
    BMD("BMD", "BD$", "Bermudian Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Bermuda", "Americas"),
    BND("BND", "B$", "Brunei Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Brunei", "Asia"),
    BOB("BOB", "Bs", "Bolivian Boliviano", CurrencyRegion.GLOBAL, 2, listOf(500L, 1000L, 2500L, 5000L), "Bolivia", "Americas"),
    BRL("BRL", "R$", "Brazilian Real", CurrencyRegion.GLOBAL, 2, listOf(250L, 500L, 1000L, 2500L), "Brazil", "Americas"),
    BSD("BSD", "B$", "Bahamian Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Bahamas", "Americas"),
    BTN("BTN", "Nu.", "Bhutanese Ngultrum", CurrencyRegion.GLOBAL, 2, listOf(2000L, 5000L, 10000L, 25000L), "Bhutan", "Asia"),
    BWP("BWP", "P", "Botswana Pula", CurrencyRegion.GLOBAL, 2, listOf(500L, 1000L, 2500L, 5000L), "Botswana", "Africa"),
    BYN("BYN", "Br", "Belarusian Ruble", CurrencyRegion.GLOBAL, 2, listOf(250L, 500L, 1000L, 2500L), "Belarus", "Europe"),
    BZD("BZD", "BZ$", "Belize Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Belize", "Americas"),
    CAD("CAD", "C$", "Canadian Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Canada", "Americas"),
    CDF("CDF", "FC", "Congolese Franc", CurrencyRegion.GLOBAL, 2, listOf(50000L, 100000L, 250000L, 500000L), "DR Congo (Democratic Republic of the Congo)", "Africa"),
    CHF("CHF", "CHF", "Swiss Franc", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Switzerland, Liechtenstein", "Europe"),
    CLP("CLP", "CLP$", "Chilean Peso", CurrencyRegion.GLOBAL, 0, listOf(25000L, 50000L, 100000L, 250000L), "Chile", "Americas"),
    COP("COP", "COL$", "Colombian Peso", CurrencyRegion.GLOBAL, 2, listOf(100000L, 250000L, 500000L, 1000000L), "Colombia", "Americas"),
    CRC("CRC", "₡", "Costa Rican Colón", CurrencyRegion.GLOBAL, 2, listOf(25000L, 50000L, 100000L, 250000L), "Costa Rica", "Americas"),
    CUP("CUP", "₱", "Cuban Peso", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Cuba", "Americas"),
    CVE("CVE", "Esc", "Cape Verdean Escudo", CurrencyRegion.GLOBAL, 2, listOf(5000L, 10000L, 25000L, 50000L), "Cabo Verde (Cape Verde)", "Africa"),
    CZK("CZK", "Kč", "Czech Koruna", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Czechia (Czech Republic)", "Europe"),
    DJF("DJF", "Fdj", "Djiboutian Franc", CurrencyRegion.GLOBAL, 0, listOf(10000L, 25000L, 50000L, 100000L), "Djibouti", "Africa"),
    DKK("DKK", "kr", "Danish Krone", CurrencyRegion.GLOBAL, 2, listOf(500L, 1000L, 2500L, 5000L), "Denmark, Faroe Islands, Greenland", "Europe"),
    DOP("DOP", "RD$", "Dominican Peso", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Dominican Republic", "Americas"),
    DZD("DZD", "DA", "Algerian Dinar", CurrencyRegion.GLOBAL, 2, listOf(5000L, 15000L, 30000L, 75000L), "Algeria", "Africa"),
    EGP("EGP", "E£", "Egyptian Pound", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Egypt", "Africa"),
    ERN("ERN", "Nfk", "Eritrean Nakfa", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Eritrea", "Africa"),
    ETB("ETB", "Br", "Ethiopian Birr", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Ethiopia", "Africa"),
    FJD("FJD", "FJ$", "Fijian Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Fiji", "Oceania"),
    FKP("FKP", "FK£", "Falkland Islands Pound", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Falkland Islands", "Americas"),
    GEL("GEL", "₾", "Georgian Lari", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Georgia", "Europe"),
    GHS("GHS", "₵", "Ghanaian Cedi", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Ghana", "Africa"),
    GIP("GIP", "£", "Gibraltar Pound", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Gibraltar", "Europe"),
    GMD("GMD", "D", "Gambian Dalasi", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Gambia", "Africa"),
    GNF("GNF", "FG", "Guinean Franc", CurrencyRegion.GLOBAL, 0, listOf(250000L, 500000L, 1000000L, 2500000L), "Guinea", "Africa"),
    GTQ("GTQ", "Q", "Guatemalan Quetzal", CurrencyRegion.GLOBAL, 2, listOf(500L, 1000L, 2500L, 5000L), "Guatemala", "Americas"),
    GYD("GYD", "G$", "Guyanese Dollar", CurrencyRegion.GLOBAL, 2, listOf(10000L, 25000L, 50000L, 100000L), "Guyana", "Americas"),
    HNL("HNL", "L", "Honduran Lempira", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Honduras", "Americas"),
    HTG("HTG", "G", "Haitian Gourde", CurrencyRegion.GLOBAL, 2, listOf(5000L, 15000L, 30000L, 75000L), "Haiti", "Americas"),
    HUF("HUF", "Ft", "Hungarian Forint", CurrencyRegion.GLOBAL, 2, listOf(15000L, 30000L, 75000L, 150000L), "Hungary", "Europe"),
    ILS("ILS", "₪", "Israeli New Shekel", CurrencyRegion.GLOBAL, 2, listOf(250L, 500L, 1000L, 2500L), "Israel, Palestine", "Middle East"),
    IQD("IQD", "ع.د", "Iraqi Dinar", CurrencyRegion.GLOBAL, 2, listOf(50000L, 100000L, 250000L, 500000L), "Iraq", "Middle East"),
    IRR("IRR", "﷼", "Iranian Rial", CurrencyRegion.GLOBAL, 2, listOf(1000000L, 2500000L, 5000000L, 10000000L), "Iran", "Middle East"),
    ISK("ISK", "kr", "Icelandic Króna", CurrencyRegion.GLOBAL, 0, listOf(10000L, 25000L, 50000L, 100000L), "Iceland", "Europe"),
    JMD("JMD", "J$", "Jamaican Dollar", CurrencyRegion.GLOBAL, 2, listOf(5000L, 15000L, 30000L, 75000L), "Jamaica", "Americas"),
    JOD("JOD", "JD", "Jordanian Dinar", CurrencyRegion.GLOBAL, 2, listOf(50L, 150L, 300L, 750L), "Jordan", "Middle East"),
    KES("KES", "KSh", "Kenyan Shilling", CurrencyRegion.GLOBAL, 2, listOf(5000L, 15000L, 30000L, 75000L), "Kenya", "Africa"),
    KGS("KGS", "с", "Kyrgyzstani Som", CurrencyRegion.GLOBAL, 2, listOf(3000L, 7500L, 15000L, 30000L), "Kyrgyzstan", "Asia"),
    KHR("KHR", "៛", "Cambodian Riel", CurrencyRegion.GLOBAL, 2, listOf(100000L, 250000L, 500000L, 1000000L), "Cambodia", "Asia"),
    KMF("KMF", "CF", "Comorian Franc", CurrencyRegion.GLOBAL, 0, listOf(25000L, 50000L, 100000L, 250000L), "Comoros", "Africa"),
    KPW("KPW", "₩", "North Korean Won", CurrencyRegion.GLOBAL, 2, listOf(5000L, 15000L, 30000L, 75000L), "North Korea", "Asia"),
    KWD("KWD", "KD", "Kuwaiti Dinar", CurrencyRegion.GLOBAL, 2, listOf(25L, 75L, 150L, 300L), "Kuwait", "Middle East"),
    KYD("KYD", "CI$", "Cayman Islands Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Cayman Islands", "Americas"),
    KZT("KZT", "₸", "Kazakhstani Tenge", CurrencyRegion.GLOBAL, 2, listOf(15000L, 30000L, 75000L, 150000L), "Kazakhstan", "Asia"),
    LAK("LAK", "₭", "Lao Kip", CurrencyRegion.GLOBAL, 2, listOf(500000L, 1000000L, 2500000L, 5000000L), "Laos", "Asia"),
    LBP("LBP", "L£", "Lebanese Pound", CurrencyRegion.GLOBAL, 2, listOf(1000000L, 2500000L, 5000000L, 10000000L), "Lebanon", "Middle East"),
    LRD("LRD", "L$", "Liberian Dollar", CurrencyRegion.GLOBAL, 2, listOf(5000L, 15000L, 30000L, 75000L), "Liberia", "Africa"),
    LSL("LSL", "L", "Lesotho Loti", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Lesotho", "Africa"),
    LYD("LYD", "LD", "Libyan Dinar", CurrencyRegion.GLOBAL, 2, listOf(250L, 500L, 1000L, 2500L), "Libya", "Africa"),
    MAD("MAD", "MAD", "Moroccan Dirham", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Morocco, Western Sahara", "Africa"),
    MDL("MDL", "L", "Moldovan Leu", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Moldova", "Europe"),
    MGA("MGA", "Ar", "Malagasy Ariary", CurrencyRegion.GLOBAL, 2, listOf(100000L, 250000L, 500000L, 1000000L), "Madagascar", "Africa"),
    MKD("MKD", "ден", "Macedonian Denar", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "North Macedonia", "Europe"),
    MMK("MMK", "K", "Myanmar Kyat", CurrencyRegion.GLOBAL, 2, listOf(50000L, 150000L, 300000L, 750000L), "Myanmar (Burma)", "Asia"),
    MNT("MNT", "₮", "Mongolian Tögrög", CurrencyRegion.GLOBAL, 2, listOf(100000L, 250000L, 500000L, 1000000L), "Mongolia", "Asia"),
    MOP("MOP", "MOP$", "Macanese Pataca", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Macau", "Asia"),
    MRU("MRU", "UM", "Mauritanian Ouguiya", CurrencyRegion.GLOBAL, 2, listOf(2000L, 5000L, 10000L, 25000L), "Mauritania", "Africa"),
    MUR("MUR", "Rs", "Mauritian Rupee", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Mauritius", "Africa"),
    MVR("MVR", "Rf", "Maldivian Rufiyaa", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Maldives", "Asia"),
    MWK("MWK", "MK", "Malawian Kwacha", CurrencyRegion.GLOBAL, 2, listOf(50000L, 100000L, 250000L, 500000L), "Malawi", "Africa"),
    MXN("MXN", "MX$", "Mexican Peso", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Mexico", "Americas"),
    MZN("MZN", "MT", "Mozambican Metical", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Mozambique", "Africa"),
    NAD("NAD", "N$", "Namibian Dollar", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Namibia", "Africa"),
    NGN("NGN", "₦", "Nigerian Naira", CurrencyRegion.GLOBAL, 2, listOf(50000L, 100000L, 250000L, 500000L), "Nigeria", "Africa"),
    NIO("NIO", "C$", "Nicaraguan Córdoba", CurrencyRegion.GLOBAL, 2, listOf(2000L, 5000L, 10000L, 25000L), "Nicaragua", "Americas"),
    NOK("NOK", "kr", "Norwegian Krone", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Norway", "Europe"),
    NZD("NZD", "NZ$", "New Zealand Dollar", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "New Zealand, Cook Islands, Niue, Tokelau", "Oceania"),
    OMR("OMR", "OMR", "Omani Rial", CurrencyRegion.GLOBAL, 2, listOf(25L, 75L, 150L, 300L), "Oman", "Middle East"),
    PAB("PAB", "B/.", "Panamanian Balboa", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Panama", "Americas"),
    PEN("PEN", "S/", "Peruvian Sol", CurrencyRegion.GLOBAL, 2, listOf(250L, 500L, 1000L, 2500L), "Peru", "Americas"),
    PGK("PGK", "K", "Papua New Guinean Kina", CurrencyRegion.GLOBAL, 2, listOf(250L, 500L, 1000L, 2500L), "Papua New Guinea", "Oceania"),
    PLN("PLN", "zł", "Polish Złoty", CurrencyRegion.GLOBAL, 2, listOf(250L, 500L, 1000L, 2500L), "Poland", "Europe"),
    PYG("PYG", "₲", "Paraguayan Guaraní", CurrencyRegion.GLOBAL, 0, listOf(250000L, 500000L, 1000000L, 2500000L), "Paraguay", "Americas"),
    RON("RON", "lei", "Romanian Leu", CurrencyRegion.GLOBAL, 2, listOf(250L, 500L, 1000L, 2500L), "Romania", "Europe"),
    RSD("RSD", "RSD", "Serbian Dinar", CurrencyRegion.GLOBAL, 2, listOf(5000L, 15000L, 30000L, 75000L), "Serbia", "Europe"),
    RUB("RUB", "₽", "Russian Ruble", CurrencyRegion.GLOBAL, 2, listOf(5000L, 15000L, 30000L, 75000L), "Russia", "Europe"),
    RWF("RWF", "FRw", "Rwandan Franc", CurrencyRegion.GLOBAL, 0, listOf(50000L, 100000L, 250000L, 500000L), "Rwanda", "Africa"),
    SBD("SBD", "SI$", "Solomon Islands Dollar", CurrencyRegion.GLOBAL, 2, listOf(500L, 1000L, 2500L, 5000L), "Solomon Islands", "Oceania"),
    SCR("SCR", "SR", "Seychellois Rupee", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Seychelles", "Africa"),
    SDG("SDG", "SDG", "Sudanese Pound", CurrencyRegion.GLOBAL, 2, listOf(25000L, 50000L, 100000L, 250000L), "Sudan", "Africa"),
    SEK("SEK", "kr", "Swedish Krona", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Sweden", "Europe"),
    SHP("SHP", "£", "Saint Helena Pound", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Saint Helena, Ascension Island", "Africa"),
    SLE("SLE", "Le", "Sierra Leonean Leone", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Sierra Leone", "Africa"),
    SOS("SOS", "Sh", "Somali Shilling", CurrencyRegion.GLOBAL, 2, listOf(25000L, 50000L, 100000L, 250000L), "Somalia", "Africa"),
    SRD("SRD", "Sr$", "Surinamese Dollar", CurrencyRegion.GLOBAL, 2, listOf(2000L, 5000L, 10000L, 25000L), "Suriname", "Americas"),
    SSP("SSP", "SS£", "South Sudanese Pound", CurrencyRegion.GLOBAL, 2, listOf(50000L, 100000L, 250000L, 500000L), "South Sudan", "Africa"),
    STN("STN", "Db", "São Tomé and Príncipe Dobra", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "São Tomé and Príncipe", "Africa"),
    SYP("SYP", "S£", "Syrian Pound", CurrencyRegion.GLOBAL, 2, listOf(250000L, 500000L, 1000000L, 2500000L), "Syria", "Middle East"),
    SZL("SZL", "L", "Eswatini Lilangeni", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Eswatini", "Africa"),
    TJS("TJS", "SM", "Tajikistani Somoni", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Tajikistan", "Asia"),
    TMT("TMT", "m", "Turkmenistani Manat", CurrencyRegion.GLOBAL, 2, listOf(250L, 500L, 1000L, 2500L), "Turkmenistan", "Asia"),
    TND("TND", "DT", "Tunisian Dinar", CurrencyRegion.GLOBAL, 2, listOf(200L, 500L, 1000L, 2500L), "Tunisia", "Africa"),
    TOP("TOP", "T$", "Tongan Paʻanga", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Tonga", "Oceania"),
    TRY("TRY", "₺", "Turkish Lira", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Turkey (Türkiye)", "Europe"),
    TTD("TTD", "TT$", "Trinidad and Tobago Dollar", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Trinidad and Tobago", "Americas"),
    TZS("TZS", "TSh", "Tanzanian Shilling", CurrencyRegion.GLOBAL, 2, listOf(100000L, 250000L, 500000L, 1000000L), "Tanzania", "Africa"),
    UAH("UAH", "₴", "Ukrainian Hryvnia", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Ukraine", "Europe"),
    UGX("UGX", "USh", "Ugandan Shilling", CurrencyRegion.GLOBAL, 0, listOf(150000L, 300000L, 750000L, 1500000L), "Uganda", "Africa"),
    UYU("UYU", "\$U", "Uruguayan Peso", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Uruguay", "Americas"),
    UZS("UZS", "soʻm", "Uzbekistani Som", CurrencyRegion.GLOBAL, 2, listOf(500000L, 1000000L, 2500000L, 5000000L), "Uzbekistan", "Asia"),
    VES("VES", "Bs.S", "Venezuelan Bolívar", CurrencyRegion.GLOBAL, 2, listOf(2500L, 5000L, 15000L, 30000L), "Venezuela", "Americas"),
    VUV("VUV", "VT", "Vanuatu Vatu", CurrencyRegion.GLOBAL, 0, listOf(5000L, 15000L, 30000L, 75000L), "Vanuatu", "Oceania"),
    WST("WST", "WS$", "Samoan Tālā", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L), "Samoa", "Oceania"),
    XAF(
        "XAF", "FCFA", "Central African CFA Franc", CurrencyRegion.GLOBAL, 0, listOf(25000L, 50000L, 100000L, 250000L),
        "Cameroon, Central African Republic, Chad, Republic of the Congo, Equatorial Guinea, Gabon", "Africa"
    ),
    XCD(
        "XCD", "EC$", "East Caribbean Dollar", CurrencyRegion.GLOBAL, 2, listOf(150L, 300L, 750L, 1500L),
        "Antigua and Barbuda, Dominica, Grenada, Saint Kitts and Nevis, Saint Lucia, Saint Vincent and the Grenadines", "Americas"
    ),
    XCG(
        "XCG", "Cg", "Caribbean Guilder", CurrencyRegion.GLOBAL, 2, listOf(100L, 250L, 500L, 1000L),
        "Curaçao, Sint Maarten", "Americas"
    ),
    XOF(
        "XOF", "CFA", "West African CFA Franc", CurrencyRegion.GLOBAL, 0, listOf(25000L, 50000L, 100000L, 250000L),
        "Benin, Burkina Faso, Côte d'Ivoire (Ivory Coast), Guinea-Bissau, Mali, Niger, Senegal, Togo", "Africa"
    ),
    XPF(
        "XPF", "CFP", "CFP Franc", CurrencyRegion.GLOBAL, 0, listOf(5000L, 15000L, 30000L, 75000L),
        "French Polynesia, New Caledonia, Wallis and Futuna", "Oceania"
    ),
    YER("YER", "﷼", "Yemeni Rial", CurrencyRegion.GLOBAL, 2, listOf(10000L, 25000L, 50000L, 100000L), "Yemen", "Middle East"),
    ZAR("ZAR", "R", "South African Rand", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "South Africa, Eswatini, Lesotho, Namibia", "Africa"),
    ZMW("ZMW", "ZK", "Zambian Kwacha", CurrencyRegion.GLOBAL, 2, listOf(1000L, 2500L, 5000L, 10000L), "Zambia", "Africa"),
    ZWG("ZWG", "ZiG", "Zimbabwe Gold", CurrencyRegion.GLOBAL, 2, listOf(500L, 1500L, 3000L, 7500L), "Zimbabwe", "Africa");

    val samplePlaceholder: String
        get() = if (fractionDigits == 0) "0" else "0.00"

    fun matchesQuery(query: String): Boolean {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return true
        return code.lowercase(Locale.ROOT).contains(q) ||
            currencyName.lowercase(Locale.ROOT).contains(q) ||
            symbol.lowercase(Locale.ROOT).contains(q) ||
            countries.lowercase(Locale.ROOT).contains(q) ||
            subRegion.lowercase(Locale.ROOT).contains(q)
    }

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

enum class PaymentMethod(
    val displayName: String,
    val shortLabel: String,
) {
    UNSPECIFIED("Cash / Other", "Cash"),
    CREDIT_CARD("Credit Card", "Credit Card"),
    DEBIT_CARD("Debit Card", "Debit Card"),
    BANK_TRANSFER("Bank Transfer", "Transfer"),
    SALARY("Salary Credit", "Salary");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod {
            if (raw.isNullOrBlank()) return UNSPECIFIED
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: UNSPECIFIED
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
    val paymentMethod: String = PaymentMethod.UNSPECIFIED.name,
    val cardLast4: String? = null,
    val expenseDateMillis: Long = 0L,
    val monthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ExpenseCategory
        get() = ExpenseCategory.fromRaw(category)

    val paymentMethodEnum: PaymentMethod
        get() = PaymentMethod.fromRaw(paymentMethod)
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
    val residenceCountryCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val currencyEnum: CurrencyOption
        get() = CurrencyOption.fromCode(currencyCode)
}

@Keep
@IgnoreExtraProperties
data class SalaryPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planScope: String = PERMANENT_SCOPE,
    val salaryCents: Long = 0L,
    val savingsGoalCents: Long = 0L,
    val permanent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val PERMANENT_SCOPE = "permanent"
    }
}

data class SalaryCashflowSummary(
    val activePlan: SalaryPlan,
    val hasPermanentPlan: Boolean,
    val hasMonthOverride: Boolean,
    val salaryCents: Long,
    val savingsGoalCents: Long,
    val spendableAllowanceCents: Long,
    val spentCents: Long,
    val remainingToSpendCents: Long,
    val projectedSavingsCents: Long,
    val percentOfAllowanceSpent: Int,
    val isDippingIntoSavings: Boolean,
)

object SalaryCashflowCalculator {
    fun resolvePlanForMonth(
        plans: List<SalaryPlan>,
        monthKey: String,
    ): SalaryPlan? {
        val monthOverride = plans.firstOrNull { it.planScope == monthKey || it.id == monthKey }
        if (monthOverride != null) return monthOverride
        return plans.firstOrNull { it.planScope == SalaryPlan.PERMANENT_SCOPE || it.id == SalaryPlan.PERMANENT_SCOPE || it.permanent }
    }

    fun calculate(
        plans: List<SalaryPlan>,
        monthKey: String,
        spentCents: Long,
    ): SalaryCashflowSummary? {
        val activePlan = resolvePlanForMonth(plans, monthKey) ?: return null
        val salary = activePlan.salaryCents.coerceAtLeast(1L)
        val savingsGoal = activePlan.savingsGoalCents.coerceIn(0L, salary)
        val allowance = (salary - savingsGoal).coerceAtLeast(0L)
        val remainingToSpend = allowance - spentCents
        val projectedSavings = (salary - spentCents).coerceAtLeast(0L)
        val percentSpent = if (allowance > 0L) {
            ((spentCents * 100.0) / allowance).toInt()
        } else if (spentCents > 0L) {
            100
        } else {
            0
        }
        val hasPermanent = plans.any { it.planScope == SalaryPlan.PERMANENT_SCOPE || it.id == SalaryPlan.PERMANENT_SCOPE || it.permanent }
        val hasOverride = plans.any { it.planScope == monthKey || it.id == monthKey }
        val dippingIntoSavings = savingsGoal > 0L && spentCents > allowance

        return SalaryCashflowSummary(
            activePlan = activePlan,
            hasPermanentPlan = hasPermanent,
            hasMonthOverride = hasOverride,
            salaryCents = salary,
            savingsGoalCents = savingsGoal,
            spendableAllowanceCents = allowance,
            spentCents = spentCents,
            remainingToSpendCents = remainingToSpend,
            projectedSavingsCents = projectedSavings,
            percentOfAllowanceSpent = percentSpent,
            isDippingIntoSavings = dippingIntoSavings,
        )
    }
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
            lastChar == '.' ||
            currency == CurrencyOption.AED ||
            currency == CurrencyOption.SAR ||
            currency == CurrencyOption.NPR ||
            currency == CurrencyOption.AFN ||
            currency == CurrencyOption.IQD ||
            currency == CurrencyOption.IRR ||
            currency == CurrencyOption.YER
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

    fun parseOptionalNonNegativeAmountToCents(raw: String, currency: CurrencyOption = CurrencyOption.USD): Long? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return 0L
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed < 0.0 || parsed > 100_000_000_000.0) return null
        val cents = if (currency.fractionDigits == 0) {
            parsed.roundToLong() * 100L
        } else {
            (parsed * 100.0).roundToLong()
        }
        return if (cents in 0L..10_000_000_000_000L) cents else null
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
