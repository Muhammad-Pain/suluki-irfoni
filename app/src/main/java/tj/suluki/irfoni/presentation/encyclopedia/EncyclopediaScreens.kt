package tj.suluki.irfoni.presentation.encyclopedia

import androidx.compose.runtime.remember
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Headphones
import tj.suluki.irfoni.presentation.components.ListenBar
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.domain.model.Article
import tj.suluki.irfoni.domain.model.ArticleCategory
import tj.suluki.irfoni.presentation.components.ArabicText
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.OrnamentDivider
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors

class EncyclopediaViewModel(private val c: AppContainer) : ViewModel() {
    val query = MutableStateFlow("")
    val category = MutableStateFlow<ArticleCategory?>(null)

    val results: StateFlow<List<Article>> = combine(query, category) { q, cat -> c.searchEncyclopedia(q, cat) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), c.contentRepository.articles())
}

@Composable
fun EncyclopediaScreen(nav: NavHostController) {
    val container = LocalAppContainer.current
    val vm: EncyclopediaViewModel = viewModel { EncyclopediaViewModel(container) }
    val query by vm.query.collectAsStateWithLifecycle()
    val category by vm.category.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Донишнома — аз А то Я", onBack = { nav.popBackStack() })
        OutlinedTextField(
            value = query,
            onValueChange = { vm.query.value = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("Ҷустуҷӯ: тариқат, байъат, латоиф…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SulukColors.Gold) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { vm.query.value = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Пок кардан", tint = SulukColors.Muted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SulukColors.Gold,
                unfocusedBorderColor = SulukColors.Gold.copy(alpha = 0.35f),
                cursorColor = SulukColors.Gold,
                focusedContainerColor = SulukColors.Emerald,
                unfocusedContainerColor = SulukColors.Emerald,
            ),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = SulukColors.Emerald,
                labelColor = SulukColors.Muted,
                selectedContainerColor = SulukColors.Gold,
                selectedLabelColor = SulukColors.EmeraldNight,
            )
            FilterChip(selected = category == null, onClick = { vm.category.value = null }, label = { Text("Ҳама") }, colors = chipColors)
            ArticleCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { vm.category.value = if (category == cat) null else cat },
                    label = { Text(cat.title) },
                    colors = chipColors,
                )
            }
        }
        if (results.isEmpty()) {
            EmptyState("Чизе ёфт нашуд. Калимаи дигарро санҷед.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(results, key = { it.id }) { a ->
                    GoldCard(onClick = { nav.navigate(Routes.article(a.id)) }) {
                        Text(a.category.title.uppercase(), style = MaterialTheme.typography.labelSmall, color = SulukColors.Gold)
                        Text(a.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                        Spacer(Modifier.height(2.dp))
                        Text(a.summary, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                    }
                }
            }
        }
    }
}

@Composable
fun ArticleScreen(nav: NavHostController, id: String) {
    val container = LocalAppContainer.current
    val article = container.contentRepository.article(id)
    val settings by container.settings.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(article?.category?.title ?: "Донишнома", onBack = { nav.popBackStack() }, actions = {
            if (article != null) tj.suluki.irfoni.presentation.components.FavoriteStar(article.id, "article", article.title)
        })
        if (article == null) {
            EmptyState("Мақола ёфт нашуд")
            return@Column
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(article.title, style = MaterialTheme.typography.headlineMedium, color = SulukColors.GoldLight)
            Spacer(Modifier.height(4.dp))
            Text(article.summary, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Muted)
            if (article.arabic.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                GoldCard(highlight = true) {
                    ArabicText(article.arabic, scale = settings.arabicScale, size = 24f)
                    Spacer(Modifier.height(8.dp))
                    ListenBar(article.arabic, "art_${article.id}")
                }
            }
            ReadAloudBar(article.id)
            OrnamentDivider()
            Text(article.body, style = MaterialTheme.typography.bodyLarge, color = SulukColors.Ivory)
            Spacer(Modifier.height(32.dp))
        }
    }
}


