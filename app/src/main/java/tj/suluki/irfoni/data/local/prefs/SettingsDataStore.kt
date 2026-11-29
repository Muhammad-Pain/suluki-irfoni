package tj.suluki.irfoni.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import tj.suluki.irfoni.domain.model.AppSettings
import tj.suluki.irfoni.domain.model.AutoSpeed
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.repository.SettingsRepository
import java.io.IOException

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "suluk_settings")

class SettingsDataStore(private val context: Context) : SettingsRepository {

    private object Keys {
        val SOUND = booleanPreferencesKey("sound")
        val VIBRATION = booleanPreferencesKey("vibration")
        val KEEP_ON = booleanPreferencesKey("keep_screen_on")
        val TARIQA = stringPreferencesKey("active_tariqa")
        val SPEED = stringPreferencesKey("auto_speed")
        val ARABIC_SCALE = floatPreferencesKey("arabic_scale")
        val SHOW_READING = booleanPreferencesKey("show_reading")
    }

    override val settings: Flow<AppSettings> = context.settingsStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            AppSettings(
                soundEnabled = p[Keys.SOUND] ?: true,
                vibrationEnabled = p[Keys.VIBRATION] ?: true,
                keepScreenOn = p[Keys.KEEP_ON] ?: true,
                activeTariqa = Tariqa.fromName(p[Keys.TARIQA]),
                autoSpeed = AutoSpeed.fromName(p[Keys.SPEED]),
                arabicScale = p[Keys.ARABIC_SCALE] ?: 1f,
                showReading = p[Keys.SHOW_READING] ?: true,
            )
        }

    override suspend fun setSound(enabled: Boolean) {
        context.settingsStore.edit { it[Keys.SOUND] = enabled }
    }

    override suspend fun setVibration(enabled: Boolean) {
        context.settingsStore.edit { it[Keys.VIBRATION] = enabled }
    }

    override suspend fun setKeepScreenOn(enabled: Boolean) {
        context.settingsStore.edit { it[Keys.KEEP_ON] = enabled }
    }

    override suspend fun setActiveTariqa(tariqa: Tariqa) {
        context.settingsStore.edit { it[Keys.TARIQA] = tariqa.name }
    }

    override suspend fun setAutoSpeed(speed: AutoSpeed) {
        context.settingsStore.edit { it[Keys.SPEED] = speed.name }
    }

    override suspend fun setArabicScale(scale: Float) {
        context.settingsStore.edit { it[Keys.ARABIC_SCALE] = scale }
    }

    override suspend fun setShowReading(enabled: Boolean) {
        context.settingsStore.edit { it[Keys.SHOW_READING] = enabled }
    }
}
