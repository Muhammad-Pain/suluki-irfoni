package tj.suluki.irfoni.presentation.extra

import androidx.compose.runtime.produceState
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import tj.suluki.irfoni.data.content.ContentRegistry
import tj.suluki.irfoni.data.content.HijriEvents
import tj.suluki.irfoni.data.content.NamazTypes
import tj.suluki.irfoni.data.content.Sheikhs
import tj.suluki.irfoni.data.content.Silsilas
import tj.suluki.irfoni.data.quran.Ayah
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.components.ChoiceChips
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.NavRow
import tj.suluki.irfoni.presentation.components.SearchField
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.zikr.foldTj
import tj.suluki.irfoni.util.DateUtil
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

@Composable
fun SheikhsScreen(nav: NavHostController) {
    var tab by rememberSaveable { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Машоих ва силсила", onBack = { nav.popBackStack() })
        val tabs = Tariqa.entries.map { it.title } + "Шайхони бузург"
        ChoiceChips(tabs.indices.toList(), tab, { tabs[it] }, { tab = it })
        if (tab < Tariqa.entries.size) {
            val s = Silsilas.first { it.tariqa == Tariqa.entries[tab] }
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                item {
                    GoldCard(highlight = true) {
                        Text(s.title, style = MaterialTheme.typography.titleLarge, color = SulukColors.GoldLight)
                        Spacer(Modifier.height(6.dp))
                        Text(s.intro, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Ба болои ҳар ном пахш кунед: кӣ буд, кай ва дар чӣ ҳол нисбат (мақом) гирифт ва ба кӣ супурд.",
                            style = MaterialTheme.typography.labelMedium,
                            color = SulukColors.Gold,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                itemsIndexed(s.links) { i, l ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { nav.navigate(Routes.person(s.tariqa, i)) },
                    ) {
                        Column(Modifier.width(34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(if (i == 0) Color.Transparent else SulukColors.Gold.copy(alpha = 0.5f)),
                            )
                            Box(
                                Modifier
                                    .size(14.dp)
                                    .background(if (i == 0) SulukColors.GoldLight else SulukColors.Gold, CircleShape),
                            )
                            Box(
                                Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(if (i == s.links.lastIndex) Color.Transparent else SulukColors.Gold.copy(alpha = 0.5f)),
                            )
                        }
                        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                            Text("${i + 1}. ${l.name}", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                            if (l.years.isNotBlank()) Text(l.years, style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
                            if (l.note.isNotBlank()) Text(l.note, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Тарҷумаи ҳол",
                            tint = SulukColors.GoldDim,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                }
                item {
                    Text(
                        "Дар баъзе шаҷараҳо тартиб ва таърихҳо андаке фарқ мекунанд. «в.» — соли вафот (мелодӣ).",
                        style = MaterialTheme.typography.bodySmall,
                        color = SulukColors.Muted,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Sheikhs, key = { it.name }) { sh ->
                    val place = firstChainPlace(sh.name)
                    GoldCard(onClick = place?.let { pl -> { nav.navigate(Routes.person(pl.first, pl.second)) } }) {
                        Text(sh.name, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                        Text("${sh.years} · ${sh.place} · ${sh.tariqa}", style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
                        Spacer(Modifier.height(6.dp))
                        Text(sh.bio, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                        if (sh.saying.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("«${sh.saying}»", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = SulukColors.GoldLight)
                        }
                    }
                }
            }
        }
    }
}

private val HijriMonths = listOf(
    "Муҳаррам", "Сафар", "Рабеъ-ул-аввал", "Рабеъ-ус-сонӣ", "Ҷумод-ул-аввал", "Ҷумод-ус-сонӣ",
    "Раҷаб", "Шаъбон", "Рамазон", "Шаввол", "Зулқаъда", "Зулҳиҷҷа",
)

fun hijriToday(offset: Int): HijrahDate = HijrahDate.from(LocalDate.now().plusDays(offset.toLong()))

fun hijriLabel(h: HijrahDate): String =
    "${h.get(ChronoField.DAY_OF_MONTH)} ${HijriMonths[h.get(ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(ChronoField.YEAR)} ҳ."

/** Next Gregorian date of a Hijri month/day (Umm al-Qura calendar, as in java.time). */
private fun nextGregorian(month: Int, day: Int, offset: Int): LocalDate? = runCatching {
    val today = hijriToday(offset)
    var y = today.get(ChronoField.YEAR)
    repeat(2) {
        val h = HijrahChronology.INSTANCE.date(y, month, day)
        val g = LocalDate.from(h).minusDays(offset.toLong())
        if (!g.isBefore(LocalDate.now())) return@runCatching g
        y++
    }
    null
}.getOrNull()

@Composable
fun CalendarScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val today = remember(extra.hijriOffset) { hijriToday(extra.hijriOffset) }
    val events = remember(extra.hijriOffset) {
        HijriEvents.mapNotNull { e -> nextGregorian(e.month, e.day, extra.hijriOffset)?.let { e to it } }.sortedBy { it.second }
    }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Тақвими ҳиҷрӣ", onBack = { nav.popBackStack() })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GoldCard(highlight = true) {
                    Text("Имрӯз", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                    Text(hijriLabel(today), style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                    Text(DateUtil.formatDate(LocalDate.now()), style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                    val d = today.get(ChronoField.DAY_OF_MONTH)
                    if (d in 13..15) Text("Айёми биз — рӯзаи нафл мустаҳаб аст", style = MaterialTheme.typography.bodySmall, color = SulukColors.Jade)
                    Spacer(Modifier.height(8.dp))
                    Text("Ислоҳи сана (аз рӯи дидани ҳилол дар маҳал):", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                    ChoiceChips(listOf(-2, -1, 0, 1, 2), extra.hijriOffset, { if (it > 0) "+$it" else "$it" }, { v -> c.extra.update { it.copy(hijriOffset = v) } })
                }
            }
            item { SectionTitle("Рӯзҳои муборак") }
            items(events, key = { "${it.first.month}_${it.first.day}" }) { (e, g) ->
                val days = ChronoUnit.DAYS.between(LocalDate.now(), g)
                GoldCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                            Text("${e.day} ${HijriMonths[e.month - 1]} · ${DateUtil.formatDate(g)}", style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
                        }
                        Text(if (days == 0L) "имрӯз" else "$days рӯз", style = MaterialTheme.typography.labelLarge, color = if (days <= 3) SulukColors.Jade else SulukColors.GoldLight)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(e.note, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                }
            }
            item {
                Text(
                    "Тақвим аз рӯи ҳисоби Умм-ул-Қуро аст; оғози моҳҳо дар Тоҷикистон аз рӯи дидани ҳилол эълон мешавад — бо Шӯрои уламо муқоиса кунед.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
        }
    }
}

@Composable
fun FavoritesScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val favs by c.favorites.all.collectAsStateWithLifecycle(initialValue = emptyList())
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Интихобшудаҳо", onBack = { nav.popBackStack() })
        if (favs.isEmpty()) {
            EmptyState("Ҳоло чизе нест. Дар дуо, зикр, сура ё мақола тугмаи ★-ро пахш кунед.")
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(favs, key = { it.id }) { f ->
                NavRow(f.title, kindLabel(f.kind), Icons.Filled.Star, {
                    when (f.kind) {
                        "prayer" -> nav.navigate(Routes.prayer(f.id))
                        "surah" -> nav.navigate(Routes.surah(f.id.removePrefix("surah_").toIntOrNull() ?: 1, 1))
                        "article" -> nav.navigate(Routes.article(f.id))
                        "story" -> nav.navigate(Routes.story(f.id.removePrefix("story_")))
                        "hadith" -> {
                            // ids: hadith_<collection>_<number>
                            val parts = f.id.removePrefix("hadith_").split('_')
                            val col = parts.getOrNull(0) ?: "nawawi"
                            val n = parts.getOrNull(1)?.toIntOrNull() ?: 1
                            if (col == "nawawi" || col == "qudsi") nav.navigate(Routes.hadith(col, n)) else nav.navigate(Routes.hadithBooks(col))
                        }
                    }
                })
            }
        }
    }
}

private fun kindLabel(kind: String) = when (kind) {
    "prayer" -> "Дуо ва зикр"
    "surah" -> "Сура"
    "article" -> "Мақола"
    "hadith" -> "Ҳадис"
    "story" -> "Қисса"
    else -> ""
}

private data class Hit(val title: String, val subtitle: String, val kind: String, val go: () -> Unit)

@Composable
fun GlobalSearchScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    var query by rememberSaveable { mutableStateOf("") }
    var ayahHits by remember { mutableStateOf<List<Ayah>>(emptyList()) }
    LaunchedEffect(query) {
        delay(350)
        ayahHits = if (query.trim().length >= 3) c.quran.search(query, 30) else emptyList()
    }
    val storyBook by produceState<tj.suluki.irfoni.data.stories.StoryBook?>(null) { value = c.stories.book() }
    val hits = remember(query, storyBook) {
        val q = query.trim().foldTj()
        if (q.length < 2) emptyList() else buildList {
            ContentRegistry.allPrayers.filter { it.title.foldTj().contains(q) || it.reading.foldTj().contains(q) || it.meaning.foldTj().contains(q) || it.group.foldTj().contains(q) }
                .take(40).forEach { p -> add(Hit(p.title, p.group.ifBlank { p.category.name }, "Дуо ва зикр") { nav.navigate(Routes.prayer(p.id)) }) }
            Tariqa.entries.forEach { t ->
                ContentRegistry.lessons(t).filter { it.title.foldTj().contains(q) || it.reading.foldTj().contains(q) || it.description.foldTj().contains(q) }
                    .take(15).forEach { l -> add(Hit("${t.title} · ${l.number}. ${l.title}", l.stage, "Сабақ") { nav.navigate(Routes.lesson(t, l.number)) }) }
            }
            ContentRegistry.allArticles.filter { it.title.foldTj().contains(q) || it.body.foldTj().contains(q) }
                .take(20).forEach { a -> add(Hit(a.title, a.summary, "Мақола") { nav.navigate(Routes.article(a.id)) }) }
            NamazTypes.filter { it.title.foldTj().contains(q) || it.situation.foldTj().contains(q) }
                .forEach { n -> add(Hit(n.title, n.rakats, "Намоз") { nav.navigate(Routes.namaz(n.id)) }) }
            c.quran.index.filter { it.name.foldTj().contains(q) || it.meaning.foldTj().contains(q) }
                .forEach { s -> add(Hit("Сураи ${s.name}", "${s.meaning} · ${s.ayahCount} оят", "Қуръон") { nav.navigate(Routes.surah(s.number, 1)) }) }
            storyBook?.stories?.filter { it.title.foldTj().contains(q) || it.body.foldTj().contains(q) }
                ?.take(20)?.forEach { st -> add(Hit(st.title, st.group, "Қисса") { nav.navigate(Routes.story(st.id)) }) }
            Sheikhs.filter { it.name.foldTj().contains(q) || it.bio.foldTj().contains(q) }
                .forEach { s -> add(Hit(s.name, s.years, "Машоих") { nav.navigate(Routes.SHEIKHS) }) }
        }
    }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Ҷустуҷӯи умумӣ", onBack = { nav.popBackStack() })
        SearchField(query, { query = it }, "Дуо, зикр, сабақ, сура, оят, намоз…")
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(hits) { h ->
                NavRow(h.title, "${h.kind} · ${h.subtitle}", null, h.go)
            }
            if (ayahHits.isNotEmpty()) {
                item { SectionTitle("Оятҳо") }
                items(ayahHits, key = { "a_${it.global}" }) { a ->
                    val s = c.quran.info(a.surah)
                    GoldCard(onClick = { nav.navigate(Routes.surah(a.surah, a.number)) }, padding = 12.dp) {
                        Text("${s?.name} ${a.surah}:${a.number}", style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
                        Text(a.meaning, style = MaterialTheme.typography.bodySmall, color = SulukColors.Ivory, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (query.trim().length >= 2 && hits.isEmpty() && ayahHits.isEmpty()) item { EmptyState("Чизе ёфт нашуд") }
        }
    }
}
