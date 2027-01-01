package tj.suluki.irfoni.presentation.murshid

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import tj.suluki.irfoni.data.extra.MurshidQuestion
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.domain.model.Lesson
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.components.TariqaSwitcher
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.DateUtil
import java.time.LocalDate

/** The murshid has given lesson [n]: it opens, and the day is written down. */
suspend fun AppContainer.receiveLesson(t: Tariqa, n: Int) {
    progressRepository.unlockUpTo(t, n)
    val day = LocalDate.now().toEpochDay()
    murshid.update { it.copy(received = if (murshid.key(t, n) in it.received) it.received else it.received + (murshid.key(t, n) to day), notice = "") }
}

/** Lesson [n] has not been received yet: it and everything after it is closed; what was counted stays. */
suspend fun AppContainer.closeLesson(t: Tariqa, n: Int) {
    progressRepository.closeFrom(t, n)
    murshid.update { s -> s.copy(received = s.received.filterKeys { k -> !(k.startsWith(t.name + "_") && (k.substringAfterLast('_').toIntOrNull() ?: 0) >= n) }) }
}

/** Asks before a lesson is opened; the only way for a lesson to open. */
@Composable
fun ReceiveLessonDialog(lesson: Lesson, before: Int, onDismiss: () -> Unit, onYes: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сабақи ${lesson.number}-ро муршид дод?", color = SulukColors.GoldLight) },
        text = {
            Column {
                Text("«${lesson.title}»", color = SulukColors.Ivory, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Танҳо агар муршид ин сабақро ба шумо дода бошад, «Бале»-ро пахш кунед." +
                        if (before > 0) " Ҳамаи сабақҳои пеш аз он анҷомёфта ҳисоб мешаванд." else "",
                    color = SulukColors.Ivory,
                )
            }
        },
        confirmButton = { TextButton(onClick = onYes) { Text("Бале, гирифтам", color = SulukColors.Gold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Не, ҳанӯз", color = SulukColors.Muted) } },
        containerColor = SulukColors.Emerald,
    )
}

private fun ago(day: Long): String {
    val n = LocalDate.now().toEpochDay() - day
    return when {
        n <= 0 -> "имрӯз"
        n == 1L -> "дирӯз"
        else -> "$n рӯз пеш"
    }
}

/** «Муршид ва сабақ»: which lesson was given and when, the door to the next one, and the questions for the next meeting. */
@Composable
fun MurshidScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val settings by c.settings.collectAsStateWithLifecycle()
    val store by c.murshid.state.collectAsStateWithLifecycle()
    val tariqa = settings.activeTariqa
    val progress by remember(tariqa) { c.observeProgress(tariqa) }.collectAsStateWithLifecycle(initialValue = null)
    var ask by remember { mutableStateOf<Lesson?>(null) }
    var question by rememberSaveable { mutableStateOf("") }
    var answering by remember { mutableStateOf<MurshidQuestion?>(null) }

    Column(Modifier.fillMaxSize().imePadding()) {
        SulukTopBar("Муршид ва сабақ", onBack = { nav.popBackStack() })
        TariqaSwitcher(tariqa, { t -> scope.launch { c.settingsRepository.setActiveTariqa(t) } })
        val p = progress ?: return@Column
        if (p.tariqa != tariqa) return@Column
        val last = p.states.lastOrNull { it.unlocked } ?: return@Column
        val now = last.lesson
        val next = p.states.getOrNull(p.states.indexOf(last) + 1)?.lesson
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "now") {
                GoldCard(highlight = true) {
                    Text("Сабақе, ки муршид додааст", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                    Text("${now.number}. ${now.title}", style = MaterialTheme.typography.headlineSmall, color = SulukColors.Ivory)
                    Text(now.stage, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                    Spacer(Modifier.height(6.dp))
                    store.received[c.murshid.key(tariqa, now.number)]?.let { d ->
                        Text("Гирифта шуд: ${DateUtil.formatDate(LocalDate.ofEpochDay(d))} · ${ago(d)}", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                    }
                    Text(
                        if (last.completed) "Ҳадаф иҷро шуд · ${last.count} зикр. То сабақи нав ҳамин зикрро такрор кунед." else "${last.count} аз ${now.target} зикр",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (last.completed) SulukColors.Jade else SulukColors.Muted,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { nav.navigate(Routes.tasbih(tariqa, now.number)) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (last.completed) "Такрори зикр" else "Идомаи зикр")
                    }
                }
            }
            if (next != null) item(key = "next") {
                GoldCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SulukColors.Muted)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Сабақи навбатӣ", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                            Text("${next.number}. ${next.title}", style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Ин сабақ худаш кушода намешавад. Вақте ки муршид онро дод, ин ҷо пахш кунед.", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Muted)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { ask = next }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, tint = SulukColors.GoldLight)
                        Spacer(Modifier.width(8.dp))
                        Text("Аз муршид гирифтам", color = SulukColors.GoldLight)
                    }
                }
            }
            item(key = "set") { UpToCard(c, tariqa, now.number, p.states.size) }

            item(key = "q_title") { SectionTitle("Саволҳо барои муршид") }
            item(key = "q_new") {
                Column {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Ҳолат, хоб ё саволеро, ки мехоҳед бипурсед…", color = SulukColors.Muted) },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SulukColors.Ivory, unfocusedTextColor = SulukColors.Ivory,
                            focusedBorderColor = SulukColors.Gold, unfocusedBorderColor = SulukColors.Gold.copy(alpha = 0.4f), cursorColor = SulukColors.Gold,
                        ),
                    )
                    TextButton(
                        enabled = question.isNotBlank(),
                        onClick = {
                            val q = MurshidQuestion(System.currentTimeMillis(), question.trim(), LocalDate.now().toEpochDay())
                            c.murshid.update { it.copy(questions = listOf(q) + it.questions) }
                            question = ""
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) { Text("Илова кардан", color = if (question.isNotBlank()) SulukColors.Gold else SulukColors.Muted) }
                }
            }
            items(store.questions, key = { it.id }) { q ->
                GoldCard(padding = 10.dp, onClick = { answering = q }) {
                    Row(verticalAlignment = Alignment.Top) {
                        Checkbox(
                            checked = q.done,
                            onCheckedChange = { on -> c.murshid.update { s -> s.copy(questions = s.questions.map { if (it.id == q.id) it.copy(done = on) else it }) } },
                            colors = CheckboxDefaults.colors(checkedColor = SulukColors.Gold, uncheckedColor = SulukColors.Gold, checkmarkColor = SulukColors.EmeraldNight),
                        )
                        Column(Modifier.weight(1f).padding(top = 12.dp)) {
                            Text(
                                q.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (q.done) SulukColors.Muted else SulukColors.Ivory,
                                textDecoration = if (q.done && q.answer.isBlank()) TextDecoration.LineThrough else null,
                            )
                            if (q.answer.isNotBlank()) Text("Ҷавоби муршид: ${q.answer}", style = MaterialTheme.typography.bodyMedium, color = SulukColors.GoldLight, modifier = Modifier.padding(top = 4.dp))
                            Text(ago(q.day), style = MaterialTheme.typography.labelSmall, color = SulukColors.Muted, modifier = Modifier.padding(top = 2.dp))
                        }
                        IconButton(onClick = { c.murshid.update { s -> s.copy(questions = s.questions.filter { it.id != q.id }) } }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Нест кардан", tint = SulukColors.Muted)
                        }
                    }
                }
            }
            item(key = "adab") {
                GoldCard {
                    Text("Адаби дидор", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Бо таҳорат ва нияти холис равед. Саломро аввал диҳед, саволро кӯтоҳ пурсед ва ҷавобро то охир гӯш кунед. Аҳволи сабақро бе кам ва бе зиёд гӯед. Чизеро, ки муршид фармуд, ҳамон рӯз ин ҷо нависед.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SulukColors.Ivory,
                    )
                }
            }
        }
    }

    ask?.let { l ->
        ReceiveLessonDialog(l, 0, { ask = null }) {
            ask = null
            scope.launch { c.receiveLesson(tariqa, l.number) }
        }
    }
    answering?.let { q ->
        var text by remember(q.id) { mutableStateOf(q.answer) }
        AlertDialog(
            onDismissRequest = { answering = null },
            title = { Text("Ҷавоби муршид", color = SulukColors.GoldLight) },
            text = {
                Column {
                    Text(q.text, color = SulukColors.Ivory)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = text, onValueChange = { text = it }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    c.murshid.update { s -> s.copy(questions = s.questions.map { if (it.id == q.id) it.copy(answer = text.trim(), done = it.done || text.isNotBlank()) else it }) }
                    answering = null
                }) { Text("Сабт", color = SulukColors.Gold) }
            },
            dismissButton = { TextButton(onClick = { answering = null }) { Text("Бекор", color = SulukColors.Muted) } },
            containerColor = SulukColors.Emerald,
        )
    }
}

