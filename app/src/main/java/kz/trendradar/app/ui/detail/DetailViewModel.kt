package kz.trendradar.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.trendradar.app.data.StoryRepository
import kz.trendradar.app.domain.AppError
import kz.trendradar.app.domain.Comment
import kz.trendradar.app.domain.Outcome
import kz.trendradar.app.domain.Story

data class DetailUiState(
    val story: Story? = null,
    val comments: List<Comment> = emptyList(),
    val isLoading: Boolean = true,
    val error: AppError? = null,
)

class DetailViewModel(private val repository: StoryRepository, private val storyId: Long) : ViewModel() {
    private val isLoading = MutableStateFlow(false)
    private val error = MutableStateFlow<AppError?>(null)

    val state: StateFlow<DetailUiState> = combine(
        repository.story(storyId), repository.comments(storyId), isLoading, error, ::DetailUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    init {
        loadComments()
    }

    fun loadComments() {
        if (isLoading.value) return
        isLoading.value = true
        error.value = null
        viewModelScope.launch {
            error.value = (repository.refreshComments(storyId) as? Outcome.Failure)?.error
            isLoading.value = false
        }
    }

    fun setRead(read: Boolean) = viewModelScope.launch { repository.setRead(storyId, read) }

    fun setNote(note: String) = viewModelScope.launch { repository.setNote(storyId, note) }
}
