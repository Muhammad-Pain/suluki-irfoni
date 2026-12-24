package tj.suluki.irfoni.util

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Reads Tajik texts aloud with the phone's voice (an "audiobook" for articles and stories).
 * A Tajik voice is used when the phone has one; otherwise a Russian voice reads the Cyrillic text,
 * with the Tajik letters mapped to their nearest Russian sounds.
 */
class ReadAloud(context: Context) {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private var russian = false
    private var pending: Pair<String, String>? = null

    private val _speaking = MutableStateFlow<String?>(null)
    val speaking: StateFlow<String?> = _speaking.asStateFlow()

    private val _finished = MutableSharedFlow<String>(extraBufferCapacity = 4)
    /** The id of a text that was read aloud to its end (not stopped). */
    val finished: SharedFlow<String> = _finished

    private val _voice = MutableStateFlow("")
    /** Which voice reads: "tg", "ru", or "" when none is available. */
    val voice: StateFlow<String> = _voice.asStateFlow()

    private fun init() {
        if (tts != null) return
        tts = try {
            TextToSpeech(app) { st -> main.post { onInit(st) } }
        } catch (_: Exception) {
            null
        }
    }

    private fun onInit(st: Int) {
        val t = tts ?: return
        if (st != TextToSpeech.SUCCESS) {
            _speaking.value = null
            return
        }
        val tg = try { t.setLanguage(Locale("tg", "TJ")) } catch (_: Exception) { TextToSpeech.LANG_NOT_SUPPORTED }
        if (tg >= TextToSpeech.LANG_AVAILABLE) {
            russian = false
            _voice.value = "tg"
        } else {
            val ru = try { t.setLanguage(Locale("ru", "RU")) } catch (_: Exception) { TextToSpeech.LANG_NOT_SUPPORTED }
            russian = ru >= TextToSpeech.LANG_AVAILABLE
            _voice.value = if (russian) "ru" else ""
        }
        t.setSpeechRate(0.92f)
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                if (utteranceId?.endsWith("#end") == true) {
                    val id = utteranceId.removeSuffix("#end").substringBeforeLast('#')
                    main.post {
                        if (_speaking.value == id) {
                            _speaking.value = null
                            _finished.tryEmit(id)
                        }
                    }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                main.post { _speaking.value = null }
            }
        })
        ready = true
        pending?.let { (text, id) -> pending = null; speak(text, id) }
    }

    fun speak(text: String, id: String) {
        stop()
        _speaking.value = id
        if (!ready) {
            pending = text to id
            init()
            return
        }
        val t = tts ?: return
        if (_voice.value.isEmpty()) {
            _speaking.value = null
            return
        }
        val prepared = if (russian) toRussianSounds(text) else text
        val parts = chunks(prepared)
        parts.forEachIndexed { i, part ->
            val uid = if (i == parts.lastIndex) "$id#$i#end" else "$id#$i"
            t.speak(part, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, uid)
        }
    }

    fun stop() {
        pending = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _speaking.value = null
    }

    companion object {
        private val MAP = mapOf(
            'ҳ' to "х", 'Ҳ' to "Х", 'ҷ' to "дж", 'Ҷ' to "Дж", 'қ' to "к", 'Қ' to "К",
            'ӯ' to "у", 'Ӯ' to "У", 'ӣ' to "и", 'Ӣ' to "И", 'ғ' to "г", 'Ғ' to "Г",
        )

        fun toRussianSounds(s: String): String {
            val sb = StringBuilder(s.length + 16)
            for (ch in s) sb.append(MAP[ch] ?: ch.toString())
            // Arabic script inside a Tajik text is skipped by a Russian voice anyway; drop it to avoid long pauses.
            return sb.toString().replace(Regex("[\\u0600-\\u06FF]+"), " ")
        }

        /** Splits a long text into pieces the speech engine accepts, at paragraph and sentence ends. */
        fun chunks(text: String, max: Int = 1500): List<String> {
            val out = ArrayList<String>()
            text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { para ->
                if (para.length <= max) out += para else {
                    var rest = para
                    while (rest.length > max) {
                        val cut = rest.lastIndexOfAny(charArrayOf('.', '!', '?', ';'), max).takeIf { it > 200 } ?: max
                        out += rest.substring(0, cut + 1)
                        rest = rest.substring(cut + 1).trim()
                    }
                    if (rest.isNotEmpty()) out += rest
                }
            }
            return out
        }
    }
}
