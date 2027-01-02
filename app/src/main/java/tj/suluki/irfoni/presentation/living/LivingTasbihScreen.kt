package tj.suluki.irfoni.presentation.living

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tj.suluki.irfoni.data.content.ClosingWords
import tj.suluki.irfoni.data.content.ContentRegistry
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.practice.BeadEffect
import tj.suluki.irfoni.presentation.practice.BeadFrame
import tj.suluki.irfoni.presentation.practice.BeadRound
import tj.suluki.irfoni.presentation.practice.BeadStone
import tj.suluki.irfoni.presentation.practice.BeadTrail
import tj.suluki.irfoni.presentation.practice.LivingScene
import tj.suluki.irfoni.presentation.practice.Plant
import tj.suluki.irfoni.presentation.practice.drawBeadEffect
import tj.suluki.irfoni.presentation.practice.drawBeadString
import tj.suluki.irfoni.presentation.practice.drawCountRing
import tj.suluki.irfoni.presentation.practice.rememberClock
import tj.suluki.irfoni.presentation.prayers.wirdFor
import tj.suluki.irfoni.presentation.theme.HeadingFont
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle
import tj.suluki.irfoni.util.DateUtil
import tj.suluki.irfoni.util.Track

/** Music that fits a landscape: the user's own recordings for the two landscapes when he has them, else the app's. */
internal fun sceneTrack(c: AppContainer, scene: LivingScene): Track? = when (scene) {
    LivingScene.SHAB -> c.mySounds.find("my:shab.ogg") ?: c.mySounds.find("bahr")
    LivingScene.BIYOBON -> c.mySounds.find("my:biyobon.ogg") ?: c.mySounds.find("sahro")
    LivingScene.POMIR -> c.mySounds.find("sahar")
    LivingScene.BAHR -> c.mySounds.find("bahr")
}

internal val SoftShadow = Shadow(Color(0xB0000000), Offset(0f, 2f), 10f)

/**
 * «Тасбеҳи зинда»: one touch — one bead. The string slides over a living landscape, the number stands in a golden ring.
 * Without [nav] it stands alone: nothing leads to other screens, and a small star in the corner calls [onSecret] after [SECRET_TAPS] touches.
 */
