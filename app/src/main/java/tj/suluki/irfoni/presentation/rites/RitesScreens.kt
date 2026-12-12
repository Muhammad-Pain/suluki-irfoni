package tj.suluki.irfoni.presentation.rites

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import tj.suluki.irfoni.data.content.Rites
import tj.suluki.irfoni.presentation.components.ArabicText
import tj.suluki.irfoni.presentation.components.ChoiceChips
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.ListenBar
import tj.suluki.irfoni.presentation.components.NavRow
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import java.util.Locale

fun riteIcon(id: String): ImageVector = when (id) {
    "khutba_juma" -> Icons.Filled.RecordVoiceOver
    "khutba_eid" -> Icons.Filled.Celebration
    "nikah" -> Icons.Filled.Favorite
    "newborn" -> Icons.Filled.ChildCare
    "janaza" -> Icons.Filled.Spa
    "zakat" -> Icons.Filled.VolunteerActivism
    else -> Icons.Filled.Mosque
}

@Composable
fun RitesScreen(nav: NavHostController) {
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Маросим ва аҳком", onBack = { nav.popBackStack() })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(
                    "Хутбаҳои ҷумъа ва ид, никоҳ, таваллуд, ҷаноза, закот ва қурбонӣ — тибқи мазҳаби ҳанафӣ, бо матни арабӣ, хониши тоҷикӣ, маъно ва овоз.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SulukColors.Muted,
                )
            }
            items(Rites, key = { it.id }) { r ->
                NavRow(r.title, r.summary, riteIcon(r.id), onClick = { nav.navigate(Routes.rite(r.id)) })
            }
            item {
                NavRow("Ҳисобкунаки закот", "Пул, тилло, нуқра, моли тиҷорат ва қарзҳо → нисоб ва 2,5%", Icons.Filled.Calculate, onClick = { nav.navigate(Routes.ZAKAT) })
            }
        }
    }
}

