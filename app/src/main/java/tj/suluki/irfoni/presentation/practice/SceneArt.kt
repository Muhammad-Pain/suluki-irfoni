package tj.suluki.irfoni.presentation.practice

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import tj.suluki.irfoni.domain.practice.Act
import tj.suluki.irfoni.domain.practice.Practice
import tj.suluki.irfoni.domain.practice.Scene
import tj.suluki.irfoni.domain.practice.Spot
import tj.suluki.irfoni.domain.practice.Station
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Writes a word or letter with light, centred at a point; size in design units. */
typealias Glyph = DrawScope.(String, Offset, Float, Color) -> Unit

/** Everything a scene needs to know about this moment. */
internal class Moment(
    val p: Practice,
    val step: Int,
    val f: Float,
    /** How far the scene has unfolded, 0..1. */
    val amt: Float,
    val clock: Float,
    val hue: Color,
    val style: SalikStyle,
    val pos: (Spot) -> Offset,
    val glyph: Glyph,
    /** 0..1 of the lesson done, when the tasbih drives the picture; null in the lesson's own animation. */
    val bead: Float? = null,
) {
    val act: Act get() = p.steps[step].act
}

/** The salik sits smaller and lower when the scene needs the sky above him. */
internal fun figureScale(s: Scene): Float = when (s) {
    Scene.LADDER, Scene.BOWS -> 0.56f
    Scene.WORLDS -> 0.60f
    Scene.KAABA, Scene.CHAIN_OF_BEING, Scene.TUR -> 0.66f
    Scene.HORIZON, Scene.GARDEN, Scene.NUR_NABI, Scene.AHMAD, Scene.GREEN_NUR -> 0.74f
    Scene.MOUNTAINS, Scene.THREAD, Scene.DUROOD, Scene.LAMPS, Scene.EIGHT, Scene.FOUR_NAMES, Scene.MUSHAF -> 0.78f
    Scene.RABITA, Scene.UNITY, Scene.SUN, Scene.MOON, Scene.CROWD, Scene.MAJESTY, Scene.QAWS -> 0.84f
    else -> 0.96f
}

private fun arch(inset: Float): Path = Path().apply {
    val l = 34f + inset
    val r = 366f - inset
    moveTo(l, 452f)
    lineTo(l, 170f + inset * 0.3f)
    cubicTo(l, 84f + inset, 120f, 46f + inset, 200f, 6f + inset * 1.35f)
    cubicTo(280f, 46f + inset, r, 84f + inset, r, 170f + inset * 0.3f)
    lineTo(r, 452f)
}
private val Arch0 = arch(0f)
private val Arch1 = arch(9f)
private val Arch2 = arch(22f)

private fun DrawScope.mihrab(m: Moment, a: Float = 1f) {
    drawPath(Arch0, Brush.verticalGradient(listOf(m.hue.copy(alpha = 0.10f * a), Color(0x00000000)), startY = 6f, endY = 420f))
    drawPath(Arch0, Gold.copy(alpha = 0.55f * a), style = Stroke(2f))
    drawPath(Arch1, Gold.copy(alpha = 0.22f * a), style = Stroke(1f))
    drawPath(Arch2, Gold.copy(alpha = 0.30f * a), style = Stroke(1f))
    // a row of small stars between the two lines
    for (i in 0..8) for (sd in 0..1) {
        val y = 190f + i * 30f
        val x = if (sd == 0) 49.5f else 350.5f
        drawPath(starPath(Offset(x, y), 4.2f, 8, 0.7f), Gold.copy(alpha = 0.34f * a), style = Stroke(0.8f))
    }
    val sway = 2.2f * sin(m.clock * 0.6f)
    lamp(Offset(84f + sway, 146f), 0.95f, 0.75f + 0.25f * sin(m.clock * 1.7f), 46f)
    lamp(Offset(316f - sway, 146f), 0.95f, 0.75f + 0.25f * sin(m.clock * 1.9f + 1f), 46f)
}

private fun DrawScope.ground(color: Color, a: Float, y: Float = 400f) {
    drawRect(Brush.verticalGradient(listOf(color.copy(alpha = 0f), color.copy(alpha = a)), startY = y - 40f, endY = 490f), Offset(-200f, y - 40f), Size(800f, 140f))
}

private fun DrawScope.hills(base: Float, h: Float, color: Color, a: Float, salt: Int, peaks: Int = 5) {
    val p = Path().apply {
        moveTo(-220f, 490f)
        lineTo(-220f, base)
        for (i in 0 until peaks + 3) {
            val w = 560f / peaks
            val x0 = -220f + i * w
            val top = base - h * (0.45f + 0.55f * rnd(i, salt))
            lineTo(x0 + w * (0.42f + 0.16f * rnd(i, salt + 1)), top)
            lineTo(x0 + w, base - h * 0.12f * rnd(i, salt + 2))
        }
        lineTo(620f, 490f)
        close()
    }
    drawPath(p, Brush.verticalGradient(listOf(color.copy(alpha = a), color.copy(alpha = a * 0.25f)), startY = base - h, endY = base + 90f))
}

private fun DrawScope.waves(y: Float, amp: Float, color: Color, a: Float, clock: Float, k: Float, fill: Boolean) {
    val p = Path().apply {
        moveTo(-200f, y + amp * sin(clock - 200f * k))
        var x = -200f
        while (x < 600f) {
            x += 20f
            lineTo(x, y + amp * sin(clock + x * k))
        }
        if (fill) { lineTo(600f, 500f); lineTo(-200f, 500f); close() }
    }
    if (fill) drawPath(p, Brush.verticalGradient(listOf(color.copy(alpha = a), color.copy(alpha = a * 0.55f)), startY = y - amp, endY = 480f))
    else drawPath(p, color.copy(alpha = a), style = Stroke(1.4f, cap = StrokeCap.Round))
}

internal fun DrawScope.kaaba(c: Offset, s: Float, a: Float = 1f) {
    val front = Path().apply { moveTo(c.x - 26f * s, c.y - 26f * s); lineTo(c.x + 12f * s, c.y - 20f * s); lineTo(c.x + 12f * s, c.y + 30f * s); lineTo(c.x - 26f * s, c.y + 22f * s); close() }
    val side = Path().apply { moveTo(c.x + 12f * s, c.y - 20f * s); lineTo(c.x + 30f * s, c.y - 28f * s); lineTo(c.x + 30f * s, c.y + 18f * s); lineTo(c.x + 12f * s, c.y + 30f * s); close() }
    val top = Path().apply { moveTo(c.x - 26f * s, c.y - 26f * s); lineTo(c.x - 8f * s, c.y - 33f * s); lineTo(c.x + 30f * s, c.y - 28f * s); lineTo(c.x + 12f * s, c.y - 20f * s); close() }
    drawPath(front, Color(0xFF17171B).copy(alpha = a))
    drawPath(side, Color(0xFF0B0B0E).copy(alpha = a))
    drawPath(top, Color(0xFF2B2B33).copy(alpha = a))
    val band = Path().apply { moveTo(c.x - 26f * s, c.y - 13f * s); lineTo(c.x + 12f * s, c.y - 6f * s); lineTo(c.x + 30f * s, c.y - 14.5f * s); lineTo(c.x + 30f * s, c.y - 8.5f * s); lineTo(c.x + 12f * s, c.y + 0.5f * s); lineTo(c.x - 26f * s, c.y - 6.5f * s); close() }
    drawPath(band, Brush.linearGradient(listOf(Color(0xFFF7DC82).copy(alpha = a), Gold.copy(alpha = a), Color(0xFF8E6B1C).copy(alpha = a)), Offset(c.x - 26f * s, c.y), Offset(c.x + 30f * s, c.y)))
    val door = Path().apply { moveTo(c.x - 4f * s, c.y + 4f * s); lineTo(c.x + 6f * s, c.y + 6f * s); lineTo(c.x + 6f * s, c.y + 23f * s); lineTo(c.x - 4f * s, c.y + 21f * s); close() }
    drawPath(door, Gold.copy(alpha = 0.9f * a))
    drawPath(front, Gold.copy(alpha = 0.35f * a), style = Stroke(0.8f))
}

