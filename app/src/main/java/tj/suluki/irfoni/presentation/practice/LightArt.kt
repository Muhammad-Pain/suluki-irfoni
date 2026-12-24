package tj.suluki.irfoni.presentation.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import tj.suluki.irfoni.domain.practice.Spot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/* Small pieces of light used by every scene: glows, beams, rings, stars, sparks. Design units. */

internal const val TAU = 6.2831855f

internal val Gold = Color(0xFFD4AF37)
internal val GoldSoft = Color(0xFFF2D16B)
internal val White = Color(0xFFFFFFFF)

internal fun ease(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3f - 2f * x) }

/** A fixed pseudo-random number 0..1 for particle [i]. */
internal fun rnd(i: Int, salt: Int = 0): Float { val v = sin((i * 127.1f + salt * 311.7f)) * 43758.547f; return v - kotlin.math.floor(v) }
internal fun frac(v: Float) = v - kotlin.math.floor(v)
internal fun polar(c: Offset, r: Float, a: Float) = Offset(c.x + r * cos(a), c.y + r * sin(a))
internal fun mix(a: Offset, b: Offset, t: Float) = Offset(lerpF(a.x, b.x, t), lerpF(a.y, b.y, t))

internal fun DrawScope.glow(c: Offset, r: Float, color: Color, a: Float) {
    if (a <= 0.01f || r <= 0.5f) return
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = a.coerceAtMost(1f)), color.copy(alpha = a.coerceAtMost(1f) * 0.35f), color.copy(alpha = 0f)), center = c, radius = r), radius = r, center = c)
}

internal fun DrawScope.ring(c: Offset, r: Float, color: Color, a: Float, w: Float = 1.4f) {
    if (a <= 0.01f || r <= 0.2f) return
    drawCircle(color.copy(alpha = a.coerceIn(0f, 1f)), radius = r, center = c, style = Stroke(w))
}

/** A soft beam that widens from [from] to [to]. */
internal fun DrawScope.beam(from: Offset, to: Offset, w0: Float, w1: Float, color: Color, a: Float) {
    if (a <= 0.01f) return
    val dx = to.x - from.x
    val dy = to.y - from.y
    val l = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / l
    val ny = dx / l
    // several thinner beams on top of each other give soft edges
    val layers = if (w1 > 24f) 5 else 3
    val end = if (w1 > 24f) 0f else 0.10f
    val k = a / layers * 1.35f
    val brush = Brush.linearGradient(listOf(color.copy(alpha = 0f), color.copy(alpha = k), color.copy(alpha = k), color.copy(alpha = k * end)), from, to)
    for (i in 0 until layers) {
        val f = 1f - i / layers.toFloat() * 0.85f
        val p = Path().apply {
            moveTo(from.x + nx * w0 * f, from.y + ny * w0 * f)
            lineTo(to.x + nx * w1 * f, to.y + ny * w1 * f)
            lineTo(to.x - nx * w1 * f, to.y - ny * w1 * f)
            lineTo(from.x - nx * w0 * f, from.y - ny * w0 * f)
            close()
        }
        drawPath(p, brush)
    }
}

/** A small light with eight equal rays, like the eight-pointed star of the girih. */
internal fun DrawScope.sparkle(c: Offset, r: Float, color: Color, a: Float) {
    if (a <= 0.02f) return
    val col = color.copy(alpha = a.coerceIn(0f, 1f))
    for (i in 0 until 4) {
        val d = polar(Offset.Zero, r * 0.92f, i * TAU / 8f + TAU / 16f)
        drawLine(col, c - d, c + d, strokeWidth = r * 0.13f, cap = StrokeCap.Round)
    }
    drawCircle(col, r * 0.28f, c)
}

