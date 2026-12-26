package kz.trendradar.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kz.trendradar.app.data.StoryRepository
import kz.trendradar.app.domain.Outcome
import kz.trendradar.app.domain.Story

sealed interface AppMessage {
    data class Saved(val withComments: Boolean) : AppMessage
    data class Removed(val story: Story) : AppMessage
}

/** Барлық экранға ортақ әрекеттер: сақтау, қайтару және хабарламалар. */
class AppViewModel(private val repository: StoryRepository) : ViewModel() {

    private val _messages = Channel<AppMessage>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun toggleSaved(story: Story) = viewModelScope.launch {
        if (story.isSaved) {
            repository.unsave(story.id)
            _messages.send(AppMessage.Removed(story))
        } else {
            val outcome = repository.save(story)
            _messages.send(AppMessage.Saved(withComments = outcome is Outcome.Success))
        }
    }

    /** Жазба мен "оқылды" белгісі де қайтып келеді. */
    fun restore(story: Story) = viewModelScope.launch { repository.save(story) }

    suspend fun remember(story: Story) = repository.remember(story)
}
