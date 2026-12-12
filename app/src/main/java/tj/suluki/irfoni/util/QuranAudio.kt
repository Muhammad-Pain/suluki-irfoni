package tj.suluki.irfoni.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** [everyayah]: folder on everyayah.com (files SSSAAA.mp3) instead of the islamic.network CDN. */
data class Reciter(val id: String, val name: String, val bitrates: List<Int>, val everyayah: String = "")

/** Shaykh al-Husary's teaching recitation: slow, with a pause after each ayah for the student to repeat. */
const val TEACHER_RECITER = "everyayah.husary_muallim"

val Reciters = listOf(
    Reciter("ar.alafasy", "Мишорӣ Рошид ал-Афосӣ", listOf(128, 64)),
    Reciter(TEACHER_RECITER, "Ҳусарӣ — муаллим (бо таваққуф барои такрор)", listOf(128), everyayah = "Husary_Muallim_128kbps"),
    Reciter("ar.husary", "Маҳмуд Халил ал-Ҳусарӣ (таълимӣ)", listOf(128, 64)),
    Reciter("ar.minshawi", "Муҳаммад Сиддиқ ал-Миншовӣ", listOf(128, 64)),
    Reciter("ar.abdulbasitmurattal", "Абдулбосит Абдуссамад", listOf(192, 64)),
    Reciter("ar.abdurrahmaansudais", "Абдурраҳмон ас-Судайс", listOf(192, 64)),
)

data class PlayerState(
    val playingGlobal: Int = 0,
    val isPlaying: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val repeatLeft: Int = 0,
)

data class DownloadState(val surah: Int = 0, val done: Int = 0, val total: Int = 0, val running: Boolean = false, val error: String? = null)

/**
 * Ayah-by-ayah Quran audio. Plays a downloaded file when present, otherwise streams.
 * Internet is used only here, and only when the user presses play or download.
 */
class QuranAudio(private val context: Context, private val scope: CoroutineScope) {
    private var player: MediaPlayer? = null
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()
    private val _download = MutableStateFlow(DownloadState())
    val download: StateFlow<DownloadState> = _download.asStateFlow()
    private var downloadJob: Job? = null

    private var queue: List<Int> = emptyList()
    private var queuePos = 0
    private var repeatEach = 1
    private var reciter: Reciter = Reciters.first()
    private var bitrateIndex = 0

    private fun dir(r: Reciter) = File(context.filesDir, "quran_audio/${r.id}").apply { mkdirs() }
    fun localFile(r: Reciter, global: Int) = File(dir(r), "$global.mp3")
    private fun url(r: Reciter, br: Int, global: Int): String {
        if (r.everyayah.isNotEmpty()) {
            val (s, a) = surahAyah(global)
            return "https://everyayah.com/data/${r.everyayah}/%03d%03d.mp3".format(s, a)
        }
        return "https://cdn.islamic.network/quran/audio/$br/${r.id}/$global.mp3"
    }

    companion object {
        private val AYAHS = intArrayOf(
            7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135, 112, 78, 118, 64, 77, 227,
            93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96,
            29, 22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17,
            19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
        )

        /** Global ayah number (1..6236) → surah and ayah. */
        fun surahAyah(global: Int): Pair<Int, Int> {
            var g = global
            for (i in AYAHS.indices) {
                if (g <= AYAHS[i]) return (i + 1) to g
                g -= AYAHS[i]
            }
            return 114 to 6
        }
    }

    fun isSurahDownloaded(reciterId: String, from: Int, count: Int): Boolean {
        val r = Reciters.firstOrNull { it.id == reciterId } ?: return false
        return (from until from + count).all { localFile(r, it).length() > 0 }
    }

    /** Play [globals] in order, starting at [startIndex], each ayah [repeat] times. */
    fun play(reciterId: String, globals: List<Int>, startIndex: Int, repeat: Int) {
        reciter = Reciters.firstOrNull { it.id == reciterId } ?: Reciters.first()
        queue = globals
        queuePos = startIndex.coerceIn(0, (globals.size - 1).coerceAtLeast(0))
        repeatEach = repeat.coerceAtLeast(1)
        if (queue.isEmpty()) return
        startCurrent(repeatEach)
    }

