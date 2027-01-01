package tj.suluki.irfoni.presentation.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlin.math.sin

/* «Боғи зикр»: a garden in which every finished round of the tasbih stands as a plant. */

enum class Plant(val code: Char, val title: String, val hint: String) {
    LOLA('l', "Лола", "давр то 50 дона"),
    GUL('g', "Садбарг", "даври 99–100"),
    SARV('s', "Сарв", "даври 300–500"),
    CHINOR('c', "Чинор", "даври 1000");

    companion object {
        fun of(target: Int) = when {
            target < 60 -> LOLA
            target < 250 -> GUL
            target < 800 -> SARV
            else -> CHINOR
        }
        fun from(c: Char) = entries.firstOrNull { it.code == c } ?: LOLA
    }
}

private val TulipColors = listOf(0xFFE5383B, 0xFFF2A922, 0xFFF4EDE4, 0xFFB565D9, 0xFFFF7A59, 0xFFE85D8A).map { Color(it) }
private val RoseColors = listOf(0xFFF2728C, 0xFFFFD9DF, 0xFFD7263D, 0xFFFFC48C).map { Color(it) }

private fun DrawScope.tulip(s: Float, seed: Int, sway: Float, lit: Float) {
    val stem = Color(0xFF4E9C5A)
    val c = TulipColors[(rnd(seed, 1) * TulipColors.size).toInt().coerceAtMost(TulipColors.size - 1)]
    val n = 3
    for (k in 0 until n) {
        val x0 = (k - 1) * s * 0.16f
        val h = s * (0.62f + 0.20f * rnd(seed, 10 + k)) * (if (k == 1) 1.12f else 1f)
        val tip = Offset(x0 + (k - 1) * s * 0.10f + sway * s * 0.10f, -h)
        val p = Path().apply { moveTo(x0, 0f); quadraticBezierTo(x0, -h * 0.55f, tip.x, tip.y) }
        drawPath(p, stem, style = Stroke(s * 0.030f, cap = StrokeCap.Round))
        for (d in intArrayOf(-1, 1)) {
            val leaf = Path().apply {
                moveTo(x0, 0f)
                quadraticBezierTo(x0 + d * s * 0.17f, -h * 0.30f, x0 + d * s * 0.13f + sway * s * 0.04f, -h * 0.66f)
                quadraticBezierTo(x0 + d * s * 0.03f, -h * 0.34f, x0, 0f)
                close()
            }
            drawPath(leaf, if (d < 0) Color(0xFF3F8A50) else Color(0xFF5FB069))
        }
        val w = s * 0.125f
        val t = s * 0.27f
        for (d in intArrayOf(-1, 1, 0)) {
            val cup = Path().apply {
                moveTo(tip.x, tip.y + t * 0.16f)
                cubicTo(tip.x + d * w * 1.35f - w * 0.75f, tip.y + t * 0.04f, tip.x + d * w * 1.20f - w * 0.50f, tip.y - t * 0.60f, tip.x + d * w * 0.72f, tip.y - t * (if (d == 0) 0.72f else 0.84f))
                cubicTo(tip.x + d * w * 1.20f + w * 0.50f, tip.y - t * 0.60f, tip.x + d * w * 1.35f + w * 0.75f, tip.y + t * 0.04f, tip.x, tip.y + t * 0.16f)
                close()
            }
            val top = mixColor(c, White, if (d == 0) 0.34f else 0.12f)
            val low = mixColor(c, Color(0xFF3A1028), if (d == 0) 0.10f else 0.34f)
            drawPath(cup, Brush.linearGradient(listOf(top, low), Offset(tip.x, tip.y - t * 0.85f), Offset(tip.x, tip.y + t * 0.16f)))
        }
    }
    if (lit > 0f) glow(Offset(0f, -s * 0.7f), s * 0.8f, c, 0.30f * lit)
}

