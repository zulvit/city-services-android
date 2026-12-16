package ru.course.cityservices.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform

/** Векторная панорама. Правая часть остаётся видимой в узкой карточке. */
@Composable
fun Cityscape(modifier: Modifier, compact: Boolean = false) {
    Canvas(modifier) {
        val sky = Color(0xFFDCEBFF)
        drawRect(Brush.verticalGradient(listOf(sky, Color(0xFFFFF3DA))))
        val scale = if (compact) minOf(size.width / 365, size.height / 144) else size.width / 380
        val shift = if (compact) size.width - 380 * scale else 0f
        clipRect {
            withTransform({
                translate(shift, size.height - 165 * scale)
                scale(scale, scale, Offset.Zero)
            }) {
                val white = Color(0xFFFFFDF4)
                val blue = Color(0xFF3561BF)
                val ink = Color(0xFF1B397E)
                val pale = Color(0xFFB7D1F8)
                val deep = Color(0xFF177978)
                val green = Color(0xFF34AD92)
                val light = Color(0xFF75D0A1)
                val peach = Color(0xFFFF935F)
                fun box(x: Int, y: Int, w: Int, h: Int, c: Color, r: Float = 0f) {
                    drawRoundRect(c, Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()), CornerRadius(r))
                }
                fun dot(x: Int, y: Int, r: Int, c: Color) {
                    drawCircle(c, r.toFloat(), Offset(x.toFloat(), y.toFloat()))
                }
                fun line(x: Int, y: Int, x2: Int, y2: Int, c: Color, weight: Float = 1f) {
                    drawLine(c, Offset(x.toFloat(), y.toFloat()), Offset(x2.toFloat(), y2.toFloat()), weight, StrokeCap.Round)
                }
                fun poly(c: Color, vararg xy: Int) {
                    val path = Path()
                    path.moveTo(xy[0].toFloat(), xy[1].toFloat())
                    for (i in 2 until xy.size step 2) path.lineTo(xy[i].toFloat(), xy[i + 1].toFloat())
                    path.close()
                    drawPath(path, c)
                }
                fun cloud(x: Int, y: Int) {
                    dot(x, y, 7, white)
                    dot(x+10, y-3, 10, white)
                    box(x-17, y, 49, 6, white, 3f)
                }
                fun tree(x: Int, y: Int, r: Int, color: Color) {
                    dot(x, y, r, color)
                    dot(x-2, y-r/2, r-2, color)
                    line(x, y+2*r, x, y-3, ink, 1.6f)
                    line(x, y+4, x-r/2, y, ink, 1.3f)
                }
                fun house(x: Int, top: Int, width: Int, color: Color, side: Color, window: Color) {
                    box(x, top, width, 134-top, color)
                    box(x+width, top, 8, 134-top, side)
                    for (y in top+5..128 step 8) for (a in x+4..x+width-4 step 6) box(a, y, 3, 4, window)
                }
                dot(315, 58, 31, Color(0xFFFFC45C))
                cloud(335, 65)
                cloud(208, 69)
                for ((x,y) in listOf(227 to 43, 244 to 34, 212 to 39)) {
                    line(x-4, y-2, x, y+1, blue, 1.3f)
                    line(x, y+1, x+4, y-2, blue, 1.3f)
                }
                for (i in 0..22) {
                    val y = 106 - (i * 19) % 35
                    box(2+i*17, y, 16, 136-y, pale)
                }
                if (!compact) {
                    cloud(43, 53)
                    cloud(158, 33)
                    house(57, 55, 24, blue, ink, pale)
                    house(84, 76, 26, white, pale, blue)
                    house(21, 86, 27, peach, Color(0xFFCA5C50), white)
                    house(132, 64, 21, Color(0xFF74A4F5), blue, white)
                    poly(blue, 111, 130, 111, 58, 129, 43, 129, 130)
                    for (x in 115..127 step 5) line(x, 58, x, 113, pale, 1.5f)
                    tree(23, 106, 19, green)
                    tree(79, 110, 14, deep)
                }
                house(183, 97, 23, white, Color(0xFF80A7E9), blue)
                house(206, 84, 21, peach, Color(0xFFDE6C51), white)
                house(229, 77, 32, blue, ink, white)
                // Высотное здание со шпилем
                house(247, 66, 23, white, Color(0xFF638EE3), blue)
                poly(blue, 249, 66, 258, 49, 269, 66)
                line(258, 55, 258, 39, ink, 1.3f)
                dot(258, 39, 2, peach)
                house(275, 84, 27, white, Color(0xFF648FE1), blue)
                house(307, 74, 30, Color(0xFF729DF0), blue, white)
                house(339, 86, 31, white, pale, blue)
                poly(peach, 334, 86, 354, 72, 375, 86)
                house(283, 100, 25, peach, Color(0xFFDB6054), white)
                box(0, 130, 380, 35, Color(0xFF80C6ED))
                for (i in 0..14) box(i*28, 149+i*9%15, 15, 1, white)
                for (x in 0..390 step 12) dot(x, 124, 9+x%7, if(x%24 == 0) green else light)
                tree(175, 111, 13, deep)
                tree(199, 110, 10, green)
                tree(331, 105, 15, green)
                tree(354, 103, 19, deep)
                tree(381, 99, 24, light)
                for (x in 0..380 step 61) {
                    poly(blue, x-12, 139, x+13, 139, x+5, 147, x+5, 154, x-5, 154, x-5, 147)
                    box(x-7, 153, 14, 3, ink)
                }
                box(0, 133, 380, 8, ink)
                box(0, 135, 380, 2, white)
                // Два вагона городского трамвая
                for (x in listOf(221,266)) {
                    box(x, 116, 44, 16, Color(0xFFF05B46), 4f)
                    box(x, 119, 44, 8, white)
                    for (j in 0..5) box(x+2+j*7, 120, 5, 6, ink, 1f)
                    box(x+9, 119, 6, 12, ink)
                    dot(x+8, 132, 2, ink)
                    dot(x+36, 132, 2, ink)
                }
                line(277, 115, 284, 110, ink, 1.4f)
                line(284, 110, 276, 106, ink, 1.4f)
                line(224, 106, 342, 106, ink, 0.6f)
                if (compact) {
                    drawRect(Brush.horizontalGradient(
                        0f to sky, 0.42f to sky, 0.58f to sky.copy(alpha = 0f),
                        startX = 0f, endX = 380f
                    ), Offset(-200f, -300f), Size(580f, 470f))
                }
            }
        }
    }
}
