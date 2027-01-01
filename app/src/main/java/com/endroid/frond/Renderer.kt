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
class Data(
    val values: Map<String, Double>,
    val names: Map<String, String>,
    /** Stands in for the wallpaper behind see-through areas. */
    val backdrop: Int,
    val accentOnLight: Int,
    val accentOnDark: Int,
) {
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
            val events = Agenda.next(context)
            val agenda = mutableMapOf<String, String>()
            listOf("nextEvent", "event2", "event3").forEachIndexed { n, key ->
                agenda[key] = events.getOrNull(n)?.title ?: if (n == 0) "No events" else ""
                agenda[key + "Time"] = events.getOrNull(n)?.time ?: ""
            }
            val wallpaper = if (Build.VERSION.SDK_INT >= 27) {
                android.app.WallpaperManager.getInstance(context)
                    .getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM)?.primaryColor?.toArgb()
            } else {
                null
            }
            val dynamic = Build.VERSION.SDK_INT >= 31
            return Data(
                mapOf(
                    "events" to events.size.toDouble(),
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
                agenda + mapOf(
                    "monthName" to SimpleDateFormat("MMM", Locale.getDefault()).format(date),
                    "dayName" to SimpleDateFormat("EEE", Locale.getDefault()).format(date),
                    "nextAlarm" to (alarm?.let {
                        android.text.format.DateFormat.getTimeFormat(context).format(Date(it.triggerTime))
                    } ?: "--"),
                ),
                wallpaper ?: 0xFF303034.toInt(),
                if (dynamic) context.getColor(android.R.color.system_accent1_700) else 0xFF334E9E.toInt(),
                if (dynamic) context.getColor(android.R.color.system_accent1_200) else 0xFFB4C5FF.toInt(),
            )
        }
    }
}

/** A tap zone or live clock, in bitmap pixels. */
class Zone(val layer: Layer, val rect: RectF, val scale: Float, val color: Int? = null)

class Rendered(val bitmap: Bitmap, val taps: List<Zone>, val clocks: List<Zone>)

