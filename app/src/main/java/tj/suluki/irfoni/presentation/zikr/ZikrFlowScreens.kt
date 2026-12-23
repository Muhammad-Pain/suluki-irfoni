package tj.suluki.irfoni.presentation.zikr

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tj.suluki.irfoni.data.content.FlowStep
import tj.suluki.irfoni.data.content.QoriClips
import tj.suluki.irfoni.data.content.ZikrFlows
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.presentation.components.ArabicText
import tj.suluki.irfoni.presentation.components.AutoBeadBar
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.ListenBar
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.components.quranGlobals
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.prayers.BigCounter
import tj.suluki.irfoni.presentation.theme.SulukColors

private data class Resolved(val step: FlowStep, val arabic: String, val reading: String, val meaning: String, val source: String, val listenId: String)

private suspend fun resolve(c: AppContainer, s: FlowStep, index: Int): Resolved {
    if (s.item.isNotBlank()) {
        val p = c.contentRepository.prayer(s.item)
        if (p != null) return Resolved(s, s.arabic.ifBlank { p.arabic }, s.reading.ifBlank { p.reading }, s.meaning.ifBlank { p.meaning }, s.note.ifBlank { p.origin }, p.id)
    }
    if (s.quran.isNotBlank()) {
        val globals = quranGlobals(s.quran, c.quran).toSet()
        val ar = StringBuilder()
        val rd = StringBuilder()
        val mn = StringBuilder()
        val surahs = s.quran.split(',').mapNotNull { it.trim().substringBefore(':').substringBefore('-').toIntOrNull() }.distinct()
        for (sn in surahs) {
            c.quran.surah(sn).filter { it.global in globals }.forEach { a ->
                if (ar.isNotEmpty()) { ar.append(" ۝ "); rd.append(" "); mn.append(" ") }
                ar.append(a.arabic); rd.append(a.reading); mn.append(a.meaning)
            }
        }
        val title = if (s.quran.contains(':') || surahs.firstOrNull() == 1 || surahs.firstOrNull() == 9) "" else c.quran.info(surahs.firstOrNull() ?: 1)?.let { "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ ۝ " }.orEmpty()
        return Resolved(s, title + ar.toString(), rd.toString(), mn.toString(), s.note.ifBlank { "Қуръон, ${s.quran}" }, "flow_q_$index")
    }
    return Resolved(s, s.arabic, s.reading, s.meaning, s.note, "flow_s_$index")
}

@Composable
fun ZikrFlowsScreen(nav: NavHostController) {
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Силсилаи зикрҳо", onBack = { nav.popBackStack() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "Зикрҳо паси ҳам меоянд: вақте ки 33 тамом шуд, худ ба зикри навбатӣ мегузарад. Тугмаи «Худкор»-ро пахш кунед — телефон бо садои донаи тасбеҳ (борон, об, шиша, чӯб) мешуморад ва Ояткурсиву сураҳоро қорӣ мехонад; шумо танҳо дил ба зикр медиҳед.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
            items(ZikrFlows, key = { it.id }) { f ->
                GoldCard(onClick = { nav.navigate(Routes.zikrFlow(f.id)) }, highlight = f.id == "after_prayer") {
                    Text(f.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                    Text(f.subtitle, style = MaterialTheme.typography.bodySmall, color = SulukColors.Ivory)
                    Text("${f.steps.size} қадам · ${f.steps.sumOf { it.count }} зикр", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                }
            }
        }
    }
}