/** A star polygon with [n] points. */
internal fun starPath(c: Offset, r: Float, n: Int, inner: Float = 0.55f, turn: Float = 0f): Path = Path().apply {
    for (i in 0 until n * 2) {
        val q = polar(c, if (i % 2 == 0) r else r * inner, turn + i * PI.toFloat() / n - PI.toFloat() / 2f)
        if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y)
    }
    close()
}

/** Night sky with slowly twinkling stars in the band y0..y1. */
internal fun DrawScope.stars(n: Int, y0: Float, y1: Float, clock: Float, color: Color = White, a: Float = 0.8f, salt: Int = 0) {
    for (i in 0 until n) {
        val x = -60f + 520f * rnd(i, salt + 1)
        val y = lerpF(y0, y1, rnd(i, salt + 2))
        val tw = 0.45f + 0.55f * sin(clock * (0.6f + rnd(i, salt + 3)) + i)
        val r = 0.7f + 1.3f * rnd(i, salt + 4)
        if (i % 9 == 0) sparkle(Offset(x, y), 4.5f * (0.6f + 0.4f * tw), color, a * (0.4f + 0.6f * tw)) else drawCircle(color.copy(alpha = (a * (0.25f + 0.75f * tw)).coerceIn(0f, 1f)), r, Offset(x, y))
    }
}

/** Sparks going up ([dir] = -1) or down (1) between y0 and y1. */
internal fun DrawScope.motes(n: Int, y0: Float, y1: Float, clock: Float, dir: Float, color: Color, a: Float, speed: Float = 0.09f, x0: Float = 60f, x1: Float = 340f) {
    for (i in 0 until n) {
        val ph = frac(rnd(i, 7) + clock * speed * (0.6f + 0.8f * rnd(i, 8)))
        val t = if (dir < 0) 1f - ph else ph
        val x = lerpF(x0, x1, rnd(i, 9)) + 7f * sin(clock * 0.7f + i)
        val al = a * sin(ph * PI.toFloat())
        val r = 1.1f + 1.8f * rnd(i, 10)
        drawCircle(color.copy(alpha = (al * 0.35f).coerceIn(0f, 1f)), r * 2.4f, Offset(x, lerpF(y0, y1, t)))
        drawCircle(color.copy(alpha = al.coerceIn(0f, 1f)), r, Offset(x, lerpF(y0, y1, t)))
    }
}

/** A hanging mosque lamp; [lit] 0..1. */
internal fun DrawScope.lamp(c: Offset, s: Float, lit: Float, chain: Float, color: Color = GoldSoft) {
    if (chain > 0f) drawLine(Gold.copy(alpha = 0.5f), Offset(c.x, c.y - chain), Offset(c.x, c.y - 10f * s), strokeWidth = 1f)
    glow(Offset(c.x, c.y + 1f * s), 26f * s, color, 0.75f * lit)
    val body = Path().apply {
        moveTo(c.x - 4f * s, c.y - 10f * s)
        lineTo(c.x + 4f * s, c.y - 10f * s)
        cubicTo(c.x + 3f * s, c.y - 6f * s, c.x + 9f * s, c.y - 4f * s, c.x + 9f * s, c.y + 2f * s)
        cubicTo(c.x + 9f * s, c.y + 8f * s, c.x + 4f * s, c.y + 11f * s, c.x, c.y + 13f * s)
        cubicTo(c.x - 4f * s, c.y + 11f * s, c.x - 9f * s, c.y + 8f * s, c.x - 9f * s, c.y + 2f * s)
        cubicTo(c.x - 9f * s, c.y - 4f * s, c.x - 3f * s, c.y - 6f * s, c.x - 4f * s, c.y - 10f * s)
        close()
    }
    drawPath(body, Color(0xFF3A2C10).copy(alpha = 0.75f))
    drawPath(body, color.copy(alpha = 0.18f + 0.62f * lit))
    drawPath(body, Gold.copy(alpha = 0.9f), style = Stroke(1.1f * s.coerceAtLeast(0.7f)))
    if (lit > 0.05f) drawCircle(White.copy(alpha = 0.9f * lit), 2.6f * s, Offset(c.x, c.y + 2f * s))
}

