package kz.trendradar.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kz.trendradar.app.data.StoryRepository
import kz.trendradar.app.data.remote.HackerNewsApi
import kz.trendradar.app.data.remote.HitDto
import kz.trendradar.app.data.remote.HnItemDto
import kz.trendradar.app.data.remote.HnSearchApi
import kz.trendradar.app.data.remote.SearchDto
import kz.trendradar.app.data.remote.ThreadDto
import kz.trendradar.app.domain.AppError
import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.FeedSort
import kz.trendradar.app.ui.feed.FeedViewModel
import kz.trendradar.app.ui.feed.SearchUiState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {
    private var offline = false
    private val titles = mapOf(1L to "Rust 2.0", 2L to "New LLM", 3L to "Gardening")
    private val searches = mutableListOf<String>()

    private val hnApi = object : HackerNewsApi {
        override suspend fun topStoryIds(): List<Long> =
            if (offline) throw IOException() else titles.keys.toList()
        override suspend fun item(id: Long) = HnItemDto(id, titles.getValue(id), score = (id * 10).toInt(), time = 100 - id)
    }
    private val searchApi = object : HnSearchApi {
        override suspend fun search(query: String): SearchDto {
            searches += query
            return SearchDto(listOf(HitDto("7", "Found $query")))
        }
        override suspend fun popularSince(filters: String) = SearchDto()
        override suspend fun thread(id: Long) = ThreadDto(id)
    }

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel() = FeedViewModel(StoryRepository(hnApi, searchApi, FakeStoryDao())).also { vm ->
        backgroundScope.launch { vm.state.collect {} }
        backgroundScope.launch { vm.search.collect {} }
    }

    @Test
    fun `category filters loaded stories`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(3, vm.state.value.stories.size)
        vm.selectCategory(Category.DEV)
        advanceUntilIdle()
        assertEquals(listOf(1L), vm.state.value.stories.map { it.id })
    }

    @Test
    fun `sorting by points and back to server order`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.selectSort(FeedSort.POINTS)
        advanceUntilIdle()
        assertEquals(listOf(3L, 2L, 1L), vm.state.value.stories.map { it.id })
        vm.selectSort(FeedSort.NEWEST)
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L, 3L), vm.state.value.stories.map { it.id })
        vm.selectSort(FeedSort.RANK)
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L, 3L), vm.state.value.stories.map { it.id })
    }

    @Test
    fun `error is shown and retry recovers`() = runTest {
        offline = true
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(AppError.OFFLINE, vm.state.value.error)
        assertFalse(vm.state.value.isRefreshing)
        offline = false
        vm.refresh()
        advanceUntilIdle()
        assertEquals(null, vm.state.value.error)
        assertEquals(3, vm.state.value.stories.size)
    }

    @Test
    fun `fast typing sends only the last query`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        listOf("r", "ru", "rust").forEach {
            vm.setQuery(it)
            advanceTimeBy(100)
        }
        advanceUntilIdle()
        assertEquals(listOf("rust"), searches)
        assertEquals("Found rust", (vm.search.value as SearchUiState.Results).stories.single().title)
    }
}
