package tj.suluki.irfoni.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors

@Composable
fun sulukChipColors(): SelectableChipColors = FilterChipDefaults.filterChipColors(
    containerColor = SulukColors.Emerald,
    labelColor = SulukColors.Muted,
    selectedContainerColor = SulukColors.Gold,
    selectedLabelColor = SulukColors.EmeraldNight,
)

/** Horizontally scrolling single-choice chips. */
@Composable
fun <T> ChoiceChips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val colors = sulukChipColors()
        options.forEach { o ->
            FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o), maxLines = 1) }, colors = colors)
        }
    }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text(placeholder, color = SulukColors.Muted) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SulukColors.Gold) },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SulukColors.Gold,
            unfocusedBorderColor = SulukColors.GoldDim,
            focusedTextColor = SulukColors.Ivory,
            unfocusedTextColor = SulukColors.Ivory,
            cursorColor = SulukColors.Gold,
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

/** Star toggle backed by the favorites table. */
@Composable
fun FavoriteStar(id: String, kind: String, title: String) {
    val c = LocalAppContainer.current
    val ids by c.favorites.ids.collectAsStateWithLifecycle(initialValue = emptySet())
    val fav = id in ids
    val scope = rememberCoroutineScope()
    IconButton(onClick = { scope.launch { c.favorites.toggle(id, kind, title, fav) } }) {
        Icon(
            if (fav) Icons.Filled.Star else Icons.Filled.StarBorder,
            contentDescription = if (fav) "Аз интихобшудаҳо хориҷ кардан" else "Ба интихобшудаҳо",
            tint = SulukColors.Gold,
        )
    }
}

@Composable
fun NavRow(title: String, subtitle: String?, icon: ImageVector?, onClick: () -> Unit, trailing: String? = null) {
    GoldCard(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Box(
                    Modifier
                        .size(38.dp)
                        .background(SulukColors.Gold.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, contentDescription = null, tint = SulukColors.GoldLight) }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SulukColors.GoldDim)
        }
    }
}

/** Compact square tile for grids. */
@Composable
fun Tile(title: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SulukColors.Emerald.copy(alpha = 0.92f))
            .border(1.dp, SolidColor(SulukColors.Gold.copy(alpha = 0.38f)), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .background(SulukColors.Gold.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = SulukColors.GoldLight) }
        Spacer(Modifier.size(6.dp))
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = SulukColors.Ivory,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}
