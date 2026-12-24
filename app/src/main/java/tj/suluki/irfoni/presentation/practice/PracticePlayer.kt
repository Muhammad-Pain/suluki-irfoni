package tj.suluki.irfoni.presentation.practice

import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import tj.suluki.irfoni.R
import tj.suluki.irfoni.data.content.practiceOf
import tj.suluki.irfoni.domain.model.Lesson
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.practice.Act
import tj.suluki.irfoni.domain.practice.Practice
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle

fun salikStyle(t: Tariqa): SalikStyle = when (t) {
    Tariqa.NAQSHBANDI -> SalikStyle.Naqshbandi
    Tariqa.QADIRI -> SalikStyle.Qadiri
    Tariqa.CHISHTI -> SalikStyle.Chishti
    Tariqa.SUHRAWARDI -> SalikStyle.Suhrawardi
}

private fun isArabic(s: String) = s.any { it in '\u0600'..'\u06FF' || it.code in 0xFB50..0xFEFC }

/** Writes words into the pictures with the bundled fonts, exactly centred on a point. */
@Composable
fun rememberGlyph(): Glyph {
    val context = LocalContext.current
    return remember(context) {
        val arabic = runCatching { ResourcesCompat.getFont(context, R.font.amiri_glyphs) }.getOrNull()
        val tajik = runCatching { ResourcesCompat.getFont(context, R.font.alegreya_semibold) }.getOrNull()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val boxes = HashMap<String, Rect>()
        val write: Glyph = { text, at, height, color ->
            paint.typeface = if (isArabic(text)) arabic else tajik
            paint.textSize = 100f
            val box = boxes.getOrPut(text) { Rect().also { paint.getTextBounds(text, 0, text.length, it) } }
            paint.color = color.toArgb()
            drawIntoCanvas {
                val n = it.nativeCanvas
                n.save()
                n.translate(at.x, at.y)
                n.scale(height / 100f, height / 100f)
                n.drawText(text, -box.exactCenterX(), -box.exactCenterY(), paint)
                n.restore()
            }
        }
        write
    }
}

/**
 * Seconds that run while the picture is on screen, about 30 times a second to spare the battery.
 * If the phone cannot keep up, the picture moves in larger steps so that scrolling and touches stay quick.
 */
@Composable
fun rememberClock(running: Boolean = true, onTick: (Float) -> Unit = {}): () -> Float {
    val clock = remember { mutableFloatStateOf(0f) }
    val tick by rememberUpdatedState(onTick)
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameMillis { it }
        var previous = last
        var usual = 16f
        var pause = 30L
        var frames = 0
        while (true) {
            withFrameMillis { now ->
                usual = usual * 0.92f + (now - previous).coerceAtMost(200L) * 0.08f
                previous = now
                if (++frames % 45 == 0 && usual > 32f && pause < 120L) pause += 30L
                val dt = now - last
                if (dt >= pause) {
                    last = now
                    val step = dt.coerceAtMost(250L) / 1000f
                    clock.floatValue += step
                    tick(step)
                }
            }
        }
    }
    return remember { { clock.floatValue } }
}

/** Where the animation of a lesson is now. */
@Stable
class PracticeState(val practice: Practice) {
    var ms by mutableFloatStateOf(0f)
    var playing by mutableStateOf(true)
    var speed by mutableFloatStateOf(1f)
    val step: Int by derivedStateOf { practice.at(ms).first }

    fun advance(seconds: Float) {
        if (!playing) return
        val n = ms + seconds * 1000f * speed
        ms = if (n >= practice.totalMs) n - practice.totalMs else n
    }

    fun jump(step: Int) {
        val n = practice.steps.size
        ms = practice.startOf((step + n) % n).toFloat() + 1f
    }
}

@Composable
fun rememberPracticeState(lesson: Lesson): PracticeState =
    remember(lesson.tariqa, lesson.number) { PracticeState(practiceOf(lesson)) }

/** Only the moving picture of a lesson, with the word that is said now. */
@Composable
fun PracticeStage(state: PracticeState, tariqa: Tariqa, modifier: Modifier = Modifier, sound: Boolean = false) {
    val glyph = rememberGlyph()
    val style = remember(tariqa) { salikStyle(tariqa) }
    val c = LocalAppContainer.current
    var visible by remember { mutableStateOf(true) }
    val clock = rememberClock(visible) { state.advance(it) }
    val s = state.practice.steps[state.step]
    if (sound) {
        // the bead is heard at the moment when the light reaches its place
        val struck by remember(state) {
            derivedStateOf {
                val (i, f) = state.practice.at(state.ms)
                val a = state.practice.steps[i].act
                if ((a == Act.STRIKE && f > 0.52f) || (a == Act.PULSE && f > 0.05f)) i else -1
            }
        }
        LaunchedEffect(struck) { if (struck >= 0) c.feedback.playBead(c.feedback.bead, 0.9f) }
    }
    Box(modifier.onGloballyPositioned { visible = !it.boundsInWindow().isEmpty }.clipToBounds()) {
        Canvas(Modifier.fillMaxSize()) { drawPractice(state.practice, style, state.ms, clock(), glyph) }
        AnimatedContent(
            targetState = s.say,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "say",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
        ) { say -> if (say.isNotEmpty()) SayBadge(say) }
    }
}