/** «То сабақи … гирифтаам»: puts the whole path right in one step, forwards or backwards. */
@Composable
private fun UpToCard(c: AppContainer, tariqa: Tariqa, now: Int, size: Int) {
    val scope = rememberCoroutineScope()
    var n by remember(tariqa, now) { mutableIntStateOf(now) }
    GoldCard {
        Text("То кадом сабақ гирифтаед?", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
        Text("Агар рақам дуруст набошад, онро ин ҷо ислоҳ кунед. Шумораи зикрҳо гум намешавад.", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { n = (n - 1).coerceAtLeast(1) }) { Icon(Icons.Filled.Remove, contentDescription = "Кам", tint = SulukColors.Gold) }
            Text("$n", style = MaterialTheme.typography.headlineMedium, color = SulukColors.Ivory, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(72.dp))
            IconButton(onClick = { n = (n + 1).coerceAtMost(size) }) { Icon(Icons.Filled.Add, contentDescription = "Зиёд", tint = SulukColors.Gold) }
            Spacer(Modifier.width(12.dp))
            Button(
                enabled = n != now,
                onClick = { scope.launch { if (n > now) c.receiveLesson(tariqa, n) else c.closeLesson(tariqa, n + 1) } },
                colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Сабт")
            }
        }
    }
}
