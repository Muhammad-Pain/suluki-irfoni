package tj.suluki.irfoni.presentation.home

import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material.icons.filled.Mosque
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
import tj.suluki.irfoni.presentation.components.NavRow
import tj.suluki.irfoni.presentation.components.Tile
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
        item { AnimatedHeader() }
        item { NextPrayerCard(nav) }
        item { TariqaSwitcher(selected = tariqa, onSelect = vm::selectTariqa) }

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

        item { VocabQuickCard(nav) }
        item { DailyLightCard(nav) }
        val currentNumber = progress?.current?.lesson?.number ?: 1
        val sections = listOf(
            HomeSectionData(
                "Роҳи ирфон", "Сулук, зикр ва суҳбати пирон", SulukColors.Gold,
                listOf(
                    HomeEntry("Сабақҳои сулук", Icons.Filled.AutoStories) { nav.navigateTab(Routes.LESSONS) },
                    HomeEntry("Муроқиба ва най", Icons.Filled.Visibility) { nav.navigate(Routes.tasbih(tariqa, currentNumber, 2)) },
                    HomeEntry("Силсилаи зикрҳо", Icons.Filled.Autorenew, isNew = true) { nav.navigate(Routes.ZIKR_FLOWS) },
                    HomeEntry("Роҳи наздикӣ", Icons.Filled.Route) { nav.navigate(Routes.article("path_faster")) },
                    HomeEntry("Машоих ва силсила", Icons.Filled.AccountTree) { nav.navigate(Routes.SHEIKHS) },
                    HomeEntry("Китобҳои бузургон", Icons.Filled.LocalLibrary, isNew = true) { nav.navigate(Routes.articles("MASTERS")) },
                    HomeEntry("Вирди ҳаррӯза", Icons.Filled.Checklist) { nav.navigate(Routes.WIRD) },
                    HomeEntry("Қиссаҳо", Icons.Filled.HistoryEdu, isNew = true) { nav.navigate(Routes.STORIES) },
                    HomeEntry("Дафтари мурид", Icons.Filled.EditNote) { nav.navigate(Routes.JOURNAL) },
                ),
            ),
            HomeSectionData(
                "Қуръон", "Хондан, фаҳмидан ва хатм", SulukColors.Jade,
                listOf(
                    HomeEntry("Қуръон калима ба калима", Icons.AutoMirrored.Filled.MenuBook) { nav.navigateTab(Routes.QURAN) },
                    HomeEntry("Калимаҳои Қуръон", Icons.Filled.School, isNew = true) { nav.navigate(Routes.VOCAB) },
                    HomeEntry("Хондан аз алиф", Icons.Filled.Translate) { nav.navigate(Routes.COURSE) },
                    HomeEntry("Таҷвид", Icons.Filled.RecordVoiceOver) { nav.navigate(Routes.TAJWID) },
                    HomeEntry("Хатми Қуръон", Icons.Filled.TaskAlt, isNew = true) { nav.navigate(Routes.KHATM_QURAN) },
                    HomeEntry("Дуруду хатмҳо", Icons.Filled.AutoAwesome) { nav.navigate(Routes.PRAYERS) },
                ),
            ),
            HomeSectionData(
                "Ибодат", "Намоз, зикр ва дуо", Color(0xFF6FC8E8),
                listOf(
                    HomeEntry("Намоз", Icons.Filled.Mosque) { nav.navigate(Routes.NAMAZ) },
                    HomeEntry("Вақти намоз ва қибла", Icons.Filled.Explore) { nav.navigate(Routes.PRAYER_TIMES) },
                    HomeEntry("Зикри баъди намоз", Icons.Filled.Grain, isNew = true) { nav.navigate(Routes.zikrFlow("after_prayer")) },
                    HomeEntry("Тасбеҳ ва 99 ном", Icons.Filled.SelfImprovement) { nav.navigateTab(Routes.ZIKR) },
                    HomeEntry("Дуоҳо", Icons.Filled.FrontHand) { nav.navigate(Routes.DUAS) },
                    HomeEntry("Субҳ ва шом", Icons.Filled.WbTwilight, isNew = true) { nav.navigate(Routes.zikrFlow("morning")) },
                ),
            ),
            HomeSectionData(
                "Илм", "Ҳадис, фиқҳ ва маросим", Color(0xFFFFB86B),
                listOf(
                    HomeEntry("Ҳаёти Расулуллоҳ (с)", Icons.Filled.LightMode, isNew = true) { nav.navigate(Routes.storyList("sira")) },
                    HomeEntry("Ҳадисҳо", Icons.Filled.FormatQuote, isNew = true) { nav.navigate(Routes.HADITH) },
                    HomeEntry("Фиқҳи ҳанафӣ", Icons.Filled.Gavel, isNew = true) { nav.navigate(Routes.articles("FIQH")) },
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
            Entry("Роҳи наздикӣ ва вазифаи ҳаррӯза", "Чӣ гуна зудтар ба Ҳақ расид", Icons.Filled.Route) { nav.navigate(Routes.article("path_faster")) },
            Entry("Ҷадвали вирдҳои рӯзона", "Ҳар рӯз худ ба худ нав мешавад", Icons.Filled.Checklist) { nav.navigate(Routes.WIRD) },
            Entry("Зикрҳо аз рӯи сабақ", "Кадом зикр дар кадом сабақ", Icons.Filled.TableRows) { nav.navigate(Routes.ZIKR_TABLE) },
            Entry("Машоих ва силсилаҳо", "Занҷираи тариқатҳо ва шайхони бузург", Icons.Filled.AccountTree) { nav.navigate(Routes.SHEIKHS) },
            Entry("Китобхона ва ҳикояҳои ирфонӣ", "Ҳикояҳои машоих, латоиф ва аврод бо манбаъ", Icons.Filled.AutoStories) { nav.navigate(Routes.IRFANI_LIBRARY) },
            Entry("Донишнома", "Тариқат, муроқиба, хатм, одоб", Icons.Filled.Spa) { nav.navigate(Routes.ENCYCLOPEDIA) },
            Entry("Дафтари мурид", "Аҳвол, рӯёҳо ва андешаҳо", Icons.Filled.EditNote) { nav.navigate(Routes.JOURNAL) },
        ),
        "Абзорҳо" to listOf(
            Entry("Ҷустуҷӯи умумӣ", "Дар ҳамаи бахшҳо ва оятҳо", Icons.Filled.Search) { nav.navigate(Routes.SEARCH) },
            Entry("Интихобшудаҳо", "Дуо, сура ва мақолаҳои ★", Icons.Filled.Star) { nav.navigate(Routes.FAVORITES) },
            Entry("Тақвими ҳиҷрӣ", "Рӯзҳои муборак ва рӯзаҳои нафл", Icons.Filled.CalendarMonth) { nav.navigate(Routes.CALENDAR) },
            Entry("Танзимот ва нусхаи эҳтиётӣ", "Садо, ҳарф, нигоҳ доштани пешрафт", Icons.Filled.Settings) { nav.navigate(Routes.SETTINGS) },
            Entry("Дар бораи барнома", "Манбаъҳо ва огоҳии муҳим", Icons.Filled.Info) { nav.navigate(Routes.article("about_app")) },
        ),
    )
    Column(Modifier.fillMaxWidth()) {
        SulukTopBar("Дигар", actions = {
            IconButton(onClick = { nav.navigate(Routes.SEARCH) }) { Icon(Icons.Filled.Search, contentDescription = "Ҷустуҷӯ", tint = SulukColors.Gold) }
        })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            groups.forEach { (title, entries) ->
                item { SectionTitle(title) }
                entries.forEach { e -> item { NavRow(e.title, e.subtitle, e.icon, e.go) } }
            }
        }
    }
}

