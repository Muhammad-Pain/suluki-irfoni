package tj.suluki.irfoni.presentation.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import tj.suluki.irfoni.domain.practice.Act
import tj.suluki.irfoni.domain.practice.Practice
import tj.suluki.irfoni.domain.practice.PracticeStep
import tj.suluki.irfoni.domain.practice.Scene
import tj.suluki.irfoni.domain.practice.Spot
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/* One frame of a lesson's animation. All timing comes from the Practice; drawing is a pure function of time. */

private val FigureFoot = Offset(200f, 462f)

/** The pose a step leads to. */
internal fun poseFor(p: Practice, s: PracticeStep): Pose {
    val still = Pose(nod = 3f)
    return when (s.act) {
        Act.SEND, Act.STRIKE -> headFor(s.at, p.motion).let { if (p.motion < 0.05f) still else it }
        Act.PULSE -> if (p.motion < 0.05f) still else headFor(s.at, p.motion * 0.8f)
        Act.INHALE -> headFor(s.at, p.motion * 0.4f).copy(breath = 1f)
        Act.HOLD -> still.copy(breath = 1f, nod = 5f)
        Act.EXHALE -> headFor(s.at, p.motion * 0.8f).copy(breath = 0f)
        Act.LOOK -> when (s.at) {
            Spot.SKY -> Pose(nod = -7f, eyes = 1f)
            Spot.NOSE -> Pose(nod = 5f, eyes = 0.45f)
            Spot.FEET -> Pose(nod = 13f, eyes = 0.45f)
            Spot.L_SHOULDER -> Pose(tilt = 7f, turn = 1.3f, eyes = 1f)
            Spot.R_SHOULDER -> Pose(tilt = -7f, turn = -1.3f, eyes = 1f)
            else -> Pose(eyes = 1f)
        }
        Act.OPEN -> Pose(nod = 0f, eyes = 1f)
        Act.DUA -> Pose(nod = 5f, dua = 1f, beads = false)
        Act.READ -> Pose(nod = 11f, eyes = 0.45f, beads = false)
        else -> still
    }
}

internal fun poseAt(p: Practice, step: Int, f: Float, clock: Float): Pose {
    val s = p.steps[step]
    val prev = p.steps[(step - 1 + p.steps.size) % p.steps.size]
    val moving = when (s.act) {
        Act.SEND, Act.INHALE, Act.EXHALE -> f
        Act.STRIKE -> (f / 0.55f)
        else -> f * s.ms / 900f
    }
    val q = lerpPose(poseFor(p, prev), poseFor(p, s), ease(moving))
    val idle = if (s.act == Act.INHALE || s.act == Act.EXHALE || s.act == Act.HOLD) 0f else 0.35f + 0.35f * sin(clock * 1.1f)
    return q.copy(breath = maxOf(q.breath, idle), bead = clock * 0.35f, beads = q.beads && p.beads)
}

/** How far the scene has unfolded at this moment. With the tasbih ([bead] = 0..1 of the lesson) it opens with the count. */
private fun unfolding(p: Practice, step: Int, f: Float, bead: Float?): Float {
    if (bead != null) return when (p.scene) {
        Scene.DUST -> 0f
        Scene.HAYRAT -> 0.35f
        Scene.FLOWERS, Scene.KHULLAT, Scene.GARDEN, Scene.DARK_TO_LIGHT, Scene.MANY_ONE, Scene.ONE_BODY, Scene.SADR,
        Scene.CONSTELLATION, Scene.UNITY, Scene.ZOHIR, Scene.QAWS -> 0.25f + 0.75f * bead
        else -> 1f
    }
    val first = p.steps.indexOfFirst { it.act == Act.SCENE }
    if (first < 0) return if (step == 0) 0.4f + 0.6f * ease(f * 2f) else 1f
    val again = p.steps[step].act == Act.SCENE
    val v = when {
        step < first -> 0f
        again && (p.scene == Scene.ZOHIR_BOTIN || step == first) -> ease(f * 1.35f)
        else -> 1f
    }
    val end = if (step == p.steps.lastIndex && p.steps.size > 1) 1f - 0.75f * ease((f - 0.82f) / 0.18f) else 1f
    return v * end
}

