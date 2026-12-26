package kz.trendradar.app

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kz.trendradar.app.data.StoryRepository
import kz.trendradar.app.data.remote.HackerNewsApi
import kz.trendradar.app.data.remote.HnSearchApi
import kz.trendradar.app.data.remote.Network
import kz.trendradar.app.domain.AppError
import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.Outcome
import kz.trendradar.app.domain.Story
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/** Нағыз Retrofit жергілікті MockWebServer-ге сұрау жібереді, сондықтан JSON талдау да тексеріледі. */
class StoryRepositoryTest {
    private val server = MockWebServer()
    private val dao = FakeStoryDao()
    private val routes = mutableMapOf<String, MockResponse>()
    private var now = 1_000_000L
    private lateinit var repository: StoryRepository

    private val story = Story(1, "Rust news", null, "ann", 5, 2, 10, null, Category.DEV)

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                routes[request.url.encodedPath] ?: MockResponse(code = 404)
        }
        server.start()
        val client = Network.client(timeoutSeconds = 1)
        val url = server.url("/").toString()
        repository = StoryRepository(
            Network.api<HackerNewsApi>(url, client), Network.api<HnSearchApi>(url, client), dao, { now },
        )
    }

    @After
    fun tearDown() = server.close()

    private fun feed(vararg ids: Long) {
        routes["/v0/topstories.json"] = MockResponse(body = ids.joinToString(",", "[", "]"))
        ids.forEach {
            routes["/v0/item/$it.json"] =
                MockResponse(body = """{"id":$it,"title":"Story $it","by":"ann","score":7,"time":10,"kids":[9]}""")
        }
    }

    private fun assertError(expected: AppError, outcome: Outcome<*>) =
        assertEquals(Outcome.Failure(expected), outcome)

    @Test
    fun `feed keeps server order`() = runBlocking {
        feed(3, 1, 2)
        assertTrue(repository.refreshFeed() is Outcome.Success)
        assertEquals(listOf(3L, 1L, 2L), repository.feed.first().stories.map { it.id })
    }

    @Test
    fun `deleted item returned as null is skipped`() = runBlocking {
        feed(1, 2)
        routes["/v0/item/2.json"] = MockResponse(body = "null")
        assertTrue(repository.refreshFeed() is Outcome.Success)
        assertEquals(listOf(1L), repository.feed.first().stories.map { it.id })
    }

    @Test
    fun `offline keeps cached feed`() = runBlocking {
        feed(1, 2)
        repository.refreshFeed()
        server.close()
        assertError(AppError.OFFLINE, repository.refreshFeed())
        assertEquals(2, repository.feed.first().stories.size)
    }

    @Test
    fun `empty response is an error and keeps cache`() = runBlocking {
        feed(1)
        repository.refreshFeed()
        routes["/v0/topstories.json"] = MockResponse(body = "[]")
        assertError(AppError.EMPTY, repository.refreshFeed())
        assertEquals(1, repository.feed.first().stories.size)
    }

    @Test
    fun `slow server gives timeout`() = runBlocking {
        routes["/v0/topstories.json"] =
            MockResponse.Builder().body("[1]").headersDelay(3, TimeUnit.SECONDS).build()
        assertError(AppError.TIMEOUT, repository.refreshFeed())
    }

    @Test
    fun `http 500 and broken json give server error`() = runBlocking {
        routes["/v0/topstories.json"] = MockResponse(code = 500)
        assertError(AppError.SERVER, repository.refreshFeed())
        routes["/v0/topstories.json"] = MockResponse(body = "<html>")
        assertError(AppError.SERVER, repository.refreshFeed())
    }

    @Test
    fun `saved story with note survives feed refresh and cache cleanup`() = runBlocking {
        feed(1, 2)
        repository.refreshFeed()
        repository.save(repository.feed.first().stories.first())
        repository.setNote(1, "important")
        now += StoryRepository.CACHE_SECONDS + 1
        feed(3)
        repository.refreshFeed()
        assertEquals(setOf(1L, 3L), dao.stories.value.keys)
        assertEquals("important", repository.saved.first().single().note)
    }

    @Test
    fun `saving downloads comments as flat tree without deleted ones`() = runBlocking {
        routes["/api/v1/items/1"] = MockResponse(
            body = """{"id":1,"author":"ann","children":[
                {"id":10,"author":"bob","text":"A","children":[{"id":11,"author":"kim","text":"B","children":[]}]},
                {"id":12,"author":null,"text":null,"children":[{"id":13,"author":"lee","text":"C","children":[]}]}]}"""
        )
        assertTrue(repository.save(story) is Outcome.Success)
        val comments = repository.comments(1).first()
        assertEquals(listOf(10L, 11L, 13L), comments.map { it.id })
        assertEquals(listOf(0, 1, 0), comments.map { it.depth })
    }

    @Test
    fun `offline save still stores the story`() = runBlocking {
        server.close()
        assertError(AppError.OFFLINE, repository.save(story))
        assertEquals(listOf(1L), repository.saved.first().map { it.id })
    }

    @Test
    fun `undo restores note and read mark even offline`() = runBlocking {
        server.close()
        repository.save(story)
        repository.setNote(1, "exam")
        repository.setRead(1, true)
        val before = repository.saved.first().single()
        repository.unsave(1)
        assertTrue(repository.saved.first().isEmpty())
        repository.save(before)
        assertEquals(before, repository.saved.first().single())
    }

    @Test
    fun `search falls back to cache when offline`() = runBlocking {
        repository.remember(story)
        server.close()
        val found = repository.search("rust") as Outcome.Success
        assertTrue(found.value.fromCache)
        assertEquals(listOf(1L), found.value.stories.map { it.id })
        assertError(AppError.OFFLINE, repository.search("nothing here"))
    }
}
