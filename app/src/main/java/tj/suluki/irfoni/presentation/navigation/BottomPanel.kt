package tj.suluki.irfoni.presentation.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tj.suluki.irfoni.presentation.theme.SulukColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class PanelItem(val route: String, val label: String, val icon: ImageVector)

/**
 * The floating panel at the bottom: a light slides to the chosen section, and the zikr sits in the middle
 * as a golden bead inside a ring of thirty-three small ones.
 */
@Composable
fun BottomPanel(items: List<PanelItem>, current: String, onSelect: (String) -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    val c = SulukColors
    val page = c.Emerald.copy(alpha = 0.92f).compositeOver(c.EmeraldNight)
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val fade = 26.dp.toPx()
                drawRect(Brush.verticalGradient(listOf(page.copy(alpha = 0f), page), startY = -fade, endY = 0f), Offset(0f, -fade), Size(size.width, fade))
            }
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(top = 2.dp, bottom = 8.dp)
            .height(82.dp),
    ) {
        BoxWithConstraints(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(64.dp)
                .shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(c.EmeraldMid, c.Emerald, c.EmeraldNight)))
                .border(1.dp, Brush.verticalGradient(listOf(c.Gold.copy(alpha = 0.65f), c.Gold.copy(alpha = 0.12f))), shape),
        ) {
            val cell = maxWidth / items.size
            val index = items.indexOfFirst { it.route == current }.coerceAtLeast(0)
            val x by animateDpAsState(cell * index, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow), label = "light")
            if (index != items.size / 2) Box(
                Modifier
                    .offset(x = x)
                    .width(cell)
                    .fillMaxHeight()
                    .padding(horizontal = 5.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(c.Gold.copy(alpha = 0.34f), c.Gold.copy(alpha = 0.08f))))
                    .border(1.dp, c.GoldLight.copy(alpha = 0.40f), RoundedCornerShape(22.dp)),
            )
        }
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { i, item ->
                if (i == items.size / 2) CentreItem(item, current == item.route, Modifier.weight(1f)) { onSelect(item.route) }
                else SideItem(item, current == item.route, Modifier.weight(1f)) { onSelect(item.route) }
            }
        }
    }
}

@Composable
private fun SideItem(item: PanelItem, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tint by animateColorAsState(if (on) SulukColors.GoldLight else SulukColors.Muted, label = "tint")
    val grow by animateFloatAsState(if (on) 1.12f else 1f, spring(dampingRatio = 0.5f), label = "grow")
    Box(modifier.fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(22.dp))
                .selectable(selected = on, role = Role.Tab, onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp).scale(grow))
            Text(item.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CentreItem(item: PanelItem, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val lift by animateFloatAsState(if (on) 1.06f else 1f, spring(dampingRatio = 0.5f), label = "lift")
    val c = SulukColors
    Column(
        modifier
            .fillMaxHeight()
            .selectable(
                selected = on,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(60.dp).scale(lift), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(c.EmeraldNight, size.minDimension / 2f)
                val r = size.minDimension / 2f - 3.dp.toPx()
                for (i in 0 until 33) {
                    val a = i * 2f * PI.toFloat() / 33f - PI.toFloat() / 2f
                    drawCircle(
                        if (i % 11 == 0) c.GoldLight else c.Gold.copy(alpha = if (on) 0.95f else 0.55f),
                        (if (i % 11 == 0) 2.2f else 1.5f).dp.toPx(),
                        Offset(center.x + r * cos(a), center.y + r * sin(a)),
                    )
                }
            }
            Box(
                Modifier
                    .size(46.dp)
                    .background(Brush.linearGradient(listOf(c.GoldLight, c.Gold, c.GoldDim)), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(item.icon, contentDescription = null, tint = c.EmeraldNight, modifier = Modifier.size(27.dp)) }
        }
        Text(
            item.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (on) c.GoldLight else c.Muted,
            maxLines = 1,
        )
    }
}
