package bg.anastasov.unes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private fun c(cx: Float, cy: Float, r: Float) = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

/** Иконки в стил линия 24×24, рисувани с Canvas. */
object Ic {
    val HOME = "M4 11l8-6 8 6v8a1 1 0 0 1-1 1h-4v-5h-6v5H5a1 1 0 0 1-1-1z"
    val MOON = "M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5Z"
    val BOOK = "M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2zM4 21a2 2 0 0 1 2-2h13"
    val USER = c(12f, 8f, 4f) + "M4 21c0-4 3.6-7 8-7s8 3 8 7"
    val BELL = "M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 20a2 2 0 0 0 4 0"
    val CHEV = "M9 5l7 7-7 7"
    val BACK = "M15 5l-7 7 7 7"
    val CHECK = "M5 12.5l4.5 4.5L19 7.5"
    val LAMP = "M8 3h8l3 8H5zM12 11v8M8 21h8"
    val CUP = "M4 9h12v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM16 11h1.5a2.5 2.5 0 0 1 0 5H16M8 3v3M12 3v3"
    val DROP = "M12 3s6 7 6 11a6 6 0 0 1-12 0c0-4 6-11 6-11z"
    val PHONE = "M9.5 3h5A2.5 2.5 0 0 1 17 5.5v13a2.5 2.5 0 0 1-2.5 2.5h-5A2.5 2.5 0 0 1 7 18.5v-13A2.5 2.5 0 0 1 9.5 3zM11 18h2"
    val PAUSE = "M9 5v14M15 5v14"
    val PLAY = "M7 4.5l12 7.5-12 7.5z"
    val NEXT = "M6 5l9 7-9 7zM18 5v14"
    val PREV = "M18 5l-9 7 9 7zM6 5v14"
    val MUSIC = "M9 18V5l11-2v13" + c(6.5f, 18f, 2.5f) + c(17.5f, 16f, 2.5f)
    val SUN = c(12f, 12f, 4.5f) + "M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22M4.9 4.9l1.8 1.8M17.3 17.3l1.8 1.8M4.9 19.1l1.8-1.8M17.3 6.7l1.8-1.8"
    val HEART = "M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.5-7 10-7 10Z"
    val WAVE = "M3 12h3l2-5 3 10 3-8 2 3h5"
    val SPARK = "M12 3l2 6 6 2-6 2-2 6-2-6-6-2 6-2z"
    val CLOSE = "M6 6l12 12M18 6L6 18"
    val PLUS = "M12 5v14M5 12h14"
    val MINUS = "M5 12h14"
    val TEMP = "M10 14V5a2 2 0 0 1 4 0v9a4 4 0 1 1-4 0zM12 10v7"
    val GLASS = "M7 3h10l-1 8a4 4 0 0 1-8 0zM12 15v6M8 21h8"
    val FOOD = "M7 3v8M5 3v5a2 2 0 0 0 4 0V3M7 11v10M17 3c-2 0-3 3-3 6s1 4 3 4v8"
    val LEAF = "M5 19c0-9 6-14 15-14 0 9-5 15-14 15zM5 19l8-8"
    val RUN = c(15f, 4.5f, 2f) + "M7 21l3-6 3 2v5M10 15l1-6 4 2 3 1M6 11l3-2 2 0"
    val CLOCK = c(12f, 12f, 8.5f) + "M12 7.5V12l3 2"
    val BED = "M3 18V7M3 13h18v5M21 13a3 3 0 0 0-3-3h-7v3M7 11.5a1.5 1.5 0 1 0 0-.1"
    val WIND = "M3 8h10a3 3 0 1 0-3-3M3 12h15a3 3 0 1 1-3 3M3 16h7"
    val REFRESH = "M20 11a8 8 0 0 0-14.5-4.5L4 8M4 4v4h4M4 13a8 8 0 0 0 14.5 4.5L20 16M20 20v-4h-4"
    val WATCH = "M8 2h8l1 4H7zM8 22h8l1-4H7z" + c(12f, 12f, 6f) + "M12 9.5V12l1.5 1.5"
    val DOWNLOAD = "M12 4v11M7 10l5 5 5-5M5 20h14"
    val CAMERA = "M4 8h3l2-3h6l2 3h3v11H4z" + c(12f, 13f, 3.5f)
    val SHIELD = "M12 3l7 3v5c0 5-3 8.5-7 10-4-1.5-7-5-7-10V6z"
    val EDIT = "M4 20h4L19 9l-4-4L4 16zM13.5 6.5l4 4"
    val INFO = c(12f, 12f, 9f) + "M12 11v5M12 7.5v.5"
}

private val cache = HashMap<String, Path>()
private fun path(d: String): Path = cache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

@Composable
fun Ico(d: String, color: Color, size: Dp = 22.dp, stroke: Float = 1.9f, modifier: Modifier = Modifier) {
    val p = remember(d) { path(d) }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            drawPath(p, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Иконката „Фенер“ – рамка, дръжка, луна и основа. */
@Composable
fun Lantern(color: Color, size: Dp = 36.dp, modifier: Modifier = Modifier) {
    val moon = remember { path("M71 76a11 11 0 1 1-6-20 9 9 0 0 0 6 20Z") }
    val roof = remember { path("M44 40h40l-8-10H52Z") }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 128f
        scale(k, k, pivot = Offset.Zero) {
            drawCircle(color, 6f, Offset(64f, 24f), style = Stroke(7f))
            drawPath(roof, color)
            drawRoundRect(color, Offset(43f, 40f), Size(42f, 54f), CornerRadius(13f), style = Stroke(8f))
            drawPath(moon, color)
            drawRoundRect(color, Offset(40f, 92f), Size(48f, 10f), CornerRadius(5f))
        }
    }
}
