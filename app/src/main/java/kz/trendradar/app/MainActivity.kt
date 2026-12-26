package kz.trendradar.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.trendradar.app.data.ThemeMode
import kz.trendradar.app.ui.TrendRadarRoot
import kz.trendradar.app.ui.theme.TrendRadarTheme

/** AppCompatActivity қолданба ішінде тіл ауыстыру үшін керек. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as TrendRadarApp).container
        setContent {
            val appearance by container.settings.appearance.collectAsStateWithLifecycle()
            val dark = when (appearance.mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            TrendRadarTheme(dark, appearance.palette, appearance.pureBlack) { TrendRadarRoot(container) }
        }
    }
}
