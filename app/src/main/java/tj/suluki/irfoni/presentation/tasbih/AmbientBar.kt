package tj.suluki.irfoni.presentation.tasbih

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tj.suluki.irfoni.presentation.components.sulukChipColors
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.AmbientType

/** Calming sound chooser for muraqaba: ney, drone, rain, waves, bowl, heartbeat. */
@Composable
fun AmbientBar() {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    var playing by remember { mutableStateOf(c.ambient.isPlaying) }
    val current = runCatching { AmbientType.valueOf(extra.ambient) }.getOrDefault(AmbientType.NEY)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = {
                if (playing) {
                    c.ambient.stop()
                    playing = false
                } else {
                    c.ambient.volume = extra.ambientVolume
                    c.ambient.play(if (current == AmbientType.NONE) AmbientType.NEY else current)
                    playing = true
                }
            }) {
                Icon(
                    if (playing) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (playing) "Хомӯш кардани садо" else "Садои оромбахш",
                    tint = if (playing) SulukColors.Jade else SulukColors.GoldLight,
                )
            }
            val colors = sulukChipColors()
            AmbientType.entries.filter { it != AmbientType.NONE }.forEach { t ->
                FilterChip(
                    selected = current == t,
                    onClick = {
                        c.extra.update { it.copy(ambient = t.name) }
                        c.ambient.volume = extra.ambientVolume
                        c.ambient.play(t)
                        playing = true
                    },
                    label = { Text(t.title, maxLines = 1) },
                    colors = colors,
                )
            }
        }
        if (playing) {
            Slider(
                value = extra.ambientVolume,
                onValueChange = { v ->
                    c.ambient.volume = v
                    c.extra.update { it.copy(ambientVolume = v) }
                },
                colors = SliderDefaults.colors(thumbColor = SulukColors.Gold, activeTrackColor = SulukColors.Gold),
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}
