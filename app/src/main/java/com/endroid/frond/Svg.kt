package com.endroid.frond

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException
import java.io.StringReader
import android.graphics.Paint as Brush

/** The static shapes and gradients of SVG. Scripts, text, filters and links are ignored. */
object Svg {
    private class Gradient(val radial: Boolean, val attrs: Map<String, String>) {
        val colors = mutableListOf<Int>()
        val stops = mutableListOf<Float>()
    }

    private val INHERITED = listOf(
        "fill", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin",
        "fill-opacity", "stroke-opacity", "fill-rule",
    )

    fun draw(canvas: Canvas, code: String, box: RectF, alpha: Float) {
        val saved = canvas.save()
        try {
            render(canvas, code, box, alpha)
        } catch (e: XmlPullParserException) {
            throw FrondError("SVG is not valid XML.")
        } catch (e: IOException) {
            throw FrondError("SVG could not be read.")
        } catch (e: IllegalArgumentException) {
            throw FrondError("SVG has a value Frond can't use.")
        } finally {
            canvas.restoreToCount(saved)
        }
    }

    private fun render(canvas: Canvas, code: String, box: RectF, alpha: Float) {
        val xml = Xml.newPullParser()
        xml.setInput(StringReader(code))
        val gradients = mutableMapOf<String, Gradient>()
        var gradient: Gradient? = null
        // Inherited style and opacity for each open element.
        val styles = mutableListOf(mapOf<String, String>() to alpha)
        var elements = 0
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.eventType == XmlPullParser.END_TAG) {
                if (styles.size > 1) styles.removeAt(styles.lastIndex)
                canvas.restore()
                continue
            }
            if (xml.eventType != XmlPullParser.START_TAG) continue
            if (++elements > 1000 || styles.size > 32) throw FrondError("SVG is too large.")

            val attrs = (0 until xml.attributeCount).associate { xml.getAttributeName(it) to xml.getAttributeValue(it) }
                .toMutableMap()
            attrs["style"]?.split(';')?.forEach {
                val pair = it.split(':')
                if (pair.size == 2) attrs[pair[0].trim()] = pair[1].trim()
            }
            val (parent, parentAlpha) = styles.last()
            val style = parent + attrs.filterKeys { it in INHERITED }
            val opacity = parentAlpha * (attrs["opacity"]?.toFloatOrNull() ?: 1f).coerceIn(0f, 1f)
            styles += style to opacity
            canvas.save()
            attrs["transform"]?.let { canvas.concat(transform(it)) }