private fun DrawScope.tree(c: Offset, s: Float, leaf: Color, clock: Float, a: Float) {
    val trunk = Color(0xFFB98F4A).copy(alpha = a)
    drawLine(trunk, Offset(c.x, c.y + 26f * s), Offset(c.x, c.y - 2f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
    for (i in -2..2) {
        val e = Offset(c.x + i * 12f * s, c.y - (22f - abs(i) * 6f) * s)
        drawLine(trunk, Offset(c.x, c.y + 6f * s), e, strokeWidth = 1.8f * s, cap = StrokeCap.Round)
        for (k in 0 until 7) {
            val q = polar(e, (4f + 6f * rnd(i * 7 + k, 31)) * s, rnd(i * 7 + k, 32) * TAU + 0.12f * sin(clock + k))
            drawCircle(leaf.copy(alpha = a * (0.55f + 0.45f * rnd(k, 33))), (2.2f + 1.6f * rnd(i + k, 34)) * s, q)
        }
    }
}

/** The symbol of one station, drawn with light only. */
private fun DrawScope.station(st: Station, c: Offset, s: Float, color: Color, a: Float, clock: Float) {
    val col = color.copy(alpha = a)
    glow(c, 44f * s, color, 0.5f * a)
    when (st) {
        Station.ARSH -> {
            for (i in 0..2) drawArc(color.copy(alpha = a * (1f - i * 0.25f)), 180f, 180f, false, Offset(c.x - (40f - i * 8f) * s, c.y - (16f - i * 3f) * s), Size((80f - i * 16f) * s, (44f - i * 9f) * s), style = Stroke(2f * s, cap = StrokeCap.Round))
            for (i in 0..8) { val an = PI.toFloat() * (1f + i / 8f); drawLine(color.copy(alpha = a * (0.4f + 0.4f * sin(clock * 1.5f + i))), polar(Offset(c.x, c.y + 6f * s), 42f * s, an), polar(Offset(c.x, c.y + 6f * s), 54f * s, an), strokeWidth = 1.4f * s, cap = StrokeCap.Round) }
        }
        Station.KURSI -> {
            drawArc(col, 0f, 180f, false, Offset(c.x - 30f * s, c.y - 16f * s), Size(60f * s, 26f * s), style = Stroke(2.4f * s, cap = StrokeCap.Round))
            drawLine(col, Offset(c.x - 34f * s, c.y - 3f * s), Offset(c.x + 34f * s, c.y - 3f * s), strokeWidth = 2.4f * s, cap = StrokeCap.Round)
            for (i in -3..3) drawCircle(color.copy(alpha = a * (0.5f + 0.5f * sin(clock * 2f + i))), 1.7f * s, Offset(c.x + i * 9f * s, c.y - 10f * s))
        }
        Station.LAWH -> {
            drawRoundRect(color.copy(alpha = 0.16f * a), Offset(c.x - 19f * s, c.y - 24f * s), Size(38f * s, 48f * s), CornerRadius(6f * s, 6f * s))
            drawRoundRect(col, Offset(c.x - 19f * s, c.y - 24f * s), Size(38f * s, 48f * s), CornerRadius(6f * s, 6f * s), style = Stroke(1.8f * s))
            val lines = 6
            val w = frac(clock * 0.12f) * lines
            for (i in 0 until lines) { val t = (w - i).coerceIn(0f, 1f); if (t > 0f) drawLine(col, Offset(c.x + 13f * s, c.y + (-17f + i * 7f) * s), Offset(c.x + (13f - 26f * t) * s, c.y + (-17f + i * 7f) * s), strokeWidth = 1.7f * s, cap = StrokeCap.Round) }
        }
        Station.QALAM -> {
            val w = frac(clock * 0.16f)
            val tip = Offset(c.x + (22f - 44f * w) * s, c.y + 16f * s + 1.5f * s * sin(clock * 9f))
            drawLine(color.copy(alpha = 0.7f * a), Offset(c.x + 22f * s, c.y + 17f * s), Offset(tip.x, c.y + 17f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
            val e = Offset(tip.x + 17f * s, tip.y - 40f * s)
            drawLine(col, tip, e, strokeWidth = 4.4f * s, cap = StrokeCap.Round)
            drawLine(White.copy(alpha = 0.7f * a), mix(tip, e, 0.15f), mix(tip, e, 0.9f), strokeWidth = 1.1f * s, cap = StrokeCap.Round)
            glow(tip, 12f * s, White, 0.7f * a)
        }
        Station.SIDRA -> tree(Offset(c.x, c.y - 2f * s), s, color, clock, a)
        Station.JANNAT -> {
            for (i in -1..1) {
                val x = c.x + i * 24f * s
                val h = if (i == 0) 40f else 30f
                val ar = Path().apply { moveTo(x - 9f * s, c.y + 18f * s); lineTo(x - 9f * s, c.y + (18f - h * 0.6f) * s); quadraticBezierTo(x - 9f * s, c.y + (18f - h * 0.9f) * s, x, c.y + (18f - h) * s); quadraticBezierTo(x + 9f * s, c.y + (18f - h * 0.9f) * s, x + 9f * s, c.y + (18f - h * 0.6f) * s); lineTo(x + 9f * s, c.y + 18f * s) }
                drawPath(ar, color.copy(alpha = 0.18f * a))
                drawPath(ar, col, style = Stroke(1.7f * s, cap = StrokeCap.Round))
                flower(Offset(x + 12f * s, c.y + 14f * s), 4.5f * s, Color(0xFFFF9DB0), a, clock * 0.2f)
            }
            for (k in 0..1) { val yy = c.y + (21f + k * 4f) * s; val sh = 5f * sin(clock * 1.4f + k); drawLine(Color(0xFF7CC7FF).copy(alpha = 0.8f * a), Offset(c.x - 36f * s + sh, yy), Offset(c.x + 36f * s + sh, yy), strokeWidth = 1.6f * s, cap = StrokeCap.Round) }
        }
        Station.SAMO -> {
            for (i in 0..6) drawArc(color.copy(alpha = a * (0.95f - i * 0.1f)), 200f, 140f, false, Offset(c.x - (14f + i * 5f) * s, c.y - (6f + i * 4.4f) * s), Size((28f + i * 10f) * s, (28f + i * 9f) * s), style = Stroke(1.4f * s, cap = StrokeCap.Round))
            for (i in 0..6) sparkle(Offset(c.x + (rnd(i, 41) - 0.5f) * 66f * s, c.y + (rnd(i, 42) - 0.6f) * 40f * s), 3.4f * s, White, a * (0.4f + 0.6f * sin(clock * 2f + i).coerceAtLeast(0f)))
        }
        Station.KAABA -> kaaba(c, 0.82f * s, a)
    }
}

internal fun ladderY(i: Int) = 34f + i * 23.5f

private fun DrawScope.heavens(m: Moment) {
    val sky = Color(m.p.sky)
    glow(Offset(200f, -10f), 220f, sky, 0.38f)
    stars(46, -40f, 230f, m.clock, White, 0.7f, m.p.maqom)
    // the maqom's own star turns at the top
    val n = 6 + m.p.maqom
    drawPath(starPath(Offset(200f, 6f), 22f, n, 0.62f, m.clock * 0.12f), sky.copy(alpha = 0.55f), style = Stroke(1.2f))
    drawPath(starPath(Offset(200f, 6f), 14f, n, 0.5f, -m.clock * 0.18f), sky.copy(alpha = 0.8f), style = Stroke(1f))
}

private fun DrawScope.ladder(m: Moment) {
    heavens(m)
    val sky = Color(m.p.sky)
    val cy = 420f
    val active = m.p.station?.ordinal ?: -1
    val rising = m.act == Act.RISE
    Station.entries.forEachIndexed { i, st ->
        val y = ladderY(i)
        val r = cy - y
        val passed = if (rising) ((1f - i / 7f) < m.f * 1.15f) else false
        val on = i == active
        val a = if (on) 0.85f else if (passed) 0.7f else 0.20f
        drawArc(sky.copy(alpha = a), 180f, 180f, false, Offset(200f - r, y), Size(r * 2f, r * 2f), style = Stroke(if (on) 2.2f else 1f))
        if (!on) drawCircle(sky.copy(alpha = if (passed) 0.95f else 0.45f), if (passed) 3.2f else 2f, Offset(200f, y))
    }
    m.p.station?.let { st -> station(st, Offset(200f, ladderY(st.ordinal)), 1.0f, lerpC(sky, m.hue, 0.35f), 1f, m.clock) }
}

internal fun lerpC(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t)

private fun DrawScope.bows(m: Moment) {
    heavens(m)
    val sky = Color(m.p.sky)
    val adno = m.p.glyph == "2"
    val t = m.bead?.let { ease(it) } ?: if (m.act == Act.RISE) ease(m.f) else if (m.step > 2) 1f else 0f
    // two bows of light come close: "қоба қавсайн"; for "ав адно" they almost become one circle
    val gap = lerpF(70f, if (adno) 1.5f else 13f, t)
    val r = 58f
    val c = Offset(200f, 104f)
    for (sd in 0..1) {
        val dir = if (sd == 0) -1f else 1f
        val y = c.y + dir * gap * 0.5f
        drawArc(sky.copy(alpha = 0.9f), if (sd == 0) 180f else 0f, 180f, false, Offset(c.x - r, y - r), Size(r * 2f, r * 2f), style = Stroke(3f, cap = StrokeCap.Round))
        drawArc(sky.copy(alpha = 0.30f), if (sd == 0) 180f else 0f, 180f, false, Offset(c.x - r - 7f, y - r - 7f), Size(r * 2f + 14f, r * 2f + 14f), style = Stroke(1.2f, cap = StrokeCap.Round))
        drawLine(sky.copy(alpha = 0.55f), Offset(c.x - r, y), Offset(c.x + r, y), strokeWidth = 1f)
    }
    glow(c, 30f + 40f * t, White, 0.25f + 0.65f * t)
}

private fun DrawScope.worlds(m: Moment) {
    heavens(m)
    val sky = Color(m.p.sky)
    val up = Offset(200f, 72f)
    val low = Offset(200f, 172f)
    val t = if (m.act == Act.DESCEND) m.f else if (m.step > 2) 1f else 0f
    // malakut: a disc of pure light
    glow(up, 74f, Color(0xFFD9E6FF), 0.35f + 0.3f * (if (t in 0.2f..0.65f) 1f else 0f))
    ring(up, 40f, sky, 0.8f, 1.6f)
    for (i in 0 until 12) { val q = polar(up, 40f, i * TAU / 12f + m.clock * 0.15f); sparkle(q, 5f, White, 0.55f + 0.35f * sin(m.clock * 2f + i)) }
    // mulk: the visible world
    glow(low, 66f, JadeC, 0.28f + 0.35f * (if (t > 0.6f) 1f else 0f))
    drawCircle(Brush.radialGradient(listOf(Color(0xFF2F7F9E), Color(0xFF123A55)), center = Offset(low.x - 8f, low.y - 8f), radius = 34f), 27f, low)
    for (i in 0..4) drawCircle(Color(0xFF6CC08B).copy(alpha = 0.9f), 4f + 4f * rnd(i, 51), polar(low, 15f * rnd(i, 52), i * 1.3f + m.clock * 0.1f))
    ring(low, 27f, sky, 0.8f, 1.4f)
    m.glyph(this, "малакут", Offset(294f, 72f), 13f, sky.copy(alpha = 0.85f))
    m.glyph(this, "мулк", Offset(270f, 172f), 13f, sky.copy(alpha = 0.85f))
}

internal val JadeC = Color(0xFF5BF0A8)

private fun DrawScope.crowd(m: Moment) {
    for (i in 0 until 9) {
        val dir = if (i % 2 == 0) 1f else -1f
        val x = -40f + 480f * frac(rnd(i, 61) + dir * m.clock * (0.018f + 0.012f * rnd(i, 62)))
        val y = 330f + 60f * rnd(i, 63)
        val s = 0.8f + (y - 330f) / 120f
        val c = lerpC(Color(0xFF5B7A86), Color(0xFF8A6B55), rnd(i, 64)).copy(alpha = 0.42f)
        val bob = 2f * sin(m.clock * 4f + i)
        drawCircle(c, 9f * s, Offset(x, y - 62f * s + bob))
        val b = Path().apply { moveTo(x - 6f * s, y - 52f * s + bob); cubicTo(x - 20f * s, y - 46f * s, x - 17f * s, y - 10f * s, x - 18f * s, y + 14f * s); lineTo(x + 18f * s, y + 14f * s); cubicTo(x + 17f * s, y - 10f * s, x + 20f * s, y - 46f * s, x + 6f * s, y - 52f * s + bob); close() }
        drawPath(b, c)
    }
}

/** What is behind the salik. */
internal fun DrawScope.sceneBack(m: Moment) {
    val a = m.amt
    val h = m.hue
    val t = m.clock
    when (m.p.scene) {
        Scene.MIHRAB, Scene.LETTER, Scene.QUNUT -> {
            if (m.p.scene == Scene.QUNUT) { stars(40, -30f, 170f, t); moon(Offset(320f, 62f), 20f, 1f) }
            mihrab(m, if (m.p.scene == Scene.QUNUT) 0.6f else 1f)
        }
        Scene.CLEANSING -> { mihrab(m, 0.8f); motes(26, -20f, 420f, t, 1f, Color(0xFFBFE8FF), 0.75f, 0.16f) }
        Scene.LAMPS -> {
            for (i in 0 until 11) {
                val an = PI.toFloat() * (1.02f + 0.96f * i / 10f)
                val c = Offset(200f + 172f * cos(an), 246f + 214f * sin(an))
                val lit = if (m.bead != null) (m.bead * 11f - i).coerceIn(0.05f, 0.9f) else if (i < m.step) 0.75f else if (i == m.step) 0.35f + 0.65f * ease(m.f * 2f) else 0.05f
                lamp(c, if (m.bead == null && i == m.step) 1.45f else 1.05f, lit, 0f)
            }
        }
        Scene.BODY_ZIKR -> { mihrab(m, 0.6f); glow(Offset(200f, 250f), 220f, h, 0.18f + 0.25f * a) }
        Scene.UNITY -> {
            stars(70, -40f, 330f, t, White, 0.75f * (1f - 0.92f * a))
            val c = Offset(200f, 26f)
            glow(c, 40f + 50f * a, h, 0.35f + 0.6f * a)
            drawCircle(White, 2.5f + 2.5f * a, c)
            for (i in 0..2) ring(c, 16f + i * 15f + 3f * sin(t + i), h, 0.35f * a)
        }
        Scene.NUR_NABI -> {
            val c = Offset(200f, 34f)
            for (i in 0 until 16) { val an = i * TAU / 16f + t * 0.06f; beam(polar(c, 20f, an), polar(c, 92f + 8f * sin(t + i), an), 1.5f, 7f, Color(0xFFBFF7D8), 0.20f + 0.18f * a) }
            glow(c, 86f, Color(0xFF9CF5C8), 0.75f)
            glow(c, 30f, White, 0.95f)
            // the prophet to whom this fayz came is only a star with a name
            val s = Offset(318f, 104f)
            beam(c, s, 2f, 6f, h, 0.45f * a)
            sparkle(s, 13f + 2f * sin(t * 2f), h, 0.95f * a)
            glow(s, 28f, h, 0.6f * a)
            m.glyph(this, m.p.glyph, Offset(312f, 128f), 13f, White.copy(alpha = 0.9f * a))
        }
        Scene.MAIYAT -> {
            for (i in 0 until 60) {
                val an = rnd(i, 71) * TAU + t * 0.05f * (if (i % 2 == 0) 1f else -1f)
                val r = 60f + 190f * rnd(i, 72)
                val pulse = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 1.6f - r * 0.02f))
                val q = polar(Offset(200f, 240f), r, an)
                glow(q, 9f, h, 0.55f * a * pulse)
                drawCircle(White.copy(alpha = 0.35f + 0.55f * a * pulse), 1.5f, q)
            }
            for (i in 0..3) ring(Offset(200f, 240f), 90f + i * 45f + 8f * sin(t * 1.6f - i), h, 0.16f * a)
        }
        Scene.NEAR -> {
            val c = if (m.p.steps.any { it.at == Spot.NAFS }) m.pos(Spot.NAFS) else m.pos(Spot.QALB)
            for (i in 0 until 7) {
                val ph = 1f - frac(t * 0.16f + i / 7f)
                ring(c, 14f + 210f * ph, h, (1f - ph) * 0.65f * (0.4f + 0.6f * a), 1.6f)
            }
            if (m.p.maqom == 1) for (i in 0 until 24) sparkle(polar(Offset(200f, 240f), 188f, i * TAU / 24f + t * 0.08f), 4f, h, 0.6f)
        }
        Scene.THREAD -> {
            val c = Offset(200f, 10f)
            glow(c, 90f, h, 0.6f)
            stars(26, -30f, 150f, t, h, 0.6f)
        }
        Scene.QAWS -> {
            val c = m.pos(Spot.NAFS)
            val r = 126f
            val k = 0.25f + 0.75f * a
            drawArc(Brush.radialGradient(listOf(Color(0xFFFFE9A8).copy(alpha = 0.75f * k), Color(0xFFFFB347).copy(alpha = 0.35f * k), Color(0xFFFF8A3C).copy(alpha = 0f)), center = c, radius = r), 180f, 180f, true, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f))
            drawArc(GoldSoft.copy(alpha = 0.95f * k), 180f, 180f, false, Offset(c.x - r * 0.8f, c.y - r * 0.8f), Size(r * 1.6f, r * 1.6f), style = Stroke(3f, cap = StrokeCap.Round))
            for (i in 0..12) { val an = PI.toFloat() * (1f + i / 12f); drawLine(GoldSoft.copy(alpha = 0.55f * k * (0.6f + 0.4f * sin(t * 2f + i))), polar(c, r * 0.86f, an), polar(c, r * (1.04f + 0.05f * sin(t + i)), an), strokeWidth = 2.2f, cap = StrokeCap.Round) }
        }
        Scene.ZOHIR -> {
            val k = 0.25f + 0.75f * a
            stars(40, -30f, 130f, t, White, 0.9f * k)
            sun(Offset(326f, 60f), 20f, k, t)
            hills(330f, 120f, Color(0xFF3F8F77), 0.75f * k, 3)
            hills(372f, 80f, Color(0xFF1F6A55), 0.85f * k, 9)
            tree(Offset(56f, 352f), 1.35f, Color(0xFF6FD08C), t, k)
            tree(Offset(346f, 362f), 1.15f, Color(0xFF6FD08C), t, k)
            for (i in 0..2) { val x = frac(0.2f + i * 0.3f + t * 0.02f) * 440f - 20f; val y = 150f + i * 22f; bird(Offset(x, y), 7f, t + i, White.copy(alpha = 0.7f * k)) }
        }
        Scene.SADR -> mihrab(m, 0.7f)
        Scene.ELEMENTS -> {
            for (i in 0 until 9) { val x = 40f + i * 40f; beam(Offset(200f + (x - 200f) * 0.25f, -60f), Offset(x, 400f), 1f, 9f, Color(0xFFFFE9A8), 0.16f + 0.10f * sin(t * 1.3f + i)) }
            glow(Offset(200f, -30f), 130f, Color(0xFFFFE9A8), 0.7f)
        }
        Scene.WINGS -> {
            stars(30, -30f, 160f, t)
            val s = figureScale(m.p.scene)
            wings(Offset(200f, m.pos(Spot.CHEST).y), 0.25f + 0.75f * a, t, h, s)
        }
        Scene.FLOWERS -> { mihrab(m, 0.5f); ground(Color(0xFF5B3A1E), 0.8f, 410f) }
        Scene.ONE_BODY -> { mihrab(m, 0.4f); glow(Offset(200f, 250f), 200f, h, 0.45f * a) }
        Scene.MOUNTAINS -> {
            stars(50, -40f, 200f, t)
            moon(Offset(322f, 50f), 17f, 1f)
            hills(330f, 210f, Color(0xFF5E7C86), 0.75f, 21, 4)
            hills(368f, 150f, Color(0xFF3B5560), 0.9f, 27, 4)
            val letters = listOf("الم", "يس", "طه", "حم", "ق", "ن")
            letters.forEachIndexed { i, s -> val y = 40f + 34f * rnd(i, 81) + 5f * sin(t * 0.7f + i); m.glyph(this, s, Offset(44f + i * 48f, y), 17f, h.copy(alpha = (0.25f + 0.6f * a) * (0.6f + 0.4f * sin(t + i)))) }
        }
        Scene.KAABA -> {
            stars(40, -40f, 150f, t)
            val c = Offset(196f, 104f)
            glow(c, 130f, h, 0.30f + 0.35f * a)
            for (k in 0 until 3) for (i in 0 until 22) {
                val an = i * TAU / 22f - t * (0.34f - k * 0.07f)
                val rx = 74f + k * 22f
                val q = Offset(c.x + rx * cos(an), c.y + 22f + rx * 0.33f * sin(an))
                if (sin(an) < 0f) drawCircle(White.copy(alpha = 0.55f), 1.7f, q)
            }
            kaaba(c, 1.5f)
            for (k in 0 until 3) for (i in 0 until 22) {
                val an = i * TAU / 22f - t * (0.34f - k * 0.07f)
                val rx = 74f + k * 22f
                val q = Offset(c.x + rx * cos(an), c.y + 22f + rx * 0.33f * sin(an))
                if (sin(an) >= 0f) { glow(q, 6f, h, 0.7f); drawCircle(White.copy(alpha = 0.95f), 1.9f, q) }
            }
        }
        Scene.MUSHAF -> { mihrab(m, 0.7f); glow(Offset(200f, 330f), 210f, h, 0.20f + 0.35f * a) }
        Scene.SALAT -> mihrab(m, 0.9f)
        Scene.HORIZON -> {
            stars(60, -40f, 220f, t)
            val v = Offset(200f, 20f)
            glow(v, 120f, h, 0.55f + 0.35f * a)
            val road = Path().apply { moveTo(150f, 250f); lineTo(196f, 26f); lineTo(204f, 26f); lineTo(250f, 250f); close() }
            drawPath(road, Brush.verticalGradient(listOf(h.copy(alpha = 0.75f), h.copy(alpha = 0.03f)), startY = 20f, endY = 250f))
            for (i in 0..5) { val ph = frac(i / 6f + t * 0.10f); val y = lerpF(240f, 28f, ph); val w = lerpF(46f, 4f, ph); drawLine(White.copy(alpha = 0.6f * sin(ph * PI.toFloat())), Offset(200f - w, y), Offset(200f + w, y), strokeWidth = 1.2f, cap = StrokeCap.Round) }
        }
        Scene.KHULLAT -> {
            mihrab(m, 0.35f)
            // the fire of Ibrahim (a) becomes a garden
            for (i in 0 until 13) {
                val x = 26f + i * 29f
                val back = 392f + 18f * sin(i * 1.9f)
                val w = (a * 1.6f - i / 13f * 0.6f).coerceIn(0f, 1f)
                flame(Offset(x, back + 36f), 92f + 34f * rnd(i, 91), t, (1f - w) * 0.85f, i)
                flower(Offset(x, back - 6f - 26f * rnd(i, 92)), 11f * w, if (i % 3 == 0) Color(0xFFFF9DB0) else if (i % 3 == 1) Color(0xFFFFFFFF) else Color(0xFFFFB347), w, t * 0.1f)
                if (w > 0.1f) drawLine(Color(0xFF5BAF72).copy(alpha = w), Offset(x, back - 2f - 26f * rnd(i, 92)), Offset(x, back + 36f), strokeWidth = 1.8f, cap = StrokeCap.Round)
            }
            ring(Offset(172f, 96f), 46f, h, 0.55f * a, 2f)
            ring(Offset(228f, 96f), 46f, h, 0.55f * a, 2f)
        }
        Scene.TUR -> {
            stars(56, -40f, 200f, t)
            val top = Offset(228f, 78f)
            glow(top, 130f, h, 0.45f + 0.45f * a)
            for (i in 0 until 9) { val an = PI.toFloat() * (1f + i / 8f); beam(top, polar(top, 118f, an), 1f, 7f, h, 0.30f * a) }
            val mt = Path().apply { moveTo(-220f, 300f); lineTo(-120f, 250f); lineTo(-40f, 330f); lineTo(80f, 214f); lineTo(140f, 236f); lineTo(214f, 86f); lineTo(240f, 82f); lineTo(300f, 190f); lineTo(340f, 170f); lineTo(460f, 320f); lineTo(540f, 260f); lineTo(620f, 330f); lineTo(620f, 490f); lineTo(-220f, 490f); close() }
            drawPath(mt, Brush.verticalGradient(listOf(Color(0xFFB59A6B), Color(0xFF4A4334), Color(0xFF14130F)), startY = 80f, endY = 420f))
            drawPath(mt, h.copy(alpha = 0.5f), style = Stroke(1.2f))
            tree(Offset(222f, 62f), 0.8f, Color(0xFFFFE9A8), t, 0.4f + 0.6f * a)
        }
        Scene.GREEN_NUR, Scene.AHMAD -> {
            val c = Offset(200f, 60f)
            glow(Offset(200f, 180f), 260f, Color(0xFF2FBF82), 0.30f + 0.15f * sin(t * 0.8f))
            for (i in 0 until 18) { val an = i * TAU / 18f + t * 0.05f; beam(polar(c, 34f, an), polar(c, 130f, an), 1f, 8f, h, 0.18f) }
            glow(c, 90f, h, 0.55f)
            drawPath(starPath(c, 62f, 12, 0.86f, t * 0.05f), Gold.copy(alpha = 0.55f), style = Stroke(1.2f))
            if (m.p.scene == Scene.AHMAD) ring(Offset(c.x - 4f, c.y + 2f), 13f + 2.5f * sin(t * 2f), GoldSoft, 0.55f * a, 2f)
            m.glyph(this, m.p.glyph, c, if (m.p.glyph.length > 6) 34f else 42f, GoldSoft)
            motes(18, 20f, 420f, t, 1f, h, 0.7f)
        }
        Scene.HAYRAT -> {
            glow(Offset(200f, 200f), 380f, h, 0.35f + 0.45f * a)
            for (i in 0 until 5) ring(Offset(200f, 230f), 60f + 70f * frac(t * 0.05f + i / 5f) * 3f, White, 0.30f * (1f - frac(t * 0.05f + i / 5f)))
            if (m.p.glyph.isNotEmpty()) m.glyph(this, m.p.glyph, Offset(200f, 14f), 34f, White.copy(alpha = 0.95f))
        }
        Scene.LADDER -> ladder(m)
        Scene.WORLDS -> worlds(m)
        Scene.BOWS -> bows(m)
        Scene.ASCENT -> { mihrab(m, 0.6f); motes(44, 20f, 430f, t, -1f, h, 0.9f, 0.14f) }
        Scene.DESCENT -> { mihrab(m, 0.6f); motes(44, 0f, 420f, t, 1f, h, 0.9f, 0.14f) }
        Scene.MALAKUT -> {
            stars(90, -40f, 330f, t, h, 0.9f)
            for (i in 0..2) drawArc(h.copy(alpha = 0.28f - i * 0.07f), 180f, 180f, false, Offset(200f - 190f - i * 26f, 40f - i * 26f), Size(380f + i * 52f, 380f + i * 52f), style = Stroke(1.2f))
        }
        Scene.HEART_LAMP -> { mihrab(m, 0.8f) }
        Scene.DUROOD -> {
            glow(Offset(200f, 0f), 150f, h, 0.7f)
            for (i in 0 until 9) flower(Offset(24f + i * 44f, 424f + 10f * sin(i * 2f)), 9f, if (i % 2 == 0) Color(0xFFFF9DB0) else Color(0xFFFFD1DC), 0.85f, t * 0.1f + i)
        }
        Scene.CROWD -> { mihrab(m, 0.3f); crowd(m) }
        Scene.EIGHT -> {
            val names = listOf("Ҳаёт", "Илм", "Қудрат", "Ирода", "Самъ", "Басар", "Калом", "Таквин")
            val on = if (m.bead != null) 2f + m.bead * 7f else if (m.act == Act.SCENE) m.f * 8.4f else if (m.step > 1) 9f else 0f
            names.forEachIndexed { i, s ->
                val an = PI.toFloat() * (1.06f + 0.88f * i / 7f)
                val q = Offset(200f + 168f * cos(an), 232f + 200f * sin(an))
                val k = (on - i).coerceIn(0f, 1f)
                glow(q, 30f, h, 0.15f + 0.65f * k)
                drawPath(starPath(q, 9f + 3f * k, 8, 0.6f, t * 0.2f), h.copy(alpha = 0.35f + 0.65f * k))
                m.glyph(this, s, Offset(q.x, q.y + 21f), 12.5f, White.copy(alpha = 0.25f + 0.7f * k))
            }
        }
        Scene.MANY_ONE -> {
            val k = if (m.bead == null && m.act == Act.OPEN && m.step > 1) 1f - a else a
            val c = if (m.p.steps.any { it.at == Spot.SIRR }) m.pos(Spot.SIRR) else Offset(200f, 60f)
            for (i in 0 until 26) {
                val home = Offset(20f + 360f * rnd(i, 101), 20f + 330f * rnd(i, 102))
                val q = mix(home, c, ease(k * 1.25f - rnd(i, 103) * 0.25f))
                val col = listOf(Color(0xFF7CC7FF), Color(0xFFFF9DB0), Color(0xFF6FD08C), Color(0xFFFFD54F))[i % 4]
                val al = 0.85f * (1f - 0.75f * k)
                when (i % 3) { 0 -> flower(q, 9f * (1f - 0.7f * k), col, al, t * 0.3f + i); 1 -> drawPath(starPath(q, 7f * (1f - 0.7f * k), 6), col.copy(alpha = al)); else -> ring(q, 6f * (1f - 0.7f * k), col, al, 2f) }
            }
            glow(c, 30f + 70f * k, h, 0.3f + 0.65f * k)
            drawCircle(White.copy(alpha = 0.4f + 0.6f * k), 2f + 5f * k, c)
        }
        Scene.FACES -> {
            stars(30, -30f, 150f, t)
            val sides = listOf(Offset(372f, 190f), Offset(28f, 190f), Offset(200f, 0f))
            sides.forEachIndexed { i, q -> val on = m.bead != null || m.step - 1 == i; for (k in 0..6) beam(q, mix(q, Offset(200f + (k - 3) * 30f, 130f), 0.55f), 1f, 8f, h, if (on) 0.40f else 0.05f); glow(q, if (on) 80f else 40f, h, if (on) 0.9f else 0.3f) }
        }
        Scene.CHAIN_OF_BEING -> {
            val names = listOf("хок", "об", "ҳаво", "нор", "нур", "рӯҳ", "Ҳақ")
            val cols = listOf(0xFFB98256, 0xFF7CC7FF, 0xFFD5EEF5, 0xFFFF8A3C, 0xFFFFF1C9, 0xFFFF9DB0, 0xFFFFFFFF).map { Color(it) }
            val k = if (m.bead != null) m.bead * 7f else when (m.step) { 1 -> m.f * 7f; 2 -> 7f; 3 -> 7f * (1f - m.f); else -> 0f }
            names.forEachIndexed { i, s ->
                val q = Offset(200f + 58f * sin(i * 0.9f), 176f - i * 27f)
                val on = (k - i).coerceIn(0f, 1f)
                if (i > 0) drawLine(Gold.copy(alpha = 0.25f + 0.6f * on), Offset(200f + 58f * sin((i - 1) * 0.9f), 176f - (i - 1) * 27f), q, strokeWidth = 1.6f)
                glow(q, 30f, cols[i], 0.15f + 0.75f * on)
                drawCircle(cols[i].copy(alpha = 0.35f + 0.65f * on), 7f + 2f * on, q)
                m.glyph(this, s, Offset(if (q.x > 200f) q.x + 34f else q.x - 34f, q.y), 14f, White.copy(alpha = 0.35f + 0.6f * on))
            }
        }
        Scene.DUST -> { mihrab(m, 0.4f * (1f - a)); ground(Color(0xFF6B5030), 0.55f) }
        Scene.ZOHIR_BOTIN -> {
            val k = ease(a)
            val c = m.pos(Spot.CHEST)
            val d = lerpF(74f, 0f, k)
            ring(Offset(c.x - d, c.y), 104f, GoldSoft, 0.8f, 2.4f)
            ring(Offset(c.x + d, c.y), 104f, Color(0xFFA9D4FF), 0.8f, 2.4f)
            glow(c, 60f + 90f * k, White, 0.15f + 0.45f * k)
        }
        Scene.CONSTELLATION -> stars(70, -40f, 420f, t, Color(0xFFCFE0FF), 0.7f)
        Scene.MAJESTY -> for (i in 0 until 7) { val x = 8f + i * 64f; val hh = 420f; drawRect(Brush.horizontalGradient(listOf(h.copy(alpha = 0f), h.copy(alpha = 0.20f + 0.12f * sin(t * 0.8f + i * 1.3f)), h.copy(alpha = 0f)), startX = x - 24f, endX = x + 24f), Offset(x - 24f, -40f), Size(48f, hh + 60f)) }
        Scene.EARTH -> {
            val k = 0.2f + 0.8f * a
            drawRect(Brush.verticalGradient(listOf(Color(0xFF6B4A2B).copy(alpha = 0.55f * k), Color(0xFF3A2413).copy(alpha = 0.95f * k)), startY = -60f, endY = 480f), Offset(-200f, -60f), Size(800f, 600f))
            hills(300f, 120f, Color(0xFFA87B4A), 0.8f * k, 5); hills(350f, 90f, Color(0xFF7C5631), 0.9f * k, 13); hills(400f, 60f, Color(0xFF5B3A1E), k, 17)
            motes(40, 60f, 460f, t, -1f, Color(0xFFE3B98A), 0.6f * k, 0.04f, -20f, 420f)
        }
        Scene.WATER -> {
            val k = 0.2f + 0.8f * a
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1E6FA8).copy(alpha = 0.55f * k), Color(0xFF06263F).copy(alpha = 0.95f * k)), startY = -60f, endY = 480f), Offset(-200f, -60f), Size(800f, 600f))
            for (i in 0 until 9) waves(20f + i * 46f, 7f, Color(0xFFBFE8FF), 0.30f * k, t * (0.7f + i * 0.06f) + i, 0.03f + 0.003f * i, false)
            motes(26, 20f, 470f, t, -1f, Color(0xFFD9F3FF), 0.7f * k, 0.10f, 0f, 400f)
            for (i in 0..2) { val x = 440f - 480f * frac(i * 0.37f + t * 0.03f); fish(Offset(x, 90f + i * 60f), 1f, t + i, Color(0xFFFFD9A0).copy(alpha = 0.55f * k)) }
        }
        Scene.AIR -> {
            val k = 0.2f + 0.8f * a
            drawRect(Brush.verticalGradient(listOf(Color(0xFF7FB7C9).copy(alpha = 0.55f * k), Color(0xFF2A5B6E).copy(alpha = 0.75f * k)), startY = -60f, endY = 480f), Offset(-200f, -60f), Size(800f, 600f))
            for (i in 0 until 5) cloud(Offset(-80f + 560f * frac(rnd(i, 111) + t * 0.022f), 30f + i * 70f), 0.8f + 0.5f * rnd(i, 112), White.copy(alpha = 0.30f * k))
            for (i in 0 until 7) waves(40f + i * 58f, 12f, White, 0.35f * k, t * 1.6f + i * 1.7f, 0.022f, false)
        }
        Scene.FIRE -> {
            val k = 0.2f + 0.8f * a
            drawRect(Brush.verticalGradient(listOf(Color(0xFF5A1408).copy(alpha = 0.65f * k), Color(0xFFB03A12).copy(alpha = 0.75f * k)), startY = -60f, endY = 480f), Offset(-200f, -60f), Size(800f, 600f))
            for (i in 0 until 22) flame(Offset(-140f + i * 32f, 476f), 170f + 150f * rnd(i, 121), t, 0.62f * k, i)
            motes(40, -20f, 460f, t, -1f, Color(0xFFFFC36B), 0.95f * k, 0.18f, 0f, 400f)
        }
        Scene.NUR -> {
            val k = 0.2f + 0.8f * a
            glow(Offset(200f, 200f), 340f, h, 0.75f * k)
            for (i in 0 until 24) { val an = i * TAU / 24f + t * 0.04f; beam(Offset(200f, 200f), polar(Offset(200f, 200f), 330f, an), 1f, 16f, White, 0.12f * k) }
            motes(50, -20f, 460f, t, -1f, White, 0.9f * k, 0.05f, 0f, 400f)
        }
        Scene.FOUR_NAMES -> {
            val names = listOf("Аввал", "Охир", "Зоҳир", "Ботин")
            val at = listOf(Offset(66f, 60f), Offset(334f, 60f), Offset(48f, 214f), Offset(352f, 214f))
            val on = if (m.bead != null) 5f else if (m.act == Act.SCENE) m.f * 4.6f else if (m.p.steps[0].act == Act.CLOSE) (if (m.step > 1) 5f else 0f) else m.step + 1f
            val c = m.pos(Spot.CHEST)
            names.forEachIndexed { i, s ->
                val k = (on - i).coerceIn(0f, 1f)
                beam(at[i], c, 2f, 12f, h, 0.34f * k)
                glow(at[i], 44f, h, 0.2f + 0.6f * k)
                drawPath(starPath(at[i], 23f, 8, 0.78f, t * 0.1f * (if (i % 2 == 0) 1f else -1f)), Color(0xFF0A2A22).copy(alpha = 0.7f))
                drawPath(starPath(at[i], 23f, 8, 0.78f, t * 0.1f * (if (i % 2 == 0) 1f else -1f)), GoldSoft.copy(alpha = 0.4f + 0.6f * k), style = Stroke(1.4f))
                m.glyph(this, s, at[i], 13f, White.copy(alpha = 0.4f + 0.6f * k))
            }
        }
        Scene.WARM -> { mihrab(m, 0.7f); val c = m.pos(Spot.QALB); for (i in 0..4) { val ph = frac(t * 0.22f + i / 5f); ring(c, 10f + 150f * ph, Color(0xFFFFA24D), 0.40f * (1f - ph), 3f * (1f - ph) + 0.5f) }; glow(c, 150f, Color(0xFFFF8A3C), 0.28f + 0.10f * sin(t * 2f)) }
        Scene.TANUR -> { mihrab(m, 0.5f); glow(m.pos(Spot.AKHFO), 170f, Color(0xFFFF8A3C), 0.45f * a) }
        Scene.RABITA -> {
            mihrab(m, 0.35f)
            val c = Offset(70f, 96f)
            for (i in 0 until 10) beam(c, polar(c, 78f, i * TAU / 10f + t * 0.08f), 1f, 6f, h, 0.22f)
            lamp(c, 2.7f, 1f, 60f)
        }
        Scene.DARK_TO_LIGHT -> {
            val k = if (m.bead == null && m.step >= 2) 1f else a
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF000000).copy(alpha = 0.70f * (1f - k * 0.4f)), h.copy(alpha = 0.05f + 0.28f * k)), startX = 0f, endX = 400f), Offset(-200f, -60f), Size(800f, 600f))
            motes(26, 20f, 440f, t, -1f, h, 0.8f * k, 0.08f, 180f, 400f)
        }
        Scene.GARDEN -> {
            val k = 0.12f + 0.88f * a
            val open = ease(a)
            glow(Offset(200f, 120f), 220f, Color(0xFFBFF7D8), 0.55f * k)
            for (i in 0..2) station(Station.JANNAT, Offset(200f, 96f), 1f + i * 0.75f, Color(0xFFBFF7D8), k * (0.9f - i * 0.25f), t)
            for (sd in 0..1) { val dir = if (sd == 0) -1f else 1f; val x = 200f + dir * (10f + 74f * open); val g = Path().apply { moveTo(x, 18f); lineTo(x + dir * (66f - 46f * open), 34f); lineTo(x + dir * (66f - 46f * open), 180f); lineTo(x, 172f); close() }; drawPath(g, Color(0xFF7A5B1E).copy(alpha = 0.75f)); drawPath(g, GoldSoft, style = Stroke(1.6f)) }
            for (i in 0 until 12) flower(Offset(18f + i * 33f, 432f + 9f * sin(i * 1.7f)), 9f * k, if (i % 2 == 0) Color(0xFFFF9DB0) else White, k, t * 0.1f)
        }
        Scene.RING -> { mihrab(m, 0.5f); val c = Offset(200f, 172f); ring(c, 132f, h, 0.30f, 1.4f); for (i in 0 until 14) { val an = i * TAU / 14f + t * 0.5f; drawCircle(h.copy(alpha = 0.25f + 0.65f * i / 14f), 2f + 1.6f * i / 14f, polar(c, 132f, an)) } }
        Scene.LINKS -> { mihrab(m, 0.6f); for (i in 0 until 16) { val an = i * TAU / 16f + t * 0.10f; val q = polar(Offset(200f, 214f), 158f, an); drawArc(GoldSoft.copy(alpha = 0.65f), 0f, 360f, false, Offset(q.x - 13f, q.y - 8f), Size(26f, 16f), style = Stroke(2.6f)) } }
        Scene.MOON -> { stars(70, -40f, 300f, t); moon(Offset(200f, 40f), 34f, 1f); beam(Offset(200f, 70f), Offset(200f, 420f), 20f, 150f, Color(0xFFDDE8FF), 0.22f) }
        Scene.SUN -> { sun(Offset(200f, 36f), 34f, 1f, t); beam(Offset(200f, 70f), Offset(200f, 420f), 20f, 160f, Color(0xFFFFC36B), 0.26f); hills(392f, 60f, Color(0xFF7A5A2A), 0.5f, 77) }
    }
}

