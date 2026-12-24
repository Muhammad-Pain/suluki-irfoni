package tj.suluki.irfoni.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Calming sounds for muraqaba, synthesised in real time (no audio files, fully offline). */
enum class AmbientType(val title: String, val hint: String, val tone: Boolean = false) {
    NONE("Хомӯшӣ", "Бе садо"),
    NEY("Най", "Оҳанги нарми най дар мақоми Ҳиҷоз", true),
    DRONE("Садои давомдор", "Овози паст ва ором, монанди танбӯр", true),
    RAIN("Борон", "Борони майда"),
    WAVES("Мавҷи баҳр", "Мавҷҳои оҳиста"),
    BOWL("Косаи мисин", "Садои дарози косаи мисин ҳар чанд сония", true),
    HEART("Тапиши дил", "Ритми ором — барои ҳамоҳангии зикр бо дил"),
    STREAM("Ҷӯйбор", "Оби равон дар санглох"),
    BREEZE("Насим", "Шамоли сабуки кӯҳсор"),
    NIGHT("Шаби тобистон", "Насими шаб ва овози дури чирчирак"),
}

class AmbientSound {
    private val rate = 22050
    @Volatile private var running = false
    @Volatile private var type = AmbientType.NONE
    @Volatile var volume = 0.6f
    private var thread: Thread? = null
    private var track: AudioTrack? = null

    private val _playing = MutableStateFlow(AmbientType.NONE)
    /** What sounds now; NONE when silent. */
    val playing: StateFlow<AmbientType> = _playing.asStateFlow()

    /** Tones (not rain, sea or wind) are silent while the Quran is recited. */
    @Volatile var quiet = false
    private var hush = 1f

    fun play(newType: AmbientType) {
        if (newType == AmbientType.NONE) { stop(); return }
        type = newType
        _playing.value = newType
        if (running) return
        running = true
        thread = Thread({ loop() }, "ambient").apply { isDaemon = true; start() }
    }

    fun stop() {
        running = false
        _playing.value = AmbientType.NONE
        thread?.join(400)
        thread = null
    }

    private fun loop() {
        val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val t = try {
            AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(maxOf(minBuf * 2, 8192))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            running = false
            _playing.value = AmbientType.NONE
            return
        }
        track = t
        t.play()
        val chunk = ShortArray(1024)
        val gen = Generator(rate)
        var fade = 0f
        while (running) {
            val ty = type
            for (i in chunk.indices) {
                if (fade < 1f) fade = minOf(1f, fade + 1f / (rate * 2f))
                hush += ((if (quiet && ty.tone) 0f else 1f) - hush) * 0.0002f
                val s = gen.next(ty) * volume * fade * hush
                chunk[i] = (s.coerceIn(-1f, 1f) * 32000f).toInt().toShort()
            }
            t.write(chunk, 0, chunk.size)
        }
        // short fade-out
        for (i in chunk.indices) {
            val s = gen.next(type) * volume * (1f - i / chunk.size.toFloat())
            chunk[i] = (s.coerceIn(-1f, 1f) * 32000f).toInt().toShort()
        }
        t.write(chunk, 0, chunk.size)
        try { t.stop() } catch (_: Exception) {}
        t.release()
        track = null
    }

    /** All generators keep their own state; sample-by-sample, mono, roughly -1..1. */
    private class Generator(private val rate: Int) {
        private val rnd = Random(7)
        private var n = 0L
        // filters
        private var lp1 = 0f
        private var lp2 = 0f
        private var brown = 0f
        // reverb (two comb filters)
        private val combA = FloatArray(1361)
        private val combB = FloatArray(1777)
        private var ia = 0
        private var ib = 0

        // ney melody
        private val hijaz = floatArrayOf(293.66f, 311.13f, 369.99f, 392.00f, 440.00f, 466.16f, 523.25f, 587.33f)
        private val phrase = intArrayOf(0, 1, 2, 3, 4, 3, 2, 1, 2, 1, 0, -1, 4, 5, 4, 3, 2, 3, 2, 1, 0, -1, 7, 6, 5, 4, 3, 2, 1, 0, -1, -1)
        private var noteIdx = 0
        private var noteLen = 0
        private var notePos = 0
        private var freq = 293.66f
        private var targetFreq = 293.66f
        private var phase1 = 0.0
        private var phaseV = 0.0

