package com.kiran.gujaraticalendar.model

data class GujaratiDate(
    val gregorianDate: String,   // e.g., "03 Dec 2026"
    val gujaratiMonth: String,   // e.g., "કારતક" (Kartak)
    val paksha: String,          // e.g., "વદ" (Vad) or "સુદ" (Sud)
    val tithi: String,           // e.g., "નવમી" (Navmi)
    val vikramSamvat: String,    // e.g., "વિ.સં. ૨૦૮૩"
    val festival: String? = null // Optional holiday/ekadashi note
)