/** What is in front of the salik. */
internal fun DrawScope.sceneFront(m: Moment) {
    val a = m.amt
    val h = m.hue
    val t = m.clock
    when (m.p.scene) {
        Scene.CLEANSING -> if (m.act != Act.DUA) {
            // rust leaves the heart with every istighfar
            val c = m.pos(Spot.QALB)
            val done = m.bead ?: (((m.step - 1) + (if (m.act == Act.PULSE) m.f else 0f)).coerceIn(0f, 4f) / 4f)
            for (i in 0 until 26) {
                val gone = (done * 1.3f - rnd(i, 131) * 0.9f).coerceIn(0f, 1f)
                val q = polar(c, 5f + 15f * rnd(i, 132) + 60f * gone, rnd(i, 133) * TAU)
                drawCircle(Color(0xFF14100C).copy(alpha = 0.85f * (1f - gone)), 3.4f + 2.4f * rnd(i, 134), q)
            }
            glow(c, 60f * done, h, 0.75f * done)
        }
        Scene.BODY_ZIKR -> {
            val k = 0.15f + 0.85f * a
            for (i in 0 until 70) {
                val u = rnd(i, 141)
                val y = 60f + 370f * u
                val half = if (y < 170f) 30f else if (y < 320f) 74f else 74f + (y - 320f) * 0.5f
                val q0 = Offset(200f + (rnd(i, 142) * 2f - 1f) * half, y)
                val s = figureScale(m.p.scene)
                val q = Offset(200f + (q0.x - 200f) * s, 462f + (q0.y - 462f) * s)
                val b = (0.5f + 0.5f * sin(t * 3.2f - u * 9f + rnd(i, 143) * 2f))
                glow(q, 9f, h, 0.75f * k * b)
                drawCircle(White.copy(alpha = 0.9f * k * b), 1.4f, q)
            }
        }
        Scene.MUSHAF -> mushaf(m)
        Scene.THREAD -> {
            val e = m.pos(Spot.NAFS)
            val c = Offset(200f, 6f)
            for (i in 0 until 22) {
                val u = i / 21f
                val q = Offset(200f + 9f * sin(u * 7f + t * 1.5f) * sin(u * PI.toFloat()), lerpF(c.y, e.y, u))
                drawCircle(h.copy(alpha = 0.75f), 1.6f, q)
            }
            for (i in 0..2) { val u = frac(t * 0.28f + i / 3f); val q = mix(c, e, if (i % 2 == 0) u else 1f - u); glow(q, 12f, h, 0.9f); drawCircle(White, 2.2f, q) }
        }
        Scene.SADR -> {
            val c = m.pos(Spot.CHEST)
            val k = ease(a)
            glow(c, 40f + 90f * k, h, 0.35f + 0.6f * k)
            for (sd in 0..1) { val dir = if (sd == 0) -1f else 1f; val x = c.x + dir * (3f + 34f * k); drawArc(GoldSoft.copy(alpha = 0.9f), if (sd == 0) 110f else -70f, 140f, false, Offset(x - 26f, c.y - 40f), Size(52f, 80f), style = Stroke(2.2f, cap = StrokeCap.Round)) }
            for (i in 0 until 12) { val an = i * TAU / 12f + t * 0.2f; beam(polar(c, 8f, an), polar(c, 30f + 70f * k, an), 0.8f, 4.5f, White, 0.35f * k) }
        }
        Scene.ELEMENTS -> {
            val c = Offset(200f, 250f)
            for (i in 0..2) {
                val an = t * 0.35f + i * TAU / 3f
                val q = Offset(c.x + 150f * cos(an), c.y - 30f + 62f * sin(an))
                when (i) {
                    0 -> { glow(q, 34f, Color(0xFFD5EEF5), 0.6f); for (k in 0..2) drawArc(White.copy(alpha = 0.85f), t * 90f + k * 120f, 90f, false, Offset(q.x - 7f - k * 4f, q.y - 7f - k * 4f), Size(14f + k * 8f, 14f + k * 8f), style = Stroke(2f, cap = StrokeCap.Round)) }
                    1 -> { glow(q, 34f, Color(0xFF7CC7FF), 0.7f); drop(q, 13f, Color(0xFF7CC7FF)) }
                    else -> { glow(q, 34f, Color(0xFFFF8A3C), 0.7f); flame(Offset(q.x, q.y + 13f), 30f, t, 1f, 3) }
                }
            }
        }
        Scene.FLOWERS -> {
            val cols = listOf(Color(0xFFFF9DB0), Color(0xFFFFD54F), White, Color(0xFFC7B6FF), Color(0xFFFF7A6B), Color(0xFF9FE8FF))
            for (i in 0 until 16) {
                val x = 6f + i * 26f
                val y = 456f + 8f * sin(i * 2.3f)
                val k = ease(a * 1.7f - rnd(i, 151) * 0.7f)
                val hh = (24f + 34f * rnd(i, 152)) * k * (if (x in 110f..290f) 0.45f else 1f)
                val sway = 3f * sin(t + i)
                if (k > 0.03f) { drawLine(Color(0xFF5BAF72), Offset(x, y + 10f), Offset(x + sway, y - hh), strokeWidth = 2f, cap = StrokeCap.Round); flower(Offset(x + sway, y - hh), 9f * k, cols[i % 6], k, t * 0.1f + i) }
            }
        }
        Scene.ONE_BODY -> {
            // ten latoif come together
            val c = Offset(200f, m.pos(Spot.CHEST).y)
            val cols = listOf(0xFFFFD54F, 0xFFFF5252, 0xFFFFFFFF, 0xFFB9A8FF, 0xFF2EE58A, 0xFF9FB4C7, 0xFFB98256, 0xFF7CC7FF, 0xFFD5EEF5, 0xFFFF8A3C)
            cols.forEachIndexed { i, v ->
                val an = i * TAU / 10f + t * 0.25f
                val q = polar(c, lerpF(150f, 8f, ease(a)), an)
                glow(q, 22f, Color(v), 0.85f)
                drawCircle(White.copy(alpha = 0.9f), 3f, q)
            }
            glow(c, 40f + 100f * a, White, 0.55f * a)
        }
        Scene.HEART_LAMP -> {
            val c = m.pos(Spot.QALB)
            lamp(Offset(c.x, c.y), 1.7f, 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 1.3f)), 0f)
        }
        Scene.DUROOD -> if (m.act == Act.FAYZ) for (i in 0 until 10) {
            val ph = (m.f * 1.5f - i * 0.05f).coerceIn(0f, 1f)
            if (ph > 0f && ph < 1f) { val x = 200f + (i - 4.5f) * 30f; val q = Offset(lerpF(200f, x, ph), lerpF(-10f, 330f + 60f * rnd(i, 161), ph)); glow(q, 16f, h, 0.9f); sparkle(q, 7f, White, 0.95f) }
        }
        Scene.DUST -> {
            val k = a
            for (i in 0 until 90) {
                val y0 = 70f + 370f * rnd(i, 171)
                val half = if (y0 < 170f) 30f else if (y0 < 320f) 72f else 100f
                val x0 = 200f + (rnd(i, 172) * 2f - 1f) * half
                val g = ease(k * 1.5f - rnd(i, 173) * 0.6f)
                val q = Offset(x0 + g * (140f + 160f * rnd(i, 174)), y0 - g * 70f * rnd(i, 175) + 9f * sin(t * 2f + i) * g)
                drawCircle(Color(0xFFD9B27A).copy(alpha = (0.85f * (1f - g * 0.85f) * (if (k < 0.05f) 0f else 1f)).coerceIn(0f, 1f)), 1.5f + 1.8f * rnd(i, 176), q)
            }
        }
        Scene.CONSTELLATION -> {
            val order = listOf(Spot.QALB, Spot.RUH, Spot.SIRR, Spot.KHAFI, Spot.AKHFO, Spot.NAFS, Spot.QOLAB)
            val cols = listOf(0xFFFFD54F, 0xFFFF5252, 0xFFFFFFFF, 0xFFB9A8FF, 0xFF2EE58A, 0xFF9FB4C7, 0xFFE1BEE7)
            val on = a * 7.6f
            var prev: Offset? = null
            order.forEachIndexed { i, s ->
                val k = (on - i).coerceIn(0f, 1f)
                val q = m.pos(s)
                prev?.let { if (k > 0f) drawLine(White.copy(alpha = 0.55f * k), it, mix(it, q, k), strokeWidth = 1.2f) }
                glow(q, 26f, Color(cols[i]), 0.95f * k)
                sparkle(q, 8f, White, k)
                prev = q
            }
        }
        Scene.TANUR -> { val c = m.pos(Spot.AKHFO); val k = if (m.bead != null) 0.45f else if (m.act == Act.SCENE) m.f else if (m.step == 2) 1f - m.f * 0.4f else 0f; for (i in -3..3) flame(Offset(c.x + i * 9f, c.y + 8f), (74f - abs(i) * 12f) * (0.3f + 0.7f * k), t, 0.85f * k, i + 5) }
        Scene.DARK_TO_LIGHT, Scene.LETTER -> {
            val at = if (m.p.scene == Scene.LETTER) m.p.letterAt else Spot.QALB
            val k = 0.25f + 0.75f * a
            val pulse = if (m.act == Act.PULSE) sin(m.f * PI.toFloat()) else 0f
            at.members.forEach { s ->
                val q = m.pos(s)
                glow(q, 44f + 16f * pulse, h, 0.75f * k)
                val g = if (m.p.scene == Scene.LETTER) 40f + 8f * pulse else 25f + 5f * pulse
                m.glyph(this, m.p.glyph, Offset(q.x + 1.3f, q.y + 1.6f), g, Color(0xFF1A1206).copy(alpha = 0.65f * k))
                m.glyph(this, m.p.glyph, q, g, lerpC(h, White, 0.55f).copy(alpha = k))
            }
        }
        Scene.WATER -> { val k = 0.2f + 0.8f * a; waves(424f, 6f, Color(0xFF2C86C2), 0.55f * k, t * 1.2f, 0.035f, true); waves(442f, 5f, Color(0xFFBFE8FF), 0.5f * k, t * 1.5f + 2f, 0.04f, false) }
        Scene.FIRE -> for (i in 0 until 12) flame(Offset(-90f + i * 53f, 490f), 74f + 30f * rnd(i, 181), t, 0.8f * a, i + 20)
        Scene.AIR -> for (i in 0 until 8) { val x = 460f * frac(rnd(i, 191) + t * 0.06f) - 30f; val y = 120f + 40f * i + 10f * sin(t * 2f + i); drawLine(Color(0xFF6FD08C).copy(alpha = 0.7f * a), Offset(x, y), Offset(x + 7f, y - 3f + 3f * sin(t * 5f + i)), strokeWidth = 3f, cap = StrokeCap.Round) }
        Scene.NUR -> glow(m.pos(Spot.CHEST), 230f, White, 0.30f * a)
        Scene.RABITA -> {
            val c = Offset(70f, 98f)
            val e = m.pos(Spot.QALB)
            val k = if (m.bead != null || m.step >= 2) 1f else a * 0.4f
            beam(c, e, 2f, 7f, h, 0.55f * k)
            for (i in 0..3) { val u = frac(t * 0.24f + i / 4f); val q = mix(c, e, u); glow(q, 11f, h, 0.8f * k) }
            lamp(e, 1.5f, m.bead?.let { 0.15f + 0.85f * it } ?: if (m.act == Act.FAYZ) m.f else if (m.step > 2) 1f else 0.1f, 0f)
        }
        Scene.MANY_ONE, Scene.NEAR, Scene.MAIYAT -> {}
        else -> {}
    }
}

