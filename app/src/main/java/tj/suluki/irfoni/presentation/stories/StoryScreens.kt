package tj.suluki.irfoni.presentation.stories

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import tj.suluki.irfoni.data.stories.StoryListen
import tj.suluki.irfoni.presentation.components.sulukChipColors
import tj.suluki.irfoni.util.StoryPlay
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
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Spa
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
                    "${book.stories.size} қисса ба забони тоҷикӣ — аз «Сират», Бухорӣ ва Муслим, «Тазкират-ул-авлиё», «Рашаҳот» ва «Нафаҳот-ул-унс». Ҳар қисса ибрат ва манбаъ дорад. Ҳамаашро бо овоз гӯш кардан мумкин аст: ба тоҷикӣ ё ба русӣ.",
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
                        c.stories.setListen(c.stories.listen.value.copy(chain = true))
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

private val Speeds = listOf(0.8f, 0.9f, 1f, 1.15f, 1.3f)
private val Sleeps = listOf(0, 10, 20, 30, 45)

private fun clockOf(ms: Int): String = "${ms / 60000}:${((ms / 1000) % 60).toString().padStart(2, '0')}"

/** One story with its recording, in Tajik or Russian. The part that is being read is lit; a touch on a part jumps to it. */
@Composable
fun StoryScreen(nav: NavHostController, id: String, auto: Boolean) {
    val c = LocalAppContainer.current
    val book = rememberBook()
    var shown by rememberSaveable(id) { mutableStateOf(id) }
    val story = book?.story(shown)
    val play by c.storyPlayer.state.collectAsStateWithLifecycle()
    val listen by c.stories.listen.collectAsStateWithLifecycle()
    val font by c.stories.font.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    val loaded = play.id == shown && play.lang == listen.lang
    val active = loaded && play.playing

    DisposableEffect(book) {
        c.storyPlayer.next = { cur -> if (c.stories.listen.value.chain) book?.neighbours(cur)?.second?.id else null }
        onDispose { c.storyPlayer.next = { null } }
    }
    DisposableEffect(Unit) {
        c.storyPlayer.setSpeed(c.stories.listen.value.speed)
        onDispose {
            c.storyPlayer.stop()
            c.music.stop()
        }
    }
    LaunchedEffect(story?.id) {
        if (story == null) return@LaunchedEffect
        c.stories.markRead(story.id)
        scroll.scrollTo(0)
        // The screen change stops other sounds; start after it.
        if (auto && shown == id && c.storyPlayer.state.value.id == null) {
            delay(450)
            c.storyPlayer.play(story.id, c.stories.listen.value.lang)
        }
    }
    // the player has gone on to the next story by itself
    LaunchedEffect(play.id) { play.id?.let { if (it != shown && play.playing) shown = it } }
    LaunchedEffect(active, listen.ney) {
        if (active && listen.ney) {
            c.music.volume = 0.16f
            c.mySounds.find("sahro")?.let { c.music.play(it, takeFocus = false) }
        } else {
            c.music.stop()
        }
    }

    fun open(to: String) {
        val was = c.storyPlayer.state.value.playing
        c.storyPlayer.stop()
        shown = to
        if (was) c.storyPlayer.play(to, listen.lang)
    }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar(story?.group ?: "Қисса", onBack = { nav.popBackStack() }, actions = {
            if (story != null) FavoriteStar("story_${story.id}", "story", story.title)
        })
        if (story == null) {
            if (book != null) EmptyState("Қисса ёфт нашуд")
            return@Column
        }
        val (prev, next) = remember(book, story.id) { book?.neighbours(story.id) ?: (null to null) }
        val ru = if (listen.lang == "ru") book?.russian?.get(story.id) else null
        val title = ru?.title ?: story.title
        val paragraphs = ru?.body?.split('\n') ?: story.paragraphs
        val lesson = ru?.lesson ?: story.lesson
        val times = book?.times?.get(listen.lang)?.get(story.id).orEmpty()
        val part = if (!loaded || times.size < 2 || (!play.playing && play.position == 0)) -1 else times.dropLast(1).indexOfLast { it * 1000f <= play.position + 150 }

        fun toPart(i: Int) {
            val at = times.getOrNull(i) ?: return
            val ms = (at * 1000).toInt()
            if (loaded) {
                c.storyPlayer.seek(ms)
                if (!play.playing) c.storyPlayer.resume()
            } else {
                c.storyPlayer.play(story.id, listen.lang, ms)
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("tj" to "Тоҷикӣ", "ru" to "Русский").forEach { (code, name) ->
                    FilterChip(listen.lang == code, {
                        if (listen.lang != code) {
                            val was = play.playing
                            c.storyPlayer.stop()
                            c.stories.setListen(listen.copy(lang = code))
                            if (was) c.storyPlayer.play(story.id, code)
                        }
                    }, { Text(name) }, colors = sulukChipColors())
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { c.stories.setFont(font - 0.1f) }) { Icon(Icons.Filled.TextDecrease, contentDescription = "Ҳарфи хурдтар", tint = SulukColors.Gold) }
                IconButton(onClick = { c.stories.setFont(font + 0.1f) }) { Icon(Icons.Filled.TextIncrease, contentDescription = "Ҳарфи калонтар", tint = SulukColors.Gold) }
            }
            Part(part == 0, { toPart(0) }) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight, fontWeight = FontWeight.SemiBold)
            }
            val bodyStyle = MaterialTheme.typography.bodyLarge.let { it.copy(fontSize = it.fontSize * font, lineHeight = (26 * font).sp) }
            paragraphs.forEachIndexed { i, para ->
                Part(part == i + 1, { toPart(i + 1) }) { Text(para, style = bodyStyle, color = SulukColors.Ivory) }
            }
            Spacer(Modifier.height(8.dp))
            Part(part == paragraphs.size + 1, { toPart(paragraphs.size + 1) }) {
                GoldCard(highlight = true, padding = 14.dp) {
                    Text(if (ru != null) "Урок" else "Ибрат", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                    Text(lesson, style = bodyStyle, color = SulukColors.GoldLight)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Манбаъ: ${story.source}", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
            Text(
                "Овозро барномаи овозсоз хондааст, на одам. Агар калимае нодуруст садо диҳад, ба матн такя кунед.",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Muted,
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (prev != null) {
                    OutlinedButton(onClick = { open(prev.id) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = SulukColors.Gold)
                        Text(if (listen.lang == "ru") book?.russian?.get(prev.id)?.title ?: prev.title else prev.title, color = SulukColors.GoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (next != null) {
                    OutlinedButton(onClick = { open(next.id) }, modifier = Modifier.weight(1f)) {
                        Text(if (listen.lang == "ru") book?.russian?.get(next.id)?.title ?: next.title else next.title, color = SulukColors.GoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SulukColors.Gold)
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        PlayerBar(
            play = play, loaded = loaded, listen = listen,
            length = if (loaded && play.duration > 0) play.duration else ((times.lastOrNull() ?: 0f) * 1000).toInt(),
            onToggle = {
                when {
                    active -> c.storyPlayer.pause()
                    loaded && !play.failed && play.position < play.duration - 300 -> c.storyPlayer.resume()
                    else -> c.storyPlayer.play(story.id, listen.lang)
                }
            },
            onSeek = { if (loaded) c.storyPlayer.seek(it) else c.storyPlayer.play(story.id, listen.lang, it) },
            onListen = {
                c.stories.setListen(it)
                c.storyPlayer.setSpeed(it.speed)
            },
            onSleep = { c.storyPlayer.setSleep(it) },
        )
    }
}

/** A piece of the text. While it is being read it has a golden edge and comes into view. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Part(on: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val view = remember { BringIntoViewRequester() }
    val light by animateFloatAsState(if (on) 1f else 0f, tween(450), label = "part")
    LaunchedEffect(on) { if (on) view.bringIntoView() }
    Box(
        Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(view)
            .clip(RoundedCornerShape(12.dp))
            .background(SulukColors.Gold.copy(alpha = 0.11f * light))
            .clickable(onClick = onClick)
            .drawBehind { drawRect(SulukColors.Gold.copy(alpha = 0.9f * light), size = Size(3.dp.toPx(), size.height)) }
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) { content() }
}

/** The player stands at the bottom: time line, play, ten seconds back and on, speed, sleep timer, ney, next story. */
@Composable
private fun PlayerBar(
    play: StoryPlay, loaded: Boolean, listen: StoryListen, length: Int,
    onToggle: () -> Unit, onSeek: (Int) -> Unit, onListen: (StoryListen) -> Unit, onSleep: (Int) -> Unit,
) {
    var drag by remember { mutableFloatStateOf(-1f) }
    val at = if (loaded) play.position else 0
    val colors = sulukChipColors()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(SulukColors.Emerald)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(clockOf(if (drag >= 0f) (drag * length).toInt() else at), style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted)
            Slider(
                value = if (drag >= 0f) drag else if (length > 0) (at / length.toFloat()).coerceIn(0f, 1f) else 0f,
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    if (drag >= 0f) onSeek((drag * length).toInt())
                    drag = -1f
                },
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(32.dp),
                colors = SliderDefaults.colors(thumbColor = SulukColors.GoldLight, activeTrackColor = SulukColors.Gold, inactiveTrackColor = Color.White.copy(alpha = 0.14f)),
            )
            Text(clockOf(length), style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { onSeek((at - 10_000).coerceAtLeast(0)) }) { Icon(Icons.Filled.Replay10, contentDescription = "10 сония ақиб", tint = SulukColors.GoldLight) }
            Spacer(Modifier.width(18.dp))
            FilledIconButton(
                onClick = onToggle,
                modifier = Modifier.size(58.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
            ) {
                Icon(if (loaded && play.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (loaded && play.playing) "Таваққуф" else "Гӯш кардан", modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.width(18.dp))
            IconButton(onClick = { onSeek((at + 10_000).coerceAtMost(length)) }) { Icon(Icons.Filled.Forward10, contentDescription = "10 сония пеш", tint = SulukColors.GoldLight) }
        }
        if (loaded && play.failed) Text("Ин сабт кушода нашуд.", style = MaterialTheme.typography.bodySmall, color = SulukColors.Ruby)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(listen.chain, { onListen(listen.copy(chain = !listen.chain)) }, { Text("Пай дар пай") }, colors = colors)
            FilterChip(listen.ney, { onListen(listen.copy(ney = !listen.ney)) }, { Text("Най дар замина") }, colors = colors)
            FilterChip(listen.speed != 1f, {
                val i = Speeds.indexOfFirst { kotlin.math.abs(it - listen.speed) < 0.01f }
                onListen(listen.copy(speed = Speeds[(i + 1).mod(Speeds.size)]))
            }, { Text("Суръат ${listen.speed.toString().removeSuffix(".0").replace('.', ',')}×") }, colors = colors)
            FilterChip(play.sleep > 0, {
                val i = Sleeps.indexOfFirst { it >= play.sleep }.coerceAtLeast(0)
                onSleep(Sleeps[(i + 1) % Sleeps.size])
            }, { Text(if (play.sleep > 0) "Хоб баъди ${play.sleep} дақ." else "Таймери хоб") }, colors = colors)
        }
    }
}
