package tj.suluki.irfoni.presentation.home

import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Translate
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.IconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import tj.suluki.irfoni.presentation.extra.hijriLabel
import tj.suluki.irfoni.presentation.extra.hijriToday
import tj.suluki.irfoni.presentation.namaz.nextPrayer
import tj.suluki.irfoni.presentation.namaz.rememberPlace
import tj.suluki.irfoni.util.PrayerTimes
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EditNote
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
import androidx.compose.material3.TextButton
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
import tj.suluki.irfoni.presentation.components.ProgressRing
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.StatPill
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.components.TariqaSwitcher
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.navigation.navigateTab
import tj.suluki.irfoni.presentation.theme.SulukColors
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.Shadow
import tj.suluki.irfoni.presentation.components.PalettePicker
import tj.suluki.irfoni.presentation.practice.DayLight
import tj.suluki.irfoni.presentation.practice.drawSkyHeader
import tj.suluki.irfoni.presentation.practice.rememberClock
import tj.suluki.irfoni.presentation.theme.SulukPalette
import tj.suluki.irfoni.presentation.theme.arabicStyle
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

    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    Box {
    LazyColumn(
        state = list,
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { AnimatedHeader() }
        item { NextPrayerCard(nav) }
        item { TariqaSwitcher(selected = tariqa, onSelect = vm::selectTariqa) }
        item(key = "murshid_notice") { MurshidNotice() }

        if (progress != null) {
            item { RankCard(progress, state.stats) }
            progress.current?.let { current ->
                item {
                    GoldCard(Modifier.padding(horizontal = 16.dp), highlight = true) {
                        Text(
                            "Сабақи ҷорӣ · ${current.lesson.number} аз ${progress.states.size}",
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
                            if (current.completed) "Анҷом ёфт · ${current.count} зикр · такрор то сабақи нав" else "${current.count} / ${current.lesson.target} зикр",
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
                        TextButton(onClick = { nav.navigate(Routes.MURSHID) }) {
                            Icon(Icons.Filled.LockOpen, contentDescription = null, tint = SulukColors.Gold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Муршид сабақи нав дод?", color = SulukColors.Gold)
                        }
                    }
                }
            }
        }

        item { tj.suluki.irfoni.presentation.living.LivingBanner(Modifier.padding(horizontal = 16.dp)) { nav.navigate(Routes.living()) } }
        item { VocabQuickCard(nav) }
        item { DailyLightCard(nav) }
        val currentNumber = progress?.current?.lesson?.number ?: 1
        val sections = listOf(
            HomeSectionData(
                "Роҳи ирфон", "Сулук, зикр ва суҳбати пирон", SulukColors.Gold,
                listOf(
                    HomeEntry("Сабақҳои сулук", Icons.Filled.AutoStories) { nav.navigateTab(Routes.LESSONS) },
                    HomeEntry("Муршид ва сабақ", Icons.Filled.LockOpen, isNew = true) { nav.navigate(Routes.MURSHID) },
                    HomeEntry("Харитаи сулук", Icons.Filled.Route) { nav.navigate(Routes.pathMap(tariqa)) },
                    HomeEntry("Омӯзиши зикр", Icons.Filled.PlayArrow) { nav.navigate(Routes.tasbih(tariqa, currentNumber, 3)) },
                    HomeEntry("Тасбеҳи зинда", Icons.Filled.Grain) { nav.navigate(Routes.living()) },
                    HomeEntry("Боғи зикр", Icons.Filled.LocalFlorist, isNew = true) { nav.navigate(Routes.GARDEN) },
                    HomeEntry("Муроқибаи роҳнамоӣ", Icons.Filled.NightsStay) { nav.navigate(Routes.GUIDES) },
                    HomeEntry("Муроқибаи сабақ", Icons.Filled.Visibility) { nav.navigate(Routes.tasbih(tariqa, currentNumber, 2)) },
                    HomeEntry("Силсилаи зикрҳо", Icons.Filled.Autorenew) { nav.navigate(Routes.ZIKR_FLOWS) },
                    HomeEntry("Роҳи наздикӣ", Icons.Filled.Star) { nav.navigate(Routes.article("path_faster")) },
                    HomeEntry("Машоих ва силсила", Icons.Filled.AccountTree) { nav.navigate(Routes.SHEIKHS) },
                    HomeEntry("Китобҳои бузургон", Icons.Filled.LocalLibrary) { nav.navigate(Routes.articles("MASTERS")) },
                    HomeEntry("Вирди ҳаррӯза", Icons.Filled.Checklist) { nav.navigate(Routes.WIRD) },
                    HomeEntry("Қиссаҳо бо овоз", Icons.Filled.HistoryEdu, isNew = true) { nav.navigate(Routes.STORIES) },
                    HomeEntry("Дафтари мурид", Icons.Filled.EditNote) { nav.navigate(Routes.JOURNAL) },
                ),
            ),
            HomeSectionData(
                "Қуръон", "Хондан, фаҳмидан ва хатм", SulukColors.Jade,
                listOf(
                    HomeEntry("Қуръон калима ба калима", Icons.AutoMirrored.Filled.MenuBook) { nav.navigateTab(Routes.QURAN) },
                    HomeEntry("Калимаҳои Қуръон", Icons.Filled.School) { nav.navigate(Routes.VOCAB) },
                    HomeEntry("Хондан аз алиф", Icons.Filled.Translate) { nav.navigate(Routes.COURSE) },
                    HomeEntry("Таҷвид", Icons.Filled.RecordVoiceOver) { nav.navigate(Routes.TAJWID) },
                    HomeEntry("Хатми Қуръон", Icons.Filled.TaskAlt) { nav.navigate(Routes.KHATM_QURAN) },
                    HomeEntry("Дуруду хатмҳо", Icons.Filled.AutoAwesome) { nav.navigate(Routes.PRAYERS) },
                ),
            ),
            HomeSectionData(
                "Ибодат", "Намоз, зикр ва дуо", Color(0xFF6FC8E8),
                listOf(
                    HomeEntry("Намоз", Icons.Filled.Mosque) { nav.navigate(Routes.NAMAZ) },
                    HomeEntry("Вақти намоз ва қибла", Icons.Filled.Explore) { nav.navigate(Routes.PRAYER_TIMES) },
                    HomeEntry("Зикри баъди намоз", Icons.Filled.Grain) { nav.navigate(Routes.zikrFlow("after_prayer")) },
                    HomeEntry("Тасбеҳ ва 99 ном", Icons.Filled.SelfImprovement) { nav.navigateTab(Routes.ZIKR) },
                    HomeEntry("Дуоҳо", Icons.Filled.FrontHand) { nav.navigate(Routes.DUAS) },
                    HomeEntry("Субҳ ва шом", Icons.Filled.WbTwilight) { nav.navigate(Routes.zikrFlow("morning")) },
                ),
            ),
            HomeSectionData(
                "Илм", "Ҳадис, фиқҳ ва маросим", Color(0xFFFFB86B),
                listOf(
                    HomeEntry("Ҳаёти Расулуллоҳ (с)", Icons.Filled.LightMode) { nav.navigate(Routes.storyList("sira")) },
                    HomeEntry("Ҳадисҳо", Icons.Filled.FormatQuote) { nav.navigate(Routes.HADITH) },
                    HomeEntry("Фиқҳи ҳанафӣ", Icons.Filled.Gavel) { nav.navigate(Routes.articles("FIQH")) },
                    HomeEntry("Хутба, никоҳ, маросим", Icons.Filled.Celebration) { nav.navigate(Routes.RITES) },
                    HomeEntry("Донишнома", Icons.Filled.Info) { nav.navigate(Routes.ENCYCLOPEDIA) },
                    HomeEntry("Тақвим", Icons.Filled.CalendarMonth) { nav.navigate(Routes.CALENDAR) },
                ),
            ),
        )
        var index = 0
        sections.forEach { sec ->
            val first = index
            index += sec.items.size
            item(key = "sec_${sec.title}") { HomeSection(sec, first) }
        }
        item { WeekChart() }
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
    if (scrolled) Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(SulukColors.EmeraldNight, SulukColors.EmeraldNight.copy(alpha = 0.92f), Color.Transparent)))
            .statusBarsPadding()
            .height(14.dp),
    )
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
                        (rank.next?.let { " · то «${it.title}» ${((it.threshold * progress.tariqa.coreCount).toInt() - progress.coreCompleted).coerceAtLeast(1)} сабақ" } ?: ""),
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
    data class Entry(val title: String, val subtitle: String, val icon: ImageVector, val go: () -> Unit)
    val container = LocalAppContainer.current
    val extra by container.extra.state.collectAsStateWithLifecycle()
    val groups = listOf(
        "Ибодат" to listOf(
            Entry("Намоз", "Ҳамаи намозҳо, тартиб, ният ва аҳком", Icons.Filled.Mosque) { nav.navigate(Routes.NAMAZ) },
            Entry("Вақти намоз ва қибла", "Шаҳр ё GPS, компаси қибла", Icons.Filled.Explore) { nav.navigate(Routes.PRAYER_TIMES) },
            Entry("Дуоҳо", "Шифо, кушоиш, сафар, илм, ҳифз…", Icons.Filled.FrontHand) { nav.navigate(Routes.DUAS) },
            Entry("Силсилаи зикрҳо", "Баъди намоз, субҳ, шом, вирди нақшбандӣ — худкор", Icons.Filled.Autorenew) { nav.navigate(Routes.ZIKR_FLOWS) },
            Entry("Дурудҳо ва хатмҳо", "Хатми Хоҷагон ва дигар хатмҳо", Icons.Filled.AutoAwesome) { nav.navigate(Routes.PRAYERS) },
            Entry("Хутба, никоҳ ва маросим", "Ҷумъа, ид, никоҳ, таваллуд, ҷаноза, закот, қурбонӣ", Icons.Filled.Celebration) { nav.navigate(Routes.RITES) },
            Entry("Ҳисобкунаки закот", "Нисоб ва 2,5% — худкор", Icons.Filled.Calculate) { nav.navigate(Routes.ZAKAT) },
        ),
        "Қуръон" to listOf(
            Entry("Калимаҳои Қуръон", "1100 калима = 90% Қуръон · ҳар рӯз каме", Icons.Filled.School) { nav.navigate(Routes.VOCAB) },
            Entry("Хондани арабӣ аз алиф", "28 дарс: алифбо то таҷвид ва сураҳо", Icons.Filled.Translate) { nav.navigate(Routes.COURSE) },
            Entry("Таҷвид", "Ҳарфҳо, махраҷ ва қоидаҳо", Icons.Filled.RecordVoiceOver) { nav.navigate(Routes.TAJWID) },
            Entry("Хатми Қуръон", "30 пора, нақша ва дуои хатм", Icons.Filled.TaskAlt) { nav.navigate(Routes.KHATM_QURAN) },
        ),
        "Илм" to listOf(
            Entry("Қиссаҳо", "Ҳаёти Расулуллоҳ (с), саҳобагон ва бузургони тариқат — 106 қисса", Icons.Filled.HistoryEdu) { nav.navigate(Routes.STORIES) },
            Entry("Ҳадисҳо", "Арбаъини Нававӣ, Қудсӣ, Бухорӣ ва Муслим", Icons.Filled.FormatQuote) { nav.navigate(Routes.HADITH) },
            Entry("Фиқҳи ҳанафӣ", "Таҳорат, намоз, рӯза, ҳаҷ ва дигар", Icons.Filled.Gavel) { nav.navigate(Routes.articles("FIQH")) },
            Entry("Китобҳои бузургон", "Нақшбанд, Румӣ, Аттор, Ғаззолӣ, Ҷомӣ…", Icons.Filled.LocalLibrary) { nav.navigate(Routes.articles("MASTERS")) },
        ),
        "Сулук" to listOf(
            Entry("Тасбеҳи зинда", "Донаҳои каҳрабо, ақиқ, лоҷувард бар манзараи зинда", Icons.Filled.Grain) { nav.navigate(Routes.living()) },
            Entry("Муроқибаи роҳнамоӣ", "Шаш ҷаласа бо нур, най ва сукут", Icons.Filled.NightsStay) { nav.navigate(Routes.GUIDES) },
            Entry("Харитаи сулук", "Роҳи чароғҳо: ҳар сабақ як чароғ", Icons.Filled.AutoAwesome) { nav.navigate(Routes.pathMap(container.settings.value.activeTariqa)) },
            Entry("Роҳи наздикӣ ва вазифаи ҳаррӯза", "Чӣ гуна зудтар ба Ҳақ расид", Icons.Filled.Route) { nav.navigate(Routes.article("path_faster")) },
            Entry("Ҷадвали вирдҳои рӯзона", "Ҳар рӯз худ ба худ нав мешавад", Icons.Filled.Checklist) { nav.navigate(Routes.WIRD) },
            Entry("Зикрҳо аз рӯи сабақ", "Кадом зикр дар кадом сабақ", Icons.Filled.TableRows) { nav.navigate(Routes.ZIKR_TABLE) },
            Entry("Машоих ва силсилаҳо", "Занҷираи тариқатҳо ва шайхони бузург", Icons.Filled.AccountTree) { nav.navigate(Routes.SHEIKHS) },
            Entry("Китобхона ва ҳикояҳои ирфонӣ", "Ҳикояҳои машоих, латоиф ва аврод бо манбаъ", Icons.Filled.AutoStories) { nav.navigate(Routes.IRFANI_LIBRARY) },
            Entry("Донишнома", "Тариқат, муроқиба, хатм, одоб", Icons.Filled.Spa) { nav.navigate(Routes.ENCYCLOPEDIA) },
            Entry("Дафтари мурид", "Аҳвол, рӯёҳо ва андешаҳо", Icons.Filled.EditNote) { nav.navigate(Routes.JOURNAL) },
        ),
        "Абзорҳо" to listOf(
            Entry("Интихобшудаҳо", "Дуо, сура ва мақолаҳои ★", Icons.Filled.Star) { nav.navigate(Routes.FAVORITES) },
            Entry("Тақвими ҳиҷрӣ", "Рӯзҳои муборак ва рӯзаҳои нафл", Icons.Filled.CalendarMonth) { nav.navigate(Routes.CALENDAR) },
            Entry("Садоҳо", "Най, баҳр, борон ва садоҳои худатон", Icons.Filled.LibraryMusic) { nav.navigate(Routes.SOUNDS) },
            Entry("Танзимот ва нусхаи эҳтиётӣ", "Садо, ҳарф, нигоҳ доштани пешрафт", Icons.Filled.Settings) { nav.navigate(Routes.SETTINGS) },
            Entry("Дар бораи барнома", "Манбаъҳо ва огоҳии муҳим", Icons.Filled.Info) { nav.navigate(Routes.article("about_app")) },
        ),
    )
    Column(Modifier.fillMaxWidth()) {
        SulukTopBar("Ҳамаи бахшҳо", actions = {
            IconButton(onClick = { nav.navigate(Routes.SETTINGS) }) { Icon(Icons.Filled.Settings, contentDescription = "Танзимот", tint = SulukColors.Gold) }
        })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                // the search field is a door to the search screen
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SulukColors.Emerald)
                        .border(1.dp, SulukColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .clickable { nav.navigate(Routes.SEARCH) }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = SulukColors.Gold)
                    Spacer(Modifier.width(10.dp))
                    Text("Ҷустуҷӯ дар ҳамаи бахшҳо ва оятҳо", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Muted)
                }
            }
            item { PalettePicker(SulukPalette.from(extra.palette)) { p -> container.extra.update { it.copy(palette = p.name) } } }
            groups.forEach { (title, entries) ->
                item { SectionTitle(title) }
                entries.chunked(2).forEach { row ->
                    item {
                        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { e -> MenuTile(e.title, e.subtitle, e.icon, Modifier.weight(1f).fillMaxHeight(), e.go) }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/** A tile of the menu: icon, name and one line about it. */
@Composable
private fun MenuTile(title: String, subtitle: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(SulukColors.EmeraldMid, SulukColors.Emerald, SulukColors.EmeraldDeep)))
            .border(1.dp, Brush.linearGradient(listOf(SulukColors.Gold.copy(alpha = 0.45f), SulukColors.Gold.copy(alpha = 0.08f))), shape)
            .clickable(onClick = onClick)
            .padding(13.dp),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(Brush.radialGradient(listOf(SulukColors.Gold.copy(alpha = 0.38f), SulukColors.Gold.copy(alpha = 0.07f))), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = SulukColors.GoldLight) }
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Composable
private fun NextPrayerCard(nav: NavHostController) {
    val place = rememberPlace()
    var now by remember { mutableStateOf(java.time.LocalTime.now(place.zone)) }
    LaunchedEffect(place) {
        while (true) {
            now = java.time.LocalTime.now(place.zone)
            kotlinx.coroutines.delay(30_000)
        }
    }
    val today = java.time.LocalDate.now(place.zone)
    val times = remember(place, today) { PrayerTimes.calculate(today, place.lat, place.lng, place.zone) }
    val (name, time) = nextPrayer(times, now)
    val mins = ((time.toSecondOfDay() - now.toSecondOfDay() + 86400) % 86400) / 60
    GoldCard(Modifier.padding(horizontal = 16.dp), onClick = { nav.navigate(Routes.PRAYER_TIMES) }, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Mosque, contentDescription = null, tint = SulukColors.GoldLight)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("$name · ${"%02d:%02d".format(time.hour, time.minute)}", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                Text("${place.name} · баъд аз ${mins / 60} с ${mins % 60} д", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SulukColors.Gold)
        }
    }
}

