package io.github.abhik9.vocabuilder.core.domain.study

import io.github.abhik9.vocabuilder.core.model.WordProgress
import io.github.abhik9.vocabuilder.core.model.WordSummary
import java.time.LocalDate

/** Never studied, nor marked as known: a word the daily review can bring in. */
internal val WordProgress.isNewToStudy: Boolean get() = isNew && !alreadyKnown

/** The first recorded review in any study mode counts toward that day's allowance. Later reviews keep that date. */
internal fun newWordsAllowedToday(words: List<WordSummary>, newWordsPerDay: Int, today: LocalDate): Int =
    (newWordsPerDay - words.count { it.progress.introducedDay == today }).coerceAtLeast(0)
