package tj.suluki.irfoni.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import tj.suluki.irfoni.data.content.ContentRegistry
import tj.suluki.irfoni.data.content.DailyWisdom
import tj.suluki.irfoni.data.content.DefaultWirds
import tj.suluki.irfoni.data.content.Duas
import tj.suluki.irfoni.data.content.Duroods
import tj.suluki.irfoni.data.content.EncyclopediaArticles
import tj.suluki.irfoni.data.content.Khatms
import tj.suluki.irfoni.data.local.db.AppDatabase
import tj.suluki.irfoni.data.local.db.CustomWirdEntity
import tj.suluki.irfoni.data.local.db.DailyStatEntity
import tj.suluki.irfoni.data.local.db.JournalEntity
import tj.suluki.irfoni.data.local.db.KhatmProgressEntity
import tj.suluki.irfoni.data.local.db.LessonProgressEntity
import tj.suluki.irfoni.data.local.db.WirdCheckEntity
import tj.suluki.irfoni.domain.model.Article
import tj.suluki.irfoni.domain.model.JournalEntry
import tj.suluki.irfoni.domain.model.Khatm
import tj.suluki.irfoni.domain.model.KhatmProgress
import tj.suluki.irfoni.domain.model.Lesson
import tj.suluki.irfoni.domain.model.LessonState
import tj.suluki.irfoni.domain.model.PrayerItem
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.model.TariqaProgress
import tj.suluki.irfoni.domain.model.Wird
import tj.suluki.irfoni.domain.model.WirdToday
import tj.suluki.irfoni.domain.repository.ContentRepository
import tj.suluki.irfoni.domain.repository.JournalRepository
import tj.suluki.irfoni.domain.repository.KhatmRepository
import tj.suluki.irfoni.domain.repository.KhatmTapResult
import tj.suluki.irfoni.domain.repository.ProgressRepository
import tj.suluki.irfoni.domain.repository.WirdRepository
import tj.suluki.irfoni.domain.repository.ZikrResult
import tj.suluki.irfoni.util.DateUtil

class ContentRepositoryImpl : ContentRepository {
    override fun lessons(tariqa: Tariqa): List<Lesson> = ContentRegistry.lessons(tariqa)
    override fun lesson(tariqa: Tariqa, number: Int): Lesson? = ContentRegistry.lesson(tariqa, number)
    override fun duroods(): List<PrayerItem> = Duroods
    override fun duas(): List<PrayerItem> = ContentRegistry.allDuas
    override fun prayer(id: String): PrayerItem? = ContentRegistry.prayer(id)
    override fun khatms(): List<Khatm> = Khatms
    override fun khatm(id: String): Khatm? = ContentRegistry.khatm(id)
    override fun articles(): List<Article> = ContentRegistry.allArticles
    override fun article(id: String): Article? = ContentRegistry.article(id)
    override fun wisdomOfDay(dayIndex: Int): String =
        DailyWisdom[((dayIndex % DailyWisdom.size) + DailyWisdom.size) % DailyWisdom.size]
}

/**
 * Progress is stored sparsely: lessons without a row use the default state
 * (lessons before [Tariqa.defaultCurrent] completed, the default lesson active, the rest locked).
 */
class ProgressRepositoryImpl(private val db: AppDatabase) : ProgressRepository {
    private val dao = db.progressDao()
    private val stats = db.statsDao()

    private fun defaultState(tariqa: Tariqa, lesson: Lesson): LessonState = when {
        lesson.number < tariqa.defaultCurrent -> LessonState(lesson, lesson.target, completed = true, unlocked = true)
        lesson.number == tariqa.defaultCurrent -> LessonState(lesson, 0, completed = false, unlocked = true)
        else -> LessonState(lesson, 0, completed = false, unlocked = false)
    }

    private fun build(tariqa: Tariqa, rows: List<LessonProgressEntity>): TariqaProgress {
        val byNumber = rows.associateBy { it.lessonNumber }
        val states = ContentRegistry.lessons(tariqa).map { lesson ->
            val row = byNumber[lesson.number]
            if (row == null) defaultState(tariqa, lesson)
            else LessonState(lesson, row.count, row.completed, row.unlocked || row.completed)
        }
        return TariqaProgress(tariqa, states)
    }

    override fun observeProgress(tariqa: Tariqa): Flow<TariqaProgress> =
        dao.observe(tariqa.name).map { build(tariqa, it) }

