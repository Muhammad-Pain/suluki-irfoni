package tj.suluki.irfoni.presentation.course

import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import tj.suluki.irfoni.data.content.CourseLessons
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.domain.model.CourseBlock
import tj.suluki.irfoni.domain.model.CourseItem
import tj.suluki.irfoni.presentation.components.ChoiceChips
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.ListenBar
import tj.suluki.irfoni.presentation.components.ListenPill
import tj.suluki.irfoni.presentation.components.NavRow
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SpeechHint
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle
import tj.suluki.irfoni.util.Speaker
import kotlin.random.Random

private const val SLOW = 0.62f

private fun hasLetters(s: String) = Speaker.clean(s).any { it.code in 0x0621..0x064A }

private fun playItem(c: AppContainer, item: CourseItem, id: String, rate: Float) {
    if (c.speaker.speaking.value == id) {
        c.speaker.stop()
        return
    }
    if (c.speaker.quranOwner.value != null) {
        c.quranAudio.stop()
        c.speaker.quranOwner.value = null
    }
    val text = item.say.ifBlank { item.arabic }
    if (item.word.isNotBlank()) c.speaker.playWord(item.word, text, id, rate) else c.speaker.speak(text, id, rate)
}

// ------------------------------------------------------------------------------------------------
// Course index

