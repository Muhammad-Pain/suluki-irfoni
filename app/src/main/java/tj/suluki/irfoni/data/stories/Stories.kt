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
    /** The whole text as it is read aloud. */
    val spoken: String get() = "$title.\n$body\nИбрат: $lesson"
}

data class StoryBook(val collections: List<StoryCollection>, val stories: List<Story>) {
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

    /** While true, the next story starts by itself when one has been read aloud to the end. */
    @Volatile var chain: Boolean = false

    suspend fun book(): StoryBook = book ?: lock.withLock {
        book ?: withContext(Dispatchers.IO) {
            val root = JSONObject(app.assets.open("stories/stories.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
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
            StoryBook(collections, stories).also { book = it }
        }
    }

    fun markRead(id: String) {
        if (id in _read.value) return
        val next = _read.value + id
        _read.value = next
        prefs.edit().putStringSet("read", next).apply()
    }
}
