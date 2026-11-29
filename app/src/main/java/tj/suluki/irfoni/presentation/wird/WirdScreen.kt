package tj.suluki.irfoni.presentation.wird

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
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
import tj.suluki.irfoni.domain.model.WirdToday
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.StatPill
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.DateUtil

class WirdViewModel(private val c: AppContainer) : ViewModel() {
    val wirds: StateFlow<List<WirdToday>> =
        c.wirdRepository.observeToday().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val streak: StateFlow<Int> =
        c.wirdRepository.observeStreak().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun toggle(w: WirdToday) {
        if (!w.done) c.feedback.stepDone()
        viewModelScope.launch { c.wirdRepository.toggle(w.wird.id) }
    }

    fun increment(w: WirdToday) {
        if (w.count + 1 == w.wird.target) c.feedback.stepDone() else c.feedback.tick()
        viewModelScope.launch { c.wirdRepository.increment(w.wird.id, w.wird.target) }
    }

    fun add(title: String, description: String, target: Int) {
        viewModelScope.launch { c.wirdRepository.addCustom(title, description, target) }
    }

    fun delete(id: String) {
        viewModelScope.launch { c.wirdRepository.deleteCustom(id) }
    }
}

@Composable
fun WirdScreen(nav: NavHostController) {
    val container = LocalAppContainer.current
    val vm: WirdViewModel = viewModel { WirdViewModel(container) }
    val wirds by vm.wirds.collectAsStateWithLifecycle()
    val streak by vm.streak.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val done = wirds.count { it.done }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight) {
                Icon(Icons.Filled.Add, contentDescription = "Вирди нав")
            }
        },
        topBar = { SulukTopBar("Ҷадвали вирдҳои рӯзона", onBack = { nav.popBackStack() }) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                GoldCard(highlight = true) {
                    Text(DateUtil.formatToday(), style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                    Text(DateUtil.hijriToday(), style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { if (wirds.isEmpty()) 0f else done.toFloat() / wirds.size },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = SulukColors.Jade,
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatPill("Иҷро шуд", "$done / ${wirds.size}", Modifier.weight(1f))
                        StatPill("Рӯзҳои пайдарпай", "$streak", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Ҷадвал ҳар шаб пас аз нисфи шаб худкор аз нав оғоз мешавад.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SulukColors.Muted,
                    )
                }
            }
            items(wirds, key = { it.wird.id }) { w -> WirdRow(w, vm) }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Вирди нав", color = SulukColors.GoldLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Ном") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Тавсиф (ихтиёрӣ)") })
                    OutlinedTextField(
                        value = target,
                        onValueChange = { v -> target = v.filter { it.isDigit() }.take(5) },
                        label = { Text("Шумора") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank(),
                    onClick = {
                        vm.add(title.trim(), desc.trim(), target.toIntOrNull() ?: 1)
                        showAdd = false
                    },
                ) { Text("Илова", color = SulukColors.Gold) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Бекор", color = SulukColors.Muted) } },
            containerColor = SulukColors.Emerald,
        )
    }
}

@Composable
private fun WirdRow(w: WirdToday, vm: WirdViewModel) {
    GoldCard(padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .background(if (w.done) SulukColors.Jade else Color.Transparent, CircleShape)
                    .border(2.dp, if (w.done) SulukColors.Jade else SulukColors.Gold.copy(alpha = 0.6f), CircleShape)
                    .clickable { vm.toggle(w) },
                contentAlignment = Alignment.Center,
            ) {
                if (w.done) Icon(Icons.Filled.Check, contentDescription = "Иҷро шуд", tint = SulukColors.EmeraldNight, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    w.wird.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (w.done) SulukColors.Muted else SulukColors.Ivory,
                    textDecoration = if (w.done) TextDecoration.LineThrough else TextDecoration.None,
                )
                if (w.wird.description.isNotBlank()) {
                    Text(w.wird.description, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                }
            }
            if (w.wird.target > 1) {
                Box(
                    Modifier
                        .background(SulukColors.Gold.copy(alpha = 0.15f), CircleShape)
                        .clickable { vm.increment(w) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text("${w.count}/${w.wird.target}", color = SulukColors.GoldLight, style = MaterialTheme.typography.labelLarge)
                }
            }
            if (w.wird.isCustom) {
                IconButton(onClick = { vm.delete(w.wird.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Нест кардан", tint = SulukColors.Muted)
                }
            }
        }
    }
}
