package tj.suluki.irfoni.data.content

import tj.suluki.irfoni.domain.model.Latifa
import tj.suluki.irfoni.domain.model.Lesson
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.practice.Act
import tj.suluki.irfoni.domain.practice.Practice
import tj.suluki.irfoni.domain.practice.PracticeStep
import tj.suluki.irfoni.domain.practice.Scene
import tj.suluki.irfoni.domain.practice.Spot
import tj.suluki.irfoni.domain.practice.Station

// Тарзи иҷрои ҳар сабақ қадам ба қадам, мувофиқи «Тарзи иҷро»-и китоби «Ҷалол-ул-қулуб».
// Аз ҳамин қадамҳо аниматсияи солик сохта мешавад.

private const val GOLD = 0xFFF2D16B
private const val JADE = 0xFF5BF0A8

private fun send(say: String, from: Spot, to: Spot, tell: String, ms: Int = 1500) = PracticeStep(Act.SEND, to, say, tell, ms, from)
private fun strike(say: String, from: Spot, to: Spot, tell: String, ms: Int = 1200) = PracticeStep(Act.STRIKE, to, say, tell, ms, from)
private fun pulse(say: String, at: Spot, tell: String, ms: Int = 1500) = PracticeStep(Act.PULSE, at, say, tell, ms)
private fun glow(at: Spot, tell: String, say: String = "", ms: Int = 2600) = PracticeStep(Act.GLOW, at, say, tell, ms)
private fun inhale(say: String, to: Spot, tell: String, ms: Int = 3200) = PracticeStep(Act.INHALE, to, say, tell, ms, Spot.NOSE)
private fun hold(at: Spot, tell: String, say: String = "", ms: Int = 2200) = PracticeStep(Act.HOLD, at, say, tell, ms)
private fun exhale(say: String, at: Spot, tell: String, ms: Int = 3200, from: Spot = Spot.QALB) = PracticeStep(Act.EXHALE, at, say, tell, ms, from)
private fun fayz(to: Spot, tell: String, say: String = "", ms: Int = 4200) = PracticeStep(Act.FAYZ, to, say, tell, ms, Spot.SKY)
private fun look(at: Spot, say: String, tell: String, ms: Int = 3200) = PracticeStep(Act.LOOK, at, say, tell, ms)
private fun scene(tell: String, say: String = "", ms: Int = 4200, at: Spot = Spot.QALB) = PracticeStep(Act.SCENE, at, say, tell, ms)
private fun rest(tell: String, say: String = "", ms: Int = 3200, at: Spot = Spot.QALB) = PracticeStep(Act.REST, at, say, tell, ms)
private fun dua(say: String, tell: String, ms: Int = 3400) = PracticeStep(Act.DUA, Spot.CHEST, say, tell, ms)
private fun read(say: String, tell: String, ms: Int = 3600, at: Spot = Spot.CHEST) = PracticeStep(Act.READ, at, say, tell, ms)
private fun fana(tell: String, say: String = "", ms: Int = 4600) = PracticeStep(Act.FANA, Spot.WHOLE, say, tell, ms)
private val close = PracticeStep(Act.CLOSE, Spot.QALB, "", "Рӯ ба қибла нишинед, чашмро пӯшед, забонро ба ком часпонед", 2400)
private fun open(tell: String, say: String = "", ms: Int = 3400) = PracticeStep(Act.OPEN, Spot.SKY, say, tell, ms)

private fun spotOf(l: Latifa?): Spot = when (l) {
    Latifa.QALB, null -> Spot.QALB
    Latifa.RUH -> Spot.RUH
    Latifa.SIRR -> Spot.SIRR
    Latifa.KHAFI -> Spot.KHAFI
    Latifa.AKHFO -> Spot.AKHFO
    Latifa.NAFS -> Spot.NAFS
    Latifa.QOLAB -> Spot.QOLAB
}

private fun hueOf(l: Latifa?): Long = when (l) {
    null -> GOLD
    Latifa.KHAFI -> 0xFFB9A8FF // нури сиёҳ: дар аниматсия бо ҳошияи бунафш нишон дода мешавад
    else -> l.color
}

/** The practice of any lesson of the four tariqas. */
fun practiceOf(lesson: Lesson): Practice = when (lesson.tariqa) {
    Tariqa.NAQSHBANDI -> if (lesson.number <= 36) naqshbandi(lesson) else high(lesson)
    Tariqa.QADIRI -> qadiri(lesson)
    Tariqa.CHISHTI -> chishti(lesson)
    Tariqa.SUHRAWARDI -> suhrawardi(lesson)
}

// ───────────────────────────── Умумӣ ─────────────────────────────

private fun istighfar(say: String) = Practice(
    listOf(
        dua("Аллоҳумма салли ъало Муҳаммад", "Аввал дуруди шариф хонед"),
        glow(Spot.QALB, "Гуноҳро ба ёд оред ва дар дил пушаймон шавед"),
        pulse(say, Spot.QALB, "Истиғфор гӯед — ҳар дона занги дилро пок мекунад", 2200),
        pulse(say, Spot.QALB, "Азм кунед, ки ба он гуноҳ барнамегардед", 2200),
        pulse(say, Spot.QALB, "Дил равшантар мешавад", 2200),
        dua("Аллоҳумма салли ъало Муҳаммад", "Дар охир боз дуруди шариф"),
    ),
    Scene.CLEANSING, hue = JADE,
)

private fun durood(first: String) = Practice(
    listOf(
        glow(Spot.QALB, "Бо муҳаббат Расулуллоҳро (с) ёд кунед"),
        send(first, Spot.QALB, Spot.SKY, "Як дуруд аз дил ба боло меравад", 2400),
        fayz(Spot.WHOLE, "Ба ивази як дуруд даҳ раҳмат фуруд меояд (Муслим 408)", "صلى الله عليه وسلم", 4400),
        rest("Донаи тасбеҳро гузаронида, боз такрор кунед"),
    ),
    Scene.DUROOD, hue = JADE,
)

// ───────────────────────────── Нақшбандия ─────────────────────────────

private fun latifaZikr(l: Latifa): Practice {
    val s = spotOf(l)
    val name = izofa(l.title.lowercase())
    if (l == Latifa.QOLAB) return Practice(
        listOf(
            close,
            fayz(s, "Ният кунед: файз ба болои сар меояд"),
            pulse("Аллоҳ", s, "Дар болои сар бе овоз «Аллоҳ» гӯед"),
            pulse("Аллоҳ", s, "Дил ҳозир, бадан ором"),
            scene("Зикр ба тамоми бадан ҷорӣ мешавад — ҳар мӯй ва ҳар узв зокир аст", "Аллоҳ", 5200, Spot.WHOLE),
            rest("Гӯш кунед: тамоми вуҷуд зикр мегӯяд", ms = 3400, at = Spot.WHOLE),
        ),
        Scene.BODY_ZIKR, hue = hueOf(l),
    )
    return Practice(
        listOf(
            close,
            fayz(s, "Ният кунед: файз ба латифаи $name шумо меояд"),
            pulse("Аллоҳ", s, "Бе овоз «Аллоҳ» гӯед — на бо забон, балки дар худи латифа"),
            pulse("Аллоҳ", s, "Бадан намеҷунбад, танҳо латифа зикр мегӯяд"),
            pulse("Аллоҳ", s, "Ҳар зарба бо ҳузури дил (вуқуфи қалбӣ)"),
            rest("Гӯш кунед: латифа худаш ба зикр ҷорӣ мешавад", ms = 3600, at = s),
        ),
        Scene.MIHRAB, hue = hueOf(l),
    )
}

private fun asl(l: Latifa, prophet: String): Practice {
    val s = spotOf(l)
    return Practice(
        listOf(
            close,
            glow(s, "Диққатро ба ${l.title.lowercase()} оред"),
            scene("Латифаро ба сӯи нури Набӣ (с) нигаронед", "ﷺ", 3600, s),
            fayz(s, "Файзе, ки ба $prophet расид, ба ${izofa(l.title.lowercase())} ман низ бирасад", ms = 5000),
            rest("Ором мунтазири файз бошед", at = s),
        ),
        Scene.NUR_NABI, hue = hueOf(l), glyph = prophet,
    )
}

