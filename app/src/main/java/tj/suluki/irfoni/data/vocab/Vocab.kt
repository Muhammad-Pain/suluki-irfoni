package tj.suluki.irfoni.data.vocab

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate

/**
 * One Quranic word (lemma) of the vocabulary course, ranked by how often it occurs in the Quran.
 * Frequencies come from the Quranic Arabic Corpus morphology; Tajik meanings from the Tajik
 * word-by-word translation (SAKINA DevGroup), edited by hand for the 600 most frequent words.
 */
data class VocabWord(
    val id: Int,
    val lemma: String,
    val pos: String,
    val count: Int,
    val root: String,
    val meaning: String,
    val alts: String,
    /** Example place "surah:ayah:word" and that word as written there, with its meaning there. */
    val exLoc: String,
    val exArabic: String,
    val exMeaning: String,
    /** Share of all Quran words covered by this word and every more frequent one, in percent. */
    val coverage: Float,
) {
    val unit: Int get() = (id - 1) / VocabData.UNIT + 1
    val audioKey: String
        get() {
            val p = exLoc.split(':')
            return if (p.size == 3) "%03d_%03d_%03d".format(p[0].toInt(), p[1].toInt(), p[2].toInt()) else ""
        }
    val surah: Int get() = exLoc.substringBefore(':').toIntOrNull() ?: 1
    val ayah: Int get() = exLoc.split(':').getOrNull(1)?.toIntOrNull() ?: 1
    val posTitle: String
        get() = when (pos) {
            "V" -> "феъл"
            "P" -> "ҳарф"
            else -> "исм"
        }
}

class VocabData(context: Context) {
    private val assets = context.applicationContext.assets
    @Volatile private var cached: List<VocabWord>? = null
    var totalWords = 77429
        private set

