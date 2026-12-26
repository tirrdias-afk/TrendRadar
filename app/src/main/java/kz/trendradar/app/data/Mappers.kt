package kz.trendradar.app.data

import kz.trendradar.app.data.local.CommentEntity
import kz.trendradar.app.data.local.StoryEntity
import kz.trendradar.app.data.local.StoryRow
import kz.trendradar.app.data.local.TrendStoryEntity
import kz.trendradar.app.data.remote.HitDto
import kz.trendradar.app.data.remote.HnItemDto
import kz.trendradar.app.data.remote.ThreadDto
import kz.trendradar.app.domain.CategoryClassifier
import kz.trendradar.app.domain.Comment
import kz.trendradar.app.domain.Story

/** Өшірілген немесе тақырыбы жоқ жазбаға null қайтарады. */
fun HnItemDto.toStory(): Story? {
    if (deleted || dead || title.isNullOrBlank()) return null
    return Story(
        id = id, title = title, url = url?.ifBlank { null }, author = by.orEmpty(), points = score,
        commentCount = descendants, createdAt = time, text = text,
        category = CategoryClassifier.classify(title),
    )
}

fun HitDto.toStory(): Story? {
    val storyId = id.toLongOrNull() ?: return null
    if (title.isNullOrBlank()) return null
    return Story(
        id = storyId, title = title, url = url?.ifBlank { null }, author = author.orEmpty(),
        points = points ?: 0, commentCount = commentCount ?: 0, createdAt = createdAt, text = text,
        category = CategoryClassifier.classify(title),
    )
}

fun Story.toEntity(rank: Int?, cachedAt: Long) = StoryEntity(
    id, title, url, author, points, commentCount, createdAt, text, category, rank, cachedAt,
)

fun Story.toTrendEntity(fetchedAt: Long) = TrendStoryEntity(
    id, title, url, author, points, commentCount, createdAt, text, category, fetchedAt,
)

fun StoryRow.toStory() = Story(
    id = story.id, title = story.title, url = story.url, author = story.author, points = story.points,
    commentCount = story.commentCount, createdAt = story.createdAt, text = story.text,
    category = story.category, isSaved = isSaved, isRead = isRead, note = note,
)

fun TrendStoryEntity.toStory() =
    Story(id, title, url, author, points, commentCount, createdAt, text, category)

fun CommentEntity.toComment() = Comment(id, author, html, depth)

/**
 * Пікірлер ағашын экрандағы ретімен жазық тізімге айналдырады (тереңдік бойынша айналып өту).
 * Өшірілген пікір көрсетілмейді, бірақ оның жауаптары сақталады.
 */
fun ThreadDto.flattenComments(limit: Int): List<CommentEntity> {
    val result = mutableListOf<CommentEntity>()
    fun visit(node: ThreadDto, depth: Int) {
        if (result.size >= limit) return
        val visible = !node.text.isNullOrBlank() && node.author != null
        if (visible) {
            result += CommentEntity(node.id, id, node.author, node.text, depth, result.size)
        }
        node.children.forEach { visit(it, if (visible) depth + 1 else depth) }
    }
    children.forEach { visit(it, 0) }
    return result
}
