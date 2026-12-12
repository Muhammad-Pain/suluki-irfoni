package tj.suluki.irfoni.presentation.components

import androidx.compose.ui.text.style.TextAlign
import tj.suluki.irfoni.data.content.QoriNotes
import tj.suluki.irfoni.data.content.QoriClips
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tj.suluki.irfoni.data.quran.QuranRepository
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.Speaker
import tj.suluki.irfoni.util.SpeechStatus

/** "2:255", "2:285-286", "112-114", "1,2:255" → global ayah numbers for [tj.suluki.irfoni.util.QuranAudio]. */
fun quranGlobals(ref: String, quran: QuranRepository): List<Int> {
    val out = ArrayList<Int>()
    for (raw in ref.split(',', ';')) {
        val part = raw.trim()
        if (part.isEmpty()) continue
        if (':' in part) {
            val sn = part.substringBefore(':').trim().toIntOrNull() ?: continue
            val info = quran.info(sn) ?: continue
            val r = part.substringAfter(':').split('-', '–').mapNotNull { it.trim().toIntOrNull() }
            val from = r.firstOrNull() ?: continue
            val to = r.getOrElse(1) { from }
            for (a in from..to) if (a in 1..info.ayahCount) out += info.globalStart + a - 1
        } else {
            val r = part.split('-', '–').mapNotNull { it.trim().toIntOrNull() }
            val from = r.firstOrNull() ?: continue
            for (sn in from..r.getOrElse(1) { from }) {
                val info = quran.info(sn) ?: continue
                for (i in 0 until info.ayahCount) out += info.globalStart + i
            }
        }
    }
    return out
}

private fun hasArabicLetters(text: String) = Speaker.clean(text).any { it.code in 0x0621..0x064A }

private fun stopAll(c: AppContainer) {
    c.speaker.stop()
    if (c.speaker.quranOwner.value != null) {
        c.quranAudio.stop()
        c.speaker.quranOwner.value = null
    }
}

/**
 * Listen buttons under an Arabic text. Order of voices, best first:
 *  • «Қорӣ» — a reciter: word-by-word clips of the same words in the Quran ([QoriClips]), or the
 *    ayah itself for Quran text ([quranRef]) in the teacher recitation (Husary «muallim»);
 *  • «Гӯш кардан» / «Оҳиста» — the phone's Arabic voice, for any text.
 * Sound stops when the user leaves the screen (see SulukNavHost).
 */
