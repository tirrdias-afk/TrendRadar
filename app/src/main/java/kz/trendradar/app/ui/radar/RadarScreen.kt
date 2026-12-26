package kz.trendradar.app.ui.radar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.trendradar.app.R
import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.Story
import kz.trendradar.app.domain.Trend
import kz.trendradar.app.ui.common.CacheBanner
import kz.trendradar.app.ui.common.ContentMaxWidth
import kz.trendradar.app.ui.common.LoadingState
import kz.trendradar.app.ui.common.MessageState
import kz.trendradar.app.ui.common.label
import kz.trendradar.app.ui.common.storyMeta

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarScreen(viewModel: RadarViewModel, onOpen: (Story) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var expanded by rememberSaveable { mutableStateOf<Category?>(null) }
    val error = state.error
    val hasData = state.trends.isNotEmpty()

    Column(Modifier.fillMaxSize()) {
        if (error != null && hasData) CacheBanner(error, state.updatedAt, viewModel::refresh)
        PullToRefreshBox(state.isRefreshing && hasData, viewModel::refresh, Modifier.fillMaxSize()) {
            when {
                hasData -> {
                    val max = state.trends.maxOf { maxOf(it.current, it.previous) }.coerceAtLeast(1)
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        item { RadarHeader() }
                        items(state.trends, key = { it.category }) { trend ->
                            TrendRow(
                                trend, max,
                                isExpanded = expanded == trend.category,
                                onToggle = { expanded = trend.category.takeIf { it != expanded } },
                                onOpen = onOpen,
                            )
                        }
                    }
                }
                error != null -> MessageState(stringResource(error.label), onRetry = viewModel::refresh)
                else -> LoadingState()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RadarHeader() {
    Column(
        Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
    ) {
        Text(stringResource(R.string.radar_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.radar_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LegendItem(MaterialTheme.colorScheme.primary, stringResource(R.string.radar_this_week))
            LegendItem(MaterialTheme.colorScheme.outline, stringResource(R.string.radar_last_week))
        }
    }
}

@Composable
private fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(12.dp).background(color, RoundedCornerShape(3.dp)))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TrendRow(trend: Trend, max: Int, isExpanded: Boolean, onToggle: () -> Unit, onOpen: (Story) -> Unit) {
    val name = stringResource(trend.category.label)
    val description = stringResource(R.string.radar_row_description, name, trend.current, trend.previous)
    Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(R.string.radar_expand), onClick = onToggle)
                .semantics { contentDescription = description }
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    changeText(trend),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (trend.current > trend.previous) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Bar(trend.current, max, 14, MaterialTheme.colorScheme.primary)
            Bar(trend.previous, max, 6, MaterialTheme.colorScheme.outline)
        }
        AnimatedVisibility(isExpanded) {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)) {
                Text(
                    stringResource(R.string.radar_top),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, top = 14.dp),
                )
                trend.topStories.forEach { story ->
                    Column(
                        Modifier.fillMaxWidth().clickable { onOpen(story) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text(story.title, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            storyMeta(story),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun changeText(trend: Trend): String {
    val change = trend.changePercent ?: return stringResource(R.string.radar_new)
    return if (change > 0) "+$change%" else "$change%".replace('-', '\u2212')
}

@Composable
private fun Bar(value: Int, max: Int, heightDp: Int, color: Color) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.weight(1f)) {
            Box(
                Modifier
                    .fillMaxWidth((value.toFloat() / max).coerceIn(0.005f, 1f))
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color),
            )
        }
        Text(value.toString(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.widthIn(min = 28.dp))
    }
}
