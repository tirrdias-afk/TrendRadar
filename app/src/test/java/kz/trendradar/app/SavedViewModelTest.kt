package kz.trendradar.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kz.trendradar.app.data.StoryRepository
import kz.trendradar.app.data.remote.HackerNewsApi
import kz.trendradar.app.data.remote.HnItemDto
import kz.trendradar.app.data.remote.HnSearchApi
import kz.trendradar.app.data.remote.SearchDto
import kz.trendradar.app.data.remote.ThreadDto
import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.Story
import kz.trendradar.app.ui.saved.SavedViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SavedViewModelTest {
    private val hnApi = object : HackerNewsApi {
        override suspend fun topStoryIds() = emptyList<Long>()
        override suspend fun item(id: Long) = HnItemDto(id)
    }
    private val searchApi = object : HnSearchApi {
        override suspend fun search(query: String) = SearchDto()
        override suspend fun popularSince(filters: String) = SearchDto()
        override suspend fun thread(id: Long) = ThreadDto(id)
    }

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun story(id: Long, title: String, note: String = "", isRead: Boolean = false) =
        Story(id, title, null, "ann", 1, 0, 1, null, Category.OTHER, isRead = isRead, note = note)

    @Test
    fun `search covers title and note and combines with unread filter`() = runTest {
        val repository = StoryRepository(hnApi, searchApi, FakeStoryDao())
        repository.save(story(1, "Rust news"))
        repository.save(story(2, "Startup story", note = "rust үшін мысал", isRead = true))
        repository.save(story(3, "Space"))
        val vm = SavedViewModel(repository)
        backgroundScope.launch { vm.state.collect {} }

        vm.setQuery(" RUST ")
        advanceUntilIdle()
        assertEquals(setOf(1L, 2L), vm.state.value.stories.map { it.id }.toSet())
        assertEquals(3, vm.state.value.total)

        vm.setUnreadOnly(true)
        advanceUntilIdle()
        assertEquals(listOf(1L), vm.state.value.stories.map { it.id })
    }
}