@Composable
fun ListenBar(
    arabic: String,
    id: String,
    quranRef: String = "",
    modifier: Modifier = Modifier,
    clips: String = QoriClips[id].orEmpty(),
) {
    val c = LocalAppContainer.current
    val speaking by c.speaker.speaking.collectAsStateWithLifecycle()
    val owner by c.speaker.quranOwner.collectAsStateWithLifecycle()
    val q by c.quranAudio.state.collectAsStateWithLifecycle()
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val slowId = "$id~slow"
    val qoriId = "$id~qori"
    val canSpeak = remember(arabic) { hasArabicLetters(arabic) }
    val quranActive = owner == id && (q.isPlaying || q.loading)
    var tried by remember { mutableStateOf(false) }

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (clips.isNotBlank()) {
                ListenPill(
                    if (speaking == qoriId) Icons.Filled.Stop else Icons.Filled.Mic,
                    if (speaking == qoriId) "Қатъ" else "Қорӣ",
                    active = speaking == qoriId,
                ) {
                    if (speaking == qoriId) c.speaker.stop() else {
                        stopAll(c)
                        c.speaker.playWord(clips, arabic, qoriId, extra.speechRate)
                    }
                }
            }
            if (quranRef.isNotBlank()) {
                ListenPill(
                    if (quranActive) Icons.Filled.Stop else Icons.Filled.Mic,
                    if (quranActive) "Қатъ" else if (clips.isNotBlank()) "Оят" else "Қорӣ",
                    active = quranActive,
                    loading = owner == id && q.loading,
                ) {
                    if (quranActive) {
                        c.quranAudio.stop()
                        c.speaker.quranOwner.value = null
                    } else {
                        val globals = quranGlobals(quranRef, c.quran)
                        if (globals.isNotEmpty()) {
                            stopAll(c)
                            c.speaker.quranOwner.value = id
                            c.quranAudio.play(extra.learnReciter, globals, 0, 1)
                        }
                    }
                }
            }
            if (canSpeak) {
                ListenPill(
                    if (speaking == id) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                    if (speaking == id) "Қатъ" else "Гӯш кардан",
                    active = speaking == id,
                ) {
                    tried = true
                    if (speaking == id) c.speaker.stop() else {
                        stopAll(c)
                        c.speaker.speak(arabic, id, extra.speechRate)
                    }
                }
                ListenPill(
                    if (speaking == slowId) Icons.Filled.Stop else Icons.Filled.SlowMotionVideo,
                    if (speaking == slowId) "Қатъ" else "Оҳиста",
                    active = speaking == slowId,
                ) {
                    tried = true
                    if (speaking == slowId) c.speaker.stop() else {
                        stopAll(c)
                        c.speaker.speak(arabic, slowId, extra.speechRate * 0.62f)
                    }
                }
            }
        }
        val note = QoriNotes[id]
        if (clips.isNotBlank() && note != null) {
            Text(
                "Қорӣ ин номро дар шакли Қуръонии «$note» мехонад.",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
        }
        if (owner == id && q.error != null) {
            Text(q.error ?: "", style = MaterialTheme.typography.bodySmall, color = SulukColors.Ruby, modifier = Modifier.padding(top = 6.dp))
        }
        if (tried) SpeechHint()
    }
}

/** Explains what to do when the phone has no Arabic voice. Shows nothing when speech works. */
@Composable
fun SpeechHint(modifier: Modifier = Modifier) {
    val c = LocalAppContainer.current
    val context = LocalContext.current
    val status by c.speaker.status.collectAsStateWithLifecycle()
    if (status != SpeechStatus.NO_ARABIC && status != SpeechStatus.NO_ENGINE) return
    GoldCard(modifier.padding(top = 8.dp), padding = 12.dp) {
        Text(
            if (status == SpeechStatus.NO_ENGINE) {
                "Барои талаффуз барномаи «Google Text-to-speech» (Нутқи Google) лозим аст. Онро аз Play Market насб кунед ва баргардед."
            } else {
                "Дар телефон овози арабӣ ҳоло нест. Дар «Танзимот → Text-to-speech» забони арабиро боргирӣ кунед (як бор, баъд бе интернет кор мекунад)."
            },
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Ivory,
        )
        Row {
            TextButton(onClick = { c.speaker.openInstall(context) }) { Text("Насб кардан", color = SulukColors.Gold) }
            TextButton(onClick = { c.speaker.retry() }) { Text("Аз нав санҷидан", color = SulukColors.Gold) }
        }
    }
}

@Composable
fun ListenPill(icon: ImageVector, label: String, active: Boolean, loading: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) SulukColors.Gold else SulukColors.Gold.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = if (active) SulukColors.EmeraldNight else SulukColors.Gold)
        } else {
            Icon(icon, contentDescription = null, tint = if (active) SulukColors.EmeraldNight else SulukColors.GoldLight, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) SulukColors.EmeraldNight else SulukColors.Ivory)
    }
}

/** Small round speaker button for grids (letters, syllables, words). */
@Composable
fun SpeakDot(active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (active) SulukColors.Gold else SulukColors.Gold.copy(alpha = 0.16f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (active) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Гӯш кардан",
            tint = if (active) SulukColors.EmeraldNight else SulukColors.GoldLight,
            modifier = Modifier.size(16.dp),
        )
    }
}
