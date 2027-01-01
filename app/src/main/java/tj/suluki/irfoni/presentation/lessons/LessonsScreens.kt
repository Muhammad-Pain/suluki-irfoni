package tj.suluki.irfoni.presentation.lessons

import tj.suluki.irfoni.presentation.components.ListenBar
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.IconButton
import tj.suluki.irfoni.presentation.practice.PracticeCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.domain.model.AppSettings
import tj.suluki.irfoni.domain.model.LessonState
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.model.TariqaProgress
import tj.suluki.irfoni.presentation.components.ArabicText
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.OrnamentDivider
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.components.TariqaSwitcher
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.murshid.ReceiveLessonDialog
import tj.suluki.irfoni.presentation.murshid.closeLesson
import tj.suluki.irfoni.presentation.murshid.receiveLesson
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.DateUtil

class LessonsViewModel(private val c: AppContainer) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val progress: StateFlow<TariqaProgress?> = c.settings.map { it.activeTariqa }.distinctUntilChanged()
        .flatMapLatest { c.observeProgress(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<AppSettings> = c.settings

    fun select(t: Tariqa) {
        viewModelScope.launch { c.settingsRepository.setActiveTariqa(t) }
    }
}

@Composable
fun LessonsScreen(nav: NavHostController) {
    val container = LocalAppContainer.current
    val vm: LessonsViewModel = viewModel { LessonsViewModel(container) }
    val progress by vm.progress.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(setOf<String>()) }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Сабақҳо", actions = {
            IconButton(onClick = { nav.navigate(Routes.pathMap(settings.activeTariqa)) }) {
                Icon(Icons.Filled.Route, contentDescription = "Харитаи сулук", tint = SulukColors.Gold)
            }
        })
        TariqaSwitcher(settings.activeTariqa, vm::select)
        val p = progress
        if (p == null || p.tariqa != settings.activeTariqa) return@Column
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                GoldCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Силсилаи ${p.tariqa.title}", style = MaterialTheme.typography.titleLarge, color = SulukColors.GoldLight)
                            Text(p.tariqa.founder, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                        }
                        Text(p.tariqa.arabicTitle, style = MaterialTheme.typography.titleLarge, color = Color(p.tariqa.accent))
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { p.fraction },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = Color(p.tariqa.accent),
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${p.completedCount} аз ${p.states.size} сабақ анҷом ёфт · дараҷа: ${p.rank.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SulukColors.Ivory,
                    )
                }
            }
            val groups = p.states.groupBy { it.lesson.stage }
            val currentStage = p.current?.lesson?.stage
            groups.forEach { (stage, list) ->
                val open = (stage in expanded) != (stage == currentStage)
                val done = list.count { it.completed }
                item(key = "stage_$stage") {
                    StageHeader(stage, done, list.size, open) {
                        expanded = if (stage in expanded) expanded - stage else expanded + stage
                    }
                }
                if (open) {
                    items(list, key = { "lesson_${it.lesson.number}" }) { s ->
                        LessonRow(s, isCurrent = p.current?.lesson?.number == s.lesson.number) {
                            nav.navigate(Routes.lesson(p.tariqa, s.lesson.number))
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = { nav.navigate(Routes.MURSHID) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Муршид ва сабақ: сабақи навро қайд кардан", color = SulukColors.GoldLight)
                }
            }
            item {
                OutlinedButton(onClick = { nav.navigate(Routes.ZIKR_TABLE) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Ҷадвал: кадом зикр дар кадом сабақ", color = SulukColors.GoldLight)
                }
            }
        }
    }
}

@Composable
private fun StageHeader(stage: String, done: Int, total: Int, open: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .background(SulukColors.Gold.copy(alpha = 0.07f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stage, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
            Text("$done аз $total анҷом", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
        }
        Icon(
            if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = if (open) "Пӯшидан" else "Кушодан",
            tint = SulukColors.Gold,
        )
    }
}

@Composable
private fun LessonRow(s: LessonState, isCurrent: Boolean, onClick: () -> Unit) {
    GoldCard(onClick = onClick, highlight = isCurrent, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val badgeColor = when {
                s.completed -> SulukColors.Gold
                s.unlocked -> SulukColors.Jade.copy(alpha = 0.25f)
                else -> Color.White.copy(alpha = 0.06f)
            }
            Box(
                Modifier
                    .size(42.dp)
                    .background(badgeColor, CircleShape)
                    .border(1.dp, SulukColors.Gold.copy(alpha = if (s.unlocked) 0.7f else 0.2f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    s.completed -> Icon(Icons.Filled.Check, contentDescription = "Анҷом", tint = SulukColors.EmeraldNight)
                    !s.unlocked -> Icon(Icons.Filled.Lock, contentDescription = "Қулф", tint = SulukColors.Muted.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                    else -> Text("${s.lesson.number}", color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${s.lesson.number}. ${s.lesson.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (s.unlocked) SulukColors.Ivory else SulukColors.Muted.copy(alpha = 0.6f),
                )
                if (s.unlocked && !s.completed) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { s.progress },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = SulukColors.Gold,
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                }
                Text(
                    when {
                        s.completed -> "Анҷом ёфт · ${s.count} зикр"
                        s.unlocked -> "${s.count} / ${s.lesson.target} зикр" + if (isCurrent) " · ҷорӣ" else ""
                        else -> "Ҳадаф: ${s.lesson.target} зикр"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SulukColors.Muted,
                )
            }
        }
    }
}

class LessonDetailViewModel(private val c: AppContainer, val tariqa: Tariqa, val number: Int) : ViewModel() {
    val state: StateFlow<Pair<LessonState?, AppSettings>> =
        combine(c.observeProgress(tariqa), c.settings) { p, s -> p.states.firstOrNull { it.lesson.number == number } to s }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null to AppSettings())

    fun receive() {
        viewModelScope.launch { c.receiveLesson(tariqa, number) }
    }

    fun close() {
        viewModelScope.launch { c.closeLesson(tariqa, number) }
    }

    fun makeActive() {
        viewModelScope.launch { c.settingsRepository.setActiveTariqa(tariqa) }
    }
}

@Composable
fun LessonDetailScreen(nav: NavHostController, tariqa: Tariqa, number: Int) {
    val container = LocalAppContainer.current
    val vm: LessonDetailViewModel = viewModel(key = "lesson_${tariqa.name}_$number") { LessonDetailViewModel(container, tariqa, number) }
    val pair by vm.state.collectAsStateWithLifecycle()
    val s = pair.first
    val settings = pair.second
    var confirmUnlock by remember { mutableStateOf(false) }
    var confirmClose by remember { mutableStateOf(false) }
    val murshid by container.murshid.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("${tariqa.title} · Сабақи $number", onBack = { nav.popBackStack() })
        if (s == null) return@Column
        val lesson = s.lesson
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(lesson.stage, style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
            Text(lesson.title, style = MaterialTheme.typography.headlineMedium, color = SulukColors.Ivory)
            lesson.latifa?.let { l ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .background(Color(l.color), CircleShape)
                            .border(1.dp, SulukColors.GoldLight, CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Латифаи ${l.title} · нури ${l.colorName.lowercase()} · ${l.prophet}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SulukColors.Muted,
                    )
                }
            }
            GoldCard(highlight = true) {
                ArabicText(lesson.arabic, scale = settings.arabicScale, size = 28f)
                if (settings.showReading) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        lesson.reading,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SulukColors.Ivory.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                ListenBar(lesson.arabic, "lesson_${lesson.tariqa.name}_${lesson.number}")
            }
            PracticeCard(lesson)
            GoldCard {
                Text("Нияти муроқиба", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                Spacer(Modifier.height(6.dp))
                Text(lesson.niyyah, style = MaterialTheme.typography.bodyLarge, color = SulukColors.Ivory)
            }
            GoldCard {
                Text("Таъриф ва шарҳ", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                Spacer(Modifier.height(6.dp))
                Text(lesson.description, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
            }
            GoldCard {
                Text("Тарзи иҷро", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                Spacer(Modifier.height(6.dp))
                Text(lesson.method, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                Spacer(Modifier.height(8.dp))
                Text("Ҳадафи шумориш: ${lesson.target} зикр", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
            }
            OrnamentDivider()
            if (s.unlocked) {
                LinearProgressIndicator(
                    progress = { s.progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = SulukColors.Gold,
                    trackColor = Color.White.copy(alpha = 0.08f),
                )
                Text(
                    if (s.completed) "Анҷом ёфт · ${s.count} зикр" else "${s.count} / ${lesson.target} зикр",
                    style = MaterialTheme.typography.labelMedium,
                    color = SulukColors.Muted,
                )
                Button(
                    onClick = {
                        vm.makeActive()
                        nav.navigate(Routes.tasbih(tariqa, number))
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (s.completed) "Такрори зикр" else "Оғози зикр", fontWeight = FontWeight.Bold)
                }
                murshid.received[container.murshid.key(tariqa, number)]?.let { d ->
                    Text(
                        "Аз муршид гирифта шуд: ${DateUtil.formatDate(java.time.LocalDate.ofEpochDay(d))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SulukColors.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (s.completed) {
                    Text(
                        "Ин сабақ анҷом ёфт. Сабақи навбатӣ худаш кушода намешавад: онро муршид медиҳад. То он вақт ҳамин зикрро такрор кунед.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SulukColors.Muted,
                    )
                } else if (number > 1) {
                    TextButton(onClick = { confirmClose = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SulukColors.Muted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ин сабақро ҳанӯз аз муршид нагирифтаам — бастан", color = SulukColors.Muted)
                    }
                }
            } else {
                GoldCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SulukColors.Muted)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Ин сабақ баста аст. Онро танҳо муршид медиҳад: баъди гирифтани сабақ тугмаи поёнро пахш кунед.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SulukColors.Muted,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { confirmUnlock = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, tint = SulukColors.GoldLight)
                        Spacer(Modifier.width(8.dp))
                        Text("Аз муршид гирифтам", color = SulukColors.GoldLight)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmUnlock && s != null) {
        ReceiveLessonDialog(s.lesson, number - 1, { confirmUnlock = false }) {
            confirmUnlock = false
            vm.receive()
        }
    }
    if (confirmClose) {
        AlertDialog(
            onDismissRequest = { confirmClose = false },
            title = { Text("Бастани сабақи $number", color = SulukColors.GoldLight) },
            text = { Text("Сабақи $number баста мешавад ва шумо ба сабақи ${number - 1} бармегардед. Зикрҳои шумурдашуда нигоҳ дошта мешаванд.", color = SulukColors.Ivory) },
            confirmButton = {
                TextButton(onClick = {
                    vm.close()
                    confirmClose = false
                }) { Text("Бастан", color = SulukColors.Gold) }
            },
            dismissButton = { TextButton(onClick = { confirmClose = false }) { Text("Бекор", color = SulukColors.Muted) } },
            containerColor = SulukColors.Emerald,
        )
    }
}
