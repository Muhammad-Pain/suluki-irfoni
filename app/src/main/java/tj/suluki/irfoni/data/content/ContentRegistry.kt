package tj.suluki.irfoni.data.content

import tj.suluki.irfoni.domain.model.Lesson
import tj.suluki.irfoni.domain.model.Tariqa

/** Single entry point to all bundled offline content. */
object ContentRegistry {
    fun lessons(tariqa: Tariqa): List<Lesson> = when (tariqa) {
        Tariqa.NAQSHBANDI -> NaqshbandiLessons
        Tariqa.QADIRI -> QadiriLessons
        Tariqa.CHISHTI -> ChishtiLessons
        Tariqa.SUHRAWARDI -> SuhrawardiLessons
    }

    fun lesson(tariqa: Tariqa, number: Int): Lesson? = lessons(tariqa).firstOrNull { it.number == number }

    val allPrayers get() = Duroods + Duas
    fun prayer(id: String) = allPrayers.firstOrNull { it.id == id }
    fun khatm(id: String) = Khatms.firstOrNull { it.id == id }
    fun article(id: String) = EncyclopediaArticles.firstOrNull { it.id == id }
}