@Composable
fun LivingTasbihScreen(nav: NavHostController?, startId: String, onSecret: () -> Unit = {}) {
    val c = LocalAppContainer.current
    remember(startId) {
        val p = c.contentRepository.prayer(startId)
        if (p != null && p.id != c.extra.state.value.livingZikr) {
            c.extra.update { it.copy(livingZikr = p.id, livingTarget = p.recommendedCount.let { n -> if (n < 3) 33 else n.coerceAtMost(1000) }, livingCount = 0) }
        }
        true
    }
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val settings by c.settings.collectAsStateWithLifecycle()
    val mine by c.mySounds.tracks.collectAsStateWithLifecycle()
    val musicOn by c.music.playing.collectAsStateWithLifecycle()
    val zikr = remember(extra.livingZikr) { c.contentRepository.prayer(extra.livingZikr) ?: ContentRegistry.allZikrs.first() }
    val stone = BeadStone.from(extra.livingStone)
    val scene = LivingScene.from(extra.livingScene)
    val beads by rememberBeadSet(stone)
    val scope = rememberCoroutineScope()

    val target = extra.livingTarget
    val round = remember(target) { BeadRound(target) }
    var lap by remember(target, zikr.id) { mutableIntStateOf(0) }
    var count by remember(target, zikr.id) { mutableIntStateOf(extra.livingCount.coerceIn(0, target - 1)) }
    var finished by remember(target, zikr.id) { mutableStateOf(false) }
    val pos = remember(target, zikr.id) { Animatable(count.toFloat()) }
    var auto by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf(false) }
    var touchedAt by remember { mutableIntStateOf(0) }
    var clean by remember { mutableStateOf(false) }

    val effect = BeadEffect.from(extra.livingEffect)
    val trail = remember(target, zikr.id) { BeadTrail() }
    var endLight by remember(target, zikr.id) { mutableFloatStateOf(0f) }
    var note by remember { mutableStateOf("") }
    LaunchedEffect(note) {
        if (note.isNotEmpty()) {
            delay(2200)
            note = ""
        }
    }

    // slow things: light after a bead, swing of the tassel, the end of a round
    var pulse by remember { mutableFloatStateOf(1f) }
    var swing by remember { mutableFloatStateOf(0f) }
    var swingSpeed by remember { mutableFloatStateOf(0f) }
    val clock = rememberClock { dt ->
        if (pulse < 1f) pulse = (pulse + dt / 0.8f).coerceAtMost(1f)
        if (finished) endLight = (endLight + dt / 6f).coerceAtMost(1f) else if (endLight > 0f) endLight = 0f
        val v = pos.velocity.coerceIn(-8f, 8f)
        swingSpeed += (-30f * swing - 2.2f * swingSpeed - 34f * v) * dt
        swing = (swing + swingSpeed * dt).coerceIn(-24f, 24f)
    }

    fun bead() {
        if (finished) {
            finished = false
            lap += 1
            count = 0
            trail.clear()
        }
        count += 1
        pulse = 0f
        trail.add(count, clock())
        val done = count >= target
        if (done) c.feedback.complete() else c.feedback.tick(soft = auto)
        val day = DateUtil.dayIndex().toLong()
        c.extra.update {
            it.copy(livingCount = if (done) 0 else count, livingDay = day, livingToday = (if (it.livingDay == day) it.livingToday else 0) + 1, livingTotal = it.livingTotal + 1, garden = if (done) (it.garden + Plant.of(target).code).takeLast(3000) else it.garden)
        }
        val wird = wirdFor(zikr)
        val goal = (lap * round.size + count).toFloat()
        val time = if (auto) (extra.autoMs * 0.62f).toInt().coerceIn(220, 720) else 300
        if (wird != null) scope.launch { c.wirdRepository.increment(wird, 100) }
        scope.launch {
            pos.animateTo(goal, tween(time, easing = FastOutSlowInEasing))
            if (done) {
                delay(420)
                pos.animateTo(goal + 1f, tween(900, easing = FastOutSlowInEasing))
            }
        }
        if (done) {
            auto = false
            finished = true
        }
    }

    fun back() {
        if (finished || count == 0) return
        count -= 1
        c.extra.update { it.copy(livingCount = count, livingToday = (it.livingToday - 1).coerceAtLeast(0), livingTotal = (it.livingTotal - 1).coerceAtLeast(0)) }
        scope.launch { pos.animateTo((lap * round.size + count).toFloat(), tween(320, easing = FastOutSlowInEasing)) }
    }

    fun end() {
        if (nav != null) {
            nav.popBackStack()
        } else if (finished) {
            finished = false
            lap += 1
            count = 0
            trail.clear()
        }
    }

    val step by rememberUpdatedState { bead() }
    LaunchedEffect(auto) {
        while (isActive && auto) {
            delay(c.extra.state.value.autoMs.toLong().coerceAtLeast(300L))
            if (auto) step()
        }
    }
    // with automatic counting only the picture is left after a few seconds
    LaunchedEffect(auto, touchedAt, sheet) {
        clean = false
        if (auto && !sheet) {
            delay(4500)
            clean = true
        }
    }
    // the music that belongs to the landscape
    LaunchedEffect(extra.livingMusic, scene, mine) {
        val t = when (extra.livingMusic) {
            "" -> null
            "auto" -> sceneTrack(c, scene)
            else -> c.mySounds.find(extra.livingMusic)
        }
        c.music.volume = extra.trackVolume
        if (t == null) c.music.stop() else c.music.play(t)
    }
    DisposableEffect(Unit) {
        onDispose {
            c.music.stop()
            c.ambient.stop()
        }
    }
    LivingWindow(clean = clean)

    val ringLight by animateFloatAsState(if (finished) 0f else 1f, tween(600, delayMillis = if (finished) 900 else 0), label = "ring")
    val chrome by animateFloatAsState(if (clean) 0f else 1f, tween(700), label = "chrome")
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val frame = remember(w, h) { BeadFrame(w, h) }
        val high = maxHeight
        LivingBackdrop(scene, clock)
        if (effect != BeadEffect.OROM) {
            val words = rememberTextMeasurer()
            val short = remember(zikr.id) { zikr.arabic.trim().let { a -> if (a.length <= 30 && '\n' !in a && '،' !in a) a else "اللّٰه" } }
            val written = remember(short, density) { words.measure(short, arabicStyle(1f, 30f), softWrap = false, maxLines = 1) }
            val unit = with(density) { 30.sp.toPx() }
            Canvas(Modifier.fillMaxSize()) {
                drawBeadEffect(
                    effect, frame, Offset(size.width / 2f, size.height * RING_Y), frame.u * RING_R,
                    if (finished) target else count, target, endLight, clock(), trail, stone, written.size.width / unit,
                ) { at, size, color ->
                    val k = size / unit
                    withTransform({
                        translate(at.x, at.y)
                        scale(k, k, Offset.Zero)
                    }) { drawText(written, color = color, topLeft = Offset(-written.size.width / 2f, -written.size.height / 2f)) }
                }
            }
        }

        // the whole screen counts: a touch, or a pull of the string to the left like with a real tasbih
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(auto) {
                    detectTapGestures {
                        touchedAt++
                        if (!auto) step()
                    }
                }
                .pointerInput(auto) {
                    var pulled = 0f
                    detectHorizontalDragGestures(onDragStart = { pulled = 0f; touchedAt++ }) { change, dx ->
                        change.consume()
                        if (!auto) {
                            pulled += dx
                            if (pulled < -frame.gap * 0.55f) {
                                pulled += frame.gap * 0.8f
                                step()
                            } else if (pulled > frame.gap * 0.9f) {
                                pulled = 0f
                                back()
                            }
                        }
                    }
                },
        ) {
            beads?.let { set ->
                Canvas(Modifier.fillMaxSize()) {
                    drawBeadString(frame, set, stone, round, pos.value, pos.velocity, swing, pulse)
                }
            }
            Canvas(Modifier.fillMaxSize().alpha(ringLight)) {
                val shown = if (finished) 1f else count / target.toFloat()
                drawCountRing(Offset(size.width / 2f, size.height * RING_Y), frame.u * RING_R, shown, Color(scene.glass), pulse)
            }
        }

        // number in the ring
        val ring = with(density) { (frame.u * RING_R).toDp() }
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = high * RING_Y - ring)
                .size(ring * 2)
                .alpha(ringLight),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "${if (finished) target else count}",
                style = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic, fontSize = if (count > 999) 28.sp else 35.sp, lineHeight = 37.sp, color = SulukColors.Ivory),
            )
            Text("аз $target", style = TextStyle(fontFamily = HeadingFont, fontSize = 14.sp, lineHeight = 15.sp, color = Color(0xFFD8CFB8)))
        }

        ZikrCard(
            arabic = zikr.arabic, reading = zikr.reading, meaning = zikr.meaning, scale = settings.arabicScale, glass = Color(scene.glass),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = high * 0.108f)
                .padding(horizontal = 22.dp)
                .heightIn(max = high * 0.205f),
        ) { if (clean) touchedAt++ else sheet = true }

        // top buttons
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .alpha(chrome),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (nav != null) GlassIcon(Icons.AutoMirrored.Filled.ArrowBack, "Бозгашт", scene) { nav.popBackStack() } else SecretStar({ touchedAt++ }, onSecret)
            Spacer(Modifier.weight(1f))
            GlassIcon(if (musicOn != null) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, "Оҳанг", scene) {
                touchedAt++
                c.extra.update { it.copy(livingMusic = if (musicOn != null) "" else "auto") }
            }
            if (nav != null) GlassIcon(Icons.Filled.LocalFlorist, "Боғи зикр", scene) { nav.navigate(Routes.GARDEN) }
            GlassIcon(Icons.Filled.AutoAwesome, "Аниматсияи дигар", scene) {
                touchedAt++
                val all = BeadEffect.entries
                val e = all[(effect.ordinal + 1) % all.size]
                note = "${e.title}: ${e.hint}"
                c.extra.update { it.copy(livingEffect = e.name) }
            }
            GlassIcon(Icons.Filled.Landscape, "Манзараи дигар", scene) {
                touchedAt++
                val all = LivingScene.entries
                c.extra.update { it.copy(livingScene = all[(scene.ordinal + 1) % all.size].name) }
            }
        }

        // bottom buttons
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
                .alpha(chrome),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val day = DateUtil.dayIndex().toLong()
            Text(
                if (note.isNotEmpty()) note else if (extra.livingTotal == 0) "Ба экран ламс кунед — дона мегузарад" else "Имрӯз ${if (extra.livingDay == day) extra.livingToday else 0} · ҳамагӣ ${extra.livingTotal}",
                style = MaterialTheme.typography.bodyMedium.copy(shadow = SoftShadow),
                color = Color(0xFFE6DDC8),
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GlassIcon(Icons.AutoMirrored.Filled.Undo, "Як дона ақиб", scene, 48.dp) { back() }
                Button(
                    onClick = {
                        if (finished && !auto) step()
                        auto = !auto
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (auto) Color(0xCCF3CF7E) else Color(0xB3D9A441), contentColor = Color(0xFF1C1206)),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(if (auto) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (auto) "Бас" else "Худкор", style = MaterialTheme.typography.titleMedium)
                }
                GlassIcon(Icons.Filled.Tune, "Танзими тасбеҳ", scene, 48.dp) { sheet = true }
            }
        }

        AnimatedVisibility(
            visible = finished,
            enter = fadeIn(tween(700, delayMillis = 1100)) + scaleIn(tween(700, delayMillis = 1100), initialScale = 0.94f),
            exit = fadeOut(tween(250)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            val word = ClosingWords[(extra.livingTotal / target.coerceAtLeast(1)) % ClosingWords.size]
            ClosingCard(word.arabic, word.text, word.source, scene, Modifier.padding(top = high * 0.085f), onMore = { step() }, onGarden = nav?.let { n -> { n.navigate(Routes.GARDEN) } }, onEnd = { end() })
        }
    }
    if (sheet) LivingSheet(onDismiss = { sheet = false })
}