        // drone
        private var pd1 = 0.0
        private var pd2 = 0.0
        private var pd3 = 0.0

        // bowl
        private var bowlT = 0
        private var pb1 = 0.0
        private var pb2 = 0.0
        private var pb3 = 0.0

        // rain drops
        private var drop = 0f

        // stream: a few bubbles that rise and fade
        private val bPhase = DoubleArray(7)
        private val bFreq = DoubleArray(7)
        private val bAmp = FloatArray(7)
        private val bAge = IntArray(7) { 1 shl 20 }

        // night
        private var lp3 = 0f
        private var lp4 = 0f
        private var slowA = 0f
        private var slowB = 0f
        private var chirp = 0
        private var chirpGap = 0
        private var pc = 0.0

        private fun white() = rnd.nextFloat() * 2f - 1f

        private fun reverb(x: Float): Float {
            val a = combA[ia]
            val b = combB[ib]
            combA[ia] = x + a * 0.72f
            combB[ib] = x + b * 0.68f
            ia = (ia + 1) % combA.size
            ib = (ib + 1) % combB.size
            return x * 0.6f + (a + b) * 0.22f
        }

        fun next(type: AmbientType): Float {
            n++
            return when (type) {
                AmbientType.NONE -> 0f
                AmbientType.NEY -> reverb(ney())
                AmbientType.DRONE -> reverb(drone())
                AmbientType.RAIN -> rain()
                AmbientType.WAVES -> waves()
                AmbientType.BOWL -> reverb(bowl())
                AmbientType.HEART -> heart()
                AmbientType.STREAM -> reverb(stream())
                AmbientType.BREEZE -> breeze()
                AmbientType.NIGHT -> breeze() * 0.55f + reverb(crickets())
            }
        }

        private fun ney(): Float {
            if (notePos >= noteLen) {
                notePos = 0
                val step = phrase[noteIdx % phrase.size]
                noteIdx++
                if (step < 0) {
                    targetFreq = 0f
                    noteLen = (rate * (1.6 + rnd.nextDouble() * 1.4)).toInt()
                } else {
                    targetFreq = hijaz[step]
                    noteLen = (rate * (1.4 + rnd.nextDouble() * 2.2)).toInt()
                }
            }
            val pos = notePos++.toFloat() / noteLen
            if (targetFreq == 0f) return 0f
            // gentle glide between notes
            freq += (targetFreq - freq) * 0.0015f
            val env = when {
                pos < 0.18f -> pos / 0.18f
                pos > 0.75f -> (1f - pos) / 0.25f
                else -> 1f
            }.coerceIn(0f, 1f)
            phaseV += 2 * PI * 4.8 / rate
            val vib = 1.0 + 0.006 * sin(phaseV)
            phase1 += 2 * PI * freq * vib / rate
            if (phase1 > 2 * PI * 1000) phase1 -= 2 * PI * 1000
            val tone = sin(phase1) * 0.55 + sin(2 * phase1) * 0.18 + sin(3 * phase1) * 0.07
            // breath: band-limited noise following the envelope
            lp1 += (white() - lp1) * 0.18f
            val breath = lp1 * 0.22f
            return ((tone.toFloat() + breath) * env * 0.45f)
        }

        private fun drone(): Float {
            pd1 += 2 * PI * 146.83 / rate
            pd2 += 2 * PI * 220.0 / rate
            pd3 += 2 * PI * 147.4 / rate
            val slow = 0.75 + 0.25 * sin(2 * PI * n / (rate * 9.0))
            val s = sin(pd1) * 0.35 + sin(2 * pd1) * 0.12 + sin(pd2) * 0.18 + sin(pd3) * 0.25 + sin(3 * pd1) * 0.05
            return (s * slow * 0.42).toFloat()
        }

        private fun rain(): Float {
            lp1 += (white() - lp1) * 0.35f
            lp2 += (lp1 - lp2) * 0.35f
            if (rnd.nextFloat() < 0.0006f) drop = 0.4f + rnd.nextFloat() * 0.4f
            drop *= 0.990f
            lp3 += (drop * white() - lp3) * 0.30f
            return (lp2 * 0.62f + lp3 * 0.42f)
        }

