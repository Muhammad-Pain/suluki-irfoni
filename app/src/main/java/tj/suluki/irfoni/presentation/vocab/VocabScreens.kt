package tj.suluki.irfoni.presentation.vocab

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import tj.suluki.irfoni.data.vocab.VocabData
import tj.suluki.irfoni.data.vocab.VocabProgress
import tj.suluki.irfoni.data.vocab.VocabWord
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.ProgressRing
import tj.suluki.irfoni.presentation.components.SearchField
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.components.sulukChipColors
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle
import tj.suluki.irfoni.presentation.zikr.foldTj
import java.time.LocalDate
import kotlin.random.Random

private fun coveragePercent(words: List<VocabWord>, p: VocabProgress, total: Int): Float {
    var sum = 0
    words.forEach { if (p.known(it.id)) sum += it.count }
    return sum * 100f / total.coerceAtLeast(1)
}

private fun milestones(words: List<VocabWord>): List<Pair<Int, Int>> =
    listOf(50, 60, 70, 80, 85, 90).mapNotNull { pct -> words.firstOrNull { it.coverage >= pct }?.let { pct to it.id } }

@Composable
private fun rememberWords(): List<VocabWord>? {
    val c = LocalAppContainer.current
    val words by produceState<List<VocabWord>?>(null) { value = c.vocabData.words() }
    return words
}

@Composable
private fun playWord(w: VocabWord): () -> Unit {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    return { c.speaker.playWords(listOf(w.audioKey), w.lemma, "v_${w.id}", extra.speechRate) }
}

