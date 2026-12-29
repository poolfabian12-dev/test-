package com.example.data

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

data class CountryCurrency(
    val countryCode: String,
    val countryName: String,
    val flagEmoji: String,
    val currencyCode: String,
    val symbol: String,
    val usdRate: Double,
    val decimals: Int = 2
) {
    fun convertedAmount(usdPrice: Double): Double = usdPrice * usdRate

    fun formatLocalPrice(usdPrice: Double = GameEconomy.VIP_MONTHLY_USD): String {
        val raw = convertedAmount(usdPrice)
        return if (decimals == 0) {
            val rounded = ((raw / 10.0).roundToLong() * 10L).coerceAtLeast(1L)
            val formatted = NumberFormat.getIntegerInstance(Locale.US).format(rounded)
            "$symbol $formatted"
        } else {
            val formatted = String.format(Locale.US, "%.2f", raw)
            "$symbol $formatted"
        }
    }
}

object CurrencyCatalog {
    /** Approximate reference exchange rates against USD (final charge in production uses Google Play Billing). */
    val supported: List<CountryCurrency> = listOf(
        CountryCurrency("PE", "Perú", "🇵🇪", "PEN", "S/", 3.76, 2),
        CountryCurrency("US", "Estados Unidos", "🇺🇸", "USD", "$", 1.00, 2),
        CountryCurrency("MX", "México", "🇲🇽", "MXN", "$", 20.15, 2),
        CountryCurrency("CO", "Colombia", "🇨🇴", "COP", "$", 4350.0, 0),
        CountryCurrency("CL", "Chile", "🇨🇱", "CLP", "$", 970.0, 0),
        CountryCurrency("AR", "Argentina", "🇦🇷", "ARS", "$", 1060.0, 0),
        CountryCurrency("ES", "España / Europa", "🇪🇸", "EUR", "€", 0.93, 2),
        CountryCurrency("BR", "Brasil", "🇧🇷", "BRL", "R$", 5.95, 2),
        CountryCurrency("EC", "Ecuador", "🇪🇨", "USD", "$", 1.00, 2),
        CountryCurrency("UY", "Uruguay", "🇺🇾", "UYU", "$", 42.0, 0),
        CountryCurrency("BO", "Bolivia", "🇧🇴", "BOB", "Bs", 6.91, 2),
        CountryCurrency("PY", "Paraguay", "🇵🇾", "PYG", "₲", 7850.0, 0),
        CountryCurrency("GT", "Guatemala", "🇬🇹", "GTQ", "Q", 7.72, 2),
        CountryCurrency("CR", "Costa Rica", "🇨🇷", "CRC", "₡", 512.0, 0),
        CountryCurrency("DO", "Rep. Dominicana", "🇩🇴", "DOP", "RD$", 60.8, 2),
        CountryCurrency("GB", "Reino Unido", "🇬🇧", "GBP", "£", 0.79, 2)
    )

    fun detectDefault(locale: Locale = Locale.getDefault()): CountryCurrency {
        val code = locale.country.uppercase(Locale.ROOT)
        return supported.firstOrNull { it.countryCode == code }
            ?: supported.firstOrNull { it.countryCode == "PE" && locale.language == "es" }
            ?: supported.first()
    }

    fun byCountryCode(code: String): CountryCurrency {
        return supported.firstOrNull { it.countryCode.equals(code, ignoreCase = true) }
            ?: detectDefault()
    }
}