internal fun DrawScope.moon(c: Offset, r: Float, a: Float) {
    glow(c, r * 3f, Color(0xFFDDE8FF), 0.5f * a)
    val p = Path().apply {
        moveTo(c.x + r * 0.35f, c.y - r * 0.94f)
        cubicTo(c.x - r * 1.35f, c.y - r * 1.05f, c.x - r * 1.35f, c.y + r * 1.05f, c.x + r * 0.35f, c.y + r * 0.94f)
        cubicTo(c.x - r * 0.55f, c.y + r * 0.6f, c.x - r * 0.55f, c.y - r * 0.6f, c.x + r * 0.35f, c.y - r * 0.94f)
        close()
    }
    drawPath(p, Brush.linearGradient(listOf(Color(0xFFFFFFFF).copy(alpha = a), Color(0xFFC9D6EE).copy(alpha = a)), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)))
}

internal fun DrawScope.sun(c: Offset, r: Float, a: Float, clock: Float) {
    glow(c, r * 3.4f, Color(0xFFFFC36B), 0.7f * a)
    for (i in 0 until 16) { val an = i * TAU / 16f + clock * 0.1f; drawLine(Color(0xFFFFD98A).copy(alpha = 0.8f * a), polar(c, r * 1.25f, an), polar(c, r * (1.55f + 0.12f * sin(clock * 2f + i)), an), strokeWidth = r * 0.09f, cap = StrokeCap.Round) }
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFBE6).copy(alpha = a), Color(0xFFFFC94F).copy(alpha = a)), center = c, radius = r), r, c)
}

