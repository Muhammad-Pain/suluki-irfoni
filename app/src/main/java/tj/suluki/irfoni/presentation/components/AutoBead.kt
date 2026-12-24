package tj.suluki.irfoni.presentation.components

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.BeadSound

/** Interval presets for automatic counting, in ms per bead. */
val AutoPresets = listOf("Оҳиста" to 2000, "Миёна" to 1000, "Тез" to 700)

/**
 * Controls for automatic counting: start/stop, tempo (slow, medium, fast or exact), and the bead sound.
 * With automatic counting the phone keeps the rhythm, so the heart stays with the zikr instead of the screen.
 */
@Composable
fun AutoBeadBar(running: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }
    // the background sound belongs to the zikr that is on screen
    DisposableEffect(Unit) { onDispose { c.ambient.stop(); c.music.stop() } }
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

/** Everything about sound in one sheet: the bead, its loudness, the tempo, and the background. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeadSettingsDialog(onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SulukColors.EmeraldDeep,
        contentColor = SulukColors.Ivory,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
        ) {
            Text("Садо ва фазои зикр", style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight)
            BeadSoundPicker()
            TempoSlider()
            SectionTitle("Фазои ором дар паси зикр")
            AmbientBar()
            Text(
                "Фазо бо ҳар гуна зикр кор мекунад ва ҳангоми баромадан аз экран худаш хомӯш мешавад.",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Muted,
            )
        }
    }
}

/** Choice of the bead sound with a preview, and its loudness. Also used in the settings. */
@Composable
fun BeadSoundPicker() {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val chosen = BeadSound.from(extra.beadSound)
    SectionTitle("Садои донаи тасбеҳ")
    BeadSound.entries.chunked(2).forEach { row ->
        Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { b ->
                val on = b == chosen
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (on) SulukColors.Gold.copy(alpha = 0.20f) else SulukColors.Emerald)
                        .border(1.dp, SulukColors.Gold.copy(alpha = if (on) 0.9f else 0.15f), RoundedCornerShape(16.dp))
                        .clickable {
                            c.extra.update { it.copy(beadSound = b.name) }
                            c.feedback.playBead(b)
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Text(b.title, style = MaterialTheme.typography.titleMedium, color = if (on) SulukColors.GoldLight else SulukColors.Ivory)
                    Text(b.hint, style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Text("Баландии садо: ${(extra.beadVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
    Slider(
        value = extra.beadVolume,
        onValueChange = { v -> c.extra.update { it.copy(beadVolume = v) } },
        onValueChangeFinished = { c.feedback.playBead(chosen) },
        valueRange = 0.05f..1f,
        colors = SliderDefaults.colors(thumbColor = SulukColors.Gold, activeTrackColor = SulukColors.Gold),
    )
}

@Composable
internal fun TempoSlider() {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    SectionTitle("Суръати худкор")
    Text(
        "Як дона дар ${"%.1f".format(extra.autoMs / 1000f)} сония (${60000 / extra.autoMs.coerceAtLeast(1)} дар як дақиқа)",
        style = MaterialTheme.typography.labelLarge,
        color = SulukColors.Gold,
    )
    Slider(
        value = extra.autoMs.toFloat(),
        onValueChange = { v -> c.extra.update { it.copy(autoMs = (v / 50f).toInt() * 50) } },
        valueRange = 400f..6000f,
        colors = SliderDefaults.colors(thumbColor = SulukColors.Gold, activeTrackColor = SulukColors.Gold),
    )
    Text(
        "Тасбеҳи худкор худаш мешуморад ва садо медиҳад; шумо танҳо зикр мекунед ва дил ҳозир мемонад.",
        style = MaterialTheme.typography.bodySmall,
        color = SulukColors.Muted,
    )
}