@Composable
fun CourseScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val speaking by c.speaker.speaking.collectAsStateWithLifecycle()
    val done = CourseLessons.count { it.id in extra.courseDone }
    val next = CourseLessons.firstOrNull { it.id !in extra.courseDone }
    DisposableEffect(Unit) { onDispose { c.speaker.stop() } }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Хондани арабӣ аз сифр", onBack = { nav.popBackStack() })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GoldCard(highlight = true) {
                    Text("Алифбо то Қуръон — қадам ба қадам", style = MaterialTheme.typography.titleLarge, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Барои касе, ки ҳеҷ ҳарфи арабиро намедонад. ${CourseLessons.size} дарси кӯтоҳ бо овоз: ҳарфҳо, ҳаракатҳо, калимаҳо ва дар охир Фотиҳа ва сураҳои кӯтоҳ бо овози қорӣ. Ҳар рӯз 15–20 дақиқа кифоя аст.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SulukColors.Ivory,
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { done.toFloat() / CourseLessons.size },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = SulukColors.Jade,
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Гузашта: $done / ${CourseLessons.size}", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                    if (next != null) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { nav.navigate(Routes.courseLesson(next.id)) },
                            colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                        ) {
                            Text(if (done == 0) "Оғоз кардан" else "Идома: дарси ${next.number}")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            item {
                GoldCard(padding = 12.dp) {
                    Text("Санҷиши овоз", style = MaterialTheme.typography.titleSmall, color = SulukColors.GoldLight)
                    Text(
                        "Пахш кунед: агар «Бисмиллоҳ»-ро шунавед, овоз кор мекунад.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SulukColors.Muted,
                    )
                    Spacer(Modifier.height(6.dp))
                    ListenPill(
                        if (speaking == "course_test") Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        "Санҷидан",
                        active = speaking == "course_test",
                    ) {
                        if (speaking == "course_test") c.speaker.stop() else c.speaker.speak("بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ", "course_test", extra.speechRate)
                    }
                    SpeechHint()
                }
            }
            items(CourseLessons, key = { it.id }) { l ->
                val isDone = l.id in extra.courseDone
                GoldCard(onClick = { nav.navigate(Routes.courseLesson(l.id)) }, padding = 12.dp, highlight = l.id == next?.id) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .background(if (isDone) SulukColors.Jade.copy(alpha = 0.25f) else SulukColors.Gold.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isDone) {
                                Icon(Icons.Filled.Check, contentDescription = "Гузашта", tint = SulukColors.Jade, modifier = Modifier.size(20.dp))
                            } else {
                                Text("${l.number}", style = MaterialTheme.typography.titleSmall, color = SulukColors.GoldLight)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(l.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(l.goal, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SulukColors.GoldDim)
                    }
                }
            }
            item {
                NavRow(
                    "Санҷиш: ҳарф, хониш, гӯш",
                    if (extra.quizBest > 0) "Беҳтарин натиҷа: ${extra.quizBest}%" else "10 савол — худро бисанҷед",
                    Icons.Filled.Quiz,
                    onClick = { nav.navigate(Routes.COURSE_QUIZ) },
                )
            }
            item {
                NavRow("Қоидаҳои таҷвид ва махраҷ", "Баъд аз курс: ғунна, иқлоб, идғом, мадҳо", Icons.Filled.RecordVoiceOver, onClick = { nav.navigate(Routes.TAJWID) })
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------
// Lesson

@Composable
fun CourseLessonScreen(nav: NavHostController, id: String) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val speaking by c.speaker.speaking.collectAsStateWithLifecycle()
    val index = CourseLessons.indexOfFirst { it.id == id }
    val lesson = CourseLessons.getOrNull(index)
    var slow by rememberSaveable { mutableStateOf(false) }
    var tried by remember { mutableStateOf(false) }
    DisposableEffect(id) { onDispose { c.speaker.stop() } }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(lesson?.let { "Дарси ${it.number}" } ?: "Дарс", onBack = { nav.popBackStack() })
        if (lesson == null) {
            EmptyState("Ёфт нашуд")
            return@Column
        }
        val rate = extra.speechRate * if (slow) SLOW else 1f
        val isDone = lesson.id in extra.courseDone
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GoldCard(highlight = true) {
                    Text(lesson.title, style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Мақсад: ${lesson.goal}", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ListenPill(Icons.Filled.SlowMotionVideo, if (slow) "Оҳиста: фаъол" else "Оҳиста", active = slow) { slow = !slow }
                        Spacer(Modifier.width(10.dp))
                        Text("Ба ҳар ҳарф пахш кунед", style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted)
                    }
                    if (tried) SpeechHint()
                }
            }
            itemsIndexed(lesson.blocks, key = { i, _ -> "${lesson.id}_b$i" }) { bi, b ->
                BlockView(b, "${lesson.id}_b$bi", speaking, extra.speechRate) { item, itemId ->
                    tried = true
                    playItem(c, item, itemId, rate)
                }
            }
            if (lesson.practice.isNotBlank()) {
                item {
                    GoldCard {
                        Text("Машқ", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                        Spacer(Modifier.height(4.dp))
                        Text(lesson.practice, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                    }
                }
            }
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (isDone) {
                        OutlinedButton(onClick = { c.extra.update { it.copy(courseDone = it.courseDone - lesson.id) } }) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = SulukColors.Jade)
                            Spacer(Modifier.width(6.dp))
                            Text("Гузашта (бекор кардан)", color = SulukColors.Ivory)
                        }
                    } else {
                        Button(
                            onClick = {
                                c.extra.update { it.copy(courseDone = it.courseDone + lesson.id) }
                                c.feedback.stepDone()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Jade, contentColor = SulukColors.EmeraldNight),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Дарсро аз худ кардам")
                        }
                    }
                    val nextLesson = CourseLessons.getOrNull(index + 1)
                    Spacer(Modifier.height(8.dp))
                    if (nextLesson != null) {
                        Button(
                            onClick = { nav.navigate(Routes.courseLesson(nextLesson.id)) { popUpTo(Routes.COURSE) } },
                            colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                        ) {
                            Text("Дарси ${nextLesson.number}: ${nextLesson.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = { nav.navigate(Routes.COURSE_QUIZ) },
                            colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                        ) { Text("Ба санҷиш") }
                    }
                    if (lesson.quiz) {
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(onClick = { nav.navigate(Routes.COURSE_QUIZ) }) { Text("Худро санҷидан", color = SulukColors.GoldLight) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockView(b: CourseBlock, blockId: String, speaking: String?, baseRate: Float, onPlay: (CourseItem, String) -> Unit) {
    val c = LocalAppContainer.current
    Column {
        if (b.title.isNotBlank()) SectionTitle(b.title)
        if (b.text.isNotBlank()) {
            Text(b.text, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
            Spacer(Modifier.height(8.dp))
        }
        if (b.items.isNotEmpty()) {
            val cols = b.columns.coerceIn(1, 7)
            // Arabic order: cells flow from right to left.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    b.items.chunked(cols).forEachIndexed { ri, row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEachIndexed { ci, it ->
                                val itemId = "${blockId}_${ri * cols + ci}"
                                ItemCell(it, cols, speaking == itemId, Modifier.weight(1f)) { onPlay(it, itemId) }
                            }
                            repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            val speakable = b.items.filter { !it.mute && it.word.isBlank() && hasLetters(it.say.ifBlank { it.arabic }) }
            val wordKeys = b.items.filter { !it.mute }.flatMap { it.word.split(' ') }.filter { it.isNotBlank() }
            val useQori = wordKeys.size >= 3
            if (b.quran.isBlank() && (useQori || speakable.size >= 3)) {
                val allId = "${blockId}_all"
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    ListenPill(
                        if (speaking == allId) Icons.Filled.Stop else Icons.AutoMirrored.Filled.PlaylistPlay,
                        if (speaking == allId) "Қатъ" else if (useQori) "Ҳамаашро паси ҳам (қорӣ)" else "Ҳамаашро паси ҳам",
                        active = speaking == allId,
                    ) {
                        if (speaking == allId) {
                            c.speaker.stop()
                        } else if (useQori) {
                            c.speaker.playWords(wordKeys, b.items.joinToString("، ") { it.arabic }, allId, baseRate)
                        } else {
                            c.speaker.speak(speakable.joinToString("، ") { it.say.ifBlank { it.arabic } }, allId, baseRate * 0.85f)
                        }
                    }
                }
            }
        }
        if (b.quran.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            ListenBar("", "${blockId}_q", b.quran)
        }
    }
}

@Composable
private fun ItemCell(it: CourseItem, cols: Int, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val arSize = when {
        cols >= 6 -> 24f
        cols == 5 -> 26f
        cols == 4 -> 28f
        cols == 3 -> 26f
        else -> 28f
    }
    val canPlay = !it.mute
    Column(
        modifier
            .clip(shape)
            .background(if (active) SulukColors.Gold.copy(alpha = 0.22f) else SulukColors.Emerald.copy(alpha = 0.75f))
            .border(1.dp, if (active) SulukColors.Gold else SulukColors.GoldDim.copy(alpha = 0.35f), shape)
            .then(if (canPlay) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(it.arabic, style = arabicStyle(1f, arSize), modifier = Modifier.fillMaxWidth())
        if (it.reading.isNotBlank()) {
            Text(it.reading, style = MaterialTheme.typography.labelLarge, color = SulukColors.GoldLight, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        if (it.note.isNotBlank()) {
            Text(it.note, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        if (it.hijo.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                it.hijo,
                style = MaterialTheme.typography.labelSmall,
                fontStyle = FontStyle.Italic,
                color = SulukColors.Gold.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (canPlay && cols <= 3) {
            Spacer(Modifier.height(2.dp))
            Icon(
                if (active) Icons.Filled.Stop else if (it.word.isNotBlank()) Icons.Filled.Mic else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                tint = if (active) SulukColors.Gold else SulukColors.GoldDim,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------
// Quiz

private data class Question(val prompt: CourseItem, val options: List<CourseItem>, val answer: Int)

private const val QUIZ_LEN = 10

private val letterPool: List<CourseItem> by lazy {
    CourseLessons.firstOrNull { it.id == "alphabet" }?.blocks?.firstOrNull()?.items.orEmpty()
}

/** Syllables and words with a reading, grouped by lesson so distractors come from the same level. */
private val readGroups: List<List<CourseItem>> by lazy {
    CourseLessons.filter { it.quiz && it.id != "alphabet" && it.id != "similar" }.map { l ->
        l.blocks.flatMap { it.items }.filter { i ->
            !i.mute && i.reading.isNotBlank() && '←' !in i.arabic && ' ' !in i.arabic.trim() && i.arabic.length <= 14 && hasLetters(i.arabic)
        }
    }.filter { it.size >= 4 }
}

private fun makeQuestion(mode: Int, rnd: Random): Question? {
    val group = if (mode == 0) letterPool else readGroups.randomOrNull(rnd) ?: return null
    if (group.size < 4) return null
    val answer = group.random(rnd)
    val others = group.filter { it.reading != answer.reading && it.arabic != answer.arabic }
        .distinctBy { if (mode == 2) it.arabic else it.reading }
        .shuffled(rnd).take(3)
    if (others.size < 3) return null
    val opts = (others + answer).shuffled(rnd)
    return Question(answer, opts, opts.indexOf(answer))
}

@Composable
fun CourseQuizScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val speaking by c.speaker.speaking.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf(0) }
    var round by rememberSaveable { mutableStateOf(0) }
    var qIndex by rememberSaveable { mutableStateOf(0) }
    var score by rememberSaveable { mutableStateOf(0) }
    var picked by rememberSaveable { mutableStateOf(-1) }
    val rnd = remember(mode, round) { Random(System.nanoTime()) }
    val questions = remember(mode, round) { List(QUIZ_LEN) { makeQuestion(mode, rnd) }.filterNotNull() }
    val q = questions.getOrNull(qIndex)
    val finished = qIndex >= questions.size && questions.isNotEmpty()

    fun restart(newMode: Int = mode) {
        c.speaker.stop()
        mode = newMode
        round++
        qIndex = 0
        score = 0
        picked = -1
    }

    fun hear(item: CourseItem, id: String, rate: Float) {
        if (item.word.isNotBlank()) c.speaker.playWord(item.word, item.say.ifBlank { item.arabic }, id, rate)
        else c.speaker.speak(item.say.ifBlank { item.arabic }, id, rate)
    }

    LaunchedEffect(mode, round, qIndex) {
        if (mode == 2 && q != null) hear(q.prompt, "quiz_q", extra.speechRate * 0.85f)
    }
    LaunchedEffect(finished) {
        if (finished) {
            val pct = score * 100 / questions.size
            if (pct > extra.quizBest) c.extra.update { it.copy(quizBest = pct) }
            c.feedback.complete()
        }
    }
    DisposableEffect(Unit) { onDispose { c.speaker.stop() } }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Санҷиш", onBack = { nav.popBackStack() })
        ChoiceChips(listOf(0, 1, 2), mode, { listOf("Ҳарфро шинос", "Бихон", "Гӯш кун")[it] }, { restart(it) })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (finished) {
                item {
                    val pct = score * 100 / questions.size
                    GoldCard(highlight = true) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SulukColors.GoldLight, modifier = Modifier.size(48.dp))
                            Text("$score / ${questions.size}", style = MaterialTheme.typography.displaySmall, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                            Text(
                                when {
                                    pct >= 90 -> "Офарин! Ба дарси навбатӣ гузаред."
                                    pct >= 60 -> "Хуб! Хатоҳоро як бори дигар такрор кунед."
                                    else -> "Дарсро боз як бор гӯш кунед ва такрор кунед — ҳатман мешавад."
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = SulukColors.Ivory,
                                textAlign = TextAlign.Center,
                            )
                            Text("Беҳтарин: ${maxOf(extra.quizBest, pct)}%", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { restart() },
                                    colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                                ) { Text("Боз як бор") }
                                OutlinedButton(onClick = { nav.popBackStack() }) { Text("Ба курс", color = SulukColors.GoldLight) }
                            }
                        }
                    }
                }
            } else if (q == null) {
                item { EmptyState("Савол сохта нашуд") }
            } else {
                item {
                    LinearProgressIndicator(
                        progress = { qIndex.toFloat() / questions.size },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = SulukColors.Gold,
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Саволи ${qIndex + 1} аз ${questions.size} · дуруст: $score", style = MaterialTheme.typography.labelLarge, color = SulukColors.Muted)
                }
                item {
                    GoldCard(highlight = true) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            when (mode) {
                                0 -> {
                                    Text("Ин кадом ҳарф аст?", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                                    Text(q.prompt.arabic, style = arabicStyle(1f, 64f))
                                }
                                1 -> {
                                    Text("Чӣ тавр хонда мешавад?", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                                    Text(q.prompt.arabic, style = arabicStyle(1f, 48f))
                                }
                                else -> {
                                    Text("Гӯш кунед ва интихоб кунед", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                                    Spacer(Modifier.height(10.dp))
                                    ListenPill(
                                        if (speaking == "quiz_q") Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                        "Боз гӯш кардан",
                                        active = speaking == "quiz_q",
                                    ) { hear(q.prompt, "quiz_q", extra.speechRate * 0.7f) }
                                    SpeechHint()
                                }
                            }
                        }
                    }
                }
                itemsIndexed(q.options, key = { i, o -> "${round}_${qIndex}_${i}_${o.arabic}" }) { i, o ->
                    val shape = RoundedCornerShape(16.dp)
                    val state = when {
                        picked < 0 -> 0
                        i == q.answer -> 1
                        i == picked -> 2
                        else -> 0
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(
                                when (state) {
                                    1 -> SulukColors.Jade.copy(alpha = 0.22f)
                                    2 -> SulukColors.Ruby.copy(alpha = 0.22f)
                                    else -> SulukColors.Emerald.copy(alpha = 0.8f)
                                },
                            )
                            .border(1.dp, if (state == 1) SulukColors.Jade else if (state == 2) SulukColors.Ruby else SulukColors.GoldDim.copy(alpha = 0.4f), shape)
                            .clickable(enabled = picked < 0) {
                                picked = i
                                if (i == q.answer) {
                                    score++
                                    c.feedback.tick(soft = true)
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (mode == 2) {
                            Text(o.arabic, style = arabicStyle(1f, 32f), modifier = Modifier.weight(1f))
                        } else {
                            Text(o.reading, style = MaterialTheme.typography.titleLarge, color = SulukColors.Ivory, modifier = Modifier.weight(1f))
                        }
                        if (state == 1) Icon(Icons.Filled.Check, contentDescription = "Дуруст", tint = SulukColors.Jade)
                        if (state == 2) Icon(Icons.Filled.Close, contentDescription = "Нодуруст", tint = SulukColors.Ruby)
                    }
                }
                if (picked >= 0) {
                    item {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${q.prompt.arabic} — ${q.prompt.reading}" + if (q.prompt.note.isNotBlank()) " (${q.prompt.note})" else "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = SulukColors.GoldLight,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { hear(q.prompt, "quiz_a", extra.speechRate) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = SulukColors.GoldLight)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Гӯш кардан", color = SulukColors.GoldLight)
                                }
                                Button(
                                    onClick = {
                                        picked = -1
                                        qIndex++
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                                ) {
                                    Text(if (qIndex + 1 < questions.size) "Навбатӣ" else "Натиҷа")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
