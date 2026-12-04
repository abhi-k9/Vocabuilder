package io.github.abhik9.vocabuilder.feature.words

import io.github.abhik9.vocabuilder.core.model.MasteryState
import io.github.abhik9.vocabuilder.core.model.WordSummary
import java.text.Normalizer

/** Which words the browser lists. */
enum class WordFilter {
    ALL,
    STARRED,
    NEW,
    LEARNING,
    REVIEWING,
    MASTERED,
    ;

    fun matches(word: WordSummary): Boolean = when (this) {
        ALL -> true
        STARRED -> word.progress.starred
        NEW -> word.progress.masteryState == MasteryState.NEW
        LEARNING -> word.progress.masteryState == MasteryState.LEARNING
        REVIEWING -> word.progress.masteryState == MasteryState.REVIEWING
        MASTERED -> word.progress.masteryState == MasteryState.MASTERED
    }
}

/**
 * Searchable view of one repository snapshot. Fold accents and sort once when Room emits new
 * summaries. Typing or switching filters only scans the sorted entries, so each rank stays alphabetical.
 */
internal class WordSearchIndex(words: List<WordSummary>) {
    private class Entry(val word: WordSummary) {
        val headword = normalize(word.headword)
        val definition = normalize(word.definition)
    }

    private val entries = words.map(::Entry).sortedBy { it.headword }

    fun search(query: String, filter: WordFilter): List<WordSummary> {
        val needle = normalize(query.trim())
        val prefixes = mutableListOf<WordSummary>()
        val headwords = mutableListOf<WordSummary>()
        val meanings = mutableListOf<WordSummary>()
        for (entry in entries) {
            if (!filter.matches(entry.word)) continue
            when {
                entry.headword.startsWith(needle) -> prefixes.add(entry.word)
                needle in entry.headword -> headwords.add(entry.word)
                needle in entry.definition -> meanings.add(entry.word)
            }
        }
        prefixes.addAll(headwords)
        prefixes.addAll(meanings)
        return prefixes
    }
}

private fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
    .replace(DIACRITICS, "")
    .lowercase()

private val DIACRITICS = Regex("\\p{M}+")
