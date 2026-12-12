package tj.suluki.irfoni

import android.app.Application
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.util.PrayerAlarms

class SulukApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Keeps prayer reminders scheduled after updates or if the system dropped the alarm.
        runCatching { PrayerAlarms.schedule(this) }
    }
}