    override fun observeAllProgress(): Flow<List<TariqaProgress>> =
        dao.observeAll().map { rows ->
            Tariqa.entries.map { t -> build(t, rows.filter { it.tariqa == t.name }) }
        }

    /** Re-subscribes at local midnight so "today" always means the current day. */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeTodayZikr(): Flow<Int> =
        dayTicker().flatMapLatest { day -> stats.observe(day).map { it?.zikrCount ?: 0 } }

    override fun observeTotalZikr(): Flow<Int> = stats.observeTotal()

    override suspend fun addZikr(tariqa: Tariqa, lessonNumber: Int, delta: Int): ZikrResult =
        db.withTransaction {
            val lessons = ContentRegistry.lessons(tariqa)
            val lesson = lessons.first { it.number == lessonNumber }
            val rows = dao.getAll(tariqa.name)
            val before = build(tariqa, rows)
            val current = before.states.first { it.lesson.number == lessonNumber }
            val now = System.currentTimeMillis()

            val newCount = (current.count + delta).coerceAtLeast(0)
            val nowCompleted = current.completed || newCount >= lesson.target
            val justCompleted = !current.completed && nowCompleted
            dao.upsert(LessonProgressEntity(tariqa.name, lessonNumber, newCount, nowCompleted, true, now))

            // The next lesson stays closed: it opens only when the murid says that the murshid has given it ([unlockUpTo]).
            val next = if (justCompleted) lessons.firstOrNull { it.number == lessonNumber + 1 } else null

            if (delta != 0) {
                val day = DateUtil.today()
                stats.insertIgnore(DailyStatEntity(day, 0))
                stats.add(day, delta)
            }

            val after = build(tariqa, dao.getAll(tariqa.name))
            ZikrResult(newCount, justCompleted, next, before.rank, after.rank)
        }

    override suspend fun unlockUpTo(tariqa: Tariqa, lessonNumber: Int) {
        db.withTransaction {
            val current = build(tariqa, dao.getAll(tariqa.name))
            val now = System.currentTimeMillis()
            current.states.forEach { s ->
                val n = s.lesson.number
                when {
                    n < lessonNumber && !s.completed ->
                        dao.upsert(LessonProgressEntity(tariqa.name, n, maxOf(s.count, s.lesson.target), true, true, now))
                    n == lessonNumber && !s.unlocked ->
                        dao.upsert(LessonProgressEntity(tariqa.name, n, s.count, false, true, now))
                }
            }
        }
    }

    override suspend fun closeFrom(tariqa: Tariqa, lessonNumber: Int) {
        if (lessonNumber <= 1) return
        db.withTransaction {
            val now = System.currentTimeMillis()
            build(tariqa, dao.getAll(tariqa.name)).states
                .filter { it.lesson.number >= lessonNumber && it.unlocked }
                .forEach { dao.upsert(LessonProgressEntity(tariqa.name, it.lesson.number, it.count, false, false, now)) }
        }
    }

    override suspend fun closeOpenedByItself(): Map<Tariqa, Int> = db.withTransaction {
        val closed = LinkedHashMap<Tariqa, Int>()
        Tariqa.entries.forEach { t ->
            val rows = dao.getAll(t.name).associateBy { it.lessonNumber }
            val open = build(t, rows.values.toList()).states.lastOrNull { it.unlocked && !it.completed } ?: return@forEach
            val n = open.lesson.number
            val row = rows[n] ?: return@forEach
            val before = rows[n - 1] ?: return@forEach
            // «Иҷозати муршид дорам» wrote several lessons at the same moment; such a lesson was opened on purpose and stays open
            val onPurpose = rows[n - 2]?.updatedAt == before.updatedAt && row.updatedAt == before.updatedAt
            if (before.completed && !onPurpose) {
                dao.upsert(row.copy(unlocked = false))
                closed[t] = n
            }
        }
        closed
    }

    override suspend fun resetTariqa(tariqa: Tariqa) {
        dao.clear(tariqa.name)
    }
}

/** Emits the current local date now and again right after each midnight. */
internal fun dayTicker(): Flow<String> = flow {
    while (true) {
        val day = DateUtil.today()
        emit(day)
        while (DateUtil.today() == day) delay(30_000L)
    }
}

class WirdRepositoryImpl(private val db: AppDatabase) : WirdRepository {
    private val dao = db.wirdDao()

