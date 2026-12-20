package tj.suluki.irfoni.presentation.tasbih

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
import tj.suluki.irfoni.domain.model.AutoSpeed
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
    val strikes = remember { mutableStateListOf<Strike>() }
    val scope = rememberCoroutineScope()
    var completed by remember { mutableStateOf<TasbihEvent.Completed?>(null) }
    var selectedLatifa by remember { mutableStateOf<Latifa?>(Latifa.QALB) }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(vm) {
        vm.events.collect { e ->
            when (e) {
                is TasbihEvent.StrikeEvent -> {
                    if (strikes.size >= 10) strikes.removeAt(0)
                    val s = Strike(e.id, e.toLatifa)
                    strikes.add(s)
                    scope.launch {
                        s.progress.animateTo(1f, tween(durationMillis = 1500, easing = LinearEasing))
                        strikes.remove(s)
                    }
                }
                is TasbihEvent.Completed -> completed = e
            }
        }
    }

    LaunchedEffect(state.mode) { if (state.mode != TasbihMode.MURAQABA) container.ambient.stop() }
    DisposableEffect(Unit) { onDispose { container.ambient.stop() } }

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
                ms < BREATH_IN_MS -> "Нафас гиред · Аллоҳ" to (BREATH_IN_MS - ms).toInt() / 1000 + 1
                ms < BREATH_IN_MS + BREATH_HOLD_MS -> "Нафасро нигоҳ доред · зери ноф" to (BREATH_IN_MS + BREATH_HOLD_MS - ms).toInt() / 1000 + 1
                else -> "Нафас бароред · Ҳу" to (BREATH_TOTAL_MS - ms).toInt() / 1000 + 1
            }
        }
    }

    val ls = state.lessonState
    Column(Modifier.fillMaxSize().animateContentSize()) {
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
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(SulukColors.EmeraldMid, SulukColors.Emerald)))
                .border(1.dp, SulukColors.Gold.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                .clickable { showPicker = true }
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Modes
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            TasbihMode.entries.forEach { m ->
                FilterChip(
                    selected = state.mode == m,
                    onClick = { vm.setMode(m) },
                    label = { Text(m.title) },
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
            MuridCanvas(
                mode = state.mode,
                strikes = strikes,
                litLataif = state.litLataif,
                activeLatifa = ls?.lesson?.latifa,
                selectedLatifa = selectedLatifa,
                breathing = state.mode == TasbihMode.MURAQABA,
                breathMs = { breath.value },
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
            when (state.mode) {
                TasbihMode.STRIKE -> HintCard(
                    "«Ло» — аз зери ноф то толоқи сар · «илоҳа» — ба китфи рост · «иллаллоҳ» — бар қалби санавбарӣ",
                    Modifier.align(Alignment.BottomCenter),
                )
                TasbihMode.LATAIF -> LatifaInfo(selectedLatifa, Modifier.align(Alignment.BottomCenter))
                TasbihMode.MURAQABA -> HintCard(
                    "${breathPhase.first} · ${breathPhase.second}",
                    Modifier.align(Alignment.BottomCenter),
                    big = true,
                )
            }
        }

        if (state.mode == TasbihMode.MURAQABA) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = { vm.toggleAuto() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.auto) SulukColors.Jade else SulukColors.EmeraldLight,
                        contentColor = if (state.auto) SulukColors.EmeraldNight else SulukColors.Ivory,
                    ),
                ) {
                    Icon(if (state.auto) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Худкор", maxLines = 1)
                }
                AutoSpeed.entries.forEach { sp ->
                    FilterChip(
                        selected = state.settings.autoSpeed == sp,
                        onClick = { vm.setSpeed(sp) },
                        label = { Text(sp.title, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SulukColors.Emerald,
                            labelColor = SulukColors.Muted,
                            selectedContainerColor = SulukColors.Gold.copy(alpha = 0.3f),
                            selectedLabelColor = SulukColors.GoldLight,
                        ),
                    )
                }
            }
        }

        if (state.mode == TasbihMode.MURAQABA) AmbientBar()

        // Controls
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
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
            .size(132.dp)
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
                .size(108.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(SulukColors.GoldLight, SulukColors.Gold, Color(0xFF8C6B16))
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
                    Text("$count", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = SulukColors.EmeraldNight)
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

@Composable
private fun HintCard(text: String, modifier: Modifier = Modifier, big: Boolean = false) {
    Text(
        text,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SulukColors.EmeraldNight.copy(alpha = 0.75f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        style = if (big) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
        color = if (big) SulukColors.GoldLight else SulukColors.Muted,
        textAlign = TextAlign.Center,
    )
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