/** Start page of the Quran vocabulary course: streak, daily goal, coverage, the path of units. */
@Composable
fun VocabHomeScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val p by c.vocab.state.collectAsStateWithLifecycle()
    val words = rememberWords()
    var showWhy by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { c.vocab.refreshDay() }
    val today = LocalDate.now().toEpochDay()

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Калимаҳои Қуръон", onBack = { nav.popBackStack() })
        if (words == null) {
            EmptyState("Бор мешавад…")
            return@Column
        }
        val total = c.vocabData.totalWords
        val cov = coveragePercent(words, p, total)
        val due = p.dueIds(today).size
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                GoldCard(highlight = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                            val goalFrac by animateFloatAsState(p.newToday.toFloat() / p.dailyGoal.coerceAtLeast(1), tween(800), label = "goal")
                            ProgressRing(goalFrac.coerceAtMost(1f), Modifier.fillMaxSize(), stroke = 7.dp, color = SulukColors.Jade)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${p.newToday}/${p.dailyGoal}", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, fontWeight = FontWeight.Bold)
                                Text("имрӯз", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFF9D3C))
                                Text(" ${p.streak} рӯз пай дар пай", style = MaterialTheme.typography.titleSmall, color = SulukColors.Ivory)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = SulukColors.GoldLight, modifier = Modifier.size(20.dp))
                                Text(" ${p.xp} хол · ${p.learnedCount} калима", style = MaterialTheme.typography.bodyMedium, color = SulukColors.GoldLight)
                            }
                            if (p.bestStreak > p.streak) Text("Беҳтарин силсила: ${p.bestStreak} рӯз", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Шумо ${"%.1f".format(cov)}% калимаҳои Қуръонро медонед",
                        style = MaterialTheme.typography.titleMedium,
                        color = SulukColors.GoldLight,
                    )
                    Spacer(Modifier.height(6.dp))
                    val covAnim by animateFloatAsState(cov / 100f, tween(1000), label = "cov")
                    LinearProgressIndicator(
                        progress = { covAnim },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                        color = SulukColors.Gold,
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        milestones(words).forEach { (pct, n) ->
                            val reached = cov >= pct
                            Text(
                                "$n калима = $pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reached) SulukColors.Jade else SulukColors.Muted,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { nav.navigate(Routes.vocabSession(0)) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Filled.School, contentDescription = null)
                        Text(
                            when {
                                p.newToday >= p.dailyGoal && due == 0 -> "  Ҳадафи имрӯз иҷро шуд — боз 5 калима"
                                due > 0 -> "  Дарси имрӯз · такрор $due"
                                else -> "  Дарси имрӯз"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (due > 0) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = { nav.navigate(Routes.vocabSession(1)) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = SulukColors.GoldLight)
                            Text("  Танҳо такрор ($due)", color = SulukColors.GoldLight)
                        }
                    }
                }
            }
            item {
                Text("Ҳадафи ҳаррӯза — калимаҳои нав дар як рӯз", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 15, 20, 30).forEach { n ->
                        FilterChip(selected = p.dailyGoal == n, onClick = { c.vocab.setDailyGoal(n) }, label = { Text("$n") }, colors = sulukChipColors())
                    }
                }
            }
            item {
                GoldCard(onClick = { showWhy = !showWhy }, padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SulukColors.GoldLight)
                        Text("  Чаро маҳз ин калимаҳо?", style = MaterialTheme.typography.titleSmall, color = SulukColors.Ivory, modifier = Modifier.weight(1f))
                        Text(if (showWhy) "▲" else "▼", color = SulukColors.Gold)
                    }
                    if (showWhy) {
                        val ms = milestones(words).toMap()
                        Text(
                            "Қуръон ${"%,d".format(total).replace(',', ' ')} калима дорад, вале онҳо аз ҳамагӣ тақрибан 4 800 калимаи асосӣ (решаи луғавӣ) сохта шудаанд ва баъзеашон садҳо бор такрор мешаванд. " +
                                "Мо ҳар калимаро дар тамоми Қуръон шумурдем (бо маълумоти «Quranic Arabic Corpus»):\n\n" +
                                "• ${ms[50] ?: 64} калимаи серистеъмол — нисфи (50%) Қуръон;\n" +
                                "• ${ms[70] ?: 239} калима — 70%;\n" +
                                "• ${ms[80] ?: 467} калима — 80%;\n" +
                                "• ${ms[90] ?: 1095} калима — 90% калимаҳои Қуръон.\n\n" +
                                "Яъне бо омӯхтани тақрибан 470 калима шумо маънои 8 калима аз ҳар 10 калимаи Қуръонро мешиносед. Пешояндҳо (ва, фа, би, ли, ал) ва ҷонишинҳои пайваст (-ҳу, -ҳум, -кум…) дар бахши «Пораҳои хурд» омӯхта мешаванд.\n\n" +
                                "Тартиб: ҳар рӯз чанд калимаи нав, сипас такрор бо фосилаҳои 1, 2, 4, 7, 15, 30 ва 60 рӯз (такрори фосилавӣ) — калима дар хотири дарозмуддат мемонад.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SulukColors.Ivory,
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldCard(Modifier.weight(1f), padding = 12.dp, onClick = { nav.navigate(Routes.VOCAB_PIECES) }) {
                        Icon(Icons.Filled.Extension, contentDescription = null, tint = SulukColors.GoldLight)
                        Text("Пораҳои хурд", style = MaterialTheme.typography.titleSmall, color = SulukColors.Ivory)
                        Text("ва-, би-, ал-, -ҳум…", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                    }
                    GoldCard(Modifier.weight(1f), padding = 12.dp, onClick = { nav.navigate(Routes.vocabList(0)) }) {
                        Icon(Icons.Filled.AutoStories, contentDescription = null, tint = SulukColors.GoldLight)
                        Text("Ҳамаи калимаҳо", style = MaterialTheme.typography.titleSmall, color = SulukColors.Ivory)
                        Text("${words.size} калима, ҷустуҷӯ", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                    }
                }
            }
            item { SectionTitle("Роҳи омӯзиш") }
            val units = (words.size + VocabData.UNIT - 1) / VocabData.UNIT
            items((1..units).toList(), key = { "u$it" }) { u ->
                val list = words.subList((u - 1) * VocabData.UNIT, minOf(u * VocabData.UNIT, words.size))
                val known = list.count { p.known(it.id) }
                val prevDone = u == 1 || words.subList((u - 2) * VocabData.UNIT, (u - 1) * VocabData.UNIT).count { p.known(it.id) } >= VocabData.UNIT / 2
                UnitRow(u, list, known, prevDone) { nav.navigate(Routes.vocabList(u)) }
            }
            item {
                Text(
                    "Маълумот: басомади калимаҳо — Quranic Arabic Corpus (corpus.quran.com); маъноҳои калима ба калима — SAKINA DevGroup «Quran word by word — Tajik»; овози калимаҳо — қории Quran.com.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SulukColors.Muted,
                )
            }
        }
    }
}

