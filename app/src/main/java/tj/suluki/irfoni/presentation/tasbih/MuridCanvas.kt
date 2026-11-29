package tj.suluki.irfoni.presentation.tasbih

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import tj.suluki.irfoni.domain.model.Latifa
import tj.suluki.irfoni.presentation.theme.SulukColors
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class TasbihMode(val title: String) { STRIKE("Зарби қалб"), LATAIF("Латоиф"), MURAQABA("Муроқиба") }

/** One light particle travelling along the zikr path. */
class Strike(val id: Long, val toLatifa: Latifa?) {
    val progress = Animatable(0f)
}

/** Body landmarks of the seated murid, computed from the canvas size (front view, facing the viewer). */
class MuridGeometry(val w: Float, val h: Float) {
    val unit = min(w, h * 0.78f)
    val cx = w / 2f
    val headR = unit * 0.082f
    val headCy = h * 0.225f
    val shouldersY = headCy + headR * 1.95f
    val shoulderHalf = unit * 0.225f
    val waistY = h * 0.60f
    val baseTop = h * 0.585f
    val baseBottom = h * 0.865f
    val baseHalf = unit * 0.40f
    val chestY = shouldersY + (waistY - shouldersY) * 0.30f

    val crown = Offset(cx, headCy - headR * 1.55f)
    val belowNavel = Offset(cx, h * 0.595f)
    /** The murid's right shoulder appears on the viewer's left. */
    val rightShoulder = Offset(cx - shoulderHalf * 0.80f, shouldersY + headR * 0.30f)
    val chestCenter = Offset(cx, chestY + unit * 0.02f)

    fun latifa(l: Latifa): Offset = when (l) {
        Latifa.QALB -> Offset(cx + unit * 0.105f, chestY + unit * 0.055f)
        Latifa.RUH -> Offset(cx - unit * 0.105f, chestY + unit * 0.055f)
        Latifa.SIRR -> Offset(cx + unit * 0.062f, chestY - unit * 0.018f)
        Latifa.KHAFI -> Offset(cx - unit * 0.062f, chestY - unit * 0.018f)
        Latifa.AKHFO -> Offset(cx, chestY + unit * 0.02f)
        Latifa.NAFS -> Offset(cx, headCy - headR * 0.18f)
        Latifa.QOLAB -> Offset(cx, headCy - headR * 1.30f)
    }

    val heart: Offset get() = latifa(Latifa.QALB)
    val heartSize: Float get() = unit * 0.030f

    fun hitLatifa(p: Offset): Latifa? {
        val r = unit * 0.05f
        return Latifa.entries
            .map { it to hypot(p.x - latifa(it).x, p.y - latifa(it).y) }
            .filter { it.second < r }
            .minByOrNull { it.second }?.first
    }
}

/** Piecewise-linear path sampling with constant speed. */
private class Polyline(private val points: List<Offset>) {
    private val lengths = points.zipWithNext { a, b -> hypot(b.x - a.x, b.y - a.y) }
    private val total = lengths.sum().coerceAtLeast(1f)

    fun at(t: Float): Offset {
        var d = t.coerceIn(0f, 1f) * total
        for (i in lengths.indices) {
            val l = lengths[i]
            if (d <= l || i == lengths.lastIndex) {
                val f = if (l == 0f) 0f else (d / l).coerceIn(0f, 1f)
                val a = points[i]
                val b = points[i + 1]
                return Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
            }
            d -= l
        }
        return points.last()
    }

    fun asPath(): Path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
}

private const val TRAVEL_END = 0.80f

