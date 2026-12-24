package tj.suluki.irfoni.presentation.living

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import tj.suluki.irfoni.data.content.MuraqabaGuide
import tj.suluki.irfoni.data.content.MuraqabaGuides
import tj.suluki.irfoni.presentation.components.AmbientBar
import tj.suluki.irfoni.presentation.components.ChoiceChips
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.practice.LivingScene
import tj.suluki.irfoni.presentation.practice.drawBreathLight
import tj.suluki.irfoni.presentation.practice.rememberClock
import tj.suluki.irfoni.presentation.tasbih.BREATH_HOLD_MS
import tj.suluki.irfoni.presentation.tasbih.BREATH_IN_MS
import tj.suluki.irfoni.presentation.tasbih.BREATH_TOTAL_MS
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle

private val Lengths = listOf(5, 10, 15, 20, 30)

/** The guided sessions: choose the time, then a session. */
@Composable
fun MuraqabaGuidesScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Муроқибаи роҳнамоӣ", onBack = { nav.popBackStack() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Барнома қадам ба қадам мегӯяд, ки чӣ кор кунед, байни суханҳо сукут аст. Садо ва манзара худ интихоб мешаванд." +
                        if (extra.muraqabaTotal > 0) " Ҳамагӣ дар муроқиба: ${extra.muraqabaTotal} дақиқа." else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SulukColors.Muted,
                )
                ChoiceChips(Lengths, extra.muraqabaMinutes, { "$it дақиқа" }, { m -> c.extra.update { it.copy(muraqabaMinutes = m) } }, Modifier.padding(top = 4.dp))
            }
            items(MuraqabaGuides, key = { it.id }) { g -> GuideCard(g) { nav.navigate(Routes.guide(g.id)) } }
            item {
                Text(
                    "Ин суханҳо танҳо барои ҷамъ кардани диланд. Тарзи хоси муроқибаи ҳар тариқатро аз муршид меомӯзанд.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
        }
    }
}

@Composable
private fun GuideCard(g: MuraqabaGuide, onClick: () -> Unit) {
    val scene = LivingScene.from(g.scene)
    val img by rememberPicture(scene.file + "_s")
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(shape)
            .background(Color(scene.glass))
            .border(1.dp, Brush.linearGradient(listOf(SulukColors.Gold.copy(alpha = 0.6f), SulukColors.Gold.copy(alpha = 0.1f))), shape)
            .clickable(onClick = onClick),
    ) {
        img?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xD9000008), Color(0x33000008)))))
        Column(Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp).fillMaxWidth(0.78f)) {
            Text(g.title, style = MaterialTheme.typography.headlineSmall, color = Color(0xFFF7E7B8))
            Text(g.subtitle, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
        }
        androidx.compose.material3.Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFFF3E6C4), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp))
    }
}

