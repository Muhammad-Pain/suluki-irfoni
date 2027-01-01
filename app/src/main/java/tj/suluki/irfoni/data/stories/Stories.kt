package tj.suluki.irfoni.data.stories

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A group of stories: the life of the Prophet (s), stories he told, the companions, the masters of the path. */
data class StoryCollection(val id: String, val title: String, val subtitle: String, val count: Int)

data class Story(
    val id: String,
    val collection: String,
    val group: String,
    val title: String,
    val body: String,
    val lesson: String,
    val source: String,
) {
    val paragraphs: List<String> get() = body.split('\n')
}

/** Text of a story in Russian: title, body, lesson. */
data class StoryText(val title: String, val body: String, val lesson: String)

data class StoryBook(
    val collections: List<StoryCollection>,
    val stories: List<Story>,
    val russian: Map<String, StoryText> = emptyMap(),
    /** Seconds at which the parts of a recording begin (title, paragraphs, lesson) and its length, by language and story. */
    val times: Map<String, Map<String, List<Float>>> = emptyMap(),
) {
    private val byId = stories.associateBy { it.id }
    fun story(id: String): Story? = byId[id]
    fun of(collection: String): List<Story> = stories.filter { it.collection == collection }

    /** The story before and after this one within its own collection. */
    fun neighbours(id: String): Pair<Story?, Story?> {
        val s = byId[id] ?: return null to null
        val list = of(s.collection)
        val i = list.indexOfFirst { it.id == id }
        return list.getOrNull(i - 1) to list.getOrNull(i + 1)
    }

    /** One story a day, the same for the whole day. */
    fun ofTheDay(epochDay: Long): Story? = if (stories.isEmpty()) null else stories[(epochDay % stories.size).toInt()]
}

/** Stories in Tajik from assets/stories/stories.json, and which of them have been read. */
class StoryRepository(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("suluk_stories", Context.MODE_PRIVATE)
    private val lock = Mutex()
    @Volatile private var book: StoryBook? = null

    private val _read = MutableStateFlow(prefs.getStringSet("read", emptySet())?.toSet() ?: emptySet())
    val read: StateFlow<Set<String>> = _read.asStateFlow()

    private val _font = MutableStateFlow(prefs.getFloat("font", 1f))
    /** Text size of a story, 0.85–1.5. */
    val font: StateFlow<Float> = _font.asStateFlow()

    fun setFont(f: Float) {
        val v = f.coerceIn(0.85f, 1.5f)
        _font.value = v
        prefs.edit().putFloat("font", v).apply()
    }

    private val _listen = MutableStateFlow(
        StoryListen(
            lang = prefs.getString("lang", "tj") ?: "tj",
            speed = prefs.getFloat("speed", 1f),
            chain = prefs.getBoolean("chain", false),
            ney = prefs.getBoolean("ney", false),
        ),
    )
    /** How the stories are listened to. */
    val listen: StateFlow<StoryListen> = _listen.asStateFlow()

    fun setListen(l: StoryListen) {
        _listen.value = l
        prefs.edit().putString("lang", l.lang).putFloat("speed", l.speed).putBoolean("chain", l.chain).putBoolean("ney", l.ney).apply()
    }

    private fun json(name: String) = JSONObject(app.assets.open("stories/$name").bufferedReader(Charsets.UTF_8).use { it.readText() })

    suspend fun book(): StoryBook = book ?: lock.withLock {
        book ?: withContext(Dispatchers.IO) {
            val root = json("stories.json")
            val cols = root.getJSONArray("collections")
            val collections = List(cols.length()) { i ->
                val o = cols.getJSONObject(i)
                StoryCollection(o.getString("id"), o.getString("t"), o.getString("sub"), o.getInt("n"))
            }
            val arr = root.getJSONArray("stories")
            val stories = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Story(o.getString("id"), o.getString("c"), o.getString("g"), o.getString("t"), o.getString("b"), o.getString("l"), o.getString("s"))
            }
            val russian = runCatching {
                val o = json("ru.json")
                o.keys().asSequence().associateWith { k -> o.getJSONObject(k).let { StoryText(it.getString("t"), it.getString("b"), it.getString("l")) } }
            }.getOrDefault(emptyMap())
            val times = runCatching {
                val o = json("times.json")
                o.keys().asSequence().associateWith { lang ->
                    val l = o.getJSONObject(lang)
                    l.keys().asSequence().associateWith { k -> l.getJSONArray(k).let { a -> List(a.length()) { a.getDouble(it).toFloat() } } }
                }
            }.getOrDefault(emptyMap())
            StoryBook(collections, stories, russian, times).also { book = it }
        }
    }

    fun markRead(id: String) {
        if (id in _read.value) return
        val next = _read.value + id
        _read.value = next
        prefs.edit().putStringSet("read", next).apply()
    }
}

/** [lang] "tj" or "ru", [speed] of the voice, [chain] = go on with the next story, [ney] = soft ney under the voice. */
data class StoryListen(val lang: String = "tj", val speed: Float = 1f, val chain: Boolean = false, val ney: Boolean = false)
