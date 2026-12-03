package com.kiran.gujaraticalendar.util

import com.kiran.gujaraticalendar.model.GujaratiDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

object PanchangHelper {

    // Rajkot, Gujarat coordinates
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

    fun getTodayGujaratiDate(): GujaratiDate = getGujaratiDate(LocalDate.now())

    fun getGujaratiDate(
        date: LocalDate,
        lat: Double = DEFAULT_LAT,
        lon: Double = DEFAULT_LON
    ): GujaratiDate {
        val sunriseUtHours = calculateSunriseUt(date, lat, lon)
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

        val formattedEngDate = date.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))

        return GujaratiDate(
            gregorianDate = formattedEngDate,
            gujaratiMonth = monthName,
            paksha = paksha,
            tithi = tithiName,
            vikramSamvat = "વિ.સં. ${toGujaratiDigits(vsYear)}",
            festival = getSpecialDayTag(tithiNumber)
        )
    }

    private fun getSpecialDayTag(tithiNumber: Int): String? = when (tithiNumber) {
        11, 26 -> "એકાદશી"
        15 -> "પૂનમ"
        30 -> "અમાસ"
        4, 19 -> "ચોથ"
        else -> null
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

    private fun calculateSunriseUt(date: LocalDate, lat: Double, lon: Double): Double {
        val n = date.dayOfYear.toDouble()
        val lngHour = lon / 15.0
        val t = n + ((6.0 - lngHour) / 24.0)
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

        if (cosH > 1.0 || cosH < -1.0) return 6.0 - IST_OFFSET_HOURS

        val h = (360.0 - Math.toDegrees(acos(cosH))) / 15.0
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
