package io.github.abhik9.vocabuilder.core.domain.usecase

import io.github.abhik9.vocabuilder.core.common.localDay
import io.github.abhik9.vocabuilder.core.domain.repository.ProgressRepository
import io.github.abhik9.vocabuilder.core.domain.repository.UserSettingsRepository
import io.github.abhik9.vocabuilder.core.domain.repository.WordRepository
import io.github.abhik9.vocabuilder.core.domain.study.BuildStudyPlanUseCase
import io.github.abhik9.vocabuilder.core.domain.study.newWordsAllowedToday
import io.github.abhik9.vocabuilder.core.model.MasteryCounts
import io.github.abhik9.vocabuilder.core.model.TodayOverview
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Where the learner stands today, for the home screen. */
class ObserveTodayUseCase @Inject constructor(
    private val wordRepository: WordRepository,
    private val progressRepository: ProgressRepository,
    private val settingsRepository: UserSettingsRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<TodayOverview> {
        val answerCounts = combine(progressRepository.observeAnswers(), clock.localDay()) { answers, start ->
            val today = start.toLocalDate()
            val days = HashSet<LocalDate>()
            var count = 0
            for (answer in answers) {
                val day = answer.day(start.zone)
                days.add(day)
                if (day == today) count++
            }
            AnswerCounts(today, count, currentStreak(days, today))
        }
        return combine(
            wordRepository.observeDecks(),
            wordRepository.observeWordSummaries(),
            settingsRepository.settings,
            answerCounts,
        ) { decks, words, settings, answers ->
            val today = answers.day
            val overviews = deckOverviews(decks, words, today)
            val counts = overviews.fold(MasteryCounts()) { total, deck -> total + deck.counts }
            TodayOverview(
                dueCount = overviews.sumOf { it.dueCount }.coerceAtMost(BuildStudyPlanUseCase.MAX_DAILY_REVIEWS),
                newCount = newWordsAllowedToday(words, settings.newWordsPerDay, today).coerceAtMost(counts.new),
                reviewedToday = answers.count,
                counts = counts,
                nextDeck = overviews.firstOrNull { !it.isCaughtUp },
                starredCount = words.count { it.progress.starred },
                troubleCount = words.count { it.progress.isTrouble }
                    .coerceAtMost(BuildStudyPlanUseCase.MAX_TROUBLE_WORDS),
                streak = answers.streak,
            )
        }
    }

    private data class AnswerCounts(val day: LocalDate, val count: Int, val streak: Int)
}
