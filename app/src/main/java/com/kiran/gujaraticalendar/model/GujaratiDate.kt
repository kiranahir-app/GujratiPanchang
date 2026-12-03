package com.kiran.gujaraticalendar.model

data class GujaratiDate(
    val gregorianDate: String,
    val gujaratiMonth: String,
    val paksha: String,
    val tithi: String,
    val vikramSamvat: String,
    val festival: String? = null
)