private fun DrawScope.bird(c: Offset, s: Float, clock: Float, color: Color) {
    val w = s * (0.5f + 0.5f * sin(clock * 6f))
    drawLine(color, c, Offset(c.x - s, c.y - w), strokeWidth = 1.5f, cap = StrokeCap.Round)
    drawLine(color, c, Offset(c.x + s, c.y - w), strokeWidth = 1.5f, cap = StrokeCap.Round)
}

private fun DrawScope.fish(c: Offset, s: Float, clock: Float, color: Color) {
    drawOval(color, Offset(c.x - 13f * s, c.y - 5f * s), Size(26f * s, 10f * s))
    val w = 4f * sin(clock * 6f)
    val tail = Path().apply { moveTo(c.x + 11f * s, c.y); lineTo(c.x + 22f * s, c.y - 7f * s + w); lineTo(c.x + 22f * s, c.y + 7f * s + w); close() }
    drawPath(tail, color)
}

private fun DrawScope.cloud(c: Offset, s: Float, color: Color) {
    drawOval(color, Offset(c.x - 46f * s, c.y - 10f * s), Size(92f * s, 26f * s))
    drawCircle(color, 20f * s, Offset(c.x - 14f * s, c.y - 10f * s))
    drawCircle(color, 15f * s, Offset(c.x + 15f * s, c.y - 7f * s))
}

