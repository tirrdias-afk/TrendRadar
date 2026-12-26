package kz.trendradar.app.domain

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Шарды таңбалармен салады (ортографиялық проекция). Android-қа тәуелді емес.
 * Әр таңба үшін: экран нүктесі -> шар бетіндегі нүкте -> ендік пен бойлық -> WorldMap.
 * Түсі бөлек болғандықтан су, құрлық және таңдалған құрлық үш бөлек қабатқа жазылады.
 */
class AsciiGlobe(val columns: Int, val rows: Int) {
    val water = Array(rows) { CharArray(columns) }
    val land = Array(rows) { CharArray(columns) }
    val selected = Array(rows) { CharArray(columns) }

    fun render(centerLat: Double, centerLon: Double, selectedRegion: Region?) {
        val sinLat = sin(centerLat * RAD)
        val cosLat = cos(centerLat * RAD)
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                water[row][column] = ' '
                land[row][column] = ' '
                selected[row][column] = ' '
                val x = xOf(column + 0.5)
                val y = yOf(row + 0.5)
                val squared = x * x + y * y
                if (squared > 1) continue
                val z = sqrt(1 - squared)
                val code = WorldMap.at(latitude(y, z, sinLat, cosLat), longitude(x, y, z, sinLat, cosLat, centerLon))
                // Жарық жоғарғы сол жақтан түседі: беті жарыққа қараған сайын таңба қоюланады.
                val light = (-0.45 * x + 0.45 * y + 0.77 * z).coerceIn(0.0, 1.0)
                when {
                    code == WorldMap.WATER -> water[row][column] = shade(WATER_RAMP, light)
                    selectedRegion != null && code == selectedRegion.mapCode ->
                        selected[row][column] = shade(LAND_RAMP, light)
                    else -> land[row][column] = shade(LAND_RAMP, light)
                }
            }
        }
    }

    /** Басылған нүктедегі құрлық. [fx], [fy] - шар аумағындағы орны, 0..1. Су немесе шардан тыс болса, null. */
    fun regionAt(fx: Double, fy: Double, centerLat: Double, centerLon: Double): Region? {
        val x = xOf(fx * columns)
        val y = yOf(fy * rows)
        val squared = x * x + y * y
        if (squared > 1) return null
        val z = sqrt(1 - squared)
        val sinLat = sin(centerLat * RAD)
        val cosLat = cos(centerLat * RAD)
        return Region.fromMap(
            WorldMap.at(latitude(y, z, sinLat, cosLat), longitude(x, y, z, sinLat, cosLat, centerLon))
        )
    }

    private fun xOf(column: Double) = 2 * column / columns - 1
    private fun yOf(row: Double) = 1 - 2 * row / rows

    private fun latitude(y: Double, z: Double, sinLat: Double, cosLat: Double) =
        asin((z * sinLat + y * cosLat).coerceIn(-1.0, 1.0)) / RAD

    private fun longitude(x: Double, y: Double, z: Double, sinLat: Double, cosLat: Double, centerLon: Double) =
        centerLon + atan2(x, z * cosLat - y * sinLat) / RAD

    private fun shade(ramp: String, light: Double) = ramp[(light * ramp.length).toInt().coerceAtMost(ramp.lastIndex)]

    companion object {
        private const val RAD = PI / 180
        private const val WATER_RAMP = "...::"
        private const val LAND_RAMP = "-=+*#%@"

        /** Екі бойлық арасындағы ең қысқа бұрылыс, -180..180. */
        fun shortestTurn(from: Double, to: Double): Double = ((to - from) % 360 + 540) % 360 - 180
    }
}