@Composable
private fun WeekChart() {
    val c = LocalAppContainer.current
    val stats by c.recentStats.collectAsStateWithLifecycle(initialValue = emptyList())
    val days = remember(stats) {
        val map = stats.associate { it.date to it.zikrCount }
        (13 downTo 0).map { java.time.LocalDate.now().minusDays(it.toLong()) }.map { d -> d to (map[d.toString()] ?: 0) }
    }
    val max = (days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    GoldCard(Modifier.padding(horizontal = 16.dp)) {
        Text("Зикр дар 14 рӯзи охир", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEach { (d, v) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    val h = (90f * v / max).coerceAtLeast(if (v > 0) 4f else 2f)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(h.dp)
                            .background(
                                if (d == java.time.LocalDate.now()) SulukColors.GoldLight else SulukColors.Gold.copy(alpha = if (v > 0) 0.7f else 0.18f),
                                RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                            ),
                    )
                    Text("${d.dayOfMonth}", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                }
            }
        }
        Text("Ҳадди аксар: $max · Ҳамагӣ дар 14 рӯз: ${days.sumOf { it.second }}", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
    }
}


// --- Animated home ----------------------------------------------------------------------

private object HomeIntro {
    /** The entrance animation plays once per app start, not every time the home tab returns. */
    var played = false
}

/** Said once: a lesson that had opened by itself has been closed again. */
@Composable
private fun MurshidNotice() {
    val c = LocalAppContainer.current
    val s by c.murshid.state.collectAsStateWithLifecycle()
    if (s.notice.isEmpty()) return
    GoldCard(Modifier.padding(horizontal = 16.dp)) {
        Text(s.notice, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
        TextButton(onClick = { c.murshid.update { it.copy(notice = "") } }, modifier = Modifier.align(Alignment.End)) { Text("Фаҳмидам", color = SulukColors.Gold) }
    }
}

private data class HomeEntry(val title: String, val icon: ImageVector, val isNew: Boolean = false, val go: () -> Unit)

private data class HomeSectionData(val title: String, val subtitle: String, val accent: Color, val items: List<HomeEntry>)

/** The sky of this hour over an old town of Movarounnahr; sun, moon and lights follow the prayer times of the city. */
@Composable
private fun AnimatedHeader() {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val place = rememberPlace()
    val light by produceState<DayLight?>(null, place) {
        while (true) {
            val now = java.time.ZonedDateTime.now(place.zone)
            val t = PrayerTimes.calculate(now.toLocalDate(), place.lat, place.lng, place.zone)
            fun m(x: java.time.LocalTime) = x.hour * 60f + x.minute
            val isha = m(t.isha).let { if (it < m(t.maghrib)) it + 1440f else it }
            value = DayLight(m(now.toLocalTime()), m(t.fajr), m(t.sunrise), m(t.asr), m(t.maghrib), isha.coerceAtMost(1439f))
            kotlinx.coroutines.delay(60_000)
        }
    }
    val lunarDay = remember(extra.hijriOffset) { hijriToday(extra.hijriOffset).get(java.time.temporal.ChronoField.DAY_OF_MONTH) }
    val clock = rememberClock()
    val ground = SulukColors.EmeraldNight
    Box(
        Modifier
            .fillMaxWidth()
            .height(300.dp),
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    // the ground melts into the page instead of ending with a line
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = size.height * 0.88f, endY = size.height),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            light?.let { drawSkyHeader(it, lunarDay, clock(), ground, size.width / 400f) }
        }
        val soft = Shadow(Color.Black.copy(alpha = 0.75f), blurRadius = 16f)
        Column(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ", style = arabicStyle(1f, 19f).copy(shadow = soft))
            Text("Сулуки Ирфонӣ", style = MaterialTheme.typography.displaySmall.copy(shadow = soft), color = SulukColors.GoldLight)
            Text(
                DateUtil.formatToday() + "  ·  " + hijriLabel(hijriToday(extra.hijriOffset)),
                style = MaterialTheme.typography.labelLarge.copy(shadow = soft),
                color = SulukColors.Ivory,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HomeSection(sec: HomeSectionData, firstIndex: Int) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 4.dp, height = 22.dp).background(sec.accent, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(sec.title, style = MaterialTheme.typography.titleLarge, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                Text(sec.subtitle, style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
            }
        }
        Spacer(Modifier.height(8.dp))
        sec.items.chunked(3).forEachIndexed { r, row ->
            Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { k, e -> AnimatedTile(e, sec.accent, firstIndex + r * 3 + k, Modifier.weight(1f)) }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2500)
        HomeIntro.played = true
    }
}

@Composable
private fun AnimatedTile(e: HomeEntry, accent: Color, index: Int, modifier: Modifier) {
    val appear = remember { Animatable(if (HomeIntro.played) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (appear.value < 1f) {
            kotlinx.coroutines.delay(45L * index)
            appear.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .height(108.dp)
            .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 60f
                val sc = 0.9f + 0.1f * appear.value
                scaleX = sc
                scaleY = sc
            }
            .clip(shape)
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.24f), SulukColors.Emerald, SulukColors.EmeraldDeep)))
            .border(1.dp, Brush.linearGradient(listOf(accent.copy(alpha = 0.7f), SulukColors.Gold.copy(alpha = 0.12f))), shape)
            .clickable(onClick = e.go)
            .padding(8.dp),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                Modifier
                    .size(42.dp)
                    .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.08f))), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(e.icon, contentDescription = null, tint = SulukColors.Ivory, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                e.title,
                style = MaterialTheme.typography.labelLarge,
                color = SulukColors.Ivory,
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 15.sp,
            )
        }
        if (e.isNew) {
            Text(
                "нав",
                style = MaterialTheme.typography.labelSmall,
                color = SulukColors.EmeraldNight,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(SulukColors.GoldLight, RoundedCornerShape(8.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun VocabQuickCard(nav: NavHostController) {
    val c = LocalAppContainer.current
    val p by c.vocab.state.collectAsStateWithLifecycle()
    GoldCard(Modifier.padding(horizontal = 16.dp), onClick = { nav.navigate(Routes.VOCAB) }, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                ProgressRing(p.newToday.toFloat() / p.dailyGoal.coerceAtLeast(1), Modifier.size(50.dp), stroke = 5.dp, color = SulukColors.Jade)
                Icon(Icons.Filled.School, contentDescription = null, tint = SulukColors.GoldLight)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Калимаҳои Қуръон", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                Text(
                    if (p.learnedCount == 0) "470 калима — 80% Қуръон. Ҳар рӯз 10 калима бо овози қорӣ."
                    else "Имрӯз ${p.newToday}/${p.dailyGoal} · ${p.learnedCount} калима омӯхтед · 🔥 ${p.streak}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SulukColors.Gold)
        }
    }
}

/** «Нури рӯз»: a hadith for today (from the Forty of an-Nawawi and the Forty Qudsi) and the wisdom of the day. */
@Composable
private fun DailyLightCard(nav: NavHostController) {
    val c = LocalAppContainer.current
    val h by produceState<tj.suluki.irfoni.data.hadith.TranslatedHadith?>(null) {
        val all = c.hadith.translated("nawawi") + c.hadith.translated("qudsi")
        value = all[(java.time.LocalDate.now().toEpochDay() % all.size).toInt()]
    }
    val hd = h ?: return
    GoldCard(Modifier.padding(horizontal = 16.dp), highlight = true, onClick = { nav.navigate(Routes.hadith(hd.collection, hd.number)) }) {
        Text("Нури рӯз · ҳадис", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
        Text(hd.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
        Spacer(Modifier.height(4.dp))
        Text(
            hd.tajik,
            style = MaterialTheme.typography.bodyMedium,
            color = SulukColors.Ivory,
            maxLines = 4,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        Text(hd.source, style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
    }
}
