package tj.suluki.irfoni.presentation.quran

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import tj.suluki.irfoni.presentation.components.sulukChipColors
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.filled.Translate
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import tj.suluki.irfoni.presentation.components.SpeakDot
import tj.suluki.irfoni.data.content.CourseLessons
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import tj.suluki.irfoni.data.content.ArabicLetters
import tj.suluki.irfoni.data.content.TajwidLessons
import tj.suluki.irfoni.data.quran.Ayah
import tj.suluki.irfoni.data.quran.QuranRepository
import tj.suluki.irfoni.presentation.components.ArabicText
import tj.suluki.irfoni.presentation.components.ChoiceChips
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.FavoriteStar
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.SearchField
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle
import tj.suluki.irfoni.util.Reciters

private fun String.fold() = lowercase()
    .replace('ҳ', 'х').replace('ҷ', 'ч').replace('қ', 'к').replace('ӯ', 'у').replace('ӣ', 'и').replace('ғ', 'г').replace('ё', 'е').replace("-", "")

@Composable
fun QuranIndexScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val index = c.quran.index
    val shown = remember(query) {
        val q = query.trim().fold()
        if (q.isEmpty()) index else index.filter { s ->
            s.number.toString() == q || s.name.fold().contains(q) || s.meaning.fold().contains(q) || s.arabicName.contains(query.trim())
        }
    }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Қуръони Карим", actions = {
            IconButton(onClick = { nav.navigate(Routes.TAJWID) }) {
                Icon(Icons.Filled.School, contentDescription = "Омӯзиши хондан ва таҷвид", tint = SulukColors.Gold)
            }
        })
        SearchField(query, { query = it }, "Ҷустуҷӯи сура: ном ё рақам")
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (query.isBlank()) {
                item {
                    val info = c.quran.info(extra.lastSurah)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GoldCard(Modifier.weight(1f), highlight = true, onClick = { nav.navigate(Routes.surah(extra.lastSurah, extra.lastAyah)) }) {
                            Text("Идомаи хондан", style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
                            Text("${info?.name ?: ""} · ояти ${extra.lastAyah}", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, maxLines = 1)
                        }
                        GoldCard(Modifier.weight(1f), onClick = { nav.navigate(Routes.TAJWID) }) {
                            Text("Омӯзиш", style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
                            Text("Ҳарфу таҷвид", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, maxLines = 1)
                        }
                    }
                }
            }
            items(shown, key = { it.number }) { s ->
                GoldCard(onClick = { nav.navigate(Routes.surah(s.number, 1)) }, padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .border(1.dp, SulukColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Text("${s.number}", color = SulukColors.GoldLight, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${s.name} — ${s.meaning}", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${s.place} · ${s.ayahCount} оят", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                        }
                        Text(s.arabicName, style = arabicStyle(1f, 17f).copy(textAlign = TextAlign.End), maxLines = 1, softWrap = false, modifier = Modifier.widthIn(max = 132.dp))
                    }
                }
            }
            item {
                Text(QuranRepository.CREDIT, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted.copy(alpha = 0.7f), modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
fun SurahScreen(nav: NavHostController, number: Int, startAyah: Int) {
    val c = LocalAppContainer.current
    val info = c.quran.info(number)
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val settings by c.settings.collectAsStateWithLifecycle()
    val player by c.quranAudio.state.collectAsStateWithLifecycle()
    val download by c.quranAudio.download.collectAsStateWithLifecycle()
    val ayahs by produceState<List<Ayah>?>(null, number) { value = c.quran.surah(number) }
    val wbw by produceState<List<List<Pair<String, String>>>>(emptyList(), number, extra.showWbw) {
        value = if (extra.showWbw) c.vocabData.wordByWord(number) else emptyList()
    }
    val speaking by c.speaker.speaking.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var showOptions by remember { mutableStateOf(false) }
    var showSummary by remember { mutableStateOf(false) }

    DisposableEffect(Unit) { onDispose { c.quranAudio.stop() } }
    LaunchedEffect(ayahs) {
        val list = ayahs ?: return@LaunchedEffect
        if (startAyah > 1) listState.scrollToItem((startAyah).coerceAtMost(list.size))
    }
    // follow the playing ayah and remember the reading position
    LaunchedEffect(player.playingGlobal) {
        val list = ayahs ?: return@LaunchedEffect
        val i = list.indexOfFirst { it.global == player.playingGlobal }
        if (i >= 0) {
            listState.animateScrollToItem(i + 1)
            c.extra.update { it.copy(lastSurah = number, lastAyah = i + 1) }
        }
    }
    LaunchedEffect(listState.firstVisibleItemIndex) {
        val i = listState.firstVisibleItemIndex
        if (i > 0 && ayahs != null) c.extra.update { it.copy(lastSurah = number, lastAyah = i.coerceAtMost(info?.ayahCount ?: i)) }
    }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar(info?.let { "${it.number}. ${it.name}" } ?: "Сура", onBack = { nav.popBackStack() }, actions = {
            FavoriteStar("surah_$number", "surah", info?.let { "Сураи ${it.name}" } ?: "Сура")
            IconButton(onClick = { showOptions = true }) { Icon(Icons.Filled.Tune, contentDescription = "Танзимоти хондан", tint = SulukColors.Gold) }
        })
        val list = ayahs
        if (info == null || list == null) {
            EmptyState("Бор мешавад…")
            return@Column
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = extra.showWbw,
                        onClick = { c.extra.update { it.copy(showWbw = !it.showWbw) } },
                        label = { Text("Калима ба калима") },
                        leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = sulukChipColors(),
                    )
                    FilterChip(
                        selected = extra.showReading,
                        onClick = { c.extra.update { it.copy(showReading = !it.showReading) } },
                        label = { Text("Хониш") },
                        colors = sulukChipColors(),
                    )
                    FilterChip(
                        selected = extra.showMeaning,
                        onClick = { c.extra.update { it.copy(showMeaning = !it.showMeaning) } },
                        label = { Text("Тарҷума") },
                        colors = sulukChipColors(),
                    )
                }
            }
            item {
                GoldCard(highlight = true, onClick = { showSummary = !showSummary }) {
                    Text(info.arabicName, style = arabicStyle(settings.arabicScale, 30f))
                    Text("${info.name} — «${info.meaning}» · ${info.place} · ${info.ayahCount} оят", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Тафсири мухтасар: ${info.summary}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SulukColors.Ivory,
                        maxLines = if (showSummary) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (number != 1 && number != 9) {
                        Spacer(Modifier.height(8.dp))
                        ArabicText("بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ", scale = settings.arabicScale, size = 24f)
                    }
                }
            }
            itemsIndexed(list, key = { _, a -> a.global }) { i, a ->
                val playing = player.playingGlobal == a.global
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (playing) SulukColors.Gold.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.03f))
                        .clickable { c.quranAudio.play(extra.reciter, list.map { it.global }, i, extra.repeatEach) }
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .border(1.dp, SulukColors.Gold.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Text("${a.number}", style = MaterialTheme.typography.labelMedium, color = SulukColors.GoldLight) }
                        Spacer(Modifier.weight(1f))
                        if (playing) Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = SulukColors.Jade)
                    }
                    val words = wbw.getOrNull(i)
                    if (extra.showWbw && words != null) {
                        Spacer(Modifier.height(6.dp))
                        WordByWord(words, number, a.number, settings.arabicScale, speaking) { key, ar ->
                            c.speaker.playWords(listOf(key), ar, "w_$key", extra.speechRate)
                        }
                    } else if (extra.showArabic) {
                        Spacer(Modifier.height(4.dp))
                        Text(a.arabic, style = arabicStyle(settings.arabicScale, 25f).copy(textAlign = TextAlign.End), modifier = Modifier.fillMaxWidth())
                    }
                    if (extra.showReading) {
                        Spacer(Modifier.height(4.dp))
                        Text(a.reading, style = MaterialTheme.typography.bodyLarge, color = SulukColors.GoldLight)
                    }
                    if (extra.showMeaning) {
                        Spacer(Modifier.height(4.dp))
                        Text(a.meaning, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory.copy(alpha = 0.92f))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (number > 1) TextButton(onClick = { nav.navigate(Routes.surah(number - 1, 1)) { popUpTo(Routes.QURAN) } }) { Text("‹ Сураи қаблӣ", color = SulukColors.Gold) }
                    Spacer(Modifier.weight(1f))
                    if (number < 114) TextButton(onClick = { nav.navigate(Routes.surah(number + 1, 1)) { popUpTo(Routes.QURAN) } }) { Text("Сураи баъдӣ ›", color = SulukColors.Gold) }
                }
            }
        }

        // Player bar
        Column(
            Modifier
                .fillMaxWidth()
                .background(SulukColors.EmeraldNight.copy(alpha = 0.95f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            player.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SulukColors.Ruby) }
            if (download.running && download.surah == number) {
                LinearProgressIndicator(
                    progress = { download.done.toFloat() / download.total.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = SulukColors.Jade,
                    trackColor = Color.White.copy(alpha = 0.08f),
                )
            }
            download.error?.let { if (download.surah == number) Text(it, style = MaterialTheme.typography.bodySmall, color = SulukColors.Ruby) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    when {
                        player.isPlaying -> c.quranAudio.pause()
                        player.playingGlobal != 0 -> c.quranAudio.resume()
                        else -> {
                            val from = listState.firstVisibleItemIndex.minus(1).coerceIn(0, list.lastIndex)
                            c.quranAudio.play(extra.reciter, list.map { it.global }, from, extra.repeatEach)
                        }
                    }
                }) {
                    Icon(if (player.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Пахш", tint = SulukColors.GoldLight)
                }
                IconButton(onClick = { c.quranAudio.stop() }) { Icon(Icons.Filled.Stop, contentDescription = "Қатъ", tint = SulukColors.Muted) }
                Column(Modifier.weight(1f)) {
                    Text(Reciters.firstOrNull { it.id == extra.reciter }?.name ?: "", style = MaterialTheme.typography.labelMedium, color = SulukColors.Ivory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val now = list.firstOrNull { it.global == player.playingGlobal }
                    Text(
                        when {
                            player.loading -> "Бор мешавад…"
                            now != null -> "Ояти ${now.number}" + if (extra.repeatEach > 1) " · такрор ${player.repeatLeft}" else ""
                            else -> "Барои шунидан ба оят ламс кунед"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SulukColors.Muted,
                    )
                }
                IconButton(onClick = {
                    val next = when (extra.repeatEach) { 1 -> 3; 3 -> 5; 5 -> 10; else -> 1 }
                    c.extra.update { it.copy(repeatEach = next) }
                }) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Repeat, contentDescription = "Такрори ҳар оят", tint = if (extra.repeatEach > 1) SulukColors.Jade else SulukColors.Muted)
                        if (extra.repeatEach > 1) Text("${extra.repeatEach}", style = MaterialTheme.typography.labelSmall, color = SulukColors.GoldLight, modifier = Modifier.padding(top = 26.dp))
                    }
                }
                val downloaded = c.quranAudio.isSurahDownloaded(extra.reciter, info.globalStart, info.ayahCount)
                IconButton(onClick = {
                    if (download.running) c.quranAudio.cancelDownload()
                    else if (!downloaded) c.quranAudio.downloadSurah(extra.reciter, number, info.globalStart, info.ayahCount)
                }) {
                    Icon(
                        when {
                            download.running && download.surah == number -> Icons.Filled.Close
                            downloaded -> Icons.Filled.DownloadDone
                            else -> Icons.Filled.CloudDownload
                        },
                        contentDescription = "Боргирӣ барои шунидан бе интернет",
                        tint = if (downloaded) SulukColors.Jade else SulukColors.GoldLight,
                    )
                }
            }
        }
    }

    if (showOptions) {
        AlertDialog(
            onDismissRequest = { showOptions = false },
            title = { Text("Танзимоти хондан", color = SulukColors.GoldLight) },
            text = {
                Column {
                    ToggleRow("Матни арабӣ", extra.showArabic) { v -> c.extra.update { it.copy(showArabic = v) } }
                    ToggleRow("Хониши тоҷикӣ", extra.showReading) { v -> c.extra.update { it.copy(showReading = v) } }
                    ToggleRow("Маънои тоҷикӣ", extra.showMeaning) { v -> c.extra.update { it.copy(showMeaning = v) } }
                    ToggleRow("Калима ба калима (маънои ҳар калима)", extra.showWbw) { v -> c.extra.update { it.copy(showWbw = v) } }
                    Spacer(Modifier.height(8.dp))
                    Text("Қорӣ", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                    Reciters.forEach { r ->
                        Text(
                            (if (r.id == extra.reciter) "● " else "○ ") + r.name,
                            color = if (r.id == extra.reciter) SulukColors.GoldLight else SulukColors.Ivory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { c.quranAudio.stop(); c.extra.update { it.copy(reciter = r.id) } }
                                .padding(vertical = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Такрори ҳар оят (барои ҳифз)", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                    ChoiceChips(listOf(1, 3, 5, 10), extra.repeatEach, { "${it}×" }, { v -> c.extra.update { it.copy(repeatEach = v) } })
                    Text("Аудио танҳо ҳангоми пахш ё боргирӣ аз интернет гирифта мешавад; сураи боргиришуда бе интернет садо медиҳад.", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                }
            },
            confirmButton = { TextButton(onClick = { showOptions = false }) { Text("Хуб", color = SulukColors.Gold) } },
            containerColor = SulukColors.Emerald,
        )
    }
}

/** Every word of an ayah with its Tajik meaning under it; tapping a word plays the qori's reading of it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordByWord(
    words: List<Pair<String, String>>,
    surah: Int,
    ayah: Int,
    scale: Float,
    speaking: String?,
    onWord: (String, String) -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            words.forEachIndexed { j, (ar, tj) ->
                val key = "%03d_%03d_%03d".format(surah, ayah, j + 1)
                val active = speaking == "w_$key"
                Column(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) SulukColors.Gold.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f))
                        .clickable { onWord(key, ar) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .widthIn(max = 150.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(ar, style = arabicStyle(scale, 22f))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(tj, style = MaterialTheme.typography.labelSmall, color = SulukColors.GoldLight, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = SulukColors.Ivory, modifier = Modifier.weight(1f))
        Switch(
            checked = value,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = SulukColors.EmeraldNight, checkedTrackColor = SulukColors.Gold),
        )
    }
}

@Composable
fun TajwidScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val settings by c.settings.collectAsStateWithLifecycle()
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val speaking by c.speaker.speaking.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    val letterSay = remember {
        CourseLessons.firstOrNull { it.id == "alphabet" }?.blocks?.firstOrNull()?.items.orEmpty().associate { it.arabic to it.say }
    }
    DisposableEffect(Unit) { onDispose { c.speaker.stop() } }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Омӯзиши хондан", onBack = { nav.popBackStack() })
        GoldCard(
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            onClick = { nav.navigate(Routes.COURSE) },
            highlight = true,
            padding = 12.dp,
        ) {
            Text("Нав омӯзанда ҳастед? → «Хондани арабӣ аз сифр»", style = MaterialTheme.typography.titleSmall, color = SulukColors.GoldLight)
            Text("28 дарс бо тартиби «Муаллими сонӣ»: аз алиф то таҷвид ва 20 сураи кӯтоҳ калима ба калима", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
        }
        ChoiceChips(listOf(0, 1), tab, { if (it == 0) "Ҳарфҳо ва махраҷ" else "Дарсҳои таҷвид" }, { tab = it })
        if (tab == 0) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(ArabicLetters) { l ->
                    val sid = "tj_letter_${l.arabic}"
                    GoldCard(
                        padding = 12.dp,
                        highlight = l.heavy || speaking == sid,
                        onClick = { if (speaking == sid) c.speaker.stop() else c.speaker.speak(letterSay[l.arabic] ?: l.arabic, sid, extra.speechRate) },
                    ) {
                        Text(l.arabic, style = arabicStyle(settings.arabicScale, 40f))
                        Text(l.name, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Text("Садо: ${l.sound}", style = MaterialTheme.typography.bodySmall, color = SulukColors.Ivory)
                        Text(l.makhraj, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                        if (l.heavy) Text("ҳарфи ғафс (истеъло)", style = MaterialTheme.typography.labelSmall, color = SulukColors.Gold)
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(TajwidLessons, key = { it.id }) { t ->
                    GoldCard {
                        Text(t.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                        Spacer(Modifier.height(6.dp))
                        Text(t.body, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                        t.examples.forEachIndexed { ei, (ar, rd) ->
                            val sid = "tj_${t.id}_$ei"
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SpeakDot(speaking == sid) { if (speaking == sid) c.speaker.stop() else c.speaker.speak(ar, sid, extra.speechRate * 0.8f) }
                                Spacer(Modifier.width(8.dp))
                                Text(rd, style = MaterialTheme.typography.bodyMedium, color = SulukColors.GoldLight, modifier = Modifier.weight(1f))
                                Text(ar, style = arabicStyle(settings.arabicScale, 22f).copy(textAlign = TextAlign.End), modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                item {
                    SectionTitle("Машқ бо қорӣ")
                    GoldCard(onClick = { nav.navigate(Routes.surah(1, 1)) }) {
                        Text("Сураи Фотиҳа — оят ба оят бо такрор", color = SulukColors.Ivory)
                        Text("Дар поёни саҳифа «такрор»-ро 3× ё 5× интихоб кунед", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                    }
                    Spacer(Modifier.height(8.dp))
                    GoldCard(onClick = { nav.navigate(Routes.surah(112, 1)) }) {
                        Text("Сураҳои кӯтоҳ: Ихлос, Фалақ, Нос…", color = SulukColors.Ivory)
                    }
                }
            }
        }
    }
}