    suspend fun words(): List<VocabWord> = cached ?: withContext(Dispatchers.IO) {
        cached ?: run {
            val o = JSONObject(assets.open("vocab/words.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
            totalWords = o.optInt("total", 77429)
            val arr = o.getJSONArray("words")
            val list = List(arr.length()) { i ->
                val a = arr.getJSONArray(i)
                VocabWord(
                    id = a.getInt(0), lemma = a.getString(1), pos = a.getString(2), count = a.getInt(3),
                    root = a.getString(4), meaning = a.getString(5), alts = a.getString(6), exLoc = a.getString(7),
                    exArabic = a.getString(8), exMeaning = a.getString(9), coverage = a.getDouble(10).toFloat(),
                )
            }
            cached = list
            list
        }
    }

    /** Word-by-word Tajik meanings of a surah: per ayah, the list of (Arabic word, meaning). */
    suspend fun wordByWord(surah: Int): List<List<Pair<String, String>>> = withContext(Dispatchers.IO) {
        try {
            val arr = org.json.JSONArray(assets.open("wbw_tj/%03d.json".format(surah)).bufferedReader(Charsets.UTF_8).use { it.readText() })
            List(arr.length()) { i ->
                val ay = arr.getJSONArray(i)
                List(ay.length()) { j -> ay.getJSONArray(j).let { it.getString(0) to it.getString(1) } }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    companion object {
        const val UNIT = 25
    }
}

/** Learning state of one word: Leitner box (0 = not learned) and the day it is due again. */
data class WordState(val box: Int, val due: Long)

data class VocabProgress(
    val states: Map<Int, WordState> = emptyMap(),
    val xp: Int = 0,
    val streak: Int = 0,
    val lastDay: Long = 0,
    val newToday: Int = 0,
    val reviewedToday: Int = 0,
    val dailyGoal: Int = 10,
    val bestStreak: Int = 0,
) {
    fun known(id: Int) = (states[id]?.box ?: 0) >= 1
    val learnedCount: Int get() = states.count { it.value.box >= 1 }
    fun dueIds(today: Long): List<Int> = states.filter { it.value.box >= 1 && it.value.due <= today }.keys.sorted()
}

/** Progress of the vocabulary course, kept in its own SharedPreferences file. */
class VocabStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("suluk_vocab", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<VocabProgress> = _state.asStateFlow()

    private fun today() = LocalDate.now().toEpochDay()

    private fun read(): VocabProgress {
        val raw = prefs.getString("states", "") ?: ""
        val map = HashMap<Int, WordState>()
        raw.split(';').forEach { e ->
            val p = e.split(',')
            if (p.size == 3) {
                val id = p[0].toIntOrNull() ?: return@forEach
                map[id] = WordState(p[1].toIntOrNull() ?: 0, p[2].toLongOrNull() ?: 0)
            }
        }
        val last = prefs.getLong("last_day", 0)
        val sameDay = last == today()
        return VocabProgress(
            states = map,
            xp = prefs.getInt("xp", 0),
            streak = if (last >= today() - 1) prefs.getInt("streak", 0) else 0,
            lastDay = last,
            newToday = if (sameDay) prefs.getInt("new_today", 0) else 0,
            reviewedToday = if (sameDay) prefs.getInt("reviewed_today", 0) else 0,
            dailyGoal = prefs.getInt("daily_goal", 10),
            bestStreak = prefs.getInt("best_streak", 0),
        )
    }

    private fun write(p: VocabProgress) {
        val states = p.states.entries.joinToString(";") { "${it.key},${it.value.box},${it.value.due}" }
        prefs.edit()
            .putString("states", states)
            .putInt("xp", p.xp)
            .putInt("streak", p.streak)
            .putLong("last_day", p.lastDay)
            .putInt("new_today", p.newToday)
            .putInt("reviewed_today", p.reviewedToday)
            .putInt("daily_goal", p.dailyGoal)
            .putInt("best_streak", p.bestStreak)
            .apply()
        _state.value = p
    }

    fun refreshDay() {
        _state.value = read()
    }

    fun setDailyGoal(n: Int) = write(_state.value.copy(dailyGoal = n))

    /** Marks a word as studied for the first time (it becomes due tomorrow). */
    fun learned(id: Int) {
        val p = touch(_state.value)
        if ((p.states[id]?.box ?: 0) >= 1) return
        write(p.copy(states = p.states + (id to WordState(1, today() + 1)), newToday = p.newToday + 1, xp = p.xp + 5))
    }

    /** Result of one review question. */
    fun answer(id: Int, correct: Boolean) {
        val p = touch(_state.value)
        val cur = p.states[id] ?: WordState(1, today())
        val box = if (correct) (cur.box + 1).coerceAtMost(INTERVALS.lastIndex) else 1
        val due = today() + INTERVALS[box]
        write(
            p.copy(
                states = p.states + (id to WordState(box, due)),
                xp = p.xp + if (correct) 10 else 1,
                reviewedToday = p.reviewedToday + 1,
            )
        )
    }

    fun addXp(n: Int) {
        val p = touch(_state.value)
        write(p.copy(xp = p.xp + n))
    }

    /** Marks a word as already known (skips to a long interval). */
    fun markKnown(id: Int) {
        val p = touch(_state.value)
        write(p.copy(states = p.states + (id to WordState(5, today() + INTERVALS[5]))))
    }

    fun reset(id: Int) {
        val p = _state.value
        write(p.copy(states = p.states - id))
    }

    /** Updates the day counters and the streak when the first activity of a day happens. */
    private fun touch(p: VocabProgress): VocabProgress {
        val t = today()
        if (p.lastDay == t) return p
        val streak = if (p.lastDay == t - 1) p.streak + 1 else 1
        return p.copy(lastDay = t, streak = streak, newToday = 0, reviewedToday = 0, bestStreak = maxOf(p.bestStreak, streak))
    }

    /** Raw values for backup. */
    fun exportAll(): Map<String, *> = prefs.all

    companion object {
        /** Days until the next review for boxes 0..7. */
        val INTERVALS = intArrayOf(0, 1, 2, 4, 7, 15, 30, 60)
    }
}