private fun naqshbandi(l: Lesson): Practice = when (l.number) {
    1 -> istighfar("Астағфируллоҳ")
    2 -> Practice(
        listOf(
            inhale("Ҳуш дар дам", Spot.QALB, "1. Ҳеҷ нафасе бе ёди Ҳақ набарояд", 2800),
            look(Spot.FEET, "Назар бар қадам", "2. Чашм ба пеши по, на ба парешонӣ", 2800),
            send("Сафар дар ватан", Spot.NAVEL, Spot.CROWN, "3. Сафар дар худ: аз хулқи бад ба хулқи нек", 2800),
            glow(Spot.QALB, "4. Зоҳир бо халқ, ботин бо Ҳақ", "Хилват дар анҷуман", 2800),
            strike("Ёдкард", Spot.R_SHOULDER, Spot.QALB, "5. Зикри забон ва дил", 2200),
            dua("Бозгашт", "6. «Илоҳӣ, Анта мақсудӣ ва ризока матлубӣ»", 3000),
            hold(Spot.QALB, "7. Дилро аз хатараи бегона нигоҳ доред", "Нигоҳдошт", 2800),
            rest("8. Ҳузури доимӣ бе такаллуф", "Ёддошт", 2800),
            glow(Spot.NAFS, "9. Ҳоли худро санҷед: шукр ё истиғфор", "Вуқуфи замонӣ", 2800),
            pulse("Вуқуфи ададӣ", Spot.QALB, "10. Адади тоқ: 1 · 3 · 5 · 7 …", 2800),
            glow(Spot.QALB, "11. Дил аз Ҳақ огоҳ аст", "Вуқуфи қалбӣ", 3000),
        ),
        Scene.LAMPS,
    )
    3 -> latifaZikr(Latifa.QALB)
    4 -> latifaZikr(Latifa.RUH)
    5 -> latifaZikr(Latifa.SIRR)
    6 -> latifaZikr(Latifa.KHAFI)
    7 -> latifaZikr(Latifa.AKHFO)
    8 -> latifaZikr(Latifa.NAFS)
    9 -> latifaZikr(Latifa.QOLAB)
    10 -> Practice(
        listOf(
            hold(Spot.NAVEL, "Чашмро пӯшед ва нафасро зери ноф банд кунед"),
            send("Ло", Spot.NAVEL, Spot.CROWN, "«Ло»-ро аз ноф то толоқи сар кашед — бе овоз"),
            send("илоҳа", Spot.CROWN, Spot.R_SHOULDER, "«илоҳа»-ро ба шонаи рост оред", 1300),
            strike("иллаллоҳ", Spot.R_SHOULDER, Spot.QALB, "«иллаллоҳ»-ро сахт бар қалби санавбарӣ занед"),
            send("Ло", Spot.NAVEL, Spot.CROWN, "Боз такрор — адади тоқ: 3, 5, 7 …", 1300),
            send("илоҳа", Spot.CROWN, Spot.R_SHOULDER, "Бадан ором, овоз нест", 1100),
            strike("иллаллоҳ", Spot.R_SHOULDER, Spot.QALB, "Гармӣ аз қалб ба ҳамаи латоиф мерасад"),
            exhale("Муҳаммадур-Расулуллоҳ", Spot.MOUTH, "Нафас танг шуд — «Муҳаммадур-Расулуллоҳ» гуфта, нафас бароред"),
            dua("Илоҳӣ, Анта мақсудӣ ва ризока матлубӣ", "Дуои бозгашт"),
        ),
        Scene.MIHRAB, hue = GOLD,
    )
    11 -> Practice(
        listOf(
            close,
            scene("Ба Зоти ягонаи бемисл рӯ оред, аз ғайр рӯ гардонед", "Аҳад", 4200),
            fayz(Spot.QALB, "Файз аз Зоти бечун ба латифаи қалб меояд", ms = 5000),
            rest("Бе фикри бегона мунтазир бошед", "Қул ҳуваллоҳу Аҳад", 4000),
        ),
        Scene.UNITY, hue = GOLD,
    )
    12 -> asl(Latifa.QALB, "Одам (а)")
    13 -> asl(Latifa.RUH, "Нӯҳ ва Иброҳим (а)")
    14 -> asl(Latifa.SIRR, "Мӯсо (а)")
    15 -> asl(Latifa.KHAFI, "Исо (а)")
    16 -> asl(Latifa.AKHFO, "Муҳаммад (с)")
    17 -> Practice(
        listOf(
            close,
            scene("Ӯ бо ҳар зарраи олам ва бо шумост — бе чун ва чигуна", "Ва ҳува маъакум", 4800),
            fayz(Spot.FIVE, "Файз ба ҳар панҷ латифаи сина мерасад", "айна мо кунтум", 5000),
            rest("Ин ҳамроҳиро бе кайфият дар дил нигоҳ доред", at = Spot.FIVE),
        ),
        Scene.MAIYAT, hue = JADE,
    )
    18 -> Practice(
        listOf(
            close,
            scene("Ӯ аз раги гардан ба шумо наздиктар аст", "Ва наҳну ақрабу илайҳ", 4800, Spot.NAFS),
            fayz(Spot.NAFS, "Файз ба латифаи нафсӣ (пешонӣ) меояд", "мин ҳаблил-варид", 4600),
            glow(Spot.FIVE, "Панҷ латифаи сина низ шарик мешаванд"),
        ),
        Scene.NEAR, hue = 0xFFBFD6EA,
    )
    19 -> Practice(
        listOf(
            close,
            glow(Spot.NAFS, "Диққат ба пешонӣ, миёни ду абрӯ"),
            fayz(Spot.NAFS, "Ӯ онҳоро дӯст медорад…", "Юҳиббуҳум", 3600),
            send("ва юҳиббунаҳу", Spot.NAFS, Spot.SKY, "…ва онҳо Ӯро дӯст медоранд", 3400),
            rest("Риштаи муҳаббат соликро ба сӯи мақсуд мекашад", at = Spot.NAFS),
        ),
        Scene.THREAD, hue = 0xFFFF9DB0,
    )
    20 -> Practice(
        listOf(
            close,
            glow(Spot.NAFS, "Ба миёни ду абрӯ таваҷҷуҳ кунед"),
            scene("Худро дар доираи қавс — чун ними курси офтоб — бинед", "Юҳиббуҳум", 4800, Spot.NAFS),
            fayz(Spot.NAFS, "Файз ба латифаи нафсӣ мерасад", "ва юҳиббунаҳу", 4400),
        ),
        Scene.QAWS, hue = 0xFFFFC36B,
    )
    21 -> Practice(
        listOf(
            close,
            fayz(Spot.NAFS, "Файз аз исми «Аз-Зоҳир» ба пешонӣ меояд", "Аз-Зоҳир", 4200),
            glow(Spot.FIVE, "Панҷ латифа низ равшан мешаванд"),
            scene("Нишонаҳои Ӯ дар ҳама чиз ошкор аст", "Ҳуваз-Зоҳир", 5000, Spot.NAFS),
        ),
        Scene.ZOHIR, hue = 0xFFFFE08A,
    )
    22 -> Practice(
        listOf(
            read("Алам нашраҳ лака садрак", "Сураи «Алам нашраҳ»-ро то охир ба латоифи сина бихонед"),
            close,
            scene("Сина кушода мешавад", "Шарҳи садр", 4200, Spot.CHEST),
            fayz(Spot.CHEST, "Файз аз нури садри мубораки Набӣ (с) ба синаи шумо", "ﷺ", 5000),
        ),
        Scene.SADR, hue = JADE,
    )
    23 -> Practice(
        listOf(
            close,
            scene("Ба се унсури вуҷуд рӯ оред: бод, об, оташ", "бод · об · оташ", 4600),
            fayz(Spot.WHOLE, "Файз чун хатҳои шуъои офтоб ба ин се унсур меояд", ms = 5200),
            rest("Ин вилояти фариштагон аст — ором бошед", at = Spot.WHOLE),
        ),
        Scene.ELEMENTS, hue = 0xFFBFE8FF,
    )
    24 -> Practice(
        listOf(
            close,
            fayz(Spot.WHOLE, "Файз аз исми «Ал-Ботин» ба тамоми бадан меояд", "Ал-Ботин", 4600),
            scene("Зоҳир ва Ботин — ду болу пари парвоз", "Аз-Зоҳир · Ал-Ботин", 5200, Spot.CHEST),
            rest("Файзро дар тамоми бадан муроқиба кунед", at = Spot.WHOLE),
        ),
        Scene.WINGS, hue = 0xFFD9E6FF,
    )
    25 -> Practice(
        listOf(
            read("Тиловати Қуръон", "Дар ин мақом тиловати Қуръонро зиёд кунед"),
            close,
            fayz(Spot.AKHFO, "Файз ба унсури хок — латифаи ахфо — меояд", ms = 4600),
            scene("Хок шав, то гул бирӯяд ранг-ранг", "хоксорӣ", 5200, Spot.AKHFO),
        ),
        Scene.FLOWERS, hue = JADE,
    )
    26 -> Practice(
        listOf(
            close,
            scene("Даҳ латифа бо ҳам як мешаванд — ҳайати ваҳдонӣ", "ҳайати ваҳдонӣ", 5200, Spot.CHEST),
            fayz(Spot.WHOLE, "Файз ба тамоми ин вуҷуди ягона мерасад", "Ман ютиъир-Расул", 5000),
            rest("Ҳар чи мекунед, барои ризои Аллоҳ бошад", at = Spot.WHOLE),
        ),
        Scene.ONE_BODY, hue = GOLD,
    )
    27 -> Practice(
        listOf(
            close,
            scene("Чун кӯҳ устувор: сабри паёмбарони улулъазм", "Фасбир", 4800),
            fayz(Spot.WHOLE, "Файз ба ҳайати ваҳдонӣ меояд", "камо сабара улул-ъазм", 5000),
            dua("", "Бо ниёз ва оҷизӣ муроқиба кунед", 3400),
        ),
        Scene.MOUNTAINS, hue = 0xFFE7D7A6,
    )
    28 -> Practice(
        listOf(
            close,
            scene("Тамоми вуҷудро рӯ ба ҳақиқати Каъба кунед", "Каъбаи раббонӣ", 5200, Spot.WHOLE),
            fayz(Spot.WHOLE, "Файз ба ҳайати ваҳдонӣ меояд", "фасамма ваҷҳуллоҳ", 5000),
            rest("Дил тавоф мекунад, бадан ором аст", at = Spot.WHOLE),
        ),
        Scene.KAABA, hue = GOLD,
    )
    29 -> Practice(
        listOf(
            read("Тиловат", "Қуръонро бо ҳузур ва тартил бихонед", 4600),
            scene("Аз ҳар ҳарф нуре мебарояд ва тамоми вуҷуд забон мешавад", "نور", 5200, Spot.WHOLE),
            close,
            fayz(Spot.WHOLE, "Нияти ҳақиқати Қуръон: файз ба ҳайати ваҳдонӣ", ms = 4600),
        ),
        Scene.MUSHAF, hue = GOLD,
    )
    30 -> Practice(
        listOf(
            scene("Қиём — бо хушӯъ дар пеши Парвардигор", "Аллоҳу акбар", 3400),
            scene("Рукуъ — таъзим", "Субҳона Раббиял-ъазим", 3400),
            scene("Саҷда — наздиктарин ҳол ба Аллоҳ", "Субҳона Раббиял-аъло", 4000),
            scene("Баъди намоз ба муроқиба нишинед", "ат-Таҳиёт", 3400),
            fayz(Spot.WHOLE, "Намоз меъроҷи мӯъмин аст", "меъроҷ", 4600),
        ),
        Scene.SALAT, hue = GOLD,
    )
    31 -> Practice(
        listOf(
            close,
            scene("Ин ҷо сайр бо назари дил аст, на бо қадам", "назар", 4800, Spot.NAFS),
            fayz(Spot.WHOLE, "Танҳо Ӯ сазовори парастиш аст", "Ло маъбуда илло Ҳу", 5000),
            rest("Бадан дар ҷои худ, назари дил ба боло", at = Spot.WHOLE),
        ),
        Scene.HORIZON, hue = 0xFFEFE3B8,
    )
    32 -> Practice(
        listOf(
            pulse("Камо саллайта ъало Иброҳим", Spot.QALB, "Пеш аз муроқиба дуруди Иброҳимӣ хонед", 3000),
            close,
            scene("Оташ бар Иброҳим (а) гулистон шуд — доираи хуллат (дӯстӣ)", "хуллат", 5400),
            fayz(Spot.WHOLE, "Файз ба ҳайати ваҳдонӣ меояд", ms = 4600),
            pulse("Камо боракта ъало Иброҳим", Spot.QALB, "Дар охир боз дуруди Иброҳимӣ", 3000),
        ),
        Scene.KHULLAT, hue = 0xFFFFB787,
    )
    33 -> Practice(
        listOf(
            pulse("дуруди калимӣ", Spot.QALB, "Дуруди калимӣ хонед", 2800),
            close,
            scene("Нури Тур — доираи муҳаббати сирфа", "Калимуллоҳ (а)", 5200),
            fayz(Spot.WHOLE, "Муҳаббат ва дар айни ҳол бениёзии Ҳақ", ms = 4800),
        ),
        Scene.TUR, hue = 0xFFFFF1C9,
    )
    34 -> Practice(
        listOf(
            pulse("Аллоҳумма салли ъало Муҳаммад", Spot.QALB, "Дуруди шарифро бисёр хонед", 3200),
            close,
            scene("Ҳақиқат-ул-ҳақоиқ: муҳибб ва маҳбуб", "محمد ﷺ", 5200),
            fayz(Spot.AKHFO, "Файз ба ахфо ва тамоми вуҷуд", ms = 4800),
        ),
        Scene.GREEN_NUR, hue = JADE, glyph = "محمد ﷺ",
    )
    35 -> Practice(
        listOf(
            pulse("Аллоҳумма салли ъало Аҳмад", Spot.QALB, "Дурудро бо зикр ҳамроҳ кунед", 3200),
            close,
            scene("Ҳалқаи «мим» — тавқи бандагӣ", "أحمد", 5200),
            fayz(Spot.AKHFO, "Файзи доираи маҳбубият", ms = 4800),
        ),
        Scene.AHMAD, hue = 0xFFA6F5CF, glyph = "أحمد",
    )
    else -> Practice( // 36
        listOf(
            close,
            scene("Ин ҷо ҳеҷ нишону таъйин нест", "Лотаъайюн", 4600),
            fana("Ҳайрат: ҳама чиз дар нур гум мешавад", ms = 6000),
            rest("Бо ниҳояти адаб, ҳайрат ва ниёз", at = Spot.WHOLE, ms = 4200),
        ),
        Scene.HAYRAT, hue = 0xFFFFFBEF,
    )
}

