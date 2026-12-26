package kz.trendradar.app

import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.Digest
import kz.trendradar.app.domain.Story
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class DigestTest {
    private val now = 1_000_000L
    private fun story(id: Long, points: Int, hoursAgo: Long) =
        Story(id, "t$id", null, "a", points, 0, now - hoursAgo * 3600, null, Category.OTHER)

    @Test
    fun `picks five best stories of the last day`() {
        val stories = (1L..7L).map { story(it, (it * 10).toInt(), 1) } + story(8, 999, 30)
        assertEquals(listOf(7L, 6L, 5L, 4L, 3L), Digest.pick(stories, now).map { it.id })
    }

    @Test
    fun `falls back to older stories when nothing is fresh`() {
        val stories = listOf(story(1, 5, 48), story(2, 9, 72))
        assertEquals(listOf(2L, 1L), Digest.pick(stories, now).map { it.id })
    }

    @Test
    fun `next run is today before nine and tomorrow after`() {
        val day = LocalDateTime.of(2026, 12, 26, 0, 0)
        assertEquals(Duration.ofHours(2), Digest.delayUntilNext(day.withHour(7)))
        assertEquals(Duration.ofHours(24), Digest.delayUntilNext(day.withHour(9)))
        assertEquals(Duration.ofHours(15), Digest.delayUntilNext(day.withHour(18)))
    }
}
