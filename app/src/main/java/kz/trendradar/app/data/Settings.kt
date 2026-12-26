package kz.trendradar.app.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class Palette { EMERALD, OCEAN, VIOLET, SUNSET, ROSE }

data class Appearance(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val palette: Palette = Palette.EMERALD,
    val pureBlack: Boolean = false,
)

/** Тілді AppCompat сақтайды, сондықтан мұнда тек көрініс пен дайджест бар. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _appearance = MutableStateFlow(
        Appearance(
            mode = read(KEY_MODE, ThemeMode.SYSTEM),
            palette = read(KEY_PALETTE, Palette.EMERALD),
            pureBlack = prefs.getBoolean(KEY_BLACK, false),
        )
    )
    val appearance: StateFlow<Appearance> = _appearance.asStateFlow()

    private val _digest = MutableStateFlow(prefs.getBoolean(KEY_DIGEST, false))
    val digest: StateFlow<Boolean> = _digest.asStateFlow()

    fun setAppearance(value: Appearance) {
        prefs.edit {
            putString(KEY_MODE, value.mode.name)
            putString(KEY_PALETTE, value.palette.name)
            putBoolean(KEY_BLACK, value.pureBlack)
        }
        _appearance.value = value
    }

    private val _showGlobe = MutableStateFlow(prefs.getBoolean(KEY_GLOBE, true))
    val showGlobe: StateFlow<Boolean> = _showGlobe.asStateFlow()

    fun setShowGlobe(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_GLOBE, enabled) }
        _showGlobe.value = enabled
    }

    fun setDigest(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DIGEST, enabled) }
        _digest.value = enabled
    }

    private inline fun <reified T : Enum<T>> read(key: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == prefs.getString(key, null) } ?: default

    private companion object {
        const val KEY_MODE = "theme"
        const val KEY_PALETTE = "palette"
        const val KEY_BLACK = "pure_black"
        const val KEY_GLOBE = "show_globe"
        const val KEY_DIGEST = "digest"
    }
}
