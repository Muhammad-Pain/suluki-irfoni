package tj.suluki.irfoni.data.extra

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import tj.suluki.irfoni.data.local.db.AppDatabase
import tj.suluki.irfoni.data.local.db.FavoriteEntity

/** Settings added in v2 (Quran, prayer times, ambient sound). Small and synchronous, so SharedPreferences. */
data class ExtraSettings(
    val cityIndex: Int = 0,
    val useGps: Boolean = false,
    val gpsLat: Double = Double.NaN,
    val gpsLng: Double = Double.NaN,
    val reciter: String = "ar.alafasy",
    val repeatEach: Int = 1,
    val showArabic: Boolean = true,
    val showReading: Boolean = true,
    val showMeaning: Boolean = true,
    val lastSurah: Int = 1,
    val lastAyah: Int = 1,
    val ambient: String = "NEY",
    val ambientVolume: Float = 0.6f,
    val hijriOffset: Int = 0,
    /** Arabic reading course: ids of finished lessons and best quiz score (percent). */
    val courseDone: Set<String> = emptySet(),
    val quizBest: Int = 0,
    /** Text-to-speech speed for Arabic pronunciation, 0.4..1.2. */
    val speechRate: Float = 0.85f,
    /** Reciter for listen buttons in duas, namaz and the reading course (teacher recitation by default). */
    val learnReciter: String = tj.suluki.irfoni.util.TEACHER_RECITER,
    /** Chosen Arabic TTS voice name ("" = best available). */
    val ttsVoice: String = "",
    /** Prayer reminders: enabled prayers (fajr, dhuhr, asr, maghrib, isha), minutes before, Friday reminder. */
    val notifyPrayers: Set<String> = emptySet(),
    val notifyBefore: Int = 0,
    val notifyFriday: Boolean = false,
    /** Quran reader: show the Tajik meaning under every word. */
    val showWbw: Boolean = false,
    /** Tasbih: bead sound (a BeadSound name), its loudness, and the automatic counting interval in ms. */
    val beadSound: String = "GLOW",
    val beadVolume: Float = 0.7f,
    val autoMs: Int = 1000,
    /** Khatm al-Quran plan: days (0 = none), start day (epoch day), finished juz, completed khatms. */
    val khatmPlanDays: Int = 0,
    val khatmPlanStart: Long = 0,
    val khatmJuzDone: Set<String> = emptySet(),
    val khatmCount: Int = 0,
    /** Look of the app: name of a SulukPalette. */
    val palette: String = "ZUMURRAD",
    /** Muraqaba timer: last chosen length in minutes, and all minutes spent in muraqaba. */
    val muraqabaMinutes: Int = 10,
    val muraqabaTotal: Int = 0,
    /** Calm music under the zikr: last chosen piece and its loudness. */
    val track: String = "sahar",
    val trackVolume: Float = 0.55f,
    /** Living tasbih: zikr, beads in a round, stone, landscape, its music ("auto" = fits the landscape, "" = silent). */
    val livingZikr: String = "z_istighfar",
    val livingTarget: Int = 100,
    val livingStone: String = "KAHRABO",
    val livingScene: String = "SHAB",
    val livingMusic: String = "auto",
    /** Where the living tasbih was left, and the beads of the day (epoch day) and of all time. */
    val livingCount: Int = 0,
    val livingDay: Long = 0,
    val livingToday: Int = 0,
    val livingTotal: Int = 0,
    /** What a counted bead leaves in the sky (a BeadEffect name). */
    val livingEffect: String = "SITORA",
    /** The garden of zikr: one letter (Plant.code) for every finished round, in order. */
    val garden: String = "",
)

class ExtraStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("suluk_extra", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<ExtraSettings> = _state.asStateFlow()

    private fun read() = ExtraSettings(
        cityIndex = prefs.getInt("city", 0),
        useGps = prefs.getBoolean("gps", false),
        gpsLat = prefs.getFloat("gps_lat", Float.NaN).toDouble(),
        gpsLng = prefs.getFloat("gps_lng", Float.NaN).toDouble(),
        reciter = prefs.getString("reciter", "ar.alafasy") ?: "ar.alafasy",
        repeatEach = prefs.getInt("repeat", 1),
        showArabic = prefs.getBoolean("q_ar", true),
        showReading = prefs.getBoolean("q_rd", true),
        showMeaning = prefs.getBoolean("q_mn", true),
        lastSurah = prefs.getInt("last_surah", 1),
        lastAyah = prefs.getInt("last_ayah", 1),
        ambient = prefs.getString("ambient", "NEY") ?: "NEY",
        ambientVolume = prefs.getFloat("ambient_vol", 0.6f),
        hijriOffset = prefs.getInt("hijri_offset", 0),
        courseDone = prefs.getStringSet("course_done", emptySet())?.toSet() ?: emptySet(),
        quizBest = prefs.getInt("quiz_best", 0),
        speechRate = prefs.getFloat("speech_rate", 0.85f),
        learnReciter = prefs.getString("learn_reciter", null) ?: tj.suluki.irfoni.util.TEACHER_RECITER,
        ttsVoice = prefs.getString("tts_voice", "") ?: "",
        notifyPrayers = prefs.getStringSet("notify_prayers", emptySet())?.toSet() ?: emptySet(),
        notifyBefore = prefs.getInt("notify_before", 0),
        notifyFriday = prefs.getBoolean("notify_friday", false),
        showWbw = prefs.getBoolean("q_wbw", false),
        // The amber beads became the usual sound; whoever had not chosen another one moves to them once.
        beadSound = prefs.getString("bead", null).let { if (it == null || (!prefs.contains("track") && (it == "WOOD" || it == "SANDAL"))) "GLOW" else it },
        beadVolume = prefs.getFloat("bead_vol", 0.7f),
        autoMs = prefs.getInt("auto_ms", 1000).let { if (it == 1300 && !prefs.contains("track")) 1000 else it },
        khatmPlanDays = prefs.getInt("khatm_days", 0),
        khatmPlanStart = prefs.getLong("khatm_start", 0),
        khatmJuzDone = prefs.getStringSet("khatm_juz", emptySet())?.toSet() ?: emptySet(),
        khatmCount = prefs.getInt("khatm_count", 0),
        palette = prefs.getString("palette", "ZUMURRAD") ?: "ZUMURRAD",
        muraqabaMinutes = prefs.getInt("mur_min", 10),
        muraqabaTotal = prefs.getInt("mur_total", 0),
        track = prefs.getString("track", "sahar") ?: "sahar",
        trackVolume = prefs.getFloat("track_vol", 0.55f),
        livingZikr = prefs.getString("lv_zikr", "z_istighfar") ?: "z_istighfar",
        livingTarget = prefs.getInt("lv_target", 100).coerceAtLeast(3),
        livingStone = prefs.getString("lv_stone", "KAHRABO") ?: "KAHRABO",
        livingScene = prefs.getString("lv_scene", "SHAB") ?: "SHAB",
        livingMusic = prefs.getString("lv_music", "auto") ?: "auto",
        livingCount = prefs.getInt("lv_count", 0),
        livingDay = prefs.getLong("lv_day", 0),
        livingToday = prefs.getInt("lv_today", 0),
        livingTotal = prefs.getInt("lv_total", 0),
        livingEffect = prefs.getString("lv_effect", "SITORA") ?: "SITORA",
        // rounds that were counted before there was a garden: a rose for every hundred beads
        garden = prefs.getString("garden", null) ?: "g".repeat((prefs.getInt("lv_total", 0) / 100).coerceAtMost(40)),
    )

    fun update(block: (ExtraSettings) -> ExtraSettings) {
        val n = block(_state.value)
        prefs.edit()
            .putInt("city", n.cityIndex)
            .putBoolean("gps", n.useGps)
            .putFloat("gps_lat", n.gpsLat.toFloat())
            .putFloat("gps_lng", n.gpsLng.toFloat())
            .putString("reciter", n.reciter)
            .putInt("repeat", n.repeatEach)
            .putBoolean("q_ar", n.showArabic)
            .putBoolean("q_rd", n.showReading)
            .putBoolean("q_mn", n.showMeaning)
            .putInt("last_surah", n.lastSurah)
            .putInt("last_ayah", n.lastAyah)
            .putString("ambient", n.ambient)
            .putFloat("ambient_vol", n.ambientVolume)
            .putInt("hijri_offset", n.hijriOffset)
            .putStringSet("course_done", HashSet(n.courseDone))
            .putInt("quiz_best", n.quizBest)
            .putFloat("speech_rate", n.speechRate)
            .putString("learn_reciter", n.learnReciter)
            .putString("tts_voice", n.ttsVoice)
            .putStringSet("notify_prayers", HashSet(n.notifyPrayers))
            .putInt("notify_before", n.notifyBefore)
            .putBoolean("notify_friday", n.notifyFriday)
            .putBoolean("q_wbw", n.showWbw)
            .putString("bead", n.beadSound)
            .putFloat("bead_vol", n.beadVolume)
            .putInt("auto_ms", n.autoMs)
            .putInt("khatm_days", n.khatmPlanDays)
            .putLong("khatm_start", n.khatmPlanStart)
            .putStringSet("khatm_juz", HashSet(n.khatmJuzDone))
            .putInt("khatm_count", n.khatmCount)
            .putString("palette", n.palette)
            .putInt("mur_min", n.muraqabaMinutes)
            .putInt("mur_total", n.muraqabaTotal)
            .putString("track", n.track)
            .putFloat("track_vol", n.trackVolume)
            .putString("lv_zikr", n.livingZikr)
            .putInt("lv_target", n.livingTarget)
            .putString("lv_stone", n.livingStone)
            .putString("lv_scene", n.livingScene)
            .putString("lv_music", n.livingMusic)
            .putInt("lv_count", n.livingCount)
            .putLong("lv_day", n.livingDay)
            .putInt("lv_today", n.livingToday)
            .putInt("lv_total", n.livingTotal)
            .putString("lv_effect", n.livingEffect)
            .putString("garden", n.garden)
            .apply()
        _state.value = n
    }
}

class FavoritesRepository(db: AppDatabase) {
    private val dao = db.favoriteDao()
    val all: Flow<List<FavoriteEntity>> = dao.observeAll()
    val ids: Flow<Set<String>> = dao.observeIds().map { it.toSet() }

    suspend fun toggle(id: String, kind: String, title: String, isFavorite: Boolean) {
        if (isFavorite) dao.delete(id) else dao.upsert(FavoriteEntity(id, kind, title, System.currentTimeMillis()))
    }
}
