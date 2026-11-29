package tj.suluki.irfoni.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

object DateUtil {
    private val months = listOf(
        "январ", "феврал", "март", "апрел", "май", "июн",
        "июл", "август", "сентябр", "октябр", "ноябр", "декабр",
    )
    private val weekdays = listOf("Душанбе", "Сешанбе", "Чоршанбе", "Панҷшанбе", "Ҷумъа", "Шанбе", "Якшанбе")
    private val hijriMonths = listOf(
        "Муҳаррам", "Сафар", "Рабеъ-ул-аввал", "Рабеъ-ус-сонӣ", "Ҷумод-ул-аввал", "Ҷумод-ус-сонӣ",
        "Раҷаб", "Шаъбон", "Рамазон", "Шаввол", "Зулқаъда", "Зулҳиҷҷа",
    )

    /** ISO date (yyyy-MM-dd) of the device's local day; daily wird checks are keyed by it. */
    fun today(): String = LocalDate.now().toString()

    fun dayIndex(): Int = LocalDate.now().toEpochDay().toInt()

    fun formatToday(): String = formatDate(LocalDate.now())

    fun formatDate(date: LocalDate): String =
        "${weekdays[date.dayOfWeek.value - 1]}, ${date.dayOfMonth} ${months[date.monthValue - 1]} ${date.year}"

    fun formatMillis(millis: Long): String {
        val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        val d = dt.toLocalDate()
        val hh = dt.hour.toString().padStart(2, '0')
        val mm = dt.minute.toString().padStart(2, '0')
        return "${d.dayOfMonth} ${months[d.monthValue - 1]} ${d.year}, $hh:$mm"
    }

    fun hijriToday(): String = try {
        val h = HijrahDate.now()
        val day = h.get(ChronoField.DAY_OF_MONTH)
        val month = h.get(ChronoField.MONTH_OF_YEAR)
        val year = h.get(ChronoField.YEAR)
        "$day ${hijriMonths[month - 1]} $year ҳ.қ."
    } catch (e: Exception) {
        ""
    }

    /** Consecutive days (ending today, or yesterday if today is still empty) present in [days]. */
    fun streak(days: Set<String>): Int {
        var d = LocalDate.now()
        if (!days.contains(d.toString())) d = d.minusDays(1)
        var count = 0
        while (days.contains(d.toString())) {
            count++
            d = d.minusDays(1)
        }
        return count
    }
}
