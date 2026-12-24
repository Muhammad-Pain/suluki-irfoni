package tj.suluki.irfoni.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import tj.suluki.irfoni.domain.model.AppSettings
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/**
 * Sound of one counted bead. Every sound was made for this app to be soft: it swells for a few
 * milliseconds instead of clicking, stays below about 2.5 kHz and fades in a small quiet room.
 */
enum class BeadSound(val title: String, val hint: String, val file: String, val variants: Int) {
    SANDAL("Сандал", "паст ва гарм, оромтарин", "sandal", 4),
    WOOD("Чӯби зардолу", "ду донаи чӯбӣ, нарм", "wood", 4),
    STONE("Ақиқ", "санги суфта", "stone", 4),
    GLASS("Марворид", "равшан, вале нарм", "pearl", 4),
    WATER("Қатраи об", "чакраи об дар ҳавзи ором", "water", 4),
    RAIN("Қатраи борон", "борони сабук бар барг", "rain", 4),
    BREATH("Нафас", "мисли насими сабук", "breath", 4),
    HEART("Тапиши дил", "лаб-даб — зикри қалбӣ", "heart", 2),
    NEY("Най", "як нафаси най дар ҳар дона", "ney", 4),
    NONE("Бе садо", "танҳо ларзиш", "", 0);

    companion object {
        fun from(name: String?) = entries.firstOrNull { it.name == name } ?: SANDAL
    }
}

/**
 * Offline sound + haptics. Short samples live in assets/sfx; each bead has a few variants that are played
 * in random order with a tiny change of pitch and loudness, so that a long zikr never sounds like a machine.
 */
class FeedbackManager(
    private val context: Context,
    private val settings: StateFlow<AppSettings>,
    scope: CoroutineScope,
) {
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = ConcurrentHashMap<String, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()
    private var lastVariant = 0

    /** Chosen bead sound and its loudness (0..1), kept in sync with the settings by the app container. */
    @Volatile var bead: BeadSound = BeadSound.SANDAL
    @Volatile var volume: Float = 0.7f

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
        soundPool.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded.add(sampleId) }
        scope.launch(Dispatchers.IO) {
            load("step")
            load("chime")
            BeadSound.entries.forEach { b -> for (v in 1..b.variants) load("${b.file}_$v") }
        }
    }

    private fun load(name: String) {
        try {
            context.assets.openFd("sfx/$name.ogg").use { ids[name] = soundPool.load(it, 1) }
        } catch (e: Exception) {
            // Sound is optional; the vibration still works.
        }
    }

    private fun play(name: String, v: Float, priority: Int, rate: Float = 1f) {
        val id = ids[name] ?: return
        if (id in loaded) soundPool.play(id, v, v, priority, 0, rate)
    }

    fun tick(soft: Boolean = false) {
        val s = settings.value
        if (s.soundEnabled) playBead(bead, if (soft) 0.85f else 1f)
        if (s.vibrationEnabled && !soft) vibrate(VibrationEffect.createOneShot(12, 55))
    }

    /** Plays one bead sound (also used to preview the choice in the settings). */
    fun playBead(b: BeadSound, gain: Float = 1f) {
        if (b.variants == 0) return
        var v = Random.nextInt(b.variants) + 1
        if (v == lastVariant) v = v % b.variants + 1
        lastVariant = v
        val loud = (volume * gain * (0.88f + 0.12f * Random.nextFloat())).coerceIn(0f, 1f)
        play("${b.file}_$v", loud, 1, 0.985f + 0.03f * Random.nextFloat())
    }

    fun stepDone() {
        val s = settings.value
        if (s.soundEnabled) play("step", (volume * 0.9f).coerceIn(0f, 1f), 2)
        if (s.vibrationEnabled) vibrate(VibrationEffect.createWaveform(longArrayOf(0, 30, 70, 30), -1))
    }

    fun complete() {
        val s = settings.value
        if (s.soundEnabled) play("chime", volume.coerceIn(0.25f, 1f), 3)
        if (s.vibrationEnabled) vibrate(VibrationEffect.createWaveform(longArrayOf(0, 60, 110, 60, 110, 160), -1))
    }

    private fun vibrate(effect: VibrationEffect) {
        try {
            vibrator?.vibrate(effect)
        } catch (e: Exception) {
            // ignore devices without a vibrator
        }
    }
}
