package kz.trendradar.app.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kz.trendradar.app.data.StoryRepository
import kz.trendradar.app.domain.Story
import kz.trendradar.app.domain.matches

data class SavedUiState(
    val stories: List<Story> = emptyList(),
    val total: Int = 0,
    val unreadOnly: Boolean = false,
    val isLoading: Boolean = true,
)

class SavedViewModel(repository: StoryRepository) : ViewModel() {
    private val unreadOnly = MutableStateFlow(false)
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    val state: StateFlow<SavedUiState> = combine(repository.saved, unreadOnly, _query) { stories, unread, text ->
        SavedUiState(
            stories = stories.filter { (!unread || !it.isRead) && it.matches(text) },
            total = stories.size,
            unreadOnly = unread,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedUiState())

    fun setQuery(text: String) {
        _query.value = text
    }

    fun setUnreadOnly(value: Boolean) {
        unreadOnly.value = value
    }
}
