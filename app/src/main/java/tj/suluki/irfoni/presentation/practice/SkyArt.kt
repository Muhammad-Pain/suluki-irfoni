package tj.suluki.irfoni.presentation.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Moments of the day in minutes from midnight, taken from the prayer times of the chosen city. */
class DayLight(val now: Float, val fajr: Float, val sunrise: Float, val asr: Float, val maghrib: Float, val isha: Float)

private class SkyTone(val top: Long, val mid: Long, val low: Long)

private val NightTone = SkyTone(0xFF050B22, 0xFF0B1B3A, 0xFF16324F)
private val DawnTone = SkyTone(0xFF13214D, 0xFF5B4A78, 0xFFE59A7A)
private val DayTone = SkyTone(0xFF0B4A6E, 0xFF1F7C95, 0xFF8CC7B8)
private val GoldTone = SkyTone(0xFF1B3F63, 0xFF8A6B62, 0xFFF0B35E)
private val DuskTone = SkyTone(0xFF161B45, 0xFF6A3560, 0xFFE2734F)

private fun mixTone(a: SkyTone, b: SkyTone, t: Float) = listOf(lerpC(Color(a.top), Color(b.top), t), lerpC(Color(a.mid), Color(b.mid), t), lerpC(Color(a.low), Color(b.low), t))

/** Colours of the sky (top, middle, horizon) and how dark it is (1 = night). */
internal fun skyOf(d: DayLight): Pair<List<Color>, Float> {
    val n = d.now
    fun span(a: Float, b: Float) = ((n - a) / (b - a).coerceAtLeast(1f)).coerceIn(0f, 1f)
    val dawnMid = (d.fajr + d.sunrise) / 2f
    val duskEnd = d.isha
    return when {
        n < d.fajr -> mixTone(NightTone, NightTone, 0f) to 1f
        n < dawnMid + 12f -> span(d.fajr, dawnMid + 12f).let { mixTone(NightTone, DawnTone, it) to 1f - 0.45f * it }
        n < d.sunrise + 45f -> span(dawnMid + 12f, d.sunrise + 45f).let { mixTone(DawnTone, DayTone, it) to 0.55f * (1f - it) }
        n < d.asr -> mixTone(DayTone, DayTone, 0f) to 0f
        n < d.maghrib - 25f -> span(d.asr, d.maghrib - 25f).let { mixTone(DayTone, GoldTone, it) to 0f }
        n < d.maghrib + 10f -> span(d.maghrib - 25f, d.maghrib + 10f).let { mixTone(GoldTone, DuskTone, it) to 0.35f * it }
        n < duskEnd -> span(d.maghrib + 10f, duskEnd).let { mixTone(DuskTone, NightTone, it) to 0.35f + 0.65f * it }
        else -> mixTone(NightTone, NightTone, 0f) to 1f
    }
}

/** The moon as it looks on this day of the lunar month (1..30). */
internal fun DrawScope.moonOfDay(c: Offset, r: Float, day: Int, a: Float) {
    if (a <= 0.02f) return
    glow(c, r * 3.4f, Color(0xFFDDE8FF), 0.42f * a)
    drawCircle(Color(0xFF33405E).copy(alpha = 0.55f * a), r, c)
    val age = (day - 1).coerceIn(0, 29) / 29.5f
    val k = cos(age * 2f * PI.toFloat()) // 1 = new, -1 = full
    val waxing = age < 0.5f
    val lit = Path().apply {
        // the lit half is a half circle; the other edge is an ellipse whose width follows the phase
        val dir = if (waxing) 1f else -1f
        arcTo(Rect(c.x - r, c.y - r, c.x + r, c.y + r), -90f, 180f * dir, true)
        val w = abs(k) * r
        val sweep = if (k > 0f) -180f * dir else 180f * dir
        arcTo(Rect(c.x - w, c.y - r, c.x + w, c.y + r), 90f, sweep, false)
        close()
    }
    drawPath(lit, Brush.radialGradient(listOf(Color(0xFFFFFFFF).copy(alpha = a), Color(0xFFD8E2F4).copy(alpha = a)), center = c, radius = r * 1.2f))
}

private fun domePath(cx: Float, base: Float, w: Float, h: Float) = Path().apply {
    moveTo(cx - w, base)
    cubicTo(cx - w * 1.16f, base - h * 0.42f, cx - w * 0.62f, base - h * 0.80f, cx, base - h)
    cubicTo(cx + w * 0.62f, base - h * 0.80f, cx + w * 1.16f, base - h * 0.42f, cx + w, base)
    close()
}