/** A flame with its base at [c]. */
internal fun DrawScope.flame(c: Offset, h: Float, clock: Float, a: Float, seed: Int = 0, hot: Color = Color(0xFFFFE28A), cool: Color = Color(0xFFFF7A2F)) {
    if (a <= 0.02f) return
    val sway = sin(clock * 5f + seed * 1.7f) * h * 0.09f
    val hh = h * (0.86f + 0.14f * sin(clock * 7.3f + seed))
    val w = h * 0.30f
    val p = Path().apply {
        moveTo(c.x, c.y)
        cubicTo(c.x - w * 1.5f, c.y - hh * 0.18f, c.x - w * 0.7f, c.y - hh * 0.55f, c.x + sway, c.y - hh)
        cubicTo(c.x + w * 0.5f, c.y - hh * 0.62f, c.x + w * 1.6f, c.y - hh * 0.25f, c.x, c.y)
        close()
    }
    drawPath(p, Brush.verticalGradient(listOf(cool.copy(alpha = a * 0.35f), cool.copy(alpha = a), hot.copy(alpha = a)), startY = c.y - hh, endY = c.y))
}

internal fun DrawScope.flower(c: Offset, r: Float, color: Color, a: Float, turn: Float = 0f) {
    if (a <= 0.02f || r <= 0.3f) return
    for (i in 0 until 5) {
        val q = polar(c, r * 0.62f, turn + i * TAU / 5f)
        drawCircle(color.copy(alpha = a), r * 0.48f, q)
    }
    drawCircle(Color(0xFFFFE28A).copy(alpha = a), r * 0.34f, c)
}

/** The pine-cone heart (қалби санавбарӣ). */
internal fun DrawScope.sanawbar(c: Offset, s: Float, light: Float, color: Color) {
    glow(c, s * 5.2f, color, 0.30f + 0.55f * light)
    val cone = Path().apply {
        moveTo(c.x, c.y + s * 1.55f)
        cubicTo(c.x - s * 0.95f, c.y + s * 0.6f, c.x - s * 1.08f, c.y - s * 0.65f, c.x, c.y - s)
        cubicTo(c.x + s * 1.08f, c.y - s * 0.65f, c.x + s * 0.95f, c.y + s * 0.6f, c.x, c.y + s * 1.55f)
        close()
    }
    drawPath(cone, Brush.verticalGradient(listOf(Color(0xFFFFEFA8), Color(0xFFE0B23C), Color(0xFF9C6A1E)), startY = c.y - s, endY = c.y + s * 1.55f))
    for (i in 0..2) {
        val y = c.y - s * 0.45f + i * s * 0.55f
        val half = s * (0.72f - i * 0.18f)
        drawLine(Color(0xFF6B4A0F).copy(alpha = 0.5f), Offset(c.x - half, y), Offset(c.x, y + s * 0.24f), strokeWidth = 0.9f, cap = StrokeCap.Round)
        drawLine(Color(0xFF6B4A0F).copy(alpha = 0.5f), Offset(c.x, y + s * 0.24f), Offset(c.x + half, y), strokeWidth = 0.9f, cap = StrokeCap.Round)
    }
    drawPath(cone, White.copy(alpha = 0.35f + 0.5f * light), style = Stroke(1.1f))
}

/** Rings spreading from a place that was struck; [t] 0..1. */
internal fun DrawScope.ripple(c: Offset, t: Float, color: Color, size: Float = 1f) {
    if (t <= 0f || t >= 1f) return
    glow(c, 46f * size * (1f - t * 0.5f), color, 0.95f * (1f - t))
    for (i in 0..2) {
        val tt = (t * 1.25f - i * 0.16f).coerceIn(0f, 1f)
        if (tt > 0f) ring(c, (6f + 44f * tt) * size, color, (1f - tt) * 0.85f, 2.6f * (1f - tt) + 0.6f)
    }
}