@Composable
fun ZikrFlowScreen(nav: NavHostController, id: String) {
    val c = LocalAppContainer.current
    val flow = ZikrFlows.firstOrNull { it.id == id }
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val steps by produceState<List<Resolved>?>(null, id) {
        value = flow?.steps?.mapIndexed { i, s -> resolve(c, s, i) }
    }
    var stepIndex by rememberSaveable(id) { mutableIntStateOf(0) }
    var count by rememberSaveable(id) { mutableIntStateOf(0) }
    var auto by remember { mutableStateOf(false) }
    var finished by rememberSaveable(id) { mutableStateOf(false) }
    var advancing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            c.quranAudio.stop()
            c.speaker.stop()
            c.speaker.quranOwner.value = null
        }
    }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar(flow?.title ?: "Зикр", onBack = { nav.popBackStack() })
        val list = steps
        if (flow == null || list == null) {
            EmptyState("Бор мешавад…")
            return@Column
        }

        fun advance() {
            if (advancing) return
            advancing = true
            scope.launch {
                c.feedback.stepDone()
                delay(900)
                if (stepIndex >= list.lastIndex) {
                    finished = true
                    auto = false
                    c.feedback.complete()
                } else {
                    stepIndex++
                    count = 0
                }
                advancing = false
            }
        }

        // Automatic run: counts beads at the chosen tempo, lets the qori read Quran steps.
        LaunchedEffect(auto, stepIndex, finished) {
            if (!auto || finished) return@LaunchedEffect
            val st = list.getOrNull(stepIndex) ?: return@LaunchedEffect
            val target = st.step.count
            if (st.step.quran.isNotBlank()) {
                while (isActive && count < target) {
                    val globals = quranGlobals(st.step.quran, c.quran)
                    c.speaker.stop()
                    c.speaker.quranOwner.value = st.listenId
                    c.quranAudio.play(extra.learnReciter, globals, 0, 1)
                    delay(700)
                    while (isActive) {
                        val s = c.quranAudio.state.value
                        if (!s.isPlaying && !s.loading) break
                        delay(250)
                    }
                    if (c.quranAudio.state.value.error != null) {
                        error = "Қорӣ садо надод (интернет нест?). Хонда, даврро бо ламс шуморед."
                        auto = false
                        return@LaunchedEffect
                    }
                    count++
                    c.feedback.tick(soft = true)
                    delay(500)
                }
            } else if (target == 1) {
                val clips = QoriClips[st.listenId]
                if (!clips.isNullOrBlank()) {
                    c.speaker.playWord(clips, st.arabic, "flow~qori", extra.speechRate)
                    delay(500)
                    while (isActive && c.speaker.speaking.value == "flow~qori") delay(200)
                    delay(600)
                } else {
                    delay((st.arabic.split(' ').size * 700L).coerceIn(3000L, 25000L))
                }
                count = 1
            } else {
                while (isActive && count < target) {
                    delay(extra.autoMs.toLong().coerceAtLeast(300L))
                    count++
                    c.feedback.tick(soft = true)
                }
            }
            if (count >= target) advance()
        }

        val doneBefore = list.take(stepIndex).sumOf { it.step.count }
        val total = list.sumOf { it.step.count }
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (finished) "Тамом шуд" else "Қадами ${stepIndex + 1} аз ${list.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = SulukColors.Gold,
                    modifier = Modifier.weight(1f),
                )
                Text("${if (finished) total else doneBefore + count} / $total", style = MaterialTheme.typography.labelLarge, color = SulukColors.GoldLight)
            }
            LinearProgressIndicator(
                progress = { if (finished) 1f else (doneBefore + count).toFloat() / total.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = SulukColors.Jade,
                trackColor = Color.White.copy(alpha = 0.08f),
            )
        }

        if (finished) {
            Column(Modifier.weight(1f).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("تَقَبَّلَ اللّٰهُ", style = tj.suluki.irfoni.presentation.theme.arabicStyle(1f, 40f))
                Text("Аллоҳ қабул кунад!", style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("«Ёди Аллоҳ бузургтар аст» (Анкабут, 45).", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { finished = false; stepIndex = 0; count = 0 },
                    colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                ) { Text("Аз нав") }
            }
            return@Column
        }

        val st = list[stepIndex]
        AnimatedContent(
            targetState = stepIndex,
            transitionSpec = { (slideInVertically { it / 4 } + fadeIn()) togetherWith fadeOut() },
            label = "flowStep",
            modifier = Modifier.weight(1f),
        ) { i ->
            val s = list[i]
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
                GoldCard(highlight = true) {
                    Text(
                        s.step.title + if (s.step.count > 1) " × ${s.step.count}" else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = SulukColors.GoldLight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    ArabicText(s.arabic, scale = 1f, size = if (s.arabic.length > 160) 21f else 27f)
                    if (s.reading.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(s.reading, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(6.dp))
                    ListenBar(s.arabic, s.listenId, s.step.quran)
                }
                Spacer(Modifier.height(8.dp))
                Text(s.meaning, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                if (s.source.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(s.source, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SulukColors.Ruby, modifier = Modifier.padding(horizontal = 16.dp)) }
        list.getOrNull(stepIndex + 1)?.let { n ->
            Text(
                "Навбатӣ: ${n.step.title}" + if (n.step.count > 1) " × ${n.step.count}" else "",
                style = MaterialTheme.typography.labelMedium,
                color = SulukColors.Muted,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                textAlign = TextAlign.Center,
            )
        }
        AutoBeadBar(running = auto, onToggle = { error = null; auto = !auto; if (!auto) { c.quranAudio.stop(); c.speaker.stop() } })
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = { if (count > 0) count-- }) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Як қадам ақиб", tint = SulukColors.GoldLight) }
                IconButton(onClick = { auto = false; finished = false; stepIndex = 0; count = 0 }) { Icon(Icons.Filled.Refresh, contentDescription = "Аз нав", tint = SulukColors.Muted) }
            }
            BigCounter(
                count = count,
                target = st.step.count,
                label = if (st.step.count == 1) "хондам — ламс" else "ламс кунед",
            ) {
                if (advancing || count >= st.step.count) return@BigCounter
                count++
                c.feedback.tick()
                if (count >= st.step.count) advance()
            }
            IconButton(onClick = { auto = false; count = st.step.count; advance() }) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Қадами навбатӣ", tint = SulukColors.GoldLight)
            }
        }
    }
}
