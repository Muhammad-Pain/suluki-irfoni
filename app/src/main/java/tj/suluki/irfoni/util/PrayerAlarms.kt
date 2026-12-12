package tj.suluki.irfoni.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import tj.suluki.irfoni.MainActivity
import tj.suluki.irfoni.R
import tj.suluki.irfoni.data.extra.ExtraSettings
import tj.suluki.irfoni.data.extra.ExtraStore
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Prayer-time reminders. Only the next reminder is scheduled; when it fires, the receiver posts the
 * notification and schedules the one after it. Rescheduled after reboot, time or time-zone change.
 */
object PrayerAlarms {
    const val CHANNEL = "prayer_times"
    private const val REQUEST = 4100
    private const val EXTRA_KIND = "kind"
    private const val EXTRA_KEY = "key"
    private const val EXTRA_TIME = "time"
    private val HM = DateTimeFormatter.ofPattern("HH:mm")

    val Keys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    val Names = mapOf("fajr" to "Бомдод", "dhuhr" to "Пешин", "asr" to "Аср", "maghrib" to "Шом", "isha" to "Хуфтан")

    data class Spot(val name: String, val lat: Double, val lng: Double, val zone: ZoneId)

    fun spot(e: ExtraSettings): Spot =
        if (e.useGps && !e.gpsLat.isNaN() && !e.gpsLng.isNaN()) {
            Spot("Ҷойгиршавии шумо", e.gpsLat, e.gpsLng, ZoneId.systemDefault())
        } else {
            val c = Cities.getOrElse(e.cityIndex) { Cities.first() }
            Spot(c.name, c.lat, c.lng, ZoneId.of(c.zone))
        }

    private fun timeOf(t: DayTimes, key: String): LocalTime = when (key) {
        "fajr" -> t.fajr
        "dhuhr" -> t.dhuhr
        "asr" -> t.asr
        "maghrib" -> t.maghrib
        else -> t.isha
    }

    private data class Next(val at: ZonedDateTime, val kind: String, val key: String, val prayerTime: LocalTime)

    private fun next(e: ExtraSettings, now: ZonedDateTime): Next? {
        val s = spot(e)
        val local = now.withZoneSameInstant(s.zone)
        val events = ArrayList<Next>()
        for (d in 0..7) {
            val date: LocalDate = local.toLocalDate().plusDays(d.toLong())
            if (d <= 1 && e.notifyPrayers.isNotEmpty()) {
                val t = PrayerTimes.calculate(date, s.lat, s.lng, s.zone)
                for (k in Keys) if (k in e.notifyPrayers) {
                    val pt = timeOf(t, k)
                    events += Next(ZonedDateTime.of(date, pt, s.zone).minusMinutes(e.notifyBefore.toLong()), "prayer", k, pt)
                }
            }
            if (e.notifyFriday && date.dayOfWeek == DayOfWeek.FRIDAY) {
                events += Next(ZonedDateTime.of(date, LocalTime.of(8, 0), s.zone), "friday", "friday", LocalTime.of(8, 0))
            }
        }
        return events.filter { it.at.isAfter(local.plusSeconds(5)) }.minByOrNull { it.at.toInstant() }
    }

    private fun pending(context: Context, n: Next?): PendingIntent {
        val i = Intent(context, PrayerAlarmReceiver::class.java).setAction("tj.suluki.irfoni.PRAYER_ALARM")
        if (n != null) {
            i.putExtra(EXTRA_KIND, n.kind).putExtra(EXTRA_KEY, n.key).putExtra(EXTRA_TIME, n.prayerTime.format(HM))
        }
        return PendingIntent.getBroadcast(context, REQUEST, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Cancels the pending reminder and sets the next one from the current settings. */
    fun schedule(context: Context) {
        val app = context.applicationContext
        val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(app, null))
        val e = ExtraStore(app).state.value
        val n = next(e, ZonedDateTime.now()) ?: return
        val at = n.at.toInstant().toEpochMilli()
        val pi = pending(app, n)
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "Вақти намоз", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Огоҳӣ дар бораи вақти намоз ва ёдрасии рӯзи ҷумъа"
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build(),
            )
            enableVibration(true)
        }
        nm.createNotificationChannel(ch)
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    internal fun show(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(EXTRA_KIND) ?: return
        val key = intent.getStringExtra(EXTRA_KEY) ?: ""
        val time = intent.getStringExtra(EXTRA_TIME) ?: ""
        val e = ExtraStore(context).state.value
        ensureChannel(context)
        val (title, text) = if (kind == "friday") {
            "Ҷумъа муборак" to "Ғусл, либоси тоза, сураи Каҳф, салавоти бисёр ва дуо дар соати охири рӯз. Ба намози ҷумъа барвақт равед."
        } else {
            val name = Names[key] ?: "Намоз"
            val head = if (e.notifyBefore > 0) "$name пас аз ${e.notifyBefore} дақиқа" else "Вақти намози $name"
            head to "$name — $time · ${spot(e).name}. «Намоз сутуни дин аст.»"
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_crescent)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        if (canNotify(context)) {
            try {
                NotificationManagerCompat.from(context).notify(if (kind == "friday") 4199 else 4100 + Keys.indexOf(key).coerceAtLeast(0), n)
            } catch (_: SecurityException) {
            }
        }
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "tj.suluki.irfoni.PRAYER_ALARM") PrayerAlarms.show(context, intent)
        PrayerAlarms.schedule(context)
    }
}

/** System events (reboot, app update, clock or time-zone change) only reschedule; they never post anything. */
class PrayerRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED ->
                PrayerAlarms.schedule(context)
        }
    }
}