/** One session on the whole screen: landscape, light that breathes, and the words of the guide. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidedMuraqabaScreen(nav: NavHostController, id: String) {
    val c = LocalAppContainer.current
    val g = remember(id) { MuraqabaGuides.firstOrNull { it.id == id } ?: MuraqabaGuides.first() }
    val minutes = remember { c.extra.state.value.muraqabaMinutes }
    val timing = remember(g, minutes) { g.timing(minutes) }
    val total = remember(timing) { timing.sum() }
    val scene = LivingScene.from(g.scene)
    var passed by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(true) }
    var done by remember { mutableStateOf(false) }
    var touchedAt by remember { mutableIntStateOf(0) }
    var clean by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf(false) }
    val clock = rememberClock()

    val step = remember(passed, timing) {
        var left = passed
        var i = 0
        while (i < timing.lastIndex && left >= timing[i]) { left -= timing[i]; i++ }
        i
    }
    LaunchedEffect(Unit) {
        val x = c.extra.state.value
        c.music.volume = x.trackVolume
        c.mySounds.find(g.track)?.let { c.music.play(it) }
        c.feedback.stepDone()
    }
    LaunchedEffect(playing, done) {
        if (!playing || done) return@LaunchedEffect
        var last = SystemClock.elapsedRealtime()
        while (passed < total) {
            delay(200)
            val now = SystemClock.elapsedRealtime()
            passed += now - last
            last = now
        }
        done = true
        if (g.sleep) {
            c.music.stop(20f)
            c.ambient.stop()
        } else {
            c.feedback.complete()
            c.music.stop(8f)
        }
    }
    LaunchedEffect(touchedAt, playing, sheet, done) {
        clean = false
        if (playing && !sheet && !done) {
            delay(5000)
            clean = true
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            val m = (passed / 60_000L).toInt()
            if (m > 0) c.extra.update { it.copy(muraqabaTotal = it.muraqabaTotal + m) }
            c.music.stop()
            c.ambient.stop()
        }
    }
    LivingWindow(clean = clean, keepOn = !(g.sleep && done))

    val chrome by animateFloatAsState(if (clean) 0f else 1f, tween(800), label = "chrome")
    // before sleep the screen slowly becomes dark
    val night by animateFloatAsState(if (g.sleep && (done || step >= g.steps.size - 1)) 0.93f else 0f, tween(9000), label = "night")
    val s = g.steps[step]
    Box(Modifier.fillMaxSize()) {
        LivingBackdrop(scene, clock)
        Canvas(
            Modifier
                .fillMaxSize()
                .clickable(remember { MutableInteractionSource() }, null) { touchedAt++ },
        ) {
            val t = (clock() * 1000f) % BREATH_TOTAL_MS
            val size01 = when {
                t < BREATH_IN_MS -> t / BREATH_IN_MS
                t < BREATH_IN_MS + BREATH_HOLD_MS -> 1f
                else -> 1f - (t - BREATH_IN_MS - BREATH_HOLD_MS) / (BREATH_TOTAL_MS - BREATH_IN_MS - BREATH_HOLD_MS)
            }
            drawBreathLight(Offset(size.width / 2f, size.height * 0.575f), size.width * 0.20f, size01, clock(), passed / total.toFloat(), Color(scene.sparks), if (s.breath) 1f else 0.55f)
        }
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 72.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedContent(
                targetState = if (done) -1 else step,
                transitionSpec = { fadeIn(tween(1400, delayMillis = 500)) togetherWith fadeOut(tween(700)) },
                label = "words",
            ) { i ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (i < 0) {
                        if (!g.sleep) {
                            Text("تَقَبَّلَ اللّٰهُ", style = arabicStyle(1f, 34f).copy(shadow = SoftShadow))
                            Text("Муроқиба ба охир расид. Аллоҳ қабул кунад.", style = MaterialTheme.typography.titleLarge.copy(shadow = SoftShadow), color = SulukColors.Ivory, textAlign = TextAlign.Center)
                        }
                    } else {
                        val w = g.steps[i]
                        if (w.arabic.isNotEmpty()) {
                            val size = if (w.arabic.length < 30) 34f else 26f
                            Text(w.arabic, style = arabicStyle(1f, size).copy(lineHeight = (size * 1.7f).sp, color = Color(0xFFF7E7B8), shadow = SoftShadow))
                            Spacer(Modifier.height(6.dp))
                        }
                        Text(
                            w.text,
                            style = (if (w.calm > 0) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(shadow = SoftShadow, lineHeight = 30.sp),
                            color = SulukColors.Ivory.copy(alpha = if (w.calm > 0) 0.72f else 1f),
                            textAlign = TextAlign.Center,
                        )
                        if (w.source.isNotEmpty()) Text(w.source, style = MaterialTheme.typography.labelMedium.copy(shadow = SoftShadow), color = Color(0xFFD8CFB8), modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        if (night > 0.01f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = night)))
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .alpha(chrome),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIcon(Icons.AutoMirrored.Filled.ArrowBack, "Бозгашт", scene) { nav.popBackStack() }
            Text(g.title, style = MaterialTheme.typography.titleLarge.copy(shadow = SoftShadow), color = Color(0xFFF7E7B8), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            GlassIcon(Icons.Filled.GraphicEq, "Садо", scene) { sheet = true }
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
                .alpha(chrome),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val left = ((total - passed).coerceAtLeast(0) / 1000).toInt()
            Text("%d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.headlineSmall.copy(shadow = SoftShadow), color = SulukColors.Ivory)
            Spacer(Modifier.height(8.dp))
            if (done) TextButton(onClick = { nav.popBackStack() }) { Text("Алҳамдулиллоҳ", style = MaterialTheme.typography.titleLarge, color = Color(0xFFF3CF7E)) }
            else GlassIcon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (playing) "Таваққуф" else "Идома", scene, 58.dp) {
                playing = !playing
                c.music.pause(!playing)
            }
        }
    }
    if (sheet) {
        ModalBottomSheet(onDismissRequest = { sheet = false }, containerColor = SulukColors.EmeraldDeep, contentColor = SulukColors.Ivory) {
            Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 28.dp)) { AmbientBar() }
        }
    }
}
