package com.kiran.gujaraticalendar.util

import com.kiran.gujaraticalendar.model.ChoghadiyaSlot
import com.kiran.gujaraticalendar.model.GujaratiDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

object PanchangHelper {

    private const val DEFAULT_LAT = 22.3039
    private const val DEFAULT_LON = 70.8022
    private const val IST_OFFSET_HOURS = 5.5

    private val GUJARATI_MONTHS = listOf(
        "ચૈત્ર", "વૈશાખ", "જેઠ", "અષાઢ",
        "શ્રાવણ", "ભાદરવો", "આસો", "કારતક",
        "માગશર", "પોષ", "મહા", "ફાગણ"
    )

    private val TITHI_NAMES = listOf(
        "પડવો", "બીજ", "ત્રીજ", "ચોથ", "પાંચમ",
        "છઠ્ઠ", "સાતમ", "આઠમ", "નોમ", "દશમ",
        "અગિયારસ", "બારસ", "તેરસ", "ચૌદશ"
    )

    private val GUJARATI_DIGITS = charArrayOf('૦', '૧', '૨', '૩', '૪', '૫', '૬', '૭', '૮', '૯')

    private const val UDV = "ઉદ્વેગ"
    private const val CHL = "ચલ"
    private const val LAB = "લાભ"
    private const val AMR = "અમૃત"
    private const val KAL = "કાળ"
    private const val SHU = "શુભ"
    private const val ROG = "રોગ"

    private val DAY_CHOGHADIYA = mapOf(
        DayOfWeek.SUNDAY    to listOf(UDV, CHL, LAB, AMR, KAL, SHU, ROG, UDV),
        DayOfWeek.MONDAY    to listOf(AMR, KAL, SHU, ROG, UDV, CHL, LAB, AMR),
        DayOfWeek.TUESDAY   to listOf(ROG, UDV, CHL, LAB, AMR, KAL, SHU, ROG),
        DayOfWeek.WEDNESDAY to listOf(LAB, AMR, KAL, SHU, ROG, UDV, CHL, LAB),
        DayOfWeek.THURSDAY  to listOf(SHU, ROG, UDV, CHL, LAB, AMR, KAL, SHU),
        DayOfWeek.FRIDAY    to listOf(CHL, LAB, AMR, KAL, SHU, ROG, UDV, CHL),
        DayOfWeek.SATURDAY  to listOf(KAL, SHU, ROG, UDV, CHL, LAB, AMR, KAL)
    )

    private val NIGHT_CHOGHADIYA = mapOf(
        DayOfWeek.SUNDAY    to listOf(SHU, AMR, CHL, ROG, KAL, LAB, UDV, SHU),
        DayOfWeek.MONDAY    to listOf(CHL, ROG, KAL, LAB, UDV, SHU, AMR, CHL),
        DayOfWeek.TUESDAY   to listOf(KAL, LAB, UDV, SHU, AMR, CHL, ROG, KAL),
        DayOfWeek.WEDNESDAY to listOf(UDV, SHU, AMR, CHL, ROG, KAL, LAB, UDV),
        DayOfWeek.THURSDAY  to listOf(AMR, CHL, ROG, KAL, LAB, UDV, SHU, AMR),
        DayOfWeek.FRIDAY    to listOf(ROG, KAL, LAB, UDV, SHU, AMR, CHL, ROG),
        DayOfWeek.SATURDAY  to listOf(LAB, UDV, SHU, AMR, CHL, ROG, KAL, LAB)
    )

    fun getTodayGujaratiDate(): GujaratiDate = getGujaratiDate(LocalDate.now())

    fun getCurrentChoghadiya(
        now: LocalDateTime = LocalDateTime.now(),
        lat: Double = DEFAULT_LAT,
        lon: Double = DEFAULT_LON
    ): Pair<ChoghadiyaSlot, String> {
        val today = now.toLocalDate()
        val sunriseToday = (calculateSunEventUt(today, lat, lon, isSunrise = true) + IST_OFFSET_HOURS + 24.0) % 24.0
        val nowHours = now.hour + (now.minute / 60.0) + (now.second / 3600.0)

        val effectiveDate = if (nowHours < sunriseToday) today.minusDays(1) else today
        val data = getGujaratiDate(effectiveDate, lat, lon)

        val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
        for (slot in data.choghadiyaList) {
            val parts = slot.timeRange.split(" - ")
            if (parts.size == 2) {
                val startTime = LocalTime.parse(parts[0].trim(), formatter)
                val endTime = LocalTime.parse(parts[1].trim(), formatter)
                val currentTime = now.toLocalTime()

                val isInside = if (endTime.isAfter(startTime) || endTime == startTime) {
                    !currentTime.isBefore(startTime) && currentTime.isBefore(endTime)
                } else {
                    !currentTime.isBefore(startTime) || currentTime.isBefore(endTime)
                }

                if (isInside) {
                    return slot to parts[1].trim()
                }
            }
        }

        val fallback = data.choghadiyaList.first()
        return fallback to fallback.timeRange.substringAfter(" - ").trim()
    }