internal fun DrawScope.drop(c: Offset, r: Float, color: Color) {
    val p = Path().apply { moveTo(c.x, c.y - r * 1.5f); cubicTo(c.x + r * 0.4f, c.y - r * 0.6f, c.x + r, c.y - r * 0.1f, c.x + r, c.y + r * 0.35f); cubicTo(c.x + r, c.y + r * 1.2f, c.x - r, c.y + r * 1.2f, c.x - r, c.y + r * 0.35f); cubicTo(c.x - r, c.y - r * 0.1f, c.x - r * 0.4f, c.y - r * 0.6f, c.x, c.y - r * 1.5f); close() }
    drawPath(p, color.copy(alpha = 0.9f))
    drawCircle(White.copy(alpha = 0.7f), r * 0.2f, Offset(c.x - r * 0.35f, c.y + r * 0.1f))
}

private fun DrawScope.wings(c: Offset, k: Float, clock: Float, h: Color, s: Float) {
    val beat = 1f + 0.05f * sin(clock * 1.4f)
    for (sd in 0..1) {
        val dir = if (sd == 0) -1f else 1f
        val col = if (sd == 0) Color(0xFFFFE9A8) else Color(0xFFBFD6FF)
        for (i in 0 until 9) {
            val an = lerpF(-1.15f, 0.55f, i / 8f)
            val len = (178f - 9f * i) * k * beat * s
            val b = Offset(c.x + dir * 46f * s, c.y - 20f * s + i * 5f * s)
            val e = Offset(b.x + dir * len * cos(an), b.y + len * sin(an))
            val mid = Offset((b.x + e.x) / 2f, (b.y + e.y) / 2f - 20f * s)
            val p = Path().apply { moveTo(b.x, b.y); quadraticBezierTo(mid.x, mid.y, e.x, e.y); quadraticBezierTo(mid.x + dir * 4f, mid.y + 24f * s, b.x, b.y + 10f * s); close() }
            drawPath(p, Brush.linearGradient(listOf(col.copy(alpha = 0.55f * k), col.copy(alpha = 0.08f)), b, e))
            drawPath(p, White.copy(alpha = 0.40f * k), style = Stroke(1f))
        }
    }
    glow(c, 130f * s, h, 0.45f * k)
}