private fun curve(a: Offset, b: Offset, t: Float): Offset {
    val d = hypot(b.x - a.x, b.y - a.y)
    val k = if (abs(a.x - b.x) < 6f) 0f else 0.22f
    val c = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f - d * k)
    val u = 1f - t
    return Offset(u * u * a.x + 2f * u * t * c.x + t * t * b.x, u * u * a.y + 2f * u * t * c.y + t * t * b.y)
}

/** Light travelling from [a] to [b] with a tail; [t] 0..1. */
internal fun DrawScope.travel(a: Offset, b: Offset, t: Float, color: Color, k: Float = 1f) {
    for (i in 16 downTo 1) {
        val tt = t - i * 0.022f
        if (tt < 0f) continue
        val q = curve(a, b, tt)
        val al = 1f - i / 17f
        drawCircle(color.copy(alpha = 0.50f * al * k), (1.6f + 5.2f * al), q)
    }
    val q = curve(a, b, t.coerceIn(0f, 1f))
    glow(q, 26f, color, 0.95f * k)
    drawCircle(White.copy(alpha = k), 4.2f, q)
}

private fun DrawScope.guide(a: Offset, b: Offset, color: Color) {
    val d = hypot(b.x - a.x, b.y - a.y)
    val k = if (abs(a.x - b.x) < 6f) 0f else 0.22f
    val p = Path().apply { moveTo(a.x, a.y); quadraticBezierTo((a.x + b.x) / 2f, (a.y + b.y) / 2f - d * k, b.x, b.y) }
    drawPath(p, color.copy(alpha = 0.42f), style = Stroke(1.6f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)))
}

/**
 * Draws the lesson at [ms] of its cycle. [clock] runs on in seconds for the slow movements of the scene.
 * [glyph] writes Arabic and Tajik words into the picture. [bead] is set when the tasbih drives the picture: the part of
 * the lesson that is already done, 0..1, and then the scene grows with the zikr instead of the steps.
 */
fun DrawScope.drawPractice(p: Practice, style: SalikStyle, ms: Float, clock: Float, glyph: Glyph, bead: Float? = null) = artSpace {
    val (step, f) = p.at(ms)
    val s = p.steps[step]
    val pose = poseAt(p, step, f, clock)
    val scale = figureScale(p.scene)
    fun place(o: Offset) = Offset(FigureFoot.x + (o.x - FigureFoot.x) * scale, FigureFoot.y + (o.y - FigureFoot.y) * scale)
    val pos: (Spot) -> Offset = { sp -> if (sp == Spot.SKY) restOf(sp) else place(posed(restOf(sp), partOf(sp), pose)) }
    val hue = Color(p.hue)
    val amt = unfolding(p, step, f, bead)
    val m = Moment(p, step, f, amt, clock, hue, style, pos, glyph, bead)

    sceneBack(m)

    val fade = when {
        s.act == Act.FANA -> 1f - 0.88f * ease(f * 1.5f)
        step > 0 && p.steps[step - 1].act == Act.FANA -> 0.12f + 0.88f * ease(f * 1.6f)
        p.scene == Scene.DUST && amt > 0f -> 1f - 0.93f * ease(amt * 1.2f - 0.2f)
        p.scene == Scene.HAYRAT -> 1f - 0.30f * amt
        else -> 1f
    }

    // quiet light behind the head
    val head = pos(Spot.NAFS)
    glow(head, 92f * scale, GoldSoft, (0.26f + 0.05f * sin(clock)) * fade)

    val salat = p.scene == Scene.SALAT && step < 3 && bead == null
    if (salat) {
        drawSalat(style, step, clock)
    } else {
        withTransform({
            translate(FigureFoot.x * (1f - scale), FigureFoot.y * (1f - scale))
            scale(scale, scale, Offset.Zero)
        }) {
            drawRug(style)
            if (fade > 0.97f) {
                drawSalik(style, pose)
            } else {
                drawSalikFaded(style, pose, fade, hue)
            }
        }
    }

    if (!salat && fade > 0.4f) {
        // the heart is always there, softly
        if (p.scene != Scene.HEART_LAMP && p.scene != Scene.RABITA && p.scene != Scene.DARK_TO_LIGHT) {
            val lit = lightOn(p, step, f, Spot.QALB)
            sanawbar(pos(Spot.QALB), 9.5f * scale, lit, if (p.scene == Scene.CLEANSING) JadeC else hue)
        }
    }
    sceneFront(m)
    if (!salat) drawLight(m, scale)
    if (s.act == Act.FANA) {
        val k = ease(f * 1.4f) * (1f - ease((f - 0.85f) / 0.15f) * 0.5f)
        glow(place(Offset(200f, 250f)), 250f, hue, 0.75f * k)
        glow(place(Offset(200f, 250f)), 90f, White, 0.85f * k)
        motes(46, 40f, 430f, clock, -1f, White, 0.95f * k, 0.12f, 90f, 310f)
    }
}

