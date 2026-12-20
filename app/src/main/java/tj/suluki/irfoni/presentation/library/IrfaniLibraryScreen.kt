package tj.suluki.irfoni.presentation.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.theme.SulukColors

private data class IrfaniResource(
    val title: String,
    val category: String,
    val summary: String,
    val sourceName: String,
    val url: String,
    val note: String,
)

private val resources = listOf(
    IrfaniResource(
        title = "Ҳикояҳо аз зиндагии Шоҳ Нақшбанд",
        category = "Ҳикояҳои машоих",
        summary = "Маҷмӯаи ривоятҳо дар бораи Баҳоуддин Нақшбанд ва аҳволи ӯ. Дар ин бахш ба одоби мурид, хидмат, фурӯтанӣ ва пайравӣ аз шариат таваҷҷуҳ мешавад.",
        sourceName = "Miracles of Shah Naqshband — Mawlana Shaykh Hisham Kabbani",
        url = "https://legacy.nurmuhammad.com/NaqshbandiSecrets/miraclesofshahnaqshband.htm",
        note = "Инҳо ривоятҳои овардашуда дар манбаи мазкуранд; ҳар нақлро ҳамчун далели қатъии таърихӣ қабул накунед.",
    ),
    IrfaniResource(
        title = "Зиндагинома ва мақоми Баҳоуддин Нақшбанд",
        category = "Таърихи тариқат",
        summary = "Шиносоӣ бо яке аз шахсиятҳои марказии силсилаи Нақшбандия, замон, мерос ва таъсири ӯ ба роҳи тарбияи рӯҳонӣ.",
        sourceName = "Muhammadan Way — Biography of Shah Baha’uddin Naqshband",
        url = "https://nurmuhammad.com/muhammad-bahauddin-shah-naqshband-qaddasa-l-lahu-sirrah/",
        note = "Барои омӯзиши таърих, санаҳо ва нисбатҳоро бо манбаъҳои мустақили таърихӣ муқоиса кунед.",
    ),
    IrfaniResource(
        title = "Авроди ҳаррӯзаи Нақшбандия барои шурӯъкунандагон",
        category = "Амалиёти рӯзона",
        summary = "Маводи роҳнамо барои шиносоӣ бо авроди рӯзона ва тартиби зикр дар анъанаи Нақшбандия. Дар барнома онро ҳамчун маводи омӯзишӣ меорем, на фармони ҳатмӣ барои ҳамаи муридон.",
        sourceName = "Beginner’s Guided Naqshbandi Awrad",
        url = "https://nurmuhammad.com/naqshbandi-awrad/",
        note = "Миқдор ва тартиби вирдро бо дастури муршиди худ мувофиқа кунед; тартибҳо байни шохаҳо фарқ карда метавонанд.",
    ),
    IrfaniResource(
        title = "Ҳафт марҳилаи нафс",
        category = "Тарбияи нафс",
        summary = "Муқаддима ба истилоҳи марҳилаҳои нафс ва зарурати худназоратӣ, тавба, сабр ва ахлоқи нек. Истилоҳот ва шарҳҳо метавонанд дар мактабҳои ирфонӣ фарқ кунанд.",
        sourceName = "Bayan: 7 Levels of Nafs — Muhammadan Way",
        url = "https://nurmuhammad.com/%F0%9F%98%AD-insha-allah-this-bayan-change-your-life-must-watch-%E1%B4%B4%E1%B4%B0-7-levels-of-nafs-ego-knowledge/",
        note = "Ин шарҳи як силсилаи таълимӣ аст; онро ба ҷойи таълимоти муътамади ақида ё фиқҳ истифода накунед.",
    ),
    IrfaniResource(
        title = "Архиви воқеияти Нақшбандия — 92 мақола",
        category = "Ҳикояҳои машоих",
        summary = "Феҳристи мақолаҳо дар бораи таълимот, одоб, машоих ва масъалаҳои роҳи Нақшбандия. Ин саҳифа барои ёфтани ҳикояҳо ва мавзӯъҳои иловагӣ истифода мешавад.",
        sourceName = "Naqshbandi Realities — Article Archive",
        url = "https://nurmuhammad.com/category/naqshbandi-realities/",
        note = "Мақолаҳо аз дидгоҳи муаллифону омӯзгорони ҳамин марказ пешниҳод шудаанд; барои масъалаҳои баҳсӣ манбаъҳои дигарро низ муқоиса кунед.",
    ),
    IrfaniResource(
        title = "Одоби мурид бо муршид ва ҳамроҳон",
        category = "Одоби сулук",
        summary = "Шарҳи тоҷикӣ дар бораи одоби муносибат бо Аллоҳ, Паёмбар ﷺ, устод ва мардум. Дар манбаъ таъкид мешавад, ки одоб бояд бо риояи шариат ва ахлоқи нек ҳамроҳ бошад.",
        sourceName = "Mawlana Muhammad Baha’uddin Shah Naqshband — On Proper Manners with One’s Sheikh",
        url = "https://nurmuhammad.com/muhammad-bahauddin-shah-naqshband-qaddasa-l-lahu-sirrah/",
        note = "Ин матн нақлҳои манбаъро дар бар мегирад; суханони нисбатдодашударо бо нусхаҳои таърихии мустақил санҷидан лозим аст.",
    ),
    IrfaniResource(
        title = "Мӯъҷизаҳо ва ривоятҳо дар бораи Шоҳ Нақшбанд",
        category = "Ҳикояҳои машоих",
        summary = "Маҷмӯаи ҳикояҳое, ки дар муҳити Нақшбандия дар бораи Шоҳ Нақшбанд нақл шудаанд. Барои омӯзиш, ҳикояро аз маълумоти таърихии санҷидашуда ҷудо нигоҳ доред.",
        sourceName = "Miracles of Mawlana Shah Naqshband — Nur Muhammad Realities",
        url = "https://nurmuhammad.com/miracles-of-mawlana-shah-naqshband/",
        note = "Инҳо ривоятҳои ирфонӣ дар манбаи мазкур мебошанд; на ҳамаи ҷузъиёти кароматҳо бо усули таърихнигорӣ тасдиқ шудаанд.",
    ),
    IrfaniResource(
        title = "Авроди Нақшбандия — матни русӣ",
        category = "Амалиёти рӯзона",
        summary = "Нусхаи русии тартиби авроди рӯзона, ки барои пайравони роҳи Нақшбандия нашр шудааст. Ин ҷо танҳо шиносоӣ бо манбаъ дода мешавад; миқдорҳоро бе роҳнамоии устод ба худ таъйин накунед.",
        sourceName = "Накшбандийский ежедневный аврад — Nur Muhammad Realities",
        url = "https://nurmuhammad.com/naqshbandi-awrad-russian/",
        note = "Ин вирд ба анъанаи муайяни Нақшбандия тааллуқ дорад ва барои ҳамаи мусулмонон ё ҳамаи шохаҳои тариқат ҳукми умумӣ нест.",
    ),
    IrfaniResource(
        title = "Роҳнамои аврод барои шурӯъкунандагон",
        category = "Амалиёти рӯзона",
        summary = "Саҳифаи роҳнамо барои шиносоӣ бо авроди ибтидоӣ ва маводи ҳамроҳи он. Барнома мазмуни онро ба тоҷикӣ шарҳ медиҳад, вале матни аслиро аз худ намекунад.",
        sourceName = "Beginner’s Guided Naqshbandi Awrad — Sufi Meditation Center",
        url = "https://nurmuhammad.com/beginners-guided-naqshbandi-awrad-sufi-meditation-center/",
        note = "Пеш аз иҷрои амалҳои махсус, тартиб ва миқдорро бо муршиди худ санҷед.",
    ),
    IrfaniResource(
        title = "Чор дараҷаи муршид",
        category = "Таърихи тариқат",
        summary = "Муқаддима ба истилоҳҳои муршиди табаррук, тазкия, тасфия ва тарбия, ки дар ин манбаи Нақшбандия шарҳ дода шудаанд.",
        sourceName = "What is a Naqshbandi Murshid? — Shaykh Hisham Kabbani",
        url = "https://legacy.nurmuhammad.com/Dwnlds/Bahasa/ApaituMurshidNaqsybandi.pdf",
        note = "Ин таснифоти пешниҳодшудаи муаллиф аст; онро ба ҳамаи силсилаҳо нисбат надиҳед.",
    ),
    IrfaniResource(
        title = "Ҳикояи Юсуф (а) ва ҳифзи неъмати ботинӣ",
        category = "Ҳикояҳои ибратомӯз",
        summary = "Дар шарҳи ин мавод ба қиссаи ҳазрати Юсуф (а) ва насиҳати падари ӯ Яъқуб (а) ишора мешавад: ҳар неъмату орзуи нозукро ба ҳар кас набояд беандеша бозгӯ кард. Аз қисса эҳтиёт, ҳикмат ва дурӣ аз ҳасадро меомӯзанд.",
        sourceName = "Don’t Display Your Path to Jealousy — Muhammadan Way / ShaykhTalks #22",
        url = "https://nurmuhammad.com/dont-display-your-path-to-jealousy-sufi-meditation-center-shayktalks-22/",
        note = "Ин шарҳи омӯзишии маводи сомона аст. Қиссаи ҳазрати Юсуф (а) дар Қуръон, сураи Юсуф, омадааст; матни Қуръон манбаи аслӣ мебошад.",
    ),
    IrfaniResource(
        title = "Подшоҳ ва устоди рӯҳонӣ — дарси зидди такаббур",
        category = "Ҳикояҳои ибратомӯз",
        summary = "Қиссаи ирфонӣ бо мавзӯи такаббур ва фурӯтанӣ. Саҳифаи аслӣ онро ҳамчун масали суфӣ дар бораи подшоҳ ва устоди рӯҳонӣ муаррифӣ мекунад; барои шунидани тамоми воқеа ба манбаи аслӣ гузаред.",
        sourceName = "The King & the Spiritual Master — Sufi Parable on Arrogance",
        url = "https://nurmuhammad.com/the-king-the-spiritual-master-sufi-parable-on-arrogance-sufi-meditation-center/",
        note = "Ин мавод масали таълимӣ аст; онро ҳамчун ҳодисаи таърихии собитшуда муаррифӣ намекунем.",
    ),
    IrfaniResource(
        title = "Ҳикояи ҳаким, тоҷир ва маймун",
        category = "Ҳикояҳои ибратомӯз",
        summary = "Маводи қиссавии Muhammadan Way бо унвони «Ҳаким, тоҷир ва маймун». Саҳифа онро ҳамчун қиссаи видеоӣ пешниҳод мекунад; ҷузъиёти воқеа ва натиҷаи он дар худи видео оварда шудаанд.",
        sourceName = "Story of the Wiseman, the Merchant & the Monkey — Sufi Meditation Center E136",
        url = "https://nurmuhammad.com/story-of-the-wiseman-the-merchant-the-monkey-sufi-meditation-center-e136/",
        note = "Барои нигоҳ доштани маънои аслӣ, хулосаи воқеа аз рӯи унвон сохта нашудааст; видеои аслиро бинед.",
    ),
    IrfaniResource(
        title = "Мӯрча ва оташ — қисса дар бораи далерӣ",
        category = "Ҳикояҳои ибратомӯз",
        summary = "Қиссаи видеоӣ бо даъвати «Далер бош» ва рамзи мӯрчаю оташ. Мавод барои андеша дар бораи нияти нек ва саҳми хурд дар роҳи ҳақ пешниҳод шудааст.",
        sourceName = "Be Fearless — Story of the Ant & the Fire, Sufi Meditation Center E110",
        url = "https://nurmuhammad.com/be-fearless-story-of-the-ant-the-fire-sufi-meditation-center-e110/",
        note = "Ин шарҳи кӯтоҳи мавзӯи видео аст; барои шунидани нақли пурра ба саҳифаи аслӣ гузаред.",
    ),
    IrfaniResource(
        title = "Паҳлавон ва се мурид",
        category = "Ҳикояҳои ибратомӯз",
        summary = "Қиссаи видеоӣ аз силсилаи Divine Love Hub E Rasul бо унвони «Паҳлавон ва се мурид». Дар китобхона ҳамчун маводи ҳикоявии ирфонӣ сабт шудааст; мазмуни пурра дар видео ҷой дорад.",
        sourceName = "The Wrestler + the 3 Mureeds — Sufi Meditation Center E106",
        url = "https://nurmuhammad.com/category/videos-youtube/videos-divine-love-tv-show/",
        note = "Саҳифаи манбаъ феҳристи силсиларо мекушояд; унвони қисса дар он нишон дода шудааст.",
    ),
    IrfaniResource(
        title = "Тоҷир ва устоди рӯҳонӣ — озмоиши дилбастагӣ ба мол",
        category = "Ҳикояҳои ибратомӯз",
        summary = "Масали суфӣ дар бораи орзуҳои моддӣ ва роҳнамоии рӯҳонӣ. Ин маводро метавон ҳамчун баҳс дар бораи ҷойи молу манфиат дар тарбияи нафс мутолиа кард.",
        sourceName = "The Merchant & the Spiritual Master — Sufi Parable on Material Ambitions",
        url = "https://nurmuhammad.com/sitemap/",
        note = "Пайванд феҳристи расмии сомона аст; унвони қисса дар бахши Posts оварда шудааст.",
    ),
    IrfaniResource(
        title = "Меҳмонони гиромии Иброҳим (а)",
        category = "Ҳикояҳои ибратомӯз",
        summary = "Дар ривояте, ки дар китоби «What are Angels» оварда шудааст, ҳазрати Иброҳим (а) ба меҳмоннавозӣ машҳур буд. Манбаъ нақл мекунад, ки се фаришта ба назди ӯ омаданд ва муждаи фарзанд расонданд. Қисса меҳмоннавозӣ, саховат ва эътимод ба ваъдаи Худоро ба ёд меорад.",
        sourceName = "What are Angels — Shaykh Hisham Kabbani, section “Abraham’s Honored Guests”",
        url = "https://nurmuhammad.com/what-are-angels/",
        note = "Ин қисса аз матни ирфонии сомона хулоса шудааст; онро ҳамчун матни мустақили Қуръон ё ҳадиси саҳеҳ муаррифӣ намекунем.",
    ),
    IrfaniResource(
        title = "Юнус (а) ва наҳанги раҳмат",
        category = "Ҳикояҳои ибратомӯз",
        summary = "Манбаъ қисса мекунад, ки Юнус (а) дар шиками наҳанг қарор гирифт ва дар он ҳолат ба дуо ва тавба рӯ овард. Дар ривояти ҳамин мақола фаришта ӯро ба сабр, фурӯ нишондани хашм ва ба мардум нафъ расондан панд медиҳад. Қисса ба ояти 21:87–88-и Қуръон низ ишора мекунад.",
        sourceName = "What are Angels — Shaykh Hisham Kabbani, section “Jonah’s Angelic Whale”",
        url = "https://nurmuhammad.com/what-are-angels/",
        note = "Қиссаи Юнус (а) дар Қуръон омадааст; ҷузъиёти иловагии фаришта аз ривояти ҳамин мақола аст ва бояд аз матни Қуръон ҷудо хонда шавад.",
    ),
    IrfaniResource(
        title = "Фарзандони Одам (а) ва ёди бозгашт",
        category = "Ҳикояҳои ибратомӯз",
        summary = "Дар як ривояти овардашуда дар «What are Angels», Одам (а) пеш аз вафот аз меваи биҳишт ёд мекунад. Фарзандонаш барои ёфтани он мераванд ва фариштагон бо кафан ва оби пок ба пешвози онҳо меоянд. Маънии ахлоқии қисса — ёди бозгашт ба назди Худо ва омодагӣ бо имон ва амал аст.",
        sourceName = "What are Angels — Shaykh Hisham Kabbani",
        url = "https://nurmuhammad.com/what-are-angels/",
        note = "Ин нақл аз матни ирфонии сомона аст, на ояти Қуръон ё ҳадиси саҳеҳ. Онро ҳамчун ривоят мутолиа кунед.",
    ),
    IrfaniResource(
        title = "Латоифи қалб",
        category = "Илмҳои ботин",
        summary = "Шиносоӣ бо истилоҳоти қалб, сирр, хафӣ ва ахфо дар баъзе мактабҳои тасаввуф. Маъно ва тартиби латоиф дар силсилаҳои гуногун яксон нест.",
        sourceName = "Levels of the Heart — Lataif al Qalb",
        url = "https://nurmuhammad.com/unveiling-of-the-heart/",
        note = "Ин таснифот ба роҳи Нақшбандия дар ин манбаъ нисбат дода шудааст; онро назари ягонаи ҳамаи тариқатҳо надонед.",
    ),
)

