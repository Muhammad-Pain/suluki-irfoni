package tj.suluki.irfoni.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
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
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.model.TariqaProgress
import tj.suluki.irfoni.presentation.components.ArabicText
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.OrnamentDivider
import tj.suluki.irfoni.presentation.components.ProgressRing
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.StatPill
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.components.TariqaSwitcher
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.navigation.navigateTab
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.DateUtil

data class HomeStats(val today: Int, val total: Int, val wirdDone: Int, val wirdTotal: Int, val streak: Int)

data class HomeUiState(
    val settings: AppSettings = AppSettings(),
    val progress: TariqaProgress? = null,
    val stats: HomeStats = HomeStats(0, 0, 0, 0, 0),
)

class HomeViewModel(private val c: AppContainer) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    private val progress = c.settings.map { it.activeTariqa }.distinctUntilChanged()
        .flatMapLatest { c.observeProgress(it) }

    private val stats = combine(
        c.progressRepository.observeTodayZikr(),
        c.progressRepository.observeTotalZikr(),
        c.wirdRepository.observeToday(),
        c.wirdRepository.observeStreak(),
    ) { today, total, wirds, streak -> HomeStats(today, total, wirds.count { it.done }, wirds.size, streak) }

    val state: StateFlow<HomeUiState> = combine(c.settings, progress, stats) { s, p, st -> HomeUiState(s, p, st) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    val wisdom: String = c.contentRepository.wisdomOfDay(DateUtil.dayIndex())

    fun selectTariqa(t: Tariqa) {
        viewModelScope.launch { c.settingsRepository.setActiveTariqa(t) }
    }
}

