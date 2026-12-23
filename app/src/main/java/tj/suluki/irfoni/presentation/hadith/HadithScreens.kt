package tj.suluki.irfoni.presentation.hadith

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import tj.suluki.irfoni.data.hadith.ArabicHadith
import tj.suluki.irfoni.data.hadith.HadithBook
import tj.suluki.irfoni.data.hadith.HadithRepository
import tj.suluki.irfoni.data.hadith.TranslatedHadith
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.FavoriteStar
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.ListenBar
import tj.suluki.irfoni.presentation.components.SearchField
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle
import tj.suluki.irfoni.presentation.zikr.foldTj

private val Collections = listOf(
    Triple("nawawi", "Чиҳил ҳадиси Имом Нававӣ", "42 ҳадиси асосии дин — бо тарҷумаи тоҷикӣ ва дарс барои солик"),
    Triple("qudsi", "Чиҳил ҳадиси қудсӣ", "Сухани Аллоҳ бар забони Паёмбар (с) — бо тарҷумаи тоҷикӣ"),
)

private val Books = listOf(
    Triple("bukhari", "Саҳеҳи Бухорӣ", "7 277 ҳадис · 97 китоб — матни пурраи арабӣ"),
    Triple("muslim", "Саҳеҳи Муслим", "7 459 ҳадис · 57 китоб — матни пурраи арабӣ"),
)

fun collectionTitle(id: String) = (Collections + Books).firstOrNull { it.first == id }?.second ?: "Ҳадис"

@Composable
fun HadithHomeScreen(nav: NavHostController) {
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Ҳадисҳо", onBack = { nav.popBackStack() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionTitle("Бо тарҷумаи тоҷикӣ") }
            items(Collections) { (id, title, sub) ->
                GoldCard(highlight = true, onClick = { nav.navigate(Routes.hadithList(id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (id == "qudsi") Icons.Filled.AutoAwesome else Icons.Filled.FormatQuote, contentDescription = null, tint = SulukColors.GoldLight)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = SulukColors.Ivory)
                        }
                    }
                }
            }
            item { SectionTitle("Ду китоби саҳеҳтарин") }
            items(Books) { (id, title, sub) ->
                GoldCard(onClick = { nav.navigate(Routes.hadithBooks(id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Book, contentDescription = null, tint = SulukColors.GoldLight)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = SulukColors.Ivory)
                        }
                    }
                }
            }
            item {
                Text(
                    "«Саҳеҳи Бухорӣ» ва «Саҳеҳи Муслим» саҳеҳтарин китобҳо баъд аз Қуръон ҳисобида мешаванд. Матни арабии ҳар ду китоб пурра ва бе интернет дар барнома ҳаст: бо номи китобҳо ба тоҷикӣ, ҷустуҷӯ ба арабӣ ва талаффуз. Тарҷумаи пурраи тоҷикии онҳо ҳанӯз нест; 82 ҳадиси асосӣ (Нававӣ ва қудсӣ) бо тарҷумаи тоҷикӣ оварда шудаанд. Барои фатво ва шарҳ ба уламо муроҷиат кунед.\n\nМанбаи матни арабӣ: sunnah.com (маҷмӯаи «hadith-json»).",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
        }
    }
}

