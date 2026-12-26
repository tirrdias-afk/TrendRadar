package kz.trendradar.app.ui.globe

import android.graphics.Paint
import android.graphics.Typeface
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.first
import kz.trendradar.app.domain.AsciiGlobe
import kz.trendradar.app.domain.Region
import kotlin.math.abs
import kotlin.math.exp

/** Ғаламшардың бұрылуы. Кадр сайын есептеледі, сондықтан кез келген сәтте басқа құрлыққа бұруға болады. */
@Stable
class GlobeState(private val animated: Boolean) {
    var lat by mutableDoubleStateOf(20.0)
        private set
    var lon by mutableDoubleStateOf(-140.0)
        private set
    private var target by mutableStateOf<Region?>(null)

    /** Автотурда құрлықтар ауысқанша шар баяу айналып тұрады. */
    var drifting by mutableStateOf(false)

    fun flyTo(region: Region) {
        if (animated) {
            target = region
        } else {
            lat = region.lat
            lon = region.lon
        }
    }

    fun drag(dLon: Double, dLat: Double) {
        target = null
        lon += dLon
        lat = (lat + dLat).coerceIn(-70.0, 70.0)
    }

    suspend fun run() {
        while (true) {
            // Қозғалыс жоқ кезде кадр сұралмайды, батарея жұмсалмайды.
            snapshotFlow { target != null || (drifting && animated) }.first { it }
            var last = withFrameNanos { it }
            while (target != null || (drifting && animated)) {
                val now = withFrameNanos { it }
                if (now - last < FRAME_NANOS) continue
                step(((now - last) / 1e9).coerceAtMost(0.1))
                last = now
            }
        }
    }

    private fun step(seconds: Double) {
        val goal = target
        if (goal == null) {
            lon += DRIFT_SPEED * seconds
            return
        }
        val part = 1 - exp(-TURN_SPEED * seconds)
        val turn = AsciiGlobe.shortestTurn(lon, goal.lon)
        lon += turn * part
        lat += (goal.lat - lat) * part
        if (abs(turn) < 0.5 && abs(goal.lat - lat) < 0.5) target = null
    }

    private companion object {
        const val FRAME_NANOS = 30_000_000L
        const val DRIFT_SPEED = 2.0
        const val TURN_SPEED = 2.6
    }
}

@Composable
fun rememberGlobeState(): GlobeState {
    val resolver = LocalContext.current.contentResolver
    return remember {
        // Телефонда анимация өшірілсе, шар айналмайды, бірден керек жерге ауысады.
        val scale = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        GlobeState(animated = scale > 0f)
    }
}

@Composable
fun GlobeView(
    state: GlobeState,
    selected: Region?,
    waterColor: Color,
    landColor: Color,
    selectedColor: Color,
    description: String,
    onRegionTap: (Region) -> Unit,
    onDrag: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val globe = remember { AsciiGlobe(COLUMNS, ROWS) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) } }
    val currentTap by rememberUpdatedState(onRegionTap)
    val currentDrag by rememberUpdatedState(onDrag)
    LaunchedEffect(state) { state.run() }

    Canvas(
        modifier
            .aspectRatio(1f)
            .semantics { contentDescription = description }
            .pointerInput(state) {
                detectTapGestures { point ->
                    globe.regionAt(
                        point.x.toDouble() / size.width, point.y.toDouble() / size.height, state.lat, state.lon,
                    )?.let { currentTap(it) }
                }
            }
            .pointerInput(state) {
                detectDragGestures(onDragStart = { currentDrag() }) { change, amount ->
                    change.consume()
                    val degreesPerPixel = 130.0 / size.width
                    state.drag(-amount.x * degreesPerPixel, amount.y * degreesPerPixel)
                }
            },
    ) {
        globe.render(state.lat, state.lon, selected)
        val cellWidth = size.width / COLUMNS
        val cellHeight = size.height / ROWS
        // Моноширинді қаріпте таңба ені өлшеміне пропорционал, сондықтан торға дәл келетін өлшем табылады.
        paint.textSize = 100f
        paint.textSize = 100f * cellWidth / paint.measureText("#")
        val baseline = (cellHeight - paint.ascent() - paint.descent()) / 2
        drawIntoCanvas { canvas ->
            fun layer(lines: Array<CharArray>, color: Color) {
                paint.color = color.toArgb()
                lines.forEachIndexed { row, line ->
                    canvas.nativeCanvas.drawText(line, 0, line.size, 0f, row * cellHeight + baseline, paint)
                }
            }
            layer(globe.water, waterColor)
            layer(globe.land, landColor)
            layer(globe.selected, selectedColor)
        }
    }
}

private const val COLUMNS = 66
private const val ROWS = 38