        private fun waves(): Float {
            brown = (brown + white() * 0.02f) * 0.998f
            val swell = 0.5 + 0.5 * sin(2 * PI * n / (rate * 11.0))
            lp1 += (white() - lp1) * 0.08f
            val x = brown * 2.2f + lp1 * 0.9f
            slowB += (x - slowB) * 0.02f
            return ((x - slowB) * (0.22 + 0.78 * swell * swell)).toFloat() * 0.9f
        }

        private fun bowl(): Float {
            val period = rate * 9
            if (bowlT >= period) bowlT = 0
            val tt = bowlT++.toDouble() / rate
            pb1 += 2 * PI * 196.0 / rate
            pb2 += 2 * PI * 196.0 * 2.71 / rate
            pb3 += 2 * PI * 197.2 / rate
            val env = exp(-tt * 0.45)
            val strike = if (tt < 0.01) tt / 0.01 else 1.0
            val s = (sin(pb1) * 0.5 + sin(pb3) * 0.35 + sin(pb2) * 0.15 * exp(-tt * 1.4)) * env * strike
            return (s * 0.55).toFloat()
        }

        private fun stream(): Float {
            lp1 += (white() - lp1) * 0.16f
            lp2 += (lp1 - lp2) * 0.16f
            val swell = 0.8 + 0.2 * sin(2 * PI * n / (rate * 7.0))
            var v = lp2 * 0.55f * swell.toFloat()
            for (i in bAge.indices) {
                if (bAge[i] > rate / 5 && rnd.nextFloat() < 0.0009f) {
                    bAge[i] = 0
                    bPhase[i] = 0.0
                    bFreq[i] = 260.0 + 620.0 * rnd.nextDouble()
                    bAmp[i] = 0.05f + 0.11f * rnd.nextFloat()
                }
                if (bAge[i] < rate / 5) {
                    val tt = bAge[i]++.toDouble() / rate
                    bPhase[i] += 2 * PI * bFreq[i] * (1.0 + 2.2 * tt) / rate
                    val e = minOf(1.0, tt / 0.006) * exp(-tt * 24)
                    v += (sin(bPhase[i]) * e).toFloat() * bAmp[i]
                } else bAge[i]++
            }
            return v
        }

        private fun breeze(): Float {
            lp3 += (white() - lp3) * 0.15f
            lp4 += (lp3 - lp4) * 0.12f
            slowA += (lp4 - slowA) * 0.03f // take away the rumble that a phone speaker cannot play
            val a = 0.5 + 0.5 * sin(2 * PI * n / (rate * 13.0))
            val b = 0.5 + 0.5 * sin(2 * PI * n / (rate * 7.7) + 1.3)
            return (lp4 - slowA) * (0.5f + 1.5f * (a * (0.35 + 0.65 * b)).toFloat())
        }

        /** Far crickets: three soft chirps, then silence. */
        private fun crickets(): Float {
            if (chirpGap > 0) { chirpGap--; return 0f }
            val len = rate / 3
            if (chirp >= len) {
                chirp = 0
                chirpGap = (rate * (0.9 + 1.6 * rnd.nextDouble())).toInt()
                return 0f
            }
            val x = chirp++.toDouble() / len
            pc += 2 * PI * 2350.0 / rate
            val pulses = sin(PI * 3 * x).let { it * it }
            return (sin(pc) * pulses * sin(PI * x) * 0.030).toFloat()
        }

        private fun heart(): Float {
            val period = rate * 1.1 // about 55 beats a minute
            val tt = (n % period.toLong()).toDouble() / rate
            fun thump(start: Double, amp: Double): Double {
                val x = tt - start
                return if (x < 0 || x > 0.24) 0.0 else (sin(2 * PI * 62 * x) + 0.6 * sin(2 * PI * 124 * x) + 0.25 * sin(2 * PI * 186 * x)) * minOf(1.0, x / 0.014) * exp(-x * 20) * amp * 0.7
            }
            return (thump(0.0, 0.9) + thump(0.28, 0.6)).toFloat() * 0.8f
        }
    }
}
