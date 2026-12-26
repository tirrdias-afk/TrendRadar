package kz.trendradar.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [StoryEntity::class, SavedEntity::class, CommentEntity::class, TrendStoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun storyDao(): StoryDao
}
