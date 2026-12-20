package io.github.abhik9.vocabuilder.core.domain.usecase

import io.github.abhik9.vocabuilder.core.common.localDay
import io.github.abhik9.vocabuilder.core.domain.repository.WordRepository
import io.github.abhik9.vocabuilder.core.model.Deck
import io.github.abhik9.vocabuilder.core.model.DeckOverview
import io.github.abhik9.vocabuilder.core.model.MasteryCounts
import io.github.abhik9.vocabuilder.core.model.WordSummary
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Every deck with the learner's progress through it, updated as they study. */
class ObserveDeckOverviewsUseCase @Inject constructor(
    private val wordRepository: WordRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<List<DeckOverview>> = combine(
        wordRepository.observeDecks(),
        wordRepository.observeWordSummaries(),
        clock.localDay(),
    ) { decks, words, day -> deckOverviews(decks, words, day.toLocalDate()) }

    /** Keep the header and rows on a single progress snapshot. */
    fun observeDeck(deckId: String): Flow<DeckDetails?> = combine(
        wordRepository.observeDecks(),
        wordRepository.observeWordSummaries(),
        clock.localDay(),
    ) { decks, words, day ->
        val deck = decks.firstOrNull { it.id == deckId } ?: return@combine null
        val rows = words.filter { it.deckId == deckId }.sortedBy { it.position }
        DeckDetails(deck.overview(rows, day.toLocalDate()), rows)
    }
}

internal fun deckOverviews(decks: List<Deck>, words: List<WordSummary>, today: LocalDate): List<DeckOverview> {
    val wordsByDeck = words.groupBy { it.deckId }
    return decks.map { it.overview(wordsByDeck[it.id].orEmpty(), today) }
}

private fun Deck.overview(words: List<WordSummary>, today: LocalDate) = DeckOverview(
    deck = this,
    counts = MasteryCounts.of(words.map { it.progress.masteryState }),
    dueCount = words.count { it.progress.isDue(today) },
)

data class DeckDetails(val overview: DeckOverview, val words: List<WordSummary>)