/** Resting place of a spot in the 400 x 480 space, before pose. */
internal fun restOf(s: Spot): Offset = when (s) {
    Spot.NAVEL -> Offset(200f, 311f)
    Spot.CROWN -> Offset(200f, 44f)
    Spot.R_SHOULDER -> Offset(143f, 203f)
    Spot.L_SHOULDER -> Offset(257f, 203f)
    Spot.R_KNEE -> Offset(104f, 388f)
    Spot.L_KNEE -> Offset(296f, 388f)
    Spot.QALB -> Offset(233f, 254f)
    Spot.RUH -> Offset(167f, 254f)
    Spot.SIRR -> Offset(219f, 226f)
    Spot.KHAFI -> Offset(181f, 226f)
    Spot.AKHFO, Spot.CHEST -> Offset(200f, 242f)
    Spot.NAFS -> Offset(200f, 105f)
    Spot.QOLAB -> Offset(200f, 50f)
    Spot.THROAT -> Offset(200f, 192f)
    Spot.NECK -> Offset(222f, 172f)
    Spot.NOSE -> Offset(200f, 131f)
    Spot.NOSIYA -> Offset(200f, 92f)
    Spot.MOUTH -> Offset(200f, 147f)
    Spot.BACK -> Offset(276f, 214f)
    Spot.FOOT_R -> Offset(150f, 432f)
    Spot.FOOT_L -> Offset(250f, 432f)
    Spot.SKY -> Offset(200f, -40f)
    Spot.FIVE, Spot.WHOLE -> Offset(200f, 240f)
    Spot.KNEES -> Offset(200f, 388f)
    Spot.FEET -> Offset(200f, 432f)
}

internal fun partOf(s: Spot): Int = when (s) {
    Spot.CROWN, Spot.NAFS, Spot.QOLAB, Spot.NOSE, Spot.NOSIYA, Spot.MOUTH -> 2
    Spot.R_KNEE, Spot.L_KNEE, Spot.FOOT_R, Spot.FOOT_L, Spot.KNEES, Spot.FEET, Spot.SKY -> 0
    else -> 1
}

/** Direction in which the head follows the zikr. */
internal fun headFor(s: Spot, k: Float): Pose = when (s) {
    Spot.L_KNEE -> Pose(tilt = 20f * k, nod = 13f * k, turn = 0.7f * k, lean = 5f * k)
    Spot.R_KNEE -> Pose(tilt = -20f * k, nod = 13f * k, turn = -0.7f * k, lean = -5f * k)
    Spot.R_SHOULDER -> Pose(tilt = -15f * k, nod = -3f * k, turn = -0.8f * k, lean = -2.5f * k)
    Spot.L_SHOULDER -> Pose(tilt = 15f * k, nod = -1f * k, turn = 0.8f * k, lean = 2.5f * k)
    Spot.QALB -> Pose(tilt = 12f * k, nod = 11f * k, turn = 0.5f * k, lean = 2.5f * k)
    Spot.RUH -> Pose(tilt = -12f * k, nod = 11f * k, turn = -0.5f * k, lean = -2.5f * k)
    Spot.KHAFI -> Pose(tilt = -6f * k, nod = 9f * k, turn = -0.3f * k)
    Spot.SIRR -> Pose(tilt = 6f * k, nod = 9f * k, turn = 0.3f * k)
    Spot.AKHFO, Spot.CHEST, Spot.NAVEL, Spot.WHOLE -> Pose(nod = 11f * k)
    Spot.CROWN, Spot.QOLAB, Spot.SKY -> Pose(nod = -5f * k)
    Spot.NECK -> Pose(tilt = -5f * k, nod = -4f * k, turn = 0.2f * k)
    else -> Pose(nod = 3f * k)
}
