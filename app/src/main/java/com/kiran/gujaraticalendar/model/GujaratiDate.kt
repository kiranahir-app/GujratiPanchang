package com.kiran.gujaraticalendar.model

data class ChoghadiyaSlot(
    val period: String,     // "દિવસ" (Day) or "રાત્રિ" (Night)
    val name: String,       // e.g., "અમૃત", "શુભ", "લાભ"
    val timeRange: String,  // e.g., "06:58 AM - 08:22 AM"
    val quality: String     // "શુભ" (Good), "મધ્યમ" (Neutral), "અશુભ" (Avoid)
)

data class GujaratiDate(
    val gregorianDate: String,
    val gujaratiMonth: String,
    val paksha: String,
    val tithi: String,
    val vikramSamvat: String,
    val festival: String? = null,
    val sunriseTime: String = "",
    val sunsetTime: String = "",
    val choghadiyaList: List<ChoghadiyaSlot> = emptyList()
)
