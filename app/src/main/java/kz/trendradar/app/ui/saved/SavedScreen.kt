package kz.trendradar.app.ui.saved

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.trendradar.app.R
import kz.trendradar.app.domain.Story
import kz.trendradar.app.ui.common.ContentMaxWidth
import kz.trendradar.app.ui.common.LoadingState
import kz.trendradar.app.ui.common.MessageState
import kz.trendradar.app.ui.common.SearchField
import kz.trendradar.app.ui.feed.StoryList

@Composable
fun SavedScreen(viewModel: SavedViewModel, onOpen: (Story) -> Unit, onToggleSaved: (Story) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    BackHandler(enabled = query.isNotEmpty()) { viewModel.setQuery("") }
    when {
        state.isLoading -> LoadingState()
        state.total == 0 -> MessageState(stringResource(R.string.saved_empty))
        else -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            SearchField(query, stringResource(R.string.saved_search_hint), viewModel::setQuery)
            Row(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(!state.unreadOnly, { viewModel.setUnreadOnly(false) }, { Text(stringResource(R.string.filter_all)) })
                FilterChip(state.unreadOnly, { viewModel.setUnreadOnly(true) }, { Text(stringResource(R.string.filter_unread)) })
            }
            when {
                state.stories.isNotEmpty() -> StoryList(state.stories, onOpen, onToggleSaved)
                query.isNotBlank() -> MessageState(stringResource(R.string.search_empty, query.trim()))
                else -> MessageState(stringResource(R.string.saved_all_read))
            }
        }
    }
}
