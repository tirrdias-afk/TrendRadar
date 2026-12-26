package kz.trendradar.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kz.trendradar.app.domain.Category

/** API кэші. [feedRank] - лентадағы орны, лентада жоқ жазбада null. */
@Entity(tableName = "stories", indices = [Index("feedRank")])
data class StoryEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val url: String?,
    val author: String,
    val points: Int,
    val commentCount: Int,
    val createdAt: Long,
    val text: String?,
    val category: Category,
    val feedRank: Int?,
    val cachedAt: Long,
)

/** Пайдаланушының өз дерегі. Лента жаңарғанда өшіп кетпеуі үшін кэштен бөлек кестеде. */
@Entity(
    tableName = "saved",
    foreignKeys = [ForeignKey(
        entity = StoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["storyId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class SavedEntity(
    @PrimaryKey val storyId: Long,
    val savedAt: Long,
    val isRead: Boolean = false,
    val note: String = "",
)

/** Пікірлер ағашы жазық тізім ретінде сақталады: [position] - реті, [depth] - жауап деңгейі. */
@Entity(
    tableName = "comments",
    indices = [Index("storyId")],
    foreignKeys = [ForeignKey(
        entity = StoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["storyId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class CommentEntity(
    @PrimaryKey val id: Long,
    val storyId: Long,
    val author: String,
    val html: String,
    val depth: Int,
    val position: Int,
)

/** Радар есептейтін соңғы 14 күннің танымал жазбалары. */
@Entity(tableName = "trend_stories")
data class TrendStoryEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val url: String?,
    val author: String,
    val points: Int,
    val commentCount: Int,
    val createdAt: Long,
    val text: String?,
    val category: Category,
    val fetchedAt: Long,
)

/** stories LEFT JOIN saved нәтижесі. */
data class StoryRow(
    @Embedded val story: StoryEntity,
    @ColumnInfo(name = "s_saved") val isSaved: Boolean,
    @ColumnInfo(name = "s_read") val isRead: Boolean,
    @ColumnInfo(name = "s_note") val note: String,
)