@Composable
fun MuridCanvas(
    mode: TasbihMode,
    strikes: List<Strike>,
    litLataif: Set<Latifa>,
    activeLatifa: Latifa?,
    selectedLatifa: Latifa?,
    breathing: Boolean,
    breathMs: () -> Float,
    onTap: () -> Unit,
    onLatifaTap: (Latifa) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLatifaTap by rememberUpdatedState(onLatifaTap)
    val transition = rememberInfiniteTransition(label = "murid")
    val pulse by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    val rays by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "rays",
    )

    Canvas(
        modifier.pointerInput(mode) {
            detectTapGestures(onTap = { pos ->
                if (mode == TasbihMode.LATAIF) {
                    val g = MuridGeometry(size.width.toFloat(), size.height.toFloat())
                    val hit = g.hitLatifa(pos)
                    if (hit != null) currentOnLatifaTap(hit) else currentOnTap()
                } else {
                    currentOnTap()
                }
            })
        }
    ) {
        val g = MuridGeometry(size.width, size.height)
        val nafiPath = Polyline(listOf(g.belowNavel, g.crown, g.rightShoulder, g.heart))

        if (mode == TasbihMode.MURAQABA) drawFayzRays(g, rays)
        drawMihrab(g)
        drawHalo(g, pulse, mode == TasbihMode.MURAQABA)
        drawMurid(g)

        when (mode) {
            TasbihMode.STRIKE -> {
                drawPath(
                    nafiPath.asPath(),
                    color = SulukColors.Gold.copy(alpha = 0.16f),
                    style = Stroke(width = g.unit * 0.006f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f))),
                )
                drawPoint(g.belowNavel, g.unit * 0.012f, SulukColors.Jade.copy(alpha = 0.5f))
                drawPoint(g.crown, g.unit * 0.012f, SulukColors.Gold.copy(alpha = 0.5f))
                drawPoint(g.rightShoulder, g.unit * 0.012f, SulukColors.Gold.copy(alpha = 0.5f))
            }
            TasbihMode.LATAIF -> drawLataifMap(g, litLataif, activeLatifa, selectedLatifa, pulse)
            TasbihMode.MURAQABA -> {
                activeLatifa?.let { drawLatifaGlow(g.latifa(it), Color(it.color), g.unit * 0.05f, 0.6f + 0.4f * sin(pulse * 2f * PI.toFloat())) }
                if (breathing) drawBreathCircle(g, breathMs())
            }
        }

        // Heart (Қалби санавбарӣ) — pulses when a strike arrives.
        var heartEnergy = 0f
        strikes.forEach { s ->
            val p = s.progress.value
            if (s.toLatifa == null && p > TRAVEL_END) heartEnergy = max(heartEnergy, 1f - (p - TRAVEL_END) / (1f - TRAVEL_END))
        }
        drawSanawbarHeart(g, heartEnergy, pulse)

        // Light particles
        strikes.forEach { s ->
            val p = s.progress.value
            if (s.toLatifa == null) {
                if (p <= TRAVEL_END) {
                    drawParticleTrail(nafiPath, p / TRAVEL_END, g.unit)
                } else {
                    drawRipple(g.heart, g.heartSize, (p - TRAVEL_END) / (1f - TRAVEL_END), SulukColors.Jade)
                }
            } else {
                val target = g.latifa(s.toLatifa)
                val line = Polyline(listOf(Offset(g.cx, 0f), g.crown, target))
                if (p <= TRAVEL_END) drawParticleTrail(line, p / TRAVEL_END, g.unit)
                else drawRipple(target, g.unit * 0.03f, (p - TRAVEL_END) / (1f - TRAVEL_END), Color(s.toLatifa.color).let { if (s.toLatifa == Latifa.KHAFI) Color.White else it })
            }
        }
    }
}

const val BREATH_IN_MS = 4000
const val BREATH_HOLD_MS = 4000
const val BREATH_OUT_MS = 6000
const val BREATH_TOTAL_MS = BREATH_IN_MS + BREATH_HOLD_MS + BREATH_OUT_MS

/** 0..1 lung fullness for a moment of the breathing cycle. */
fun breathScale(ms: Float): Float = when {
    ms < BREATH_IN_MS -> ms / BREATH_IN_MS
    ms < BREATH_IN_MS + BREATH_HOLD_MS -> 1f
    else -> 1f - (ms - BREATH_IN_MS - BREATH_HOLD_MS) / BREATH_OUT_MS
}

private fun DrawScope.drawPoint(c: Offset, r: Float, color: Color) {
    drawCircle(color, r, c)
}

