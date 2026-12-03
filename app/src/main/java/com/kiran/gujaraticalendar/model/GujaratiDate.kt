package com.kiran.gujaraticalendar.model

data class ChoghadiyaSlot(
    val period: String,
    val name: String,
    val timeRange: String,
    val quality: String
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
