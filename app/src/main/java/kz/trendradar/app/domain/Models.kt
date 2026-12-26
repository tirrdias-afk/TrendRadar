package kz.trendradar.app.domain

/** Экрандар қолданатын модель. Ол API мен Room құрылымына тәуелді емес. */
data class Story(
    val id: Long,
    val title: String,
    val url: String?,
    val author: String,
    val points: Int,
    val commentCount: Int,
    val createdAt: Long,
    val text: String?,
    val category: Category,
    val isSaved: Boolean = false,
    val isRead: Boolean = false,
    val note: String = "",
) {
    val discussionUrl: String get() = "https://news.ycombinator.com/item?id=$id"

    /** "https://www.example.com/a" -> "example.com" */
    val domain: String?
        get() = url?.substringAfter("://", "")
            ?.substringBefore('/')
            ?.substringBefore('?')
            ?.removePrefix("www.")
            ?.takeIf { it.isNotBlank() }
}

data class Comment(val id: Long, val author: String, val html: String, val depth: Int)

enum class AppError { OFFLINE, TIMEOUT, SERVER, EMPTY, UNKNOWN }

/** Желілік әрекеттің нәтижесі. Exception экранға шықпайды, тек [AppError] шығады. */
sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val error: AppError) : Outcome<Nothing>
}