private fun archPath(cx: Float, base: Float, w: Float, h: Float) = Path().apply {
    moveTo(cx - w, base)
    lineTo(cx - w, base - h * 0.58f)
    quadraticBezierTo(cx - w * 0.95f, base - h * 0.86f, cx, base - h)
    quadraticBezierTo(cx + w * 0.95f, base - h * 0.86f, cx + w, base - h * 0.58f)
    lineTo(cx + w, base)
    close()
}

/** An imagined old town of Movarounnahr: domes, a portal and a brick minaret. [w] is the width of the header. */
private fun DrawScope.oldTown(w: Float, base: Float, s: Float, wall: Color, dome: Color, window: Color, light: Float, clock: Float) {
    fun block(x: Float, ww: Float, h: Float, c: Color = wall) = drawRect(c, Offset(x, base - h), Size(ww, h + 4f))
    val shade = lerpC(wall, Color(0xFF000000), 0.22f)
    // far row
    val far = wall.copy(alpha = 0.55f)
    for (i in 0..7) {
        val x = w * (0.02f + i * 0.135f)
        val h = (26f + 18f * rnd(i, 301)) * s
        block(x, w * 0.10f, h, far)
        if (i % 2 == 0) drawPath(domePath(x + w * 0.05f, base - h, w * 0.034f, 24f * s), far)
    }
    // left madrasa with two ribbed domes
    val lx = w * 0.20f
    block(lx - 62f * s, 124f * s, 40f * s)
    for (sd in 0..1) {
        val cx = lx + (if (sd == 0) -34f else 34f) * s
        drawRect(shade, Offset(cx - 15f * s, base - 54f * s), Size(30f * s, 16f * s))
        drawPath(domePath(cx, base - 53f * s, 17f * s, 34f * s), Brush.linearGradient(listOf(lerpC(dome, White, 0.25f), dome, lerpC(dome, Color(0xFF000000), 0.35f)), Offset(cx - 17f * s, base), Offset(cx + 17f * s, base)))
        for (k in -2..2) drawLine(Color(0xFF000000).copy(alpha = 0.13f), Offset(cx + k * 6.4f * s, base - 53f * s), Offset(cx + k * 1.4f * s, base - 85f * s), strokeWidth = 1f)
        drawLine(Gold.copy(alpha = 0.9f), Offset(cx, base - 87f * s), Offset(cx, base - 96f * s), strokeWidth = 1.6f, cap = StrokeCap.Round)
    }
    // portal (peshtoq)
    block(lx - 17f * s, 34f * s, 60f * s, shade)
    drawRect(dome.copy(alpha = 0.55f), Offset(lx - 17f * s, base - 60f * s), Size(34f * s, 60f * s), style = Stroke(1.6f * s))
    drawPath(archPath(lx, base, 11f * s, 46f * s), lerpC(Color(0xFF05070C), window, 0.35f * light))
    // right: a mosque with one large turquoise dome
    val rx = w * 0.80f
    block(rx - 58f * s, 116f * s, 34f * s)
    drawRect(shade, Offset(rx - 25f * s, base - 54f * s), Size(50f * s, 24f * s))
    drawPath(domePath(rx, base - 52f * s, 28f * s, 50f * s), Brush.linearGradient(listOf(lerpC(dome, White, 0.32f), dome, lerpC(dome, Color(0xFF000000), 0.38f)), Offset(rx - 28f * s, base), Offset(rx + 28f * s, base)))
    for (k in -3..3) drawLine(Color(0xFF000000).copy(alpha = 0.12f), Offset(rx + k * 7.6f * s, base - 52f * s), Offset(rx + k * 1.6f * s, base - 99f * s), strokeWidth = 1.1f)
    drawLine(Gold, Offset(rx, base - 101f * s), Offset(rx, base - 113f * s), strokeWidth = 1.8f, cap = StrokeCap.Round)
    drawArc(Gold, 30f, 300f, false, Offset(rx - 3.4f * s, base - 119f * s), Size(6.8f * s, 6.8f * s), style = Stroke(1.5f))
    // minaret between them: a tapering tower with bands of brick and a lantern
    val mx = w * 0.635f
    val mh = 92f * s
    val tower = Path().apply { moveTo(mx - 11f * s, base + 2f); lineTo(mx - 7f * s, base - mh); lineTo(mx + 7f * s, base - mh); lineTo(mx + 11f * s, base + 2f); close() }
    drawPath(tower, Brush.linearGradient(listOf(lerpC(wall, White, 0.18f), wall, shade), Offset(mx - 11f * s, base), Offset(mx + 11f * s, base)))
    for (i in 0..8) { val y = base - mh * (0.08f + i * 0.10f); val hw = 10.6f - 3.6f * (0.08f + i * 0.10f); drawLine((if (i % 3 == 1) dome else shade).copy(alpha = 0.75f), Offset(mx - hw * s, y), Offset(mx + hw * s, y), strokeWidth = if (i % 3 == 1) 2.6f * s else 1.2f * s) }
    drawRect(shade, Offset(mx - 10f * s, base - mh - 5f * s), Size(20f * s, 6f * s))
    drawRect(wall, Offset(mx - 8f * s, base - mh - 19f * s), Size(16f * s, 14f * s))
    for (k in -1..1) drawPath(archPath(mx + k * 5f * s, base - mh - 5.5f * s, 1.9f * s, 11f * s), lerpC(Color(0xFF05070C), window, light))
    drawPath(domePath(mx, base - mh - 19f * s, 8.5f * s, 12f * s), shade)
    if (light > 0.05f) glow(Offset(mx, base - mh - 12f * s), 30f * s, window, 0.55f * light)
    // windows
    for (i in 0..9) {
        val left = i < 5
        val cx = if (left) lx - 52f * s + i * 26f * s else rx - 46f * s + (i - 5) * 23f * s
        if (left && i == 2) continue
        val flick = 0.8f + 0.2f * sin(clock * 1.7f + i * 2.1f)
        drawPath(archPath(cx, base - 6f * s, 3.4f * s, 15f * s), lerpC(Color(0xFF05070C), window, light * flick))
        if (light > 0.05f) glow(Offset(cx, base - 13f * s), 13f * s, window, 0.35f * light * flick)
    }
    // two poplars
    for (sd in 0..1) { val x = w * (if (sd == 0) 0.445f else 0.965f); val sway = 1.4f * sin(clock * 0.8f + sd); drawOval(lerpC(Color(0xFF1C4A38), wall, 0.45f), Offset(x - 6f * s + sway, base - 62f * s), Size(12f * s, 64f * s)) }
}

