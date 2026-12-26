package kz.trendradar.app.domain

import java.time.Duration
import java.time.LocalDateTime

object Digest {
    const val SIZE = 5
    const val HOUR = 9
    private const val DAY_SECONDS = 24 * 60 * 60L

    /** Соңғы тәуліктің ең көп ұпай жинаған жазбалары. Ондай болмаса, лентадағы ең үздіктері. */
    fun pick(stories: List<Story>, now: Long): List<Story> {
        val fresh = stories.filter { it.createdAt > now - DAY_SECONDS }
        return fresh.ifEmpty { stories }.sortedByDescending { it.points }.take(SIZE)
    }

    /** Келесі [HOUR]:00 уақытына дейін қанша қалды. */
    fun delayUntilNext(now: LocalDateTime): Duration {
        var next = now.toLocalDate().atTime(HOUR, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }
}