private fun DrawScope.rose(c: Offset, r: Float, col: Color) {
    drawCircle(mixColor(col, Color(0xFF3A0A22), 0.36f), r, c)
    for (k in 0 until 5) {
        val a = k * TAU / 5f + 0.4f
        drawCircle(Brush.radialGradient(listOf(mixColor(col, White, 0.22f), col, mixColor(col, Color(0xFF3A0A22), 0.22f)), center = polar(c, r * 0.36f, a - 0.5f), radius = r * 0.95f), r * 0.60f, polar(c, r * 0.46f, a))
    }
    drawCircle(mixColor(col, Color(0xFF3A0A22), 0.16f), r * 0.40f, c)
    drawArc(mixColor(col, Color(0xFF3A0A22), 0.50f), 30f, 250f, false, Offset(c.x - r * 0.26f, c.y - r * 0.26f), Size(r * 0.52f, r * 0.52f), style = Stroke(r * 0.11f, cap = StrokeCap.Round))
}

private fun DrawScope.rosebush(s: Float, seed: Int, sway: Float, lit: Float) {
    val col = RoseColors[(rnd(seed, 2) * RoseColors.size).toInt().coerceAtMost(RoseColors.size - 1)]
    for (k in 0 until 15) {
        val a = rnd(seed, 20 + k) * TAU
        val q = s * 0.36f * kotlin.math.sqrt(rnd(seed, 40 + k))
        val p = Offset(q * cos(a) * 1.12f + sway * s * 0.03f, -s * 0.40f + q * sin(a) * 0.95f)
        val r = s * (0.13f + 0.07f * rnd(seed, 60 + k))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF6FB572), Color(0xFF37784A), Color(0xFF1D4B37)), center = Offset(p.x - r * 0.35f, p.y - r * 0.5f), radius = r * 1.7f), r, p)
    }
    for (k in 0 until 8) {
        val a = k * 2.39996f + rnd(seed, 3) * 6f
        val q = s * 0.37f * kotlin.math.sqrt((k + 0.5f) / 8f)
        rose(Offset(q * cos(a) * 1.05f + sway * s * 0.04f, -s * 0.43f + q * sin(a) * 0.90f), s * (0.072f + 0.020f * rnd(seed, 80 + k)), col)
    }
    if (lit > 0f) glow(Offset(0f, -s * 0.42f), s * 0.9f, col, 0.30f * lit)
}

private fun DrawScope.cypress(s: Float, seed: Int, sway: Float, lit: Float) {
    val h = s * (1.75f + 0.35f * rnd(seed, 4))
    val w = s * 0.25f
    val lean = sway * s * 0.05f
    drawLine(Color(0xFF5B4130), Offset(0f, 0f), Offset(0f, -h * 0.12f), strokeWidth = s * 0.07f, cap = StrokeCap.Round)
    val body = Path().apply {
        moveTo(0f, -h * 0.05f)
        cubicTo(-w * 1.25f, -h * 0.10f, -w * 1.15f, -h * 0.52f, lean, -h)
        cubicTo(w * 1.15f, -h * 0.52f, w * 1.25f, -h * 0.10f, 0f, -h * 0.05f)
        close()
    }
    drawPath(body, Brush.linearGradient(listOf(Color(0xFF5E9E78), Color(0xFF2C6650), Color(0xFF123A33)), Offset(-w, -h * 0.5f), Offset(w, -h * 0.46f)))
    for (k in 0 until 16) {
        val y = -h * (0.10f + 0.80f * k / 16f)
        val half = w * sin(PI.toFloat() * (0.06f + 0.94f * (1f - (k / 16f)))).coerceAtLeast(0.10f) * 0.72f
        val x = (rnd(seed, 90 + k) - 0.5f) * 1.5f * half + lean * (k / 16f)
        val tuft = Path().apply { moveTo(x, y); quadraticBezierTo(x + w * 0.10f, y - h * 0.055f, x - w * 0.03f, y - h * 0.115f) }
        drawPath(tuft, (if (x < 0) Color(0xFF8CC79B) else Color(0xFF2F6E55)).copy(alpha = 0.50f), style = Stroke(s * 0.018f, cap = StrokeCap.Round))
    }
    if (lit > 0f) glow(Offset(0f, -h * 0.5f), s * 1.1f, Color(0xFFBFF3C8), 0.24f * lit)
}