// ───────────────────────────── Мақомоти олӣ: 37–346 ─────────────────────────────

private val MaqomNames = listOf(
    "Қутби мадор", "Қутб-ул-ақтоб", "Қутб-ул-иршод", "Ғавсияти суғро", "Ғавсияти кубро",
    "Имомати кубро", "Қайюмияти замон", "Қайюмияти ҷаҳон", "Сиддиқият", "Абдият", "Лотаъайюн",
)
private val MaqomHues = listOf(
    0xFFF2D16B, 0xFFFFE9A8, 0xFF9BE8C2, 0xFFA9D4FF, 0xFFC7B6FF, 0xFFFFC9A0, 0xFFB7F0F0, 0xFFFFD0E0, 0xFFFFFFFF, 0xFFD6F5B0, 0xFFFFFBEF,
)

internal fun maqomIndex(stage: String): Int = MaqomNames.indexOfFirst { stage.endsWith(it) }.coerceAtLeast(0)

internal fun stationOf(title: String): Station? = when {
    "Арш" in title -> Station.ARSH
    "Курсӣ" in title -> Station.KURSI
    "Лавҳи" in title -> Station.LAWH
    "Қалам" in title -> Station.QALAM
    "Сидрат" in title -> Station.SIDRA
    "Ҷаннот" in title -> Station.JANNAT
    "само" in title -> Station.SAMO
    "Каъба" in title -> Station.KAABA
    else -> null
}

