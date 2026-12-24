package tj.suluki.irfoni.presentation.lessons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import tj.suluki.irfoni.domain.model.LessonState
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.components.TariqaSwitcher
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.practice.glow
import tj.suluki.irfoni.presentation.practice.pathLamp
import tj.suluki.irfoni.presentation.practice.pathRow
import tj.suluki.irfoni.presentation.practice.rememberClock
import tj.suluki.irfoni.presentation.theme.SulukColors

private const val PER_ROW = 5

/** One row of the road: up to five lamps, or the name of a stage between two rows. */
private class RoadRow(val index: Int, val stage: String?, val lessons: List<LessonState>, val toRight: Boolean, val last: Boolean)

private fun roadOf(states: List<LessonState>): List<RoadRow> {
    val rows = mutableListOf<RoadRow>()
    var stage: String? = null
    val chunks = states.chunked(PER_ROW)
    chunks.forEachIndexed { i, list ->
        val first = list.firstOrNull { it.lesson.stage != stage }?.lesson?.stage
        stage = list.last().lesson.stage
        rows.add(RoadRow(i, first, list, i % 2 == 0, i == chunks.lastIndex))
    }
    return rows
}

/** «Харитаи сулук»: the whole path as a road that climbs, with a lamp for every lesson. Finished lessons burn. */
@Composable
fun PathMapScreen(nav: NavHostController, initial: Tariqa) {
    val c = LocalAppContainer.current
    var tariqaName by rememberSaveable { mutableStateOf(initial.name) }
    val tariqa = Tariqa.fromName(tariqaName)
    val progress by remember(tariqa) { c.observeProgress(tariqa) }.collectAsStateWithLifecycle(initialValue = null)
    val clock = rememberClock()
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Харитаи сулук", onBack = { nav.popBackStack() })
        TariqaSwitcher(tariqa, { tariqaName = it.name })
        val p = progress ?: return@Column
        if (p.tariqa != tariqa) return@Column
        val rows = remember(p) { roadOf(p.states) }
        val now = p.current?.lesson?.number ?: p.states.size
        Text(
            "${p.completedCount} аз ${p.states.size} чароғ фурӯзон аст · дараҷа: ${p.rank.title}",
            style = MaterialTheme.typography.labelLarge,
            color = SulukColors.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        )
        val list = rememberLazyListState()
        LaunchedEffect(tariqa, rows.size) { list.scrollToItem(((now - 1) / PER_ROW - 2).coerceAtLeast(0)) }
        // the road begins at the bottom of the screen and climbs
        LazyColumn(state = list, reverseLayout = true, contentPadding = PaddingValues(vertical = 12.dp), modifier = Modifier.fillMaxSize()) {
            itemsIndexed(rows, key = { _, r -> "row_${tariqa.name}_${r.index}" }) { _, r -> RoadRowView(r, now, Color(tariqa.accent), clock) { nav.navigate(Routes.lesson(tariqa, it)) } }
            item(key = "goal") { Goal(clock) }
        }
    }
}

@Composable
private fun Goal(clock: () -> Float) {
    Box(Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val k = 1f + 0.06f * kotlin.math.sin(clock() * 1.4f)
            glow(center, 120.dp.toPx() * k, SulukColors.Gold, 0.55f)
            glow(center, 46.dp.toPx() * k, Color.White, 0.75f)
        }
        Text("إِلٰهِي أَنْتَ مَقْصُودِي\nوَرِضَاكَ مَطْلُوبِي", style = tj.suluki.irfoni.presentation.theme.arabicStyle(1f, 22f).copy(color = SulukColors.EmeraldNight))
    }
}

@Composable
private fun RoadRowView(r: RoadRow, now: Int, accent: Color, clock: () -> Float, onOpen: (Int) -> Unit) {
    val palette = SulukColors
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(if (r.stage != null) 132.dp else 104.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val cell = size.width / PER_ROW
                val u = density
                fun x(i: Int) = cell * (if (r.toRight) i + 0.5f else PER_ROW - 0.5f - i)
                val xs = r.lessons.indices.map { x(it) }
                val y = size.height - 60f * u
                val first = r.lessons.first().lesson.number
                val part = ((now - first).toFloat() / (r.lessons.size - 1).coerceAtLeast(1))
                val done = r.lessons.all { it.completed }
                pathRow(
                    xs, y,
                    enter = if (r.index == 0) null else x(0),
                    leave = if (r.last) null else x(PER_ROW - 1),
                    walked = if (done) 1f else part.coerceIn(0f, 0.999f),
                    color = accent, dim = palette.EmeraldLight.copy(alpha = 0.55f), u = u,
                )
                r.lessons.forEachIndexed { i, s ->
                    pathLamp(Offset(xs[i], y), u, if (s.completed) 2 else if (s.unlocked) 1 else 0, s.lesson.number == now, accent, clock())
                }
            }
            r.stage?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.titleMedium,
                    color = SulukColors.GoldLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 62.dp, vertical = 4.dp),
                )
            }
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(100.dp)) {
                val cells = if (r.toRight) r.lessons else List(PER_ROW - r.lessons.size) { null } + r.lessons.reversed()
                cells.forEach { s ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(if (s != null) Modifier.clickable { onOpen(s.lesson.number) } else Modifier),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        if (s != null) Text(
                            "${s.lesson.number}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (s.lesson.number == now) SulukColors.GoldLight else if (s.unlocked) SulukColors.Ivory else SulukColors.Muted.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 14.dp),
                        )
                    }
                }
                repeat(PER_ROW - cells.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
