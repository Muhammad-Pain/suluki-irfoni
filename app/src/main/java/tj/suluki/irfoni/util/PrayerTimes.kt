package tj.suluki.irfoni.util

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class City(val name: String, val lat: Double, val lng: Double, val zone: String)

val Cities = listOf(
    City("Душанбе", 38.5598, 68.7870, "Asia/Dushanbe"),
    City("Хуҷанд", 40.2826, 69.6220, "Asia/Dushanbe"),
    City("Бохтар", 37.8364, 68.7803, "Asia/Dushanbe"),
    City("Кӯлоб", 37.9146, 69.7845, "Asia/Dushanbe"),
    City("Хоруғ", 37.4897, 71.5530, "Asia/Dushanbe"),
    City("Истаравшан", 39.9108, 69.0064, "Asia/Dushanbe"),
    City("Панҷакент", 39.4952, 67.6093, "Asia/Dushanbe"),
    City("Турсунзода", 38.5108, 68.2306, "Asia/Dushanbe"),
    City("Ваҳдат", 38.5560, 69.0134, "Asia/Dushanbe"),
    City("Ҳисор", 38.5263, 68.5513, "Asia/Dushanbe"),
    City("Исфара", 40.1263, 70.6252, "Asia/Dushanbe"),
    City("Норак", 38.3883, 69.3214, "Asia/Dushanbe"),
    City("Ғарм (Рашт)", 39.0217, 70.3740, "Asia/Dushanbe"),
    City("Самарқанд", 39.6542, 66.9597, "Asia/Samarkand"),
    City("Бухоро", 39.7747, 64.4286, "Asia/Samarkand"),
    City("Тошканд", 41.2995, 69.2401, "Asia/Tashkent"),
    City("Москва", 55.7558, 37.6173, "Europe/Moscow"),
    City("Санкт-Петербург", 59.9343, 30.3351, "Europe/Moscow"),
    City("Екатеринбург", 56.8389, 60.6057, "Asia/Yekaterinburg"),
    City("Маккаи мукаррама", 21.4225, 39.8262, "Asia/Riyadh"),
    City("Мадинаи мунаввара", 24.4672, 39.6111, "Asia/Riyadh"),
    City("Истанбул", 41.0082, 28.9784, "Europe/Istanbul"),
)

const val KAABA_LAT = 21.4225
const val KAABA_LNG = 39.8262

data class DayTimes(
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val dhuhr: LocalTime,
    val asr: LocalTime,
    val maghrib: LocalTime,
    val isha: LocalTime,
) {
    fun list() = listOf(
        "Бомдод" to fajr, "Тулӯъ" to sunrise, "Пешин" to dhuhr, "Аср" to asr, "Шом" to maghrib, "Хуфтан" to isha,
    )
}

/**
 * Prayer-time calculation (PrayTimes-style). Fajr 18°, Isha 17° (Muslim World League), Asr Hanafi (shadow factor 2).
 * For high latitudes where twilight never ends, the "one-seventh of the night" rule is used.
 */
object PrayerTimes {
    private fun rad(d: Double) = d * PI / 180.0
    private fun deg(r: Double) = r * 180.0 / PI
    private fun fix(a: Double, b: Double): Double { val r = a - b * floor(a / b); return if (r < 0) r + b else r }

    private fun julian(date: LocalDate): Double {
        var y = date.year
        var m = date.monthValue
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + date.dayOfMonth + b - 1524.5
    }

    /** Returns (declination°, equation of time in hours). */
    private fun sun(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = fix(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0, 24.0)
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
        val eqt = q / 15.0 - ra
        return decl to (eqt - 24.0 * Math.round(eqt / 24.0))
    }

    fun calculate(date: LocalDate, lat: Double, lng: Double, zone: ZoneId): DayTimes {
        val tz = ZonedDateTime.of(date, LocalTime.NOON, zone).offset.totalSeconds / 3600.0
        val jd = julian(date) - lng / (15 * 24.0)
        val (decl, eqt) = sun(jd + 0.5)
        val noon = 12 - eqt
        fun hourAngle(angle: Double): Double {
            val v = (-sin(rad(angle)) - sin(rad(decl)) * sin(rad(lat))) / (cos(rad(decl)) * cos(rad(lat)))
            return if (v < -1 || v > 1) Double.NaN else deg(acos(v)) / 15.0
        }
        val sunAngle = 0.833
        val sunriseT = noon - hourAngle(sunAngle)
        val sunsetT = noon + hourAngle(sunAngle)
        var fajrT = noon - hourAngle(18.0)
        var ishaT = noon + hourAngle(17.0)
        val asrAngle = -deg(atan(1.0 / (2.0 + tan(rad(abs(lat - decl))))))
        val asrT = noon + hourAngle(asrAngle)

        // High-latitude fallback: one-seventh of the night.
        val night = 24 - (sunsetT - sunriseT)
        if (fajrT.isNaN() || (sunriseT - fajrT) > night / 7 * 2.2) fajrT = sunriseT - night / 7
        if (ishaT.isNaN() || (ishaT - sunsetT) > night / 7 * 2.2) ishaT = sunsetT + night / 7

        val shift = tz - lng / 15.0
        fun t(h: Double, plusMin: Int = 0): LocalTime {
            if (h.isNaN()) return LocalTime.MIDNIGHT
            val total = fix(h + shift, 24.0) * 60 + plusMin
            val mins = Math.round(total).toInt()
            return LocalTime.of((mins / 60) % 24, mins % 60)
        }
        return DayTimes(
            fajr = t(fajrT),
            sunrise = t(sunriseT),
            dhuhr = t(noon, 2),
            asr = t(asrT),
            maghrib = t(sunsetT, 1),
            isha = t(ishaT),
        )
    }

    /** Great-circle bearing from the point to the Kaaba, degrees from true north. */
    fun qibla(lat: Double, lng: Double): Double {
        val p1 = rad(lat)
        val p2 = rad(KAABA_LAT)
        val dl = rad(KAABA_LNG - lng)
        val y = sin(dl)
        val x = cos(p1) * tan(p2) - sin(p1) * cos(dl)
        return fix(deg(atan2(y, x)), 360.0)
    }

    fun distanceKm(lat: Double, lng: Double): Double {
        val r = 6371.0
        val dLat = rad(KAABA_LAT - lat)
        val dLng = rad(KAABA_LNG - lng)
        val a = sin(dLat / 2) * sin(dLat / 2) + cos(rad(lat)) * cos(rad(KAABA_LAT)) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * r * asin(kotlin.math.sqrt(a))
    }
}
