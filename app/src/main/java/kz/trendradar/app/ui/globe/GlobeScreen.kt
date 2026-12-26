package kz.trendradar.app.ui.globe

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kz.trendradar.app.R
import kz.trendradar.app.domain.Region
import kz.trendradar.app.domain.RegionBrief
import kz.trendradar.app.domain.Story
import kz.trendradar.app.ui.common.ContentMaxWidth
import kz.trendradar.app.ui.common.label
import kz.trendradar.app.ui.common.storyMeta

private const val TOUR_STEP_MS = 7_000L

@Composable
fun GlobeScreen(viewModel: GlobeViewModel, onOpen: (Story) -> Unit, onEnterFeed: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val globe = rememberGlobeState()
    var region by rememberSaveable { mutableStateOf(Region.EUROPE) }
    // Автотур пайдаланушы шарды немесе құрлықты өзі басқанша жүреді.
    var touring by rememberSaveable { mutableStateOf(true) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(region) { globe.flyTo(region) }
    LaunchedEffect(touring) {
        globe.drifting = touring
        if (touring) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(TOUR_STEP_MS)
                    region = Region.entries[(region.ordinal + 1) % Region.entries.size]
                }
            }
        }
    }
    val select: (Region) -> Unit = {
        touring = false
        if (it == region) globe.flyTo(it) else region = it
    }

    val planet: @Composable (Modifier) -> Unit = { modifier ->
        GlobeView(
            state = globe,
            selected = region,
            waterColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
            landColor = MaterialTheme.colorScheme.primary,
            selectedColor = MaterialTheme.colorScheme.tertiary,
            description = stringResource(R.string.globe_description, stringResource(region.label)),
            onRegionTap = select,
            onDrag = { touring = false },
            modifier = modifier,
        )
    }
    val info: @Composable () -> Unit = {
        RegionChips(region, select)
        Brief(region, state, viewModel::refresh, onOpen)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (LocalConfiguration.current.screenHeightDp < 480) {
            Row(Modifier.safeDrawingPadding().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                planet(Modifier.fillMaxHeight().padding(vertical = 8.dp))
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { info() }
                    EnterButton(onEnterFeed)
                }
            }
        } else {
            Column(Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.weight(1f).widthIn(max = ContentMaxWidth).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.globe_title),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp),
                    )
                    planet(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).widthIn(max = 420.dp).fillMaxWidth())
                    info()
                }
                EnterButton(onEnterFeed)
            }
        }
    }
}

@Composable
private fun EnterButton(onClick: () -> Unit) {
    Button(
        onClick,
        Modifier.padding(horizontal = 20.dp, vertical = 12.dp).widthIn(max = 420.dp).fillMaxWidth().height(52.dp),
    ) { Text(stringResource(R.string.globe_enter), style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun RegionChips(selected: Region, onSelect: (Region) -> Unit) {
    val listState = rememberLazyListState()
    LaunchedEffect(selected) { listState.animateScrollToItem(selected.ordinal) }
    LazyRow(
        Modifier.fillMaxWidth(),
        state = listState,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(Region.entries) { region ->
            FilterChip(region == selected, { onSelect(region) }, { Text(stringResource(region.label)) })
        }
    }
}

@Composable
private fun Brief(region: Region, state: GlobeUiState, onRetry: () -> Unit, onOpen: (Story) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        val brief = state.briefs[region]
        val hasData = state.briefs.values.any { it.count > 0 }
        when {
            hasData && brief != null -> Crossfade(brief, label = "brief") { BriefText(it, onOpen) }
            state.error != null -> Column {
                Text(stringResource(state.error.label), style = MaterialTheme.typography.bodyLarge)
                TextButton(onRetry) { Text(stringResource(R.string.retry)) }
            }
            else -> Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun BriefText(brief: RegionBrief, onOpen: (Story) -> Unit) {
    val name = stringResource(brief.region.label)
    val summary = when {
        brief.count == 0 -> stringResource(R.string.globe_none, name)
        brief.mainCategory == null -> stringResource(R.string.globe_count, name, brief.count)
        else -> stringResource(R.string.globe_summary, name, brief.count, stringResource(brief.mainCategory.label))
    }
    Column(Modifier.fillMaxWidth()) {
        Text(summary, style = MaterialTheme.typography.bodyLarge)
        brief.topStories.forEach { story ->
            Surface(
                onClick = { onOpen(story) },
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        story.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        storyMeta(story),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}