/**
 * The header of the home screen: the sky of this very hour, with sun or moon where they should be,
 * and an old town below. Everything fades into [ground], the background of the page.
 */
fun DrawScope.drawSkyHeader(d: DayLight, lunarDay: Int, clock: Float, ground: Color, u: Float) {
    val w = size.width
    val h = size.height
    val (tones, dark) = skyOf(d)
    val base = h * 0.86f
    drawRect(Brush.verticalGradient(listOf(tones[0], tones[1], tones[2]), startY = 0f, endY = base))
    withTransform({ scale(w / 400f, w / 400f, Offset.Zero) }) { stars(70, 0f, h * 400f / w * 0.6f, clock, White, 0.95f * dark) }
    if (dark > 0.7f) {
        // now and then a falling star
        val t = frac(clock / 11f)
        if (t < 0.10f) { val q = t / 0.10f; val a = Offset(w * (0.75f - 0.35f * q), h * (0.08f + 0.20f * q)); beam(Offset(a.x + 46f * u, a.y - 22f * u), a, 0.3f * u, 1.1f * u, White, 0.9f * sin(q * PI.toFloat())) }
    }
    val dayPart = (d.now - d.sunrise) / (d.maghrib - d.sunrise)
    if (dayPart in -0.06f..1.06f) {
        // the day's arc is high and wide: it rises and sets at the edges and passes above the words in the middle
        val x = w * (0.05f + 0.90f * dayPart)
        val up = sqrt(sin(dayPart.coerceIn(0f, 1f) * PI.toFloat()).coerceAtLeast(0f))
        val y = lerpF(base - 6f * u, h * 0.10f, up)
        val low = 1f - sin(dayPart.coerceIn(0f, 1f) * PI.toFloat())
        glow(Offset(x, y), 120f * u, lerpC(Color(0xFFFFE9B0), Color(0xFFFF9A55), low), 0.75f)
        sun(Offset(x, y), 11f * u + 7f * u * low, 0.95f, clock)
    }
    // clouds of light, slow
    for (i in 0..3) {
        val x = -0.25f + 1.5f * frac(rnd(i, 311) + clock * 0.0035f)
        val y = h * (0.12f + 0.15f * i)
        val c = lerpC(tones[2], White, 0.35f).copy(alpha = 0.16f)
        for (k in 0..3) drawOval(c, Offset(w * x + k * 26f * u, y + (k % 2) * 5f * u), Size(64f * u, 13f * u))
    }
    val nightLen = 1440f - d.isha + d.fajr
    val np = (if (d.now >= d.isha) d.now - d.isha else if (d.now <= d.fajr) d.now + 1440f - d.isha else if (d.now > d.maghrib) 0f else nightLen) / nightLen
    if (dark > 0.25f) moonOfDay(Offset(w * (0.90f - 0.80f * np), h * (0.27f - 0.14f * sin(np * PI.toFloat()))), 14f * u, lunarDay, ((dark - 0.25f) / 0.5f).coerceIn(0f, 1f))
    // storks by day
    if (dark < 0.4f) for (i in 0..2) {
        val x = w * (1.15f - 1.3f * frac(0.3f * i + clock * 0.011f))
        val y = h * (0.20f + 0.09f * i) + 4f * u * sin(clock * 0.7f + i)
        val f = 5f * u * sin(clock * 3.4f + i)
        val c = Color(0xFFF7F3E8).copy(alpha = 0.85f * (1f - dark))
        drawLine(c, Offset(x, y), Offset(x - 9f * u, y - f), strokeWidth = 1.7f * u, cap = StrokeCap.Round)
        drawLine(c, Offset(x, y), Offset(x + 9f * u, y - f), strokeWidth = 1.7f * u, cap = StrokeCap.Round)
    }
    val wall = lerpC(Color(0xFF9A7B58), Color(0xFF131B2E), 0.35f + 0.60f * dark)
    val dome = lerpC(Color(0xFF2BA3A0), Color(0xFF12324A), 0.10f + 0.66f * dark)
    drawRect(Brush.verticalGradient(listOf(Color(0x00000000), lerpC(tones[2], White, 0.1f).copy(alpha = 0.45f)), startY = base - 70f * u, endY = base), Offset(0f, base - 70f * u), Size(w, 70f * u))
    oldTown(w, base, u * (w / (400f * u)).coerceIn(0.75f, 1.35f) * 0.92f, wall, dome, Color(0xFFFFC76B), 0.15f + 0.85f * dark, clock)
    drawRect(lerpC(wall, Color(0xFF000000), 0.25f), Offset(0f, base), Size(w, h - base))
    drawRect(Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground.copy(alpha = 0.80f), ground), startY = base - 26f * u, endY = h), Offset(0f, base - 26f * u), Size(w, h - base + 26f * u))
}

