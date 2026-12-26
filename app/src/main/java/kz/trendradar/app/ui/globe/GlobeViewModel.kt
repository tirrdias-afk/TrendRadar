package kz.trendradar.app.ui.globe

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
import kz.trendradar.app.domain.Outcome
import kz.trendradar.app.domain.Region
import kz.trendradar.app.domain.RegionBrief

data class GlobeUiState(
    val briefs: Map<Region, RegionBrief> = emptyMap(),
    val isLoading: Boolean = true,
    val error: AppError? = null,
)

class GlobeViewModel(private val repository: StoryRepository) : ViewModel() {
    private val isLoading = MutableStateFlow(false)
    private val error = MutableStateFlow<AppError?>(null)

    val state: StateFlow<GlobeUiState> = combine(repository.world, isLoading, error) { briefs, loading, err ->
        GlobeUiState(briefs.associateBy { it.region }, loading, err)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GlobeUiState())

    init {
        refresh()
    }

    fun refresh() {
        if (isLoading.value) return
        isLoading.value = true
        error.value = null
        viewModelScope.launch {
            error.value = (repository.refreshTrends() as? Outcome.Failure)?.error
            isLoading.value = false
        }
    }
}
