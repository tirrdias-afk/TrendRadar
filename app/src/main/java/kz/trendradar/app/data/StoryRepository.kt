package kz.trendradar.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kz.trendradar.app.data.local.SavedEntity
import kz.trendradar.app.data.local.StoryDao
import kz.trendradar.app.data.remote.HackerNewsApi
import kz.trendradar.app.data.remote.HnSearchApi
import kz.trendradar.app.domain.AppError
import kz.trendradar.app.domain.Comment
import kz.trendradar.app.domain.Outcome
import kz.trendradar.app.domain.RegionBrief
import kz.trendradar.app.domain.Story
import kz.trendradar.app.domain.Trend
import kz.trendradar.app.domain.TrendCalculator
import kz.trendradar.app.domain.WorldBrief
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException

data class Feed(val stories: List<Story>, val updatedAt: Long?)
data class TrendReport(val trends: List<Trend>, val updatedAt: Long?)
data class SearchResult(val stories: List<Story>, val fromCache: Boolean)

/**
 * Offline-first: лента, радар және тред тек Room-нан оқылады, желі Room-ды жаңартады.
 * Іздеу ғана нәтижені тікелей API-дан алады, желі жоқта кэштен іздейді.
 * Интернет жоқ болса, refresh* функциялары қате қайтарады, ал кэш орнында қалады.
 */
class StoryRepository(
    private val hnApi: HackerNewsApi,
    private val searchApi: HnSearchApi,
    private val dao: StoryDao,
    private val nowSeconds: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    val feed: Flow<Feed> = dao.observeFeed().map { rows ->
        Feed(rows.map { it.toStory() }, rows.maxOfOrNull { it.story.cachedAt })
    }

    val saved: Flow<List<Story>> = dao.observeSaved().map { rows -> rows.map { it.toStory() } }

    val savedIds: Flow<Set<Long>> = dao.observeSavedIds().map { it.toSet() }

    val trends: Flow<TrendReport> = combine(dao.observeTrendStories(), savedIds) { rows, ids ->
        val fetchedAt = rows.maxOfOrNull { it.fetchedAt }
        val stories = rows.map { row -> row.toStory().let { it.copy(isSaved = it.id in ids) } }
        TrendReport(TrendCalculator.calculate(stories, fetchedAt ?: 0), fetchedAt)
    }

    /** Ғаламшар экранына: радар жүктеген жазбалардың құрлықтар бойынша қорытындысы. */
    val world: Flow<List<RegionBrief>> = dao.observeTrendStories().map { rows -> WorldBrief.build(rows.map { it.toStory() }) }

    fun story(id: Long): Flow<Story?> = dao.observeStory(id).map { it?.toStory() }

    fun comments(id: Long): Flow<List<Comment>> =
        dao.observeComments(id).map { list -> list.map { it.toComment() } }

    suspend fun refreshFeed(): Outcome<Unit> = safeCall {
        val ids = hnApi.topStoryIds().take(FEED_SIZE)
        val stories = loadItems(ids)
        if (stories.isEmpty()) return@safeCall Outcome.Failure(AppError.EMPTY)
        val now = nowSeconds()
        dao.replaceFeed(
            stories = stories.mapIndexed { index, story -> story.toEntity(index, now) },
            staleBefore = now - CACHE_SECONDS,
        )
        Outcome.Success(Unit)
    }

    /** Жазбалар қатар жүктеледі. Біреуі жүктелмесе, қалғаны көрсетіледі; бәрі жүктелмесе - қате. */
    private suspend fun loadItems(ids: List<Long>): List<Story> = coroutineScope {
        val results = ids.map { id ->
            async {
                try {
                    Result.success(hnApi.item(id).toStory())
                } catch (e: SerializationException) {
                    Result.success(null) // API өшірілген жазбаға "null" қайтарады
                } catch (e: IOException) {
                    Result.failure(e)
                } catch (e: HttpException) {
                    Result.failure(e)
                }
            }
        }.awaitAll()
        if (results.isNotEmpty() && results.all { it.isFailure }) throw results.first().exceptionOrNull()!!
        results.mapNotNull { it.getOrNull() }
    }

    suspend fun refreshTrends(): Outcome<Unit> = safeCall {
        val now = nowSeconds()
        val since = now - 2 * TrendCalculator.WEEK_SECONDS
        val stories = searchApi.popularSince("points>=$TREND_MIN_POINTS,created_at_i>$since")
            .hits.mapNotNull { it.toStory() }
        if (stories.isEmpty()) return@safeCall Outcome.Failure(AppError.EMPTY)
        dao.replaceTrendStories(stories.map { it.toTrendEntity(now) })
        Outcome.Success(Unit)
    }

    suspend fun refreshComments(storyId: Long): Outcome<Unit> = safeCall {
        val comments = searchApi.thread(storyId).flattenComments(COMMENT_LIMIT)
        dao.replaceComments(storyId, comments)
        Outcome.Success(Unit)
    }

    /** Желі жоқ болса, іздеу Room кэші бойынша жүреді. */
    suspend fun search(query: String): Outcome<SearchResult> {
        val remote = safeCall { Outcome.Success(searchApi.search(query).hits.mapNotNull { it.toStory() }) }
        return when (remote) {
            is Outcome.Success -> Outcome.Success(SearchResult(remote.value, fromCache = false))
            is Outcome.Failure -> {
                val cached = dao.searchCached(query).map { it.toStory() }
                if (cached.isEmpty()) remote else Outcome.Success(SearchResult(cached, fromCache = true))
            }
        }
    }

    /** Іздеу мен радардан ашылған жазба әлі Room-да болмауы мүмкін. */
    suspend fun remember(story: Story) = dao.insertIfAbsent(story.toEntity(rank = null, nowSeconds()))

    /**
     * Сақтау бірден орындалады, содан кейін пікірлер офлайн оқу үшін жүктеледі.
     * Жазба мен "оқылды" белгісі бірге жазылады, сондықтан "Қайтару" оларды жоғалтпайды.
     */
    suspend fun save(story: Story): Outcome<Unit> {
        remember(story)
        dao.insertSaved(SavedEntity(story.id, nowSeconds(), story.isRead, story.note))
        return refreshComments(story.id)
    }

    suspend fun unsave(id: Long) = dao.deleteSaved(id)

    suspend fun setRead(id: Long, read: Boolean) = dao.setRead(id, read)

    suspend fun setNote(id: Long, note: String) = dao.setNote(id, note)

    private suspend fun <T> safeCall(block: suspend () -> Outcome<T>): Outcome<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e // корутинаның тоқтатылуы - қате емес
    } catch (e: InterruptedIOException) {
        Outcome.Failure(AppError.TIMEOUT) // SocketTimeoutException де осында түседі
    } catch (e: IOException) {
        Outcome.Failure(AppError.OFFLINE)
    } catch (e: HttpException) {
        Outcome.Failure(AppError.SERVER)
    } catch (e: SerializationException) {
        Outcome.Failure(AppError.SERVER)
    }

    companion object {
        const val FEED_SIZE = 40
        const val COMMENT_LIMIT = 300
        const val TREND_MIN_POINTS = 80
        const val CACHE_SECONDS = 3 * 24 * 60 * 60L
    }
}
