package kz.trendradar.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

private const val SELECT_ROW = """
    SELECT stories.*,
           saved.storyId IS NOT NULL AS s_saved,
           COALESCE(saved.isRead, 0) AS s_read,
           COALESCE(saved.note, '') AS s_note
    FROM stories LEFT JOIN saved ON saved.storyId = stories.id
"""

@Dao
interface StoryDao {

    // Лента
    @Query("$SELECT_ROW WHERE stories.feedRank IS NOT NULL ORDER BY stories.feedRank")
    fun observeFeed(): Flow<List<StoryRow>>

    @Query("$SELECT_ROW WHERE stories.id = :id")
    fun observeStory(id: Long): Flow<StoryRow?>

    @Query("$SELECT_ROW WHERE stories.title LIKE '%' || :query || '%' ORDER BY stories.points DESC LIMIT 40")
    suspend fun searchCached(query: String): List<StoryRow>

    @Upsert
    suspend fun upsertStories(stories: List<StoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(story: StoryEntity)

    @Query("UPDATE stories SET feedRank = NULL")
    suspend fun clearRanks()

    @Query(
        "DELETE FROM stories WHERE feedRank IS NULL AND cachedAt < :olderThan " +
            "AND id NOT IN (SELECT storyId FROM saved)"
    )
    suspend fun deleteStale(olderThan: Long)

    /** Бір транзакция: экран жартылай жаңарған лентаны ешқашан көрмейді. */
    @Transaction
    suspend fun replaceFeed(stories: List<StoryEntity>, staleBefore: Long) {
        clearRanks()
        upsertStories(stories)
        deleteStale(staleBefore)
    }

    // Сақталғандар
    @Query("$SELECT_ROW WHERE saved.storyId IS NOT NULL ORDER BY saved.savedAt DESC")
    fun observeSaved(): Flow<List<StoryRow>>

    @Query("SELECT storyId FROM saved")
    fun observeSavedIds(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSaved(saved: SavedEntity)

    @Query("DELETE FROM saved WHERE storyId = :id")
    suspend fun deleteSaved(id: Long)

    @Query("UPDATE saved SET isRead = :read WHERE storyId = :id")
    suspend fun setRead(id: Long, read: Boolean)

    @Query("UPDATE saved SET note = :note WHERE storyId = :id")
    suspend fun setNote(id: Long, note: String)

    // Пікірлер
    @Query("SELECT * FROM comments WHERE storyId = :storyId ORDER BY position")
    fun observeComments(storyId: Long): Flow<List<CommentEntity>>

    @Query("DELETE FROM comments WHERE storyId = :storyId")
    suspend fun deleteComments(storyId: Long)

    @Upsert
    suspend fun upsertComments(comments: List<CommentEntity>)

    @Transaction
    suspend fun replaceComments(storyId: Long, comments: List<CommentEntity>) {
        deleteComments(storyId)
        upsertComments(comments)
    }

    // Радар
    @Query("SELECT * FROM trend_stories")
    fun observeTrendStories(): Flow<List<TrendStoryEntity>>

    @Query("DELETE FROM trend_stories")
    suspend fun deleteTrendStories()

    @Upsert
    suspend fun upsertTrendStories(stories: List<TrendStoryEntity>)

    @Transaction
    suspend fun replaceTrendStories(stories: List<TrendStoryEntity>) {
        deleteTrendStories()
        upsertTrendStories(stories)
    }
}
