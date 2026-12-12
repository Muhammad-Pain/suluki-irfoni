package tj.suluki.irfoni.presentation.extra

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import tj.suluki.irfoni.data.content.PersonBios
import tj.suluki.irfoni.data.content.Sheikhs
import tj.suluki.irfoni.data.content.Silsilas
import tj.suluki.irfoni.domain.model.Silsila
import tj.suluki.irfoni.domain.model.SilsilaLink
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.OrnamentDivider
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors

/** First place a person appears in the four chains (for links from the "great sheikhs" list). */
fun firstChainPlace(name: String): Pair<Tariqa, Int>? {
    for (s in Silsilas) {
        val i = s.links.indexOfFirst { it.name == name }
        if (i >= 0) return s.tariqa to i
    }
    return null
}

private data class Place(val silsila: Silsila, val index: Int)

@Composable
fun PersonScreen(nav: NavHostController, tariqa: Tariqa, index: Int) {
    val silsila = Silsilas.firstOrNull { it.tariqa == tariqa }
    val link: SilsilaLink? = silsila?.links?.getOrNull(index)
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Тарҷумаи ҳол", onBack = { nav.popBackStack() })
        if (link == null) {
            EmptyState("Ёфт нашуд")
            return@Column
        }
        val name = link.name
        val bio = PersonBios[name]
        val sheikh = Sheikhs.firstOrNull { it.name == name }
        val places = Silsilas.flatMap { s -> s.links.mapIndexedNotNull { j, l -> if (l.name == name) Place(s, j) else null } }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GoldCard(highlight = true) {
                    Text(name, style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                    if (link.years.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(link.years, style = MaterialTheme.typography.titleSmall, color = SulukColors.Gold)
                    }
                    if (sheikh != null) {
                        Text("${sheikh.place} · ${sheikh.tariqa}", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                    }
                    if (link.note.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(link.note, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Muted)
                    }
                }
            }
            item {
                GoldCard {
                    if (bio == null) {
                        Text(
                            sheikh?.bio ?: "Маълумоти муфассал дар бораи ин бузург ҳоло илова нашудааст.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SulukColors.Ivory,
                        )
                    } else {
                        bio.split("\n\n").forEachIndexed { k, para ->
                            if (k > 0) Spacer(Modifier.height(10.dp))
                            BioParagraph(para.trim())
                        }
                    }
                    if (sheikh != null && sheikh.saying.isNotBlank()) {
                        OrnamentDivider()
                        Text("«${sheikh.saying}»", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic, color = SulukColors.GoldLight)
                    }
                }
            }
            item { SectionTitle("Дар силсилаи тариқат") }
            items(places, key = { "${it.silsila.tariqa.name}_${it.index}" }) { p ->
                GoldCard(padding = 14.dp) {
                    Text(p.silsila.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                    Text(
                        "Ҳалқаи ${p.index + 1} аз ${p.silsila.links.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SulukColors.Gold,
                    )
                    val prev = p.silsila.links.getOrNull(p.index - 1)
                    val next = p.silsila.links.getOrNull(p.index + 1)
                    if (prev != null) {
                        Spacer(Modifier.height(8.dp))
                        ChainNeighbor("Нисбатро аз ӯ гирифт", prev, Icons.Filled.KeyboardArrowUp) {
                            nav.navigate(Routes.person(p.silsila.tariqa, p.index - 1))
                        }
                    }
                    if (next != null) {
                        Spacer(Modifier.height(6.dp))
                        ChainNeighbor("Нисбатро ба ӯ супурд", next, Icons.Filled.KeyboardArrowDown) {
                            nav.navigate(Routes.person(p.silsila.tariqa, p.index + 1))
                        }
                    }
                }
            }
            item {
                Text(
                    "Таърихҳо мелодианд («в.» — соли вафот). Он чи танҳо дар ривояти аҳли тариқат омадааст, бо «ривоят аст» ишора шудааст. Манбаъҳо: «Рашаҳот», «Нафаҳот-ул-унс», «Тазкират-ул-авлиё» ва сиратҳо.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
        }
    }
}

/** "Таваллуд: ..." → the label before the colon in gold. */
@Composable
private fun BioParagraph(text: String) {
    val colon = text.indexOf(':')
    val styled = buildAnnotatedString {
        if (colon in 1..34 && '\n' !in text.substring(0, colon)) {
            withStyle(SpanStyle(color = SulukColors.GoldLight, fontWeight = FontWeight.SemiBold)) { append(text.substring(0, colon + 1)) }
            append(text.substring(colon + 1))
        } else {
            append(text)
        }
    }
    Text(styled, style = MaterialTheme.typography.bodyLarge, color = SulukColors.Ivory)
}

@Composable
private fun ChainNeighbor(label: String, link: SilsilaLink, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SulukColors.Gold.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .background(SulukColors.Gold.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = SulukColors.GoldLight, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted)
            Text(link.name, style = MaterialTheme.typography.titleSmall, color = SulukColors.Ivory)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SulukColors.GoldDim)
    }
}
