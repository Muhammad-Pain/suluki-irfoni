package tj.suluki.irfoni.data.content

import tj.suluki.irfoni.domain.model.Article
import tj.suluki.irfoni.domain.model.Lesson
import tj.suluki.irfoni.domain.model.PrayerCategory
import tj.suluki.irfoni.domain.model.PrayerItem
import tj.suluki.irfoni.domain.model.Tariqa

/** Single entry point to all bundled offline content. */
private val AllNaqshbandi: List<Lesson> by lazy { NaqshbandiLessons + NaqshbandiHighLessons }

object ContentRegistry {
    fun lessons(tariqa: Tariqa): List<Lesson> = when (tariqa) {
        Tariqa.NAQSHBANDI -> AllNaqshbandi
        Tariqa.QADIRI -> QadiriLessons
        Tariqa.CHISHTI -> ChishtiLessons
        Tariqa.SUHRAWARDI -> SuhrawardiLessons
    }

    fun lesson(tariqa: Tariqa, number: Int): Lesson? = lessons(tariqa).firstOrNull { it.number == number }

    /** Tariqa duas from the book get their own group so they sit together on screen. */
    val tariqaDuas: List<PrayerItem> by lazy { Duas.map { it.copy(group = "Дуоҳои тариқат") } }
    val allDuas: List<PrayerItem> by lazy { DuaLibrary + tariqaDuas }
    val allZikrs: List<PrayerItem> get() = ZikrLibrary
    /** The 99 names as countable items (id "asma_N"). */
    val asmaItems: List<PrayerItem> by lazy {
        AsmaulHusna.map { a ->
            val ya = if (a.n == 0) "Ё Аллоҳ" else "Ё " + a.reading.replace(Regex("^(Ал|Ар|Ас|Аш|Ат|Аз|Ан)-"), "")
            PrayerItem(
                "asma_${a.n}", PrayerCategory.ZIKR, if (a.n == 0) "Исми Зот · Аллоҳ" else "${a.n}. ${a.reading}",
                a.arabic, ya, a.meaning, "Шумораи зикр аз рӯи ҳисоби абҷад: ${a.count} (одати машоих, на ҳукми шаръӣ).",
                a.benefit, a.count, "99 номи Аллоҳ",
            )
        }
    }
    val allPrayers: List<PrayerItem> by lazy { Duroods + allDuas + ZikrLibrary + asmaItems }
    private val prayerIndex: Map<String, PrayerItem> by lazy { allPrayers.associateBy { it.id } }
    fun prayer(id: String) = prayerIndex[id]
    fun khatm(id: String) = Khatms.firstOrNull { it.id == id }
    val allArticles: List<Article> by lazy { EncyclopediaArticles + PathArticles + NamazArticles + FiqhArticles + MastersArticles }
    fun article(id: String) = allArticles.firstOrNull { it.id == id }
    fun namaz(id: String) = NamazTypes.firstOrNull { it.id == id }
    fun asma(n: Int) = AsmaulHusna.getOrNull(n)
}