private fun DrawScope.planeTree(s: Float, seed: Int, sway: Float, lit: Float) {
    val h = s * 1.15f
    val trunk = Path().apply {
        moveTo(-s * 0.14f, 0f)
        quadraticBezierTo(-s * 0.055f, -h * 0.30f, -s * 0.075f, -h * 0.72f)
        lineTo(s * 0.075f, -h * 0.72f)
        quadraticBezierTo(s * 0.055f, -h * 0.30f, s * 0.14f, 0f)
        close()
    }
    drawPath(trunk, Brush.linearGradient(listOf(Color(0xFFB59B7A), Color(0xFF6E5138)), Offset(-s * 0.1f, 0f), Offset(s * 0.1f, 0f)))
    for (d in intArrayOf(-1, 1)) drawLine(Color(0xFF7B5E43), Offset(0f, -h * 0.56f), Offset(d * s * 0.36f, -h * 0.98f), strokeWidth = s * 0.06f, cap = StrokeCap.Round)
    for (k in 0 until 26) {
        val a = k * 2.39996f
        val q = s * 0.66f * kotlin.math.sqrt((26 - k) / 26f)
        val p = Offset(q * cos(a) + sway * s * 0.05f, -h * 1.20f + q * sin(a) * 0.68f)
        val r = s * (0.20f + 0.07f * rnd(seed, 120 + k))
        val warm = rnd(seed, 150 + k)
        drawCircle(
            Brush.radialGradient(
                listOf(mixColor(Color(0xFF9BCB6E), Color(0xFFE2C25A), warm * 0.55f), mixColor(Color(0xFF4E8F4E), Color(0xFF9C8A3A), warm * 0.4f), Color(0xFF224F39)),
                center = Offset(p.x - r * 0.4f, p.y - r * 0.55f), radius = r * 1.75f,
            ),
            r, p,
        )
    }
    if (lit > 0f) glow(Offset(0f, -h * 1.2f), s * 1.5f, Color(0xFFFFE9A8), 0.26f * lit)
}

private val FirstSpots = listOf(
    -0.35f to 0.60f, 0.40f to 0.50f, -0.70f to 0.38f, 0.72f to 0.72f, -0.20f to 0.24f, 0.22f to 0.22f, -0.80f to 0.80f,
    0.85f to 0.40f, -0.45f to 0.46f, 0.30f to 0.88f, -0.90f to 0.56f, 0.16f to 0.35f, -0.25f to 0.90f, 0.66f to 0.20f,
)

/** Where plant [i] stands: how far from the stream (-1 left edge .. 1 right edge) and depth 0 (far) .. 1 (near). */
private fun spot(i: Int): Pair<Float, Float> {
    FirstSpots.getOrNull(i)?.let { return it }
    val a = frac(0.5f + 0.7548777f * (i + 1))
    val b = frac(0.5f + 0.5698403f * (i + 1))
    return (if (a < 0.5f) -1f else 1f) * abs(a - 0.5f) * 2f to b
}

/** Measures of the garden for one size of the picture. */
private class Ground(val w: Float, val h: Float) {
    val u = w / 400f
    val horizon = h * 0.40f
    fun mid(t: Float) = w / 2f + sin(t * 5.2f + 0.4f) * w * 0.050f * t
    fun yOf(t: Float) = horizon + u * 12f + (h - horizon) * 1.02f * t * t
    fun half(t: Float) = u * (3.5f + 44f * t * t + 8f * t)

    /** Foot and size of plant [i]. */
    fun stand(i: Int): Pair<Offset, Float> {
        val (px, pz) = spot(i)
        val z = 0.10f + 0.84f * pz
        val y = horizon + u * 16f + (h - horizon) * 0.92f * z * z
        val s = u * (20f + 74f * z)
        val t = kotlin.math.sqrt(((y - horizon - u * 12f) / ((h - horizon) * 1.02f)).coerceIn(0f, 1f))
        val side = if (px < 0f) -1f else 1f
        val near = half(t) + u * (2f + 7f * t) + s * 0.40f
        val room = (w / 2f - abs(mid(t) - w / 2f) - near - s * 0.18f).coerceAtLeast(0f)
        return Offset(mid(t) + side * (near + abs(px) * room), y) to s
    }
}

private fun DrawScope.plantAt(foot: Offset, s: Float, kind: Plant, seed: Int, sway: Float, lit: Float) {
    withTransform({
        translate(foot.x, foot.y)
        scale(1f, 0.24f, Offset.Zero)
    }) { glow(Offset.Zero, s * 0.55f, Color(0xFF041512), 0.75f) }
    withTransform({ translate(foot.x, foot.y) }) {
        when (kind) {
            Plant.LOLA -> tulip(s, seed, sway, lit)
            Plant.GUL -> rosebush(s * 1.05f, seed, sway, lit)
            Plant.SARV -> cypress(s, seed, sway, lit)
            Plant.CHINOR -> planeTree(s * 1.12f, seed, sway, lit)
        }
    }
}