private fun DrawScope.drawMihrab(g: MuridGeometry) {
    val left = g.cx - g.unit * 0.46f
    val right = g.cx + g.unit * 0.46f
    val bottom = g.h * 0.95f
    val springY = g.h * 0.30f
    val apexY = g.h * 0.035f
    fun arch(inset: Float): Path = Path().apply {
        moveTo(left + inset, bottom)
        lineTo(left + inset, springY + inset * 0.5f)
        quadraticBezierTo(left + inset, apexY + (springY - apexY) * 0.25f + inset, g.cx, apexY + inset * 1.4f)
        quadraticBezierTo(right - inset, apexY + (springY - apexY) * 0.25f + inset, right - inset, springY + inset * 0.5f)
        lineTo(right - inset, bottom)
    }
    drawPath(arch(0f), SulukColors.Gold.copy(alpha = 0.32f), style = Stroke(g.unit * 0.006f))
    drawPath(arch(g.unit * 0.03f), SulukColors.Gold.copy(alpha = 0.14f), style = Stroke(g.unit * 0.003f))
    // Small Ka'ba glyph at the arch apex — the qibla direction.
    val kw = g.unit * 0.042f
    val ky = apexY + g.unit * 0.028f
    drawRect(Color(0xFF111111), topLeft = Offset(g.cx - kw / 2f, ky), size = Size(kw, kw * 0.9f))
    drawRect(SulukColors.Gold, topLeft = Offset(g.cx - kw / 2f, ky + kw * 0.22f), size = Size(kw, kw * 0.1f))
}

private fun DrawScope.drawHalo(g: MuridGeometry, pulse: Float, strong: Boolean) {
    val r = g.headR * (2.6f + 0.15f * sin(pulse * 2f * PI.toFloat()))
    drawCircle(
        Brush.radialGradient(
            listOf(SulukColors.GoldLight.copy(alpha = if (strong) 0.45f else 0.22f), Color.Transparent),
            center = Offset(g.cx, g.headCy), radius = r,
        ),
        radius = r, center = Offset(g.cx, g.headCy),
    )
}