private fun high(l: Lesson): Practice {
    val m = maqomIndex(l.stage)
    val t = l.title.lowercase()
    val maqomHue = MaqomHues[m]
    if (m == 10) return Practice(
        listOf(
            close,
            fayz(Spot.WHOLE, "Файз аз Зоти мутлақ ба ҳайати ваҳдонӣ меояд", "Ҳувал-Ҳақ", 5000),
            fana("Зот дар идрок намегунҷад — ҳайрат", ms = 6000),
            rest("Танҳо адаб ва ниёз мемонад", at = Spot.WHOLE, ms = 4000),
        ),
        Scene.HAYRAT, hue = maqomHue, sky = maqomHue, maqom = m, glyph = "هو الحق",
    )
    if ("қунут" in t) return Practice(
        listOf(
            scene("Намози витрро гузоред", "намози витр", 3600),
            dua("Аллоҳумма инно настаъинука", "Дар охир дуои қунут хонед", 5200),
            rest("Дилро ба Аллоҳ супоред", at = Spot.CHEST),
        ),
        Scene.QUNUT, hue = maqomHue, sky = maqomHue, maqom = m,
    )
    val l0 = l.latifa
    if (l0 == null && "нузул" in t) return Practice(
        // нузули ҳайати ваҳдонӣ
        listOf(
            close,
            scene("Ҳамаи латифаҳо як вуҷуди нурӣ мешаванд — ҳайати ваҳдонӣ", "ҳайати ваҳдонӣ", 4200, Spot.CHEST),
            PracticeStep(Act.DESCEND, Spot.WHOLE, "нузул", "Нури ҳайати ваҳдонӣ аз боло ба малакут ва Каъбаи раббонӣ фуруд меояд", 5600, Spot.SKY),
            fayz(Spot.WHOLE, "Файзи мақоми ${izofa(MaqomNames[m])} ба тамоми вуҷуд мерасад", "Каъбаи раббонӣ", 4800),
            rest("Ором ва боадаб мунтазир бошед", at = Spot.WHOLE),
        ),
        Scene.LADDER, station = stationOf(l.title), hue = maqomHue, sky = maqomHue, maqom = m,
    )
    if (l0 == null) {
        // урӯҷи ҳайати ваҳдонӣ
        val bows = "қавсайн" in t || "кавсайн" in t || "адно" in t
        return Practice(
            listOf(
                close,
                scene("Ҳамаи латифаҳо як вуҷуди нурӣ мешаванд — ҳайати ваҳдонӣ", "ҳайати ваҳдонӣ", 4200, Spot.CHEST),
                PracticeStep(Act.RISE, Spot.SKY, if ("адно" in t) "ав адно" else if (bows) "қоба қавсайн" else "урӯҷ", "Нури вуҷуд аз мақомҳо гузашта, боло меравад", 6000, Spot.CHEST),
                fayz(Spot.WHOLE, "Файзи мақоми ${izofa(MaqomNames[m])} ба тамоми вуҷуд мерасад", ms = 4800),
                rest("Ором ва боадаб мунтазир бошед", at = Spot.WHOLE),
            ),
            if (bows) Scene.BOWS else Scene.LADDER, hue = maqomHue, sky = maqomHue, maqom = m, glyph = if ("адно" in t) "2" else "1",
        )
    }
    val s = spotOf(l0)
    val name = izofa(l0.title.lowercase())
    val st = stationOf(l.title)
    val place = st?.title ?: "олами мулк ва малакут"
    return Practice(
        listOf(
            close,
            glow(s, "Диққатро ба латифаи $name худ оред", l0.title, 2400),
            PracticeStep(Act.DESCEND, s, "нузул", "Нури латифаи ${l0.title.lowercase()} аз боло ба $place фуруд меояд", 5600, Spot.SKY),
            fayz(s, "Файзи мақоми ${izofa(MaqomNames[m])} ба ${l0.title.lowercase()} мерасад", place, 4600),
            rest("Бо адаб мунтазири файз бошед", at = s),
        ),
        if (st == null) Scene.WORLDS else Scene.LADDER,
        station = st, hue = hueOf(l0), sky = maqomHue, maqom = m,
    )
}

// ───────────────────────────── Қодирия ─────────────────────────────

private fun world(sc: Scene, hue: Long, closed: String, opened: String, say: String) = Practice(
    listOf(
        close,
        scene(closed, say, 5200, Spot.WHOLE),
        open(opened, say, 4200),
        rest("Ин маъноро дар дил қарор диҳед"),
    ),
    sc, hue = hue,
)

