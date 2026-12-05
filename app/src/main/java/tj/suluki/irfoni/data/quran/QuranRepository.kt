package tj.suluki.irfoni.data.quran

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

data class SurahInfo(
    val number: Int,
    val arabicName: String,
    val name: String,
    val meaning: String,
    val place: String,
    val ayahCount: Int,
    /** Global (1..6236) number of the first ayah — used for audio file names. */
    val globalStart: Int,
    val summary: String,
)

data class Ayah(
    val surah: Int,
    val number: Int,
    val arabic: String,
    val reading: String,
    val meaning: String,
    val global: Int,
)

/** Reads the bundled Quran (Tanzil Arabic text, QuranEnc Tajik translation, generated Tajik reading) from assets. */
class QuranRepository(context: Context) {
    private val assets = context.applicationContext.assets
    private val cache = LruCache<Int, List<Ayah>>(12)

    val index: List<SurahInfo> by lazy {
        val arr = JSONArray(assets.open("quran/index.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SurahInfo(
                number = o.getInt("n"),
                arabicName = o.getString("ar"),
                name = o.getString("tj"),
                meaning = o.getString("m"),
                place = o.getString("p"),
                ayahCount = o.getInt("c"),
                globalStart = o.getInt("g"),
                summary = o.getString("s"),
            )
        }
    }

    fun info(n: Int): SurahInfo? = index.getOrNull(n - 1)

    suspend fun surah(n: Int): List<Ayah> = withContext(Dispatchers.IO) {
        cache.get(n) ?: run {
            val info = info(n) ?: return@run emptyList()
            val text = assets.open("quran/%03d.json".format(n)).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val v = org.json.JSONObject(text).getJSONArray("v")
            val list = List(v.length()) { i ->
                val a = v.getJSONArray(i)
                Ayah(n, i + 1, a.getString(0), a.getString(1), a.getString(2), info.globalStart + i)
            }
            cache.put(n, list)
            list
        }
    }

    /** Simple search over Tajik meaning and reading (used by global search); scans surahs lazily. */
    suspend fun search(query: String, limit: Int = 40): List<Ayah> = withContext(Dispatchers.Default) {
        val q = query.trim().lowercase()
        if (q.length < 3) return@withContext emptyList()
        val out = ArrayList<Ayah>()
        for (s in 1..114) {
            for (a in surah(s)) {
                if (a.meaning.lowercase().contains(q) || a.reading.lowercase().contains(q)) {
                    out += a
                    if (out.size >= limit) return@withContext out
                }
            }
        }
        out
    }

    companion object {
        const val CREDIT =
            "Матни арабӣ: Tanzil.net (Tanzil Quran Text, CC BY 3.0). Тарҷумаи тоҷикӣ: QuranEnc.com — тарҷумаи «Ориф» (IslamHouse). " +
                "Хониши тоҷикӣ бо барнома аз рӯи қоидаҳо сохта шудааст ва танҳо ёрдамчист; хониши дурустро аз қорӣ омӯзед. " +
                "Аудио: Islamic Network CDN (EveryAyah)."
    }
}
