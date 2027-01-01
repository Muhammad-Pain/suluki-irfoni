package tj.suluki.irfoni.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Plays one calm piece without an end: shortly before it is over the same piece begins again underneath, so there is
 * no gap. Changing the piece and stopping are always a slow fade. All calls come from the main thread.
 */
class CalmMusic(private val context: Context, private val scope: CoroutineScope) {
    private class Voice(val player: MediaPlayer, val track: Track) {
        var gain = 0f
        var goal = 1f
        var ready = false
        var followed = false
        var fade = 1.6f
    }

    private val voices = mutableListOf<Voice>()
    private var job: Job? = null
    private val _playing = MutableStateFlow<String?>(null)

    /** Id of the piece that sounds now, or null. */
    val playing: StateFlow<String?> = _playing.asStateFlow()
    @Volatile var volume = 0.6f

    /** While the Quran is recited the music goes silent by itself. */
    @Volatile var quiet = false
    private var hush = 1f
    private var held = false

    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            scope.launch(Dispatchers.Main) {
                when (change) {
                    AudioManager.AUDIOFOCUS_LOSS -> stop(0.6f)
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> hold(true)
                    AudioManager.AUDIOFOCUS_GAIN -> hold(false)
                }
            }
        }
        .build()

    /** [takeFocus] is false when the music only lies under another sound of this app. */
    fun play(track: Track, takeFocus: Boolean = true) {
        if (_playing.value == track.id) return
        if (takeFocus) runCatching { audio?.requestAudioFocus(focus) }
        held = false
        voices.forEach { it.goal = 0f; it.fade = 1.6f; it.followed = true }
        _playing.value = track.id
        start(track, 1.6f)
    }

    /** Fades out in [seconds]. */
    fun stop(seconds: Float = 1.2f) {
        if (_playing.value == null && voices.isEmpty()) return
        _playing.value = null
        voices.forEach { it.goal = 0f; it.fade = seconds; it.followed = true }
        runCatching { audio?.abandonAudioFocusRequest(focus) }
        if (held) voices.toList().forEach(::release)
    }

    /** Waits while the app is not on the screen. */
    fun pause(on: Boolean) = hold(on)

    private fun hold(on: Boolean) {
        if (held == on) return
        held = on
        voices.forEach { v -> if (v.ready) runCatching { if (on) v.player.pause() else v.player.start() } }
    }

    private fun start(track: Track, fade: Float) {
        val mp = MediaPlayer()
        val v = Voice(mp, track).also { it.fade = fade }
        voices.add(v)
        try {
            mp.setAudioAttributes(attributes)
            if (track.path != null) mp.setDataSource(track.path)
            else context.assets.openFd(track.asset ?: return release(v)).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            mp.setVolume(0f, 0f)
            mp.setOnPreparedListener { v.ready = true; if (!held) it.start() }
            mp.setOnCompletionListener {
                // a piece that was too short to overlap simply starts again
                if (!v.followed && v.goal > 0f) runCatching { it.seekTo(0); it.start() }
            }
            mp.setOnErrorListener { _, _, _ -> release(v); if (_playing.value == track.id && voices.none { it.track.id == track.id }) _playing.value = null; true }
            mp.prepareAsync()
        } catch (e: Exception) {
            release(v)
            if (_playing.value == track.id) _playing.value = null
        }
        if (job?.isActive != true) job = scope.launch(Dispatchers.Main) { mix() }
    }

    private fun release(v: Voice) {
        voices.remove(v)
        runCatching { v.player.release() }
    }

    private suspend fun mix() {
        val step = 0.05f
        while (voices.isNotEmpty()) {
            hush += ((if (quiet) 0f else 1f) - hush).coerceIn(-step / 0.8f, step / 1.6f)
            for (v in voices.toList()) {
                if (!v.ready) {
                    if (v.goal == 0f) release(v)
                    continue
                }
                if (held) continue
                v.gain += (v.goal - v.gain).coerceIn(-step / v.fade, step / v.fade)
                val g = sin(v.gain * PI.toFloat() / 2f) * volume * hush
                runCatching { v.player.setVolume(g, g) }
                if (v.goal == 0f && v.gain <= 0.001f) {
                    release(v)
                    continue
                }
                if (!v.followed) {
                    val total = runCatching { v.player.duration }.getOrDefault(0) / 1000f
                    val left = total - runCatching { v.player.currentPosition }.getOrDefault(0) / 1000f
                    val overlap = min(4f, total * 0.12f)
                    if (overlap > 1f && left < overlap) {
                        v.followed = true
                        v.goal = 0f
                        v.fade = overlap * 0.95f
                        start(v.track, overlap * 0.8f)
                    }
                }
            }
            delay((step * 1000).toLong())
        }
    }
}
