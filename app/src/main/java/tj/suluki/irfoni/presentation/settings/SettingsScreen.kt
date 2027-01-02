package tj.suluki.irfoni.presentation.settings

import tj.suluki.irfoni.util.Reciters
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.clickable
import tj.suluki.irfoni.presentation.components.SpeechHint
import tj.suluki.irfoni.presentation.components.ListenBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import tj.suluki.irfoni.BuildConfig
import tj.suluki.irfoni.di.AppContainer
import tj.suluki.irfoni.domain.model.AutoSpeed
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.presentation.components.ArabicText
import tj.suluki.irfoni.presentation.components.BeadSoundPicker
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.PalettePicker
import tj.suluki.irfoni.presentation.theme.SulukPalette
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings = c.settings
    private val repo = c.settingsRepository

    fun sound(v: Boolean) = viewModelScope.launch { repo.setSound(v) }
    fun vibration(v: Boolean) = viewModelScope.launch { repo.setVibration(v) }
    fun keepOn(v: Boolean) = viewModelScope.launch { repo.setKeepScreenOn(v) }
    fun reading(v: Boolean) = viewModelScope.launch { repo.setShowReading(v) }
    fun speed(v: AutoSpeed) = viewModelScope.launch { repo.setAutoSpeed(v) }
    fun arabicScale(v: Float) = viewModelScope.launch { repo.setArabicScale(v) }
    fun resetTariqa(t: Tariqa) = viewModelScope.launch { c.progressRepository.resetTariqa(t) }
    fun testSound() = c.feedback.complete()
}

