package kz.trendradar.app

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kz.trendradar.app.data.local.CommentEntity
import kz.trendradar.app.data.local.SavedEntity
import kz.trendradar.app.data.local.StoryDao
import kz.trendradar.app.data.local.StoryEntity
import kz.trendradar.app.data.local.StoryRow
import kz.trendradar.app.data.local.TrendStoryEntity

/** Room орнына жадтағы DAO: тест эмуляторсыз, JVM-де жүреді. */
class FakeStoryDao : StoryDao {
    val stories = MutableStateFlow<Map<Long, StoryEntity>>(emptyMap())
    val saved = MutableStateFlow<Map<Long, SavedEntity>>(emptyMap())
    val comments = MutableStateFlow<List<CommentEntity>>(emptyList())
    val trends = MutableStateFlow<List<TrendStoryEntity>>(emptyList())

    private val rows = combine(stories, saved) { all, mine -> all.values.map { it.row(mine[it.id]) } }
    private fun StoryEntity.row(s: SavedEntity?) = StoryRow(this, s != null, s?.isRead ?: false, s?.note.orEmpty())

    override fun observeFeed(): Flow<List<StoryRow>> =
        rows.map { list -> list.filter { it.story.feedRank != null }.sortedBy { it.story.feedRank } }
    override fun observeStory(id: Long) = rows.map { list -> list.firstOrNull { it.story.id == id } }
    override suspend fun searchCached(query: String) =
        stories.value.values.filter { it.title.contains(query, ignoreCase = true) }.map { it.row(saved.value[it.id]) }
    override suspend fun upsertStories(stories: List<StoryEntity>) =
        this.stories.update { it + stories.associateBy(StoryEntity::id) }
    override suspend fun insertIfAbsent(story: StoryEntity) =
        stories.update { if (story.id in it) it else it + (story.id to story) }
    override suspend fun clearRanks() =
        stories.update { all -> all.mapValues { it.value.copy(feedRank = null) } }
    override suspend fun deleteStale(olderThan: Long) = stories.update { all ->
        all.filterValues { it.feedRank != null || it.cachedAt >= olderThan || it.id in saved.value }
    }
    override fun observeSaved() =
        rows.map { list -> list.filter { it.isSaved }.sortedByDescending { saved.value[it.story.id]?.savedAt } }
    override fun observeSavedIds() = saved.map { it.keys.toList() }
    override suspend fun insertSaved(saved: SavedEntity) =
        this.saved.update { if (saved.storyId in it) it else it + (saved.storyId to saved) }
    override suspend fun deleteSaved(id: Long) = saved.update { it - id }
    override suspend fun setRead(id: Long, read: Boolean) = edit(id) { it.copy(isRead = read) }
    override suspend fun setNote(id: Long, note: String) = edit(id) { it.copy(note = note) }
    private fun edit(id: Long, change: (SavedEntity) -> SavedEntity) =
        saved.update { all -> all[id]?.let { all + (id to change(it)) } ?: all }
    override fun observeComments(storyId: Long) =
        comments.map { list -> list.filter { it.storyId == storyId }.sortedBy { it.position } }
    override suspend fun deleteComments(storyId: Long) =
        comments.update { list -> list.filterNot { it.storyId == storyId } }
    override suspend fun upsertComments(comments: List<CommentEntity>) = this.comments.update { it + comments }
    override fun observeTrendStories() = trends
    override suspend fun deleteTrendStories() { trends.value = emptyList() }
    override suspend fun upsertTrendStories(stories: List<TrendStoryEntity>) { trends.value = stories }
}
