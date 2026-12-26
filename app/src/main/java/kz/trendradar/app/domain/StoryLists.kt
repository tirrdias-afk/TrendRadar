package kz.trendradar.app.domain

enum class FeedSort { RANK, POINTS, NEWEST }

/** RANK - HackerNews берген рет, сондықтан тізім өзгермейді. */
fun List<Story>.sortedBy(sort: FeedSort): List<Story> = when (sort) {
    FeedSort.RANK -> this
    FeedSort.POINTS -> sortedByDescending { it.points }
    FeedSort.NEWEST -> sortedByDescending { it.createdAt }
}

/** Тақырыптан және пайдаланушы жазбасынан іздейді, үлкен-кіші әріпті ажыратпайды. */
fun Story.matches(query: String): Boolean {
    val text = query.trim()
    return title.contains(text, ignoreCase = true) || note.contains(text, ignoreCase = true)
}