    private fun startCurrent(repeatLeft: Int) {
        val global = queue.getOrNull(queuePos) ?: return stop()
        bitrateIndex = 0
        _state.value = PlayerState(global, isPlaying = true, loading = true, repeatLeft = repeatLeft)
        prepare(global, repeatLeft)
    }

    private fun prepare(global: Int, repeatLeft: Int) {
        release()
        val local = localFile(reciter, global)
        val source = if (local.length() > 0) local.absolutePath else url(reciter, reciter.bitrates[bitrateIndex], global)
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
            )
            mp.setDataSource(source)
            mp.setOnPreparedListener {
                _state.value = _state.value.copy(loading = false, error = null)
                it.start()
            }
            mp.setOnCompletionListener { onComplete(global, repeatLeft) }
            mp.setOnErrorListener { _, _, _ ->
                if (local.length() == 0L && bitrateIndex < reciter.bitrates.lastIndex) {
                    bitrateIndex++
                    prepare(global, repeatLeft)
                } else {
                    _state.value = PlayerState(global, isPlaying = false, error = "Аудио бор нашуд. Интернетро санҷед ё сураро пешакӣ боргирӣ кунед.")
                    release()
                }
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            _state.value = PlayerState(global, isPlaying = false, error = "Хатои аудио: ${e.message ?: ""}")
            release()
        }
    }

    private fun onComplete(global: Int, repeatLeft: Int) {
        if (repeatLeft > 1) {
            _state.value = _state.value.copy(repeatLeft = repeatLeft - 1)
            prepare(global, repeatLeft - 1)
            return
        }
        queuePos++
        if (queuePos < queue.size) startCurrent(repeatEach) else stop()
    }

    fun pause() {
        player?.let { if (it.isPlaying) it.pause() }
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun resume() {
        val p = player
        if (p != null) {
            p.start()
            _state.value = _state.value.copy(isPlaying = true)
        } else if (queue.isNotEmpty()) {
            startCurrent(repeatEach)
        }
    }

    fun stop() {
        release()
        _state.value = PlayerState()
    }

    private fun release() {
        player?.let {
            try {
                it.setOnCompletionListener(null)
                it.reset()
                it.release()
            } catch (_: Exception) {
            }
        }
        player = null
    }

    fun downloadSurah(reciterId: String, surah: Int, from: Int, count: Int) {
        if (downloadJob?.isActive == true) return
        val r = Reciters.firstOrNull { it.id == reciterId } ?: Reciters.first()
        downloadJob = scope.launch {
            _download.value = DownloadState(surah, 0, count, running = true)
            var failed: String? = null
            for (i in 0 until count) {
                if (!isActive) break
                val g = from + i
                val f = localFile(r, g)
                if (f.length() == 0L) {
                    val ok = withContext(Dispatchers.IO) { fetch(r, g, f) }
                    if (!ok) {
                        failed = "Боргирӣ қатъ шуд. Интернетро санҷед."
                        break
                    }
                }
                _download.value = DownloadState(surah, i + 1, count, running = true)
            }
            _download.value = _download.value.copy(running = false, error = failed)
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        _download.value = _download.value.copy(running = false)
    }

    private fun fetch(r: Reciter, global: Int, target: File): Boolean {
        for (br in r.bitrates) {
            try {
                val conn = URL(url(r, br, global)).openConnection() as HttpURLConnection
                conn.connectTimeout = 15_000
                conn.readTimeout = 30_000
                if (conn.responseCode != 200) {
                    conn.disconnect()
                    continue
                }
                val tmp = File(target.parentFile, target.name + ".part")
                conn.inputStream.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                conn.disconnect()
                return tmp.renameTo(target)
            } catch (_: Exception) {
            }
        }
        return false
    }

    fun downloadedBytes(): Long = File(context.filesDir, "quran_audio").walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun deleteAll() {
        File(context.filesDir, "quran_audio").deleteRecursively()
    }
}