private fun DrawScope.drawMurid(g: MuridGeometry) {
    val body = Path().apply {
        val neckHalf = g.headR * 0.42f
        val neckTop = g.headCy + g.headR * 0.85f
        val bh = g.baseBottom - g.baseTop
        moveTo(g.cx - neckHalf, neckTop)
        quadraticBezierTo(g.cx - neckHalf, g.shouldersY - g.headR * 0.3f, g.cx - g.shoulderHalf * 0.55f, g.shouldersY - g.headR * 0.05f)
        quadraticBezierTo(g.cx - g.shoulderHalf, g.shouldersY, g.cx - g.shoulderHalf * 1.03f, g.shouldersY + g.headR * 0.9f)
        quadraticBezierTo(g.cx - g.shoulderHalf * 1.14f, g.waistY - g.headR * 0.4f, g.cx - g.baseHalf * 0.80f, g.baseTop + bh * 0.22f)
        quadraticBezierTo(g.cx - g.baseHalf * 1.06f, g.baseBottom - bh * 0.25f, g.cx - g.baseHalf * 0.92f, g.baseBottom)
        lineTo(g.cx + g.baseHalf * 0.92f, g.baseBottom)
        quadraticBezierTo(g.cx + g.baseHalf * 1.06f, g.baseBottom - bh * 0.25f, g.cx + g.baseHalf * 0.80f, g.baseTop + bh * 0.22f)
        quadraticBezierTo(g.cx + g.shoulderHalf * 1.14f, g.waistY - g.headR * 0.4f, g.cx + g.shoulderHalf * 1.03f, g.shouldersY + g.headR * 0.9f)
        quadraticBezierTo(g.cx + g.shoulderHalf, g.shouldersY, g.cx + g.shoulderHalf * 0.55f, g.shouldersY - g.headR * 0.05f)
        quadraticBezierTo(g.cx + neckHalf, g.shouldersY - g.headR * 0.3f, g.cx + neckHalf, neckTop)
        close()
    }
    val robe = Brush.verticalGradient(
        listOf(Color(0xFF1E7A60), Color(0xFF0E4636), Color(0xFF072A20)),
        startY = g.shouldersY - g.headR, endY = g.baseBottom,
    )
    drawPath(body, robe)
    drawPath(body, SulukColors.Gold.copy(alpha = 0.55f), style = Stroke(g.unit * 0.005f))

    // Robe opening and arm folds
    val fold = SulukColors.Gold.copy(alpha = 0.22f)
    val foldStroke = Stroke(g.unit * 0.003f, cap = StrokeCap.Round)
    drawLine(fold, Offset(g.cx, g.headCy + g.headR * 1.1f), Offset(g.cx, g.waistY), strokeWidth = g.unit * 0.003f)
    listOf(-1f, 1f).forEach { side ->
        val arm = Path().apply {
            moveTo(g.cx + side * g.shoulderHalf * 0.80f, g.shouldersY + g.headR * 1.0f)
            quadraticBezierTo(
                g.cx + side * g.shoulderHalf * 0.78f, g.waistY - g.headR * 0.2f,
                g.cx + side * g.baseHalf * 0.50f, g.baseTop + (g.baseBottom - g.baseTop) * 0.18f,
            )
        }
        drawPath(arm, fold, style = foldStroke)
        // hands resting on the knees
        val hand = Offset(g.cx + side * g.baseHalf * 0.62f, g.baseTop + (g.baseBottom - g.baseTop) * 0.22f)
        drawCircle(Color(0xFFE8C9A0).copy(alpha = 0.9f), radius = g.headR * 0.27f, center = hand)
        drawCircle(SulukColors.Gold.copy(alpha = 0.45f), radius = g.headR * 0.27f, center = hand, style = Stroke(g.unit * 0.0025f))
    }
    // knees line
    drawLine(fold, Offset(g.cx - g.baseHalf * 0.85f, g.baseBottom - (g.baseBottom - g.baseTop) * 0.12f), Offset(g.cx + g.baseHalf * 0.85f, g.baseBottom - (g.baseBottom - g.baseTop) * 0.12f), strokeWidth = g.unit * 0.003f)

    // Head and turban
    drawCircle(Color(0xFFE8C9A0), radius = g.headR, center = Offset(g.cx, g.headCy))
    drawCircle(SulukColors.Gold.copy(alpha = 0.4f), radius = g.headR, center = Offset(g.cx, g.headCy), style = Stroke(g.unit * 0.003f))
    // beard
    val beard = Path().apply {
        moveTo(g.cx - g.headR * 0.78f, g.headCy + g.headR * 0.15f)
        quadraticBezierTo(g.cx - g.headR * 0.6f, g.headCy + g.headR * 1.25f, g.cx, g.headCy + g.headR * 1.35f)
        quadraticBezierTo(g.cx + g.headR * 0.6f, g.headCy + g.headR * 1.25f, g.cx + g.headR * 0.78f, g.headCy + g.headR * 0.15f)
        quadraticBezierTo(g.cx, g.headCy + g.headR * 0.65f, g.cx - g.headR * 0.78f, g.headCy + g.headR * 0.15f)
        close()
    }
    drawPath(beard, Color(0xFF3A2E22))
    // closed eyes (muraqaba)
    listOf(-1f, 1f).forEach { side ->
        drawArc(
            color = Color(0xFF3A2E22),
            startAngle = 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(g.cx + side * g.headR * 0.38f - g.headR * 0.2f, g.headCy - g.headR * 0.22f),
            size = Size(g.headR * 0.4f, g.headR * 0.22f),
            style = Stroke(g.unit * 0.0035f, cap = StrokeCap.Round),
        )
    }
    val turban = Path().apply {
        moveTo(g.cx - g.headR * 1.08f, g.headCy - g.headR * 0.22f)
        quadraticBezierTo(g.cx - g.headR * 1.25f, g.headCy - g.headR * 1.45f, g.cx, g.headCy - g.headR * 1.55f)
        quadraticBezierTo(g.cx + g.headR * 1.25f, g.headCy - g.headR * 1.45f, g.cx + g.headR * 1.08f, g.headCy - g.headR * 0.22f)
        quadraticBezierTo(g.cx, g.headCy - g.headR * 0.5f, g.cx - g.headR * 1.08f, g.headCy - g.headR * 0.22f)
        close()
    }
    drawPath(turban, Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE6E0D0)), startY = g.headCy - g.headR * 1.6f, endY = g.headCy))
    drawPath(turban, SulukColors.Gold.copy(alpha = 0.6f), style = Stroke(g.unit * 0.003f))
    listOf(0.55f, 0.95f).forEach { k ->
        drawArc(
            color = Color(0xFFBFB59C),
            startAngle = 200f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(g.cx - g.headR * 1.0f, g.headCy - g.headR * (0.4f + k)),
            size = Size(g.headR * 2.0f, g.headR * 0.9f),
            style = Stroke(g.unit * 0.0025f),
        )
    }
}

