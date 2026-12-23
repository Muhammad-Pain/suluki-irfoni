package tj.suluki.irfoni.presentation.encyclopedia

import androidx.compose.runtime.remember
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
            ReadAloudBar(article.title + ".\n" + article.body, "read_${article.id}")
            OrnamentDivider()
            Text(article.body, style = MaterialTheme.typography.bodyLarge, color = SulukColors.Ivory)
            Spacer(Modifier.height(32.dp))
        }
    }
}


/** «Гӯш кардан»: the phone reads a Tajik text aloud, like an audiobook. */
@Composable
fun ReadAloudBar(text: String, id: String) {
    val c = LocalAppContainer.current
    val speaking by c.reader.speaking.collectAsStateWithLifecycle()
    val voice by c.reader.voice.collectAsStateWithLifecycle()
    val active = speaking == id
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        tj.suluki.irfoni.presentation.components.ListenPill(
            if (active) Icons.Filled.Stop else Icons.Filled.Headphones,
            if (active) "Қатъ" else "Гӯш кардан (китоби овозӣ)",
            active = active,
        ) { if (active) c.reader.stop() else c.reader.speak(text, id) }
        if (active && voice == "ru") {
            Text(
                "Дар телефон овози тоҷикӣ нест — бо овози русӣ хонда мешавад; талаффуз комил нест.",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Muted,
            )
        }
    }
}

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