@Composable
private fun UnitRow(u: Int, list: List<VocabWord>, known: Int, open: Boolean, onClick: () -> Unit) {
    val done = known == list.size
    val offsetLeft = u % 2 == 0
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (offsetLeft) Spacer(Modifier.width(36.dp))
        Box(
            Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    when {
                        done -> Brush.radialGradient(listOf(SulukColors.GoldLight, SulukColors.Gold))
                        open -> Brush.radialGradient(listOf(SulukColors.EmeraldLight, SulukColors.Emerald))
                        else -> Brush.radialGradient(listOf(SulukColors.EmeraldMid, SulukColors.EmeraldDeep))
                    }
                )
                .border(2.dp, if (open) SulukColors.Gold else SulukColors.GoldDim, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (!open && known == 0) Icon(Icons.Filled.Lock, contentDescription = null, tint = SulukColors.Muted, modifier = Modifier.size(20.dp))
            else Text("$u", style = MaterialTheme.typography.titleMedium, color = if (done) SulukColors.EmeraldNight else SulukColors.Ivory, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).clickable(onClick = onClick)) {
            Text(
                list.take(4).joinToString("  ") { it.lemma },
                style = arabicStyle(1f, 17f).copy(textAlign = TextAlign.Start),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Калимаҳои ${list.first().id}–${list.last().id} · то ${"%.0f".format(list.last().coverage)}% Қуръон",
                style = MaterialTheme.typography.labelSmall,
                color = SulukColors.Muted,
            )
            LinearProgressIndicator(
                progress = { known.toFloat() / list.size },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                color = if (done) SulukColors.Gold else SulukColors.Jade,
                trackColor = Color.White.copy(alpha = 0.07f),
            )
        }
    }
}

// --- Session ----------------------------------------------------------------------------

private enum class QType { AR_TJ, TJ_AR, LISTEN }

private sealed interface Step {
    data class Intro(val w: VocabWord) : Step
    data class Quiz(val w: VocabWord, val type: QType, val options: List<VocabWord>, val isNew: Boolean, val retry: Boolean = false) : Step
}

private fun options(w: VocabWord, all: List<VocabWord>, rnd: Random): List<VocabWord> {
    val near = all.filter { it.id != w.id && it.pos == w.pos && kotlin.math.abs(it.id - w.id) <= 80 && it.meaning != w.meaning && it.lemma != w.lemma }
    val pool = if (near.size >= 3) near else all.filter { it.id != w.id && it.meaning != w.meaning }
    val picks = pool.shuffled(rnd).distinctBy { it.meaning }.take(3)
    return (picks + w).shuffled(rnd)
}