@Composable
fun RiteScreen(nav: NavHostController, id: String) {
    val c = LocalAppContainer.current
    val settings by c.settings.collectAsStateWithLifecycle()
    val rite = Rites.firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(rite?.title ?: "Маросим", onBack = { nav.popBackStack() })
        if (rite == null) {
            EmptyState("Ёфт нашуд")
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GoldCard(highlight = true) {
                    Text(rite.title, style = MaterialTheme.typography.headlineSmall, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(rite.summary, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                }
            }
            itemsIndexed(rite.sections, key = { i, _ -> "${rite.id}_$i" }) { i, s ->
                GoldCard {
                    Text(s.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                    if (s.arabic.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        ArabicText(s.arabic, scale = settings.arabicScale, size = 23f)
                        if (s.reading.isNotBlank() && settings.showReading) {
                            Spacer(Modifier.height(6.dp))
                            Text(s.reading, style = MaterialTheme.typography.bodyLarge, color = SulukColors.GoldLight, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                        if (s.meaning.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(s.meaning, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                        }
                        Spacer(Modifier.height(8.dp))
                        ListenBar(s.arabic, "rite_${rite.id}_$i", s.quran)
                    }
                    if (s.text.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(s.text, style = MaterialTheme.typography.bodyMedium, color = if (s.arabic.isBlank()) SulukColors.Ivory else SulukColors.Muted)
                    }
                }
            }
            if (rite.id == "zakat") {
                item {
                    NavRow("Ҳисобкунаки закот", "Нисоб ва 2,5%-ро худкор ҳисоб мекунад", Icons.Filled.Calculate, onClick = { nav.navigate(Routes.ZAKAT) })
                }
            }
            item {
                Text(
                    "Дар масъалаҳои мушкил (талоқ, мерос, ҳолатҳои хос) бо имоми масҷид ё муфтӣ машварат кунед.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
        }
    }
}

// ---------------- Zakat calculator ----------------

private const val GOLD_NISAB_G = 85.0
private const val SILVER_NISAB_G = 595.0

private fun parseNum(s: String): Double = s.replace(" ", "").replace(',', '.').toDoubleOrNull() ?: 0.0
private fun money(v: Double): String = String.format(Locale.US, "%,.2f", v).replace(',', ' ')

@Composable
fun ZakatScreen(nav: NavHostController) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("suluk_zakat", Context.MODE_PRIVATE) }
    var cash by rememberSaveable { mutableStateOf("") }
    var goldG by rememberSaveable { mutableStateOf("") }
    var silverG by rememberSaveable { mutableStateOf("") }
    var goldPrice by rememberSaveable { mutableStateOf(prefs.getString("gold_price", "") ?: "") }
    var silverPrice by rememberSaveable { mutableStateOf(prefs.getString("silver_price", "") ?: "") }
    var trade by rememberSaveable { mutableStateOf("") }
    var receivable by rememberSaveable { mutableStateOf("") }
    var debts by rememberSaveable { mutableStateOf("") }
    var basis by rememberSaveable { mutableStateOf(0) } // 0 silver, 1 gold

    val gp = parseNum(goldPrice)
    val sp = parseNum(silverPrice)
    val assets = parseNum(cash) + parseNum(goldG) * gp + parseNum(silverG) * sp + parseNum(trade) + parseNum(receivable)
    val net = (assets - parseNum(debts)).coerceAtLeast(0.0)
    val nisab = if (basis == 0) SILVER_NISAB_G * sp else GOLD_NISAB_G * gp
    val priceMissing = (basis == 0 && sp <= 0) || (basis == 1 && gp <= 0)
    val due = if (!priceMissing && net >= nisab && net > 0) net * 0.025 else 0.0

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Ҳисобкунаки закот", onBack = { nav.popBackStack() })
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Ҳамаи маблағҳоро бо як асъор (масалан сомонӣ) нависед. Нархи як грамм тилло ва нуқраро аз бонк ё бозор бигиред — барнома онро дар хотир нигоҳ медорад.",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Muted,
            )
            SectionTitle("Нархҳо")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("1 г тилло", goldPrice, Modifier.weight(1f)) {
                    goldPrice = it
                    prefs.edit().putString("gold_price", it).apply()
                }
                NumField("1 г нуқра", silverPrice, Modifier.weight(1f)) {
                    silverPrice = it
                    prefs.edit().putString("silver_price", it).apply()
                }
            }
            SectionTitle("Молу дороӣ")
            NumField("Пули нақд ва дар бонк", cash, Modifier.fillMaxWidth()) { cash = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Тилло (грамм)", goldG, Modifier.weight(1f)) { goldG = it }
                NumField("Нуқра (грамм)", silverG, Modifier.weight(1f)) { silverG = it }
            }
            NumField("Моли тиҷорат (бо нархи фурӯш)", trade, Modifier.fillMaxWidth()) { trade = it }
            NumField("Қарзе, ки ба шумо бармегардад", receivable, Modifier.fillMaxWidth()) { receivable = it }
            SectionTitle("Аз ин тарҳ мешавад")
            NumField("Қарзҳое, ки ҳоло бояд пардохт кунед", debts, Modifier.fillMaxWidth()) { debts = it }
            SectionTitle("Нисоб аз рӯи")
            ChoiceChips(listOf(0, 1), basis, { if (it == 0) "Нуқра · 595 г" else "Тилло · 85 г" }, { basis = it })

            GoldCard(highlight = true) {
                ResultRow("Ҳамагӣ дороӣ", money(assets))
                ResultRow("Баъд аз тарҳи қарз", money(net))
                ResultRow("Нисоб", if (priceMissing) "нархро нависед" else money(nisab))
                Spacer(Modifier.height(8.dp))
                when {
                    priceMissing -> Text(
                        "Барои муайян кардани нисоб нархи 1 грамм ${if (basis == 0) "нуқра" else "тилло"}-ро нависед.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SulukColors.GoldLight,
                    )
                    due > 0 -> {
                        Text("Закоти фарз (2,5%)", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                        Text(money(due), style = MaterialTheme.typography.headlineMedium, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                        Text(
                            "Ба шарте ки ин мол як соли пурраи қамарӣ дар дасти шумо монда бошад.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SulukColors.Muted,
                        )
                    }
                    else -> Text(
                        "Моли шумо ба нисоб намерасад — закот фарз нест. Садақаи ихтиёрӣ ҳамеша савоб дорад.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SulukColors.Jade,
                    )
                }
            }
            Text(
                "Эзоҳ: бисёр уламои ҳанафӣ барои пул ва моли тиҷорат нисоби нуқраро меҳисобанд, ки ба фақирон судмандтар аст. Баъзеҳо нисобро 87,48 г тилло ва 612,36 г нуқра мегӯянд — фарқ ночиз аст. Хона, мошин, асбоби рӯзгор ва либоси пӯшидан закот надоранд.",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Muted,
            )
            NavRow("Аҳкоми закот ва садақаи фитр", "Ба кӣ дода мешавад, ба кӣ не", Icons.Filled.VolunteerActivism, onClick = { nav.navigate(Routes.rite("zakat")) })
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Muted, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
    }
}

@Composable
private fun NumField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() || it == '.' || it == ',' }.take(14)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SulukColors.Gold,
            unfocusedBorderColor = SulukColors.GoldDim,
            focusedTextColor = SulukColors.Ivory,
            unfocusedTextColor = SulukColors.Ivory,
            focusedLabelColor = SulukColors.Gold,
            unfocusedLabelColor = SulukColors.Muted,
            cursorColor = SulukColors.Gold,
        ),
        modifier = modifier,
    )
}