/** The word of the zikr, written over the picture. */
@Composable
fun SayBadge(say: String, modifier: Modifier = Modifier) {
    Text(
        say,
        style = (if (isArabic(say)) arabicStyle(1f, 24f) else MaterialTheme.typography.headlineSmall).copy(
            color = SulukColors.GoldLight,
            shadow = Shadow(Color.Black, blurRadius = 14f),
            textAlign = TextAlign.Center,
        ),
        modifier = modifier
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SulukColors.EmeraldNight.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 3.dp),
    )
}

/** Thin bars, one for each step, that fill as the lesson goes on; a touch jumps to the step. */
@Composable
fun StepBars(state: PracticeState, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        state.practice.steps.forEachIndexed { i, _ ->
            Box(
                Modifier
                    .weight(1f)
                    .height(22.dp)
                    .clickable { state.jump(i) }
                    .drawBehind {
                        val (now, f) = state.practice.at(state.ms)
                        val h = 4.dp.toPx()
                        val top = Offset(0f, (size.height - h) / 2f)
                        val r = CornerRadius(h / 2f, h / 2f)
                        drawRoundRect(Color.White.copy(alpha = 0.13f), top, Size(size.width, h), r)
                        val part = if (i < now) 1f else if (i == now) f else 0f
                        if (part > 0f) drawRoundRect(SulukColors.GoldLight, top, Size(size.width * part, h), r)
                    },
            )
        }
    }
}

/** The card on the page of a lesson: shows step by step how the salik does it. */
@Composable
fun PracticeCard(lesson: Lesson, modifier: Modifier = Modifier) {
    val state = rememberPracticeState(lesson)
    var sound by remember { mutableStateOf(false) }
    var all by remember { mutableStateOf(false) }
    val p = state.practice
    val s = p.steps[state.step]
    GoldCard(modifier, highlight = true, padding = 0.dp) {
        Box {
            PracticeStage(
                state, lesson.tariqa,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.92f)
                    .background(Brush.verticalGradient(listOf(SulukColors.EmeraldNight, SulukColors.EmeraldDeep, SulukColors.Emerald))),
                sound = sound,
            )
            Text(
                "${state.step + 1}/${p.steps.size}",
                style = MaterialTheme.typography.labelLarge,
                color = SulukColors.GoldLight,
                modifier = Modifier
                    .padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SulukColors.EmeraldNight.copy(alpha = 0.55f))
                    .padding(horizontal = 9.dp, vertical = 2.dp),
            )
        }
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp)) {
            StepBars(state)
            Text("Чӣ гуна бояд кард", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
            AnimatedContent(
                targetState = s.tell,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tell",
            ) { tell ->
                Text(
                    tell,
                    style = MaterialTheme.typography.titleMedium,
                    color = SulukColors.Ivory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { sound = !sound }) {
                    Icon(
                        if (sound) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (sound) "Садоро хомӯш кардан" else "Бо садо",
                        tint = if (sound) SulukColors.GoldLight else SulukColors.Muted,
                    )
                }
                IconButton(onClick = { state.jump(state.step - 1) }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Қадами пешина", tint = SulukColors.GoldLight)
                }
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(SulukColors.GoldLight, SulukColors.Gold)))
                        .clickable { state.playing = !state.playing },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (state.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.playing) "Истодан" else "Идома",
                        tint = SulukColors.EmeraldNight,
                    )
                }
                IconButton(onClick = { state.jump(state.step + 1) }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Қадами навбатӣ", tint = SulukColors.GoldLight)
                }
                TextButton(onClick = { state.speed = if (state.speed == 1f) 0.5f else 1f }) {
                    Text(if (state.speed == 1f) "1×" else "½×", color = SulukColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { all = !all }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ҳамаи қадамҳо", style = MaterialTheme.typography.labelLarge, color = SulukColors.GoldLight, modifier = Modifier.weight(1f))
                Icon(if (all) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = SulukColors.Gold)
            }
            AnimatedVisibility(all) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    p.steps.forEachIndexed { i, st ->
                        val on = i == state.step
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SulukColors.Gold.copy(alpha = if (on) 0.18f else 0.05f))
                                .clickable { state.jump(i) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .border(1.dp, SulukColors.Gold.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = SulukColors.GoldLight) }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                if (st.say.isNotEmpty()) Text(
                                    st.say,
                                    style = if (isArabic(st.say)) arabicStyle(1f, 18f) else MaterialTheme.typography.labelLarge,
                                    color = SulukColors.GoldLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(st.tell, style = MaterialTheme.typography.bodyMedium, color = if (on) SulukColors.Ivory else SulukColors.Muted)
                            }
                        }
                    }
                }
            }
        }
    }
}