/** mode 0 = reviews then new words, 1 = reviews only, 2 = new words only. */
@Composable
fun VocabSessionScreen(nav: NavHostController, mode: Int) {
    val c = LocalAppContainer.current
    val words = rememberWords()
    Column(Modifier.fillMaxSize()) {
        if (words == null) {
            SulukTopBar("Дарс", onBack = { nav.popBackStack() })
            EmptyState("Бор мешавад…")
            return@Column
        }
        val steps = remember(words) {
            val p = c.vocab.state.value
            val rnd = Random(System.currentTimeMillis())
            val today = LocalDate.now().toEpochDay()
            val byId = words.associateBy { it.id }
            val due = if (mode == 2) emptyList() else p.dueIds(today).take(20).mapNotNull { byId[it] }
            val newCount = when {
                mode == 1 -> 0
                mode == 2 -> 5
                else -> {
                    val left = (p.dailyGoal - p.newToday).coerceAtLeast(0)
                    if (left == 0 && due.isEmpty()) 5 else minOf(left, 5)
                }
            }
            val fresh = words.filter { !p.known(it.id) }.take(newCount)
            val list = ArrayList<Step>()
            fresh.forEach { list.add(Step.Intro(it)) }
            val quiz = ArrayList<Step.Quiz>()
            fresh.forEach { w ->
                quiz.add(Step.Quiz(w, QType.AR_TJ, options(w, words, rnd), true))
                quiz.add(Step.Quiz(w, if (rnd.nextBoolean()) QType.LISTEN else QType.TJ_AR, options(w, words, rnd), true))
            }
            due.forEach { w -> quiz.add(Step.Quiz(w, QType.entries[rnd.nextInt(3)], options(w, words, rnd), false)) }
            list.addAll(quiz.shuffled(rnd))
            mutableStateListOf<Step>().also { it.addAll(list) }
        }
        var index by rememberSaveable { mutableIntStateOf(0) }
        var correct by rememberSaveable { mutableIntStateOf(0) }
        var answered by rememberSaveable { mutableIntStateOf(0) }
        var xp by rememberSaveable { mutableIntStateOf(0) }

        SulukTopBar("Дарси калимаҳо", onBack = { nav.popBackStack() })
        if (steps.isEmpty()) {
            GoldCard(Modifier.padding(16.dp), highlight = true) {
                Text("Имрӯз такрор нест ва ҳамаи калимаҳо омӯхта шудаанд, ё ҳадафи рӯз иҷро шуд.", color = SulukColors.Ivory)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { nav.popBackStack() }, colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight)) { Text("Бозгашт") }
            }
            return@Column
        }
        LinearProgressIndicator(
            progress = { index.toFloat() / steps.size },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = SulukColors.Jade,
            trackColor = Color.White.copy(alpha = 0.08f),
        )
        if (index >= steps.size) {
            SessionDone(correct, answered, xp, onAgain = { nav.popBackStack(); nav.navigate(Routes.vocabSession(mode)) }, onBack = { nav.popBackStack() })
            return@Column
        }
        AnimatedContent(
            targetState = index,
            transitionSpec = { (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut() },
            label = "step",
            modifier = Modifier.weight(1f),
        ) { i ->
            when (val s = steps.getOrNull(i)) {
                is Step.Intro -> IntroCard(s.w) {
                    c.vocab.learned(s.w.id)
                    xp += 5
                    index++
                }
                is Step.Quiz -> QuizCard(s, onResult = { ok ->
                    answered++
                    if (ok) {
                        correct++
                        xp += 10
                        c.feedback.stepDone()
                    }
                    if (!s.retry) {
                        if (s.isNew) c.vocab.addXp(if (ok) 10 else 1) else c.vocab.answer(s.w.id, ok)
                    }
                    if (!ok && !s.retry) steps.add(s.copy(retry = true))
                }, onNext = { index++ })
                null -> Unit
            }
        }
    }
}

