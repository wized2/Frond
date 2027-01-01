package com.endroid.frond

/** Three box blurs in a row look like a Gaussian blur. Works on every Android version. */
object Blur {
    fun box(pixels: IntArray, width: Int, height: Int, radius: Int) {
        val other = IntArray(pixels.size)
        repeat(3) {
            pass(pixels, other, width, height, radius, 1, width)
            pass(other, pixels, height, width, radius, width, 1)
        }
    }

    /** Averages along lines of "length" pixels that are "step" apart. */
    private fun pass(from: IntArray, to: IntArray, length: Int, lines: Int, radius: Int, step: Int, stride: Int) {
        val size = radius * 2 + 1
        val sum = IntArray(4)
        for (line in 0 until lines) {
            val start = line * stride
            sum.fill(0)
            fun add(i: Int, sign: Int) {
                val p = from[start + i.coerceIn(0, length - 1) * step]
                val a = p ushr 24
                // Weighted by alpha so see-through pixels don't darken their neighbors.
                sum[0] += sign * a
                sum[1] += sign * ((p shr 16) and 255) * a / 255
                sum[2] += sign * ((p shr 8) and 255) * a / 255
                sum[3] += sign * (p and 255) * a / 255
            }
            for (i in -radius..radius) add(i, 1)
            for (i in 0 until length) {
                val a = sum[0] / size
                fun channel(c: Int) = if (a == 0) 0 else (sum[c] / size * 255 / a).coerceIn(0, 255)
                to[start + i * step] = (a shl 24) or (channel(1) shl 16) or (channel(2) shl 8) or channel(3)
                add(i + radius + 1, 1)
                add(i - radius, -1)
            }
        }
    }
}