private fun DrawScope.mushaf(m: Moment) {
    val c = Offset(200f, 424f)
    val k = 0.35f + 0.65f * m.amt
    // wooden stand
    drawLine(Color(0xFF6B4524), Offset(c.x - 46f, c.y + 34f), Offset(c.x + 34f, c.y - 2f), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(Color(0xFF8A5C32), Offset(c.x + 46f, c.y + 34f), Offset(c.x - 34f, c.y - 2f), strokeWidth = 7f, cap = StrokeCap.Round)
    for (sd in 0..1) {
        val dir = if (sd == 0) -1f else 1f
        val page = Path().apply { moveTo(c.x, c.y - 2f); quadraticBezierTo(c.x + dir * 30f, c.y - 22f, c.x + dir * 70f, c.y - 13f); lineTo(c.x + dir * 64f, c.y + 14f); quadraticBezierTo(c.x + dir * 28f, c.y + 6f, c.x, c.y + 20f); close() }
        drawPath(page, Brush.linearGradient(listOf(Color(0xFFFFFDF3), Color(0xFFE9DDBB)), Offset(c.x, c.y), Offset(c.x + dir * 70f, c.y)))
        drawPath(page, Gold, style = Stroke(1.4f))
        for (i in 0..3) drawLine(Color(0xFF3A2C10).copy(alpha = 0.6f), Offset(c.x + dir * 12f, c.y - 1f + i * 4.6f - 3f), Offset(c.x + dir * 58f, c.y - 9f + i * 5f), strokeWidth = 1.2f, cap = StrokeCap.Round)
    }
    glow(Offset(c.x, c.y - 10f), 130f, m.hue, 0.45f * k)
    val letters = listOf("ا", "ل", "م", "ن", "و", "ر", "ق", "ه")
    letters.forEachIndexed { i, s ->
        val ph = frac(m.clock * 0.11f + i / 8f)
        val q = Offset(c.x + (rnd(i, 201) - 0.5f) * 190f * (0.4f + ph) + 6f * sin(m.clock + i), c.y - 20f - 300f * ph)
        m.glyph(this, s, q, 20f + 8f * ph, m.hue.copy(alpha = (0.95f * k * sin(ph * PI.toFloat())).coerceIn(0f, 1f)))
    }
}
