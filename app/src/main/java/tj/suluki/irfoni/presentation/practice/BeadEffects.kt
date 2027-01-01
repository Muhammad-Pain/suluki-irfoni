package tj.suluki.irfoni.presentation.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/* What a counted bead leaves behind in the living tasbih. Everything is a function of the number of beads and the clock,
   so a round that was left half-way opens again exactly as it was. */

/** One thing per bead: it is born when the bead passes and stays until the end of the round. */
enum class BeadEffect(val title: String, val hint: String) {
    SITORA("Осмони ситора", "ҳар дона — як ситора"),
    GUL("Гули зикр", "ҳар дона — як гулбарг"),
    PARRANDA("Сӣ мурғ", "донаҳо парранда мешаванд"),
    KALIMA("Ҳалқаи калима", "зикр гирди рақам меравад"),
    NUR("Сутуни нур", "нур то осмон мебарояд"),
    OROM("Ором", "бе аниматсия");

    companion object {
        fun from(name: String?) = entries.firstOrNull { it.name == name } ?: SITORA
    }
}

/** The moments at which the last beads were counted, to animate their way from the string to their place. */
class BeadTrail(private val n: Int = 32) {
    private val index = IntArray(n) { -1 }
    private val time = FloatArray(n)
    private var head = 0

    fun add(i: Int, clock: Float) {
        for (k in 0 until n) if (index[k] == i) index[k] = -1
        index[head] = i
        time[head] = clock
        head = (head + 1) % n
    }

    /** Seconds since bead [i] was counted; a large number when that was long ago. */
    fun age(i: Int, clock: Float): Float {
        for (k in 0 until n) if (index[k] == i) return (clock - time[k]).coerceAtLeast(0f)
        return 1000f
    }

    fun clear() = index.fill(-1)
}

private const val GOLDEN = 2.3999632f

private fun arc(a: Offset, b: Offset, t: Float, lift: Float): Offset {
    val k = 1f - t
    val c = Offset((a.x + b.x) / 2f + lift, min(a.y, b.y) - abs(lift) * 0.6f)
    return Offset(k * k * a.x + 2f * k * t * c.x + t * t * b.x, k * k * a.y + 2f * k * t * c.y + t * t * b.y)
}

/**
 * [ring] and [ringR] are the place of the number, [count] of [target] beads are done, [end] runs 0..1 after the last one.
 * [word] writes the zikr (centre, size, colour), [wordWide] is its length at size 1.
 */
fun DrawScope.drawBeadEffect(
    effect: BeadEffect, f: BeadFrame, ring: Offset, ringR: Float, count: Int, target: Int, end: Float, clock: Float,
    trail: BeadTrail, stone: BeadStone, wordWide: Float = 3f, word: DrawScope.(Offset, Float, Color) -> Unit = { _, _, _ -> },
) {
    when (effect) {
        BeadEffect.SITORA -> starRose(f, ring, ringR, count, target, end, clock, trail)
        BeadEffect.GUL -> zikrFlower(f, ring, ringR, count, target, end, clock, trail)
        BeadEffect.PARRANDA -> birds(f, ring, ringR, count, target, end, clock, trail)
        BeadEffect.KALIMA -> wordRing(f, ring, ringR, count, target, end, clock, trail, wordWide, word)
        BeadEffect.NUR -> lightPillar(f, ring, ringR, count, target, end, clock, trail, Color(stone.glow))
        BeadEffect.OROM -> Unit
    }
}

