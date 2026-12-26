package kz.trendradar.app.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.trendradar.app.data.StoryRepository
import kz.trendradar.app.domain.AppError
import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.FeedSort
import kz.trendradar.app.domain.Outcome
import kz.trendradar.app.domain.Story
import kz.trendradar.app.domain.sortedBy

data class FeedUiState(
    val stories: List<Story> = emptyList(),
    val hasCache: Boolean = false,
    val category: Category? = null,
    val sort: FeedSort = FeedSort.RANK,
    val isRefreshing: Boolean = true,
    val error: AppError? = null,
    val updatedAt: Long? = null,
)

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Results(val stories: List<Story>, val fromCache: Boolean) : SearchUiState
    data class Error(val error: AppError) : SearchUiState
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class FeedViewModel(private val repository: StoryRepository) : ViewModel() {

    private data class Request(
        val category: Category? = null,
        val sort: FeedSort = FeedSort.RANK,
        val isRefreshing: Boolean = false,
        val error: AppError? = null,
    )

    private val request = MutableStateFlow(Request())

    val state: StateFlow<FeedUiState> = combine(repository.feed, request) { feed, req ->
        FeedUiState(
            stories = feed.stories.filter { req.category == null || it.category == req.category }.sortedBy(req.sort),
            hasCache = feed.stories.isNotEmpty(),
            category = req.category,
            sort = req.sort,
            isRefreshing = req.isRefreshing,
            error = req.error,
            updatedAt = feed.updatedAt,
        )
    }.stateIn(viewModelScope, SharingStarted.WhenActive, FeedUiState())

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query
    private val searchAttempt = MutableStateFlow(0)

    /** flatMapLatest: жаңа әріп терілсе, алдыңғы сұрау тоқтатылады. */
    val search: StateFlow<SearchUiState> = combine(
        _query.map { it.trim() }.distinctUntilChanged(), searchAttempt, ::Pair,
    )
        .debounce { (text, _) -> if (text.isEmpty()) 0L else SEARCH_DELAY_MS }
        .flatMapLatest { (text, _) -> if (text.isEmpty()) flowOf(SearchUiState.Idle) else searchFlow(text) }
        .let { results ->
            combine(results, repository.savedIds) { result, saved ->
                if (result is SearchUiState.Results) {
                    result.copy(stories = result.stories.map { it.copy(isSaved = it.id in saved) })
                } else result
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhenActive, SearchUiState.Idle)

    init {
        refresh()
    }

    fun refresh() {
        if (request.value.isRefreshing) return
        request.update { it.copy(isRefreshing = true, error = null) }
        viewModelScope.launch {
            val outcome = repository.refreshFeed()
            request.update { it.copy(isRefreshing = false, error = (outcome as? Outcome.Failure)?.error) }
        }
    }

    fun selectCategory(category: Category?) = request.update { it.copy(category = category) }

    fun selectSort(sort: FeedSort) = request.update { it.copy(sort = sort) }

    fun setQuery(text: String) {
        _query.value = text
    }

    fun retrySearch() = searchAttempt.update { it + 1 }

    private fun searchFlow(text: String): Flow<SearchUiState> = flow {
        emit(SearchUiState.Loading)
        emit(
            when (val outcome = repository.search(text)) {
                is Outcome.Success -> SearchUiState.Results(outcome.value.stories, outcome.value.fromCache)
                is Outcome.Failure -> SearchUiState.Error(outcome.error)
            }
        )
    }

    private companion object {
        const val SEARCH_DELAY_MS = 400L
    }
}

/** Экран көрінбей кеткен соң 5 секундтан кейін Room-ды бақылау тоқтайды. */
private val SharingStarted.Companion.WhenActive get() = WhileSubscribed(5_000)
