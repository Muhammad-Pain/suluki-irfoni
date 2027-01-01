package tj.suluki.irfoni.presentation.living

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tj.suluki.irfoni.data.content.ContentRegistry
import tj.suluki.irfoni.presentation.components.BeadSoundPicker
import tj.suluki.irfoni.presentation.components.MusicPicker
import tj.suluki.irfoni.presentation.components.NaturePicker
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.TempoSlider
import tj.suluki.irfoni.presentation.components.sulukChipColors
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.practice.BeadEffect
import tj.suluki.irfoni.presentation.practice.BeadStone
import tj.suluki.irfoni.presentation.practice.LivingScene
import tj.suluki.irfoni.presentation.theme.SulukColors

private val Targets = listOf(33, 99, 100, 300, 500, 1000)

/** Everything of the living tasbih in one sheet: landscape, stone, zikr, number, sounds. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LivingSheet(onDismiss: () -> Unit) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val colors = sulukChipColors()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = SulukColors.EmeraldDeep,
        contentColor = SulukColors.Ivory,
        scrimColor = Color(0x55000000),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
        ) {
            SectionTitle("Манзара")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LivingScene.entries.forEach { s -> SceneThumb(s, LivingScene.from(extra.livingScene) == s) { c.extra.update { it.copy(livingScene = s.name) } } }
            }
            SectionTitle("Аниматсияи ҳар дона")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BeadEffect.entries.forEach { e ->
                    FilterChip(BeadEffect.from(extra.livingEffect) == e, { c.extra.update { it.copy(livingEffect = e.name) } }, { Text(e.title) }, colors = colors)
                }
            }
            Text(BeadEffect.from(extra.livingEffect).hint, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
            SectionTitle("Донаҳо")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BeadStone.entries.forEach { s -> StoneThumb(s, BeadStone.from(extra.livingStone) == s) { c.extra.update { it.copy(livingStone = s.name) } } }
            }
            SectionTitle("Шумора дар як давр")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (Targets + extra.livingTarget).distinct().sorted().forEach { n ->
                    FilterChip(extra.livingTarget == n, { c.extra.update { it.copy(livingTarget = n, livingCount = if (it.livingCount < n) it.livingCount else 0) } }, { Text("$n") }, colors = colors)
                }
            }
            SectionTitle("Зикр")
            val own = ContentRegistry.allZikrs
            val list = if (own.any { it.id == extra.livingZikr }) own else listOfNotNull(c.contentRepository.prayer(extra.livingZikr)) + own
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                list.forEach { z ->
                    FilterChip(extra.livingZikr == z.id, { c.extra.update { it.copy(livingZikr = z.id, livingCount = 0) } }, { Text(z.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }, colors = colors)
                }
            }
            BeadSoundPicker()
            TempoSlider()
            SectionTitle("Фазои садо")
            MusicPicker(selected = extra.livingMusic, auto = true) { id -> c.extra.update { it.copy(livingMusic = id) } }
            NaturePicker()
        }
    }
}

@Composable
private fun SceneThumb(s: LivingScene, on: Boolean, onClick: () -> Unit) {
    val img by rememberPicture(s.file + "_s")
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .size(width = 96.dp, height = 132.dp)
            .clip(shape)
            .background(Color(s.glass))
            .border(if (on) 2.dp else 1.dp, if (on) SulukColors.GoldLight else Color.White.copy(alpha = 0.18f), shape)
            .clickable(onClick = onClick),
    ) {
        img?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter, modifier = Modifier.fillMaxSize()) }
        Text(
            s.title,
            style = MaterialTheme.typography.labelMedium,
            color = SulukColors.Ivory,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                .padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 6.dp),
        )
    }
}

@Composable
private fun StoneThumb(s: BeadStone, on: Boolean, onClick: () -> Unit) {
    val img by rememberPicture(s.file + "_1")
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(92.dp)
            .clip(shape)
            .background(if (on) SulukColors.Gold.copy(alpha = 0.20f) else SulukColors.Emerald)
            .border(1.dp, SulukColors.Gold.copy(alpha = if (on) 0.9f else 0.15f), shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(54.dp).width(54.dp)) {
            img?.let { b -> Canvas(Modifier.fillMaxSize()) { drawImage(b, dstSize = IntSize(size.width.toInt(), size.height.toInt())) } }
        }
        Text(s.title, style = MaterialTheme.typography.titleSmall, color = if (on) SulukColors.GoldLight else SulukColors.Ivory, maxLines = 1)
        Text(s.hint, style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
    }
}

/** The door to the living tasbih: a strip of its landscape with the beads the user has chosen. */
@Composable
fun LivingBanner(modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val scene = LivingScene.from(extra.livingScene)
    val stone = BeadStone.from(extra.livingStone)
    val back by rememberPicture(scene.file + "_s")
    val bead by rememberPicture(stone.file + "_1")
    val second by rememberPicture(stone.file + "_2")
    val spacer by rememberPicture("halqa")
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(if (compact) 92.dp else 132.dp)
            .clip(shape)
            .background(Color(scene.glass))
            .border(1.dp, Brush.linearGradient(listOf(SulukColors.GoldLight.copy(alpha = 0.8f), SulukColors.Gold.copy(alpha = 0.15f), SulukColors.GoldLight.copy(alpha = 0.6f))), shape)
            .clickable(onClick = onClick),
    ) {
        back?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, alignment = androidx.compose.ui.BiasAlignment(0f, 0.30f), modifier = Modifier.fillMaxSize()) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x99000008), Color(0x22000008), Color(0x66000008)))))
        Canvas(Modifier.fillMaxSize()) {
            val r = size.height * (if (compact) 0.21f else 0.19f)
            val gap = r * 2.6f
            val n = (size.width / gap / 2f).toInt() + 2
            for (i in -n..n) {
                val f = i / (size.width / gap / 2f)
                fun y(q: Float) = size.height * 0.80f - q * q * size.height * 0.26f
                fun put(img: androidx.compose.ui.graphics.ImageBitmap?, x: Float, yy: Float, w: Float, h: Float) {
                    img ?: return
                    drawImage(img, dstOffset = androidx.compose.ui.unit.IntOffset((x - w / 2).toInt(), (yy - h / 2).toInt()), dstSize = IntSize(w.toInt(), h.toInt()))
                }
                val x = size.width / 2f + i * gap
                val g = f + 0.5f / (size.width / gap / 2f)
                put(spacer, x + gap / 2f, y(g), r * 0.6f, r * 1.2f)
                put(if (i % 2 == 0) bead else second, x, y(f), r * 2f, r * 2f)
            }
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = if (compact) 6.dp else 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Тасбеҳи зинда", style = if (compact) MaterialTheme.typography.titleLarge.copy(shadow = SoftShadow) else MaterialTheme.typography.headlineSmall.copy(shadow = SoftShadow), color = Color(0xFFF7E7B8))
            if (!compact) Text("Ламс — як дона. Садои каҳрабо, баҳр ва най", style = MaterialTheme.typography.bodyMedium.copy(shadow = SoftShadow), color = SulukColors.Ivory)
        }
    }
}
