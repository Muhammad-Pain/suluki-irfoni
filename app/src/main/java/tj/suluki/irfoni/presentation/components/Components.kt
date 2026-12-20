package tj.suluki.irfoni.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle

/** Deep emerald gradient with a faint gold eight-pointed-star lattice. */
@Composable
fun SulukBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(SulukColors.EmeraldNight, SulukColors.EmeraldDeep, Color(0xFF06301F))
                )
            )
            .drawWithCache {
                val step = 70.dp.toPx()
                val r = step * 0.30f
                val path = Path()
                var y = 0f
                var row = 0
                while (y < size.height + step) {
                    var x = if (row % 2 == 0) 0f else step / 2f
                    while (x < size.width + step) {
                        addStar(path, x, y, r)
                        x += step
                    }
                    y += step * 0.87f
                    row++
                }
                val stroke = Stroke(width = 1.dp.toPx())
                val color = SulukColors.Gold.copy(alpha = 0.055f)
                onDrawBehind { drawPath(path, color, style = stroke) }
            },
        content = content,
    )
}

/** Adds an eight-pointed star (two overlapping squares) centred at (cx, cy). */
fun addStar(path: Path, cx: Float, cy: Float, r: Float) {
    val s = r * 0.7071f
    path.moveTo(cx - s, cy - s)
    path.lineTo(cx + s, cy - s)
    path.lineTo(cx + s, cy + s)
    path.lineTo(cx - s, cy + s)
    path.close()
    path.moveTo(cx, cy - r)
    path.lineTo(cx + r, cy)
    path.lineTo(cx, cy + r)
    path.lineTo(cx - r, cy)
    path.close()
}

@Composable
fun GoldCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlight: Boolean = false,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        animationSpec = tween(120),
        label = "goldCardPress",
    )
    val borderBrush = Brush.linearGradient(
        if (highlight) listOf(SulukColors.GoldLight, SulukColors.Gold.copy(alpha = 0.3f), SulukColors.GoldLight)
        else listOf(SulukColors.Gold.copy(alpha = 0.55f), SulukColors.Gold.copy(alpha = 0.10f), SulukColors.Gold.copy(alpha = 0.40f))
    )
    var m = modifier
        .scale(pressScale)
        .clip(shape)
        .background(
            Brush.linearGradient(
                if (highlight) listOf(Color(0xFF145A45), Color(0xFF0A3327))
                else listOf(Color(0xFF0E4334), Color(0xFF082A20))
            )
        )
        .border(if (highlight) 1.5.dp else 1.dp, borderBrush, shape)
    if (onClick != null) m = m.clickable(interactionSource = interaction, indication = null, onClick = onClick)
    Column(m.padding(padding), content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SulukTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    Column {
    CenterAlignedTopAppBar(
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = SulukColors.GoldLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Бозгашт", tint = SulukColors.Gold)
                }
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ),
    )
    OrnamentDivider(Modifier.padding(horizontal = 24.dp))
    }
}

@Composable
fun ArabicText(text: String, modifier: Modifier = Modifier, scale: Float = 1f, size: Float = 26f) {
    Text(text = text, modifier = modifier.fillMaxWidth(), style = arabicStyle(scale, size))
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .background(SulukColors.Gold, RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(SulukColors.Gold.copy(alpha = 0.5f), Color.Transparent)))
        )
    }
}

@Composable
fun OrnamentDivider(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, SulukColors.Gold.copy(alpha = 0.6f)))))
        Canvas(Modifier.padding(horizontal = 8.dp).size(14.dp)) {
            val p = Path()
            addStar(p, size.width / 2f, size.height / 2f, size.minDimension / 2f)
            drawPath(p, SulukColors.Gold)
        }
        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(SulukColors.Gold.copy(alpha = 0.6f), Color.Transparent))))
    }
}

@Composable
fun TariqaSwitcher(selected: Tariqa, onSelect: (Tariqa) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tariqa.entries.forEach { t ->
            val accent = Color(t.accent)
            FilterChip(
                selected = t == selected,
                onClick = { onSelect(t) },
                label = { Text(t.title, fontWeight = if (t == selected) FontWeight.Bold else FontWeight.Normal) },
                leadingIcon = {
                    Box(Modifier.size(8.dp).background(accent, RoundedCornerShape(4.dp)))
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = SulukColors.Emerald,
                    labelColor = SulukColors.Muted,
                    selectedContainerColor = accent.copy(alpha = 0.22f),
                    selectedLabelColor = SulukColors.Ivory,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = t == selected,
                    borderColor = SulukColors.Gold.copy(alpha = 0.25f),
                    selectedBorderColor = accent,
                ),
            )
        }
    }
}

/** Circular progress ring with a gold gradient sweep. */
@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier, stroke: Dp = 8.dp, color: Color = SulukColors.Gold) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val inset = w / 2f
        val arcSize = Size(size.width - w, size.height - w)
        drawArc(
            color = Color.White.copy(alpha = 0.08f),
            startAngle = 0f, sweepAngle = 360f, useCenter = false,
            topLeft = Offset(inset, inset), size = arcSize,
            style = Stroke(w),
        )
        drawArc(
            brush = Brush.sweepGradient(listOf(color.copy(alpha = 0.5f), color, SulukColors.GoldLight, color.copy(alpha = 0.5f))),
            startAngle = -90f, sweepAngle = 360f * progress.coerceIn(0f, 1f), useCenter = false,
            topLeft = Offset(inset, inset), size = arcSize,
            style = Stroke(w, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted, textAlign = TextAlign.Center)
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(48.dp)) {
            val p = Path()
            addStar(p, size.width / 2f, size.height / 2f, size.minDimension / 2f)
            drawPath(p, SulukColors.Gold.copy(alpha = 0.4f), style = Stroke(2.dp.toPx()))
        }
        Spacer(Modifier.height(12.dp))
        Text(text, color = SulukColors.Muted, textAlign = TextAlign.Center)
    }
}
