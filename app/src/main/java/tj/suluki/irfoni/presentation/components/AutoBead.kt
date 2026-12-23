package tj.suluki.irfoni.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.BeadSound

/** Interval presets for automatic counting, in ms per bead. */
val AutoPresets = listOf("Оҳиста" to 2200, "Миёна" to 1300, "Тез" to 750)

/**
 * Controls for automatic counting: start/stop, tempo (slow, medium, fast or exact), and the bead sound.
 * With automatic counting the phone keeps the rhythm, so the heart stays with the zikr instead of the screen.
 */
@Composable
fun AutoBeadBar(running: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onToggle,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (running) SulukColors.Jade else SulukColors.EmeraldLight,
                contentColor = if (running) SulukColors.EmeraldNight else SulukColors.Ivory,
            ),
        ) {
            Icon(if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(if (running) "Бас" else "Худкор", maxLines = 1)
        }
        Row(
            Modifier
                .weight(1f)
                .padding(start = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AutoPresets.forEach { (title, ms) ->
                FilterChip(
                    selected = extra.autoMs == ms,
                    onClick = { c.extra.update { it.copy(autoMs = ms) } },
                    label = { Text(title, maxLines = 1) },
                    colors = sulukChipColors(),
                )
            }
        }
        IconButton(onClick = { showSettings = true }) {
            Icon(Icons.Filled.GraphicEq, contentDescription = "Садо ва суръат", tint = SulukColors.GoldLight)
        }
    }
    if (showSettings) BeadSettingsDialog { showSettings = false }
}

@Composable
fun BeadSettingsDialog(onDismiss: () -> Unit) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Садои тасбеҳ ва суръат", color = SulukColors.GoldLight) },
        text = {
            Column {
                Text("Садои дона", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                BeadSound.entries.forEach { b ->
                    Text(
                        (if (extra.beadSound == b.name) "● " else "○ ") + b.title,
                        color = if (extra.beadSound == b.name) SulukColors.GoldLight else SulukColors.Ivory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                c.extra.update { it.copy(beadSound = b.name) }
                                c.feedback.playBead(b)
                            }
                            .padding(vertical = 7.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Суръат: як дона дар ${"%.1f".format(extra.autoMs / 1000f)} сония (${60000 / extra.autoMs.coerceAtLeast(1)} дар як дақиқа)",
                    style = MaterialTheme.typography.labelLarge,
                    color = SulukColors.Gold,
                )
                Slider(
                    value = extra.autoMs.toFloat(),
                    onValueChange = { v -> c.extra.update { it.copy(autoMs = (v / 50f).toInt() * 50) } },
                    valueRange = 400f..5000f,
                    colors = SliderDefaults.colors(thumbColor = SulukColors.Gold, activeTrackColor = SulukColors.Gold),
                )
                Text(
                    "Тасбеҳи худкор худаш мешуморад ва садо медиҳад; шумо танҳо зикр мекунед ва дил ҳозир мемонад. Ҳангоми зикр экран хомӯш намешавад. Садоро дар «Танзимот» хомӯш кардан мумкин аст.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Хуб", color = SulukColors.Gold) } },
        containerColor = SulukColors.Emerald,
    )
}