private fun qadiri(l: Lesson): Practice = when (l.number) {
    1 -> Practice(
        listOf(
            send("Ло", Spot.L_KNEE, Spot.R_KNEE, "Сарро аз зонуи чап ба зонуи рост гузаронед", 1500),
            send("илоҳа", Spot.R_KNEE, Spot.R_SHOULDER, "Ба китфи рост расонед", 1300),
            strike("иллаллоҳ", Spot.R_SHOULDER, Spot.QALB, "Андак сар ҷунбонда, ба қалби санавбарӣ зарб занед"),
            rest("Боз аз зонуи чап оғоз кунед — бо овоз ва адаб", ms = 900),
        ),
        motion = 1f,
    )
    2 -> Practice(
        listOf(
            glow(Spot.QALB, "Ҳаракат аз худи қалб оғоз мешавад", ms = 1200),
            send("Ло илоҳа", Spot.QALB, Spot.R_SHOULDER, "Аз қалб ба китфи рост", 1700),
            strike("иллаллоҳ", Spot.R_SHOULDER, Spot.QALB, "Боз ба қалби санавбарӣ"),
        ),
        motion = 1f, hue = 0xFFFFC36B,
    )
    3 -> Practice(
        listOf(
            send("Ло илоҳа", Spot.L_SHOULDER, Spot.R_SHOULDER, "Аз китфи чап ба китфи рост", 1700),
            strike("иллаллоҳ", Spot.R_SHOULDER, Spot.QALB, "Рост ба қалби санавбарӣ зарба занед"),
            rest("Боз аз китфи чап", ms = 800),
        ),
        motion = 1f, hue = 0xFFB6F2D6,
    )
    4 -> Practice(
        listOf(
            send("Илла", Spot.CROWN, Spot.L_SHOULDER, "«Иллаллоҳ» гӯён сарро ба китфи чап оред", 1100),
            strike("ллоҳ", Spot.L_SHOULDER, Spot.QALB, "Ба мавзеи дил фуруд оваред"),
            rest("Сифати бад дур мешавад, дил қувват мегирад", ms = 1100),
        ),
        Scene.MALAKUT, motion = 1f, hue = 0xFFD9E6FF,
    )
    5 -> Practice(
        listOf(
            strike("Аллоҳ", Spot.L_SHOULDER, Spot.QALB, "Зери китфи чап, наздик ба қалб «Аллоҳ» гӯед", 1300),
            strike("Аллоҳ", Spot.L_SHOULDER, Spot.QALB, "Бо овоз ва ҳузури дил", 1300),
            strike("Аллоҳ", Spot.L_SHOULDER, Spot.QALB, "Дил пок ва ороста мешавад", 1300),
            rest("Нури исм дар дил мемонад", ms = 1300),
        ),
        motion = 0.8f, hue = GOLD,
    )
    6 -> Practice(
        listOf(
            close,
            hold(Spot.QALB, "Нафасро нигоҳ доред (ҳабси нафас)"),
            pulse("Аллоҳ", Spot.QALB, "«Аллоҳ»-ро бе овоз ба қалб гӯед", 1300),
            pulse("Аллоҳ", Spot.QALB, "Боз ва боз, то нафас танг шавад", 1300),
            exhale("", Spot.NOSE, "Нафасро аз бинӣ оҳиста бароред", 2800),
            fana("Дар зикри «Ҳу-Ҳу» худро фаромӯш кунед", "Ҳу · Ҳу", 5000),
        ),
        hue = 0xFFEDE7FF,
    )
    7 -> Practice(
        listOf(
            send("Ҳу", Spot.QALB, Spot.MOUTH, "«Ҳу»-ро аз тарафи қалб бо овоз гӯед", 1300),
            send("Ҳу", Spot.QALB, Spot.MOUTH, "Ӯ — танҳо Ӯ ҳаст", 1300),
            rest("Садои «Ҳу» дар дил мемонад", ms = 1200),
        ),
        Scene.WARM, motion = 0.7f, hue = 0xFFFFD9A0,
    )
    8 -> Practice(
        listOf(
            pulse("Аллоҳ", Spot.QALB, "Аз қалб «Аллоҳ» гӯед", 1300),
            send("Ҳу", Spot.QALB, Spot.R_SHOULDER, "«Ҳу»-ро ба китфи рост боло баред — урӯҷ", 1600),
            rest("Файз боло меравад", ms = 700),
        ),
        Scene.ASCENT, motion = 1f, hue = JADE,
    )
    9 -> Practice(
        listOf(
            glow(Spot.R_SHOULDER, "«Ҳу»-ро аз китфи рост оғоз кунед", "Ҳу", 1200),
            strike("Аллоҳ", Spot.R_SHOULDER, Spot.QALB, "«Аллоҳ»-ро ба қалб фуруд оред — нузул", 1500),
            rest("Файз аз боло ба қалб меояд", ms = 800),
        ),
        Scene.DESCENT, motion = 1f, hue = 0xFFA9D4FF,
    )
    10 -> Practice(
        listOf(
            pulse("Антал-Ҳодӣ", Spot.QALB, "Аз қалб: Ту ҳидоятгарӣ", 1500),
            send("Антал-Ҳақ", Spot.QALB, Spot.R_SHOULDER, "Ба китфи рост: Ту Ҳаққӣ", 1500),
            strike("Лайсал-Ҳодӣ", Spot.R_SHOULDER, Spot.QALB, "Аз қалб: ҳидоятгаре нест", 1500),
            send("илло Ҳу", Spot.QALB, Spot.R_SHOULDER, "Ба китфи рост: ҷуз Ӯ", 1500),
        ),
        motion = 1f, hue = 0xFFFFE08A,
    )
    11 -> Practice(
        listOf(
            pulse("Ҳасбӣ Раббӣ", Spot.QALB, "Аз қалб: Парвардигорам маро бас аст", 1500),
            send("ҷаллаллоҳ", Spot.QALB, Spot.R_SHOULDER, "Ба китфи рост: Аллоҳ бузург аст", 1500),
            strike("Мо фӣ қалбӣ", Spot.R_SHOULDER, Spot.QALB, "Аз қалб: дар дили ман нест…", 1500),
            send("ғайруллоҳ", Spot.QALB, Spot.R_SHOULDER, "Ба китфи рост: …ғайри Аллоҳ", 1500),
        ),
        Scene.HEART_LAMP, motion = 1f,
    )
    12 -> Practice(
        listOf(
            pulse("Нурун-Набӣ", Spot.QALB, "Аз латифаи қалб — бо муҳаббат", 1700),
            strike("саллаллоҳ", Spot.QALB, Spot.CHEST, "Ба миёни сина (садр)", 1600),
            rest("Нури муҳаббат дар сина паҳн мешавад", ms = 1200),
        ),
        Scene.GREEN_NUR, motion = 0.7f, hue = JADE, glyph = "ﷺ",
    )
    13 -> Practice(
        listOf(
            pulse("Нуру Муҳаммадин", Spot.QALB, "Аз латифаи қалб — бо муҳаббат", 1700),
            strike("саллаллоҳ", Spot.QALB, Spot.CHEST, "Ба миёни сина", 1600),
            rest("Дил ба Расулуллоҳ (с) наздик мешавад", ms = 1200),
        ),
        Scene.GREEN_NUR, motion = 0.7f, hue = 0xFFA6F5CF, glyph = "محمد ﷺ",
    )
    14 -> Practice(
        listOf(
            inhale("Ло илоҳа", Spot.QALB, "Нафас дохил мешавад — ба қалб «Ло илоҳа»"),
            exhale("иллаллоҳ", Spot.R_SHOULDER, "Нафас берун меояд — ба китфи рост «иллаллоҳ»"),
        ),
        motion = 0.8f, hue = 0xFFBFE8FF,
    )
    15 -> Practice(
        listOf(
            strike("Иллаллоҳ", Spot.CROWN, Spot.L_KNEE, "Зарби 1 — ба зонуи чап", 1300),
            strike("Иллаллоҳ", Spot.L_KNEE, Spot.R_KNEE, "Зарби 2 — ба зонуи рост", 1300),
            strike("Иллаллоҳ", Spot.R_KNEE, Spot.CHEST, "Зарби 3 — ба миёни сина", 1400),
            rest("Се зарб — як дона", ms = 900),
        ),
        motion = 1f, hue = 0xFFFFC36B,
    )
    16 -> Practice(
        listOf(
            strike("Иллаллоҳ", Spot.CROWN, Spot.L_KNEE, "Зарби 1 — ба зонуи чап", 1300),
            strike("Иллаллоҳ", Spot.L_KNEE, Spot.R_KNEE, "Зарби 2 — ба зонуи рост", 1300),
            strike("Иллаллоҳ", Spot.R_KNEE, Spot.R_SHOULDER, "Зарби 3 — ба китфи рост", 1300),
            strike("Иллаллоҳ", Spot.R_SHOULDER, Spot.QALB, "Зарби 4 — ба дил", 1400),
            rest("Чор зарб — як дона", ms = 800),
        ),
        motion = 1f, hue = 0xFFFF9F7A,
    )
    17 -> Practice(
        listOf(
            send("Иллаллоҳ", Spot.QALB, Spot.R_SHOULDER, "1 — аз қалб ба китфи рост", 1400),
            strike("Иллаллоҳ", Spot.BACK, Spot.QALB, "2 — аз пушт ба қалб", 1400),
            strike("Иллаллоҳ", Spot.BACK, Spot.QALB, "3 — боз ба қалб", 1300),
            rest("Се «иллаллоҳ» пай дар пай", ms = 700),
        ),
        motion = 0.9f, hue = 0xFFC7B6FF,
    )
    18 -> Practice(
        listOf(
            pulse("Субҳона Зил-мулки вал-малакут", Spot.MOUTH, "Пок аст Соҳиби мулк ва малакут", 2800),
            pulse("Субҳона Зил-ъиззати вал-ъазамат", Spot.MOUTH, "Соҳиби иззат ва азамат", 2800),
            pulse("вал-ҳайбати вал-қудрат", Spot.MOUTH, "Соҳиби ҳайбат ва қудрат", 2600),
            pulse("вал-кибриёи вал-ҷабарут", Spot.MOUTH, "Соҳиби кибриё ва ҷабарут", 2600),
        ),
        Scene.MALAKUT, hue = 0xFFD9E6FF,
    )
    19 -> Practice(
        listOf(
            dua("Ё Аллоҳ", "Бо ниёз ба даргоҳи Ӯ рӯ оред", 2400),
            fayz(Spot.QALB, "Дилҳои моро бо нури маърифатат равшан гардон", "наввир қулубано", 4400),
            glow(Spot.QALB, "Чароғи дил равшан мешавад", "бинури маърифатика", 3000),
            dua("Ё Аллоҳ", "Боз такрор кунед", 2200),
        ),
        Scene.HEART_LAMP, hue = GOLD,
    )
    20 -> istighfar("Астағфируллоҳ")
    21 -> durood("Аллоҳумма салли ъало Муҳаммад")
    22 -> Practice(
        listOf(
            scene("Мардум дар рафтуомаданд, дили солик бо Ҳақ аст", "Хилват дар анҷуман", 4200),
            glow(Spot.QALB, "Аллоҳ назди ман ҳозир аст", "Аллоҳу ҳозирӣ"),
            glow(Spot.QALB, "Аллоҳ маро мебинад", "Аллоҳу нозирӣ"),
            glow(Spot.QALB, "Аллоҳ гувоҳи ман аст", "Аллоҳу шоҳидӣ"),
        ),
        Scene.CROWD, hue = JADE,
    )
    23 -> Practice(
        listOf(
            close,
            scene("Ҳашт сифати Ҳақро ёд кунед: ҳаёт, илм, қудрат, ирода, самъ, басар, калом, таквин", "сифоти самония", 9600, Spot.CHEST),
            rest("Ин сифатҳоро аз Ҳақ донед ва аз кори ношоиста боз монед"),
        ),
        Scene.EIGHT, hue = GOLD,
    )
    24 -> Practice(
        listOf(
            open("Ба ҳар чиз нигоҳ кунед"),
            scene("Дар ҳар чиз нишонаи Ӯро бинед — чизҳо фонӣ, Ӯ боқӣ", "Куллу шайъин ҳоликун", 5200),
            glow(Spot.QALB, "Ҳар чиз фонист ҷуз ваҷҳи Ӯ", "илло ваҷҳаҳ", 3200),
        ),
        Scene.MANY_ONE, hue = 0xFFFFF1C9,
    )
    25 -> Practice(
        listOf(
            open("Дар ин шуғл чашм баста намешавад", ms = 2400),
            look(Spot.L_SHOULDER, "Фа-айнамо туваллу", "Ба як тараф нигоҳ кунед"),
            look(Spot.R_SHOULDER, "Фа-айнамо туваллу", "Ба тарафи дигар нигоҳ кунед"),
            look(Spot.SKY, "фасамма ваҷҳуллоҳ", "Ба ҳар сӯ рӯ оред, Ӯ ҳозир аст", 3600),
        ),
        Scene.FACES, hue = GOLD,
    )
    26 -> Practice(
        listOf(
            close,
            scene("Урӯҷ: хок → об → ҳаво → нор → нур → рӯҳ → Ҳақ", "Инно лиллоҳ", 8400, Spot.CROWN),
            fana("Дар Ҳақ фонӣ шавед", ms = 3600),
            scene("Нузул: бо ҳамин тартиб бозгардед", "ва инно илайҳи роҷиъун", 7000, Spot.CROWN),
        ),
        Scene.CHAIN_OF_BEING, hue = GOLD,
    )
    27 -> Practice(
        listOf(
            look(Spot.SKY, "Аллоҳу ҳозирӣ", "Ба осмон назар кунед, то чашм хира шавад", 4200),
            look(Spot.NOSE, "Аллоҳу нозирӣ", "Ба параи бинӣ нигаред", 3800),
            PracticeStep(Act.CLOSE, Spot.QALB, "", "Чашмро пӯшед", 1400),
            glow(Spot.QALB, "Аз дил гӯед: Аллоҳ бо ман аст", "Аллоҳу маъӣ", 4200),
        ),
        Scene.MAIYAT, hue = JADE,
    )
    28 -> Practice(
        listOf(
            look(Spot.NOSE, "Аллоҳу нозирӣ", "Ба параи бинӣ назар кунед", 4600),
            look(Spot.NOSE, "Аллоҳу нозирӣ", "Он қадар нигаред, ки чашм тира гардад", 4600),
            rest("Аллоҳ ба ман нигарон аст", ms = 2600),
        ),
        hue = 0xFFBFD6EA,
    )
    29 -> Practice(
        listOf(
            glow(Spot.QALB, "Ӯст донанда", "Ҳувал-Ъолим", 2000),
            glow(Spot.RUH, "Ӯст аввал", "Ҳувал-Аввал", 2000),
            glow(Spot.SIRR, "Ӯст зоҳир", "Ҳуваз-Зоҳир", 2000),
            glow(Spot.KHAFI, "Ӯст ботин", "Ҳувал-Ботин", 2000),
            glow(Spot.AKHFO, "Ӯст азал ва абад", "Ҳувал-Азалу вал-Абад", 2600),
        ),
        Scene.FOUR_NAMES, hue = GOLD,
    )
    30 -> Practice(
        listOf(
            close,
            scene("Ҷисми худро хокшуда ва бар бод рафта тасаввур кунед", "Куллу ман ъалайҳо фон", 6400, Spot.WHOLE),
            glow(Spot.QALB, "Танҳо ваҷҳи Парвардигор боқист", "Ва ябқо ваҷҳу Раббик", 3800),
            rest("Дил аз ғайр озод мешавад", ms = 2600),
        ),
        Scene.DUST, hue = GOLD,
    )
    31 -> Practice(
        listOf(
            close,
            scene("Зоҳир ва ботин — ду доира як мешаванд", "Ҳуваз-Зоҳиру вал-Ботин", 5200, Spot.CHEST),
            scene("Аввал ва охир — азал ба абад мепайвандад", "Ҳувал-Аввалу вал-Охир", 5200, Spot.CHEST),
            rest("Ҷуз вуҷуди воҳид дар назар намемонад"),
        ),
        Scene.ZOHIR_BOTIN, hue = 0xFFD9E6FF,
    )
    32 -> Practice(
        listOf(
            close,
            glow(Spot.QALB, "Ӯ бо шумост, ҳар ҷо ки бошед", "Ва ҳува маъакум", 3000),
            fana("Худро дар ҷалол ва ҷамоли Ӯ гум кунед", "айна мо кунтум", 6000),
            rest("Ба худ оед ва шукр гӯед", ms = 2600),
        ),
        hue = 0xFFFFF1C9,
    )
    33 -> Practice(
        listOf(
            close,
            scene("Латоиф як-як равшан мешаванд — ҳақиқати инсон", "халақа Одам", 6400, Spot.CHEST),
            rest("Асрори ботин ба латоиф кушода мешавад", at = Spot.FIVE, ms = 3400),
        ),
        Scene.CONSTELLATION, hue = GOLD,
    )
    34 -> Practice(
        listOf(
            pulse("Ё Ҷалил", Spot.QALB, "Эй Бузургтар аз ҳар бузург", 2200),
            pulse("Ё Ъазиз", Spot.QALB, "Эй Азизтар аз ҳар азиз", 2200),
            pulse("Ё Қадим", Spot.QALB, "Эй Қадимтар аз ҳар қадим", 2200),
            dua("Халлисно минан-нор", "Моро аз оташ раҳо кун", 3400),
        ),
        Scene.MAJESTY, hue = 0xFFFFE9A8,
    )
    35 -> world(Scene.EARTH, 0xFFD9A066, "Чашм пӯшида, ҳама мавҷудотро кураи хок тасаввур кунед", "Чашм кушоед: ин ҳама дар ҳақиқат хок аст", "хок")
    36 -> world(Scene.WATER, 0xFF7CC7FF, "Чашм пӯшида, оламро аз Арш то фарш кураи об бинед", "Чашм кушоед: ин ҳама аз об зинда аст", "об")
    37 -> world(Scene.AIR, 0xFFD5EEF5, "Чашм пӯшида, ҷумлаи коинотро кураи ҳаво бинед", "Чашм кушоед ва ин маъноро дар дил қарор диҳед", "бод")
    38 -> world(Scene.FIRE, 0xFFFF9A52, "Чашм пӯшида, ҷумлаи оламро кураи нор бинед", "Чашм кушоед: ҳама ашё бо он пойдоранд", "нор")
    39 -> world(Scene.NUR, 0xFFFFF6D8, "Чашм баста, ҷумлаи оламро нуронӣ бинед", "Чашм кушода, ҳамон нурро дар ботин нигоҳ доред", "Аллоҳу нурус-самовот")
    40 -> Practice(
        listOf(
            close,
            scene("Ҷумлаи олам дар як сир ҷамъ мешавад", "сирри ваҳдат", 5200, Spot.SIRR),
            open("Чашм кушоед: ҳамон сир ба сурати олам зоҳир аст", "Аллоҳ", 4200),
            rest("Дар ин маъно тааммул кунед", at = Spot.SIRR),
        ),
        Scene.MANY_ONE, hue = 0xFFFFFFFF,
    )
    41 -> Practice(
        listOf(
            close,
            scene("Ӯ аз раги гардан наздиктар аст", "Ва наҳну ақраб", 4400, Spot.QALB),
            fana("Худро дар Ӯ фонӣ гардонед", ms = 4600),
            open("Чашм кушоед: ин ҳама партави Ӯст", ms = 3200),
        ),
        Scene.NEAR, hue = GOLD,
    )
    42 -> Practice(
        listOf(
            close,
            fayz(Spot.QOLAB, "Файзи асмо ва сифот ба қолаб меояд", "Ва наҳну ақраб", 4200),
            scene("Файз тамоми қолабро фаро мегирад", "", 4600, Spot.WHOLE),
            rest("Наздикии бечунро муроқиба кунед", at = Spot.WHOLE),
        ),
        Scene.BODY_ZIKR, hue = 0xFFE1BEE7,
    )
    43 -> Practice(
        listOf(
            close,
            scene("Доираи дуюм: аз асли асмо ва сифот", "Ва наҳну ақрабу илайҳ", 4600, Spot.WHOLE),
            fayz(Spot.WHOLE, "Файз ба ҳайати ваҳдонӣ мерасад", "мин ҳаблил-варид", 5000),
            rest("Ба маънои оят мутаваҷҷеҳ бошед", at = Spot.WHOLE),
        ),
        Scene.NEAR, hue = 0xFFC7B6FF, maqom = 1,
    )
    else -> Practice( // 44
        listOf(
            close,
            scene("Аввал · Охир · Зоҳир · Ботин", "Ҳувал-Аввалу вал-Охир", 5600, Spot.WHOLE),
            fayz(Spot.WHOLE, "Файзи ин чор исм ба ҳайати ваҳдонӣ", "ваз-Зоҳиру вал-Ботин", 5000),
            strike("Ло илоҳа иллаллоҳ", Spot.CROWN, Spot.QALB, "Афзал-уз-зикр", 1800),
        ),
        Scene.FOUR_NAMES, hue = 0xFFE1BEE7,
    )
}

