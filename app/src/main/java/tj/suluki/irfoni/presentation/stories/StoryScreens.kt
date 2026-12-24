package tj.suluki.irfoni.presentation.stories

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import tj.suluki.irfoni.data.stories.Story
import tj.suluki.irfoni.data.stories.StoryBook
import tj.suluki.irfoni.data.stories.StoryCollection
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.FavoriteStar
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.ListenPill
import tj.suluki.irfoni.presentation.components.SearchField
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.zikr.foldTj
import java.time.LocalDate

private fun iconOf(collection: String): ImageVector = when (collection) {
    "sira" -> Icons.Filled.Mosque
    "told" -> Icons.Filled.AutoStories
    "sahaba" -> Icons.Filled.People
    else -> Icons.Filled.Spa
}

@Composable
private fun rememberBook(): StoryBook? {
    val c = LocalAppContainer.current
    val book by produceState<StoryBook?>(null) { value = c.stories.book() }
    return book
}

/** The four collections: the life of the Prophet (s), stories he told, the companions, the masters. */
@Composable
fun StoriesHomeScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val book = rememberBook()
    val read by c.stories.read.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Қиссаҳо", onBack = { nav.popBackStack() })
        if (book == null) return@Column
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "${book.stories.size} қисса ба забони тоҷикӣ — аз «Сират», Бухорӣ ва Муслим, «Тазкират-ул-авлиё», «Рашаҳот» ва «Нафаҳот-ул-унс». Ҳар қисса ибрат ва манбаъ дорад ва онро мисли китоби овозӣ гӯш кардан мумкин аст.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
            book.ofTheDay(LocalDate.now().toEpochDay())?.let { s ->
                item {
                    GoldCard(highlight = true, onClick = { nav.navigate(Routes.story(s.id)) }) {
                        Text("Қиссаи рӯз", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                        Text(s.title, style = MaterialTheme.typography.titleLarge, color = SulukColors.GoldLight, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(s.body, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            item { SectionTitle("Муҳаммад Расулуллоҳ (с)") }
            book.collections.filter { it.id == "sira" || it.id == "told" }.forEach { col ->
                item(key = col.id) { CollectionCard(col, book.of(col.id).count { it.id in read }) { nav.navigate(Routes.storyList(col.id)) } }
            }
            item { SectionTitle("Бузургон") }
            book.collections.filter { it.id != "sira" && it.id != "told" }.forEach { col ->
                item(key = col.id) { CollectionCard(col, book.of(col.id).count { it.id in read }) { nav.navigate(Routes.storyList(col.id)) } }
            }
            item {
                Text(
                    "Огоҳӣ: қиссаҳои Расулуллоҳ (с) ва саҳобагон аз ҳадисҳо ва «Сират» гирифта шудаанд; рақами ҳадис дар поёни ҳар қисса аст. Ҳикояҳои машоих аз китобҳои маноқиб нақл шудаанд — дар ҷое, ки санади ривоят заиф аст, ишора шудааст.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
        }
    }
}

@Composable
private fun CollectionCard(col: StoryCollection, readCount: Int, onClick: () -> Unit) {
    GoldCard(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp).background(SulukColors.Gold.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(iconOf(col.id), contentDescription = null, tint = SulukColors.GoldLight) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(col.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                Text(col.subtitle, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${col.count} қисса · хондед: $readCount", style = MaterialTheme.typography.labelSmall, color = SulukColors.Gold)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SulukColors.Gold)
        }
    }
}

/** The stories of one collection, by group, with search. */
@Composable
fun StoryListScreen(nav: NavHostController, collection: String) {
    val c = LocalAppContainer.current
    val book = rememberBook()
    val read by c.stories.read.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val col = book?.collections?.firstOrNull { it.id == collection }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(col?.title ?: "Қиссаҳо", onBack = { nav.popBackStack() })
        if (book == null) return@Column
        val all = remember(book, collection) { book.of(collection) }
        val shown = remember(all, query) {
            val q = query.trim().foldTj()
            if (q.isEmpty()) all else all.filter { it.title.foldTj().contains(q) || it.body.foldTj().contains(q) }
        }
        SearchField(query, { query = it }, "Ҷустуҷӯ дар қиссаҳо…")
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (query.isBlank() && all.isNotEmpty()) {
                item {
                    ListenPill(Icons.AutoMirrored.Filled.PlaylistPlay, "Ҳамаро пай дар пай гӯш кардан", active = false) {
                        val first = all.firstOrNull { it.id !in read } ?: all.first()
                        c.stories.chain = true
                        nav.navigate(Routes.story(first.id, auto = true))
                    }
                }
            }
            var lastGroup = ""
            shown.forEach { s ->
                if (s.group != lastGroup) {
                    lastGroup = s.group
                    item(key = "g_${s.group}") { SectionTitle(s.group) }
                }
                item(key = s.id) { StoryRow(s, s.id in read) { nav.navigate(Routes.story(s.id)) } }
            }
            if (shown.isEmpty()) item { EmptyState("Қисса ёфт нашуд") }
        }
    }
}

@Composable
private fun StoryRow(s: Story, isRead: Boolean, onClick: () -> Unit) {
    GoldCard(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                Text(s.lesson, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (isRead) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Filled.CheckCircle, contentDescription = "Хонда шуд", tint = SulukColors.Jade, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** One story: text, lesson, source, read aloud — and, when [auto], it starts reading and goes on to the next one. */
@Composable
fun StoryScreen(nav: NavHostController, id: String, auto: Boolean) {
    val c = LocalAppContainer.current
    val book = rememberBook()
    val story = book?.story(id)
    val speaking by c.reader.speaking.collectAsStateWithLifecycle()
    val voice by c.reader.voice.collectAsStateWithLifecycle()
    val font by c.stories.font.collectAsStateWithLifecycle()
    val sid = "story_$id"
    val active = speaking == sid
    var chain by remember { mutableStateOf(auto && c.stories.chain) }

    LaunchedEffect(Unit) {
        // Opened by hand, not by the chain: a chain left on from before must not carry on from here.
        if (!auto) c.stories.chain = false
    }
    LaunchedEffect(story) {
        if (story == null) return@LaunchedEffect
        c.stories.markRead(story.id)
        if (auto && c.stories.chain) {
            // The screen change stops any reading; start after it.
            delay(450)
            c.reader.speak(story.spoken, sid)
        }
    }
    LaunchedEffect(story) {
        if (story == null) return@LaunchedEffect
        c.reader.finished.collect { done ->
            if (done == sid && c.stories.chain) {
                val next = book?.neighbours(story.id)?.second
                if (next != null) {
                    delay(900)
                    nav.navigate(Routes.story(next.id, auto = true)) {
                        popUpTo("story/{id}?auto={auto}") { inclusive = true }
                    }
                } else {
                    c.stories.chain = false
                    chain = false
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar(story?.group ?: "Қисса", onBack = {
            c.stories.chain = false
            nav.popBackStack()
        }, actions = {
            if (story != null) FavoriteStar("story_${story.id}", "story", story.title)
        })
        if (story == null) {
            if (book != null) EmptyState("Қисса ёфт нашуд")
            return@Column
        }
        val (prev, next) = remember(book, story.id) { book?.neighbours(story.id) ?: (null to null) }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Text(story.title, style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ListenPill(
                    if (active) Icons.Filled.Stop else Icons.Filled.Headphones,
                    if (active) "Қатъ" else "Гӯш кардан",
                    active = active,
                ) {
                    if (active) {
                        c.stories.chain = false
                        chain = false
                        c.reader.stop()
                    } else {
                        c.reader.speak(story.spoken, sid)
                    }
                }
                ListenPill(Icons.AutoMirrored.Filled.PlaylistPlay, if (chain) "Пай дар пай: фаъол" else "Пай дар пай", active = chain) {
                    chain = !chain
                    c.stories.chain = chain
                    if (chain && !active) c.reader.speak(story.spoken, sid)
                }
            }
            if (active && voice == "ru") {
                Text(
                    "Дар телефон овози тоҷикӣ нест — бо овози русӣ хонда мешавад; талаффуз комил нест.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text("Андозаи ҳарф", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                IconButton(onClick = { c.stories.setFont(font - 0.1f) }) { Icon(Icons.Filled.TextDecrease, contentDescription = "Хурдтар", tint = SulukColors.Gold) }
                IconButton(onClick = { c.stories.setFont(font + 0.1f) }) { Icon(Icons.Filled.TextIncrease, contentDescription = "Калонтар", tint = SulukColors.Gold) }
            }
            val bodyStyle = MaterialTheme.typography.bodyLarge.let { it.copy(fontSize = it.fontSize * font, lineHeight = (26 * font).sp) }
            story.body.split('\n').forEach { para ->
                Text(para, style = bodyStyle, color = SulukColors.Ivory)
                Spacer(Modifier.height(10.dp))
            }
            GoldCard(highlight = true, padding = 14.dp) {
                Text("Ибрат", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                Text(story.lesson, style = bodyStyle, color = SulukColors.GoldLight)
            }
            Spacer(Modifier.height(10.dp))
            Text("Манбаъ: ${story.source}", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (prev != null) {
                    OutlinedButton(onClick = { nav.navigate(Routes.story(prev.id)) { popUpTo("story/{id}?auto={auto}") { inclusive = true } } }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = SulukColors.Gold)
                        Text(prev.title, color = SulukColors.GoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (next != null) {
                    OutlinedButton(onClick = { nav.navigate(Routes.story(next.id)) { popUpTo("story/{id}?auto={auto}") { inclusive = true } } }, modifier = Modifier.weight(1f)) {
                        Text(next.title, color = SulukColors.GoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SulukColors.Gold)
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}