    private fun CustomWirdEntity.toDomain() = Wird(id, title, description, target, true, 100 + sortOrder)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeToday(): Flow<List<WirdToday>> =
        dayTicker().flatMapLatest { day ->
            combine(dao.observeCustom(), dao.observeChecks(day)) { custom, checks ->
                val byId = checks.associateBy { it.wirdId }
                (DefaultWirds + custom.map { it.toDomain() })
                    .sortedBy { it.sortOrder }
                    .map { w ->
                        val c = byId[w.id]
                        WirdToday(w, c?.done ?: false, c?.count ?: 0)
                    }
            }
        }

    override fun observeStreak(): Flow<Int> =
        dao.observeDoneDays().map { days -> DateUtil.streak(days.map { it.date }.toSet()) }

    override suspend fun toggle(wirdId: String) {
        val day = DateUtil.today()
        val c = dao.getCheck(wirdId, day)
        dao.upsertCheck(WirdCheckEntity(wirdId, day, !(c?.done ?: false), c?.count ?: 0))
    }

    override suspend fun increment(wirdId: String, target: Int) {
        val day = DateUtil.today()
        val c = dao.getCheck(wirdId, day)
        val count = (c?.count ?: 0) + 1
        dao.upsertCheck(WirdCheckEntity(wirdId, day, (c?.done ?: false) || count >= target, count))
    }

    override suspend fun markDone(wirdId: String) {
        val day = DateUtil.today()
        val c = dao.getCheck(wirdId, day)
        dao.upsertCheck(WirdCheckEntity(wirdId, day, true, c?.count ?: 0))
    }

    override suspend fun addCustom(title: String, description: String, target: Int) {
        val id = "c_" + System.currentTimeMillis()
        dao.upsertCustom(CustomWirdEntity(id, title, description, target.coerceAtLeast(1), (System.currentTimeMillis() / 1000L % 100000L).toInt()))
    }

    override suspend fun deleteCustom(wirdId: String) {
        db.withTransaction {
            dao.deleteCustom(wirdId)
            dao.deleteChecksFor(wirdId)
        }
    }
}

class JournalRepositoryImpl(db: AppDatabase) : JournalRepository {
    private val dao = db.journalDao()

    private fun JournalEntity.toDomain() =
        JournalEntry(id, createdAt, title, body, state, Tariqa.fromName(tariqa), lessonNumber, lessonTitle)

    override fun observeAll(): Flow<List<JournalEntry>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: Long): JournalEntry? = dao.get(id)?.toDomain()

    override suspend fun save(entry: JournalEntry): Long = dao.insert(
        JournalEntity(
            id = entry.id,
            createdAt = entry.createdAt,
            title = entry.title,
            body = entry.body,
            state = entry.state,
            tariqa = entry.tariqa.name,
            lessonNumber = entry.lessonNumber,
            lessonTitle = entry.lessonTitle,
        )
    )

    override suspend fun delete(id: Long) = dao.delete(id)
}

class KhatmRepositoryImpl(private val db: AppDatabase) : KhatmRepository {
    private val dao = db.khatmDao()

    private fun KhatmProgressEntity.toDomain() = KhatmProgress(khatmId, stepIndex, stepCount, completedTimes)

    override fun observeAll(): Flow<Map<String, KhatmProgress>> =
        dao.observeAll().map { list -> list.associate { it.khatmId to it.toDomain() } }

    override fun observe(id: String): Flow<KhatmProgress?> = dao.observe(id).map { it?.toDomain() }

    override suspend fun tap(khatm: Khatm): KhatmTapResult = db.withTransaction {
        val p = dao.get(khatm.id) ?: KhatmProgressEntity(khatm.id, 0, 0, 0)
        var step = p.stepIndex.coerceIn(0, khatm.steps.lastIndex)
        var count = p.stepCount + 1
        var times = p.completedTimes
        var stepDone = false
        var khatmDone = false
        if (count >= khatm.steps[step].count) {
            stepDone = true
            if (step == khatm.steps.lastIndex) {
                khatmDone = true
                times += 1
                step = 0
                count = 0
            } else {
                step += 1
                count = 0
            }
        }
        dao.upsert(KhatmProgressEntity(khatm.id, step, count, times))
        KhatmTapResult(stepDone, khatmDone)
    }

    override suspend fun reset(id: String) {
        val p = dao.get(id)
        dao.upsert(KhatmProgressEntity(id, 0, 0, p?.completedTimes ?: 0))
    }
}
