package tj.suluki.irfoni.presentation.prayers

import tj.suluki.irfoni.data.content.QuranRefs
import tj.suluki.irfoni.presentation.components.ListenBar
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.domain.model.AppSettings
import tj.suluki.irfoni.domain.model.Khatm
import tj.suluki.irfoni.domain.model.KhatmProgress
import tj.suluki.irfoni.domain.model.PrayerItem
import tj.suluki.irfoni.presentation.components.ArabicText
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.OrnamentDivider
import tj.suluki.irfoni.presentation.components.ProgressRing
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle

class PrayersViewModel(c: AppContainer) : ViewModel() {
    val duroods = c.contentRepository.duroods()
    val duas = c.contentRepository.duas()
    val khatms = c.contentRepository.khatms()
    val khatmProgress: StateFlow<Map<String, KhatmProgress>> =
        c.khatmRepository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val settings: StateFlow<AppSettings> = c.settings
}

@Composable
fun PrayersScreen(nav: NavHostController) {
    val container = LocalAppContainer.current
    val vm: PrayersViewModel = viewModel { PrayersViewModel(container) }
    val progress by vm.khatmProgress.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Дурудҳо", "Хатмҳо", "Дуоҳо")

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Дуруду хатм ва дуоҳо", onBack = { nav.popBackStack() })
        TabRow(
            selectedTabIndex = tab,
            containerColor = Color.Transparent,
            contentColor = SulukColors.Gold,
        ) {
            tabs.forEachIndexed { i, title ->
                Tab(
                    selected = tab == i,
                    onClick = { tab = i },
                    text = { Text(title, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal) },
                    selectedContentColor = SulukColors.GoldLight,
                    unselectedContentColor = SulukColors.Muted,
                )
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tab) {
                0 -> items(vm.duroods, key = { it.id }) { p -> PrayerCard(p, settings) { nav.navigate(Routes.prayer(p.id)) } }
                1 -> items(vm.khatms, key = { it.id }) { k -> KhatmCard(k, progress[k.id]) { nav.navigate(Routes.khatm(k.id)) } }
                else -> items(vm.duas, key = { it.id }) { p -> PrayerCard(p, settings) { nav.navigate(Routes.prayer(p.id)) } }
            }
        }
    }
}

