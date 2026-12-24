package tj.suluki.irfoni.util

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.util.zip.ZipInputStream

/** A calm piece for zikr and muraqaba: one of the app's own (assets/music) or a sound of the user (files/my_sounds). */
data class Track(val id: String, val title: String, val hint: String, val asset: String? = null, val path: String? = null) {
    val mine get() = path != null
}

/** Own pieces. The ney is played from free (CC0) flute recordings; melodies, sea and wind were made for this app. */
val OwnTracks = listOf(
    Track("sahar", "Найи саҳар", "най дар хомӯшии субҳ", asset = "music/sahar.ogg"),
    Track("chang", "Най ва чанг", "най бо торҳои нарм", asset = "music/chang.ogg"),
    Track("doira", "Най ва дойра", "зарби оҳиста, мисли дил", asset = "music/doira.ogg"),
    Track("bahr", "Баҳр ва нур", "мавҷи баҳр ва садои осмонӣ", asset = "music/bahr.ogg"),
    Track("sahro", "Сукути саҳро", "садои дароз ва найи дур", asset = "music/sahro.ogg"),
)

/**
 * «Садоҳои ман»: sounds that belong to the user and stay on the phone. They can be added from any audio or video file,
 * or as a pack: a zip with list.json (file, title, hint), the pieces, and recorded bead sounds tick_<name>_<n>.ogg.
 */