private fun DrawScope.drawSanawbarHeart(g: MuridGeometry, energy: Float, pulse: Float) {
    val c = g.heart
    val s = g.heartSize * (1f + 0.25f * energy)
    val idle = 0.35f + 0.15f * sin(pulse * 2f * PI.toFloat())
    val glow = max(idle, energy)
    drawCircle(
        Brush.radialGradient(listOf(SulukColors.Jade.copy(alpha = 0.55f * glow), Color.Transparent), center = c, radius = s * 4.5f),
        radius = s * 4.5f, center = c,
    )
    // Inverted pine-cone (санавбари мақлуб): rounded top, point at the bottom
    val cone = Path().apply {
        moveTo(c.x, c.y + s * 1.55f)
        cubicTo(c.x - s * 0.95f, c.y + s * 0.6f, c.x - s * 1.08f, c.y - s * 0.65f, c.x, c.y - s * 1.0f)
        cubicTo(c.x + s * 1.08f, c.y - s * 0.65f, c.x + s * 0.95f, c.y + s * 0.6f, c.x, c.y + s * 1.55f)
        close()
    }
    drawPath(
        cone,
        Brush.verticalGradient(
            listOf(Color(0xFFFFE27A), Color(0xFFD4AF37), Color(0xFF9C7A1E)),
            startY = c.y - s, endY = c.y + s * 1.55f,
        ),
    )
    val scale = Color(0xFF6B520F).copy(alpha = 0.55f)
    for (i in 0..2) {
        val y = c.y - s * 0.45f + i * s * 0.55f
        val half = s * (0.75f - i * 0.18f)
        drawArc(
            color = scale, startAngle = 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(c.x - half, y - s * 0.25f), size = Size(half * 2f, s * 0.5f),
            style = Stroke(g.unit * 0.0025f),
        )
    }
    drawPath(cone, SulukColors.GoldLight.copy(alpha = 0.8f), style = Stroke(g.unit * 0.0025f))
}

private fun DrawScope.drawParticleTrail(line: Polyline, t: Float, unit: Float) {
    val head = line.at(t)
    for (k in 14 downTo 1) {
        val tt = t - k * 0.012f
        if (tt < 0f) continue
        val p = line.at(tt)
        val a = (1f - k / 15f) * 0.55f
        drawCircle(SulukColors.GoldLight.copy(alpha = a), radius = unit * (0.006f + 0.010f * (1f - k / 15f)), center = p)
    }
    val r = unit * 0.042f
    drawCircle(
        Brush.radialGradient(
            listOf(Color.White, SulukColors.GoldLight, SulukColors.Jade.copy(alpha = 0.6f), Color.Transparent),
            center = head, radius = r,
        ),
        radius = r, center = head,
    )
}

private fun DrawScope.drawRipple(center: Offset, base: Float, t: Float, color: Color) {
    for (i in 0..2) {
        val tt = (t - i * 0.18f).coerceIn(0f, 1f)
        if (tt <= 0f) continue
        drawCircle(
            color.copy(alpha = (1f - tt) * 0.8f),
            radius = base * (1.2f + tt * 4f),
            center = center,
            style = Stroke(width = base * 0.25f * (1f - tt) + 1f),
        )
    }
}