/** Every bead flies up and becomes a star; the stars stand in the order of the seeds of a sunflower, and fine threads join them into a rose. */
private fun DrawScope.starRose(f: BeadFrame, c: Offset, r0: Float, count: Int, target: Int, end: Float, clock: Float, trail: BeadTrail) {
    val inner = r0 * 1.34f
    val outer = f.u * (if (target <= 40) 0.56f else 0.66f)
    val spread = 1f + 0.08f * ease(end)
    val turn = clock * 0.012f + ease(end) * 0.5f
    val (one, two) = when { target <= 40 -> 5 to 8; target <= 150 -> 8 to 13; target <= 600 -> 13 to 21; else -> 21 to 34 }
    val dot = f.u * (if (target <= 40) 0.0078f else if (target <= 150) 0.0058f else if (target <= 600) 0.0036f else 0.0027f)
    val ground = f.h * 0.60f
    fun place(i: Int): Offset = polar(c, inner + (outer - inner) * sqrt((i - 0.5f) / target) * spread, i * GOLDEN + turn)
    // over the ground the stars are only a faint reflection
    fun above(p: Offset) = 1f - 0.80f * ((p.y - ground) / (f.h * 0.06f)).coerceIn(0f, 1f)
    val web = (0.24f + 0.40f * ease(end)) * (if (target > 300) 0.6f else 1f)
    for (i in one + 1..count) {
        val age = trail.age(i, clock)
        if (age < 1.2f) continue
        val k = min(1f, (age - 1.2f) / 1.2f)
        val a = place(i)
        for (step in intArrayOf(one, two)) {
            if (i <= step) continue
            val b = place(i - step)
            val e = Offset(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)
            drawLine(Color(0xFFF3D58C).copy(alpha = web * above(a) * (if (step == one) 1f else 0.62f)), a, e, strokeWidth = max(0.8f, dot * 0.26f))
        }
    }
    for (i in 1..count) {
        val age = trail.age(i, clock)
        val goal = place(i)
        val big = i % 33 == 0
        val tint = if (big) Color(0xFFFFD77A) else if (i % 3 == 0) Color(0xFFDCE8FF) else Color(0xFFFFF6E2)
        if (age < 1.15f) {
            val t = ease(age / 1.15f)
            val lift = (if (i % 2 == 0) 1f else -1f) * f.u * (0.10f + 0.16f * rnd(i, 5))
            var before = arc(f.center, goal, max(0f, t - 0.26f), lift)
            for (k in 1..13) {
                val q = arc(f.center, goal, max(0f, t - 0.26f + k * 0.02f), lift)
                drawLine(tint.copy(alpha = 0.75f * k / 13f), before, q, strokeWidth = f.u * 0.011f * k / 13f, cap = StrokeCap.Round)
                before = q
            }
            glow(before, f.u * 0.050f, tint, 0.95f)
            drawCircle(White, f.u * 0.0085f, before)
        } else {
            val born = ((age - 1.15f) / 0.9f).coerceIn(0f, 1f)
            val tw = 0.5f + 0.5f * sin(clock * (0.8f + 1.3f * rnd(i, 7)) + i)
            val seen = above(goal)
            val al = (0.72f + 0.28f * tw) * seen
            val s = dot * (0.80f + 0.50f * rnd(i, 8)) * (if (big) 1.5f else 1f)
            glow(goal, s * (4.6f + 8f * (1f - born) + 2.4f * end), tint, (0.50f + 0.25f * end) * al + 0.4f * (1f - born))
            drawCircle(tint.copy(alpha = al), s, goal)
            if (big) sparkle(goal, s * 3.2f, tint, 0.8f * al)
        }
    }
}

private fun petal(len: Float, w: Float) = Path().apply {
    moveTo(0f, 0f)
    cubicTo(-w * 0.55f, -len * 0.22f, -w * 1.05f, -len * 0.80f, -w * 0.20f, -len * 0.97f)
    quadraticBezierTo(0f, -len * 1.05f, w * 0.20f, -len * 0.97f)
    cubicTo(w * 1.05f, -len * 0.80f, w * 0.55f, -len * 0.22f, 0f, 0f)
    close()
}

