package com.endroid.frond

import android.graphics.Path
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** SVG path data to android.graphics.Path (the platform's own parser is not public). */
object PathData {
    private val TOKEN = Regex("[MmLlHhVvCcSsQqTtAaZz]|[-+]?(?:\\d*\\.\\d+|\\d+\\.?)(?:[eE][-+]?\\d+)?")

    fun parse(d: String): Path {
        val tokens = TOKEN.findAll(d).map { it.value }.toList()
        val path = Path()
        var i = 0
        var cmd = ' '
        var x = 0f
        var y = 0f
        var startX = 0f
        var startY = 0f
        // Last control point, for the S and T shorthands.
        var cx = 0f
        var cy = 0f
        var previous = ' '

        // Arc flags may be written without separators ("a1 1 0 011 1").
        fun flag(list: MutableList<String>): Boolean {
            val t = list.getOrNull(i) ?: throw FrondError("bad arc in path data.")
            if (t[0] != '0' && t[0] != '1') throw FrondError("bad arc flag in path data.")
            if (t.length > 1) list[i] = t.substring(1) else i++
            return t[0] == '1'
        }
        val list = tokens.toMutableList()
        fun next(): Float = list.getOrNull(i++)?.toFloatOrNull()
            ?: throw FrondError("bad path data near \"$cmd\".")

        while (i < list.size) {
            if (list[i][0].isLetter()) {
                cmd = list[i++][0]
            } else if (cmd == 'M') {
                cmd = 'L'
            } else if (cmd == 'm') {
                cmd = 'l'
            } else if (cmd == ' ' || cmd == 'Z' || cmd == 'z') {
                throw FrondError("path data must start each shape with a command.")
            }
            val c = cmd.uppercaseChar()
            val ox = if (cmd.isLowerCase()) x else 0f
            val oy = if (cmd.isLowerCase()) y else 0f
            when (c) {
                'M' -> {
                    x = ox + next(); y = oy + next()
                    startX = x; startY = y
                    path.moveTo(x, y)
                }
                'L' -> { x = ox + next(); y = oy + next(); path.lineTo(x, y) }
                'H' -> { x = ox + next(); path.lineTo(x, y) }
                'V' -> { y = oy + next(); path.lineTo(x, y) }
                'C', 'S' -> {
                    val smooth = previous == 'C' || previous == 'S'
                    val x1 = if (c == 'C') ox + next() else if (smooth) 2 * x - cx else x
                    val y1 = if (c == 'C') oy + next() else if (smooth) 2 * y - cy else y
                    cx = ox + next(); cy = oy + next()
                    x = ox + next(); y = oy + next()
                    path.cubicTo(x1, y1, cx, cy, x, y)
                }
                'Q', 'T' -> {
                    val smooth = previous == 'Q' || previous == 'T'
                    val qx = if (c == 'Q') ox + next() else if (smooth) 2 * x - cx else x
                    val qy = if (c == 'Q') oy + next() else if (smooth) 2 * y - cy else y
                    cx = qx; cy = qy
                    x = ox + next(); y = oy + next()
                    path.quadTo(cx, cy, x, y)
                }
                'A' -> {
                    val rx = next()
                    val ry = next()
                    val rotation = next()
                    val large = flag(list)
                    val sweep = flag(list)
                    val ex = ox + next()
                    val ey = oy + next()
                    arc(path, x, y, abs(rx), abs(ry), rotation, large, sweep, ex, ey)
                    x = ex; y = ey
                }
                'Z' -> { path.close(); x = startX; y = startY }
            }
            previous = c
        }
        return path
    }

    /** SVG endpoint arc, drawn as cubic curves. */
    private fun arc(
        path: Path, x0: Float, y0: Float, rxIn: Float, ryIn: Float, degrees: Float,
        large: Boolean, sweep: Boolean, x1: Float, y1: Float,
    ) {
        if (rxIn == 0f || ryIn == 0f || (x0 == x1 && y0 == y1)) {
            path.lineTo(x1, y1)
            return
        }
        val phi = Math.toRadians(degrees.toDouble())
        val cp = cos(phi)
        val sp = sin(phi)
        val dx = (x0 - x1) / 2.0
        val dy = (y0 - y1) / 2.0
        val px = cp * dx + sp * dy
        val py = -sp * dx + cp * dy
        var rx = rxIn.toDouble()
        var ry = ryIn.toDouble()
        val grow = hypot(px / rx, py / ry)
        if (grow > 1) { rx *= grow; ry *= grow }
        val num = rx * rx * ry * ry - rx * rx * py * py - ry * ry * px * px
        val den = rx * rx * py * py + ry * ry * px * px
        val k = sqrt(maxOf(0.0, num / den)) * if (large == sweep) -1 else 1
        val ccx = k * rx * py / ry
        val ccy = -k * ry * px / rx
        val centerX = cp * ccx - sp * ccy + (x0 + x1) / 2.0
        val centerY = sp * ccx + cp * ccy + (y0 + y1) / 2.0
        val from = atan2((py - ccy) / ry, (px - ccx) / rx)
        var delta = atan2((-py - ccy) / ry, (-px - ccx) / rx) - from
        if (sweep && delta < 0) delta += 2 * Math.PI
        if (!sweep && delta > 0) delta -= 2 * Math.PI
        val steps = maxOf(1, ceil(abs(delta) / (Math.PI / 2)).toInt())
        val step = delta / steps
        val h = 4.0 / 3.0 * tan(step / 4)
        fun point(u: Double, v: Double) = Pair(
            (centerX + rx * cp * u - ry * sp * v).toFloat(),
            (centerY + rx * sp * u + ry * cp * v).toFloat(),
        )
        var a = from
        repeat(steps) {
            val b = a + step
            val (ax, ay) = point(cos(a) - h * sin(a), sin(a) + h * cos(a))
            val (bx, by) = point(cos(b) + h * sin(b), sin(b) - h * cos(b))
            val (ex, ey) = point(cos(b), sin(b))
            path.cubicTo(ax, ay, bx, by, ex, ey)
            a = b
        }
    }
}
