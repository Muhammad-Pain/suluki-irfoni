package tj.suluki.irfoni.presentation.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/* The living tasbih: a string of beads that slides over a landscape. The beads and landscapes are own 3D renders
   (assets/tasbih); everything that moves is drawn here. */

/** What the tasbih is made of. [file] is the name of the pictures, [glow] the light that the bead gives around it. */
enum class BeadStone(val title: String, val hint: String, val file: String, val variants: Int, val glow: Long, val light: Float) {
    KAHRABO("Каҳрабо", "тиллоии гарм", "kahrabo", 4, 0xFFFF9A2E, 0.34f),
    AQIQ("Ақиқ", "санги суннатии сурх", "aqiq", 3, 0xFFFF5A3C, 0.20f),
    LOJUVARD("Лоҷувард", "санги Бадахшон", "lojuvard", 3, 0xFF5B8CFF, 0.22f),
    FIRUZA("Фирӯза", "осмонии кабуд", "firuza", 3, 0xFF5FF0E0, 0.20f),
    YASHM("Яшм", "сабзи ором", "yashm", 3, 0xFF6FF0A0, 0.18f),
    MARVORID("Марворид", "сафеди нуронӣ", "marvorid", 3, 0xFFFFE9DC, 0.26f),
    SANDAL("Сандал", "чӯби хушбӯй", "sandal", 3, 0xFFE0A060, 0.10f);

    companion object {
        fun from(name: String?) = entries.firstOrNull { it.name == name } ?: KAHRABO
    }
}

/** Landscapes behind the beads. [mist] is the colour of the haze that drifts, [sparks] of the small lights. */
enum class LivingScene(val title: String, val file: String, val mist: Long, val sparks: Long, val glass: Long, val stars: Float) {
    SHAB("Шаб болои абрҳо", "shab", 0xFF9DB7F2, 0xFFFFF3D0, 0xFF0A1430, 1f),
    BIYOBON("Ғуруб дар биёбон", "biyobon", 0xFFFFC48A, 0xFFFFD79A, 0xFF2A1428, 0.25f),
    POMIR("Субҳи Помир", "pomir", 0xFFE8D8F2, 0xFFFFFFFF, 0xFF0F1C40, 0.30f),
    BAHR("Роҳи моҳ бар баҳр", "bahr", 0xFFA8C4DC, 0xFFFFF0CC, 0xFF0A1826, 0.7f);

    companion object {
        fun from(name: String?) = entries.firstOrNull { it.name == name } ?: SHAB
    }
}

/** Pictures of one tasbih, loaded once. */
class BeadSet(val beads: List<ImageBitmap>, val imam: ImageBitmap, val marker: ImageBitmap, val spacer: ImageBitmap, val tassel: ImageBitmap)

/** Where things stand on the screen; the same numbers place the text above the drawing. */
class BeadFrame(val w: Float, val h: Float) {
    val u = min(w, h * 0.56f)
    val radius = u * 0.094f
    val gap = radius * 2f * 1.30f
    val center = Offset(w / 2f, h * 0.545f)
    private val bend = u * 1.18f

    /** Point and direction of the string [s] pixels away from the middle. */
    fun at(s: Float): Pair<Offset, Float> {
        val a = (s / bend).coerceIn(-1.35f, 1.35f)
        val p = Offset(center.x + bend * sin(a), center.y - bend * (1f - cos(a)) * 1.5f)
        return p to (atan2(-sin(a) * 1.5f, cos(a)) * 180f / PI.toFloat())
    }
}

/** Beads of one round: [target] counted beads and the long imam bead between the rounds. */
class BeadRound(val target: Int) {
    val size = target + 1
    private val every = when {
        target <= 34 -> 11
        target <= 100 -> 33
        else -> 100
    }

    fun isImam(i: Int) = Math.floorMod(i, size) == 0
    fun isMarker(i: Int): Boolean {
        val k = Math.floorMod(i, size)
        return k != 0 && k != target && k % every == 0
    }
    fun variant(i: Int, n: Int) = (rnd(Math.floorMod(i, 9973), 3) * n).toInt().coerceIn(0, n - 1)
}