@Composable
fun SettingsScreen(nav: NavHostController) {
    val container = LocalAppContainer.current
    val vm: SettingsViewModel = viewModel { SettingsViewModel(container) }
    val s by vm.settings.collectAsStateWithLifecycle()
    var resetTarget by remember { mutableStateOf<Tariqa?>(null) }
    var hiding by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Танзимот", onBack = { nav.popBackStack() })
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val extra by container.extra.state.collectAsStateWithLifecycle()
            PalettePicker(SulukPalette.from(extra.palette)) { p -> container.extra.update { it.copy(palette = p.name) } }

            SectionTitle("Садо ва ларзиш")
            GoldCard {
                ToggleRow("Садои тасбеҳ", "Садои нарми дона ва оҳанги ороми анҷоми зикр (офлайн)", s.soundEnabled, { vm.sound(it) })
                ToggleRow("Ларзиш (вибратсия)", "Ҳангоми ҳар зикр ва анҷоми ҳадаф", s.vibrationEnabled, { vm.vibration(it) })
                ToggleRow("Экранро равшан нигоҳ доштан", "Дар вақти зикр ва муроқиба", s.keepScreenOn, { vm.keepOn(it) })
                TextButton(onClick = { vm.testSound() }) { Text("Шунидани оҳанги анҷом", color = SulukColors.Gold) }
                BeadSoundPicker()
            }

            SectionTitle("Зикри худкор (муроқиба)")
            GoldCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutoSpeed.entries.forEach { sp ->
                        FilterChip(
                            selected = s.autoSpeed == sp,
                            onClick = { vm.speed(sp) },
                            label = { Text("${sp.title} · ${sp.intervalMs / 100 / 10.0} с") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SulukColors.Emerald,
                                labelColor = SulukColors.Muted,
                                selectedContainerColor = SulukColors.Gold,
                                selectedLabelColor = SulukColors.EmeraldNight,
                            ),
                        )
                    }
                }
            }

            SectionTitle("Матни арабӣ")
            GoldCard {
                ArabicText("لَا إِلٰهَ إِلَّا اللّٰهُ", scale = s.arabicScale, size = 26f)
                Slider(
                    value = s.arabicScale,
                    onValueChange = { vm.arabicScale(it) },
                    valueRange = 0.8f..1.6f,
                    colors = SliderDefaults.colors(thumbColor = SulukColors.Gold, activeTrackColor = SulukColors.Gold),
                )
                ToggleRow("Талаффуз бо ҳуруфи тоҷикӣ", "Зери матни арабӣ хониши он нишон дода шавад", s.showReading, { vm.reading(it) })
            }

            SectionTitle("Талаффузи арабӣ (овоз)")
            SpeechSettings()

            SectionTitle("Пешрафт")
            GoldCard {
                Text(
                    "Ҳолати ибтидоӣ: ҳамаи тариқатҳо аз сабақи 1. " +
                        "Бо барқарор кардан пешрафти силсила ба ҳамин ҳолат бармегардад.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
                Spacer(Modifier.height(8.dp))
                Tariqa.entries.forEach { t ->
                    OutlinedButton(onClick = { resetTarget = t }, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text("Барқарор кардани «${t.title}»", color = SulukColors.GoldLight)
                    }
                }
            }

            BackupSection()

            SectionTitle("Дари пинҳонӣ")
            GoldCard {
                Text(
                    "Барнома боз танҳо «Тасбеҳи зинда»-ро нишон медиҳад. Зикрҳо ва сабақҳо гум намешаванд. " +
                        "Барои кушодан ситораи кунҷи болоро 21 бор пахш кунед ва ID-и телефонро нависед.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
                TextButton(onClick = { hiding = true }) { Text("Пинҳон кардани «Сулуки Ирфонӣ»", color = SulukColors.Gold) }
            }

            SectionTitle("Дар бораи барнома")
            GoldCard {
                Text("Сулуки Ирфонӣ · нусхаи ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                Text(
                    "Барномаи 100% офлайн. Манбаъ: «Ҷалол-ул-қулуб» — вазоифи сулук ва тартиби Хатми Хоҷагон. " +
                        "Ҳамаи маълумот танҳо дар телефони шумо нигоҳ дошта мешавад.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SulukColors.Muted,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (hiding) {
        AlertDialog(
            onDismissRequest = { hiding = false },
            title = { Text("«Сулуки Ирфонӣ» пинҳон шавад?") },
            text = { Text("Барои боз кушодан ситораи кунҷи болоро 21 бор пахш кунед.") },
            confirmButton = {
                TextButton(onClick = {
                    hiding = false
                    container.gate.hide()
                }) { Text("Пинҳон", color = SulukColors.Gold) }
            },
            dismissButton = { TextButton(onClick = { hiding = false }) { Text("Бекор") } },
            containerColor = SulukColors.Emerald,
        )
    }

    resetTarget?.let { t ->
        AlertDialog(
            onDismissRequest = { resetTarget = null },
            title = { Text("Барқарор кардани «${t.title}»?") },
            text = { Text("Ҳамаи шумориш ва сабақҳои кушодаи ин силсила ба ҳолати ибтидоӣ бармегарданд.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.resetTariqa(t)
                    resetTarget = null
                }) { Text("Барқарор", color = SulukColors.Ruby) }
            },
            dismissButton = { TextButton(onClick = { resetTarget = null }) { Text("Бекор") } },
            containerColor = SulukColors.Emerald,
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = SulukColors.Ivory)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SulukColors.EmeraldNight,
                checkedTrackColor = SulukColors.Gold,
            ),
        )
    }
}

