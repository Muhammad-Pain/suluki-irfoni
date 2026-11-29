package tj.suluki.irfoni.presentation.journal

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.domain.model.JournalEntry
import tj.suluki.irfoni.domain.model.JournalStates
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.DateUtil

class JournalViewModel(c: AppContainer) : ViewModel() {
    val filter = MutableStateFlow<String?>(null)
    val entries: StateFlow<List<JournalEntry>> =
        combine(c.journalRepository.observeAll(), filter) { list, f -> if (f == null) list else list.filter { it.state == f } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

private val chipColors: SelectableChipColors
    @Composable get() = FilterChipDefaults.filterChipColors(
        containerColor = SulukColors.Emerald,
        labelColor = SulukColors.Muted,
        selectedContainerColor = SulukColors.Gold,
        selectedLabelColor = SulukColors.EmeraldNight,
    )

@Composable
fun JournalScreen(nav: NavHostController) {
    val container = LocalAppContainer.current
    val vm: JournalViewModel = viewModel { JournalViewModel(container) }
    val entries by vm.entries.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { SulukTopBar("Дафтари мурид", onBack = { nav.popBackStack() }) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { nav.navigate(Routes.journalEdit(0L)) },
                containerColor = SulukColors.Gold,
                contentColor = SulukColors.EmeraldNight,
            ) { Icon(Icons.Filled.Add, contentDescription = "Навиштаи нав") }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = filter == null, onClick = { vm.filter.value = null }, label = { Text("Ҳама") }, colors = chipColors)
                JournalStates.forEach { st ->
                    FilterChip(
                        selected = filter == st,
                        onClick = { vm.filter.value = if (filter == st) null else st },
                        label = { Text(st) },
                        colors = chipColors,
                    )
                }
            }
            if (entries.isEmpty()) {
                EmptyState("Ҳоло навиштае нест. Аҳвол, рӯёҳо ва андешаҳои рӯҳонии худро бо тугмаи «+» сабт кунед. Ҳама чиз танҳо дар телефони шумо нигоҳ дошта мешавад.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(entries, key = { it.id }) { e ->
                        GoldCard(onClick = { nav.navigate(Routes.journalEdit(e.id)) }) {
                            Row {
                                Text(DateUtil.formatMillis(e.createdAt), style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold, modifier = Modifier.weight(1f))
                                if (e.state.isNotBlank()) Text(e.state, style = MaterialTheme.typography.labelMedium, color = SulukColors.Jade)
                            }
                            if (e.title.isNotBlank()) Text(e.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                            Text(e.body, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Muted, maxLines = 3)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${e.tariqa.title} · сабақи ${e.lessonNumber}: ${e.lessonTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SulukColors.GoldDim,
                            )
                        }
                    }
                }
            }
        }
    }
}

class JournalEditViewModel(private val c: AppContainer, private val id: Long) : ViewModel() {
    var title by mutableStateOf("")
    var body by mutableStateOf("")
    var state by mutableStateOf("")
    var loaded by mutableStateOf(false)
    private var original: JournalEntry? = null

    init {
        viewModelScope.launch {
            if (id != 0L) {
                c.journalRepository.get(id)?.let {
                    original = it
                    title = it.title
                    body = it.body
                    state = it.state
                }
            }
            loaded = true
        }
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val o = original
            val entry = if (o != null) {
                o.copy(title = title.trim(), body = body.trim(), state = state)
            } else {
                val settings = c.settingsRepository.settings.first()
                val progress = c.observeProgress(settings.activeTariqa).first()
                val lesson = progress.current?.lesson
                JournalEntry(
                    id = 0L,
                    createdAt = System.currentTimeMillis(),
                    title = title.trim(),
                    body = body.trim(),
                    state = state,
                    tariqa = settings.activeTariqa,
                    lessonNumber = lesson?.number ?: 0,
                    lessonTitle = lesson?.title ?: "",
                )
            }
            c.journalRepository.save(entry)
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            if (id != 0L) c.journalRepository.delete(id)
            onDone()
        }
    }
}

@Composable
fun JournalEditScreen(nav: NavHostController, id: Long) {
    val container = LocalAppContainer.current
    val vm: JournalEditViewModel = viewModel(key = "journal_$id") { JournalEditViewModel(container, id) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SulukColors.Gold,
        unfocusedBorderColor = SulukColors.Gold.copy(alpha = 0.35f),
        cursorColor = SulukColors.Gold,
        focusedContainerColor = SulukColors.Emerald,
        unfocusedContainerColor = SulukColors.Emerald,
    )

    Column(Modifier.fillMaxSize().imePadding()) {
        SulukTopBar(if (id == 0L) "Навиштаи нав" else "Таҳрир", onBack = { nav.popBackStack() }) {
            if (id != 0L) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Нест кардан", tint = SulukColors.Muted)
                }
            }
            IconButton(
                enabled = vm.body.isNotBlank() || vm.title.isNotBlank(),
                onClick = { vm.save { nav.popBackStack() } },
            ) {
                Icon(Icons.Filled.Check, contentDescription = "Нигоҳ доштан", tint = SulukColors.Gold)
            }
        }
        if (!vm.loaded) return@Column
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Ҳолат (аҳвол)", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                JournalStates.forEach { st ->
                    FilterChip(
                        selected = vm.state == st,
                        onClick = { vm.state = if (vm.state == st) "" else st },
                        label = { Text(st) },
                        colors = chipColors,
                    )
                }
            }
            OutlinedTextField(
                value = vm.title,
                onValueChange = { vm.title = it },
                label = { Text("Сарлавҳа") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
            )
            OutlinedTextField(
                value = vm.body,
                onValueChange = { vm.body = it },
                label = { Text("Аҳвол, рӯё, андеша…") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
            )
            Text(
                "Навишта бо сана ва сабақи ҷорӣ тамға мешавад ва танҳо дар ҳамин дастгоҳ нигоҳ дошта мешавад.",
                style = MaterialTheme.typography.labelSmall,
                color = SulukColors.Muted,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Нест кардан?") },
            text = { Text("Ин навишта комилан нест карда мешавад.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete { nav.popBackStack() }
                }) { Text("Нест кардан", color = SulukColors.Ruby) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Бекор") } },
            containerColor = SulukColors.Emerald,
        )
    }
}