/** 0..1: how strongly a place is lit by the step now and by the strike just before. */
private fun lightOn(p: Practice, step: Int, f: Float, spot: Spot): Float {
    val s = p.steps[step]
    var v = 0f
    val here = spot in s.at.members || s.at == Spot.WHOLE
    if (here) v = when (s.act) {
        Act.STRIKE -> if (f > 0.55f) 1f - (f - 0.55f) * 0.9f else 0f
        Act.PULSE -> sin(f * PI.toFloat())
        Act.FAYZ -> ease((f - 0.35f) * 2.2f)
        Act.GLOW -> ease(f * 3f) * (0.75f + 0.25f * sin(f * 12f))
        Act.INHALE, Act.EXHALE -> ease((f - 0.5f) * 2f)
        Act.HOLD, Act.REST, Act.DESCEND -> 0.7f
        else -> 0f
    }
    val prev = p.steps[(step - 1 + p.steps.size) % p.steps.size]
    if (spot in prev.at.members && prev.act != Act.SCENE && prev.act != Act.LOOK) v = maxOf(v, 0.55f * (1f - f))
    return v
}

private fun DrawScope.drawLight(m: Moment, scale: Float) {
    val p = m.p
    val s = p.steps[m.step]
    val f = m.f
    val hue = m.hue
    val targets = s.at.members.map { m.pos(it) }
    // afterglow of the previous strike
    val prev = p.steps[(m.step - 1 + p.steps.size) % p.steps.size]
    if (prev.act == Act.STRIKE || prev.act == Act.PULSE || prev.act == Act.FAYZ) prev.at.members.forEach { glow(m.pos(it), 40f * scale, hue, 0.5f * (1f - f)) }
    when (s.act) {
        Act.SEND -> {
            val a = m.pos(s.from ?: Spot.QALB)
            targets.forEach { b -> guide(a, b, hue); travel(a, b, ease(f * 1.08f), hue) }
        }
        Act.STRIKE -> {
            val from = s.from ?: Spot.CROWN
            val a = m.pos(from)
            targets.forEach { b ->
                if (f < 0.58f) {
                    if (from != Spot.SKY) guide(a, b, hue)
                    val t = f / 0.55f
                    travel(a, b, (t * t).coerceAtMost(1f), hue, if (from == Spot.BACK) ease(t * 2f) else 1f)
                }
                if (f > 0.52f) ripple(b, (f - 0.52f) / 0.48f, hue, if (s.at == Spot.WHOLE) 3.2f else 1.15f)
            }
        }
        Act.PULSE -> targets.forEach { b ->
            val k = sin(f * PI.toFloat())
            glow(b, (30f + 26f * k) * scale.coerceAtLeast(0.7f), hue, 0.45f + 0.5f * k)
            for (i in 0..2) { val u = frac(f + i / 3f); ring(b, 8f + 40f * u, hue, (1f - u) * 0.75f, 1.8f) }
            drawCircle(White.copy(alpha = 0.55f + 0.45f * k), 3.2f + 1.6f * k, b)
        }
        Act.GLOW, Act.REST, Act.HOLD, Act.CLOSE -> if (s.act != Act.CLOSE) targets.forEach { b ->
            val k = ease(f * 3f)
            if (s.at == Spot.WHOLE) glow(b, 170f * scale, hue, 0.35f * k) else {
                glow(b, 34f + 5f * sin(m.clock * 2.4f), hue, 0.75f * k)
                ring(b, 17f + 2.5f * sin(m.clock * 2.4f), hue, 0.75f * k, 1.6f)
                if (s.act == Act.HOLD) { ring(b, 27f, White, 0.6f * k, 2f); drawArc(White.copy(alpha = 0.9f), -90f, 360f * f, false, Offset(b.x - 27f, b.y - 27f), Size(54f, 54f), style = Stroke(2.6f, cap = StrokeCap.Round)) }
                drawCircle(White.copy(alpha = 0.85f * k), 3f, b)
            }
        }
        Act.INHALE -> {
            val nose = m.pos(Spot.NOSE)
            for (i in 0 until 16) {
                val u = frac(f * 2.6f + i / 16f)
                val start = polar(nose, 92f * scale + 26f * rnd(i, 211), PI.toFloat() * (0.05f + 0.9f * rnd(i, 212)) * (if (i % 2 == 0) 1f else 1f) + PI.toFloat() * 0f)
                val q = mix(start, nose, ease(u))
                drawCircle(Color(0xFFD5EEF5).copy(alpha = 0.75f * sin(u * PI.toFloat())), 2f, q)
            }
            targets.forEach { b -> travel(nose, b, ease(f * 1.05f), hue); glow(b, 50f * f, hue, 0.7f * f) }
        }
        Act.EXHALE -> {
            val a = m.pos(s.from ?: Spot.QALB)
            targets.forEach { b -> guide(a, b, hue); travel(a, b, ease(f * 1.2f), hue) }
            val mouth = m.pos(Spot.NOSE)
            for (i in 0 until 16) {
                val u = frac(f * 2.2f + i / 16f)
                val end = polar(mouth, 100f * scale, PI.toFloat() * (0.15f + 0.7f * rnd(i, 213)))
                drawCircle(Color(0xFFD5EEF5).copy(alpha = 0.6f * (1f - u)), 1.6f + 2.4f * u, mix(mouth, end, u))
            }
        }
        Act.FAYZ -> {
            val top = if (p.scene == Scene.LADDER && p.station != null) Offset(200f, ladderY(p.station.ordinal) + 14f) else Offset(200f, -50f)
            val k = ease(f * 2.4f) * (1f - 0.35f * ease((f - 0.85f) / 0.15f))
            targets.forEach { b ->
                val w = if (s.at == Spot.WHOLE) 96f * scale else 13f
                beam(top, b, if (s.at == Spot.WHOLE) 26f else 7f, w, hue, 0.50f * k)
                beam(top, b, 2f, w * 0.35f, White, 0.40f * k)
                for (i in 0 until 9) { val u = frac(f * 3f + i / 9f); val q = mix(top, b, u); drawCircle(White.copy(alpha = 0.9f * k * sin(u * PI.toFloat())), 1.9f, Offset(q.x + (rnd(i, 214) - 0.5f) * w * 1.4f * u, q.y)) }
                glow(b, (if (s.at == Spot.WHOLE) 150f else 46f) * scale.coerceAtLeast(0.7f), hue, 0.85f * k * ease(f * 2f))
                if (s.at != Spot.WHOLE) drawCircle(White.copy(alpha = k), 3.4f, b)
            }
        }
        Act.LOOK -> {
            for (sd in 0..1) {
                val eye = Offset(m.pos(Spot.NOSE).x + (if (sd == 0) -13f else 13f) * scale, m.pos(Spot.NOSE).y - 11f * scale)
                val to = when (s.at) { Spot.SKY -> Offset(200f, -30f); Spot.NOSE -> m.pos(Spot.NOSE); Spot.L_SHOULDER -> Offset(380f, 180f); Spot.R_SHOULDER -> Offset(20f, 180f); else -> m.pos(s.at) }
                beam(eye, to, 1f, if (s.at == Spot.NOSE) 3f else 11f, hue, 0.40f * ease(f * 3f))
            }
            if (s.at == Spot.NOSE) { val b = m.pos(Spot.NOSE); glow(b, 24f, hue, 0.8f * ease(f * 3f)); drawCircle(White, 2.2f, b) }
        }
        Act.RISE -> {
            val a = m.pos(Spot.CHEST)
            val y = lerpF(a.y, if (p.scene == Scene.BOWS) 104f else ladderY(0) - 6f, ease(f * 1.08f))
            val c = Offset(200f, y)
            beam(a, c, 26f, 7f, hue, 0.45f)
            glow(c, 48f, hue, 0.95f)
            glow(c, 18f, White, 1f)
            for (i in 0..4) { val col = Color(listOf(0xFFFFD54F, 0xFFFF5252, 0xFFFFFFFF, 0xFFB9A8FF, 0xFF2EE58A)[i]); drawCircle(col, 3.2f, polar(c, 17f, i * TAU / 5f + m.clock * 1.5f)) }
        }
        Act.DESCEND -> {
            val end = if (p.station != null) ladderY(p.station.ordinal) else 172f
            val c = Offset(200f, lerpF(-40f, end, ease(f * 1.25f)))
            beam(Offset(200f, -60f), c, 3f, 9f, hue, 0.5f)
            glow(c, 34f, hue, 0.95f)
            drawCircle(White, 5f, c)
            if (f > 0.8f) ripple(Offset(200f, end), (f - 0.8f) / 0.2f, hue, 1.3f)
        }
        else -> {}
    }
}