private fun DrawScope.drawLatifaGlow(c: Offset, color: Color, r: Float, intensity: Float) {
    val glowColor = if (color.red + color.green + color.blue < 0.3f) Color(0xFFCFD8DC) else color
    drawCircle(
        Brush.radialGradient(listOf(glowColor.copy(alpha = 0.7f * intensity), Color.Transparent), center = c, radius = r * 2.2f),
        radius = r * 2.2f, center = c,
    )
}

private fun DrawScope.drawLataifMap(
    g: MuridGeometry,
    lit: Set<Latifa>,
    active: Latifa?,
    selected: Latifa?,
    pulse: Float,
) {
    val r = g.unit * 0.026f
    Latifa.entries.forEach { l ->
        val c = g.latifa(l)
        val color = Color(l.color)
        val isLit = l in lit
        val isActive = l == active
        val wave = 0.75f + 0.25f * sin((pulse + l.ordinal * 0.13f) * 2f * PI.toFloat())
        if (isLit) drawLatifaGlow(c, color, r * (if (isActive) 1.6f else 1.2f), if (isActive) 1f else wave * 0.8f)
        drawCircle(if (isLit) color else color.copy(alpha = 0.18f), radius = r, center = c)
        val ring = if (l == Latifa.KHAFI) Color(0xFFCFD8DC) else SulukColors.GoldLight
        drawCircle(
            ring.copy(alpha = if (isLit) 0.9f else 0.3f),
            radius = r,
            center = c,
            style = Stroke(g.unit * (if (l == selected) 0.007f else 0.0035f)),
        )
        if (l == selected) {
            drawCircle(SulukColors.GoldLight.copy(alpha = 0.7f), radius = r * 1.7f, center = c, style = Stroke(g.unit * 0.003f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
        }
    }
}

private fun DrawScope.drawFayzRays(g: MuridGeometry, t: Float) {
    val top = Offset(g.cx, -g.h * 0.05f)
    val spread = g.unit * 0.55f
    val count = 11
    for (i in 0 until count) {
        val f = i / (count - 1f) - 0.5f
        val endX = g.cx + f * spread
        val endY = g.crown.y + g.headR * 0.3f
        val width = g.unit * 0.035f
        val shimmer = 0.5f + 0.5f * sin((t + i * 0.09f) * 2f * PI.toFloat())
        val ray = Path().apply {
            moveTo(top.x + f * g.unit * 0.08f - width * 0.2f, top.y)
            lineTo(top.x + f * g.unit * 0.08f + width * 0.2f, top.y)
            lineTo(endX + width, endY)
            lineTo(endX - width, endY)
            close()
        }
        drawPath(
            ray,
            Brush.verticalGradient(
                listOf(SulukColors.GoldLight.copy(alpha = 0f), SulukColors.GoldLight.copy(alpha = 0.10f + 0.12f * shimmer), SulukColors.GoldLight.copy(alpha = 0.02f)),
                startY = top.y, endY = endY,
            ),
        )
    }
    // descending motes of light
    for (i in 0 until 26) {
        val seed = (i * 0.6180339f) % 1f
        val x = g.cx + (seed - 0.5f) * spread * 1.1f
        val phase = (t + seed * 3f) % 1f
        val y = phase * (g.chestY - top.y) + top.y
        val a = sin(phase * PI.toFloat()) * 0.8f
        drawCircle(SulukColors.GoldLight.copy(alpha = a), radius = g.unit * (0.004f + 0.004f * seed), center = Offset(x, y))
    }
}

private fun DrawScope.drawBreathCircle(g: MuridGeometry, ms: Float) {
    val k = breathScale(ms)
    val r = g.unit * (0.17f + 0.13f * k)
    drawCircle(
        Brush.radialGradient(listOf(SulukColors.Jade.copy(alpha = 0.10f + 0.10f * k), Color.Transparent), center = g.chestCenter, radius = r),
        radius = r, center = g.chestCenter,
    )
    drawCircle(SulukColors.GoldLight.copy(alpha = 0.35f + 0.35f * k), radius = r, center = g.chestCenter, style = Stroke(g.unit * 0.004f))
}