@Composable
fun IrfaniLibraryScreen(nav: NavHostController) {
    val uriHandler = LocalUriHandler.current
    var selectedCategory by remember { mutableStateOf("Ҳама") }
    val categories = listOf("Ҳама", "Ҳикояҳои ибратомӯз", "Ҳикояҳои машоих", "Таърихи тариқат", "Амалиёти рӯзона", "Тарбияи нафс", "Илмҳои ботин", "Одоби сулук")
    val visible = if (selectedCategory == "Ҳама") resources else resources.filter { it.category == selectedCategory }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Китобхона ва ҳикояҳои ирфонӣ", onBack = { nav.popBackStack() })
        Text(
            "Маводи интихобшуда аз сомонаи Muhammadan Way. Шарҳи тоҷикӣ мустақилона таҳия шудааст; барои матни аслӣ ба манбаъ гузаред.",
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Muted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        OutlinedButton(
            onClick = { uriHandler.openUri("https://www.youtube.com/@nurmir") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            Text("Канали расмии Muhammadan Way")
        }
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(categories) { category ->
                if (selectedCategory == category) {
                    Button(onClick = { selectedCategory = category }) { Text(category) }
                } else {
                    OutlinedButton(onClick = { selectedCategory = category }) { Text(category) }
                }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(visible) { item ->
                var expanded by remember(item.title) { mutableStateOf(false) }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SulukColors.Emerald),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.category, style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
                        Spacer(Modifier.height(4.dp))
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.Ivory, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(item.summary, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                        if (expanded) {
                            Spacer(Modifier.height(10.dp))
                            Text("Манбаъ: ${item.sourceName}", style = MaterialTheme.typography.bodySmall, color = SulukColors.GoldLight)
                            Spacer(Modifier.height(6.dp))
                            Text(item.note, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = { uriHandler.openUri(item.url) }) {
                                androidx.compose.material3.Icon(Icons.Filled.OpenInBrowser, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Кушодани манбаи аслӣ")
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { expanded = true }) {
                                androidx.compose.material3.Icon(Icons.Filled.AutoStories, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Муфассал ва манбаъ")
                            }
                        }
                    }
                }
            }
        }
    }
}
