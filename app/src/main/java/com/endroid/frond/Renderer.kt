package com.endroid.frond

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sin
import android.graphics.Paint as Brush

/** Current values for expressions and text. */
class Data(val values: Map<String, Double>, val names: Map<String, String>) {
    companion object {
        fun now(context: Context): Data {
            val battery = context.getSystemService(BatteryManager::class.java)
            val c = Calendar.getInstance()
            val date = Date(c.timeInMillis)
            val memory = android.app.ActivityManager.MemoryInfo()
            context.getSystemService(android.app.ActivityManager::class.java).getMemoryInfo(memory)
            val disk = android.os.StatFs(context.filesDir.path)
            val alarm = context.getSystemService(android.app.AlarmManager::class.java).nextAlarmClock
            val gb = 1024.0 * 1024 * 1024
            return Data(
                mapOf(
                    "year" to c.get(Calendar.YEAR).toDouble(),
                    "yearday" to c.get(Calendar.DAY_OF_YEAR).toDouble(),
                    "ram" to (100.0 * (memory.totalMem - memory.availMem) / memory.totalMem).roundToLong().toDouble(),
                    "ramFree" to memory.availMem / gb,
                    "storage" to (100.0 * (disk.totalBytes - disk.availableBytes) / disk.totalBytes)
                        .roundToLong().toDouble(),
                    "storageFree" to disk.availableBytes / gb,
                    "battery" to battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                        .coerceIn(0, 100).toDouble(),
                    "charging" to if (battery.isCharging) 1.0 else 0.0,
                    "hour" to c.get(Calendar.HOUR_OF_DAY).toDouble(),
                    "minute" to c.get(Calendar.MINUTE).toDouble(),
                    "day" to c.get(Calendar.DAY_OF_MONTH).toDouble(),
                    "month" to (c.get(Calendar.MONTH) + 1).toDouble(),
                    "weekday" to ((c.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1).toDouble(),
                ),
                mapOf(
                    "monthName" to SimpleDateFormat("MMM", Locale.getDefault()).format(date),
                    "dayName" to SimpleDateFormat("EEE", Locale.getDefault()).format(date),
                    "nextAlarm" to (alarm?.let {
                        android.text.format.DateFormat.getTimeFormat(context).format(Date(it.triggerTime))
                    } ?: "--"),
                ),
            )
        }
    }
}

/** A tap zone or live clock, in bitmap pixels. */
class Zone(val layer: Layer, val rect: RectF, val scale: Float)

class Rendered(val bitmap: Bitmap, val taps: List<Zone>, val clocks: List<Zone>)

object Renderer {
    /** Keeps a widget's bitmap well under the RemoteViews memory limit (4 bytes per pixel). */
    const val MAX_PIXELS = 1_000_000

    fun render(
        widget: Widget, data: Data, width: Int, height: Int, images: (String) -> Bitmap?,
        /** Draws clocks and timers as plain text, for previews. */
        still: Boolean = false,
    ): Rendered {
        var w = width.coerceAtLeast(1)
        var h = height.coerceAtLeast(1)
        if (w.toLong() * h > MAX_PIXELS) {
            val shrink = kotlin.math.sqrt(MAX_PIXELS.toDouble() / (w.toLong() * h))
            w = (w * shrink).toInt().coerceAtLeast(1)
            h = (h * shrink).toInt().coerceAtLeast(1)
        }
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = min(w / (widget.cols * 100f), h / (widget.rows * 100f))
        widget.background?.let {
            val box = RectF(0f, 0f, w.toFloat(), h.toFloat())
            val brush = brush(it, box, 1f)
            canvas.drawRoundRect(box, widget.radius * scale, widget.radius * scale, brush)
            // Layers must not poke out past the rounded corners.
            canvas.clipPath(Path().apply {
                addRoundRect(box, widget.radius * scale, widget.radius * scale, Path.Direction.CW)
            })
        }
        val left = (w - widget.cols * 100 * scale) / 2
        val top = (h - widget.rows * 100 * scale) / 2
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        val drawing = Drawing(canvas, data, scale, left, top, images, still)
        widget.layers.forEach { drawing.draw(it, 0f, 0f, 1f) }
        return Rendered(bitmap, drawing.taps, drawing.clocks)
    }

    private fun brush(paint: Paint, box: RectF, alpha: Float): Brush {
        val brush = Brush(Brush.ANTI_ALIAS_FLAG)
        brush.color = paint.colors[0]
        if (paint.type != "solid") {
            val cx = box.centerX()
            val cy = box.centerY()
            val radius = (hypot(box.width(), box.height()) / 2).coerceAtLeast(1f)
            brush.color = -0x1000000
            brush.shader = when (paint.type) {
                "radial" -> RadialGradient(cx, cy, radius, paint.colors, null, Shader.TileMode.CLAMP)
                // Starts at the top, like arcs.
                "sweep" -> SweepGradient(cx, cy, paint.colors, null).apply {
                    setLocalMatrix(android.graphics.Matrix().apply { setRotate(paint.angle - 90, cx, cy) })
                }
                else -> {
                    val a = Math.toRadians(paint.angle.toDouble())
                    val dx = cos(a).toFloat() * box.width() / 2
                    val dy = sin(a).toFloat() * box.height() / 2
                    LinearGradient(cx - dx, cy - dy, cx + dx, cy + dy, paint.colors, null, Shader.TileMode.CLAMP)
                }
            }
        }
        brush.alpha = (brush.alpha * alpha).toInt()
        return brush
    }

