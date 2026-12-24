package tj.suluki.irfoni.presentation.zikr

import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import tj.suluki.irfoni.data.content.ContentRegistry
import tj.suluki.irfoni.data.content.DuaGroups
import tj.suluki.irfoni.data.content.Duroods
import tj.suluki.irfoni.domain.model.PrayerItem
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.components.ChoiceChips
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.SearchField
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle

internal fun String.foldTj() = lowercase()
    .replace('ҳ', 'х').replace('ҷ', 'ч').replace('қ', 'к').replace('ӯ', 'у').replace('ӣ', 'и').replace('ғ', 'г').replace('ё', 'е')
    .replace("-", "").replace("ъ", "")

private fun matches(p: PrayerItem, q: String): Boolean {
    if (q.isBlank()) return true
    val f = q.trim().foldTj()
    return p.title.foldTj().contains(f) || p.reading.foldTj().contains(f) || p.meaning.foldTj().contains(f) ||
        p.group.foldTj().contains(f) || p.purpose.foldTj().contains(f)
}

@Composable
private fun PrayerRow(p: PrayerItem, onClick: () -> Unit) {
    val c = LocalAppContainer.current
    val settings by c.settings.collectAsStateWithLifecycle()
    GoldCard(onClick = onClick, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(p.reading, style = MaterialTheme.typography.bodySmall, color = SulukColors.GoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(p.meaning, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    p.arabic.take(28) + if (p.arabic.length > 28) "…" else "",
                    style = arabicStyle(settings.arabicScale * 0.8f, 20f).copy(textAlign = TextAlign.End),
                    maxLines = 1,
                    modifier = Modifier.width(120.dp),
                )
                Text("× ${p.recommendedCount}", style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
            }
        }
    }
}

/** «Зикр» tab: the murid tasbih plus every zikr, the 99 Names and duroods with meanings and counts. */
@Composable
fun ZikrHubScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val settings by c.settings.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val source: List<PrayerItem> = when (tab) {
        0 -> ContentRegistry.allZikrs
        1 -> ContentRegistry.asmaItems
        else -> Duroods
    }
    val shown = remember(tab, query) { source.filter { matches(it, query) } }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Тасбеҳ ва зикр")
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GoldCard(Modifier.weight(1f), highlight = true, padding = 12.dp, onClick = { nav.navigate(Routes.tasbih(settings.activeTariqa, -1, 0)) }) {
                Icon(Icons.Filled.SelfImprovement, contentDescription = null, tint = SulukColors.GoldLight)
                Text("Зикри сабақ", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                Text("Мурид ва зарбаи қалб", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 1)
            }
            GoldCard(Modifier.weight(1f), padding = 12.dp, onClick = { nav.navigate(Routes.GUIDES) }) {
                Icon(Icons.Filled.Visibility, contentDescription = null, tint = SulukColors.GoldLight)
                Text("Муроқиба", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                Text("Бо роҳнамо, нур ва най", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 1)
            }
        }
        tj.suluki.irfoni.presentation.living.LivingBanner(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp), compact = true) { nav.navigate(Routes.living()) }
        GoldCard(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
            padding = 12.dp,
            onClick = { nav.navigate(Routes.ZIKR_FLOWS) },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Autorenew, contentDescription = null, tint = SulukColors.GoldLight)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Силсилаи зикрҳо — худкор", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                    Text("Баъди намоз: Оят-ул-курсӣ → 33 субҳоналлоҳ → … худ ба худ мегузарад", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 2)
                }
            }
        }
        ChoiceChips(listOf(0, 1, 2), tab, { listOf("Ҳамаи зикрҳо", "99 номи Аллоҳ", "Дурудҳо")[it] }, { tab = it })
        SearchField(query, { query = it }, "Ҷустуҷӯ: калима, маъно…")
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (tab == 1) {
                item {
                    Text(
                        "Шумораи зикри ҳар исм ба арзиши абҷади он баробар аст — ин одати машоих аст, на ҳукми шаръӣ. «Аллоҳро исмҳои некӯст, Ӯро бо онҳо бихонед» (Аъроф, 180). «Аллоҳ 99 ном дорад; ҳар кӣ онҳоро ҳифз кунад, ба биҳишт медарояд» (Бухорӣ 2736).",
                        style = MaterialTheme.typography.bodySmall,
                        color = SulukColors.Muted,
                    )
                }
            }
            var lastGroup = ""
            shown.forEach { p ->
                if (tab == 0 && p.group != lastGroup) {
                    lastGroup = p.group
                    item(key = "g_${p.group}") { SectionTitle(p.group) }
                }
                item(key = p.id) { PrayerRow(p) { nav.navigate(Routes.prayer(p.id)) } }
            }
            if (shown.isEmpty()) item { EmptyState("Чизе ёфт нашуд") }
        }
    }
}

@Composable
fun DuasScreen(nav: NavHostController) {
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf("Ҳама") }
    val all = ContentRegistry.allDuas
    val groups = listOf("Ҳама") + DuaGroups
    val shown = remember(query, group) { all.filter { (group == "Ҳама" || it.group == group) && matches(it, query) } }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Дуоҳо", onBack = { nav.popBackStack() })
        SearchField(query, { query = it }, "Ҷустуҷӯ: шифо, сафар, илм…")
        ChoiceChips(groups, group, { it }, { group = it })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val ordered = DuaGroups.flatMap { g -> shown.filter { it.group == g } }
            var last = ""
            ordered.forEach { p ->
                if (p.group != last) {
                    last = p.group
                    item(key = "g_${p.group}") { SectionTitle(p.group) }
                }
                item(key = p.id) { PrayerRow(p) { nav.navigate(Routes.prayer(p.id)) } }
            }
            if (ordered.isEmpty()) item { EmptyState("Дуо ёфт нашуд") }
            item {
                Text(
                    "Ҳар дуо бо матни арабӣ, хониши тоҷикӣ, маъно ва манбаъ (Қуръон ё китобҳои ҳадис). Дуоро бо забони худ низ кардан мумкин аст.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/** Which zikr belongs to which lesson — generated from the lessons themselves. */
@Composable
fun ZikrTableScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val settings by c.settings.collectAsStateWithLifecycle()
    var tariqa by rememberSaveable { mutableStateOf(settings.activeTariqa) }
    val lessons = remember(tariqa) { ContentRegistry.lessons(tariqa) }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Зикрҳо аз рӯи сабақ", onBack = { nav.popBackStack() })
        ChoiceChips(Tariqa.entries.toList(), tariqa, { it.title }, { tariqa = it })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            var last = ""
            lessons.forEach { l ->
                if (l.stage != last) {
                    last = l.stage
                    item(key = "s_${l.number}") { SectionTitle(l.stage) }
                }
                item(key = "l_${l.number}") {
                    GoldCard(padding = 10.dp, onClick = { nav.navigate(Routes.lesson(tariqa, l.number)) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${l.number}", style = MaterialTheme.typography.titleMedium, color = SulukColors.Gold, modifier = Modifier.width(40.dp))
                            Column(Modifier.weight(1f)) {
                                Text(l.title, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(l.reading, style = MaterialTheme.typography.bodySmall, color = SulukColors.GoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    (l.latifa?.let { "Латифа: ${it.title} · " } ?: "") + "Шумора: ${l.target}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SulukColors.Muted,
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}
