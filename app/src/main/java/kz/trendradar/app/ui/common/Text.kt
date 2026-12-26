package kz.trendradar.app.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import kz.trendradar.app.R
import kz.trendradar.app.data.Palette
import kz.trendradar.app.domain.AppError
import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.FeedSort
import kz.trendradar.app.domain.Region

@get:StringRes
val Category.label: Int
    get() = when (this) {
        Category.AI -> R.string.category_ai
        Category.STARTUP -> R.string.category_startup
        Category.SECURITY -> R.string.category_security
        Category.DEV -> R.string.category_dev
        Category.SCIENCE -> R.string.category_science
        Category.OTHER -> R.string.category_other
    }

@get:StringRes
val FeedSort.label: Int
    get() = when (this) {
        FeedSort.RANK -> R.string.sort_rank
        FeedSort.POINTS -> R.string.sort_points
        FeedSort.NEWEST -> R.string.sort_newest
    }

@get:StringRes
val Palette.label: Int
    get() = when (this) {
        Palette.EMERALD -> R.string.palette_emerald
        Palette.OCEAN -> R.string.palette_ocean
        Palette.VIOLET -> R.string.palette_violet
        Palette.SUNSET -> R.string.palette_sunset
        Palette.ROSE -> R.string.palette_rose
    }

@get:StringRes
val Region.label: Int
    get() = when (this) {
        Region.EUROPE -> R.string.region_europe
        Region.ASIA -> R.string.region_asia
        Region.MIDDLE_EAST_AFRICA -> R.string.region_middle_east_africa
        Region.NORTH_AMERICA -> R.string.region_north_america
        Region.LATIN_AMERICA -> R.string.region_latin_america
        Region.OCEANIA -> R.string.region_oceania
    }

@get:StringRes
val AppError.label: Int
    get() = when (this) {
        AppError.OFFLINE -> R.string.error_offline
        AppError.TIMEOUT -> R.string.error_timeout
        AppError.SERVER -> R.string.error_server
        AppError.EMPTY -> R.string.error_empty
        AppError.UNKNOWN -> R.string.error_unknown
    }

@Composable
fun relativeTime(epochSeconds: Long): String {
    val minutes = ((System.currentTimeMillis() / 1000 - epochSeconds) / 60).coerceAtLeast(0).toInt()
    return when {
        minutes < 1 -> stringResource(R.string.time_now)
        minutes < 60 -> stringResource(R.string.time_minutes, minutes)
        minutes < 60 * 24 -> stringResource(R.string.time_hours, minutes / 60)
        minutes < 60 * 24 * 365 -> stringResource(R.string.time_days, minutes / (60 * 24))
        else -> stringResource(R.string.time_years, minutes / (60 * 24 * 365))
    }
}