@Composable
private fun IntroCard(w: VocabWord, onNext: () -> Unit) {
    val play = playWord(w)
    LaunchedEffect(w.id) { play() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Калимаи нав · №${w.id}", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
        Spacer(Modifier.height(12.dp))
        GoldCard(Modifier.fillMaxWidth(), highlight = true, onClick = play) {
            Text(w.lemma, style = arabicStyle(1f, 48f), modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Гӯш кардан", tint = SulukColors.GoldLight)
                Text("  қорӣ мехонад", style = MaterialTheme.typography.labelMedium, color = SulukColors.GoldLight)
            }
            Spacer(Modifier.height(10.dp))
            Text(w.meaning, style = MaterialTheme.typography.headlineSmall, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), fontWeight = FontWeight.Bold)
            if (w.alts.isNotBlank()) Text("ҳамчунин: ${w.alts}", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(10.dp))
        GoldCard(Modifier.fillMaxWidth(), padding = 12.dp) {
            Text("Дар Қуръон ${w.count} бор омадааст · ${w.posTitle}" + if (w.root.isNotBlank()) " · реша: ${w.root}" else "", style = MaterialTheme.typography.bodySmall, color = SulukColors.GoldLight)
            Spacer(Modifier.height(6.dp))
            Text(w.exArabic, style = arabicStyle(1f, 26f), modifier = Modifier.fillMaxWidth())
            Text("«${w.exMeaning}» — ${w.surah}:${w.ayah}", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
            shape = RoundedCornerShape(16.dp),
        ) { Text("Фаҳмидам", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun QuizCard(s: Step.Quiz, onResult: (Boolean) -> Unit, onNext: () -> Unit) {
    val play = playWord(s.w)
    var chosen by remember(s) { mutableStateOf<Int?>(null) }
    LaunchedEffect(s) { if (s.type != QType.TJ_AR) play() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(
            when (s.type) {
                QType.AR_TJ -> "Маънои ин калима чист?"
                QType.TJ_AR -> "Кадом калима чунин маъно дорад?"
                QType.LISTEN -> "Гӯш кунед ва маъноро интихоб кунед"
            } + if (s.retry) " (такрор)" else "",
            style = MaterialTheme.typography.titleMedium,
            color = SulukColors.GoldLight,
        )
        Spacer(Modifier.height(12.dp))
        GoldCard(Modifier.fillMaxWidth(), highlight = true, onClick = if (s.type != QType.TJ_AR) play else null) {
            when (s.type) {
                QType.AR_TJ -> Text(s.w.lemma, style = arabicStyle(1f, 46f), modifier = Modifier.fillMaxWidth())
                QType.TJ_AR -> Text(s.w.meaning, style = MaterialTheme.typography.headlineSmall, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                QType.LISTEN -> Box(Modifier.fillMaxWidth().height(70.dp), contentAlignment = Alignment.Center) {
                    if (chosen == null) Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Гӯш кардан", tint = SulukColors.GoldLight, modifier = Modifier.size(54.dp))
                    else Text(s.w.lemma, style = arabicStyle(1f, 40f), modifier = Modifier.fillMaxWidth())
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        s.options.forEachIndexed { i, o ->
            val isAnswer = o.id == s.w.id
            val bg = when {
                chosen == null -> Color.White.copy(alpha = 0.05f)
                isAnswer -> SulukColors.Jade.copy(alpha = 0.25f)
                chosen == i -> SulukColors.Ruby.copy(alpha = 0.25f)
                else -> Color.White.copy(alpha = 0.03f)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .border(1.dp, if (chosen != null && isAnswer) SulukColors.Jade else SulukColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .clickable(enabled = chosen == null) {
                        chosen = i
                        onResult(isAnswer)
                        if (s.type == QType.TJ_AR) play()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (s.type == QType.TJ_AR) Text(o.lemma, style = arabicStyle(1f, 28f), modifier = Modifier.weight(1f))
                else Text(o.meaning, style = MaterialTheme.typography.bodyLarge, color = SulukColors.Ivory, modifier = Modifier.weight(1f))
                if (chosen != null && isAnswer) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SulukColors.Jade)
                if (chosen == i && !isAnswer) Icon(Icons.Filled.Close, contentDescription = null, tint = SulukColors.Ruby)
            }
        }
        if (chosen != null) {
            val ok = s.options.getOrNull(chosen ?: -1)?.id == s.w.id
            Spacer(Modifier.height(10.dp))
            Text(
                if (ok) "Офарин! Дуруст." else "Ҷавоби дуруст: ${s.w.lemma} — ${s.w.meaning}. Ин калима боз пурсида мешавад.",
                style = MaterialTheme.typography.titleSmall,
                color = if (ok) SulukColors.Jade else SulukColors.Ruby,
            )
            Text("Мисол: ${s.w.exArabic} — «${s.w.exMeaning}» (${s.w.surah}:${s.w.ayah})", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (ok) SulukColors.Jade else SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Идома", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun SessionDone(correct: Int, answered: Int, xp: Int, onAgain: () -> Unit, onBack: () -> Unit) {
    val c = LocalAppContainer.current
    val p by c.vocab.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { c.feedback.complete() }
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(30.dp))
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SulukColors.GoldLight, modifier = Modifier.size(90.dp))
        Text("Дарс тамом шуд!", style = MaterialTheme.typography.headlineMedium, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        val acc = if (answered == 0) 100 else correct * 100 / answered
        Text("Ҷавобҳои дуруст: $correct аз $answered ($acc%)", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
        Text("+$xp хол · ҳамагӣ ${p.xp}", style = MaterialTheme.typography.titleMedium, color = SulukColors.Gold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFF9D3C))
            Text(" ${p.streak} рӯз пай дар пай", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "«Беҳтарини шумо касест, ки Қуръонро омӯзад ва ба дигарон омӯзонад» (Бухорӣ, 5027).",
            style = MaterialTheme.typography.bodyMedium,
            color = SulukColors.Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onAgain, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight), shape = RoundedCornerShape(16.dp)) {
            Text("Боз як дарс", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Бозгашт", color = SulukColors.GoldLight) }
    }
}

// --- Lists and word page ----------------------------------------------------------------

@Composable
fun VocabListScreen(nav: NavHostController, unit: Int) {
    val c = LocalAppContainer.current
    val p by c.vocab.state.collectAsStateWithLifecycle()
    val words = rememberWords()
    var query by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(if (unit == 0) "Ҳамаи калимаҳо" else "Қадами $unit", onBack = { nav.popBackStack() })
        if (words == null) {
            EmptyState("Бор мешавад…")
            return@Column
        }
        if (unit == 0) SearchField(query, { query = it }, "Ҷустуҷӯ: маъно ё калимаи арабӣ…")
        val shown = remember(words, unit, query) {
            val base = if (unit == 0) words else words.filter { it.unit == unit }
            if (query.isBlank()) base else {
                val f = query.trim().foldTj()
                base.filter { it.meaning.foldTj().contains(f) || it.alts.foldTj().contains(f) || it.lemma.contains(query.trim()) }
            }
        }
        if (unit > 0) {
            Button(
                onClick = { nav.navigate(Routes.vocabSession(0)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
            ) { Text("Омӯхтан", fontWeight = FontWeight.Bold) }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(shown, key = { it.id }) { w ->
                val known = p.known(w.id)
                GoldCard(padding = 10.dp, onClick = { nav.navigate(Routes.vocabWord(w.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${w.id}", style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold, modifier = Modifier.width(38.dp))
                        Column(Modifier.weight(1f)) {
                            Text(w.meaning, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${w.count} бор · ${w.posTitle}", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                        }
                        Text(w.lemma, style = arabicStyle(1f, 24f).copy(textAlign = TextAlign.End), modifier = Modifier.width(110.dp), maxLines = 1)
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            if (known) Icons.Filled.CheckCircle else Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (known) SulukColors.Jade else SulukColors.GoldDim,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            if (shown.isEmpty()) item { EmptyState("Чизе ёфт нашуд") }
        }
    }
}

@Composable
fun VocabWordScreen(nav: NavHostController, id: Int) {
    val c = LocalAppContainer.current
    val p by c.vocab.state.collectAsStateWithLifecycle()
    val words = rememberWords()
    val w = words?.firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Калимаи №$id", onBack = { nav.popBackStack() })
        if (w == null) {
            EmptyState("Бор мешавад…")
            return@Column
        }
        val play = playWord(w)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            GoldCard(Modifier.fillMaxWidth(), highlight = true, onClick = play) {
                Text(w.lemma, style = arabicStyle(1f, 50f), modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Гӯш кардан", tint = SulukColors.GoldLight)
                    Text("  гӯш кардан", style = MaterialTheme.typography.labelMedium, color = SulukColors.GoldLight)
                }
                Text(w.meaning, style = MaterialTheme.typography.headlineSmall, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), fontWeight = FontWeight.Bold)
                if (w.alts.isNotBlank()) Text("Дар ҷойҳои дигар: ${w.alts}", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(10.dp))
            GoldCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                Text("Навъ: ${w.posTitle}" + if (w.root.isNotBlank()) " · реша: ${w.root}" else "", color = SulukColors.GoldLight)
                Text("Дар Қуръон ${w.count} бор. Ин калима бо ҳамаи калимаҳои пеш аз он ${"%.1f".format(w.coverage)}% Қуръонро фаро мегирад.", style = MaterialTheme.typography.bodySmall, color = SulukColors.Ivory)
                Spacer(Modifier.height(8.dp))
                Text(w.exArabic, style = arabicStyle(1f, 28f), modifier = Modifier.fillMaxWidth())
                Text("«${w.exMeaning}»", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { nav.navigate(Routes.surah(w.surah, w.ayah)) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Дар Қуръон кушодан (${w.surah}:${w.ayah})", color = SulukColors.GoldLight)
                }
            }
            Spacer(Modifier.height(10.dp))
            val st = p.states[w.id]
            Text(
                when {
                    st == null || st.box == 0 -> "Ҳанӯз омӯхта нашудааст."
                    else -> "Дар хотир: дараҷаи ${st.box} аз 7 · такрори навбатӣ: ${LocalDate.ofEpochDay(st.due)}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = SulukColors.Muted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { c.vocab.markKnown(w.id) }) { Text("Медонам", color = SulukColors.Jade) }
                OutlinedButton(onClick = { c.vocab.reset(w.id) }) { Text("Аз нав омӯзам", color = SulukColors.GoldLight) }
            }
        }
    }
}

private data class Piece(val arabic: String, val name: String, val meaning: String, val example: String, val exampleMeaning: String)

private val Pieces = listOf(
    Piece("وَ", "ва-", "ва (пайвандак); ҳамчунин қасам: «савганд ба…»", "وَٱلْعَصْرِ", "савганд ба аср"),
    Piece("فَ", "фа-", "пас, баъд аз он, бинобар ин", "فَصَلِّ", "пас намоз гузор"),
    Piece("بِ", "би-", "бо, ба василаи, дар", "بِسْمِ", "бо номи"),
    Piece("لِ / لَ", "ли- / ла-", "барои, аз они; ла- — ҳатман, албатта", "لِلَّهِ", "барои Аллоҳ"),
    Piece("كَ", "ка-", "монанди, мисли", "كَٱلْعِهْنِ", "монанди пашм"),
    Piece("ٱلْ", "ал-", "ҳарфи таъриф (муайянкунанда): «он…»", "ٱلْكِتَـٰبُ", "китоб (он китоб)"),
    Piece("سَ", "са-", "ба зудӣ (феъли оянда)", "سَيَعْلَمُونَ", "ба зудӣ хоҳанд донист"),
    Piece("أَ", "а-", "оё? (саволӣ)", "أَلَمْ", "оё на…?"),
    Piece("ـهُ / ـهِ", "-ҳу / -ҳи", "ӯ, вай (мард): «-аш»", "رَبُّهُۥ", "Парвардигораш"),
    Piece("ـهَا", "-ҳо", "вай (зан); он: «-аш»", "أَخْرَجَ مَآءَهَا", "обашро берун овард"),
    Piece("ـهُمْ", "-ҳум", "онҳо: «-ашон»", "رَبُّهُم", "Парвардигорашон"),
    Piece("ـهُنَّ", "-ҳунна", "онҳо (занон)", "عَلَيْهِنَّ", "бар онҳо (занон)"),
    Piece("ـكَ", "-ка", "ту (мард): «-ат»", "رَبُّكَ", "Парвардигорат"),
    Piece("ـكِ", "-ки", "ту (зан)", "رَبُّكِ", "Парвардигорат (ба зан)"),
    Piece("ـكُمْ", "-кум", "шумо: «-атон»", "رَبُّكُمْ", "Парвардигоратон"),
    Piece("ـنَا", "-но", "мо: «-амон»", "رَبَّنَا", "Парвардигоро моро"),
    Piece("ـِى / ـنِى", "-ӣ / -нӣ", "ман: «-ам»; «маро»", "رَبِّى", "Парвардигорам"),
    Piece("ـُونَ / ـِينَ", "-уна / -ина", "ҷамъи мардон: «-он, -ҳо»", "ٱلْمُؤْمِنُونَ", "мӯъминон"),
    Piece("ـَاتُ", "-оту", "ҷамъи занона ва чизҳо", "ٱلصَّـٰلِحَـٰتِ", "корҳои нек"),
    Piece("ـَانِ", "-они", "дугона (ду нафар/ду чиз)", "جَنَّتَانِ", "ду боғ"),
    Piece("ـةٌ / ـةً", "-тун", "аломати муаннас (зан ва баъзе чизҳо)", "رَحْمَةً", "раҳмате"),
    Piece("ـُوا۟", "-ӯ", "феъли ҷамъ: «…-анд»", "ءَامَنُوا۟", "имон оварданд"),
    Piece("يَـ / تَـ / نَـ / أَ", "йа- / та- / на- / а-", "аломати феъли ҳозира: ӯ / ту / мо / ман", "نَعْبُدُ", "ибодат мекунем"),
    Piece("لَا / مَا / لَمْ / لَن", "ло / мо / лам / лан", "инкор: не; лам — не (гузашта); лан — ҳаргиз не (оянда)", "لَمْ يَلِدْ", "назод"),
)

@Composable
fun VocabPiecesScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Пораҳои хурд", onBack = { nav.popBackStack() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "Дар арабӣ бисёр калимаҳои хурд ба калимаи асосӣ мечаспанд: дар пеш (ва-, би-, ал-) ё дар охир (-ҳум, -кум). Ин 24 пора дар ҳар саҳифаи Қуръон ҳастанд — бо донистани онҳо калимаҳои омӯхтаатонро дар ҳар шакл мешиносед.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
            items(Pieces) { pc ->
                GoldCard(padding = 12.dp, onClick = { c.speaker.speak(pc.example, "piece_${pc.name}", extra.speechRate) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(pc.name, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                            Text(pc.meaning, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                            Text("Мисол: «${pc.exampleMeaning}»", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(pc.arabic, style = arabicStyle(1f, 26f).copy(textAlign = TextAlign.End), fontSize = 26.sp)
                            Text(pc.example, style = arabicStyle(1f, 20f).copy(textAlign = TextAlign.End))
                        }
                    }
                }
            }
        }
    }
}
