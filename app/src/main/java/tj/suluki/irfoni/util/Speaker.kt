package tj.suluki.irfoni.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class SpeechStatus { IDLE, LOADING, READY, NO_ARABIC, NO_ENGINE }

/**
 * Arabic pronunciation for duas, zikrs and the reading course.
 *
 * Uses the phone's own text-to-speech engine with an Arabic voice (works offline once the
 * voice is installed). Quran words in the course use real recitation: a bundled clip when the
 * build included it, otherwise streamed, and the TTS voice as a last resort.
 */
class Speaker(context: Context) {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var clip: MediaPlayer? = null
    private var pending: Triple<String, String, Float>? = null
    private var clipSeq = 0

    private val _status = MutableStateFlow(SpeechStatus.IDLE)
    val status: StateFlow<SpeechStatus> = _status.asStateFlow()

    /** Id of the item being spoken right now (null when silent). */
    private val _speaking = MutableStateFlow<String?>(null)
    val speaking: StateFlow<String?> = _speaking.asStateFlow()

    /** Id of the item whose Quran recitation is playing through [QuranAudio]. */
    val quranOwner = MutableStateFlow<String?>(null)

    fun prepare() {
        if (tts != null) return
        _status.value = SpeechStatus.LOADING
        tts = try {
            TextToSpeech(app) { st -> main.post { onInit(st) } }
        } catch (_: Exception) {
            _status.value = SpeechStatus.NO_ENGINE
            null
        }
    }

    /** Re-checks the engine, e.g. after the user installed an Arabic voice. */
    fun retry() {
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        _status.value = SpeechStatus.IDLE
        prepare()
    }