@Composable
fun HomeScreen(nav: NavHostController) {
    val container = LocalAppContainer.current
    val vm: HomeViewModel = viewModel { HomeViewModel(container) }
    val state by vm.state.collectAsStateWithLifecycle()
    val tariqa = state.settings.activeTariqa
    val progress = state.progress

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 18.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ArabicText("بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ", size = 22f)
                Spacer(Modifier.height(6.dp))
                Text("Сулуки Ирфонӣ", style = MaterialTheme.typography.displaySmall, color = SulukColors.GoldLight)
                Text("Ҷалол-ул-қулуб · Вазоифи сулук", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Muted)
                Spacer(Modifier.height(4.dp))
                Text(
                    DateUtil.formatToday() + "  ·  " + DateUtil.hijriToday(),
                    style = MaterialTheme.typography.labelMedium,
                    color = SulukColors.Gold.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
                OrnamentDivider()
            }
        }
        item { TariqaSwitcher(selected = tariqa, onSelect = vm::selectTariqa) }

        if (progress != null) {
            item { RankCard(progress, state.stats) }
            progress.current?.let { current ->
                item {
                    GoldCard(Modifier.padding(horizontal = 16.dp), highlight = true) {
                        Text(
                            "Сабақи ҷорӣ · ${current.lesson.number} аз ${tariqa.lessonCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SulukColors.Gold,
                        )
                        Text(current.lesson.title, style = MaterialTheme.typography.headlineSmall, color = SulukColors.Ivory)
                        Text(current.lesson.stage, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                        Spacer(Modifier.height(8.dp))
                        ArabicText(current.lesson.arabic, scale = state.settings.arabicScale, size = 22f)
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { current.progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = SulukColors.Gold,
                            trackColor = Color.White.copy(alpha = 0.08f),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${current.count} / ${current.lesson.target} зикр",
                            style = MaterialTheme.typography.labelMedium,
                            color = SulukColors.Muted,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { nav.navigate(Routes.tasbih(tariqa, current.lesson.number)) },
                                colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Идомаи зикр")
                            }
                            OutlinedButton(onClick = { nav.navigate(Routes.lesson(tariqa, current.lesson.number)) }) {
                                Text("Нияту шарҳ", color = SulukColors.GoldLight)
                            }
                        }
                    }
                }
            }
        }

        item { SectionTitle("Бахшҳо", Modifier.padding(horizontal = 16.dp)) }
        item {
            val currentNumber = progress?.current?.lesson?.number ?: 1
            val actions = listOf(
                QuickAction("Муроқиба", "Нури файз ва нафас", Icons.Filled.Visibility) { nav.navigate(Routes.tasbih(tariqa, currentNumber, 2)) },
                QuickAction("Латоиф", "Харитаи ҳафт латифа", Icons.Filled.Favorite) { nav.navigate(Routes.tasbih(tariqa, currentNumber, 1)) },
                QuickAction("Дуруду хатм", "Хатми Хоҷагон ва дуоҳо", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.PRAYERS) },
                QuickAction("Вирдҳо", "${state.stats.wirdDone} / ${state.stats.wirdTotal} имрӯз", Icons.Filled.Checklist) { nav.navigate(Routes.WIRD) },
                QuickAction("Дафтари мурид", "Аҳвол ва рӯёҳо", Icons.Filled.EditNote) { nav.navigate(Routes.JOURNAL) },
                QuickAction("Донишнома", "Аз А то Я", Icons.Filled.Spa) { nav.navigateTab(Routes.ENCYCLOPEDIA) },
            )
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { a -> QuickActionCard(a, Modifier.weight(1f)) }
                    }
                }
            }
        }
        item {
            GoldCard(Modifier.padding(horizontal = 16.dp)) {
                Text("Ҳикмати рӯз", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                Spacer(Modifier.height(6.dp))
                Text(
                    vm.wisdom,
                    style = MaterialTheme.typography.titleMedium,
                    fontStyle = FontStyle.Italic,
                    color = SulukColors.Ivory,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            Text(
                "Ин барнома ҷойгузини муршиди комил нест. Сабақҳоро бо иҷозати муршид анҷом диҳед.",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Muted.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
            )
        }
    }
}

@Composable
private fun RankCard(progress: TariqaProgress, stats: HomeStats) {
    val rank = progress.rank
    GoldCard(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                ProgressRing(progress.fraction, Modifier.size(92.dp), color = Color(progress.tariqa.accent))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(progress.fraction * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, color = SulukColors.GoldLight)
                    Text(rank.arabic, style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Дараҷаи шумо", style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted)
                Text(rank.title, style = MaterialTheme.typography.headlineMedium, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                Text(rank.description, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${progress.tariqa.title}: ${progress.completedCount} / ${progress.states.size} сабақ" +
                        (rank.next?.let { " · то «${it.title}» ${((it.threshold * progress.states.size).toInt() - progress.completedCount).coerceAtLeast(1)} сабақ" } ?: ""),
                    style = MaterialTheme.typography.labelMedium,
                    color = SulukColors.Ivory,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill("Зикри имрӯз", stats.today.toString(), Modifier.weight(1f))
            StatPill("Ҳамагӣ", stats.total.toString(), Modifier.weight(1f))
            StatPill("Рӯзҳои пайдарпай", stats.streak.toString(), Modifier.weight(1f))
        }
    }
}

private data class QuickAction(val title: String, val subtitle: String, val icon: ImageVector, val onClick: () -> Unit)

@Composable
private fun QuickActionCard(a: QuickAction, modifier: Modifier = Modifier) {
    GoldCard(modifier, onClick = a.onClick, padding = 14.dp) {
        Box(
            Modifier
                .size(38.dp)
                .background(SulukColors.Gold.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(a.icon, contentDescription = null, tint = SulukColors.GoldLight)
        }
        Spacer(Modifier.height(8.dp))
        Text(a.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
        Text(a.subtitle, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 1)
    }
}

@Composable
fun MoreScreen(nav: NavHostController) {
    val items = listOf(
        Triple("Дуруду хатм ва дуоҳо", "Дурудҳо, Хатми Хоҷагон, Хатми Қодирия ва дуоҳо", Icons.AutoMirrored.Filled.MenuBook) to { nav.navigate(Routes.PRAYERS) },
        Triple("Ҷадвали вирдҳои рӯзона", "Ҳар рӯз худкор аз нав оғоз мешавад", Icons.Filled.Checklist) to { nav.navigate(Routes.WIRD) },
        Triple("Дафтари мурид", "Аҳвол, рӯёҳо ва андешаҳо", Icons.Filled.EditNote) to { nav.navigate(Routes.JOURNAL) },
        Triple("Сабақҳо", "Чаҳор силсила ва пешрафт", Icons.Filled.AutoStories) to { nav.navigateTab(Routes.LESSONS) },
        Triple("Муроқиба", "Ҳолати файз, нафас ва зикри худкор", Icons.Filled.SelfImprovement) to { nav.navigateTab(Routes.TASBIH) },
        Triple("Танзимот", "Садо, ларзиш, ҳуруфи арабӣ, пешрафт", Icons.Filled.Settings) to { nav.navigate(Routes.SETTINGS) },
        Triple("Дар бораи барнома", "Манбаъ ва огоҳии муҳим", Icons.Filled.Info) to { nav.navigate(Routes.article("about_app")) },
    )
    Column(Modifier.fillMaxWidth()) {
        SulukTopBar("Дигар")
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items.forEach { (info, action) ->
                item {
                    GoldCard(onClick = action) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(info.third, contentDescription = null, tint = SulukColors.Gold)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(info.first, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                                Text(info.second, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SulukColors.GoldDim)
                        }
                    }
                }
            }
        }
    }
}
