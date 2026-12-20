package io.github.abhik9.vocabuilder.core.domain.study

import io.github.abhik9.vocabuilder.core.domain.repository.UserSettingsRepository
import io.github.abhik9.vocabuilder.core.domain.repository.WordRepository
import io.github.abhik9.vocabuilder.core.model.Deck
import io.github.abhik9.vocabuilder.core.model.StudyMode
import io.github.abhik9.vocabuilder.core.model.WordSummary
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.flow.first

/** Picks the cards of a study session. */
class BuildStudyPlanUseCase @Inject constructor(
    private val wordRepository: WordRepository,
    private val settingsRepository: UserSettingsRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(request: StudyRequest, random: Random = Random.Default): StudyPlan {
        val words = wordRepository.observeWordSummaries().first()
        val decks = wordRepository.observeDecks().first()
        val settings = settingsRepository.settings.first()
        val today = LocalDate.now(clock)
        val ordered = words.sortedWith(deckOrder(decks))

        val selected = when (request.mode) {
            StudyMode.DECK -> {
                val deckWords = ordered.filter { it.deckId == request.deckId && !it.progress.alreadyKnown }
                if (request.practice) {
                    deckWords
                } else {
                    // Words being learned and due reviews come first, then the deck's new words.
                    val (seen, new) = deckWords.filter { it.isStudyable(today) }.partition { !it.progress.isNew }
                    seen.sortedBy { it.progress.dueDay } + new
                }.maybeShuffled(settings.shuffleCards, random)
            }

            StudyMode.DAILY_REVIEW -> {
                // Select the oldest due dates before applying the limit or shuffling the final session.
                val due = ordered.filter { it.progress.isDue(today) }
                    .sortedBy { it.progress.dueDay }
                    .take(MAX_DAILY_REVIEWS)
                // New words come deck by deck. Shuffled, they're picked at random from the deck being
                // learned, and mixed in with the reviews.
                val allowance = newWordsAllowedToday(words, settings.newWordsPerDay, today)
                val new = ordered.newCards(allowance, settings.shuffleCards, random)
                (due + new).maybeShuffled(settings.shuffleCards, random)
            }

            // Starring is an explicit request to practice, even for a word already marked as known.
            StudyMode.STARRED -> ordered.filter { it.progress.starred }.maybeShuffled(settings.shuffleCards, random)

            // The most missed first, so the worst ones make the cut.
            StudyMode.TROUBLE -> ordered.filter { it.progress.isTrouble }
                .sortedByDescending { it.progress.lapseCount }
                .take(MAX_TROUBLE_WORDS)
                .maybeShuffled(settings.shuffleCards, random)
        }
        return StudyPlan(wordIds = selected.map { it.id }, vocabulary = words)
    }

    private fun WordSummary.isStudyable(today: LocalDate) = progress.isNew || progress.isDue(today)

    private fun List<WordSummary>.maybeShuffled(shuffle: Boolean, random: Random) =
        if (shuffle) shuffled(random) else this

    /** Stop at the last deck that can contribute a card to today's allowance. */
    private fun List<WordSummary>.newCards(limit: Int, shuffle: Boolean, random: Random): List<WordSummary> {
        if (limit == 0) return emptyList()
        val new = asSequence().filter { it.progress.isNewToStudy }
        if (!shuffle) return new.take(limit).toList()
        return new.groupBy { it.deckId }.values.asSequence().flatMap { it.shuffled(random) }.take(limit).toList()
    }

    private fun deckOrder(decks: List<Deck>): Comparator<WordSummary> {
        val deckIndex = decks.withIndex().associate { (index, deck) -> deck.id to index }
        return compareBy<WordSummary> { deckIndex[it.deckId] ?: Int.MAX_VALUE }.thenBy { it.position }
    }

    companion object {
        /** Reviews in one daily session, so a long break doesn't make for an endless one. */
        const val MAX_DAILY_REVIEWS = 100

        /** Trouble words in one session, the most missed ones. */
        const val MAX_TROUBLE_WORDS = 30
    }
}
