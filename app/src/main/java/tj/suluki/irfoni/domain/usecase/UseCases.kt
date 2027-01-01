package tj.suluki.irfoni.domain.usecase

import kotlinx.coroutines.flow.Flow
import tj.suluki.irfoni.domain.model.Article
import tj.suluki.irfoni.domain.model.ArticleCategory
import tj.suluki.irfoni.domain.model.Tariqa
import tj.suluki.irfoni.domain.model.TariqaProgress
import tj.suluki.irfoni.domain.repository.ContentRepository
import tj.suluki.irfoni.domain.repository.ProgressRepository
import tj.suluki.irfoni.domain.repository.ZikrResult

/** Counts one (or more) zikr for a lesson; a lesson is finished when its target is reached. The next one is opened by hand. */
class RecordZikrUseCase(private val progress: ProgressRepository) {
    suspend operator fun invoke(tariqa: Tariqa, lessonNumber: Int, delta: Int = 1): ZikrResult =
        progress.addZikr(tariqa, lessonNumber, delta)
}

class ObserveTariqaProgressUseCase(private val progress: ProgressRepository) {
    operator fun invoke(tariqa: Tariqa): Flow<TariqaProgress> = progress.observeProgress(tariqa)
}

/**
 * Offline search across the encyclopedia. Tajik-specific letters are folded
 * (ҳ→х, ҷ→ч, қ→к, ӯ→у, ӣ→и, ғ→г) so a query typed on a Russian keyboard still matches.
 */
class SearchEncyclopediaUseCase(private val content: ContentRepository) {
    operator fun invoke(query: String, category: ArticleCategory?): List<Article> {
        val q = query.foldTajik().trim()
        val terms = q.split(' ').filter { it.isNotBlank() }
        return content.articles()
            .asSequence()
            .filter { category == null || it.category == category }
            .map { article ->
                val title = article.title.foldTajik()
                val text = (article.summary + " " + article.body).foldTajik()
                var score = 0
                for (t in terms) {
                    if (title.contains(t)) score += 5
                    if (text.contains(t)) score += 1
                }
                val allMatch = terms.all { title.contains(it) || text.contains(it) }
                Triple(article, score, allMatch)
            }
            .filter { it.third }
            .sortedByDescending { it.second }
            .map { it.first }
            .toList()
    }
}

fun String.foldTajik(): String = buildString(length) {
    for (ch in this@foldTajik.lowercase()) {
        when (ch) {
            'ҳ' -> append('х')
            'ҷ' -> append('ч')
            'қ' -> append('к')
            'ӯ' -> append('у')
            'ӣ' -> append('и')
            'ғ' -> append('г')
            'ё' -> append('е')
            'ъ', '«', '»', '(', ')', ',', '.', '—', '-', '!', '?', ':', ';' -> append(' ')
            else -> append(ch)
        }
    }
}
