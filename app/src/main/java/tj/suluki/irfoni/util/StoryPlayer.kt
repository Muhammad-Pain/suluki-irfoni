package tj.suluki.irfoni.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.PowerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StoryPlay(
    /** The story that is loaded, or null. */
    val id: String? = null,
    val lang: String = "tj",
    val playing: Boolean = false,
    val position: Int = 0,
    val duration: Int = 0,
    /** Minutes that the sleep timer still has, 0 when it is off. */
    val sleep: Int = 0,
    val failed: Boolean = false,
)

/** Plays the recorded stories (assets/stories/tj and ru), articles and hadiths (assets/stories/read), with places to jump to, speed and a sleep timer. Main thread only. */
class StoryPlayer(private val context: Context, private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(StoryPlay())
    val state: StateFlow<StoryPlay> = _state.asStateFlow()

    /** Called when a story has been heard to its end; returns the id of the next one, or null. */
    var next: (String) -> String? = { null }

    private var player: MediaPlayer? = null
    private var ticker: Job? = null
    private var speed = 1f
    private var sleepAt = 0L
    private var held = false
    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            scope.launch(Dispatchers.Main) {
                when (change) {
                    AudioManager.AUDIOFOCUS_LOSS -> pause()
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> if (_state.value.playing) { pause(); held = true }
                    AudioManager.AUDIOFOCUS_GAIN -> if (held) { held = false; resume() }
                }
            }
        }
        .build()

    /** Starts story [id] at [fromMs]. */
    fun play(id: String, lang: String, fromMs: Int = 0) {
        release()
        val p = MediaPlayer()
        try {
            context.assets.openFd("stories/$lang/$id.ogg").use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            p.setAudioAttributes(attributes)
            runCatching { p.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK) }
            p.prepare()
            if (fromMs > 0) p.seekTo(fromMs.coerceAtMost(p.duration - 200).coerceAtLeast(0).toLong(), MediaPlayer.SEEK_CLOSEST)
            p.setOnCompletionListener { scope.launch(Dispatchers.Main) { if (player === p) ended() } }
        } catch (_: Exception) {
            runCatching { p.release() }
            _state.value = _state.value.copy(id = id, lang = lang, playing = false, position = 0, duration = 0, failed = true)
            return
        }
        player = p
        _state.value = _state.value.copy(id = id, lang = lang, playing = false, position = fromMs, duration = p.duration, failed = false)
        resume()
    }

    fun resume() {
        val p = player ?: return
        runCatching { audio?.requestAudioFocus(focus) }
        held = false
        try {
            p.start()
            p.playbackParams = p.playbackParams.setSpeed(speed)
        } catch (_: Exception) {
            runCatching { p.start() }
        }
        _state.value = _state.value.copy(playing = true)
        ticker?.cancel()
        ticker = scope.launch(Dispatchers.Main) {
            while (true) {
                val q = player ?: break
                val left = if (sleepAt > 0L) sleepAt - System.currentTimeMillis() else 0L
                if (sleepAt > 0L && left <= 0L) {
                    // the voice goes away slowly, so that nobody wakes up
                    for (i in 20 downTo 0) { runCatching { q.setVolume(i / 20f, i / 20f) }; delay(120) }
                    sleepAt = 0L
                    pause()
                    runCatching { q.setVolume(1f, 1f) }
                    _state.value = _state.value.copy(sleep = 0)
                    break
                }
                _state.value = _state.value.copy(position = runCatching { q.currentPosition }.getOrDefault(0), sleep = if (sleepAt > 0L) ((left + 59_000L) / 60_000L).toInt() else 0)
                delay(250)
            }
        }
    }

    fun pause() {
        ticker?.cancel()
        runCatching { player?.takeIf { it.isPlaying }?.pause() }
        _state.value = _state.value.copy(playing = false)
    }

    fun seek(ms: Int) {
        val p = player ?: return
        val to = ms.coerceIn(0, (p.duration - 200).coerceAtLeast(0))
        runCatching { p.seekTo(to.toLong(), MediaPlayer.SEEK_CLOSEST) }
        _state.value = _state.value.copy(position = to)
    }

    fun setSpeed(v: Float) {
        speed = v
        val p = player ?: return
        // setting a speed starts a paused player, so it is only set while it plays
        if (_state.value.playing) runCatching { p.playbackParams = p.playbackParams.setSpeed(v) }
    }

    fun setSleep(minutes: Int) {
        sleepAt = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
        _state.value = _state.value.copy(sleep = minutes)
    }

    fun stop() {
        release()
        sleepAt = 0L
        held = false
        runCatching { audio?.abandonAudioFocusRequest(focus) }
        _state.value = StoryPlay(lang = _state.value.lang)
    }

    private fun ended() {
        val s = _state.value
        val id = s.id ?: return
        ticker?.cancel()
        _state.value = s.copy(playing = false, position = s.duration)
        val n = next(id) ?: return
        scope.launch(Dispatchers.Main) {
            delay(900)
            if (_state.value.id == id && !_state.value.playing) play(n, s.lang)
        }
    }

    private fun release() {
        ticker?.cancel()
        player?.let { p ->
            runCatching { p.setOnCompletionListener(null) }
            runCatching { p.stop() }
            runCatching { p.release() }
        }
        player = null
    }
}