// ───────────────────────────── Чиштия ─────────────────────────────

private fun chishti(l: Lesson): Practice = when (l.number) {
    1 -> istighfar("Астағфируллоҳ")
    2 -> durood("Аллоҳумма салли ъало Муҳаммад")
    3 -> Practice(
        listOf(
            send("Ло", Spot.QALB, Spot.CHEST, "«Ло»-ро аз пистони чап кашед", 1100),
            send("илоҳа", Spot.CHEST, Spot.R_SHOULDER, "«илоҳа»-ро ба китфи рост тамом кунед", 1300),
            strike("иллаллоҳ", Spot.R_SHOULDER, Spot.QALB, "Бе дам кашидан баргашта, бар қалб расонед", 1200),
            inhale("", Spot.QALB, "Дар ин ҷо нафас кашед", 1800),
        ),
        motion = 1f, hue = 0xFFFFC36B,
    )
    4 -> Practice(
        listOf(
            inhale("Аллоҳ", Spot.QALB, "Бо даромадани нафас — «Аллоҳ»", 2800),
            exhale("Аллоҳ", Spot.QALB, "Бо баромадани нафас — «Аллоҳ»", 2800),
            hold(Spot.QALB, "Гоҳе нафасро ҳабс кунед"),
            pulse("Аллоҳ", Spot.QALB, "Дар як нафас ҳар қадар тавонед", 1000),
            pulse("Аллоҳ", Spot.QALB, "Ҳарорати исм тамоми вуҷудро мегирад", 1000),
            pulse("Аллоҳ", Spot.QALB, "Садои зикр дар ботин ҷорӣ мешавад", 1000),
            exhale("", Spot.NOSE, "Нафасро оҳиста раҳо кунед", 2400),
        ),
        Scene.WARM, hue = 0xFFFFD54F,
    )
    5 -> Practice(
        listOf(
            strike("Аллоҳ", Spot.CROWN, Spot.RUH, "Ҷалӣ — бо овоз, зери пистони рост", 1500),
            strike("Аллоҳ", Spot.CROWN, Spot.RUH, "Бо овоз", 1500),
            pulse("Аллоҳ", Spot.RUH, "Хафӣ — бе овоз", 1500),
            pulse("Аллоҳ", Spot.RUH, "Дил ба хуфя ором мегирад", 1700),
        ),
        motion = 0.5f, hue = 0xFFFF7A6B,
    )
    6 -> Practice(
        listOf(
            close,
            glow(Spot.CHEST, "Ҷои он — миёни сина"),
            pulse("Аллоҳ", Spot.CHEST, "Дар латифаи сирр бо ҳузур «Аллоҳ» гӯед"),
            pulse("Аллоҳ", Spot.CHEST, "Роҳи маърифат — мақоми лоҳут"),
            rest("Нури сафед дар миёни сина", at = Spot.CHEST),
        ),
        hue = 0xFFFFFFFF,
    )
    7 -> Practice(
        listOf(
            close,
            glow(Spot.NOSIYA, "Ҷои он — болои пешонӣ (мунтаҳои носия)"),
            pulse("Аллоҳ", Spot.NOSIYA, "Дар ин латифа бо ҳузур «Аллоҳ» гӯед"),
            pulse("Аллоҳ", Spot.NOSIYA, "Роҳи тавҳид — қурби Ҳақ"),
            rest("Ором бошед", at = Spot.NOSIYA),
        ),
        hue = 0xFFB9A8FF,
    )
    8 -> Practice(
        listOf(
            send("Ло илоҳа", Spot.NAFS, Spot.QALB, "Нафӣ аз пешонӣ (нафс) то қалб", 1700),
            strike("иллаллоҳ", Spot.QALB, Spot.RUH, "Исбот ба рӯҳ", 1300),
            send("Муҳаммадур-Расулуллоҳ", Spot.RUH, Spot.NAFS, "Боз ба латифаи нафсӣ", 1900),
        ),
        motion = 0.7f, hue = 0xFFFF9F7A,
    )
    9 -> Practice(
        listOf(
            scene("Нафӣ аз пой то сари вуҷуд мегузарад", "Ло илоҳа", 2600, Spot.WHOLE),
            strike("иллаллоҳ", Spot.CROWN, Spot.WHOLE, "Исбот бар тамоми вуҷуд", 1800),
            rest("Ҳар узв бо зикр зинда мешавад", at = Spot.WHOLE, ms = 2200),
        ),
        Scene.BODY_ZIKR, motion = 0.5f, hue = GOLD,
    )
    10 -> Practice(
        listOf(
            send("Ло илоҳа", Spot.NOSIYA, Spot.AKHFO, "Нафӣ аз хафӣ бардошта, то ахфо меояд", 1700),
            scene("Аз ахфо нур мебарояд, чун оташ аз даҳани танӯр", "илла", 2000, Spot.AKHFO),
            strike("ллоҳ", Spot.AKHFO, Spot.QALB, "Ба қалб зарб занед", 1200),
            rest("Гармии зикр дар сина", ms = 1400),
        ),
        Scene.TANUR, motion = 0.7f, hue = 0xFFFFB347,
    )
    11 -> Practice(
        listOf(
            close,
            scene("Сурати муршидро бо адаб дар дил нигоҳ доред", "робита", 4600),
            fayz(Spot.QALB, "Чароғ аз чароғ меафрӯзад: файз аз дили муршид ба дили шумо", ms = 5000),
            rest("Муроди худро тобеи муроди шайх созед"),
        ),
        Scene.RABITA, hue = GOLD,
    )
    12 -> Practice(
        listOf(
            close,
            scene("Лафзи «Аллоҳ» дар дил навишта шудааст ва худаш мегӯяд", "Аллоҳ", 4400),
            pulse("Аллоҳ", Spot.QALB, "«Аллоҳ, Аллоҳ, Аллоҳ, ҷалла ҷалолуҳу»", 1600),
            pulse("Аллоҳ", Spot.QALB, "Аз торикиҳо ба сӯи нур", 1600),
            rest("Ба садои дил гӯш диҳед"),
        ),
        Scene.DARK_TO_LIGHT, hue = GOLD, glyph = "الله",
    )
    13 -> Practice(
        listOf(
            close,
            fayz(Spot.CHEST, "Файз ба латифаи сирр — миёни сина", "Ал-инсону сиррӣ", 4600),
            glow(Spot.CHEST, "Дар ин сир муроқиба кунед", "ва ано сирруҳ", 3400),
            rest("Ором", at = Spot.CHEST),
        ),
        Scene.UNITY, hue = 0xFFFFFFFF,
    )
    14 -> Practice(
        listOf(
            close,
            glow(Spot.NAFS, "Эй нафси оромёфта…", "Ё айятуҳан-нафсул-мутмаинна", 3400),
            fayz(Spot.NAFS, "Ба сӯи Парвардигорат баргард", "Ирҷиъӣ ило Раббик", 4200),
            scene("Ва ба биҳишти Ман даро", "Вадхулӣ ҷаннатӣ", 5000, Spot.NAFS),
        ),
        Scene.GARDEN, hue = 0xFFBFD6EA,
    )
    15 -> Practice(
        listOf(
            close,
            glow(Spot.CHEST, "Назарро ба даруни худ гардонед", "Ва фӣ анфусикум", 3400),
            scene("Дар худи шумо нишонаҳост", "афало тубсирун", 5200, Spot.CHEST),
            rest("Ба латифаи садр муроқиба кунед", at = Spot.CHEST),
        ),
        Scene.SADR, hue = JADE,
    )
    16 -> Practice(
        listOf(
            close,
            fayz(Spot.NAFS, "Диққат ба пешонӣ, болои ду абрӯ", "Иннаҳу яъламул-ҷаҳр", 4400),
            glow(Spot.NAFS, "Ӯ ошкор ва пинҳонро медонад", "ва мо яхфо", 3600),
            rest("Ором", at = Spot.NAFS),
        ),
        Scene.QAWS, hue = 0xFFBFD6EA,
    )
    17 -> Practice(
        listOf(
            close,
            fayz(Spot.QOLAB, "Диққат ба болои сар", "Яъламус-сирра", 4400),
            glow(Spot.QOLAB, "Ӯ пинҳон ва пинҳонтарро медонад", "ва ахфо", 3600),
            rest("Ором", at = Spot.QOLAB),
        ),
        Scene.MALAKUT, hue = 0xFFE1BEE7,
    )
    18 -> Practice(
        listOf(
            close,
            fayz(Spot.WHOLE, "Аз торикиҳо ба сӯи нур", "юхриҷуҳум миназ-зулумот", 4400),
            scene("Тамоми вуҷудро пур аз нур бинед", "илан-нур", 5200, Spot.WHOLE),
            rest("Ҳар узв равшан аст", at = Spot.WHOLE),
        ),
        Scene.NUR, hue = 0xFFFFF6D8,
    )
    19 -> Practice(
        listOf(
            close,
            scene("Аввал · Охир · Зоҳир · Ботин", "Ҳувал-Аввалу вал-Охир", 5600, Spot.CHEST),
            fayz(Spot.CHEST, "Ин маъноро дар садр муроқиба кунед", "ваз-Зоҳиру вал-Ботин", 4600),
            rest("Ором", at = Spot.CHEST),
        ),
        Scene.FOUR_NAMES, hue = JADE,
    )
    else -> Practice( // 20
        listOf(
            close,
            pulse("Қул ҳуваллоҳу аҳад", Spot.QALB, "Бигӯ: Ӯ Аллоҳи ягона аст", 2600),
            pulse("Аллоҳус-самад", Spot.QALB, "Аллоҳи бениёз", 2400),
            pulse("лам ялид ва лам юлад", Spot.QALB, "На зода ва на зоида шудааст", 2600),
            fana("Дилро ягона гардонед, аз мосиво даст кашед", "ва лам якул-лаҳу куфуван аҳад", 5200),
        ),
        Scene.UNITY, hue = GOLD,
    )
}

