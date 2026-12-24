package tj.suluki.irfoni.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.arabicStyle

/** The page behind everything: a deep gradient, a breath of gold at the top and a faint star-and-cross lattice. */
@Composable
fun SulukBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val palette = SulukColors.palette
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.night, palette.deep, palette.base.copy(alpha = 0.92f).compositeOver(palette.night))))
            .drawWithCache {
                // Stars whose points touch leave crosses between them: the old "khatam" pattern of Samarkand tiles.
                val r = 46.dp.toPx()
                val stars = Path()
                val inner = Path()
                var y = 0f
                while (y < size.height + r) {
                    var x = size.width / 2f - (size.width / (4f * r)).toInt() * 2f * r - 2f * r
                    while (x < size.width + r) {
                        addStar(stars, x, y, r)
                        addStar(inner, x, y, r * 0.46f)
                        x += 2f * r
                    }
                    y += 2f * r
                }
                val line = Brush.verticalGradient(listOf(palette.gold.copy(alpha = 0.075f), palette.gold.copy(alpha = 0.03f), palette.gold.copy(alpha = 0.06f)))
                val top = Offset(size.width / 2f, 0f)
                val dawn = Brush.radialGradient(listOf(palette.gold.copy(alpha = 0.10f), Color.Transparent), center = top, radius = size.width.coerceAtLeast(1f))
                onDrawBehind {
                    drawRect(dawn)
                    drawPath(stars, line, style = Stroke(width = 1.dp.toPx()))
                    drawPath(inner, line, style = Stroke(width = 0.8.dp.toPx()))
                }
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
    val shape = RoundedCornerShape(22.dp)
    val c = SulukColors
    val borderBrush = Brush.linearGradient(
        if (highlight) listOf(c.GoldLight, c.Gold.copy(alpha = 0.25f), c.GoldLight.copy(alpha = 0.85f))
        else listOf(c.Gold.copy(alpha = 0.50f), c.Gold.copy(alpha = 0.08f), c.Gold.copy(alpha = 0.32f))
    )
    var m = modifier
        .clip(shape)
        .background(
            Brush.linearGradient(
                if (highlight) listOf(c.EmeraldLight, c.EmeraldMid, c.Emerald)
                else listOf(c.EmeraldMid.copy(alpha = 0.94f), c.Emerald.copy(alpha = 0.94f), c.EmeraldDeep.copy(alpha = 0.94f))
            )
        )
        .border(if (highlight) 1.4.dp else 1.dp, borderBrush, shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(padding), content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SulukTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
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
}

@Composable
fun ArabicText(text: String, modifier: Modifier = Modifier, scale: Float = 1f, size: Float = 26f) {
    Text(text = text, modifier = modifier.fillMaxWidth(), style = arabicStyle(scale, size))
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(14.dp)) {
            val star = Path()
            addStar(star, size.width / 2f, size.height / 2f, size.minDimension / 2f)
            drawPath(star, SulukColors.Gold)
        }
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
