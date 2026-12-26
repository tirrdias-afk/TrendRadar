package kz.trendradar.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** Ресми HackerNews API: танымал жазбалардың реті мен мазмұны. */
interface HackerNewsApi {
    @GET("v0/topstories.json")
    suspend fun topStoryIds(): List<Long>

    @GET("v0/item/{id}.json")
    suspend fun item(@Path("id") id: Long): HnItemDto

    companion object {
        const val BASE_URL = "https://hacker-news.firebaseio.com/"
    }
}

/** HackerNews-тің Algolia іздеу API-ы: іздеу, аралық бойынша таңдау және пікірлер ағашы. */
interface HnSearchApi {
    @GET("api/v1/search?tags=story&hitsPerPage=40")
    suspend fun search(@Query("query") query: String): SearchDto

    @GET("api/v1/search_by_date?tags=story&hitsPerPage=1000")
    suspend fun popularSince(@Query("numericFilters") filters: String): SearchDto

    @GET("api/v1/items/{id}")
    suspend fun thread(@Path("id") id: Long): ThreadDto

    companion object {
        const val BASE_URL = "https://hn.algolia.com/"
    }
}

@Serializable
data class HnItemDto(
    val id: Long,
    val title: String? = null,
    val url: String? = null,
    val by: String? = null,
    val score: Int = 0,
    val descendants: Int = 0,
    val time: Long = 0,
    val text: String? = null,
    val deleted: Boolean = false,
    val dead: Boolean = false,
)

@Serializable
data class SearchDto(val hits: List<HitDto> = emptyList())

@Serializable
data class HitDto(
    @SerialName("objectID") val id: String,
    val title: String? = null,
    val url: String? = null,
    val author: String? = null,
    val points: Int? = null,
    @SerialName("num_comments") val commentCount: Int? = null,
    @SerialName("created_at_i") val createdAt: Long = 0,
    @SerialName("story_text") val text: String? = null,
)

@Serializable
data class ThreadDto(
    val id: Long,
    val author: String? = null,
    val text: String? = null,
    val children: List<ThreadDto> = emptyList(),
)