// ───────────────────────────── Суҳравардия ─────────────────────────────

private fun letter(glyph: String, at: Spot, place: String, first: String, meaning: String, hue: Long) = Practice(
    listOf(
        close,
        scene("Ҳарфро бо нур дар $place тасаввур кунед", glyph, 3800, at),
        pulse(first, at, meaning, 3200),
        pulse("ё Аллоҳ", at, "Даъватро бо ҳузур такрор кунед", 2200),
        rest("Нури ҳарф дар $place мемонад", at = at),
    ),
    Scene.LETTER, hue = hue, glyph = glyph,
)

private fun suhrawardi(l: Lesson): Practice = when (l.number) {
    1 -> Practice(
        listOf(
            inhale("Аллоҳ", Spot.QALB, "Нафас дохил мешавад — «Аллоҳ» ба қалб"),
            exhale("Ҳу", Spot.R_SHOULDER, "Нафас берун меояд — «Ҳу» ба китфи рост"),
        ),
        motion = 0.8f, hue = GOLD,
    )
    2 -> Practice(
        listOf(
            inhale("Ло илоҳа", Spot.QALB, "Нафас дохил мешавад — ба қалб «Ло илоҳа»"),
            exhale("иллаллоҳ", Spot.KHAFI, "Нафас берун меояд — ба латифаи хафӣ «иллаллоҳ»"),
        ),
        motion = 0.6f, hue = 0xFFBFE8FF,
    )
    3 -> Practice(
        listOf(
            inhale("Ё Ҳайю", Spot.QALB, "Нафас дохил мешавад — «Ё Ҳайю» ба қалб"),
            exhale("Ё Қайюм", Spot.R_SHOULDER, "Нафас берун меояд — «Ё Қайюм» ба китфи рост"),
        ),
        Scene.FLOWERS, motion = 0.8f, hue = JADE,
    )
    4 -> Practice(
        listOf(
            send("Ло илоҳа", Spot.RUH, Spot.R_SHOULDER, "Аз латифаи рӯҳ ба китфи рост", 1500),
            strike("иллаллоҳ", Spot.R_SHOULDER, Spot.QOLAB, "Ба болои сар (қолабӣ) зарб занед", 1400),
            rest("Нур ҳалқа мезанад", ms = 1000),
        ),
        Scene.RING, motion = 0.9f, hue = 0xFFFF9F7A,
    )
    5 -> Practice(
        listOf(
            send("Ло илоҳа", Spot.QALB, Spot.NECK, "Аз қалб то болои гардан бардоред", 1500),
            strike("иллаллоҳ", Spot.NECK, Spot.QALB, "Боз ба қалб зарб занед", 1200),
            rest("Ҳалқаҳои занҷир пайваста мешаванд", ms = 700),
        ),
        Scene.LINKS, motion = 0.8f, hue = GOLD,
    )
    6 -> Practice(
        listOf(
            send("Ло илоҳа", Spot.NAFS, Spot.KHAFI, "Аз пешонӣ то латифаи хафӣ", 1500),
            strike("иллаллоҳ", Spot.KHAFI, Spot.NAFS, "Боз ба пешонӣ зарб занед", 1300),
            rest("Нафс ром мешавад", ms = 800),
        ),
        motion = 0.7f, hue = 0xFFBFD6EA,
    )
    7 -> Practice(
        listOf(
            send("Ло илоҳа", Spot.KHAFI, Spot.AKHFO, "Аз хафӣ то ахфо", 1400),
            strike("иллаллоҳ", Spot.AKHFO, Spot.QALB, "Ба қалб зарб занед", 1300),
            rest("Нури нарм, чун маҳтоб", ms = 1200),
        ),
        Scene.MOON, motion = 0.6f, hue = 0xFFDDE8FF,
    )
    8 -> Practice(
        listOf(
            send("Ло илоҳа", Spot.NAFS, Spot.AKHFO, "Аз пешонӣ то ахфо", 1500),
            strike("иллаллоҳ", Spot.AKHFO, Spot.QALB, "Ба қалб гӯед", 1300),
            rest("Нури гарм, чун офтоб", ms = 1200),
        ),
        Scene.SUN, motion = 0.7f, hue = 0xFFFFC36B,
    )
    9 -> Practice(
        listOf(
            send("Ло илоҳа", Spot.NAFS, Spot.QALB, "Аз пешонӣ то қалб", 1600),
            strike("иллаллоҳ", Spot.QALB, Spot.RUH, "Ба рӯҳ", 1300),
            send("Муҳаммадур-Расулуллоҳ", Spot.RUH, Spot.NAFS, "Ба пешонӣ", 1900),
        ),
        Scene.RING, motion = 0.7f, hue = JADE,
    )
    10 -> Practice(
        listOf(
            send("Ло", Spot.L_KNEE, Spot.R_SHOULDER, "«Ло» — аз зонуи чап ба китфи рост", 1500),
            send("ило…", Spot.R_SHOULDER, Spot.R_KNEE, "Ба зонуи рост фуру баред", 1100),
            send("…ҳа", Spot.R_KNEE, Spot.R_SHOULDER, "Боз ба китфи рост бароред", 1100),
            strike("илл-Аллоҳ", Spot.R_SHOULDER, Spot.QALB, "Баробари пистони чап", 1200),
            strike("", Spot.QALB, Spot.L_KNEE, "Ба зонуи чап тамом кунед", 1000),
        ),
        motion = 1f, hue = 0xFFFFC36B,
    )
    11 -> Practice(
        listOf(
            pulse("Аллоҳ", Spot.QALB, "Ба қалб", 800),
            pulse("Аллоҳ", Spot.RUH, "Ба рӯҳ", 800),
            pulse("Аллоҳ", Spot.QALB, "Бо забон ва дил якҷоя", 800),
            pulse("Аллоҳ", Spot.RUH, "Пайваста — 3000 бор", 800),
        ),
        Scene.MALAKUT, motion = 0.35f, hue = GOLD,
    )
    12 -> letter("ي", Spot.FEET, "қадамҳо", "Ақдомано биш-шариъат", "Қадамҳои моро дар шариат собит дор", 0xFFD9A066)
    13 -> letter("خ", Spot.KNEES, "зонуҳо", "Харриб ҷалсатан", "То ба ғайри ибодати Ту барнахезам", 0xFF8FD3A8)
    14 -> letter("و", Spot.MOUTH, "дам ва нафас", "Ваҳфаз анфусано", "Дами моро ба зикри Худ нигоҳ дор", 0xFFBFE8FF)
    15 -> letter("ن", Spot.CHEST, "сина", "Анъамно ниъматика", "Неъмати нуронӣ дар синаи мо арзонӣ дор", JADE)
    16 -> letter("م", Spot.THROAT, "ҳулқум", "Миммана алҳонӣ", "Ҳулқуми моро ба зикри Худ алҳон бахш", 0xFFC7B6FF)
    17 -> letter("ل", Spot.NAFS, "пешонӣ", "Луфтано нурика", "Ба пешонии мо нури зикр илқо кун", 0xFFFFE9A8)
    18 -> letter("ق", Spot.NOSE, "димоғ", "Каммал машомано", "Бӯи муҳаббат ба димоғи мо бахш", 0xFFFFB7C5)
    else -> durood("Аллоҳумма салли ъало саййидино Муҳаммад")
}
