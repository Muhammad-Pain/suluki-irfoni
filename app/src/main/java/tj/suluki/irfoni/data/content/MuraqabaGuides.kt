package tj.suluki.irfoni.data.content

/**
 * One moment of a guided muraqaba. [seconds] is its length; when [calm] is above zero the moment is the quiet part and
 * takes a share of the time that is left, so that the same guide fits 5 or 30 minutes.
 */
data class GuideStep(val text: String, val seconds: Int = 14, val arabic: String = "", val source: String = "", val calm: Int = 0, val breath: Boolean = false)

data class MuraqabaGuide(val id: String, val title: String, val subtitle: String, val scene: String, val track: String, val steps: List<GuideStep>, val sleep: Boolean = false) {
    /** Lengths of the steps in ms for a session of [minutes]. */
    fun timing(minutes: Int): List<Long> {
        val fixed = steps.filter { it.calm == 0 }.sumOf { it.seconds }
        val shares = steps.sumOf { it.calm }.coerceAtLeast(1)
        val rest = (minutes * 60 - fixed).coerceAtLeast(shares * 20)
        return steps.map { s -> if (s.calm == 0) s.seconds * 1000L else rest * 1000L * s.calm / shares }
    }
}

val MuraqabaGuides = listOf(
    MuraqabaGuide(
        "orom", "Ором шудан", "Нафас ва дил ором мешаванд. Барои оғоз беҳтарин", "BAHR", "bahr",
        listOf(
            GuideStep("Рост ва озод нишинед. Агар тавонед, рӯ ба қибла ва бо таҳорат.", 12),
            GuideStep("Чашмҳоро пӯшед ё ба доира нигаред. Китфҳо, рӯй ва дастҳоро нарм кунед.", 12),
            GuideStep("Доира калон мешавад — нафас мегиред. Хурд мешавад — нафас мебароред.", 32, breath = true),
            GuideStep("Фикрҳо меоянд ва мераванд. Бо онҳо ҷанг накунед, танҳо ба нафас баргардед.", 16, breath = true),
            GuideStep("Акнун бо ҳар нафас дар дил оҳиста гӯед: «Аллоҳ».", 14, arabic = "اللّٰهُ", breath = true),
            GuideStep("Аллоҳ… Аллоҳ…", calm = 3, breath = true),
            GuideStep("«Бидонед, ки бо ёди Аллоҳ дилҳо ором мегиранд».", 18, arabic = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", source = "Раъд, 28"),
            GuideStep("Аллоҳ… Аллоҳ…", calm = 2, breath = true),
            GuideStep("Як нафаси амиқ гиред ва оҳиста чашм кушоед.", 12, breath = true),
            GuideStep("Алҳамдулиллоҳ. Ин оромиро бо худ ба кори рӯз баред.", 12),
        ),
    ),
    MuraqabaGuide(
        "huzur", "Ҳузури дил", "Вуқуфи қалбӣ — роҳи Хоҷагони Нақшбандӣ", "SHAB", "sahar",
        listOf(
            GuideStep("Се бор истиғфор гӯед. Баъд дар дил ният кунед:", 14),
            GuideStep("«Илоҳӣ, мақсудам Туӣ ва матлубам ризои Туст».", 16, arabic = "إِلٰهِي أَنْتَ مَقْصُودِي وَرِضَاكَ مَطْلُوبِي", source = "ибораи машоихи Нақшбандия"),
            GuideStep("Лабҳоро пӯшед, забонро ба ком расонед. Бигзор нафас ба роҳи худаш равад.", 14),
            GuideStep("Диққатро ба дил фароред — ду ангушт поёнтар аз синаи чап.", 14),
            GuideStep("Гӯё дил худаш мегӯяд: «Аллоҳ, Аллоҳ». Шумо танҳо гӯш мекунед.", 16, arabic = "اللّٰهُ"),
            GuideStep("Диққат дар дил…", calm = 3),
            GuideStep("Агар дил ба ҷое рафт, бе ғам баргардед. Ҳамин бозгаштан худаш зикр аст.", 14),
            GuideStep("Диққат дар дил…", calm = 3),
            GuideStep("«Ва Парвардигоратро дар дили хеш бо зорӣ ва тарс ёд кун».", 18, arabic = "وَاذْكُرْ رَبَّكَ فِي نَفْسِكَ تَضَرُّعًا وَخِيفَةً", source = "Аъроф, 205"),
            GuideStep("Диққат дар дил…", calm = 2),
            GuideStep("Салавот гӯед ва оҳиста бархезед. Дил дар кор ҳам метавонад бо Ӯ бошад.", 14),
        ),
    ),
    MuraqabaGuide(
        "maiyat", "Ӯ ҳамроҳи шумост", "Муроқибаи маъият: дар назди Аллоҳ нишастан", "BIYOBON", "sahro",
        listOf(
            GuideStep("Ором нишинед ва як нафаси амиқ гиред.", 12, breath = true),
            GuideStep("«Ва ҳар ҷо, ки бошед, Ӯ ҳамроҳи шумост».", 18, arabic = "وَهُوَ مَعَكُمْ أَيْنَ مَا كُنْتُمْ", source = "Ҳадид, 4"),
            GuideStep("Ин маъноро дар дил нигоҳ доред: Ӯ маро мебинад, мешунавад ва медонад.", 14),
            GuideStep("Ӯ ҳамроҳи шумост…", calm = 3),
            GuideStep("Чӣ гуна будани онро тасаввур накунед: «Ҳеҷ чиз монанди Ӯ нест».", 18, arabic = "لَيْسَ كَمِثْلِهِ شَيْءٌ", source = "Шӯро, 11"),
            GuideStep("Ӯ ҳамроҳи шумост…", calm = 3),
            GuideStep("Эҳсон ин аст, ки Аллоҳро чунон ибодат кунӣ, гӯё Ӯро мебинӣ. Агар ту Ӯро намебинӣ, Ӯ туро мебинад.", 20, source = "Бухорӣ, 50; Муслим, 8"),
            GuideStep("Ӯ маро мебинад…", calm = 2),
            GuideStep("Бо ҳамин эҳсос бархезед ва онро ба намози навбатӣ баред.", 12),
        ),
    ),
    MuraqabaGuide(
        "shukr", "Шукр", "Неъматҳоро шумурдан: дил кушода мешавад", "POMIR", "chang",
        listOf(
            GuideStep("Ором нишинед. Ба рӯй табассуми сабук диҳед.", 10, breath = true),
            GuideStep("«Агар шукр гузоред, яқинан бар шумо меафзоям».", 18, arabic = "لَئِنْ شَكَرْتُمْ لَأَزِيدَنَّكُمْ", source = "Иброҳим, 7"),
            GuideStep("Як неъматро дар тани худ ёд кунед: чашм, даст, нафас. Барояш шукр гӯед.", 24),
            GuideStep("Як касеро ёд кунед, ки ба шумо некӣ кардааст. Дар дил ба ӯ дуо кунед.", 24),
            GuideStep("Як неъматеро ёд кунед, ки одатан фаромӯш мешавад: об, нон, амонӣ.", 24),
            GuideStep("Бо ҳар нафас: «Алҳамдулиллоҳ».", 12, arabic = "الْحَمْدُ لِلّٰهِ", breath = true),
            GuideStep("Алҳамдулиллоҳ…", calm = 4, breath = true),
            GuideStep("Шукри неъмат — онро дар роҳи хайр ба кор бурдан аст. Имрӯз як некӣ ният кунед.", 16),
        ),
    ),
    MuraqabaGuide(
        "tavba", "Истиғфор", "Бозгашт ба Аллоҳ бо дили умедвор", "SHAB", "sahar",
        listOf(
            GuideStep("Ором нишинед. Ин соат танҳо байни шумо ва Аллоҳ аст.", 12, breath = true),
            GuideStep("«Аз раҳмати Аллоҳ ноумед нашавед».", 18, arabic = "لَا تَقْنَطُوا مِنْ رَحْمَةِ اللَّهِ", source = "Зумар, 53"),
            GuideStep("Тавба се чиз аст: пушаймонӣ, бас кардан ва нияти бознагаштан. Агар ҳаққи касе бошад — онро баргардондан.", 18),
            GuideStep("Оҳиста ва бо дил: «Астағфируллоҳ».", 12, arabic = "أَسْتَغْفِرُ اللَّهَ", breath = true),
            GuideStep("Астағфируллоҳ…", calm = 4, breath = true),
            GuideStep("Умед бандед: Ӯ бахшанда ва меҳрубон аст ва бозгаштагонро дӯст медорад.", 16),
            GuideStep("Астағфируллоҳ…", calm = 2, breath = true),
            GuideStep("Салавот гӯед. Бо дили сабук бархезед.", 12),
        ),
    ),
    MuraqabaGuide(
        "khob", "Пеш аз хоб", "Рӯзро ба Аллоҳ супоридан ва ором хоб рафтан", "BAHR", "bahr", sleep = true,
        steps = listOf(
            GuideStep("Агар тавонед, бо таҳорат ва ба паҳлӯи рост хобед.", 12),
            GuideStep("«Бо номи Ту, Аллоҳумма, мемирам ва зинда мешавам».", 18, arabic = "بِاسْمِكَ اللّٰهُمَّ أَمُوتُ وَأَحْيَا", source = "Бухорӣ, 6312"),
            GuideStep("Рӯзро ба Аллоҳ супоред: ҳар чӣ шуд ва ҳар чӣ нашуд.", 16, breath = true),
            GuideStep("Оҳиста: 33 бор «Субҳоналлоҳ», 33 бор «Алҳамдулиллоҳ», 34 бор «Аллоҳу акбар».", 20, source = "Бухорӣ, 6318; Муслим, 2727"),
            GuideStep("Субҳоналлоҳ… Алҳамдулиллоҳ… Аллоҳу акбар…", calm = 3, breath = true),
            GuideStep("Чашмҳо пӯшида, нафас сабук. Дил бо «Аллоҳ» хоб меравад.", 16, arabic = "اللّٰهُ", breath = true),
            GuideStep("", calm = 3),
        ),
    ),
)

/** Words for the end of a round of the living tasbih: a light word about zikr with its source. */
data class ClosingWord(val arabic: String, val text: String, val source: String)

val ClosingWords = listOf(
    ClosingWord("مَنْ دَلَّ عَلَى خَيْرٍ فَلَهُ مِثْلُ أَجْرِ فَاعِلِهِ", "Ҳар кӣ ба кори хайр роҳнамоӣ кунад, барояш мисли савоби иҷрокунандаи он аст.", "Муслим, 1893"),
    ClosingWord("أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", "Бидонед, ки бо ёди Аллоҳ дилҳо ором мегиранд.", "Раъд, 28"),
    ClosingWord("فَاذْكُرُونِي أَذْكُرْكُمْ", "Маро ёд кунед, то шуморо ёд кунам.", "Бақара, 152"),
    ClosingWord("مَثَلُ الَّذِي يَذْكُرُ رَبَّهُ وَالَّذِي لَا يَذْكُرُ مَثَلُ الْحَيِّ وَالْمَيِّتِ", "Касе, ки Парвардигорашро ёд мекунад, ва касе, ки ёд намекунад, мисли зинда ва мурда аст.", "Бухорӣ, 6407"),
    ClosingWord("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ", "Ду калимае, ки бар забон сабук, дар мизон вазнин ва назди Раҳмон маҳбубанд.", "Бухорӣ, 6406"),
)