            fun n(key: String) = length(attrs[key])
            val shape = Path()
            when (xml.name) {
                "svg" -> {
                    val view = attrs["viewBox"]?.let { numbers(it) }
                        ?: floatArrayOf(0f, 0f, n("width").takeIf { it > 0 } ?: 100f, n("height").takeIf { it > 0 } ?: 100f)
                    if (view.size == 4 && view[2] > 0 && view[3] > 0) {
                        val s = minOf(box.width() / view[2], box.height() / view[3])
                        canvas.translate(box.centerX() - view[2] * s / 2, box.centerY() - view[3] * s / 2)
                        canvas.scale(s, s)
                        canvas.translate(-view[0], -view[1])
                    }
                }
                "linearGradient", "radialGradient" -> {
                    gradient = Gradient(xml.name == "radialGradient", attrs)
                    attrs["id"]?.let { gradients[it] = gradient!! }
                }
                "stop" -> gradient?.let {
                    val base = color(attrs["stop-color"] ?: "black") ?: Color.BLACK
                    val a = attrs["stop-opacity"]?.toFloatOrNull() ?: 1f
                    it.colors += faded(base, a)
                    it.stops += fraction(attrs["offset"], 0f).coerceIn(0f, 1f)
                }
                "path" -> attrs["d"]?.let { shape.addPath(PathData.parse(it)) }
                "rect" -> {
                    val r = RectF(n("x"), n("y"), n("x") + n("width"), n("y") + n("height"))
                    shape.addRoundRect(r, n("rx"), attrs["ry"]?.let { length(it) } ?: n("rx"), Path.Direction.CW)
                }
                "circle" -> shape.addCircle(n("cx"), n("cy"), n("r"), Path.Direction.CW)
                "ellipse" -> shape.addOval(
                    RectF(n("cx") - n("rx"), n("cy") - n("ry"), n("cx") + n("rx"), n("cy") + n("ry")),
                    Path.Direction.CW,
                )
                "line" -> {
                    shape.moveTo(n("x1"), n("y1"))
                    shape.lineTo(n("x2"), n("y2"))
                }
                "polyline", "polygon" -> {
                    val p = numbers(attrs["points"].orEmpty())
                    for (i in 0 until p.size / 2) {
                        if (i == 0) shape.moveTo(p[0], p[1]) else shape.lineTo(p[i * 2], p[i * 2 + 1])
                    }
                    if (xml.name == "polygon") shape.close()
                }
            }
            if (!shape.isEmpty) paint(canvas, shape, style, opacity, gradients)
        }
    }

    private fun paint(
        canvas: Canvas, shape: Path, style: Map<String, String>, opacity: Float, gradients: Map<String, Gradient>,
    ) {
        if (style["fill-rule"] == "evenodd") shape.fillType = Path.FillType.EVEN_ODD
        val bounds = RectF().also { shape.computeBounds(it, true) }
        fun brush(value: String, extra: String?): Brush? {
            val brush = Brush(Brush.ANTI_ALIAS_FLAG)
            val a = opacity * (extra?.toFloatOrNull() ?: 1f).coerceIn(0f, 1f)
            if (value.startsWith("url(")) {
                val g = gradients[value.substringAfter('#').substringBefore(')')] ?: return null
                if (g.colors.isEmpty()) return null
                brush.color = Color.BLACK
                brush.shader = shader(g, bounds)
            } else {
                brush.color = color(value) ?: return null
            }
            brush.alpha = (brush.alpha * a).toInt()
            return brush
        }
        brush(style["fill"] ?: "black", style["fill-opacity"])?.let { canvas.drawPath(shape, it) }
        style["stroke"]?.let { value ->
            brush(value, style["stroke-opacity"])?.let {
                it.style = Brush.Style.STROKE
                it.strokeWidth = style["stroke-width"]?.let { s -> length(s) } ?: 1f
                if (style["stroke-linecap"] == "round") it.strokeCap = Brush.Cap.ROUND
                if (style["stroke-linejoin"] == "round") it.strokeJoin = Brush.Join.ROUND
                canvas.drawPath(shape, it)
            }
        }
    }

    private fun shader(g: Gradient, bounds: RectF): Shader {
        val user = g.attrs["gradientUnits"] == "userSpaceOnUse"
        fun x(key: String, fallback: Float) =
            if (user) length(g.attrs[key]) else bounds.left + fraction(g.attrs[key], fallback) * bounds.width()
        fun y(key: String, fallback: Float) =
            if (user) length(g.attrs[key]) else bounds.top + fraction(g.attrs[key], fallback) * bounds.height()
        // Android needs two colors.
        val colors = (if (g.colors.size == 1) g.colors + g.colors else g.colors).toIntArray()
        val stops = (if (g.stops.size == 1) listOf(0f, 1f) else g.stops).toFloatArray()
        return if (g.radial) {
            val r = if (user) length(g.attrs["r"]) else fraction(g.attrs["r"], 0.5f) * maxOf(bounds.width(), bounds.height())
            RadialGradient(x("cx", 0.5f), y("cy", 0.5f), r.coerceAtLeast(0.1f), colors, stops, Shader.TileMode.CLAMP)
        } else {
            LinearGradient(x("x1", 0f), y("y1", 0f), x("x2", 1f), y("y2", 0f), colors, stops, Shader.TileMode.CLAMP)
        }
    }

    private fun length(s: String?): Float = s?.trim()?.removeSuffix("px")?.toFloatOrNull() ?: 0f

    private fun fraction(s: String?, fallback: Float): Float {
        val t = s?.trim() ?: return fallback
        return if (t.endsWith("%")) length(t.dropLast(1)) / 100 else t.toFloatOrNull() ?: fallback
    }

    private fun numbers(s: String) = s.split(Regex("[\\s,]+")).mapNotNull { it.toFloatOrNull() }.toFloatArray()

    private fun faded(color: Int, a: Float) =
        (color and 0xFFFFFF) or (((color ushr 24) * a.coerceIn(0f, 1f)).toInt() shl 24)

    /** Null means don't paint. */
    private fun color(value: String): Int? {
        val v = value.trim()
        return when {
            v == "none" || v == "transparent" -> null
            v == "currentColor" -> Color.WHITE
            v.startsWith("@") -> Parser.color(v)
            v.startsWith("#") && v.length == 4 -> Color.parseColor("#" + v.drop(1).map { "$it$it" }.joinToString(""))
            else -> runCatching { Color.parseColor(v) }.getOrNull()
        }
    }

    private fun transform(s: String): Matrix {
        val result = Matrix()
        for (m in Regex("(\\w+)\\s*\\(([^)]*)\\)").findAll(s)) {
            val a = numbers(m.groupValues[2])
            if (a.isEmpty()) continue
            when (m.groupValues[1]) {
                "translate" -> result.preTranslate(a[0], a.getOrElse(1) { 0f })
                "scale" -> result.preScale(a[0], a.getOrElse(1) { a[0] })
                "rotate" -> result.preRotate(a[0], a.getOrElse(1) { 0f }, a.getOrElse(2) { 0f })
                "matrix" -> if (a.size == 6) {
                    result.preConcat(Matrix().apply {
                        setValues(floatArrayOf(a[0], a[2], a[4], a[1], a[3], a[5], 0f, 0f, 1f))
                    })
                }
            }
        }
        return result
    }
}
