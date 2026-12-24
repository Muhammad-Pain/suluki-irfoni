package tj.suluki.irfoni.presentation.tasbih

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import tj.suluki.irfoni.presentation.practice.rememberPracticeState
import tj.suluki.irfoni.presentation.practice.StepBars
import tj.suluki.irfoni.presentation.components.sulukChipColors
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import tj.suluki.irfoni.presentation.components.AutoBeadBar
import tj.suluki.irfoni.domain.model.Latifa
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.components.ProgressRing
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.components.TariqaSwitcher
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle

@Composable
fun TasbihScreen(nav: NavHostController, tariqa: Tariqa?, lesson: Int, mode: Int) {
    val container = LocalAppContainer.current
    val vm: TasbihViewModel = viewModel(key = "tasbih_${tariqa?.name}_${lesson}_$mode") {
        TasbihViewModel(container, tariqa, lesson, mode)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    var beadId by remember { mutableLongStateOf(0L) }
    val extra by container.extra.state.collectAsStateWithLifecycle()
    var timerEnd by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf<TasbihEvent.Completed?>(null) }
    var selectedLatifa by remember { mutableStateOf<Latifa?>(Latifa.QALB) }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(vm) {
        vm.events.collect { e ->
            when (e) {
                is TasbihEvent.StrikeEvent -> beadId = e.id
                is TasbihEvent.Completed -> completed = e
            }
        }
    }

    val view = LocalView.current
    DisposableEffect(state.settings.keepScreenOn) {
        view.keepScreenOn = state.settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    val breathTransition = rememberInfiniteTransition(label = "breath")
    val breath = breathTransition.animateFloat(
        initialValue = 0f,
        targetValue = BREATH_TOTAL_MS.toFloat(),
        animationSpec = infiniteRepeatable(tween(BREATH_TOTAL_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "breathMs",
    )
    val breathPhase by remember {
        derivedStateOf {
            val ms = breath.value
            when {
                ms < BREATH_IN_MS -> "Нафас гиред" to (BREATH_IN_MS - ms).toInt() / 1000 + 1
                ms < BREATH_IN_MS + BREATH_HOLD_MS -> "Нафасро дар дил нигоҳ доред" to (BREATH_IN_MS + BREATH_HOLD_MS - ms).toInt() / 1000 + 1
                else -> "Нафас бароред" to (BREATH_TOTAL_MS - ms).toInt() / 1000 + 1
            }
        }
    }

    val ls = state.lessonState
    val learn = ls?.lesson?.let { rememberPracticeState(it) }
    val done = if (ls == null) 0f else (state.count.toFloat() / ls.lesson.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(
            title = "Зикр ва муроқиба",
            onBack = { nav.popBackStack() },
            actions = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(Icons.Filled.AutoStories, contentDescription = "Интихоби сабақ", tint = SulukColors.Gold)
                }
            },
        )

        // Lesson header
        Column(
            Modifier
                .fillMaxWidth()
                .clickable { showPicker = true }
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "${state.tariqa.title} · Сабақи ${state.lessonNumber}" + (ls?.let { if (it.completed) " ✓" else "" } ?: ""),
                style = MaterialTheme.typography.labelLarge,
                color = SulukColors.Gold,
            )
            Text(
                ls?.lesson?.title ?: "…",
                style = MaterialTheme.typography.titleLarge,
                color = SulukColors.Ivory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (ls != null) {
                Text(
                    ls.lesson.arabic,
                    style = arabicStyle(state.settings.arabicScale, 20f),
                    maxLines = if (state.mode == TasbihMode.STRIKE) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Modes
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            TasbihMode.entries.forEach { m ->
                FilterChip(
                    selected = state.mode == m,
                    onClick = { vm.setMode(m) },
                    label = { Text(m.title, maxLines = 1, softWrap = false) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SulukColors.Emerald,
                        labelColor = SulukColors.Muted,
                        selectedContainerColor = SulukColors.Gold,
                        selectedLabelColor = SulukColors.EmeraldNight,
                    ),
                )
            }
        }

        // Canvas
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            SalikCanvas(
                mode = state.mode,
                tariqa = state.tariqa,
                lesson = ls?.lesson,
                done = done,
                beadId = beadId,
                beadGapMs = if (state.auto) extra.autoMs else null,
                litLataif = state.litLataif,
                selectedLatifa = selectedLatifa,
                breathMs = { breath.value },
                learn = learn,
                onTap = { vm.tap() },
                onLatifaTap = { selectedLatifa = it },
                modifier = Modifier.fillMaxSize(),
            )
            // session counter
            Column(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 6.dp),
            ) {
                Text("Ҷаласа", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                Text("${state.session}", style = MaterialTheme.typography.headlineMedium, color = SulukColors.GoldLight)
            }
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp, top = 6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text("Имрӯз", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                Text("${state.today}", style = MaterialTheme.typography.titleLarge, color = SulukColors.Ivory)
            }
            if (state.mode == TasbihMode.LATAIF) LatifaInfo(selectedLatifa, Modifier.align(Alignment.BottomCenter))
        }

        when (state.mode) {
            TasbihMode.STRIKE -> learn?.practice?.beadSteps?.firstOrNull { it.tell.isNotEmpty() }?.let { HintLine(it.tell) }
            TasbihMode.MURAQABA -> {
                HintLine("${breathPhase.first} · ${breathPhase.second}", big = true)
                MuraqabaTimer { timerEnd = true }
            }
            TasbihMode.LEARN -> if (learn != null) {
                StepBars(learn, Modifier.padding(horizontal = 20.dp))
                HintLine(learn.practice.steps[learn.step].tell, big = true, lines = 2)
            }
            TasbihMode.LATAIF -> {}
        }

        AutoBeadBar(running = state.auto, onToggle = { vm.toggleAuto() })

        // Controls
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RoundIcon(onClick = { vm.undo() }) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Як қадам ақиб", tint = SulukColors.GoldLight)
            }
            TasbihButton(
                count = state.count,
                target = ls?.lesson?.target ?: 1,
                completed = ls?.completed == true,
                locked = ls != null && !ls.unlocked,
                onClick = { vm.tap() },
            )
            RoundIcon(onClick = { vm.resetSession() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Ҷаласаро аз нав", tint = SulukColors.GoldLight)
            }
        }
    }

    completed?.let { e ->
        AlertDialog(
            onDismissRequest = { completed = null },
            title = { Text("Табрик! Сабақ анҷом ёфт", color = SulukColors.GoldLight) },
            text = {
                Column {
                    Text("«${e.lesson.title}» ба анҷом расид. Худованд қабул фармояд.", color = SulukColors.Ivory)
                    e.next?.let {
                        Spacer(Modifier.height(8.dp))
                        Text("Сабақи навбатӣ кушода шуд: ${it.number}. ${it.title}", color = SulukColors.Jade)
                    }
                    e.newRank?.let {
                        Spacer(Modifier.height(8.dp))
                        Text("Дараҷаи нав: ${it.title} — ${it.description}", color = SulukColors.Gold, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                val next = e.next
                if (next != null) {
                    TextButton(onClick = {
                        vm.selectLesson(next.number)
                        completed = null
                    }) { Text("Ба сабақи навбатӣ", color = SulukColors.Gold) }
                } else {
                    TextButton(onClick = { completed = null }) { Text("Алҳамдулиллоҳ", color = SulukColors.Gold) }
                }
            },
            dismissButton = {
                TextButton(onClick = { completed = null }) { Text("Идомаи зикр", color = SulukColors.Muted) }
            },
            containerColor = SulukColors.Emerald,
        )
    }

    if (timerEnd) {
        AlertDialog(
            onDismissRequest = { timerEnd = false },
            title = { Text("Муроқиба ба охир расид", color = SulukColors.GoldLight) },
            text = {
                Text(
                    "Оҳиста чашм кушоед, салавот хонед ва ҳолати дилро лаҳзае нигоҳ доред. Ҳамагӣ дар муроқиба: ${extra.muraqabaTotal} дақиқа.",
                    color = SulukColors.Ivory,
                )
            },
            confirmButton = { TextButton(onClick = { timerEnd = false }) { Text("Алҳамдулиллоҳ", color = SulukColors.Gold) } },
            containerColor = SulukColors.Emerald,
        )
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Интихоби сабақ", color = SulukColors.GoldLight) },
            text = {
                Column {
                    TariqaSwitcher(state.tariqa, { vm.selectTariqa(it) }, Modifier.padding(bottom = 8.dp))
                    val states = state.progress?.states.orEmpty()
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(states, key = { it.lesson.number }) { s ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = s.unlocked) {
                                        vm.selectLesson(s.lesson.number)
                                        showPicker = false
                                    }
                                    .background(if (s.lesson.number == state.lessonNumber) SulukColors.Gold.copy(alpha = 0.18f) else Color.Transparent)
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                when {
                                    s.completed -> Icon(Icons.Filled.Check, null, tint = SulukColors.Gold, modifier = Modifier.size(18.dp))
                                    !s.unlocked -> Icon(Icons.Filled.Lock, null, tint = SulukColors.Muted.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
                                    else -> Box(Modifier.size(18.dp).background(SulukColors.Jade, CircleShape))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "${s.lesson.number}. ${s.lesson.title}",
                                    color = if (s.unlocked) SulukColors.Ivory else SulukColors.Muted.copy(alpha = 0.5f),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text("Пӯшидан", color = SulukColors.Gold) }
            },
            containerColor = SulukColors.Emerald,
        )
    }
}

@Composable
private fun TasbihButton(count: Int, target: Int, completed: Boolean, locked: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.93f else 1f, label = "press")
    Box(
        Modifier
            .size(116.dp)
            .scale(scale),
        contentAlignment = Alignment.Center,
    ) {
        ProgressRing(
            progress = count.toFloat() / target.coerceAtLeast(1),
            modifier = Modifier.fillMaxSize(),
            stroke = 7.dp,
            color = if (completed) SulukColors.Jade else SulukColors.Gold,
        )
        Box(
            Modifier
                .size(94.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(SulukColors.GoldLight, SulukColors.Gold, SulukColors.GoldDim)
                    )
                )
                .border(2.dp, SulukColors.GoldLight, CircleShape)
                .clickable(interactionSource = interaction, indication = null, enabled = !locked, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (locked) {
                Icon(Icons.Filled.Lock, contentDescription = "Қулф", tint = SulukColors.EmeraldNight)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$count", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = SulukColors.EmeraldNight)
                    Text("/ $target", fontSize = 12.sp, color = SulukColors.EmeraldNight.copy(alpha = 0.75f))
                }
            }
        }
    }
}

@Composable
private fun RoundIcon(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(SulukColors.Emerald)
            .border(1.dp, SulukColors.Gold.copy(alpha = 0.4f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** What to do now, under the picture. [lines] are always kept free so that the picture does not jump. */
@Composable
private fun HintLine(text: String, big: Boolean = false, lines: Int = 1) {
    Text(
        text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp),
        style = if (big) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
        color = if (big) SulukColors.GoldLight else SulukColors.Muted,
        textAlign = TextAlign.Center,
        minLines = lines,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Quiet timer for muraqaba: a soft swell at the start and at the end, and the minutes are remembered. */
@Composable
private fun MuraqabaTimer(onEnd: () -> Unit) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    var left by remember { mutableIntStateOf(-1) }
    val end by rememberUpdatedState(onEnd)
    val running = left >= 0
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        c.feedback.stepDone()
        val total = left
        val start = android.os.SystemClock.elapsedRealtime()
        while (left > 0) {
            delay(500)
            if (left < 0) return@LaunchedEffect
            left = (total - ((android.os.SystemClock.elapsedRealtime() - start) / 1000).toInt()).coerceAtLeast(0)
        }
        c.feedback.complete()
        c.music.stop(8f)
        c.extra.update { it.copy(muraqabaTotal = it.muraqabaTotal + total / 60) }
        left = -1
        end()
    }
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (running) {
            ProgressRing(1f - left / (extra.muraqabaMinutes * 60f), Modifier.size(30.dp), stroke = 4.dp)
            Text("%02d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight)
            TextButton(onClick = { left = -1 }) { Text("Бас", color = SulukColors.Muted) }
        } else {
            listOf(5, 10, 15, 20, 30).forEach { m ->
                FilterChip(
                    selected = extra.muraqabaMinutes == m,
                    onClick = { c.extra.update { it.copy(muraqabaMinutes = m) } },
                    label = { Text("$m", maxLines = 1) },
                    colors = sulukChipColors(),
                )
            }
            TextButton(onClick = { left = extra.muraqabaMinutes * 60 }) { Text("дақиқа · оғоз", color = SulukColors.GoldLight) }
        }
    }
}

@Composable
private fun LatifaInfo(latifa: Latifa?, modifier: Modifier = Modifier) {
    Column(
        modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SulukColors.EmeraldNight.copy(alpha = 0.82f))
            .border(1.dp, SulukColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        if (latifa == null) {
            Text("Ба нуқтаи латифа ламс кунед", color = SulukColors.Muted)
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(14.dp)
                    .background(Color(latifa.color), CircleShape)
                    .border(1.dp, SulukColors.GoldLight, CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Text("Латифаи ${latifa.title}", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
            Spacer(Modifier.weight(1f))
            Text(latifa.arabic, style = arabicStyle(1f, 18f))
        }
        Text("Ҷой: ${latifa.place}", style = MaterialTheme.typography.bodySmall, color = SulukColors.Ivory)
        Text(
            "Нур: ${latifa.colorName} · Мақом: ${latifa.maqom}" +
                (if (latifa.prophet != "—") " · ${latifa.prophet}" else "") +
                (if (latifa.asl != "—") " · Асл: ${latifa.asl}" else ""),
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Muted,
        )
    }
}
