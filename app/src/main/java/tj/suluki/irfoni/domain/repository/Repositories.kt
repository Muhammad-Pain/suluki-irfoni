package tj.suluki.irfoni.domain.repository

import kotlinx.coroutines.flow.Flow
import tj.suluki.irfoni.domain.model.AppSettings
import tj.suluki.irfoni.domain.model.Article
import tj.suluki.irfoni.domain.model.AutoSpeed
import tj.suluki.irfoni.domain.model.JournalEntry
import tj.suluki.irfoni.domain.model.Khatm
import tj.suluki.irfoni.domain.model.KhatmProgress
import tj.suluki.irfoni.domain.model.Lesson
import tj.suluki.irfoni.domain.model.PrayerItem
import tj.suluki.irfoni.domain.model.Rank
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.model.TariqaProgress
import tj.suluki.irfoni.domain.model.WirdToday

data class ZikrResult(
    val newCount: Int,
    val justCompleted: Boolean,
    /** The lesson after a finished one; it is still closed until the murshid gives it. */
    val nextLesson: Lesson?,
    val rankBefore: Rank,
    val rankAfter: Rank,
)

data class KhatmTapResult(
    val stepCompleted: Boolean,
    val khatmCompleted: Boolean,
)

interface ContentRepository {
    fun lessons(tariqa: Tariqa): List<Lesson>
    fun lesson(tariqa: Tariqa, number: Int): Lesson?
    fun duroods(): List<PrayerItem>
    fun duas(): List<PrayerItem>
    fun prayer(id: String): PrayerItem?
    fun khatms(): List<Khatm>
    fun khatm(id: String): Khatm?
    fun articles(): List<Article>
    fun article(id: String): Article?
    fun wisdomOfDay(dayIndex: Int): String
}

interface ProgressRepository {
    fun observeProgress(tariqa: Tariqa): Flow<TariqaProgress>
    fun observeAllProgress(): Flow<List<TariqaProgress>>
    fun observeTodayZikr(): Flow<Int>
    fun observeTotalZikr(): Flow<Int>
    suspend fun addZikr(tariqa: Tariqa, lessonNumber: Int, delta: Int): ZikrResult
    /** The murshid has given this lesson: it opens, and the lessons before it count as finished. */
    suspend fun unlockUpTo(tariqa: Tariqa, lessonNumber: Int)
    /** Closes this lesson and all later ones again; their counts are kept. */
    suspend fun closeFrom(tariqa: Tariqa, lessonNumber: Int)
    /** Once after the update: closes the lessons that older versions opened by themselves. Returns what was closed. */
    suspend fun closeOpenedByItself(): Map<Tariqa, Int>
    suspend fun resetTariqa(tariqa: Tariqa)
}

interface WirdRepository {
    fun observeToday(): Flow<List<WirdToday>>
    fun observeStreak(): Flow<Int>
    suspend fun toggle(wirdId: String)
    suspend fun increment(wirdId: String, target: Int)
    suspend fun markDone(wirdId: String)
    suspend fun addCustom(title: String, description: String, target: Int)
    suspend fun deleteCustom(wirdId: String)
}

interface JournalRepository {
    fun observeAll(): Flow<List<JournalEntry>>
    suspend fun get(id: Long): JournalEntry?
    suspend fun save(entry: JournalEntry): Long
    suspend fun delete(id: Long)
}

interface KhatmRepository {
    fun observeAll(): Flow<Map<String, KhatmProgress>>
    fun observe(id: String): Flow<KhatmProgress?>
    suspend fun tap(khatm: Khatm): KhatmTapResult
    suspend fun reset(id: String)
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setSound(enabled: Boolean)
    suspend fun setVibration(enabled: Boolean)
    suspend fun setKeepScreenOn(enabled: Boolean)
    suspend fun setActiveTariqa(tariqa: Tariqa)
    suspend fun setAutoSpeed(speed: AutoSpeed)
    suspend fun setArabicScale(scale: Float)
    suspend fun setShowReading(enabled: Boolean)
}