object Renderer {
    private val noise: Bitmap by lazy {
        val random = java.util.Random(7)
        val pixels = IntArray(128 * 128) {
            val gray = if (random.nextBoolean()) 0xFFFFFF else 0
            (random.nextInt(70) shl 24) or gray
        }
        Bitmap.createBitmap(pixels, 128, 128, Bitmap.Config.ARGB_8888)
    }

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
        val drawing = Drawing(canvas, bitmap, data, scale, images, still)
        widget.background?.let {
            val box = RectF(0f, 0f, w.toFloat(), h.toFloat())
            val brush = brush(drawing.solve(it, box), box, 1f)
            canvas.drawRoundRect(box, widget.radius * scale, widget.radius * scale, brush)
            // Layers must not poke out past the rounded corners.
            canvas.clipPath(Path().apply {
                addRoundRect(box, widget.radius * scale, widget.radius * scale, Path.Direction.CW)
            })
            val shape = Path().apply {
                addRoundRect(box, widget.radius * scale, widget.radius * scale, Path.Direction.CW)
            }
            widget.glow?.let { g -> drawing.glow(shape, Shadow(g.blur * scale, 0f, 0f, g.color), 1f) }
            drawing.grain(shape, widget.grain, 1f)
        }
        val left = (w - widget.cols * 100 * scale) / 2
        val top = (h - widget.rows * 100 * scale) / 2
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        drawing.left = left
        drawing.top = top
        drawing.inWidget = true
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
        val bitmap: Bitmap,
        val data: Data,
        val scale: Float,
        val images: (String) -> Bitmap?,
        val still: Boolean,
    ) {
        var left = 0f
        var top = 0f
        /** False while the background is drawn, whose box is already in bitmap pixels. */
        var inWidget = false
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

            val color = layer.strings["color"]?.let { resolve(it, box) }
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
                "rect" -> {
                    shape(layer, box, alpha) { canvas.drawRoundRect(box, radius, radius, it) }
                    effects(layer, Path().apply { addRoundRect(box, radius, radius, Path.Direction.CW) }, alpha)
                }
                "circle" -> {
                    val r = min(box.width(), box.height()) / 2
                    shape(layer, box, alpha) { canvas.drawCircle(box.centerX(), box.centerY(), r, it) }
                    effects(layer, Path().apply {
                        addCircle(box.centerX(), box.centerY(), r, Path.Direction.CW)
                    }, alpha)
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
                    layer.track?.let { canvas.drawRoundRect(box, radius, radius, brush(solve(it, box), box, alpha)) }
                    layer.fill?.let {
                        val filled = box.width() * layer.num("value").coerceIn(0f, 100f) / 100
                        canvas.save()
                        canvas.clipRect(box.left, box.top, box.left + filled, box.bottom)
                        canvas.drawRoundRect(box, radius, radius, brush(solve(it, box), box, alpha))
                        canvas.restore()
                    }
                }
                "text" -> text(layer, box, alpha)
                "image" -> image(layer, box, radius, alpha)
                "clock", "timer" -> if (still) {
                    live(layer, box, alpha, color)
                } else {
                    clocks += Zone(layer, toPixels(box), scale, color)
                }
                "svg" -> Svg.draw(canvas, layer.strings["code"].orEmpty(), box, alpha)
            }
            canvas.restore()
        }

        /** Picks a readable color from what has already been drawn under the box. */
        fun solve(paint: Paint, box: RectF): Paint {
            if (paint.type != "auto" && paint.type != "accent") return paint
            var light = 0.0
            for (i in 0..4) {
                for (j in 0..4) {
                    var px = box.left + box.width() * (i + 0.5f) / 5
                    var py = box.top + box.height() * (j + 0.5f) / 5
                    if (inWidget) {
                        px = left + px * scale
                        py = top + py * scale
                    }
                    val under = bitmap.getPixel(
                        px.toInt().coerceIn(0, bitmap.width - 1), py.toInt().coerceIn(0, bitmap.height - 1),
                    )
                    val seen = blend(under, data.backdrop)
                    light += android.graphics.Color.luminance(seen) / 25.0
                }
            }
            val bright = light > 0.2
            val color = if (paint.type == "accent") {
                if (bright) data.accentOnLight else data.accentOnDark
            } else {
                if (bright) 0xFF17171B.toInt() else -1
            }
            return Paint("solid", 0f, intArrayOf(color))
        }

        private fun blend(top: Int, bottom: Int): Int {
            val a = (top ushr 24) / 255f
            fun mix(shift: Int) = (((top shr shift) and 255) * a + ((bottom shr shift) and 255) * (1 - a)).toInt()
            return (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
        }

        private fun resolve(name: String, box: RectF): Int = when (name) {
            "auto", "auto_on_glass" -> solve(Paint("auto", 0f, intArrayOf(-1)), box).colors[0]
            "auto_accent" -> solve(Paint("accent", 0f, intArrayOf(-1)), box).colors[0]
            else -> Parser.color(name)
        }

        private fun effects(layer: Layer, shape: Path, alpha: Float) {
            layer.glow?.let { glow(shape, it, alpha) }
            grain(shape, layer.num("grain").coerceIn(0f, 1f), alpha)
        }

        /** A soft light just inside the edge, like the rim of a pane of glass. */
        fun glow(shape: Path, glow: Shadow, alpha: Float) {
            if (glow.blur <= 0) return
            val brush = Brush(Brush.ANTI_ALIAS_FLAG).apply {
                color = glow.color
                this.alpha = (this.alpha * alpha).toInt()
                style = Brush.Style.STROKE
                strokeWidth = glow.blur
                maskFilter = android.graphics.BlurMaskFilter(glow.blur / 2, android.graphics.BlurMaskFilter.Blur.NORMAL)
            }
            canvas.save()
            canvas.clipPath(shape)
            canvas.drawPath(shape, brush)
            canvas.restore()
        }

        /** Fine noise so flat gradients feel textured. Grains stay one or two screen pixels. */
        fun grain(shape: Path, amount: Float, alpha: Float) {
            if (amount <= 0) return
            val shader = android.graphics.BitmapShader(noise, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            if (inWidget) shader.setLocalMatrix(android.graphics.Matrix().apply { setScale(1 / scale, 1 / scale) })
            val brush = Brush()
            brush.shader = shader
            brush.alpha = (amount * alpha * 255).toInt()
            canvas.drawPath(shape, brush)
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
            brush(solve(paint, box), box, alpha).apply {
                style = Brush.Style.STROKE
                strokeWidth = layer.num("strokeWidth", 1f)
                layer.dash?.let { pathEffect = android.graphics.DashPathEffect(it, 0f) }
                strokeCap = if (layer.strings["cap"] == "round") Brush.Cap.ROUND else Brush.Cap.BUTT
                shadow(layer, this)
            }

        private fun shape(layer: Layer, box: RectF, alpha: Float, draw: (Brush) -> Unit) {
            layer.fill?.let { draw(brush(solve(it, box), box, alpha).also { b -> shadow(layer, b) }) }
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
            val brush = brush(solve(layer.fill ?: Paint("auto", 0f, intArrayOf(-1)), box), box, alpha)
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

        private fun live(layer: Layer, box: RectF, alpha: Float, resolved: Int?) {
            val text = if (layer.type == "clock") {
                runCatching {
                    android.text.format.DateFormat.format(layer.strings["format"] ?: "HH:mm", Date()).toString()
                }.getOrDefault("--:--")
            } else {
                val left = kotlin.math.abs(layer.until - System.currentTimeMillis()) / 1000
                "%d:%02d:%02d".format(left / 3600, left / 60 % 60, left % 60)
            }
            val color = resolved ?: -1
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