private const val RING_Y = 0.392f
private const val RING_R = 0.118f

@Composable
internal fun GlassIcon(icon: ImageVector, label: String, scene: LivingScene, size: Dp = 44.dp, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .padding(3.dp)
            .size(size)
            .clip(CircleShape)
            .background(Color(scene.glass).copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
    ) { Icon(icon, contentDescription = label, tint = Color(0xFFF3E6C4)) }
}

/** Touches of the star that open the hidden door, and the pause after which they are counted from the beginning. */
private const val SECRET_TAPS = 21
private const val SECRET_PAUSE = 4000L

/** A small eight-pointed star. It only grows a little brighter with every touch, so nobody sees that it is a door. */
@Composable
private fun SecretStar(onTouch: () -> Unit, onOpen: () -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    LaunchedEffect(taps) {
        if (taps > 0) {
            delay(SECRET_PAUSE)
            taps = 0
        }
    }
    val light by animateFloatAsState(0.55f + 0.45f * taps / SECRET_TAPS, tween(250), label = "star")
    Box(
        Modifier
            .padding(3.dp)
            .size(44.dp)
            .semantics { contentDescription = "Ситора" }
            .clickable(remember { MutableInteractionSource() }, indication = null) {
                onTouch()
                taps += 1
                if (taps >= SECRET_TAPS) {
                    taps = 0
                    onOpen()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val a = size.minDimension * 0.34f
            val line = Stroke(1.4.dp.toPx())
            val gold = Color(0xFFF3CF7E).copy(alpha = light)
            for (turn in 0..1) rotate(turn * 45f) { drawRect(gold, Offset(center.x - a, center.y - a), Size(a * 2, a * 2), style = line) }
            drawCircle(gold, 1.6.dp.toPx())
        }
    }
}

private fun glassBrush(glass: Color) = Brush.verticalGradient(listOf(glass.copy(alpha = 0.60f), glass.copy(alpha = 0.40f)))

@Composable
private fun ZikrCard(arabic: String, reading: String, meaning: String, scale: Float, glass: Color, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val n = arabic.length
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glassBrush(glass))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.08f))), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val size = when { n <= 34 -> 32f; n <= 60 -> 25f; n <= 110 -> 19f; else -> 16f }
        Text(
            arabic,
            style = arabicStyle(scale.coerceAtMost(1.15f), size).copy(lineHeight = (size * scale.coerceAtMost(1.15f) * 1.62f).sp, color = Color(0xFFF7E7B8), shadow = SoftShadow),
            maxLines = if (n <= 60) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (n <= 110) {
            Text(reading, style = MaterialTheme.typography.titleMedium.copy(shadow = SoftShadow), color = SulukColors.Ivory, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(meaning, style = MaterialTheme.typography.bodySmall.copy(shadow = SoftShadow), color = Color(0xFFDDD4C0), textAlign = TextAlign.Center, maxLines = if (n <= 60) 2 else 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ClosingCard(arabic: String, text: String, source: String, scene: LivingScene, modifier: Modifier, onMore: () -> Unit, onGarden: (() -> Unit)?, onEnd: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(Color(scene.glass).copy(alpha = 0.90f))
            .border(1.dp, Brush.linearGradient(listOf(Color(0xCCF3CF7E), Color(0x33F3CF7E), Color(0x99F3CF7E))), shape)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("تَقَبَّلَ اللّٰهُ مِنَّا وَمِنْكُمْ", style = arabicStyle(1f, 24f).copy(lineHeight = 40.sp))
        Text("Аллоҳ аз мо ва шумо қабул кунад", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(arabic, style = arabicStyle(1f, 18f).copy(lineHeight = 31.sp, color = Color(0xFFEFE3C6)))
        Text("«$text»", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory, textAlign = TextAlign.Center)
        Text(source, style = MaterialTheme.typography.labelMedium, color = Color(0xFFCDBF9C))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onMore) { Text("Боз як давр", color = Color(0xFFF3CF7E), style = MaterialTheme.typography.titleMedium) }
            if (onGarden != null) TextButton(onClick = onGarden) { Text("Ба боғ", color = Color(0xFFBFE8A8), style = MaterialTheme.typography.titleMedium) }
            TextButton(onClick = onEnd) { Text("Тамом", color = Color(0xFFD8CFB8), style = MaterialTheme.typography.titleMedium) }
        }
    }
}
