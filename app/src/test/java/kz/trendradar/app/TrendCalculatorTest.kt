package kz.trendradar.app

import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.Story
import kz.trendradar.app.domain.TrendCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendCalculatorTest {
    private val day = 86_400L
    private val now = 100 * day

    private fun story(id: Long, daysAgo: Long, category: Category = Category.AI, points: Int = 100) =
        Story(id, "t$id", null, "a", points, 0, now - daysAgo * day, null, category)

    @Test
    fun `compares last week with previous week`() {
        val trend = TrendCalculator.calculate(
            listOf(story(1, 1), story(2, 2), story(3, 6), story(4, 8), story(5, 13)), now,
        ).single()
        assertEquals(3, trend.current)
        assertEquals(2, trend.previous)
        assertEquals(50, trend.changePercent)
    }

    @Test
    fun `no previous stories gives null instead of division by zero`() {
        assertNull(TrendCalculator.calculate(listOf(story(1, 1)), now).single().changePercent)
    }

    @Test
    fun `exactly seven days ago belongs to previous week only`() {
        val trend = TrendCalculator.calculate(listOf(story(1, 7)), now).single()
        assertEquals(0, trend.current)
        assertEquals(1, trend.previous)
    }

    @Test
    fun `top stories come from this week and are sorted by points`() {
        val trend = TrendCalculator.calculate(
            listOf(
                story(1, 1, points = 10), story(2, 1, points = 40), story(3, 1, points = 30),
                story(4, 1, points = 20), story(5, 9, points = 999),
            ), now,
        ).single()
        assertEquals(listOf(2L, 3L, 4L), trend.topStories.map { it.id })
    }

    @Test
    fun `empty input and OTHER give no trends`() {
        assertTrue(TrendCalculator.calculate(emptyList(), now).isEmpty())
        assertTrue(TrendCalculator.calculate(listOf(story(1, 1, Category.OTHER)), now).isEmpty())
    }
}