private fun DrawScope.sprite(img: ImageBitmap, c: Offset, w: Float, h: Float, degrees: Float, alpha: Float = 1f, topAnchor: Boolean = false) {
    if (alpha <= 0.01f) return
    withTransform({
        translate(c.x, c.y)
        rotate(degrees, Offset.Zero)
    }) {
        drawImage(
            img,
            dstOffset = IntOffset((-w / 2f).toInt(), if (topAnchor) 0 else (-h / 2f).toInt()),
            dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
            alpha = alpha,
        )
    }
}

/**
 * The string. [pos] is the bead that stands in the middle (it moves between whole numbers while the string slides),
 * [speed] how many beads pass in a second, [swing] the angle of the tassel, [pulse] 0..1 after the last bead.
 */
fun DrawScope.drawBeadString(f: BeadFrame, set: BeadSet, stone: BeadStone, round: BeadRound, pos: Float, speed: Float, swing: Float, pulse: Float) {
    val r = f.radius
    val glowColor = Color(stone.glow)
    val reach = (f.w / 2f + r * 2f) / f.gap
    val first = kotlin.math.ceil(pos - reach - 0.6f).toInt()
    val last = kotlin.math.floor(pos + reach + 0.6f).toInt()

    // the thread
    val thread = Path()
    var s = -f.w * 0.62f
    val (p0, _) = f.at(s)
    thread.moveTo(p0.x, p0.y)
    while (s < f.w * 0.62f) {
        s += f.u * 0.035f
        val (p, _) = f.at(s)
        thread.lineTo(p.x, p.y)
    }
    drawPath(thread, Color(0xCC1B0F06), style = Stroke(r * 0.085f, cap = StrokeCap.Round))
    drawPath(thread, Color(0x88D9A85A), style = Stroke(r * 0.035f, cap = StrokeCap.Round))

    // light around the beads
    for (i in first..last) {
        val (p, _) = f.at((i - pos) * f.gap)
        val near = 1f - (abs(i - pos) / 3.2f).coerceIn(0f, 1f)
        if (!round.isImam(i)) glow(p, r * (1.75f + 0.25f * near), if (round.isMarker(i)) Color(0xFFFFD98A) else glowColor, stone.light * (0.45f + 0.75f * near))
    }
    if (pulse > 0f && pulse < 1f) {
        val e = 1f - pulse
        glow(f.center, r * (1.5f + 1.7f * pulse), glowColor, 0.55f * e)
        ring(f.center, r * (1.05f + 1.25f * pulse), Color(0xFFFFE9BE), 0.55f * e * e, r * 0.045f * (0.4f + e))
    }

    // spacers first, so that the beads stand in front of them
    val blur = ((abs(speed) - 0.9f) / 5f).coerceIn(0f, 1f)
    val ghosts = if (blur > 0.06f) 3 else 0
    val shift = f.gap * min(abs(speed) * 0.017f, 0.16f)
    fun trail(s0: Float, draw: (Offset, Float, Float) -> Unit) {
        for (g in ghosts downTo 1) {
            for (side in intArrayOf(-1, 1)) {
                val (q, a) = f.at(s0 + side * shift * g / ghosts.toFloat() * 1.6f)
                draw(q, a, 0.30f * blur * (1.25f - g / ghosts.toFloat()))
            }
        }
        val (q, a) = f.at(s0)
        draw(q, a, 1f - 0.18f * blur)
    }
    for (i in first - 1..last) {
        if (round.isImam(i) || round.isImam(i + 1)) continue
        trail((i + 0.5f - pos) * f.gap) { q, a, al -> sprite(set.spacer, q, r * 0.60f, r * 1.20f, a, al) }
    }
    for (i in first..last) {
        val s0 = (i - pos) * f.gap
        when {
            round.isImam(i) -> {
                val (q, a) = f.at(s0)
                // two small gold beads hold the thread, then the imam bead and the tassel hang down
                for (side in intArrayOf(-1, 1)) {
                    val (g, ga) = f.at(s0 + side * f.gap * 0.36f)
                    sprite(set.marker, g, r * 0.56f, r * 0.56f, ga)
                }
                val top = Offset(q.x, q.y - r * 0.15f)
                val iw = r * 1.42f
                val ih = iw * 2.78f
                val lean = swing * 0.55f + a * 0.12f
                withTransform({
                    translate(top.x, top.y)
                    rotate(lean, Offset.Zero)
                }) {
                    glow(Offset(0f, ih * 0.5f), r * 1.7f, glowColor, stone.light * 0.9f)
                    sprite(set.tassel, Offset(0f, ih * 0.945f), r * 1.62f, r * 1.62f * 2.38f, swing * 0.75f, topAnchor = true)
                    sprite(set.imam, Offset(0f, ih * 0.5f), iw, ih, 0f)
                }
            }
            round.isMarker(i) -> trail(s0) { q, a, al -> sprite(set.marker, q, r * 1.94f, r * 1.94f, a, al) }
            else -> {
                val img = set.beads[round.variant(i, set.beads.size)]
                trail(s0) { q, a, al -> sprite(img, q, r * 2f, r * 2f, a, al) }
            }
        }
    }
    // a soft light runs over the bead that has just been counted
    if (pulse > 0.02f && pulse < 0.55f) {
        val t = pulse / 0.55f
        val c = Offset(f.center.x + r * (-0.70f + 1.4f * t), f.center.y - r * (0.50f - 0.12f * t))
        glow(c, r * 0.62f, Color(0xFFFFF6DC), 0.60f * sin(PI.toFloat() * t))
    }
}

