package tj.suluki.irfoni.presentation.living

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.practice.LivingScene
import tj.suluki.irfoni.presentation.practice.Plant
import tj.suluki.irfoni.presentation.practice.drawGardenLive
import tj.suluki.irfoni.presentation.practice.drawGardenStill
import tj.suluki.irfoni.presentation.practice.rememberClock
import tj.suluki.irfoni.presentation.theme.SulukColors

/** «Боғи зикр»: every finished round of the living tasbih is a plant here. The last one grows before the eyes. */
@Composable
fun GardenScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val plants = extra.garden
    val clock = rememberClock()
    val grow = remember(plants) { Animatable(0f) }
    LivingWindow(clean = false, keepOn = false)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF0B1233))) {
        val w = with(LocalDensity.current) { maxWidth.roundToPx() }
        val h = with(LocalDensity.current) { maxHeight.roundToPx() }
        // at most 1080 points wide: sharp enough, and light for the memory
        val k = minOf(1f, 1080f / w)
        val still by produceState<ImageBitmap?>(null, plants, w, h) {
            value = withContext(Dispatchers.Default) {
                runCatching {
                    val iw = (w * k).toInt().coerceAtLeast(1)
                    val ih = (h * k).toInt().coerceAtLeast(1)
                    ImageBitmap(iw, ih).also { img ->
                        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(iw.toFloat(), ih.toFloat())) { drawGardenStill(plants) }
                    }
                }.getOrNull()
            }
        }
        LaunchedEffect(still != null, plants) {
            if (still == null || plants.isEmpty()) return@LaunchedEffect
            delay(500)
            grow.animateTo(1f, tween(2600, easing = LinearOutSlowInEasing))
        }
        still?.let { img ->
            Canvas(Modifier.fillMaxSize()) {
                drawImage(img, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                drawGardenLive(plants, grow.value, clock())
            }
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIcon(Icons.AutoMirrored.Filled.ArrowBack, "Бозгашт", LivingScene.SHAB) { nav.popBackStack() }
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text("Боғи зикр", style = MaterialTheme.typography.headlineSmall.copy(shadow = SoftShadow), color = Color(0xFFF7E7B8))
                Text("Ҳар даври тасбеҳ — як ниҳол", style = MaterialTheme.typography.bodyMedium.copy(shadow = SoftShadow), color = SulukColors.Ivory)
            }
        }
        val shape = RoundedCornerShape(24.dp)
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(12.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xD90A1C24))
                .border(1.dp, Color(0x66F3CF7E), shape)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (plants.isEmpty()) {
                Text("Боғ ҳоло холист. Як даври «Тасбеҳи зинда»-ро тамом кунед, аввалин гул мерӯяд.", style = MaterialTheme.typography.bodyLarge, color = SulukColors.Ivory, textAlign = TextAlign.Center)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Plant.entries.forEach { p ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${plants.count { it == p.code }}", style = MaterialTheme.typography.titleLarge, color = Color(0xFFF3CF7E))
                            Text(p.title, style = MaterialTheme.typography.labelLarge, color = SulukColors.Ivory)
                            Text(p.hint, style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "«Ҳар кӣ гӯяд: Субҳоналлоҳил-азим ва биҳамдиҳ, барои ӯ дар ҷаннат дарахти хурмое шинонда мешавад». Тирмизӣ 3464",
                style = MaterialTheme.typography.bodyMedium, color = Color(0xFFEFE3C6), textAlign = TextAlign.Center,
            )
            Text("Ин боғ танҳо рамз аст, савобро Аллоҳ медонад.", style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { if (!nav.popBackStack("living?z={z}", false)) nav.navigate(Routes.living()) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xE6D9A441), contentColor = Color(0xFF1C1206)),
            ) { Text("Ба тасбеҳ", style = MaterialTheme.typography.titleMedium) }
        }
    }
}