/**
 * What stands still in the garden: sky, mountains, pavilion, stream, and the plants except the last one ([plants] are in the
 * order in which they were planted). It is drawn once into a picture, because hundreds of leaves are too much for every frame.
 */
fun DrawScope.drawGardenStill(plants: String) {
    val g = Ground(size.width, size.height)
    val w = g.w
    val h = g.h
    val u = g.u
    val horizon = g.horizon
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B1233), Color(0xFF2A2B66), Color(0xFF7A4E86), Color(0xFFE79A7B), Color(0xFFFFD79A)), startY = 0f, endY = horizon * 1.04f), size = Size(w, horizon * 1.05f))
    // young moon
    val m = Offset(w * 0.79f, h * 0.105f)
    glow(m, u * 62f, Color(0xFFFFF0CC), 0.34f)
    val r = u * 15f
    val moon = Path().apply {
        moveTo(m.x + r * 0.10f, m.y - r)
        cubicTo(m.x + r * 1.45f, m.y - r * 0.85f, m.x + r * 1.45f, m.y + r * 0.85f, m.x + r * 0.10f, m.y + r)
        cubicTo(m.x + r * 0.92f, m.y + r * 0.55f, m.x + r * 0.92f, m.y - r * 0.55f, m.x + r * 0.10f, m.y - r)
        close()
    }
    drawPath(moon, Color(0xFFFFF6DC))
    // mountains
    for (k in 0..2) {
        val base = horizon + u * 6f
        val tone = listOf(Color(0xFF8C5F8E), Color(0xFF5B4A80), Color(0xFF2F3E63))[k]
        val p = Path().apply {
            moveTo(0f, base)
            for (i in 0..14) {
                val x = w * i / 14f
                val y = base - u * ((58f - 17f * k) * (0.35f + 0.65f * rnd(i + k * 31, 211)) * (if (i % 2 == 0) 1f else 0.62f))
                lineTo(x, y)
            }
            lineTo(w, base)
            close()
        }
        drawPath(p, Brush.verticalGradient(listOf(mixColor(tone, Color(0xFFFFD3B0), 0.30f), tone), startY = base - u * 60f, endY = base))
    }
    glow(Offset(w / 2f, horizon), w * 0.62f, Color(0xFFFFD79A), 0.50f)
    // meadow
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6E8A58), Color(0xFF2F6B4A), Color(0xFF15463A), Color(0xFF0A2A29)), startY = horizon, endY = h), topLeft = Offset(0f, horizon), size = Size(w, h - horizon))

    pavilion(Offset(w / 2f, horizon + u * 9f), u * 46f)

    // the stream runs from the pavilion to the viewer
    val bank = Path()
    val water = Path()
    val n = 24
    for (side in 0..1) for (i in 0..n) {
        val t = if (side == 0) i / n.toFloat() else 1f - i / n.toFloat()
        val half = g.half(t)
        val x = g.mid(t) + (if (side == 0) -half else half)
        if (side == 0 && i == 0) { bank.moveTo(x - u * 2f, g.yOf(t)); water.moveTo(x, g.yOf(t)) } else {
            bank.lineTo(x + (if (side == 0) -1f else 1f) * u * (1.5f + 7f * t), g.yOf(t))
            water.lineTo(x, g.yOf(t))
        }
    }
    bank.close()
    water.close()
    drawPath(bank, Color(0xFFCDB98A).copy(alpha = 0.55f))
    drawPath(water, Brush.verticalGradient(listOf(Color(0xFFFFD7A0), Color(0xFFB08BB0), Color(0xFF4C6FA8), Color(0xFF1E3F73)), startY = horizon, endY = h))
    // grass
    for (i in 0 until 130) {
        val gx = (rnd(i, 241) - 0.5f) * 2f
        val gz = rnd(i, 242)
        val z = 0.05f + 0.95f * gz
        val y = horizon + u * 16f + (h - horizon) * 0.98f * z * z
        val x = w / 2f + gx * w * 0.5f
        val t = kotlin.math.sqrt(((y - horizon - u * 12f) / ((h - horizon) * 1.02f)).coerceIn(0f, 1f))
        if (abs(x - g.mid(t)) < g.half(t) + u * 12f * t + u * 3f) continue
        val s = u * (3f + 15f * z)
        for (d in -1..1) drawLine(Color(0xFF8DC07A).copy(alpha = 0.32f), Offset(x + d * s * 0.22f, y), Offset(x + d * s * 0.50f, y - s * (0.8f + 0.2f * d)), strokeWidth = u * (0.5f + 0.8f * z), cap = StrokeCap.Round)
    }

    // plants from far to near; of a large garden the last ones are shown
    val from = (plants.length - 150).coerceAtLeast(0)
    for (i in (from until plants.length - 1).sortedBy { spot(it).second }) {
        val (foot, s) = g.stand(i)
        plantAt(foot, s, Plant.from(plants[i]), i, 0.5f * (rnd(i, 245) - 0.5f), 0f)
    }
}