    private class Drawing(
        val canvas: Canvas,
        val data: Data,
        val scale: Float,
        val left: Float,
        val top: Float,
        val images: (String) -> Bitmap?,
        val still: Boolean,
    ) {
        private var values = data.values
        private var drawn = 0
        private val loaded = mutableMapOf<String, Bitmap?>()
        val taps = mutableListOf<Zone>()
        val clocks = mutableListOf<Zone>()

        private fun Layer.num(key: String, default: Float = 0f): Float =
            numbers[key]?.eval(values)?.toFloat()?.takeIf { it.isFinite() } ?: default

        fun draw(layer: Layer, originX: Float, originY: Float, parentAlpha: Float) {
            if (++drawn > 3000) throw FrondError("Too many shapes. Use smaller \"repeat\" counts.")
            if (layer.num("visible", 1f) == 0f) return
            val alpha = parentAlpha * layer.num("opacity", 1f).coerceIn(0f, 1f)
            val x = originX + layer.num("x")
            val y = originY + layer.num("y")
            val box = RectF(x, y, x + layer.num("w"), y + layer.num("h"))
            val path = if (layer.type == "path") {
                PathData.parse(layer.strings["d"].orEmpty()).apply { offset(x, y) }
            } else {
                null
            }
            path?.computeBounds(box, true)
            if (layer.type == "line") box.set(x, y, originX + layer.num("x2"), originY + layer.num("y2"))

            if (layer.tap != null && taps.size < 24) {
                val zone = RectF(box).apply { sort() }
                taps += Zone(layer, toPixels(zone), scale)
            }

            canvas.save()
            canvas.rotate(layer.num("rotate"), box.centerX(), box.centerY())
            val radius = layer.num("radius")
            when (layer.type) {
                "group" -> {
                    val outer = values
                    val times = layer.num("repeat", 1f).toInt().coerceIn(0, 100)
                    for (n in 0 until times) {
                        if ("repeat" in layer.numbers) values = outer + ("i" to n.toDouble())
                        layer.children.forEach { draw(it, x, y, alpha) }
                    }
                    values = outer
                }
                "rect" -> shape(layer, box, alpha) { canvas.drawRoundRect(box, radius, radius, it) }
                "circle" -> shape(layer, box, alpha) {
                    canvas.drawCircle(box.centerX(), box.centerY(), min(box.width(), box.height()) / 2, it)
                }
                "arc" -> shape(layer, box, alpha) {
                    canvas.drawArc(box, layer.num("start") - 90, layer.num("sweep"), false, it)
                }
                "line" -> {
                    val bounds = RectF(box).apply { sort() }
                    layer.stroke?.let {
                        val brush = stroke(layer, it, bounds, alpha)
                        canvas.drawLine(box.left, box.top, box.right, box.bottom, brush)
                    }
                }
                "path" -> shape(layer, box, alpha) { canvas.drawPath(path ?: Path(), it) }
                "bar" -> {
                    layer.track?.let { canvas.drawRoundRect(box, radius, radius, brush(it, box, alpha)) }
                    layer.fill?.let {
                        val filled = box.width() * layer.num("value").coerceIn(0f, 100f) / 100
                        canvas.save()
                        canvas.clipRect(box.left, box.top, box.left + filled, box.bottom)
                        canvas.drawRoundRect(box, radius, radius, brush(it, box, alpha))
                        canvas.restore()
                    }
                }
                "text" -> text(layer, box, alpha)
                "image" -> image(layer, box, radius, alpha)
                "clock", "timer" -> if (still) live(layer, box, alpha) else clocks += Zone(layer, toPixels(box), scale)
            }
            canvas.restore()
        }

        private fun image(layer: Layer, box: RectF, radius: Float, alpha: Float) {
            val name = layer.strings["src"].orEmpty()
            val picture = loaded.getOrPut(name) { images(name) }
                ?: throw FrondError("Image \"$name\" is not added in Frond.")
            val sx = box.width() / picture.width
            val sy = box.height() / picture.height
            val s = if (layer.strings["fit"] == "contain") min(sx, sy) else maxOf(sx, sy)
            val target = RectF(0f, 0f, picture.width * s, picture.height * s).apply {
                offset(box.centerX() - width() / 2, box.centerY() - height() / 2)
            }
            canvas.save()
            canvas.clipPath(Path().apply { addRoundRect(box, radius, radius, Path.Direction.CW) })
            val brush = Brush(Brush.ANTI_ALIAS_FLAG or Brush.FILTER_BITMAP_FLAG)
            brush.alpha = (255 * alpha).toInt()
            canvas.drawBitmap(picture, null, target, brush)
            canvas.restore()
        }

        private fun toPixels(r: RectF) = RectF(
            left + r.left * scale, top + r.top * scale, left + r.right * scale, top + r.bottom * scale,
        )

        private fun stroke(layer: Layer, paint: Paint, box: RectF, alpha: Float): Brush =
            brush(paint, box, alpha).apply {
                style = Brush.Style.STROKE
                strokeWidth = layer.num("strokeWidth", 1f)
                layer.dash?.let { pathEffect = android.graphics.DashPathEffect(it, 0f) }
                strokeCap = if (layer.strings["cap"] == "round") Brush.Cap.ROUND else Brush.Cap.BUTT
                shadow(layer, this)
            }

        private fun shape(layer: Layer, box: RectF, alpha: Float, draw: (Brush) -> Unit) {
            layer.fill?.let { draw(brush(it, box, alpha).also { b -> shadow(layer, b) }) }
            layer.stroke?.let { draw(stroke(layer, it, box, alpha)) }
        }

        // Shadow sizes are in pixels on a scaled canvas, so scale them by hand.
        private fun shadow(layer: Layer, brush: Brush) {
            val s = layer.shadow ?: return
            if (s.blur > 0) brush.setShadowLayer(s.blur * scale, s.dx * scale, s.dy * scale, s.color)
        }

        private fun text(layer: Layer, box: RectF, alpha: Float) {
            val value = layer.text.joinToString("") { part ->
                when (part) {
                    is Placeholder -> data.names[part.name].orEmpty()
                    is Expr -> format(part.eval(values))
                    else -> part.toString()
                }
            }
            val brush = brush(layer.fill ?: Paint("solid", 0f, intArrayOf(-1)), box, alpha)
            brush.textSize = layer.num("fontSize", 16f)
            brush.typeface = typeface(
                layer.strings["font"], layer.num("weight", 400f).toInt(), layer.num("italic") != 0f,
            )
            brush.letterSpacing = layer.num("letterSpacing").coerceIn(-0.2f, 1f)
            val lines = layer.num("maxLines", 1f).toInt().coerceIn(1, 20)
            if (lines > 1) {
                paragraph(layer, box, brush, value, lines)
                return
            }
            val x = when (layer.strings["align"]) {
                "center" -> box.centerX().also { brush.textAlign = Brush.Align.CENTER }
                "right" -> box.right.also { brush.textAlign = Brush.Align.RIGHT }
                else -> box.left
            }
            shadow(layer, brush)
            canvas.drawText(value, x, box.centerY() - (brush.ascent() + brush.descent()) / 2, brush)
        }

        private fun paragraph(layer: Layer, box: RectF, brush: Brush, value: String, lines: Int) {
            val paint = android.text.TextPaint(brush)
            shadow(layer, paint)
            val align = when (layer.strings["align"]) {
                "center" -> android.text.Layout.Alignment.ALIGN_CENTER
                "right" -> android.text.Layout.Alignment.ALIGN_OPPOSITE
                else -> android.text.Layout.Alignment.ALIGN_NORMAL
            }
            val width = box.width().toInt().coerceIn(1, 2000)
            val text = android.text.StaticLayout.Builder.obtain(value, 0, value.length, paint, width)
                .setAlignment(align)
                .setMaxLines(lines)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .build()
            canvas.save()
            canvas.translate(box.left, box.centerY() - text.height / 2f)
            text.draw(canvas)
            canvas.restore()
        }

        private fun live(layer: Layer, box: RectF, alpha: Float) {
            val text = if (layer.type == "clock") {
                runCatching {
                    android.text.format.DateFormat.format(layer.strings["format"] ?: "HH:mm", Date()).toString()
                }.getOrDefault("--:--")
            } else {
                val left = kotlin.math.abs(layer.until - System.currentTimeMillis()) / 1000
                "%d:%02d:%02d".format(left / 3600, left / 60 % 60, left % 60)
            }
            val color = layer.strings["color"]?.let { Parser.color(it) } ?: -1
            val brush = brush(Paint("solid", 0f, intArrayOf(color)), box, alpha)
            brush.textSize = layer.num("fontSize", 32f)
            brush.textAlign = Brush.Align.CENTER
            canvas.drawText(text, box.centerX(), box.centerY() - (brush.ascent() + brush.descent()) / 2, brush)
        }

        private fun format(n: Double): String =
            if (n == n.roundToLong().toDouble()) n.roundToLong().toString() else "%.1f".format(n)

        private fun typeface(font: String?, weight: Int, italic: Boolean): Typeface {
            val base = when (font) {
                "serif" -> Typeface.SERIF
                "mono" -> Typeface.MONOSPACE
                else -> Typeface.SANS_SERIF
            }
            return if (Build.VERSION.SDK_INT >= 28) {
                Typeface.create(base, weight.coerceIn(100, 900), italic)
            } else {
                val bold = if (weight >= 600) Typeface.BOLD else Typeface.NORMAL
                Typeface.create(base, if (italic) bold or Typeface.ITALIC else bold)
            }
        }
    }
}