    fun getGujaratiDate(
        date: LocalDate,
        lat: Double = DEFAULT_LAT,
        lon: Double = DEFAULT_LON
    ): GujaratiDate {
        val sunriseUtHours = calculateSunEventUt(date, lat, lon, isSunrise = true)
        val sunsetUtHours = calculateSunEventUt(date, lat, lon, isSunrise = false)
        val nextSunriseUtHours = calculateSunEventUt(date.plusDays(1), lat, lon, isSunrise = true)

        val jdSunrise = toJulianDay(date.year, date.monthValue, date.dayOfMonth, sunriseUtHours)

        val sunLon = solarTropicalLongitude(jdSunrise)
        val moonLon = lunarTropicalLongitude(jdSunrise)
        val elongation = normalizeDeg(moonLon - sunLon)
        val tithiNumber = floor(elongation / 12.0).toInt() + 1

        val paksha = if (tithiNumber <= 15) "સુદ" else "વદ"
        val pakshaDay = if (tithiNumber <= 15) tithiNumber else tithiNumber - 15
        val tithiName = when (tithiNumber) {
            15 -> "પૂનમ"
            30 -> "અમાસ"
            else -> TITHI_NAMES[pakshaDay - 1]
        }

        val daysSinceNewMoon = elongation / 12.190749
        val jdPrevNewMoon = refineNewMoon(jdSunrise - daysSinceNewMoon)
        val jdNextNewMoon = refineNewMoon(jdPrevNewMoon + 29.530588)

        val sunSiderealPrev = normalizeDeg(solarTropicalLongitude(jdPrevNewMoon) - lahiriAyanamsa(jdPrevNewMoon))
        val sunSiderealNext = normalizeDeg(solarTropicalLongitude(jdNextNewMoon) - lahiriAyanamsa(jdNextNewMoon))

        val rashiPrev = floor(sunSiderealPrev / 30.0).toInt()
        val rashiNext = floor(sunSiderealNext / 30.0).toInt()

        val monthIndex = (rashiPrev + 1) % 12
        val isAdhik = (rashiPrev == rashiNext)
        val monthName = if (isAdhik) "અધિક ${GUJARATI_MONTHS[monthIndex]}" else GUJARATI_MONTHS[monthIndex]

        val vsYear = if (monthIndex >= 7 && date.monthValue >= 10) {
            date.year + 57
        } else {
            date.year + 56
        }

        val sunriseIst = (sunriseUtHours + IST_OFFSET_HOURS + 24.0) % 24.0
        val sunsetIst = (sunsetUtHours + IST_OFFSET_HOURS + 24.0) % 24.0
        val nextSunriseIst = (nextSunriseUtHours + IST_OFFSET_HOURS + 24.0) % 24.0

        val choghadiyaList = buildChoghadiyaList(date.dayOfWeek, sunriseIst, sunsetIst, nextSunriseIst)
        val festival = getGujaratiFestival(date, monthIndex, tithiNumber, isAdhik)

        val formattedEngDate = date.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))

        return GujaratiDate(
            gregorianDate = formattedEngDate,
            gujaratiMonth = monthName,
            paksha = paksha,
            tithi = tithiName,
            vikramSamvat = "વિ.સં. ${toGujaratiDigits(vsYear)}",
            festival = festival,
            sunriseTime = formatHoursTo12h(sunriseIst),
            sunsetTime = formatHoursTo12h(sunsetIst),
            choghadiyaList = choghadiyaList
        )
    }

    private fun getGujaratiFestival(
        date: LocalDate,
        monthIndex: Int,
        tithiNumber: Int,
        isAdhik: Boolean
    ): String? {
        val tags = mutableListOf<String>()

        when (date.monthValue to date.dayOfMonth) {
            1 to 14 -> tags.add("ઉત્તરાયણ (મકરસંક્રાંતિ)")
            1 to 15 -> tags.add("વાસી ઉત્તરાયણ")
            1 to 26 -> tags.add("પ્રજાસત્તાક દિન")
            5 to 1  -> tags.add("ગુજરાત સ્થાપના દિન")
            8 to 15 -> tags.add("સ્વાતંત્ર્ય દિન")
            10 to 2 -> tags.add("ગાંધી જયંતિ")
        }

        if (!isAdhik) {
            val lunarFestival = when (monthIndex to tithiNumber) {
                0 to 1 -> "ચેટીચાંદ / ગુડી પડવો"
                0 to 9 -> "રામ નવમી"
                0 to 15 -> "હનુમાન જયંતિ"
                1 to 3 -> "અખાત્રીજ (અક્ષય તૃતીયા)"
                2 to 11 -> "ભીમ અગિયારસ"
                3 to 2 -> "રથયાત્રા"
                3 to 11 -> "દેવપોઢી એકાદશી"
                3 to 15 -> "ગુરુ પૂર્ણિમા"
                4 to 5 -> "નાગ પાંચમ"
                4 to 15 -> "રક્ષાબંધન"
                4 to 22 -> "શીતળા સાતમ"
                4 to 23 -> "જન્માષ્ટમી"
                5 to 4 -> "ગણેશ ચતુર્થી"
                5 to 14 -> "અનંત ચૌદશ"
                6 to 1 -> "નવરાત્રી પ્રારંભ"
                6 to 8 -> "દુર્ગાષ્ટમી"
                6 to 10 -> "દશેરા (વિજયાદશમી)"
                6 to 15 -> "શરદ પૂનમ"
                6 to 28 -> "ધનતેરસ"
                6 to 29 -> "કાળી ચૌદશ"
                6 to 30 -> "દિવાળી"
                7 to 1 -> "બેસતું વર્ષ (નૂતન વર્ષ)"
                7 to 2 -> "ભાઈબીજ"
                7 to 5 -> "લાભ પાંચમ"
                7 to 11 -> "દેવઉઠી એકાદશી"
                7 to 15 -> "દેવ દિવાળી"
                10 to 5 -> "વસંત પંચમી"
                10 to 29 -> "મહા શિવરાત્રી"
                11 to 15 -> "હોળી"
                11 to 16 -> "ધૂળેટી"
                else -> null
            }
            if (lunarFestival != null) tags.add(lunarFestival)
        }

        if (tags.isEmpty()) {
            when (tithiNumber) {
                11, 26 -> tags.add("એકાદશી")
                15 -> tags.add("પૂનમ")
                30 -> tags.add("અમાસ")
                4, 19 -> tags.add("સંકષ્ટ / વિનાયક ચોથ")
            }
        }

        return if (tags.isEmpty()) null else tags.joinToString(" • ")
    }

    private fun buildChoghadiyaList(
        dayOfWeek: DayOfWeek,
        sunriseIst: Double,
        sunsetIst: Double,
        nextSunriseIst: Double
    ): List<ChoghadiyaSlot> {
        val result = mutableListOf<ChoghadiyaSlot>()

        val dayDuration = if (sunsetIst >= sunriseIst) sunsetIst - sunriseIst else (sunsetIst + 24.0) - sunriseIst
        val dayStep = dayDuration / 8.0
        val dayNames = DAY_CHOGHADIYA[dayOfWeek] ?: emptyList()

        for (i in 0 until 8) {
            val start = sunriseIst + i * dayStep
            val end = start + dayStep
            val name = dayNames[i]
            result.add(
                ChoghadiyaSlot(
                    period = "દિવસ",
                    name = name,
                    timeRange = "${formatHoursTo12h(start)} - ${formatHoursTo12h(end)}",
                    quality = getChoghadiyaQuality(name)
                )
            )
        }

        val nightDuration = ((nextSunriseIst + 24.0) - sunsetIst) % 24.0
        val nightStep = nightDuration / 8.0
        val nightNames = NIGHT_CHOGHADIYA[dayOfWeek] ?: emptyList()

        for (i in 0 until 8) {
            val start = (sunsetIst + i * nightStep) % 24.0
            val end = (start + nightStep) % 24.0
            val name = nightNames[i]
            result.add(
                ChoghadiyaSlot(
                    period = "રાત્રિ",
                    name = name,
                    timeRange = "${formatHoursTo12h(start)} - ${formatHoursTo12h(end)}",
                    quality = getChoghadiyaQuality(name)
                )
            )
        }

        return result
    }

    private fun getChoghadiyaQuality(name: String): String = when (name) {
        AMR, SHU, LAB -> "શુભ"
        CHL -> "મધ્યમ"
        else -> "અશુભ"
    }

    private fun formatHoursTo12h(hoursDecimal: Double): String {
        val normalized = (hoursDecimal + 24.0) % 24.0
        val totalMinutes = round(normalized * 60.0).toInt() % (24 * 60)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        val time = LocalTime.of(h, m)
        return time.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))
    }

    private fun toGujaratiDigits(number: Int): String =
        number.toString().map { if (it.isDigit()) GUJARATI_DIGITS[it - '0'] else it }.joinToString("")

    private fun toJulianDay(year: Int, month: Int, day: Int, utHours: Double): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + (a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + (utHours / 24.0) + b - 1524.5
    }

    private fun solarTropicalLongitude(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = normalizeDeg(280.46646 + 36000.76983 * t + 0.0003032 * t * t)
        val m = Math.toRadians(normalizeDeg(357.52911 + 35999.05029 * t - 0.0001537 * t * t))
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(m) +
                (0.019993 - 0.000101 * t) * sin(2 * m) +
                0.000289 * sin(3 * m)
        val trueLon = l0 + c
        val omega = Math.toRadians(125.04 - 1934.136 * t)
        return normalizeDeg(trueLon - 0.00569 - 0.00478 * sin(omega))
    }

    private fun lunarTropicalLongitude(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val lPrime = normalizeDeg(218.3164477 + 481267.88123421 * t - 0.0015786 * t * t)
        val d = Math.toRadians(normalizeDeg(297.8501921 + 445267.1114034 * t - 0.0018819 * t * t))
        val m = Math.toRadians(normalizeDeg(357.5291092 + 35999.0502909 * t - 0.0001536 * t * t))
        val mPrime = Math.toRadians(normalizeDeg(134.9633964 + 477198.8675055 * t + 0.0087414 * t * t))
        val f = Math.toRadians(normalizeDeg(93.2720950 + 483202.0175233 * t - 0.0036539 * t * t))

        val sigmaL = 6.288774 * sin(mPrime) +
                1.274027 * sin(2 * d - mPrime) +
                0.658314 * sin(2 * d) +
                0.213618 * sin(2 * mPrime) -
                0.185116 * sin(m) -
                0.114332 * sin(2 * f) +
                0.058793 * sin(2 * d - 2 * mPrime) +
                0.057066 * sin(2 * d - m - mPrime) +
                0.053322 * sin(2 * d + mPrime) +
                0.045758 * sin(2 * d - m) -
                0.040923 * sin(m - mPrime) -
                0.034720 * sin(d) -
                0.030383 * sin(m + mPrime)

        return normalizeDeg(lPrime + sigmaL)
    }

    private fun lahiriAyanamsa(jd: Double): Double {
        val yearsSince2000 = (jd - 2451545.0) / 365.25
        return 23.853056 + (yearsSince2000 * 50.290966 / 3600.0)
    }

    private fun refineNewMoon(approxJd: Double): Double {
        var jd = approxJd
        repeat(4) {
            val diff = signedAngleDiff(lunarTropicalLongitude(jd), solarTropicalLongitude(jd))
            jd -= diff / 12.190749
        }
        return jd
    }

    private fun calculateSunEventUt(date: LocalDate, lat: Double, lon: Double, isSunrise: Boolean): Double {
        val n = date.dayOfYear.toDouble()
        val lngHour = lon / 15.0
        val approxHour = if (isSunrise) 6.0 else 18.0
        val t = n + ((approxHour - lngHour) / 24.0)
        val m = (0.9856 * t) - 3.289
        val l = normalizeDeg(m + (1.916 * sin(Math.toRadians(m))) + (0.020 * sin(Math.toRadians(2 * m))) + 282.634)
        var ra = normalizeDeg(Math.toDegrees(atan(0.91764 * tan(Math.toRadians(l)))))
        val lQuadrant = floor(l / 90.0) * 90.0
        val raQuadrant = floor(ra / 90.0) * 90.0
        ra = (ra + (lQuadrant - raQuadrant)) / 15.0

        val sinDec = 0.39782 * sin(Math.toRadians(l))
        val cosDec = cos(asin(sinDec))
        val cosH = (cos(Math.toRadians(90.833)) - (sinDec * sin(Math.toRadians(lat)))) /
                (cosDec * cos(Math.toRadians(lat)))

        if (cosH > 1.0 || cosH < -1.0) return approxHour - IST_OFFSET_HOURS

        val h = if (isSunrise) {
            (360.0 - Math.toDegrees(acos(cosH))) / 15.0
        } else {
            Math.toDegrees(acos(cosH)) / 15.0
        }
        val localMeanTime = h + ra - (0.06571 * t) - 6.622
        return (localMeanTime - lngHour + 24.0) % 24.0
    }

    private fun normalizeDeg(angle: Double): Double {
        val res = angle % 360.0
        return if (res < 0) res + 360.0 else res
    }

    private fun signedAngleDiff(a: Double, b: Double): Double {
        var diff = (a - b) % 360.0
        if (diff > 180.0) diff -= 360.0
        if (diff < -180.0) diff += 360.0
        return diff
    }
}
