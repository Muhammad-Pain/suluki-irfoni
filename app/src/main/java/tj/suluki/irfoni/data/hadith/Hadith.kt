package tj.suluki.irfoni.data.hadith

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/** A hadith with its Tajik translation (the Forty of an-Nawawi, the Forty Qudsi). */
data class TranslatedHadith(
    val collection: String,
    val number: Int,
    val title: String,
    val arabic: String,
    val tajik: String,
    val source: String,
    val lesson: String,
)

/** One book (kitab) of Sahih al-Bukhari or Sahih Muslim. */
data class HadithBook(val id: Int, val title: String, val arabicTitle: String, val count: Int, val first: Int, val last: Int)

data class ArabicHadith(val number: Int, val arabic: String)

class HadithRepository(context: Context) {
    private val assets = context.applicationContext.assets
    private val translated = HashMap<String, List<TranslatedHadith>>()
    private val books = HashMap<String, List<HadithBook>>()
    private val chapters = LruCache<String, List<ArabicHadith>>(6)

    suspend fun translated(collection: String): List<TranslatedHadith> = translated[collection] ?: withContext(Dispatchers.IO) {
        val arr = JSONArray(assets.open("hadith/$collection.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        val list = List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            TranslatedHadith(collection, o.getInt("n"), o.getString("t"), o.getString("ar"), o.getString("tj"), o.getString("src"), o.optString("l"))
        }
        translated[collection] = list
        list
    }

    suspend fun books(collection: String): List<HadithBook> = books[collection] ?: withContext(Dispatchers.IO) {
        val arr = JSONArray(assets.open("hadith/$collection/index.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        val list = List(arr.length()) { i ->
            val a = arr.getJSONArray(i)
            HadithBook(a.getInt(0), a.getString(1), a.getString(2), a.getInt(3), a.getInt(4), a.getInt(5))
        }
        books[collection] = list
        list
    }

    suspend fun chapter(collection: String, book: Int): List<ArabicHadith> {
        val key = "$collection/$book"
        chapters.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val o = org.json.JSONObject(assets.open("hadith/$collection/%03d.json".format(book)).bufferedReader(Charsets.UTF_8).use { it.readText() })
            val h = o.getJSONArray("h")
            val list = List(h.length()) { i -> h.getJSONArray(i).let { ArabicHadith(it.getInt(0), it.getString(1)) } }
            chapters.put(key, list)
            list
        }
    }

    /** Search the whole collection in Arabic (diacritics ignored). */
    suspend fun search(collection: String, query: String, limit: Int = 60): List<Pair<HadithBook, ArabicHadith>> = withContext(Dispatchers.Default) {
        val q = plain(query)
        if (q.length < 2) return@withContext emptyList()
        val out = ArrayList<Pair<HadithBook, ArabicHadith>>()
        for (b in books(collection)) {
            for (h in chapter(collection, b.id)) {
                if (plain(h.arabic).contains(q)) {
                    out += b to h
                    if (out.size >= limit) return@withContext out
                }
            }
        }
        out
    }

    companion object {
        /** Arabic without diacritics, tatweel and hamza/alif variants, for searching. */
        fun plain(s: String): String {
            val sb = StringBuilder(s.length)
            for (ch in s) {
                val c = ch.code
                if (c in 0x064B..0x065F || c == 0x0670 || c == 0x0640 || c in 0x06D6..0x06ED) continue
                sb.append(
                    when (ch) {
                        'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                        'ى' -> 'ي'
                        'ة' -> 'ه'
                        else -> ch
                    }
                )
            }
            return sb.toString()
        }
    }
}
