package io.github.abhik9.vocabuilder.feature.words

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.abhik9.vocabuilder.core.common.WhileUiSubscribed
import io.github.abhik9.vocabuilder.core.common.di.AppDispatcher
import io.github.abhik9.vocabuilder.core.common.di.Dispatcher
import io.github.abhik9.vocabuilder.core.domain.repository.WordRepository
import io.github.abhik9.vocabuilder.core.model.WordSummary
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface WordsUiState {
    data object Loading : WordsUiState

    data class Success(
        val words: List<WordSummary>,
        val filter: WordFilter,
    ) : WordsUiState
}

/**
 * Keeps the query and filter in the navigation entry's saved state. Rebuild the index when the repository
 * emits a word list. Changes to the controls reuse that index on the injected background dispatcher.
 */
@HiltViewModel
class WordsViewModel @Inject constructor(
    wordRepository: WordRepository,
    private val savedState: SavedStateHandle,
    @param:Dispatcher(AppDispatcher.Default) dispatcher: CoroutineDispatcher,
) : ViewModel() {
    val query: StateFlow<String> = savedState.getStateFlow("query", "")
    private val filter = savedState.getStateFlow("filter", WordFilter.ALL)

    val uiState: StateFlow<WordsUiState> = combine(
        wordRepository.observeWordSummaries().map(::WordSearchIndex),
        query,
        filter,
    ) { index, query, filter ->
        WordsUiState.Success(words = index.search(query, filter), filter = filter)
    }.flowOn(dispatcher).stateIn(viewModelScope, WhileUiSubscribed, WordsUiState.Loading)

    fun updateQuery(query: String) {
        savedState["query"] = query
    }

    fun setFilter(filter: WordFilter) {
        savedState["filter"] = filter
    }
}