/** One lamp on the map of the path. [state]: 0 locked, 1 open, 2 done; [now] = the lesson the salik stands at. */
internal fun DrawScope.pathLamp(c: Offset, u: Float, state: Int, now: Boolean, color: Color, clock: Float) {
    if (now) {
        val k = 0.5f + 0.5f * sin(clock * 2.2f)
        glow(c, (34f + 6f * k) * u, color, 0.75f)
        ring(c, (17f + 3f * k) * u, White, 0.75f, 1.6f * u)
    }
    withTransform({
        translate(c.x, c.y)
        scale(u, u, Offset.Zero)
    }) { lamp(Offset(0f, 0f), if (now) 1.75f else 1.45f, when { state == 2 -> 0.95f; now -> 0.9f; state == 1 -> 0.35f; else -> 0.02f }, 0f, color) }
}

/**
 * A row of the path. Lamps stand at [xs]; the road runs along the row and climbs to the next row at one end.
 * [enter] / [leave]: x where the road comes from below and goes up (null at the very ends).
 * [walked]: 0 = not yet, 1 = the whole row, between = up to that part of the row.
 */
internal fun DrawScope.pathRow(xs: List<Float>, y: Float, enter: Float?, leave: Float?, walked: Float, color: Color, dim: Color, u: Float) {
    val r = 26f * u
    val road = Path().apply {
        val a = xs.first()
        val b = xs.last()
        val dir = if (b >= a) 1f else -1f
        if (enter != null) { moveTo(enter, size.height); lineTo(enter, y + r); quadraticBezierTo(enter, y, enter + dir * r, y) } else moveTo(a, y)
        if (leave != null) { lineTo(leave - dir * r, y); quadraticBezierTo(leave, y, leave, y - r); lineTo(leave, 0f) } else lineTo(b, y)
    }
    drawPath(road, dim, style = Stroke(5f * u, cap = StrokeCap.Round))
    val gold = Stroke(3f * u, cap = StrokeCap.Round)
    if (walked >= 1f) {
        drawPath(road, color.copy(alpha = 0.85f), style = gold)
        return
    }
    drawPath(road, color.copy(alpha = 0.22f), style = Stroke(1.4f * u, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * u, 7f * u), 0f)))
    if (walked > 0f) {
        val a = xs.first()
        val end = a + (xs.last() - a) * walked
        val dir = if (xs.last() >= a) 1f else -1f
        val done = Path().apply {
            if (enter != null) { moveTo(enter, size.height); lineTo(enter, y + r); quadraticBezierTo(enter, y, enter + dir * r, y) } else moveTo(a, y)
            lineTo(end, y)
        }
        drawPath(done, color.copy(alpha = 0.85f), style = gold)
    }
}
