package tj.suluki.irfoni.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.theme.SulukPalette

/** Little previews of the looks of the app; a touch changes the whole app at once. */
@Composable
fun PalettePicker(selected: SulukPalette, onSelect: (SulukPalette) -> Unit) {
    Column {
        SectionTitle("Намуди барнома")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SulukPalette.entries.forEach { p ->
                val on = p == selected
                val shape = RoundedCornerShape(18.dp)
                Column(
                    Modifier
                        .width(112.dp)
                        .clip(shape)
                        .clickable { onSelect(p) }
                        .padding(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .height(92.dp)
                            .clip(shape)
                            .background(Brush.verticalGradient(listOf(p.night, p.deep, p.base)))
                            .border(if (on) 2.dp else 1.dp, if (on) p.goldLight else p.gold.copy(alpha = 0.35f), shape),
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val star = Path()
                            addStar(star, w / 2f, h * 0.30f, h * 0.15f)
                            drawPath(star, p.goldLight)
                            drawRoundRect(p.mid, Offset(w * 0.12f, h * 0.54f), Size(w * 0.76f, h * 0.15f), CornerRadius(12f, 12f))
                            drawRoundRect(p.light, Offset(w * 0.12f, h * 0.76f), Size(w * 0.34f, h * 0.13f), CornerRadius(12f, 12f))
                            drawRoundRect(p.gold, Offset(w * 0.54f, h * 0.76f), Size(w * 0.34f, h * 0.13f), CornerRadius(12f, 12f))
                        }
                    }
                    Text(
                        p.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (on) SulukColors.GoldLight else SulukColors.Muted,
                        textAlign = TextAlign.Center,
                        minLines = 2,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        Text(selected.hint, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
    }
}