/** A flower opens around the number: one petal for a bead (long rounds share their petals out). */
private fun DrawScope.zikrFlower(f: BeadFrame, c: Offset, r0: Float, count: Int, target: Int, end: Float, clock: Float, trail: BeadTrail) {
    val all = min(target, 100)
    val per = target / all.toFloat()
    val shown = (count / per).toInt()
    glow(c, f.u * (0.30f + 0.38f * count / target), Color(0xFFFF9DB8), 0.16f + 0.14f * ease(end))
    for (i in shown downTo 1) {
        val k = sqrt(i / all.toFloat())
        val age = trail.age((i * per + 0.999f).toInt(), clock)
        val open = if (age > 900f) 1f else (age / 1.0f).coerceIn(0f, 1f).let { t -> val s = ease(t); s * (1f + 0.16f * sin(t * PI.toFloat())) }
        if (open <= 0.01f) continue
        val a = i * GOLDEN + 0.02f * sin(clock * 0.7f + i) + 0.15f * ease(end)
        // after the round the outer petals leave with the wind
        val fly = ((end * 1.9f - (1f - k) * 0.9f - 0.25f * rnd(i, 21))).coerceIn(0f, 1f)
        val from = polar(c, r0 * (0.62f + 0.55f * k), a)
        val drift = Offset((0.25f + 0.5f * rnd(i, 22)) * f.u * fly + sin(clock * 1.7f + i) * f.u * 0.02f * fly, (0.10f + 0.55f * rnd(i, 23)) * f.u * fly * fly)
        val len = r0 * (0.66f + 0.98f * k) * open
        val wide = len * (0.40f + 0.06f * rnd(i, 24))
        val deep = 1f - k
        val tip = Color(red = 1f, green = 0.80f - 0.30f * deep, blue = 0.86f - 0.24f * deep)
        val root = Color(red = 0.84f - 0.14f * deep, green = 0.24f - 0.12f * deep, blue = 0.42f - 0.14f * deep)
        val al = 1f - 0.85f * fly
        withTransform({
            translate(from.x + drift.x, from.y + drift.y)
            rotate((a * 180f / PI.toFloat()) + 90f + 200f * fly * (rnd(i, 25) - 0.3f), Offset.Zero)
        }) {
            drawPath(petal(len * 1.05f, wide * 1.12f), Color(0xFF3A0A22).copy(alpha = 0.16f * al))
            val p = petal(len, wide)
            drawPath(p, Brush.linearGradient(listOf(root.copy(alpha = 0.95f * al), mixColor(root, tip, 0.62f).copy(alpha = 0.95f * al), tip.copy(alpha = 0.97f * al)), Offset(0f, 0f), Offset(0f, -len)))
            drawPath(p, Color(0xFF7A1F3D).copy(alpha = 0.20f * al), style = Stroke(r0 * 0.011f))
            drawLine(White.copy(alpha = 0.18f * al), Offset(0f, -len * 0.25f), Offset(0f, -len * 0.86f), strokeWidth = r0 * 0.012f, cap = StrokeCap.Round)
        }
    }
}

internal fun mixColor(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t)

/** A bird seen from the side and a little from below; [flap] -1..1 is the place of the wings. */
private fun DrawScope.bird(c: Offset, s: Float, dir: Float, flap: Float, lean: Float, color: Color, a: Float) {
    if (a <= 0.02f) return
    withTransform({
        translate(c.x, c.y)
        rotate(lean * dir, Offset.Zero)
        scale(dir, 1f, Offset.Zero)
    }) {
        val far = Path().apply {
            moveTo(s * 0.10f, -s * 0.04f)
            cubicTo(s * 0.02f, -s * (0.10f + 0.42f * flap), -s * 0.18f, -s * (0.20f + 0.66f * flap), -s * 0.40f, -s * (0.10f + 0.80f * flap))
            cubicTo(-s * 0.26f, -s * (0.04f + 0.44f * flap), -s * 0.24f, -s * 0.10f * flap, -s * 0.16f, s * 0.02f)
            close()
        }
        drawPath(far, mixColor(color, Color(0xFF5F7196), 0.42f).copy(alpha = 0.85f * a))
        val body = Path().apply {
            moveTo(s * 0.50f, -s * 0.035f)
            cubicTo(s * 0.40f, -s * 0.13f, s * 0.24f, -s * 0.10f, s * 0.06f, -s * 0.085f)
            cubicTo(-s * 0.16f, -s * 0.07f, -s * 0.34f, -s * 0.03f, -s * 0.60f, -s * 0.05f)
            lineTo(-s * 0.56f, s * 0.05f)
            cubicTo(-s * 0.30f, s * 0.05f, -s * 0.10f, s * 0.12f, s * 0.12f, s * 0.08f)
            cubicTo(s * 0.30f, s * 0.05f, s * 0.40f, s * 0.01f, s * 0.50f, -s * 0.035f)
            close()
        }
        drawPath(body, Brush.linearGradient(listOf(color.copy(alpha = a), mixColor(color, Color(0xFF8C9CC0), 0.45f).copy(alpha = a)), Offset(0f, -s * 0.12f), Offset(0f, s * 0.12f)))
        val near = Path().apply {
            moveTo(s * 0.20f, -s * 0.02f)
            cubicTo(s * 0.20f, -s * (0.16f + 0.50f * flap), s * 0.04f, -s * (0.26f + 0.80f * flap), -s * 0.20f, -s * (0.16f + 0.98f * flap))
            cubicTo(-s * 0.10f, -s * (0.08f + 0.56f * flap), -s * 0.18f, -s * 0.16f * flap, -s * 0.12f, s * 0.05f)
            close()
        }
        drawPath(near, Brush.linearGradient(listOf(color.copy(alpha = a), mixColor(color, Color(0xFFB9C6E4), 0.6f).copy(alpha = a)), Offset(0f, 0f), Offset(-s * 0.15f, -s * (0.16f + 0.9f * flap))))
    }
}