@Composable
fun HadithListScreen(nav: NavHostController, collection: String) {
    val c = LocalAppContainer.current
    val list by produceState<List<TranslatedHadith>?>(null, collection) { value = c.hadith.translated(collection) }
    var query by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(collectionTitle(collection), onBack = { nav.popBackStack() })
        val l = list
        if (l == null) {
            EmptyState("Бор мешавад…")
            return@Column
        }
        SearchField(query, { query = it }, "Ҷустуҷӯ: ният, тавба, дил…")
        val shown = remember(l, query) {
            if (query.isBlank()) l else {
                val f = query.trim().foldTj()
                l.filter { it.title.foldTj().contains(f) || it.tajik.foldTj().contains(f) }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(shown, key = { it.number }) { h ->
                GoldCard(padding = 12.dp, onClick = { nav.navigate(Routes.hadith(collection, h.number)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${h.number}", style = MaterialTheme.typography.titleMedium, color = SulukColors.Gold, modifier = Modifier.width(36.dp))
                        Column(Modifier.weight(1f)) {
                            Text(h.title, style = MaterialTheme.typography.titleSmall, color = SulukColors.Ivory)
                            Text(h.tajik, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (shown.isEmpty()) item { EmptyState("Чизе ёфт нашуд") }
        }
    }
}

@Composable
fun HadithDetailScreen(nav: NavHostController, collection: String, number: Int) {
    val c = LocalAppContainer.current
    val list by produceState<List<TranslatedHadith>?>(null, collection) { value = c.hadith.translated(collection) }
    val h = list?.firstOrNull { it.number == number }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Ҳадиси $number", onBack = { nav.popBackStack() }, actions = {
            if (h != null) FavoriteStar("hadith_${collection}_$number", "hadith", h.title)
        })
        if (h == null) {
            EmptyState("Бор мешавад…")
            return@Column
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(h.title, style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            GoldCard(highlight = true) {
                Text(h.arabic, style = arabicStyle(1f, 22f), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                ListenBar(h.arabic, "hd_${collection}_$number")
            }
            Spacer(Modifier.height(12.dp))
            Text(h.tajik, style = MaterialTheme.typography.bodyLarge, color = SulukColors.Ivory)
            tj.suluki.irfoni.presentation.encyclopedia.ReadAloudBar(h.title + ".\n" + h.tajik, "read_hd_${collection}_$number")
            Spacer(Modifier.height(10.dp))
            Text("Ровӣ ва манбаъ: ${h.source}", style = MaterialTheme.typography.bodySmall, color = SulukColors.GoldLight)
            if (h.lesson.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                GoldCard(padding = 12.dp) {
                    Text("Дарс барои солик", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                    Text(h.lesson, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (number > 1) OutlinedButton(onClick = { nav.navigate(Routes.hadith(collection, number - 1)) { popUpTo(Routes.hadithList(collection)) } }) { Text("‹ Қаблӣ", color = SulukColors.GoldLight) }
                Spacer(Modifier.weight(1f))
                if (number < (list?.size ?: 0)) OutlinedButton(onClick = { nav.navigate(Routes.hadith(collection, number + 1)) { popUpTo(Routes.hadithList(collection)) } }) { Text("Баъдӣ ›", color = SulukColors.GoldLight) }
            }
        }
    }
}

@Composable
fun HadithBooksScreen(nav: NavHostController, collection: String) {
    val c = LocalAppContainer.current
    val books by produceState<List<HadithBook>?>(null, collection) { value = c.hadith.books(collection) }
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Pair<HadithBook, ArabicHadith>>?>(null) }
    var searching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(collectionTitle(collection), onBack = { nav.popBackStack() })
        val b = books
        if (b == null) {
            EmptyState("Бор мешавад…")
            return@Column
        }
        SearchField(query, { query = it; if (it.isBlank()) results = null }, "Ҷустуҷӯ дар китоб: номи боб ё калимаи арабӣ")
        Row(Modifier.padding(horizontal = 16.dp)) {
            Button(
                onClick = {
                    searching = true
                    scope.launch {
                        results = c.hadith.search(collection, query)
                        searching = false
                    }
                },
                enabled = query.trim().length >= 2 && !searching,
                colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
            ) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Text(if (searching) "  Меҷӯям…" else "  Ҷустуҷӯ дар матни арабӣ")
            }
        }
        val r = results
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (r != null) {
                item { Text("Ёфт шуд: ${r.size}" + if (r.size >= 60) " (60-тои аввал)" else "", color = SulukColors.GoldLight) }
                items(r, key = { "${it.first.id}_${it.second.number}" }) { (book, h) ->
                    ArabicHadithCard(collection, book, h) { nav.navigate(Routes.hadithChapter(collection, book.id)) }
                }
            } else {
                val f = query.trim().foldTj()
                val shown = if (f.isBlank()) b else b.filter { it.title.foldTj().contains(f) || it.arabicTitle.contains(query.trim()) }
                items(shown, key = { it.id }) { bk ->
                    GoldCard(padding = 12.dp, onClick = { nav.navigate(Routes.hadithChapter(collection, bk.id)) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${bk.id}", style = MaterialTheme.typography.titleSmall, color = SulukColors.Gold, modifier = Modifier.width(34.dp))
                            Column(Modifier.weight(1f)) {
                                Text(bk.title, style = MaterialTheme.typography.titleSmall, color = SulukColors.Ivory)
                                Text("${bk.count} ҳадис · №${bk.first}–${bk.last}", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                            }
                            Text(bk.arabicTitle, style = arabicStyle(1f, 16f).copy(textAlign = TextAlign.End), modifier = Modifier.width(130.dp), maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArabicHadithCard(collection: String, book: HadithBook, h: ArabicHadith, onBook: (() -> Unit)? = null) {
    var open by remember { mutableStateOf(false) }
    GoldCard(padding = 12.dp, onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("№ ${h.number}", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold, modifier = Modifier.weight(1f))
            if (onBook != null) Text(book.title, style = MaterialTheme.typography.labelSmall, color = SulukColors.GoldLight)
            FavoriteStar("hadith_${collection}_${h.number}", "hadith", "${collectionTitle(collection)} № ${h.number}")
        }
        Text(
            h.arabic,
            style = arabicStyle(1f, 20f),
            maxLines = if (open) Int.MAX_VALUE else 6,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        if (open) {
            Spacer(Modifier.height(6.dp))
            ListenBar(h.arabic, "hb_${collection}_${h.number}")
            if (onBook != null) OutlinedButton(onClick = onBook) { Text("Китоби «${book.title}»", color = SulukColors.GoldLight) }
        }
    }
}

@Composable
fun HadithChapterScreen(nav: NavHostController, collection: String, bookId: Int) {
    val c = LocalAppContainer.current
    val book by produceState<HadithBook?>(null, collection, bookId) { value = c.hadith.books(collection).firstOrNull { it.id == bookId } }
    val list by produceState<List<ArabicHadith>?>(null, collection, bookId) { value = c.hadith.chapter(collection, bookId) }
    var query by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(book?.title ?: "Китоб", onBack = { nav.popBackStack() })
        val l = list
        val bk = book
        if (l == null || bk == null) {
            EmptyState("Бор мешавад…")
            return@Column
        }
        SearchField(query, { query = it }, "Ҷустуҷӯ ба арабӣ ё рақами ҳадис")
        val shown = remember(l, query) {
            val q = query.trim()
            when {
                q.isBlank() -> l
                q.all { it.isDigit() } -> l.filter { it.number.toString().startsWith(q) }
                else -> HadithRepository.plain(q).let { p -> l.filter { HadithRepository.plain(it.arabic).contains(p) } }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = SulukColors.Gold)
                    Text("  ${bk.arabicTitle} · ${bk.count} ҳадис", style = MaterialTheme.typography.labelLarge, color = SulukColors.GoldLight)
                }
            }
            items(shown, key = { it.number }) { h -> ArabicHadithCard(collection, bk, h) }
            if (shown.isEmpty()) item { EmptyState("Чизе ёфт нашуд") }
        }
    }
}
