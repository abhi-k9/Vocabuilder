package io.github.abhik9.vocabuilder.core.domain.study

import io.github.abhik9.vocabuilder.core.domain.repository.ProgressRepository
import io.github.abhik9.vocabuilder.core.model.Review
import io.github.abhik9.vocabuilder.core.model.StudyMode
import io.github.abhik9.vocabuilder.core.model.WordProgress
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/** Records an answer to a card: moves the word along its schedule and logs the review. */
class AnswerCardUseCase @Inject constructor(
    private val progressRepository: ProgressRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(wordId: String, knew: Boolean, mode: StudyMode): SessionAnswer {
        val before = progressRepository.getProgress(wordId)
        val now = Instant.now(clock)
        val after = Scheduler.answer(
            progress = before ?: WordProgress(wordId),
            knew = knew,
            today = now.atZone(clock.zone).toLocalDate(),
            now = now,
        )
        val review = Review(
            wordId = wordId,
            reviewedAt = now,
            knew = knew,
            mode = mode,
            stageBefore = before?.stage ?: 0,
            stageAfter = after.stage,
        )
        val reviewId = progressRepository.recordAnswer(after, review)
        return SessionAnswer(wordId = wordId, knew = knew, before = before, after = after, reviewId = reviewId)
    }
}

/** Takes back an answer recorded by [AnswerCardUseCase]. */
class UndoAnswerUseCase @Inject constructor(
    private val progressRepository: ProgressRepository,
) {
    suspend operator fun invoke(answer: SessionAnswer) {
        progressRepository.undoAnswer(answer.wordId, answer.before, answer.reviewId)
    }
}

/**
 * Marks the word as known and returns a successful session answer so the card leaves the queue.
 * This changes eligibility for scheduled reviews without adding a review to history. Undo can
 * restore the prior progress using the snapshot in the returned answer.
 */
class MarkKnownUseCase @Inject constructor(
    private val progressRepository: ProgressRepository,
) {
    suspend operator fun invoke(wordId: String): SessionAnswer {
        val before = progressRepository.getProgress(wordId)
        progressRepository.setAlreadyKnown(wordId, true)
        val after = (before ?: WordProgress(wordId)).copy(alreadyKnown = true)
        return SessionAnswer(wordId = wordId, knew = true, before = before, after = after, reviewId = NO_REVIEW)
    }

    companion object {
        /** The review id of an answer that saved no review. */
        const val NO_REVIEW = 0L
    }
}