@Composable
private fun BackupSection() {
    val c = LocalAppContainer.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var audioBytes by remember { mutableStateOf(c.quranAudio.downloadedBytes()) }
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) scope.launch {
            message = c.backup.export(uri).fold({ "Нусха сохта шуд: $it сатр нигоҳ дошта шуд." }, { "Хато: ${it.message}" })
        }
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) scope.launch {
            message = c.backup.restore(uri).fold(
                { "Барқарор шуд: $it сатр. Барои пурра татбиқ шудан барномаро баставу аз нав кушоед." },
                { "Хато: ${it.message}" },
            )
        }
    }
    SectionTitle("Нусхаи эҳтиётӣ")
    GoldCard {
        Text(
            "Пешрафти сабақҳо, вирдҳо, дафтар, хатмҳо ва интихобшудаҳоро ба як файл нигоҳ доред. Пеш аз нав кардан ё насб кардани барнома дар телефони дигар нусха гиред ва баъд барқарор кунед.",
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Muted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { exportLauncher.launch("suluki-irfoni-${java.time.LocalDate.now()}.json") }) { Text("Нусха гирифтан", color = SulukColors.Gold) }
            TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text("Барқарор кардан", color = SulukColors.Gold) }
        }
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SulukColors.GoldLight) }
    }
    SectionTitle("Аудиои Қуръон")
    GoldCard {
        Text("Боргиришуда: ${"%.1f".format(audioBytes / 1048576.0)} МБ", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
        Text("Интернет танҳо барои шунидан ва боргирии аудиои Қуръон истифода мешавад; дигар ҳама бахшҳо пурра офлайнанд.", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
        TextButton(onClick = { c.quranAudio.deleteAll(); audioBytes = 0L }) { Text("Тоза кардани аудио", color = SulukColors.Ruby) }
    }
}

@Composable
private fun SpeechSettings() {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val status by c.speaker.status.collectAsStateWithLifecycle()
    var voicesTick by remember { mutableStateOf(0) }
    val voices = remember(status, voicesTick) { c.speaker.arabicVoices() }
    LaunchedEffect(Unit) { c.speaker.prepare() }
    GoldCard {
        Text("Қорӣ", style = MaterialTheme.typography.titleSmall, color = SulukColors.GoldLight)
        Text(
            "Калимаҳо, номҳои Аллоҳ, зикрҳо ва оятҳо — бо овози қорӣ. Кадом қорӣ оятҳоро дар дарсҳо, дуоҳо ва намоз хонад:",
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Muted,
        )
        Reciters.forEach { r ->
            ChoiceRow(r.name, extra.learnReciter == r.id) { c.extra.update { it.copy(learnReciter = r.id) } }
        }
        Spacer(Modifier.height(10.dp))
        Text("Овози телефон (барои ҳарфҳо ва дуоҳо)", style = MaterialTheme.typography.titleSmall, color = SulukColors.GoldLight)
        Text(
            "Ҳарфу ҳиҷоҳо ва дуоҳое, ки дар Қуръон нестанд, бо овози арабии телефон хонда мешаванд. Агар овоз нафорад, дигарашро интихоб кунед.",
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Muted,
        )
        if (voices.isNotEmpty()) {
            ChoiceRow("Худкор (беҳтарин)", extra.ttsVoice.isEmpty()) {
                c.extra.update { it.copy(ttsVoice = "") }
                c.speaker.preferredVoice = ""
            }
            voices.forEachIndexed { i, v ->
                val label = "Овози ${i + 1}" + (if (v.isNetworkConnectionRequired) " · интернетӣ" else "") +
                    " · " + v.locale.displayCountry.ifBlank { v.locale.toLanguageTag() }
                ChoiceRow(label, extra.ttsVoice == v.name) {
                    c.extra.update { it.copy(ttsVoice = v.name) }
                    c.speaker.preferredVoice = v.name
                    c.speaker.speak("بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ", "voice_try", extra.speechRate)
                }
            }
        } else {
            TextButton(onClick = { voicesTick++ }) { Text("Овозҳоро ёфтан", color = SulukColors.Gold) }
        }
        Spacer(Modifier.height(8.dp))
        Text("Суръат: ${"%.2f".format(extra.speechRate)}×", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
        Slider(
            value = extra.speechRate,
            onValueChange = { v -> c.extra.update { it.copy(speechRate = v) } },
            valueRange = 0.4f..1.2f,
            colors = SliderDefaults.colors(thumbColor = SulukColors.Gold, activeTrackColor = SulukColors.Gold),
        )
        ListenBar("سُبْحَانَ اللّٰهِ وَبِحَمْدِهِ، سُبْحَانَ اللّٰهِ الْعَظِيمِ", "z_subhan_azim")
        SpeechHint()
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = SulukColors.Gold, unselectedColor = SulukColors.GoldDim),
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
    }
}
