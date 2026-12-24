package tj.suluki.irfoni.presentation.living

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import tj.suluki.irfoni.presentation.components.AddSoundChip
import tj.suluki.irfoni.presentation.components.BeadSoundPicker
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.NaturePicker
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.OwnTracks
import tj.suluki.irfoni.util.Track

/** All sounds in one place: the user's own, the pieces of the app, nature, and the beads. */
@Composable
fun SoundsScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val mine by c.mySounds.tracks.collectAsStateWithLifecycle()
    val playing by c.music.playing.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var renaming by remember { mutableStateOf<Track?>(null) }
    var removing by remember { mutableStateOf<Track?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            c.music.stop()
            c.ambient.stop()
        }
    }
    fun toggle(t: Track) {
        if (playing == t.id) c.music.stop() else {
            c.music.volume = c.extra.state.value.trackVolume
            c.music.play(t)
        }
    }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Садоҳо", onBack = { nav.popBackStack() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SectionTitle("Садоҳои ман") }
            if (mine.isEmpty()) item {
                Text(
                    "Аз телефон ҳар садо ё видеоро (ё бастаи садоҳо — zip) илова кунед; аз видео танҳо садояш гирифта мешавад. Он дар телефони шумо мемонад ва дар зикру муроқиба навохта мешавад.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SulukColors.Muted,
                )
            }
            items(mine, key = { it.id }) { t -> TrackRow(t, playing == t.id, { toggle(t) }, { renaming = t }, { removing = t }) }
            item { AddSoundChip { toggle(it) } }
            item { SectionTitle("Оҳангҳои барнома") }
            items(OwnTracks, key = { it.id }) { t -> TrackRow(t, playing == t.id, { toggle(t) }) }
            item { NaturePicker() }
            item { Column { BeadSoundPicker() } }
        }
    }
    renaming?.let { t ->
        var name by remember(t.id) { mutableStateOf(t.title) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Номи садо", color = SulukColors.GoldLight) },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) scope.launch { c.mySounds.rename(t.id, name) }
                    renaming = null
                }) { Text("Нигоҳ доштан", color = SulukColors.Gold) }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Бекор", color = SulukColors.Muted) } },
            containerColor = SulukColors.Emerald,
        )
    }
    removing?.let { t ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Нест кардан?", color = SulukColors.GoldLight) },
            text = { Text("«${t.title}» аз барнома нест мешавад. Файли аслӣ дар телефон мемонад.", color = SulukColors.Ivory) },
            confirmButton = {
                TextButton(onClick = {
                    if (playing == t.id) c.music.stop(0.3f)
                    scope.launch { c.mySounds.remove(t.id) }
                    removing = null
                }) { Text("Нест кардан", color = SulukColors.Ruby) }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Бекор", color = SulukColors.Muted) } },
            containerColor = SulukColors.Emerald,
        )
    }
}

@Composable
private fun TrackRow(t: Track, on: Boolean, onPlay: () -> Unit, onRename: (() -> Unit)? = null, onRemove: (() -> Unit)? = null) {
    GoldCard(onClick = onPlay, highlight = on, padding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(SulukColors.Gold.copy(alpha = if (on) 0.35f else 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(if (on) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = if (on) "Бас" else "Шунидан", tint = SulukColors.GoldLight)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t.hint, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onRename != null) IconButton(onClick = onRename) { Icon(Icons.Filled.Edit, contentDescription = "Номро дигар кардан", tint = SulukColors.Muted) }
            if (onRemove != null) IconButton(onClick = onRemove) { Icon(Icons.Filled.Delete, contentDescription = "Нест кардан", tint = SulukColors.Muted) }
        }
    }
}
