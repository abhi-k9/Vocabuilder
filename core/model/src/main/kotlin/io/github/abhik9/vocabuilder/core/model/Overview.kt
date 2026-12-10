package io.github.abhik9.vocabuilder.core.model

/** A word as listed: its first meaning and the learner's progress. */
data class WordSummary(
    val id: String,
    val deckId: String,
    val headword: String,
    val position: Int,
    val partOfSpeech: PartOfSpeech,
    val definition: String,
    val progress: WordProgress,
)

/** How many words are in each mastery state. */
data class MasteryCounts(
    val new: Int = 0,
    val learning: Int = 0,
    val reviewing: Int = 0,
    val mastered: Int = 0,
) {
    val total: Int get() = new + learning + reviewing + mastered

    operator fun plus(other: MasteryCounts) = MasteryCounts(
        new = new + other.new,
        learning = learning + other.learning,
        reviewing = reviewing + other.reviewing,
        mastered = mastered + other.mastered,
    )

    companion object {
        fun of(states: Iterable<MasteryState>): MasteryCounts {
            // These totals are recalculated on each progress update for both Today and the decks.
            var new = 0
            var learning = 0
            var reviewing = 0
            var mastered = 0
            for (state in states) {
                when (state) {
                    MasteryState.NEW -> new++
                    MasteryState.LEARNING -> learning++
                    MasteryState.REVIEWING -> reviewing++
                    MasteryState.MASTERED -> mastered++
                }
            }
            return MasteryCounts(new = new, learning = learning, reviewing = reviewing, mastered = mastered)
        }
    }
}

/**
 * A deck with how far the learner has come.
 *
 * @property dueCount words due for review today.
 */
data class DeckOverview(
    val deck: Deck,
    val counts: MasteryCounts,
    val dueCount: Int,
) {
    /** Every word is known for weeks or marked as known. */
    val isComplete: Boolean get() = counts.total > 0 && counts.mastered == counts.total

    /** Nothing to study today: no new words and no reviews due. */
    val isCaughtUp: Boolean get() = counts.new == 0 && dueCount == 0
}

/**
 * Where the learner stands today, for the home screen.
 *
 * @property dueCount reviews in today's daily review: the words due, up to the most a session takes.
 * @property newCount new words the daily review will introduce today.
 * @property reviewedToday answers given today.
 * @property counts all words by mastery state.
 * @property nextDeck the first deck with something to study, to continue with.
 * @property starredCount words the learner starred.
 * @property troubleCount trouble words to study: those missed most and not yet mastered, up to the most a
 *   session takes.
 * @property streak days in a row with answers, up to today or, until today ends, yesterday.
 */
data class TodayOverview(
    val dueCount: Int,
    val newCount: Int,
    val reviewedToday: Int,
    val counts: MasteryCounts,
    val nextDeck: DeckOverview?,
    val starredCount: Int,
    val troubleCount: Int,
    val streak: Int,
) {
    /** Cards in today's daily review. */
    val dailyReviewCount: Int get() = dueCount + newCount
}