/** A latifa on the map of the seven lataif. */
class LatifaPoint(val spot: Spot, val title: String, val color: Color, val lit: Boolean, val active: Boolean, val selected: Boolean)

private val LatifaLabels = mapOf(
    Spot.QALB to Offset(346f, 268f), Spot.SIRR to Offset(346f, 222f), Spot.RUH to Offset(54f, 268f), Spot.KHAFI to Offset(54f, 222f),
    Spot.AKHFO to Offset(54f, 312f), Spot.NAFS to Offset(338f, 104f), Spot.QOLAB to Offset(62f, 62f),
)

private val MapPractice = Practice(listOf(PracticeStep(Act.REST, Spot.CHEST, "", "", 1000)))

/** The salik with the seven subtle centres and their names. */
fun DrawScope.drawLataifMap(style: SalikStyle, points: List<LatifaPoint>, clock: Float, glyph: Glyph) = artSpace {
    val pose = Pose(nod = 2f, breath = 0.4f + 0.4f * sin(clock * 1.1f), bead = clock * 0.35f)
    val pos: (Spot) -> Offset = { posed(restOf(it), partOf(it), pose) }
    sceneBack(Moment(MapPractice, 0, 0.5f, 1f, clock, GoldSoft, style, pos, glyph))
    glow(pos(Spot.NAFS), 92f, GoldSoft, 0.26f)
    drawRug(style)
    drawSalik(style, pose)
    points.forEachIndexed { i, p ->
        val c = pos(p.spot)
        val k = 0.5f + 0.5f * sin(clock * 2f + i)
        val label = LatifaLabels[p.spot] ?: c
        val on = p.lit || p.active || p.selected
        val end = Offset(label.x + (if (label.x > 200f) -26f else 26f), label.y)
        drawLine((if (p.selected) GoldSoft else White).copy(alpha = if (p.selected) 0.9f else 0.28f), c, end, strokeWidth = if (p.selected) 1.6f else 1f)
        if (on) glow(c, 24f + 7f * k, p.color, if (p.active) 0.95f else 0.65f)
        drawCircle(p.color.copy(alpha = if (on) 1f else 0.35f), if (p.selected) 7f else 5.5f, c)
        drawCircle(White.copy(alpha = if (on) 0.95f else 0.45f), if (p.selected) 7f else 5.5f, c, style = Stroke(1.3f))
        if (p.active) ring(c, 12f + 4f * k, GoldSoft, 0.9f, 1.6f)
        if (p.selected) ring(c, 17f, White, 0.9f, 1.6f)
        glyph(p.title, label, 16f, (if (p.selected) GoldSoft else White).copy(alpha = if (on) 1f else 0.6f))
    }
}

/** Which latifa was touched; [size] is the size of the canvas in pixels. */
fun latifaAt(tap: Offset, size: Size, points: List<Spot>): Spot? {
    val s = minOf(size.width / ART_W, size.height / ART_H)
    val x = (tap.x - (size.width - ART_W * s) / 2f) / s
    val y = (tap.y - (size.height - ART_H * s) / 2f) / s
    return points.map { p ->
        val c = restOf(p)
        val l = LatifaLabels[p] ?: c
        val near = hypot(x - c.x, y - c.y) / 20f
        val label = if (abs(x - l.x) < 34f && abs(y - l.y) < 18f) 0.6f else 9f
        p to minOf(near, label)
    }.filter { it.second <= 1f }.minByOrNull { it.second }?.first
}