/** The ring with the number above the beads: how far the round has gone. */
fun DrawScope.drawCountRing(c: Offset, r: Float, done: Float, glass: Color, pulse: Float) {
    drawCircle(Brush.radialGradient(listOf(glass.copy(alpha = 0.62f), glass.copy(alpha = 0.44f)), center = c, radius = r), radius = r, center = c)
    drawCircle(Color(0x38FFFFFF), radius = r, center = c, style = Stroke(r * 0.022f))
    drawCircle(Color(0x18FFFFFF), radius = r * 1.10f, center = c, style = Stroke(r * 0.014f))
    val k = done.coerceIn(0f, 1f)
    if (k > 0f) {
        val box = Offset(c.x - r, c.y - r)
        val size = Size(r * 2, r * 2)
        drawArc(Color(0x55FFC860), -90f, 360f * k, false, box, size, style = Stroke(r * 0.15f, cap = StrokeCap.Round))
        drawArc(Color(0xFFF3CF7E), -90f, 360f * k, false, box, size, style = Stroke(r * 0.055f, cap = StrokeCap.Round))
        val a = (-90f + 360f * k) * PI.toFloat() / 180f
        val tip = polar(c, r, a)
        glow(tip, r * 0.30f, Color(0xFFFFE3A0), 0.9f)
        drawCircle(Color(0xFFFFF4D6), radius = r * 0.045f, center = tip)
    }
    if (pulse > 0f && pulse < 1f) ring(c, r * (1f + 0.22f * pulse), Color(0xFFF3CF7E), 0.4f * (1f - pulse), r * 0.03f)
}