@Composable
private fun NextPrayerCard(nav: NavHostController) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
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
            Text(hijriLabel(hijriToday(extra.hijriOffset)), style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold, textAlign = TextAlign.End, modifier = Modifier.width(110.dp))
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

private data class HomeEntry(val title: String, val icon: ImageVector, val isNew: Boolean = false, val go: () -> Unit)

private data class HomeSectionData(val title: String, val subtitle: String, val accent: Color, val items: List<HomeEntry>)

@Composable
private fun AnimatedHeader() {
    val inf = rememberInfiniteTransition(label = "header")
    val rot by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(90_000, easing = LinearEasing)), label = "rot")
    val pulse by inf.animateFloat(0.45f, 1f, infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val twinkle by inf.animateFloat(0f, 6.2832f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "twinkle")
    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(230.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val r = size.minDimension * 0.40f
            drawCircle(
                Brush.radialGradient(listOf(SulukColors.Gold.copy(alpha = 0.30f * pulse), Color.Transparent), center = c, radius = r * 1.6f),
                radius = r * 1.6f,
                center = c,
            )
            val stroke = Stroke(width = 1.4.dp.toPx())
            for (layer in 0..1) {
                val side = if (layer == 0) r * 1.55f else r * 1.05f
                val a = if (layer == 0) 0.55f else 0.35f
                val turn = if (layer == 0) rot else -rot * 1.5f
                for (k in 0..1) {
                    rotate(turn + 45f * k, c) {
                        drawRect(
                            SulukColors.Gold.copy(alpha = a * (0.6f + 0.4f * pulse)),
                            topLeft = Offset(c.x - side / 2, c.y - side / 2),
                            size = Size(side, side),
                            style = stroke,
                        )
                    }
                }
            }
            drawCircle(SulukColors.Gold.copy(alpha = 0.35f), radius = r * 1.12f, center = c, style = Stroke(width = 1.dp.toPx()))
            // twinkling lights around the medallion
            for (i in 0 until 24) {
                val ang = (i / 24f) * 6.2832f + rot / 57.3f * 0.25f
                val rr = r * (1.25f + 0.08f * kotlin.math.sin(twinkle * 2 + i))
                val p = Offset(c.x + rr * kotlin.math.cos(ang), c.y + rr * kotlin.math.sin(ang))
                val al = 0.25f + 0.6f * ((kotlin.math.sin(twinkle + i * 1.7f) + 1f) / 2f)
                drawCircle(SulukColors.GoldLight.copy(alpha = al), radius = (if (i % 3 == 0) 2.6f else 1.6f).dp.toPx(), center = p)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ArabicText("بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ", size = 20f)
            Text("Сулуки Ирфонӣ", style = MaterialTheme.typography.displaySmall, color = SulukColors.GoldLight, fontWeight = FontWeight.SemiBold)
            Text("Ҷалол-ул-қулуб · Вазоифи сулук", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Muted)
            Spacer(Modifier.height(4.dp))
            Text(
                DateUtil.formatToday() + "  ·  " + DateUtil.hijriToday(),
                style = MaterialTheme.typography.labelMedium,
                color = SulukColors.Gold.copy(alpha = 0.85f),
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
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.22f), Color(0xFF0A3327), Color(0xFF072219))))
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