class MySounds(private val context: Context, scope: CoroutineScope, private val onTicks: (Map<String, List<File>>) -> Unit) {
    private val dir = File(context.filesDir, "my_sounds").apply { mkdirs() }
    private val index = File(dir, "list.json")
    private val lock = Mutex()
    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            lock.withLock { publish(read()) }
            useTicks()
        }
    }

    /** The recorded bead sounds of a pack, if one has been added. */
    private fun useTicks() {
        val ticks = dir.listFiles().orEmpty().filter { it.name.startsWith("tick_") && it.length() > 0 }.sortedBy { it.name }
            .groupBy { it.name.removePrefix("tick_").substringBeforeLast('_') }
        if (ticks.isNotEmpty()) onTicks(ticks)
    }

    fun find(id: String): Track? = OwnTracks.firstOrNull { it.id == id } ?: _tracks.value.firstOrNull { it.id == id }

    private fun read(): JSONArray = runCatching { JSONArray(index.readText()) }.getOrDefault(JSONArray())

    private fun publish(a: JSONArray) {
        _tracks.value = (0 until a.length()).map { a.getJSONObject(it) }.mapNotNull { o ->
            val f = File(dir, o.getString("file"))
            if (f.length() > 0) Track("my:" + f.name, o.optString("title", f.nameWithoutExtension), o.optString("hint", "садои шумо"), path = f.absolutePath) else null
        }
    }

    private fun write(a: JSONArray) {
        val tmp = File(dir, "list.tmp")
        tmp.writeText(a.toString())
        tmp.renameTo(index)
        publish(a)
    }

    /** Reads a pack. Only plain file names and sensible sizes are taken. Returns the names of the new pieces. */
    private fun addPack(uri: Uri): List<String> {
        val good = Regex("[A-Za-z0-9_-]{1,40}\\.(ogg|m4a|mp3)")
        val got = mutableListOf<String>()
        var list: JSONArray? = null
        context.contentResolver.openInputStream(uri)!!.use { raw ->
            ZipInputStream(raw.buffered()).use { zip ->
                var e = zip.nextEntry
                var count = 0
                while (e != null && count++ < 60) {
                    val name = e.name
                    if (name == "list.json") {
                        list = JSONArray(String(zip.readUpTo(64 * 1024), Charsets.UTF_8))
                    } else if (good.matches(name)) {
                        val part = File(dir, "$name.part")
                        val size = part.outputStream().use { zip.copyUpTo(it, 60L * 1024 * 1024) }
                        if (size > 0 && hasSound(part) && part.renameTo(File(dir, name))) got += name else part.delete()
                    }
                    e = zip.nextEntry
                }
            }
        }
        val pack = list ?: JSONArray()
        val named = (0 until pack.length()).map { pack.getJSONObject(it) }.filter { it.optString("file") in got }
        val names = named.map { it.getString("file") }
        val old = read()
        val all = JSONArray()
        named.forEach { all.put(it) }
        for (i in 0 until old.length()) if (old.getJSONObject(i).getString("file") !in names) all.put(old.getJSONObject(i))
        write(all)
        return names
    }

    private fun java.io.InputStream.readUpTo(max: Int): ByteArray = java.io.ByteArrayOutputStream().also { copyUpTo(it, max.toLong()) }.toByteArray()

    private fun java.io.InputStream.copyUpTo(out: java.io.OutputStream, max: Long): Long {
        val buf = ByteArray(16 * 1024)
        var n = 0L
        while (true) {
            val k = read(buf)
            if (k < 0) return n
            n += k
            if (n > max) return -1
            out.write(buf, 0, k)
        }
    }

    /** Adds the sound of an audio or video file, or a whole pack. Returns the new track (the first of a pack), or null when the file has no usable sound. */
    suspend fun add(uri: Uri): Track? = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        val shown = runCatching {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull().orEmpty()
        val type = cr.getType(uri).orEmpty()
        if (type.contains("zip") || shown.endsWith(".zip", ignoreCase = true)) {
            val names = lock.withLock { runCatching { addPack(uri) }.getOrDefault(emptyList()) }
            useTicks()
            return@withContext names.firstOrNull()?.let { n -> _tracks.value.firstOrNull { it.id == "my:$n" } }
        }
        val id = System.currentTimeMillis()
        val video = type.startsWith("video/")
        var file = File(dir, "u_$id.m4a")
        val ok = if (video && extractAudio(uri, file)) true else {
            file = File(dir, "u_$id." + (shown.substringAfterLast('.', "").lowercase().takeIf { it.length in 2..4 && it.all(Char::isLetterOrDigit) } ?: "mp3"))
            runCatching {
                cr.openInputStream(uri)!!.use { i -> file.outputStream().use { o -> i.copyTo(o) } }
                hasSound(file)
            }.getOrDefault(false)
        }
        if (!ok) {
            file.delete()
            return@withContext null
        }
        val title = shown.substringBeforeLast('.').replace('_', ' ').trim().take(40).ifBlank { "Садои ман" }
        lock.withLock {
            val a = read()
            a.put(JSONObject().put("file", file.name).put("title", title).put("hint", if (video) "аз видеои шумо" else "садои шумо"))
            write(a)
        }
        _tracks.value.firstOrNull { it.path == file.absolutePath }
    }

    suspend fun rename(id: String, title: String) = edit { a ->
        for (i in 0 until a.length()) if ("my:" + a.getJSONObject(i).getString("file") == id) a.getJSONObject(i).put("title", title.trim().take(40))
        a
    }

    suspend fun remove(id: String) = edit { a ->
        val rest = JSONArray()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            if ("my:" + o.getString("file") == id) File(dir, o.getString("file")).delete() else rest.put(o)
        }
        rest
    }

    private suspend fun edit(change: (JSONArray) -> JSONArray) = withContext(Dispatchers.IO) { lock.withLock { write(change(read())) } }

    private fun hasSound(f: File): Boolean {
        val x = MediaExtractor()
        return try {
            x.setDataSource(f.absolutePath)
            (0 until x.trackCount).any { x.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/") }
        } catch (e: Exception) {
            false
        } finally {
            x.release()
        }
    }

    /** Copies only the sound out of a video, without changing it. Works for AAC, which almost every phone video has. */
    private fun extractAudio(uri: Uri, out: File): Boolean {
        val x = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false
        return try {
            x.setDataSource(context, uri, null)
            val t = (0 until x.trackCount).firstOrNull { x.getTrackFormat(it).getString(MediaFormat.KEY_MIME) == MediaFormat.MIMETYPE_AUDIO_AAC } ?: return false
            x.selectTrack(t)
            val m = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = m
            val track = m.addTrack(x.getTrackFormat(t))
            m.start()
            started = true
            val buf = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            while (true) {
                val n = x.readSampleData(buf, 0)
                if (n < 0) break
                info.set(0, n, x.sampleTime.coerceAtLeast(0), if (x.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                m.writeSampleData(track, buf, info)
                x.advance()
            }
            m.stop()
            started = false
            out.length() > 4096
        } catch (e: Exception) {
            false
        } finally {
            if (started) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            x.release()
        }
    }
}