/** The landscape: it breathes slowly, stars twinkle, haze drifts, now and then a star falls. */
fun DrawScope.drawLivingScene(img: ImageBitmap, scene: LivingScene, clock: Float) {
    val zoom = 1.045f + 0.020f * sin(clock * 0.045f)
    val k = max(size.width / img.width, size.height / img.height) * zoom
    val dw = img.width * k
    val dh = img.height * k
    val x = (size.width - dw) / 2f + (dw - size.width) * 0.45f * sin(clock * 0.031f)
    val y = (size.height - dh) * (0.62f + 0.18f * sin(clock * 0.037f + 1f))
    drawImage(img, dstOffset = IntOffset(x.toInt(), y.toInt()), dstSize = IntSize(dw.toInt(), dh.toInt()))
    val u = size.width / 400f
    val sky = y + dh * 0.60f

    if (scene.stars > 0f) {
        val n = (46 * scene.stars).toInt()
        for (i in 0 until n) {
            val sx = x + rnd(i, 71) * dw
            val sy = y + rnd(i, 72) * (sky - y) * (if (scene.stars > 0.5f) 0.86f else 0.34f)
            val t = 0.5f + 0.5f * sin(clock * (0.7f + 1.5f * rnd(i, 73)) + rnd(i, 74) * 6.28f)
            val a = t * t * (0.25f + 0.65f * rnd(i, 75)) * (0.5f + 0.5f * scene.stars)
            drawCircle(White.copy(alpha = a), radius = u * (0.45f + 0.55f * rnd(i, 76)), center = Offset(sx, sy))
            if (i % 9 == 0) glow(Offset(sx, sy), u * 5f, Color(0xFFDCE8FF), a * 0.45f)
        }
        // a falling star every 17 seconds or so
        val cycle = clock / 17f
        val c0 = kotlin.math.floor(cycle).toInt()
        val t = (cycle - c0) * 17f / 0.9f
        if (t < 1f && scene.stars > 0.5f && c0 > 0) {
            val from = Offset(size.width * (0.35f + 0.6f * rnd(c0, 81)), size.height * (0.04f + 0.16f * rnd(c0, 82)))
            val d = Offset(-u * 150f, u * 74f)
            val head = Offset(from.x + d.x * t, from.y + d.y * t)
            val tail = Offset(head.x - d.x * 0.34f, head.y - d.y * 0.34f)
            val a = sin(PI.toFloat() * t)
            drawLine(Brush.linearGradient(listOf(White.copy(alpha = 0f), White.copy(alpha = 0.85f * a)), tail, head), tail, head, u * 1.3f, StrokeCap.Round)
            glow(head, u * 5f, White, 0.7f * a)
        }
    }
    // haze over the horizon, in slow flat clouds
    val mist = Color(scene.mist)
    for (i in 0 until 7) {
        val w = size.width * (0.55f + 0.45f * rnd(i, 91))
        val travel = size.width + w * 2f
        val mx = frac(rnd(i, 92) + clock * (0.0035f + 0.0050f * rnd(i, 93))) * travel - w
        val my = y + dh * (0.655f + 0.20f * rnd(i, 94) * rnd(i, 95))
        val a = 0.050f + 0.045f * sin(clock * 0.21f + i * 2f)
        withTransform({
            translate(mx, my)
            scale(1f, 0.16f, Offset.Zero)
        }) { glow(Offset.Zero, w * 0.55f, mist, a) }
    }
    // small lights that rise
    val spark = Color(scene.sparks)
    for (i in 0 until 16) {
        val life = frac(rnd(i, 61) + clock * (0.020f + 0.022f * rnd(i, 62)))
        val sx = size.width * rnd(i, 63) + sin(clock * (0.3f + 0.3f * rnd(i, 64)) + i) * u * 9f
        val sy = size.height * (1.02f - 0.72f * life)
        val a = sin(PI.toFloat() * life) * (0.30f + 0.35f * rnd(i, 65))
        glow(Offset(sx, sy), u * (2.2f + 2.6f * rnd(i, 66)), spark, a)
    }
    // the text and the buttons need a darker top and bottom
    drawRect(Brush.verticalGradient(listOf(Color(0x66000008), Color(0x00000008)), startY = 0f, endY = size.height * 0.30f), size = Size(size.width, size.height * 0.30f))
    drawRect(
        Brush.verticalGradient(listOf(Color(0x00000008), Color(0x99000008)), startY = size.height * 0.80f, endY = size.height),
        topLeft = Offset(0f, size.height * 0.80f),
        size = Size(size.width, size.height * 0.20f),
    )
}

/** A light that breathes: [size01] is 0 when the breath is out and 1 when it is in; the ring shows how much time has passed. */
fun DrawScope.drawBreathLight(c: Offset, r: Float, size01: Float, clock: Float, done: Float, color: Color, strength: Float) {
    val k = ease(size01)
    val s = r * (0.58f + 0.52f * k)
    glow(c, s * 2.5f, color, 0.20f * strength)
    glow(c, s * 1.35f, color, (0.26f + 0.22f * k) * strength)
    for (i in 0 until 3) {
        val q = s * (0.72f + 0.20f * i) * (1f + 0.012f * sin(clock * 0.9f + i))
        ring(c, q, color, (0.42f - 0.11f * i) * strength, r * 0.012f)
    }
    // twelve petals of light that open with the breath
    for (i in 0 until 12) {
        val a = i * TAU / 12f + clock * 0.05f
        val p = polar(c, s * (0.50f + 0.16f * k), a)
        glow(p, s * 0.30f, color, 0.17f * strength)
    }
    glow(c, s * 0.55f, White, 0.42f * strength)
    drawCircle(Color(0x26FFFFFF), radius = r * 1.32f, center = c, style = Stroke(r * 0.010f))
    if (done > 0f) {
        val rr = r * 1.32f
        drawArc(Color(0xCCF3CF7E), -90f, 360f * done.coerceIn(0f, 1f), false, Offset(c.x - rr, c.y - rr), Size(rr * 2, rr * 2), style = Stroke(r * 0.026f, cap = StrokeCap.Round))
    }
}
