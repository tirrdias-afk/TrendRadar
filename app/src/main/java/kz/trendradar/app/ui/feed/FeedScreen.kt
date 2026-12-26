package kz.trendradar.app.ui.feed

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.trendradar.app.R
import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.FeedSort
import kz.trendradar.app.domain.Story
import kz.trendradar.app.ui.common.CacheBanner
import kz.trendradar.app.ui.common.ContentMaxWidth
import kz.trendradar.app.ui.common.LoadingState
import kz.trendradar.app.ui.common.MessageState
import kz.trendradar.app.ui.common.SearchField
import kz.trendradar.app.ui.common.StoryRowItem
import kz.trendradar.app.ui.common.label

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(viewModel: FeedViewModel, onOpen: (Story) -> Unit, onToggleSaved: (Story) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()

    BackHandler(enabled = query.isNotEmpty()) { viewModel.setQuery("") }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        SearchField(query, stringResource(R.string.search_hint), viewModel::setQuery)
        if (query.isNotBlank()) {
            SearchContent(search, query.trim(), viewModel::retrySearch, onOpen, onToggleSaved)
            return@Column
        }
        FeedControls(state.category, state.sort, viewModel::selectCategory, viewModel::selectSort)
        val error = state.error
        if (error != null && state.hasCache) CacheBanner(error, state.updatedAt, viewModel::refresh)
        PullToRefreshBox(
            isRefreshing = state.isRefreshing && state.hasCache,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.stories.isNotEmpty() -> StoryList(state.stories, onOpen, onToggleSaved)
                state.hasCache -> MessageState(stringResource(R.string.feed_category_empty))
                error != null -> MessageState(stringResource(error.label), onRetry = viewModel::refresh)
                else -> LoadingState()
            }
        }
    }
}

@Composable
private fun FeedControls(
    selected: Category?,
    sort: FeedSort,
    onSelect: (Category?) -> Unit,
    onSort: (FeedSort) -> Unit,
) {
    Row(
        Modifier
            .widthIn(max = ContentMaxWidth)
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SortMenu(sort, onSort)
        (listOf(null) + Category.entries).forEach { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(category) },
                label = { Text(stringResource(category?.label ?: R.string.category_all)) },
            )
        }
    }
}

@Composable
private fun SortMenu(sort: FeedSort, onSort: (FeedSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { open = true },
            label = { Text(stringResource(sort.label)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_sort), stringResource(R.string.sort)) },
        )
        DropdownMenu(open, onDismissRequest = { open = false }) {
            FeedSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(option.label),
                            fontWeight = if (option == sort) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        open = false
                        onSort(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun SearchContent(
    state: SearchUiState,
    query: String,
    onRetry: () -> Unit,
    onOpen: (Story) -> Unit,
    onToggleSaved: (Story) -> Unit,
) {
    when (state) {
        SearchUiState.Idle, SearchUiState.Loading -> LoadingState()
        is SearchUiState.Error -> MessageState(stringResource(state.error.label), onRetry = onRetry)
        is SearchUiState.Results ->
            if (state.stories.isEmpty()) {
                MessageState(stringResource(R.string.search_empty, query))
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (state.fromCache) {
                        Text(
                            stringResource(R.string.search_from_cache),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }
                    StoryList(state.stories, onOpen, onToggleSaved)
                }
            }
    }
}

@Composable
fun StoryList(stories: List<Story>, onOpen: (Story) -> Unit, onToggleSaved: (Story) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(stories, key = { it.id }) { story ->
            StoryRowItem(story, { onOpen(story) }, { onToggleSaved(story) })
        }
    }
}
