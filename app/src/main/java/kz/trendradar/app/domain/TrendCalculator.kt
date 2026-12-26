package kz.trendradar.app.domain

data class Trend(
    val category: Category,
    val current: Int,
    val previous: Int,
    val topStories: List<Story>,
) {
    /** Алдыңғы аптамен салыстырғандағы өзгеріс, пайызбен. Бұрын жазба болмаса, null. */
    val changePercent: Int?
        get() = if (previous == 0) null else Math.round((current - previous) * 100f / previous)
}

object TrendCalculator {
    const val WEEK_SECONDS = 7 * 24 * 60 * 60L

    /**
     * Соңғы 7 күнді оның алдындағы 7 күнмен салыстырады.
     * [now] - дерек жүктелген сәт (секунд). Офлайнда да сандар өзгермеуі үшін ағымдағы уақыт алынбайды.
     */
    fun calculate(stories: List<Story>, now: Long): List<Trend> {
        val weekAgo = now - WEEK_SECONDS
        val twoWeeksAgo = weekAgo - WEEK_SECONDS
        return stories
            .filter { it.category != Category.OTHER }
            .groupBy { it.category }
            .map { (category, items) ->
                val current = items.filter { it.createdAt in (weekAgo + 1)..now }
                Trend(
                    category = category,
                    current = current.size,
                    previous = items.count { it.createdAt in (twoWeeksAgo + 1)..weekAgo },
                    topStories = current.sortedByDescending { it.points }.take(3),
                )
            }
            .sortedByDescending { it.current }
    }
}
