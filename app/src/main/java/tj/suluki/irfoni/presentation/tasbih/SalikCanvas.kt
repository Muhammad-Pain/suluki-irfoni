package tj.suluki.irfoni.presentation.tasbih

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import tj.suluki.irfoni.data.content.practiceOf
import tj.suluki.irfoni.domain.model.Latifa
import tj.suluki.irfoni.domain.model.Lesson
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.practice.Act
import tj.suluki.irfoni.domain.practice.Practice
import tj.suluki.irfoni.domain.practice.PracticeStep
import tj.suluki.irfoni.domain.practice.Spot
import tj.suluki.irfoni.presentation.practice.LatifaPoint
import tj.suluki.irfoni.presentation.practice.PracticeStage
import tj.suluki.irfoni.presentation.practice.PracticeState
import tj.suluki.irfoni.presentation.practice.SayBadge
import tj.suluki.irfoni.presentation.practice.drawLataifMap
import tj.suluki.irfoni.presentation.practice.drawPractice
import tj.suluki.irfoni.presentation.practice.latifaAt
import tj.suluki.irfoni.presentation.practice.rememberClock
import tj.suluki.irfoni.presentation.practice.rememberGlyph
import tj.suluki.irfoni.presentation.practice.salikStyle

/** New modes go to the end: routes pass the ordinal. */
enum class TasbihMode(val title: String) { STRIKE("Зикр"), LATAIF("Латоиф"), MURAQABA("Муроқиба"), LEARN("Омӯзиш") }

const val BREATH_IN_MS = 4000
const val BREATH_HOLD_MS = 4000
const val BREATH_OUT_MS = 6000
const val BREATH_TOTAL_MS = BREATH_IN_MS + BREATH_HOLD_MS + BREATH_OUT_MS

fun spotOfLatifa(l: Latifa): Spot = when (l) {
    Latifa.QALB -> Spot.QALB
    Latifa.RUH -> Spot.RUH
    Latifa.SIRR -> Spot.SIRR
    Latifa.KHAFI -> Spot.KHAFI
    Latifa.AKHFO -> Spot.AKHFO
    Latifa.NAFS -> Spot.NAFS
    Latifa.QOLAB -> Spot.QOLAB
}

/** Breathing with the zikr, in the scene of the lesson: "Аллоҳ" goes in, rests in the heart, "Ҳу" goes out. */
private fun breathing(p: Practice, target: Spot): Practice = p.copy(
    steps = listOf(
        PracticeStep(Act.INHALE, target, "Аллоҳ", "Нафас гиред", BREATH_IN_MS),
        PracticeStep(Act.HOLD, target, "", "Нафасро дар дил нигоҳ доред", BREATH_HOLD_MS),
        PracticeStep(Act.EXHALE, Spot.NOSE, "Ҳу", "Нафас бароред", BREATH_OUT_MS, target),
    ),
    motion = 0f,
)

/**
 * The salik on the zikr screen. In STRIKE every bead ([beadId] grows by one) sends the light along the path of this very
 * lesson, and the scene opens as [done] goes from 0 to 1. LATAIF shows the map of the seven centres, MURAQABA breathes,
 * LEARN plays the whole lesson.
 */
@Composable
fun SalikCanvas(
    mode: TasbihMode,
    tariqa: Tariqa,
    lesson: Lesson?,
    done: Float,
    beadId: Long,
    beadGapMs: Int?,
    litLataif: Set<Latifa>,
    selectedLatifa: Latifa?,
    breathMs: () -> Float,
    learn: PracticeState?,
    onTap: () -> Unit,
    onLatifaTap: (Latifa) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tap by rememberUpdatedState(onTap)
    val latifaTap by rememberUpdatedState(onLatifaTap)
    if (mode == TasbihMode.LEARN) {
        if (learn != null) PracticeStage(learn, tariqa, modifier.pointerInput(Unit) { detectTapGestures(onTap = { tap() }) })
        return
    }
    val style = remember(tariqa) { salikStyle(tariqa) }
    val glyph = rememberGlyph()
    val clock = rememberClock()
    val practice = remember(lesson?.tariqa, lesson?.number) { lesson?.let { practiceOf(it) } ?: Practice(listOf(PracticeStep(Act.REST, Spot.QALB, "", "", 1000))) }
    val bead = practice.bead
    val target = lesson?.latifa?.let { spotOfLatifa(it) } ?: Spot.QALB
    val breath = remember(practice, target) { breathing(practice, target) }

    // One bead: the light starts at once; quick counting makes it faster instead of cutting it off.
    val run = remember(practice) { Animatable(bead.totalMs.toFloat()) }
    var lastBead by remember { mutableLongStateOf(0L) }
    val gap by rememberUpdatedState(beadGapMs)
    // several strikes squeezed into a short bead: the head moves less, only the light hurries
    var hurried by remember { mutableStateOf(false) }
    val calm = remember(bead) { bead.copy(motion = bead.motion * 0.4f) }
    LaunchedEffect(beadId, practice) {
        if (beadId <= 0L || mode == TasbihMode.LATAIF) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val pace = gap ?: (now - lastBead).coerceIn(260L, 100_000L).toInt()
        lastBead = now
        val full = bead.beadMs.coerceAtMost(if (gap == null) 1700 else bead.beadMs)
        val time = minOf(full, (pace * 0.92f).toInt()).coerceAtLeast(240)
        hurried = time < bead.beadMs * 0.55f
        run.snapTo(0f)
        run.animateTo(bead.beadMs - 1f, tween(time, easing = LinearEasing))
        run.animateTo(bead.totalMs.toFloat(), tween(600, easing = LinearEasing))
    }
    val say by remember(practice, mode) {
        derivedStateOf {
            when {
                mode == TasbihMode.MURAQABA -> breath.steps[breath.at(breathMs()).first].say
                run.value >= bead.beadMs -> ""
                else -> bead.steps[bead.at(run.value).first].say
            }
        }
    }

    val points = Latifa.entries.map { l ->
        val color = if (l == Latifa.KHAFI) Color(0xFFB9A8FF) else Color(l.color)
        LatifaPoint(spotOfLatifa(l), l.title, color, l in litLataif, l == lesson?.latifa, l == selectedLatifa)
    }
    Box(
        modifier
            .clipToBounds()
            .pointerInput(mode) {
                detectTapGestures(onTap = { pos ->
                    val hit = if (mode == TasbihMode.LATAIF) latifaAt(pos, Size(size.width.toFloat(), size.height.toFloat()), Latifa.entries.map { spotOfLatifa(it) }) else null
                    if (hit != null) latifaTap(Latifa.entries.first { spotOfLatifa(it) == hit }) else tap()
                })
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            when (mode) {
                TasbihMode.LATAIF -> drawLataifMap(style, points, clock(), glyph)
                TasbihMode.MURAQABA -> drawPractice(breath, style, breathMs(), clock(), glyph, done.coerceAtLeast(0.35f))
                else -> drawPractice(if (hurried) calm else bead, style, run.value, clock(), glyph, done)
            }
        }
        if (say.isNotEmpty()) SayBadge(say, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
    }
}