/** What moves in the garden: stars, light on the water, fireflies, and the last plant, which grows while [grow] goes 0..1. */
fun DrawScope.drawGardenLive(plants: String, grow: Float, clock: Float) {
    val g = Ground(size.width, size.height)
    val u = g.u
    for (i in 0 until 46) {
        val p = Offset(g.w * rnd(i, 201), g.horizon * 0.62f * rnd(i, 202))
        drawCircle(White.copy(alpha = (0.25f + 0.55f * (0.5f + 0.5f * sin(clock * (0.6f + rnd(i, 203)) + i))) * (1f - p.y / g.horizon)), u * (0.5f + 0.7f * rnd(i, 204)), p)
    }
    for (i in 0 until 40) {
        val t = frac(rnd(i, 221) + clock * 0.018f)
        val x = g.mid(t) + (rnd(i, 222) - 0.5f) * 1.5f * g.half(t)
        val len = u * (2f + 15f * t) * (0.5f + rnd(i, 223))
        drawLine(Color(0xFFFFF3D6).copy(alpha = 0.60f * sin(PI.toFloat() * t) * (0.5f + 0.5f * sin(clock * 2f + i))), Offset(x - len / 2f, g.yOf(t)), Offset(x + len / 2f, g.yOf(t)), strokeWidth = u * (0.5f + 1.1f * t), cap = StrokeCap.Round)
    }
    if (plants.isNotEmpty()) {
        val i = plants.length - 1
        val k = ease(grow) * (1f + 0.10f * sin(PI.toFloat() * grow.coerceIn(0f, 1f)))
        val (foot, s) = g.stand(i)
        if (k > 0.01f) plantAt(foot, s * k, Plant.from(plants[i]), i, sin(clock * 0.8f), 0.6f + 0.4f * sin(clock * 1.2f))
        if (grow < 1f) for (j in 0 until 14) {
            val a = j * TAU / 14f
            glow(Offset(foot.x + cos(a) * s * 0.9f * grow, foot.y - s * 0.5f + sin(a) * s * 0.7f * grow), u * 5f, Color(0xFFFFF2B8), 1f - grow)
        }
    }
    for (i in 0 until 26) {
        val p = Offset(g.w * frac(rnd(i, 231) + 0.012f * clock * (rnd(i, 232) - 0.5f)) + sin(clock * 0.6f + i) * u * 12f, g.horizon + (g.h - g.horizon) * (0.05f + 0.85f * rnd(i, 233)) + sin(clock * 0.9f + i * 2f) * u * 9f)
        val a = 0.5f + 0.5f * sin(clock * (0.9f + rnd(i, 234)) + i)
        glow(p, u * (5f + 5f * rnd(i, 235)), Color(0xFFFFE9A0), 0.60f * a * a)
        drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.9f * a * a), u * 0.9f, p)
    }
}

