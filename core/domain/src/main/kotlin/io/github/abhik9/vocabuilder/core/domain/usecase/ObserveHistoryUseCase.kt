package io.github.abhik9.vocabuilder.core.domain.usecase

import io.github.abhik9.vocabuilder.core.common.localDay
import io.github.abhik9.vocabuilder.core.domain.repository.ProgressRepository
import io.github.abhik9.vocabuilder.core.domain.repository.WordRepository
import io.github.abhik9.vocabuilder.core.model.Answer
import io.github.abhik9.vocabuilder.core.model.DayActivity
import io.github.abhik9.vocabuilder.core.model.History
import io.github.abhik9.vocabuilder.core.model.WordSummary
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The learner's history of answers, for the history screen. */
class ObserveHistoryUseCase @Inject constructor(
    private val wordRepository: WordRepository,
    private val progressRepository: ProgressRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<History> = combine(
        progressRepository.observeAnswers(),
        wordRepository.observeWordSummaries(),
        clock.localDay(),
    ) { answers, words, day -> history(answers, words, day.toLocalDate(), day.zone) }
}

/**
 * Daily counts and streaks use individual answers grouped in the learner's time zone. Recent words
 * use each word's latest review timestamp, so answering a word twice still gives it one list entry.
 */
internal fun history(answers: List<Answer>, words: List<WordSummary>, today: LocalDate, zone: ZoneId): History {
    val byDay = answers.groupBy { it.day(zone) }
    val recentDays = (History.RECENT_DAYS - 1 downTo 0).map { daysAgo ->
        val day = today.minusDays(daysAgo.toLong())
        val dayAnswers = byDay[day].orEmpty()
        DayActivity(day, answers = dayAnswers.size, knew = dayAnswers.count { it.knew })
    }
    return History(
        recentDays = recentDays,
        currentStreak = currentStreak(byDay.keys, today),
        longestStreak = longestStreak(byDay.keys),
        totalAnswers = answers.size,
        studiedWords = words.count { !it.progress.isNew },
        recentWords = words.filter { it.progress.lastReviewed != null }
            .sortedWith(compareByDescending<WordSummary> { it.progress.lastReviewed }.thenBy { it.headword })
            .take(History.RECENT_WORDS),
        mostMissed = words.filter { it.progress.lapseCount > 0 }
            .sortedWith(compareByDescending<WordSummary> { it.progress.lapseCount }.thenBy { it.headword })
            .take(History.MOST_MISSED),
    )
}