@Composable
private fun PrayerCard(p: PrayerItem, settings: AppSettings, onCount: () -> Unit) {
    var expanded by rememberSaveable(p.id) { mutableStateOf(false) }
    GoldCard(Modifier.animateContentSize(), onClick = { expanded = !expanded }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight, modifier = Modifier.weight(1f))
            Text("×${p.recommendedCount}", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
        }
        Spacer(Modifier.height(8.dp))
        Text(p.arabic, style = arabicStyle(settings.arabicScale, 22f), modifier = Modifier.fillMaxWidth(), maxLines = if (expanded) Int.MAX_VALUE else 3)
        if (expanded) {
            if (settings.showReading) {
                Spacer(Modifier.height(8.dp))
                Text(p.reading, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory.copy(alpha = 0.9f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            OrnamentDivider()
            Label("Маъно")
            Text(p.meaning, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
            Spacer(Modifier.height(8.dp))
            Label("Аз они кӣ / манбаъ")
            Text(p.origin, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
            Spacer(Modifier.height(8.dp))
            Label("Мақсад ва вақт")
            Text(p.purpose, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onCount,
                colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Шумориш бо тасбеҳ")
            }
        } else {
            Text("Барои шарҳ ламс кунед", style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
}

@Composable
private fun KhatmCard(k: Khatm, progress: KhatmProgress?, onOpen: () -> Unit) {
    GoldCard(onClick = onOpen) {
        Text(k.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
        Text(k.origin, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
        Spacer(Modifier.height(8.dp))
        k.steps.forEachIndexed { i, s ->
            val current = progress != null && progress.stepIndex == i && (progress.stepCount > 0 || i > 0)
            Text(
                "${i + 1}. ${s.title} — ${s.count} бор",
                style = MaterialTheme.typography.bodySmall,
                color = if (current) SulukColors.Jade else SulukColors.Ivory,
                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Хатм шуд: ${progress?.completedTimes ?: 0} бор",
                style = MaterialTheme.typography.labelMedium,
                color = SulukColors.Gold,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (progress != null && (progress.stepIndex > 0 || progress.stepCount > 0)) "Идома →" else "Оғоз →",
                style = MaterialTheme.typography.labelLarge,
                color = SulukColors.GoldLight,
            )
        }
    }
}

/** Maps a prayer to the daily wird it fulfils. */
internal fun wirdFor(p: PrayerItem): String? = when {
    p.id.startsWith("durood") || p.id == "z_salawat" -> "w_durood"
    p.id == "z_istighfar" || p.id == "dua_tawba" || p.id == "dua_istighfar_qayyum" || p.id == "dua_sayyid_istighfar" -> "w_istighfar"
    else -> null
}

@Composable
fun PrayerCounterScreen(nav: NavHostController, id: String) {
    val container = LocalAppContainer.current
    val p = container.contentRepository.prayer(id)
    val settings by container.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var count by rememberSaveable(id) { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar(p?.title ?: "Шумориш", onBack = { nav.popBackStack() }, actions = {
            if (p != null) tj.suluki.irfoni.presentation.components.FavoriteStar(p.id, "prayer", p.title)
        })
        if (p == null) {
            EmptyState("Ёфт нашуд")
            return@Column
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            GoldCard(highlight = true) {
                ArabicText(p.arabic, scale = settings.arabicScale, size = 26f)
                if (settings.showReading) {
                    Spacer(Modifier.height(8.dp))
                    Text(p.reading, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(10.dp))
                ListenBar(p.arabic, p.id, QuranRefs[p.id] ?: "")
            }
            Spacer(Modifier.height(10.dp))
            Text(p.meaning, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (p.purpose.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text("Кай ва чӣ гуна: ${p.purpose}", style = MaterialTheme.typography.bodySmall, color = SulukColors.GoldLight, modifier = Modifier.fillMaxWidth())
            }
            if (p.origin.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("Манбаъ: ${p.origin}", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val target = p.recommendedCount.coerceAtLeast(1)
            BigCounter(count = count, target = target, label = if (count >= target) "Давр ${count / target} ✓" else "ламс кунед") {
                count += 1
                if (count % target == 0) container.feedback.complete() else container.feedback.tick()
                val w = wirdFor(p)
                if (w != null) scope.launch { container.wirdRepository.increment(w, 100) }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { count = 0 }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Аз нав", tint = SulukColors.GoldLight)
                }
                TextButton(onClick = { nav.navigate(Routes.living(p.id)) }) {
                    Text("Бо тасбеҳи зинда", color = SulukColors.GoldLight)
                }
            }
        }
    }
}

@Composable
fun BigCounter(count: Int, target: Int, label: String, onTap: () -> Unit) {
    Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
        ProgressRing(count.toFloat() / target.coerceAtLeast(1), Modifier.fillMaxSize(), stroke = 8.dp)
        Box(
            Modifier
                .size(140.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(SulukColors.GoldLight, SulukColors.Gold, Color(0xFF8C6B16))))
                .border(2.dp, SulukColors.GoldLight, CircleShape)
                .clickable(onClick = onTap),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$count", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = SulukColors.EmeraldNight)
                Text("/ $target", fontSize = 13.sp, color = SulukColors.EmeraldNight.copy(alpha = 0.75f))
                Text(label, fontSize = 11.sp, color = SulukColors.EmeraldNight.copy(alpha = 0.75f))
            }
        }
    }
}

class KhatmViewModel(private val c: AppContainer, val khatm: Khatm) : ViewModel() {
    val progress: StateFlow<KhatmProgress?> =
        c.khatmRepository.observe(khatm.id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    var finishedMessage by mutableStateOf(false)

    fun tap() {
        viewModelScope.launch {
            val r = c.khatmRepository.tap(khatm)
            when {
                r.khatmCompleted -> {
                    c.feedback.complete()
                    if (khatm.id == "khatm_khojagon") c.wirdRepository.markDone("w_khatm")
                    finishedMessage = true
                }
                r.stepCompleted -> c.feedback.stepDone()
                else -> c.feedback.tick()
            }
        }
    }

    fun reset() {
        viewModelScope.launch { c.khatmRepository.reset(khatm.id) }
    }
}

@Composable
fun KhatmScreen(nav: NavHostController, id: String) {
    val container = LocalAppContainer.current
    val khatm = container.contentRepository.khatm(id)
    if (khatm == null) {
        Column(Modifier.fillMaxSize()) {
            SulukTopBar("Хатм", onBack = { nav.popBackStack() })
            EmptyState("Хатм ёфт нашуд")
        }
        return
    }
    val vm: KhatmViewModel = viewModel(key = "khatm_$id") { KhatmViewModel(container, khatm) }
    val progress by vm.progress.collectAsStateWithLifecycle()
    val settings by container.settings.collectAsStateWithLifecycle()
    val stepIndex = progress?.stepIndex?.coerceIn(0, khatm.steps.lastIndex) ?: 0
    val stepCount = progress?.stepCount ?: 0
    val step = khatm.steps[stepIndex]
    val listState = rememberLazyListState()
    LaunchedEffect(stepIndex) { listState.animateScrollToItem(stepIndex) }

    val doneBefore = khatm.steps.take(stepIndex).sumOf { it.count } + stepCount
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(khatm.title, onBack = { nav.popBackStack() }) {
            IconButton(onClick = { vm.reset() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Аз нав", tint = SulukColors.Gold)
            }
        }
        Text(
            khatm.purpose,
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Muted,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LinearProgressIndicator(
            progress = { doneBefore.toFloat() / khatm.totalCount.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .height(6.dp),
            color = SulukColors.Gold,
            trackColor = Color.White.copy(alpha = 0.08f),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(khatm.steps) { i, s ->
                val state = when {
                    i < stepIndex -> 2
                    i == stepIndex -> 1
                    else -> 0
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (state == 1) SulukColors.Gold.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.03f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state == 2) Icon(Icons.Filled.Check, contentDescription = null, tint = SulukColors.Jade, modifier = Modifier.size(16.dp))
                    else Text("${i + 1}", color = if (state == 1) SulukColors.GoldLight else SulukColors.Muted)
                    Spacer(Modifier.width(10.dp))
                    Text(s.title, color = if (state == 1) SulukColors.Ivory else SulukColors.Muted, modifier = Modifier.weight(1f), maxLines = 1)
                    Text("${if (state == 1) stepCount else if (state == 2) s.count else 0}/${s.count}", color = SulukColors.Gold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text("Қадами ${stepIndex + 1}: ${step.title}", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
            Spacer(Modifier.height(6.dp))
            ArabicText(step.arabic, scale = settings.arabicScale, size = 24f)
            if (settings.showReading) {
                Spacer(Modifier.height(6.dp))
                Text(step.reading, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
            ListenBar(step.arabic, "khatm_step_$stepIndex")
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BigCounter(stepCount, step.count, "Хатм: ${progress?.completedTimes ?: 0}") { vm.tap() }
        }
    }

    if (vm.finishedMessage) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { vm.finishedMessage = false },
            title = { Text("Хатм анҷом ёфт", color = SulukColors.GoldLight) },
            text = { Text("«${khatm.title}» ба итмом расид. Акнун дуо кунед — ҳар дуое, ки дар замимаи хатм бошад, аз ҷон аст.", color = SulukColors.Ivory) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { vm.finishedMessage = false }) {
                    Text("Омин", color = SulukColors.Gold)
                }
            },
            containerColor = SulukColors.Emerald,
        )
    }
}
