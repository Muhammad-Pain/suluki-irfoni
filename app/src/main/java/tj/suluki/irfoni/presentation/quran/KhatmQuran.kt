package tj.suluki.irfoni.presentation.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.components.sulukChipColors
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import java.time.LocalDate

/** Start of each of the 30 juz (Madani mushaf): surah to ayah. */
val JuzStarts: List<Pair<Int, Int>> = listOf(
    1 to 1, 2 to 142, 2 to 253, 3 to 93, 4 to 24, 4 to 148, 5 to 82, 6 to 111, 7 to 88, 8 to 41,
    9 to 93, 11 to 6, 12 to 53, 15 to 1, 17 to 1, 18 to 75, 21 to 1, 23 to 1, 25 to 21, 27 to 56,
    29 to 46, 33 to 31, 36 to 28, 39 to 32, 41 to 47, 46 to 1, 51 to 31, 58 to 1, 67 to 1, 78 to 1,
)

/** Khatm al-Quran planner: the 30 juz, a daily portion for the chosen number of days, and the khatm dua. */
@Composable
fun KhatmQuranScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val done = extra.khatmJuzDone.mapNotNull { it.toIntOrNull() }.toSet()
    val today = LocalDate.now().toEpochDay()
    val days = extra.khatmPlanDays
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Хатми Қуръон", onBack = { nav.popBackStack() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            GoldCard(highlight = true) {
                Text("Хатмҳои анҷомёфта: ${extra.khatmCount}", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                Text("${done.size} аз 30 пора хонда шуд", style = MaterialTheme.typography.titleLarge, color = SulukColors.Ivory, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { done.size / 30f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = SulukColors.Jade,
                    trackColor = Color.White.copy(alpha = 0.08f),
                )
                Spacer(Modifier.height(8.dp))
                if (days > 0) {
                    val passed = (today - extra.khatmPlanStart).toInt().coerceAtLeast(0) + 1
                    val shouldBe = minOf(30, Math.ceil(30.0 * passed / days).toInt())
                    val next = (1..30).firstOrNull { it !in done }
                    val perDay = Math.ceil(30.0 / days).toInt()
                    Text("Нақша: хатм дар $days рӯз · ҳар рӯз тақрибан $perDay пора", style = MaterialTheme.typography.bodyMedium, color = SulukColors.GoldLight)
                    Text(
                        "Рӯзи $passed аз $days · то имрӯз бояд $shouldBe пора" + if (done.size >= shouldBe) " — шумо дар вақтед ✓" else " — ${shouldBe - done.size} пора ақиб",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (done.size >= shouldBe) SulukColors.Jade else SulukColors.Ruby,
                    )
                    Text("Анҷоми нақша: ${LocalDate.ofEpochDay(extra.khatmPlanStart + days - 1)}", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                    if (next != null) {
                        Spacer(Modifier.height(8.dp))
                        val (s, a) = JuzStarts[next - 1]
                        Button(
                            onClick = { nav.navigate(Routes.surah(s, a)) },
                            colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Хондани пораи $next (аз ${c.quran.info(s)?.name ?: s}, ояти $a)") }
                    }
                } else {
                    Text("Нақша интихоб кунед — ҳар рӯз чанд пора хонда, Қуръонро хатм мекунед.", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Хатм дар чанд рӯз?", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(7, 10, 15, 30, 40, 60).forEach { d ->
                    FilterChip(
                        selected = days == d,
                        onClick = { c.extra.update { it.copy(khatmPlanDays = d, khatmPlanStart = if (it.khatmPlanStart == 0L || it.khatmPlanDays == 0) today else it.khatmPlanStart) } },
                        label = { Text("$d рӯз") },
                        colors = sulukChipColors(),
                    )
                }
            }
            Text(
                "Суннат аст, ки Қуръон ақаллан дар як моҳ хатм шавад; Расулуллоҳ (с) ба Абдуллоҳ ибни Амр фармуданд: «Қуръонро дар як моҳ бихон», баъд — «дар ҳафт рӯз бихон ва аз ин зиёд макун» (Бухорӣ 5054).",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Muted,
            )
            SectionTitle("30 пора — ламс кунед, ки хонда шуд")
            (1..30).chunked(5).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { j ->
                        val isDone = j in done
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDone) SulukColors.Gold else Color.White.copy(alpha = 0.05f))
                                .border(1.dp, SulukColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .clickable {
                                    c.extra.update {
                                        val set = it.khatmJuzDone.toMutableSet()
                                        if (!set.add(j.toString())) set.remove(j.toString())
                                        it.copy(khatmJuzDone = set, khatmPlanStart = if (it.khatmPlanStart == 0L) today else it.khatmPlanStart)
                                    }
                                    c.feedback.tick()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$j", style = MaterialTheme.typography.titleMedium, color = if (isDone) SulukColors.EmeraldNight else SulukColors.Ivory, fontWeight = FontWeight.Bold)
                                Text(if (isDone) "✓" else "${JuzStarts[j - 1].first}:${JuzStarts[j - 1].second}", style = MaterialTheme.typography.labelSmall, color = if (isDone) SulukColors.EmeraldNight else SulukColors.Muted, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (done.size == 30) {
                GoldCard(highlight = true) {
                    Text("Хатм муборак! Аллоҳ қабул кунад.", style = MaterialTheme.typography.titleLarge, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
                    Text("Аҳли хонаро ҷамъ кунед, дуои хатм хонед ва хатми навро бо Фотиҳа ва аввали Бақара оғоз кунед.", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            c.extra.update { it.copy(khatmJuzDone = emptySet(), khatmCount = it.khatmCount + 1, khatmPlanStart = today) }
                            c.feedback.complete()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                    ) { Text("Хатмро сабт карда, нав оғоз кардан") }
                }
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { nav.navigate(Routes.prayer("kh_khatm_quran")) }) { Text("Дуои хатм", color = SulukColors.GoldLight) }
                OutlinedButton(onClick = { nav.navigate(Routes.prayer("kh_hadiya")) }) { Text("Бахшидани савоб", color = SulukColors.GoldLight) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
