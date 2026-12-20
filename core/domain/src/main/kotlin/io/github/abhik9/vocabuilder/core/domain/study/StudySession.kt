package io.github.abhik9.vocabuilder.core.domain.study

import io.github.abhik9.vocabuilder.core.model.MasteryState
import io.github.abhik9.vocabuilder.core.model.WordProgress

/** A missed card returns later. Only a known answer shortens the queue. */
@ConsistentCopyVisibility
data class StudySession private constructor(
    val queue: List<String>,
    val answers: List<SessionAnswer>,
    val wordCount: Int,
) {
    constructor(queue: List<String>) : this(queue, emptyList(), queue.size) {
        require(queue.distinct().size == queue.size) { "The initial queue must contain unique word IDs" }
    }

    val currentWordId: String? get() = queue.firstOrNull()
    val isFinished: Boolean get() = queue.isEmpty()
    val doneCount: Int get() = wordCount - queue.size

    val canUndo: Boolean get() = answers.isNotEmpty()

    val lastAnswer: SessionAnswer? get() = answers.lastOrNull()

    /**
     * Answers the current card. A missed card goes back into the queue [REQUEUE_GAP] cards later,
     * or at the end if fewer are left.
     */
    fun answer(answer: SessionAnswer): StudySession {
        val wordId = checkNotNull(currentWordId) { "The session is finished" }
        require(answer.wordId == wordId) { "Answered ${answer.wordId}, but the current card is $wordId" }
        val next = queue.subList(1, queue.size).toMutableList()
        if (!answer.knew) next.add(REQUEUE_GAP.coerceAtMost(next.size), wordId)
        return copy(queue = next, answers = answers + answer)
    }

    /** Takes back the last answer, putting its card back on top. */
    fun undo(): StudySession {
        val last = answers.lastOrNull() ?: return this
        // Reverse answer(): a miss is still at its insertion index, even in a one-card queue.
        // Keeping the answer alone avoids retaining a full queue snapshot for every turn.
        val restored = queue.toMutableList()
        if (!last.knew) restored.removeAt(REQUEUE_GAP.coerceAtMost(restored.lastIndex))
        restored.add(0, last.wordId)
        return copy(queue = restored, answers = answers.dropLast(1))
    }

    fun summary(): SessionSummary {
        val byWord = answers.groupBy { it.wordId }
        return SessionSummary(
            studied = byWord.size,
            knewFirstTime = byWord.values.count { it.first().knew },
            missed = byWord.values.count { list -> list.any { !it.knew } },
            newlyMastered = byWord.values.count { list ->
                list.first().before?.masteryState != MasteryState.MASTERED &&
                    list.last().after.masteryState == MasteryState.MASTERED
            },
        )
    }

    companion object {
        /** How many cards come between a missed card and its next showing. */
        const val REQUEUE_GAP = 4
    }
}

/**
 * An answer given in a session, with what's needed to take it back.
 *
 * @property before the word's progress before the answer, or `null` if it had none.
 * @property after the word's progress after the answer.
 * @property reviewId the id of the saved review.
 */
data class SessionAnswer(
    val wordId: String,
    val knew: Boolean,
    val before: WordProgress?,
    val after: WordProgress,
    val reviewId: Long,
)

/** How a session went, for the summary at its end. */
data class SessionSummary(
    val studied: Int,
    val knewFirstTime: Int,
    val missed: Int,
    val newlyMastered: Int,
)
