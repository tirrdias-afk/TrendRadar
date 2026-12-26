package kz.trendradar.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import kz.trendradar.app.data.Settings
import kz.trendradar.app.data.StoryRepository
import kz.trendradar.app.data.local.AppDatabase
import kz.trendradar.app.data.remote.HackerNewsApi
import kz.trendradar.app.data.remote.HnSearchApi
import kz.trendradar.app.data.remote.Network

class TrendRadarApp : Application() {
    val container by lazy { AppContainer(this) }
}

/** Қолмен жасалған DI: барлық тәуелділік бір жерде құрылады. */
class AppContainer(context: Context) {
    private val client = Network.client()
    private val database = Room.databaseBuilder(context, AppDatabase::class.java, "trend_radar.db").build()

    val settings = Settings(context)
    val repository = StoryRepository(
        hnApi = Network.api<HackerNewsApi>(HackerNewsApi.BASE_URL, client),
        searchApi = Network.api<HnSearchApi>(HnSearchApi.BASE_URL, client),
        dao = database.storyDao(),
    )
}
