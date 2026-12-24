package tj.suluki.irfoni.presentation.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.AmbientType
import tj.suluki.irfoni.util.OwnTracks
import tj.suluki.irfoni.util.Track

/** Nature and quiet tones that are made while they play. The old synthetic ney gave its place to the real one. */
val NatureSounds = listOf(
    AmbientType.RAIN, AmbientType.WAVES, AmbientType.STREAM, AmbientType.BREEZE, AmbientType.NIGHT,
    AmbientType.HEART, AmbientType.DRONE, AmbientType.BOWL,
)

/** Background for zikr and muraqaba in two layers that can sound together: a calm piece, and nature. */
@Composable
fun AmbientBar() {
    val c = LocalAppContainer.current
    val playing by c.music.playing.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth()) {
        MusicPicker(selected = playing.orEmpty()) { id ->
            val t = c.mySounds.find(id)
            if (t == null) c.music.stop() else {
                c.extra.update { it.copy(track = id) }
                c.music.volume = c.extra.state.value.trackVolume
                c.music.play(t)
            }
        }
        NaturePicker()
        Text(
            "Ҳарду қабатро якҷоя монондан мумкин: масалан най ва борон. Ҳангоми тиловати Қуръон оҳанг худ хомӯш мешавад. Кӣ оҳанг намехоҳад — танҳо табиатро гирад.",
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Muted,
        )
    }
}

/** Calm pieces of the app and the sounds of the user. With [auto] the first choice is the one that fits the landscape. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicPicker(selected: String, auto: Boolean = false, onPick: (String) -> Unit) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val mine by c.mySounds.tracks.collectAsStateWithLifecycle()
    val colors = sulukChipColors()
    Text("Оҳанги ором", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold, modifier = Modifier.padding(top = 4.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (auto) FilterChip(selected == "auto", { onPick("auto") }, { Text("Мувофиқи манзара") }, colors = colors)
        FilterChip(selected.isEmpty(), { onPick("") }, { Text("Хомӯш") }, colors = colors)
        (mine + OwnTracks).forEach { t: Track ->
            FilterChip(selected == t.id, { onPick(t.id) }, { Text(t.title, maxLines = 1) }, colors = colors)
        }
        AddSoundChip { onPick(it.id) }
    }
    if (selected.isNotEmpty()) {
        VolumeRow(extra.trackVolume) { v ->
            c.music.volume = v
            c.extra.update { it.copy(trackVolume = v) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NaturePicker() {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val now by c.ambient.playing.collectAsStateWithLifecycle()
    val colors = sulukChipColors()
    Text("Табиат", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold, modifier = Modifier.padding(top = 6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(now == AmbientType.NONE, { c.ambient.stop() }, { Text("Хомӯш") }, colors = colors)
        NatureSounds.forEach { t ->
            FilterChip(
                selected = now == t,
                onClick = {
                    if (now == t) c.ambient.stop() else {
                        c.extra.update { it.copy(ambient = t.name) }
                        c.ambient.volume = extra.ambientVolume
                        c.ambient.play(t)
                    }
                },
                label = { Text(t.title, maxLines = 1) },
                colors = colors,
            )
        }
    }
    if (now != AmbientType.NONE) {
        VolumeRow(extra.ambientVolume) { v ->
            c.ambient.volume = v
            c.extra.update { it.copy(ambientVolume = v) }
        }
    }
}

@Composable
private fun VolumeRow(value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Баландии садо", tint = SulukColors.GoldLight, modifier = Modifier.size(20.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0.03f..1f,
            colors = SliderDefaults.colors(thumbColor = SulukColors.Gold, activeTrackColor = SulukColors.Gold),
            modifier = Modifier.weight(1f).padding(start = 10.dp),
        )
    }
}

/** Takes any audio or video of the phone; only its sound is kept, inside the app. */
@Composable
fun AddSoundChip(onAdded: (Track) -> Unit) {
    val c = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                val t = runCatching { c.mySounds.add(uri) }.getOrNull()
                busy = false
                failed = t == null
                if (t != null) onAdded(t)
            }
        }
    }
    AssistChip(
        onClick = { if (!busy) runCatching { open.launch(arrayOf("audio/*", "video/*", "application/zip", "application/x-zip-compressed", "application/octet-stream")) }.onFailure { failed = true } },
        label = { Text(if (failed) "Садо ёфт нашуд — дигар файл" else "Садои худам", maxLines = 1) },
        leadingIcon = {
            if (busy) CircularProgressIndicator(Modifier.size(16.dp), color = SulukColors.Gold, strokeWidth = 2.dp)
            else Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        },
        colors = AssistChipDefaults.assistChipColors(labelColor = SulukColors.GoldLight, leadingIconContentColor = SulukColors.GoldLight),
    )
}