/** The beads turn into birds. Thirty of them gather in the sky, like the thirty birds that reached the Simurgh. */
private fun DrawScope.birds(f: BeadFrame, c: Offset, r0: Float, count: Int, target: Int, end: Float, clock: Float, trail: BeadTrail) {
    val light = Color(0xFFFFFAF0)
    fun flapOf(i: Int, speed: Float) = 0.12f + 0.62f * sin(clock * speed + i * 1.9f)
    // the flock that has gathered already, on a wide circle around the number
    val gathered = (30f * count / target).toInt().coerceIn(0, 30)
    for (i in 1..gathered) {
        val whenDone = kotlin.math.ceil(i * target / 30f).toInt()
        val age = trail.age(whenDone, clock)
        val come = ease(((age - 2.2f) / 1.6f).coerceIn(0f, 1f))
        if (come <= 0f) continue
        val a = i * TAU / 30f * 1.0f + clock * (0.10f + 0.10f * ease(end)) + 0.25f * sin(i * 2.1f)
        val rx = f.u * (0.34f + 0.12f * rnd(i, 31)) * (1f + 0.35f * ease(end))
        val ry = f.u * (0.25f + 0.07f * rnd(i, 32)) * (1f + 0.30f * ease(end))
        val p = Offset(c.x + rx * cos(a), c.y - f.u * 0.05f + ry * sin(a) + sin(clock * 0.9f + i) * f.u * 0.008f)
        val depth = 0.5f + 0.5f * sin(a)
        val s = f.u * (0.042f + 0.030f * depth)
        bird(p, s, if (sin(a) > 0f) -1f else 1f, flapOf(i, 5.2f), -12f * cos(a), light, come * (0.60f + 0.40f * depth))
    }
    if (end > 0f) glow(c, f.u * 0.60f, Color(0xFFFFE2A8), 0.34f * ease(end))
    // birds on their way from the string into the sky
    for (i in max(1, count - 9)..count) {
        val age = trail.age(i, clock)
        if (age > 3.8f) continue
        val t = age / 3.8f
        val dir = if (i % 2 == 0) 1f else -1f
        val goal = Offset(f.center.x + dir * f.u * (0.26f + 0.34f * rnd(i, 33)), f.h * (0.05f + 0.16f * rnd(i, 34)))
        val k = ease(t) * 0.7f + t * 0.3f
        val p = arc(f.center, goal, k, dir * f.u * 0.22f)
        val s = f.u * (0.155f - 0.085f * k)
        val show = min(1f, t * 7f) * (1f - ease((t - 0.72f) / 0.28f))
        glow(p, s * 0.9f, Color(0xFFFFE9C0), 0.35f * (1f - t) * show)
        bird(p, s, dir, flapOf(i, 9.5f - 3f * t), -24f + 14f * k, light, show)
    }
}

/** The zikr itself rises from the bead and takes its place in slowly turning rings. [wide] is the length of the word at size 1. */
private fun DrawScope.wordRing(
    f: BeadFrame, c: Offset, r0: Float, count: Int, target: Int, end: Float, clock: Float, trail: BeadTrail, wide: Float, word: DrawScope.(Offset, Float, Color) -> Unit,
) {
    val rows = if (target <= 11) 1 else if (target <= 40) 2 else 3
    val grow = 1f + 0.08f * ease(end)
    val gold = Color(0xFFF6DB97)
    fun radius(row: Int) = r0 * (1.70f + 0.98f * row) * grow
    fun sizeOf(row: Int) = r0 * (0.46f + 0.07f * row)
    val places = IntArray(rows) { (TAU * radius(it) / grow / (sizeOf(it) * (wide + 0.75f))).toInt().coerceIn(3, 40) }
    val slots = places.sum()
    var i = 0
    for (row in 0 until rows) {
        ring(c, radius(row) + sizeOf(row) * 0.86f, gold, 0.16f + 0.18f * ease(end), r0 * 0.012f)
        for (k in 0 until places[row]) {
            i++
            val whenDone = kotlin.math.ceil(i * target / slots.toFloat()).toInt()
            if (whenDone > count) return@wordRing flying(f, count, clock, trail, gold, word)
            val come = ease(((trail.age(whenDone, clock) - 0.9f) / 1.0f).coerceIn(0f, 1f))
            if (come <= 0f) continue
            val dir = if (row % 2 == 0) 1f else -1f
            val a = -PI.toFloat() / 2f + k * TAU / places[row] + dir * clock * (0.050f + 0.06f * ease(end))
            val p = polar(c, radius(row), a)
            withTransform({ rotate(a * 180f / PI.toFloat() + 90f, p) }) {
                word(p, sizeOf(row), gold.copy(alpha = come * (0.95f - 0.14f * row) * (0.82f + 0.18f * sin(clock + i))))
            }
        }
    }
    flying(f, count, clock, trail, gold, word)
}

