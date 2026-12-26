package kz.trendradar.app.ui.radar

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
import kz.trendradar.app.domain.Trend

data class RadarUiState(
    val trends: List<Trend> = emptyList(),
    val isRefreshing: Boolean = true,
    val error: AppError? = null,
    val updatedAt: Long? = null,
)

class RadarViewModel(private val repository: StoryRepository) : ViewModel() {
    private val isRefreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<AppError?>(null)

    val state: StateFlow<RadarUiState> = combine(repository.trends, isRefreshing, error) { report, busy, err ->
        RadarUiState(report.trends, busy, err, report.updatedAt)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RadarUiState())

    init {
        refresh()
    }

    fun refresh() {
        if (isRefreshing.value) return
        isRefreshing.value = true
        error.value = null
        viewModelScope.launch {
            error.value = (repository.refreshTrends() as? Outcome.Failure)?.error
            isRefreshing.value = false
        }
    }
}
