package tj.suluki.irfoni.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import tj.suluki.irfoni.domain.model.AppSettings
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Offline sound + haptics. The soothing bead click and completion chimes are synthesised
 * once into small WAV files (no bundled audio, no network) and played through SoundPool.
 * ToneGenerator is used as a fallback while the pool is still loading.
 */
class FeedbackManager(
    private val context: Context,
    private val settings: StateFlow<AppSettings>,
    scope: CoroutineScope,
) {
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    @Volatile private var clickId = 0
    @Volatile private var stepId = 0
    @Volatile private var chimeId = 0
    private val loaded = HashSet<Int>()

    private val toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 35)
    } catch (e: Exception) {
        null
    }

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: Exception) {
        null
    }

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) synchronized(loaded) { loaded.add(sampleId) }
        }
        scope.launch(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "sfx").apply { mkdirs() }
                val click = writeWav(File(dir, "click_v2.wav"), synthClick())
                val step = writeWav(File(dir, "step_v2.wav"), synthBell(0.7, listOf(660.0 to 1.0, 990.0 to 0.5, 1320.0 to 0.25)))
                val chime = writeWav(File(dir, "chime_v2.wav"), synthBell(2.6, listOf(528.0 to 1.0, 792.0 to 0.6, 1056.0 to 0.35, 1584.0 to 0.18, 264.0 to 0.3)))
                clickId = soundPool.load(click.path, 1)
                stepId = soundPool.load(step.path, 1)
                chimeId = soundPool.load(chime.path, 1)
            } catch (e: Exception) {
                // Sound is optional; haptics and the fallback tone still work.
            }
        }
    }

    private fun isLoaded(id: Int) = id != 0 && synchronized(loaded) { loaded.contains(id) }

    fun tick(soft: Boolean = false) {
        val s = settings.value
        if (s.soundEnabled) {
            if (isLoaded(clickId)) soundPool.play(clickId, if (soft) 0.35f else 0.7f, if (soft) 0.35f else 0.7f, 1, 0, 1f)
            else toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 25)
        }
        if (s.vibrationEnabled && !soft) vibrate(VibrationEffect.createOneShot(16, 80))
    }

    fun stepDone() {
        val s = settings.value
        if (s.soundEnabled && isLoaded(stepId)) soundPool.play(stepId, 0.8f, 0.8f, 2, 0, 1f)
        if (s.vibrationEnabled) vibrate(VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40), -1))
    }

    fun complete() {
        val s = settings.value
        if (s.soundEnabled) {
            if (isLoaded(chimeId)) soundPool.play(chimeId, 0.9f, 0.9f, 3, 0, 1f)
            else toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400)
        }
        if (s.vibrationEnabled) vibrate(VibrationEffect.createWaveform(longArrayOf(0, 70, 90, 70, 90, 220), -1))
    }

    private fun vibrate(effect: VibrationEffect) {
        try {
            vibrator?.vibrate(effect)
        } catch (e: Exception) {
            // ignore devices without a vibrator
        }
    }

    // --- synthesis -------------------------------------------------------------------------

    private val rate = 44100

    /** A short, warm "wooden bead" click. */
    private fun synthClick(): ShortArray {
        val n = (rate * 0.09).toInt()
        val out = ShortArray(n)
        var seed = 12345
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            val env = exp(-t / 0.014)
            seed = seed * 1103515245 + 12345
            val noise = ((seed ushr 16) and 0x7fff) / 32768.0 - 0.5
            val noiseEnv = if (t < 0.004) (1 - t / 0.004) else 0.0
            val v = 0.55 * env * (sin(2 * PI * 1850 * t) + 0.45 * sin(2 * PI * 2900 * t) + 0.25 * sin(2 * PI * 950 * t)) +
                0.35 * noise * noiseEnv
            out[i] = (v.coerceIn(-1.0, 1.0) * 26000).toInt().toShort()
        }
        return out
    }

    /** A soft bell made of decaying partials. */
    private fun synthBell(seconds: Double, partials: List<Pair<Double, Double>>): ShortArray {
        val n = (rate * seconds).toInt()
        val out = ShortArray(n)
        val norm = partials.sumOf { it.second }
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            val attack = min(1.0, t / 0.012)
            var v = 0.0
            partials.forEachIndexed { idx, (f, a) ->
                val decay = exp(-t * (1.6 + idx * 0.9) / seconds * 2.2)
                v += a * decay * sin(2 * PI * f * t)
            }
            v = v / norm * attack * 0.85
            out[i] = (v.coerceIn(-1.0, 1.0) * 30000).toInt().toShort()
        }
        return out
    }

    private fun writeWav(file: File, pcm: ShortArray): File {
        if (file.exists() && file.length() > 44) return file
        val dataSize = pcm.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1) // PCM
        buffer.putShort(1) // mono
        buffer.putInt(rate)
        buffer.putInt(rate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        for (s in pcm) buffer.putShort(s)
        FileOutputStream(file).use { it.write(buffer.array()) }
        return file
    }
}