    private fun onInit(st: Int) {
        val t = tts ?: return
        if (st != TextToSpeech.SUCCESS) {
            _status.value = SpeechStatus.NO_ENGINE
            pending = null
            _speaking.value = null
            return
        }
        val ok = listOf(Locale("ar"), Locale("ar", "SA"), Locale("ar", "EG"), Locale("ar", "AE")).any { loc ->
            val r = try {
                t.setLanguage(loc)
            } catch (_: Exception) {
                TextToSpeech.LANG_NOT_SUPPORTED
            }
            r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
        }
        if (!ok) {
            _status.value = SpeechStatus.NO_ARABIC
            pending = null
            _speaking.value = null
            return
        }
        applyVoice(t)
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) = finished(utteranceId, last = utteranceId?.endsWith(END) == true)
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finished(utteranceId, last = true)
            override fun onError(utteranceId: String?, errorCode: Int) = finished(utteranceId, last = true)
            override fun onStop(utteranceId: String?, interrupted: Boolean) = finished(utteranceId, last = true)
        })
        _status.value = SpeechStatus.READY
        pending?.let { (text, id, rate) ->
            pending = null
            speak(text, id, rate)
        }
    }

    private fun finished(utteranceId: String?, last: Boolean) {
        if (!last || utteranceId == null) return
        val id = utteranceId.substringBeforeLast('#')
        main.post { if (_speaking.value == id) _speaking.value = null }
    }

    /** Speaks [text] in Arabic. [rate] 1.0 is normal; lower is slower. */
    fun speak(text: String, id: String, rate: Float) {
        clipSeq++
        stopClip()
        val t = tts
        when (_status.value) {
            SpeechStatus.IDLE, SpeechStatus.LOADING -> {
                pending = Triple(text, id, rate)
                _speaking.value = id
                prepare()
                return
            }
            SpeechStatus.NO_ARABIC, SpeechStatus.NO_ENGINE -> {
                _speaking.value = null
                return
            }
            SpeechStatus.READY -> Unit
        }
        if (t == null) return
        val clean = clean(text)
        if (clean.isBlank()) return
        t.setSpeechRate(rate.coerceIn(0.3f, 1.5f))
        val max = try {
            TextToSpeech.getMaxSpeechInputLength().coerceAtMost(3000)
        } catch (_: Exception) {
            3000
        }
        val chunks = chunk(clean, max)
        _speaking.value = id
        chunks.forEachIndexed { i, c ->
            val uid = if (i == chunks.lastIndex) "$id$END" else "$id#$i"
            t.speak(c, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, uid)
        }
    }

    /** Plays one Quran word (or several, space-separated keys) by a reciter. */
    fun playWord(key: String, fallbackText: String, id: String, rate: Float) =
        playWords(key.split(' ').filter { it.isNotBlank() }, fallbackText, id, rate)

    /**
     * Plays reciter word clips one after another. [keys] are "SSS_AAA_WWW" (surah, ayah, word).
     * Each clip: bundled asset first, then the online word-audio library; if none plays, the TTS voice.
     */
    fun playWords(keys: List<String>, fallbackText: String, id: String, rate: Float) {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        stopClip()
        if (keys.isEmpty()) {
            speak(fallbackText, id, rate)
            return
        }
        _speaking.value = id
        clipSeq++
        playClip(keys, 0, 0, fallbackText, id, rate, clipSeq)
    }

    private fun playClip(keys: List<String>, index: Int, played: Int, fallbackText: String, id: String, rate: Float, seq: Int) {
        if (seq != clipSeq || _speaking.value != id) return
        if (index >= keys.size) {
            stopClip()
            if (played == 0) speak(fallbackText, id, rate) else if (_speaking.value == id) _speaking.value = null
            return
        }
        val key = keys[index]
        val mp = MediaPlayer()
        clip = mp
        val next = { ok: Boolean -> main.post { playClip(keys, index + 1, played + if (ok) 1 else 0, fallbackText, id, rate, seq) } }
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
            )
            val afd = try {
                app.assets.openFd("wbw/$key.mp3")
            } catch (_: Exception) {
                null
            }
            if (afd != null) {
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
            } else {
                mp.setDataSource("https://audio.qurancdn.com/wbw/$key.mp3")
            }
            mp.setOnPreparedListener { it.start() }
            mp.setOnCompletionListener {
                releaseOnly(it)
                next(true)
            }
            mp.setOnErrorListener { p, _, _ ->
                releaseOnly(p)
                next(false)
                true
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            releaseOnly(mp)
            next(false)
        }
    }

    private fun releaseOnly(p: MediaPlayer) {
        try {
            p.setOnCompletionListener(null)
            p.setOnErrorListener(null)
            p.reset()
            p.release()
        } catch (_: Exception) {
        }
        if (clip === p) clip = null
    }

    fun hasBundledWord(key: String): Boolean = try {
        app.assets.openFd("wbw/$key.mp3").close()
        true
    } catch (_: Exception) {
        false
    }

    fun stop() {
        clipSeq++
        pending = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        stopClip()
        _speaking.value = null
    }

    private fun stopClip() {
        clip?.let {
            try {
                it.setOnCompletionListener(null)
                it.setOnErrorListener(null)
                it.reset()
                it.release()
            } catch (_: Exception) {
            }
        }
        clip = null
    }

    /** Voice name chosen in settings ("" = pick the best Arabic voice automatically). */
    var preferredVoice: String = ""
        set(value) {
            field = value
            tts?.let { if (_status.value == SpeechStatus.READY) applyVoice(it) }
        }

    /** Arabic voices installed on the phone, best first. */
    fun arabicVoices(): List<Voice> = try {
        tts?.voices.orEmpty()
            .filter { it.locale.language == "ar" && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
            .sortedWith(compareBy<Voice>({ it.isNetworkConnectionRequired }, { -it.quality }, { it.latency }, { it.name }))
    } catch (_: Exception) {
        emptyList()
    }

    private fun applyVoice(t: TextToSpeech) {
        val voices = arabicVoices()
        val chosen = voices.firstOrNull { it.name == preferredVoice } ?: voices.firstOrNull { !it.isNetworkConnectionRequired }
        if (chosen != null) {
            try {
                t.setVoice(chosen)
            } catch (_: Exception) {
            }
        }
    }

    /** Opens the screen that installs an Arabic voice, or Google TTS when no engine exists. */
    fun openInstall(context: Context) {
        val tries = if (_status.value == SpeechStatus.NO_ENGINE) {
            listOf(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$GOOGLE_TTS")),
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$GOOGLE_TTS")),
            )
        } else {
            listOf(
                Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
                Intent("com.android.settings.TTS_SETTINGS"),
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$GOOGLE_TTS")),
            )
        }
        for (i in tries) {
            try {
                context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
    }

    companion object {
        private const val END = "#end"
        const val GOOGLE_TTS = "com.google.android.tts"

        /** Removes Quran annotation marks, verse numbers and brackets that TTS would read aloud or stumble on. */
        fun clean(text: String): String {
            val src = text.replace("ىٰ", "ى").replace('ٱ', 'ا').replace("…", "، ")
            val sb = StringBuilder(src.length)
            for (ch in src) {
                val c = ch.code
                when {
                    c == 0x06DD -> sb.append("، ") // end-of-ayah sign
                    c in 0x06D6..0x06ED -> Unit // pause marks, small high letters, sajda sign
                    c == 0x0670 -> sb.append('ا') // dagger alif
                    c == 0x0640 -> Unit // tatweel
                    c in 0x0660..0x0669 || c in 0x06F0..0x06F9 || ch in '0'..'9' -> Unit
                    ch in "()[]{}«»\"*·•" -> sb.append(' ')
                    else -> sb.append(ch)
                }
            }
            return sb.toString().replace(Regex("\\s*،\\s*(،\\s*)+"), "، ").replace(Regex("\\s+"), " ").trim().trim('،').trim()
        }

        private fun chunk(text: String, max: Int): List<String> {
            if (text.length <= max) return listOf(text)
            val out = ArrayList<String>()
            var rest = text
            while (rest.length > max) {
                var cut = rest.lastIndexOf('،', max)
                if (cut < max / 2) cut = rest.lastIndexOf(' ', max)
                if (cut <= 0) cut = max
                out += rest.substring(0, cut + 1).trim()
                rest = rest.substring(cut + 1)
            }
            if (rest.isNotBlank()) out += rest.trim()
            return out
        }
    }
}