/** «Гӯш кардан»: the recording of an article or a hadith (assets/stories/read/[id].ogg), with a time line while it is open. */
@Composable
fun ReadAloudBar(id: String) {
    val c = LocalAppContainer.current
    val assets = LocalContext.current.assets
    val recorded = remember(id) { runCatching { assets.openFd("stories/$READ/$id.ogg").close() }.isSuccess }
    if (!recorded) return
    val play by c.storyPlayer.state.collectAsStateWithLifecycle()
    val mine = play.id == id && play.lang == READ
    var drag by remember(id) { mutableFloatStateOf(-1f) }
    DisposableEffect(id) {
        c.storyPlayer.setSpeed(c.stories.listen.value.speed)
        onDispose { if (c.storyPlayer.state.value.let { it.id == id && it.lang == READ }) c.storyPlayer.stop() }
    }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        tj.suluki.irfoni.presentation.components.ListenPill(
            if (mine && play.playing) Icons.Filled.Pause else Icons.Filled.Headphones,
            if (mine && play.playing) "Таваққуф" else if (mine && play.position in 1 until play.duration - 300) "Идома" else "Гӯш кардан (тоҷикӣ)",
            active = mine && play.playing,
        ) {
            when {
                mine && play.playing -> c.storyPlayer.pause()
                mine && !play.failed && play.position < play.duration - 300 -> c.storyPlayer.resume()
                else -> {
                    c.speaker.stop()
                    c.storyPlayer.play(id, READ)
                }
            }
        }
        if (mine && play.duration > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val at = if (drag >= 0f) (drag * play.duration).toInt() else play.position
                Text(clockOf(at), style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted)
                Slider(
                    value = (at / play.duration.toFloat()).coerceIn(0f, 1f),
                    onValueChange = { drag = it },
                    onValueChangeFinished = {
                        if (drag >= 0f) c.storyPlayer.seek((drag * play.duration).toInt())
                        drag = -1f
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(32.dp),
                    colors = SliderDefaults.colors(thumbColor = SulukColors.GoldLight, activeTrackColor = SulukColors.Gold, inactiveTrackColor = Color.White.copy(alpha = 0.14f)),
                )
                Text(clockOf(play.duration), style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted)
            }
        }
    }
}

private const val READ = "read"
private fun clockOf(ms: Int): String = "${ms / 60000}:${((ms / 1000) % 60).toString().padStart(2, '0')}"

/** Articles of one category (fiqh, books of the masters…). */
@Composable
fun ArticleListScreen(nav: NavHostController, category: String) {
    val c = LocalAppContainer.current
    val cat = ArticleCategory.entries.firstOrNull { it.name == category } ?: ArticleCategory.FIQH
    val list = remember(cat) { c.contentRepository.articles().filter { it.category == cat } }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(cat.title, onBack = { nav.popBackStack() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    when (cat) {
                        ArticleCategory.FIQH -> "Асосҳои фиқҳ мувофиқи мазҳаби Имоми Аъзам Абуҳанифа (р) — аз «Нур-ул-изоҳ», «Мухтасар-ул-Қудурӣ» ва «Ҳидоя», ба забони содда. Барои масъалаҳои хос ба имом ва муфтӣ муроҷиат кунед."
                        ArticleCategory.MASTERS -> "Аз китобҳои бузургони тариқат: Мавлавӣ, Аттор, Ғаззолӣ, Ҳуҷвирӣ, Саъдӣ, Ҷомӣ ва машоихи Хоҷагон. Ҳар мақоларо бо тугмаи «Гӯш кардан» ҳамчун китоби овозӣ шунидан мумкин аст."
                        else -> cat.title
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
            items(list, key = { it.id }) { a ->
                GoldCard(onClick = { nav.navigate(Routes.article(a.id)) }) {
                    Text(a.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                    Spacer(Modifier.height(2.dp))
                    Text(a.summary, style = MaterialTheme.typography.bodySmall, color = SulukColors.Ivory)
                }
            }
        }
    }
}