/** A domed pavilion with a lighted arch. */
private fun DrawScope.pavilion(foot: Offset, s: Float) {
    val x = foot.x
    val y = foot.y
    val wall = Color(0xFFE9CFA6)
    val blue = Color(0xFF2F9FB0)
    glow(Offset(x, y - s * 0.5f), s * 2.0f, Color(0xFFFFE0A0), 0.45f)
    for (d in intArrayOf(-1, 1)) {
        drawRect(Brush.verticalGradient(listOf(wall, mixColor(wall, Color(0xFF7C4A3A), 0.45f)), startY = y - s * 0.62f, endY = y), topLeft = Offset(x + d * s * 0.60f - s * 0.20f, y - s * 0.56f), size = Size(s * 0.40f, s * 0.56f))
        archAt(Offset(x + d * s * 0.60f, y), s * 0.115f, s * 0.38f, Color(0xFFFFC766).copy(alpha = 0.9f))
        // slender towers with small round tops
        val t = x + d * s * 0.98f
        drawRect(Brush.verticalGradient(listOf(wall, mixColor(wall, Color(0xFF7C4A3A), 0.5f)), startY = y - s * 1.30f, endY = y), topLeft = Offset(t - s * 0.055f, y - s * 1.28f), size = Size(s * 0.11f, s * 1.28f))
        drawRect(blue, topLeft = Offset(t - s * 0.078f, y - s * 1.32f), size = Size(s * 0.156f, s * 0.07f))
        drawPath(dome(Offset(t, y - s * 1.32f), s * 0.075f), Brush.linearGradient(listOf(Color(0xFF8FE3E4), blue, Color(0xFF145B70)), Offset(t - s * 0.08f, 0f), Offset(t + s * 0.08f, 0f)))
    }
    drawRect(Brush.verticalGradient(listOf(Color(0xFFF6E0B8), mixColor(wall, Color(0xFF7C4A3A), 0.40f)), startY = y - s * 0.95f, endY = y), topLeft = Offset(x - s * 0.42f, y - s * 0.90f), size = Size(s * 0.84f, s * 0.90f))
    drawRect(blue, topLeft = Offset(x - s * 0.44f, y - s * 0.94f), size = Size(s * 0.88f, s * 0.06f))
    drawRect(mixColor(wall, Color(0xFF7C4A3A), 0.2f), topLeft = Offset(x - s * 0.27f, y - s * 1.10f), size = Size(s * 0.54f, s * 0.17f))
    drawRect(blue, topLeft = Offset(x - s * 0.285f, y - s * 1.125f), size = Size(s * 0.57f, s * 0.045f))
    val top = Offset(x, y - s * 1.12f)
    drawPath(dome(top, s * 0.315f), Brush.linearGradient(listOf(Color(0xFFA6EDEB), Color(0xFF36A9BA), Color(0xFF125266)), Offset(x - s * 0.34f, 0f), Offset(x + s * 0.34f, 0f)))
    for (k in -3..3) {
        val p = Path().apply { moveTo(x + k * s * 0.088f, top.y); quadraticBezierTo(x + k * s * 0.110f, top.y - s * 0.26f, x, top.y - s * 0.47f) }
        drawPath(p, Color(0xFF0F4A5C).copy(alpha = 0.35f), style = Stroke(s * 0.012f))
    }
    drawCircle(Color(0xFFFFE08A), s * 0.024f, Offset(x, top.y - s * 0.51f))
    archAt(Offset(x, y), s * 0.235f, s * 0.72f, blue)
    archAt(Offset(x, y), s * 0.195f, s * 0.65f, Color(0xFFFFD27A))
    glow(Offset(x, y - s * 0.25f), s * 0.55f, Color(0xFFFFF2C4), 0.80f)
}

private fun dome(c: Offset, r: Float) = Path().apply {
    moveTo(c.x - r * 0.90f, c.y)
    cubicTo(c.x - r * 1.32f, c.y - r * 0.70f, c.x - r * 0.52f, c.y - r * 1.12f, c.x, c.y - r * 1.62f)
    cubicTo(c.x + r * 0.52f, c.y - r * 1.12f, c.x + r * 1.32f, c.y - r * 0.70f, c.x + r * 0.90f, c.y)
    close()
}

private fun DrawScope.archAt(foot: Offset, half: Float, high: Float, color: Color) {
    val p = Path().apply {
        moveTo(foot.x - half, foot.y)
        lineTo(foot.x - half, foot.y - high * 0.58f)
        cubicTo(foot.x - half, foot.y - high * 0.80f, foot.x - half * 0.45f, foot.y - high * 0.90f, foot.x, foot.y - high)
        cubicTo(foot.x + half * 0.45f, foot.y - high * 0.90f, foot.x + half, foot.y - high * 0.80f, foot.x + half, foot.y - high * 0.58f)
        lineTo(foot.x + half, foot.y)
        close()
    }
    drawPath(p, color)
}
