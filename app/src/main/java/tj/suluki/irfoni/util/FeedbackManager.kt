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

/** Sound of one counted bead (tasbih): synthesised in the app, no audio files. */
enum class BeadSound(val title: String) {
    WOOD("Тасбеҳи чӯбӣ"),
    GLASS("Тасбеҳи шишагӣ"),
    RAIN("Қатраи борон"),
    WATER("Қатраи об"),
    STONE("Санги ақиқ"),
    NONE("Бе садо");

    companion object {
        fun from(name: String?) = entries.firstOrNull { it.name == name } ?: WOOD
    }
}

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
    @Volatile private var glassId = 0
    @Volatile private var rainId = 0
    @Volatile private var waterId = 0
    @Volatile private var stoneId = 0

    /** Chosen bead sound, kept in sync with the settings by the app container. */
    @Volatile var bead: BeadSound = BeadSound.WOOD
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
                glassId = soundPool.load(writeWav(File(dir, "glass_v1.wav"), synthGlass()).path, 1)
                rainId = soundPool.load(writeWav(File(dir, "rain_v1.wav"), synthDrop(1150.0, 2300.0, 0.055, 0.0)).path, 1)
                waterId = soundPool.load(writeWav(File(dir, "water_v1.wav"), synthDrop(520.0, 1350.0, 0.11, 0.35)).path, 1)
                stoneId = soundPool.load(writeWav(File(dir, "stone_v1.wav"), synthStone()).path, 1)
            } catch (e: Exception) {
                // Sound is optional; haptics and the fallback tone still work.
            }
        }
    }

    private fun isLoaded(id: Int) = id != 0 && synchronized(loaded) { loaded.contains(id) }

    fun tick(soft: Boolean = false) {
        val s = settings.value
        if (s.soundEnabled) playBead(bead, if (soft) 0.6f else 0.75f)
        if (s.vibrationEnabled && !soft) vibrate(VibrationEffect.createOneShot(16, 80))
    }

    /** Plays one bead sound (also used to preview the choice in the settings). */
    fun playBead(b: BeadSound, volume: Float = 0.75f) {
        val id = when (b) {
            BeadSound.WOOD -> clickId
            BeadSound.GLASS -> glassId
            BeadSound.RAIN -> rainId
            BeadSound.WATER -> waterId
            BeadSound.STONE -> stoneId
            BeadSound.NONE -> return
        }
        // slight random pitch so a long run of beads sounds natural
        val rate = 0.96f + (System.nanoTime() % 9) / 100f
        if (isLoaded(id)) soundPool.play(id, volume, volume, 1, 0, rate)
        else if (b == BeadSound.WOOD) toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 25)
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

    /** Two glass beads touching: bright inharmonic partials, a second smaller click after 22 ms. */
    private fun synthGlass(): ShortArray {
        val n = (rate * 0.16).toInt()
        val out = ShortArray(n)
        val partials = listOf(3150.0 to 1.0, 4720.0 to 0.55, 6230.0 to 0.35, 8410.0 to 0.18)
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            var v = 0.0
            for ((k, hit) in listOf(0.0 to 1.0, 0.022 to 0.55).withIndex()) {
                val tt = t - hit.first
                if (tt < 0) continue
                partials.forEachIndexed { idx, (f, a) ->
                    v += hit.second * a * exp(-tt / (0.035 - idx * 0.006)) * sin(2 * PI * f * (1 + k * 0.03) * tt)
                }
            }
            out[i] = (v / 2.1 * 0.9).coerceIn(-1.0, 1.0).times(30000).toInt().toShort()
        }
        return out
    }

    /** A water drop: a short sine whose pitch rises quickly (bubble resonance); [splash] adds a softer echo drop. */
    private fun synthDrop(f0: Double, f1: Double, length: Double, splash: Double): ShortArray {
        val n = (rate * (length * 3.2 + 0.05)).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        var phase2 = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            val f = f0 + (f1 - f0) * min(1.0, t / length)
            phase += 2 * PI * f / rate
            val env = (if (t < 0.002) t / 0.002 else 1.0) * exp(-t / (length * 0.55))
            var v = sin(phase) * env
            if (splash > 0) {
                val t2 = t - length * 1.4
                if (t2 > 0) {
                    phase2 += 2 * PI * (f0 * 1.3 + (f1 - f0) * min(1.0, t2 / length)) / rate
                    v += splash * sin(phase2) * exp(-t2 / (length * 0.5))
                }
            }
            out[i] = (v * 0.8).coerceIn(-1.0, 1.0).times(30000).toInt().toShort()
        }
        return out
    }

    /** A polished stone bead: lower, rounder click than wood. */
    private fun synthStone(): ShortArray {
        val n = (rate * 0.12).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            val env = exp(-t / 0.022)
            val v = env * (0.7 * sin(2 * PI * 1250 * t) + 0.35 * sin(2 * PI * 2480 * t) + 0.2 * sin(2 * PI * 640 * t))
            out[i] = (v * 0.8).coerceIn(-1.0, 1.0).times(30000).toInt().toShort()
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