/** Words on their way from the bead to the ring. */
private fun DrawScope.flying(f: BeadFrame, count: Int, clock: Float, trail: BeadTrail, gold: Color, word: DrawScope.(Offset, Float, Color) -> Unit) {
    for (i in max(1, count - 3)..count) {
        val age = trail.age(i, clock)
        if (age > 1.5f) continue
        val t = age / 1.5f
        val p = Offset(f.center.x + sin(t * 3f + i) * f.u * 0.02f, f.center.y - f.radius * 0.9f - f.u * 0.30f * ease(t))
        val a = sin(PI.toFloat() * min(1f, t * 1.02f))
        glow(p, f.u * 0.20f, gold, 0.42f * a)
        word(p, f.u * (0.072f + 0.045f * t), Color(0xFFFFF8E4).copy(alpha = a))
    }
}

/** With every bead the pillar of light over the string grows, until it reaches the sky. */
private fun DrawScope.lightPillar(f: BeadFrame, c: Offset, r0: Float, count: Int, target: Int, end: Float, clock: Float, trail: BeadTrail, hue: Color) {
    val k = count / target.toFloat()
    val age = trail.age(count, clock)
    val kick = if (age < 1.2f) 1f - age / 1.2f else 0f
    val foot = Offset(f.center.x, f.center.y)
    val top = foot.y - (foot.y + f.h * 0.02f) * (0.10f + 0.90f * ease(k))
    val w = f.u * (0.060f + 0.090f * k + 0.030f * kick + 0.10f * ease(end))
    val warm = mixColor(hue, Color(0xFFFFF0C8), 0.55f)
    val a = 0.34f + 0.16f * k + 0.22f * kick + 0.20f * ease(end)
    // tall soft glows that stand on the bead: a wide one and a bright core
    for (i in 0..1) {
        val half = w * (if (i == 0) 2.3f else 0.95f)
        val tall = (foot.y - top) * (if (i == 0) 1.02f else 0.94f)
        withTransform({
            translate(foot.x, foot.y)
            scale(half / tall, 1f, Offset.Zero)
        }) { glow(Offset.Zero, tall, if (i == 0) warm else mixColor(warm, White, 0.5f), a * (if (i == 0) 0.72f else 0.95f)) }
    }
    // lights climb inside it
    val n = (10 + 50 * k).toInt()
    for (i in 0 until n) {
        val life = frac(rnd(i, 41) + clock * (0.10f + 0.10f * rnd(i, 42)))
        val y = foot.y - (foot.y - top) * life
        val x = foot.x + (rnd(i, 43) - 0.5f) * w * (1.0f + 1.5f * life) + sin(clock * 1.3f + i) * w * 0.10f
        glow(Offset(x, y), f.u * (0.008f + 0.010f * rnd(i, 44)), Color(0xFFFFF6DC), 0.85f * sin(PI.toFloat() * life))
    }
    // waves that run over the landscape from the counted bead
    for (i in max(1, count - 3)..count) {
        val g = trail.age(i, clock)
        if (g > 2.6f) continue
        val t = g / 2.6f
        withTransform({
            translate(foot.x, foot.y + f.radius * 1.2f)
            scale(1f, 0.30f, Offset.Zero)
        }) {
            for (j in 0..2) ring(Offset.Zero, f.u * (0.10f + 0.95f * ease(t)) * (1f - 0.13f * j), warm, 0.50f * (1f - t) * (1f - 0.28f * j), f.u * 0.010f * (1.2f - t))
        }
    }
    if (end > 0f) {
        glow(Offset(c.x, max(top, 0f)), f.u * 0.9f, warm, 0.55f * ease(end))
        glow(foot, f.u * 0.55f, warm, 0.30f * ease(end))
    }
}
