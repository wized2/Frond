package com.endroid.frond

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Pasted widget code is untrusted: everything is checked here, before anything is drawn. */
class Widget(
    val name: String,
    val cols: Int,
    val rows: Int,
    val background: Paint?,
    val radius: Float,
    val grain: Float,
    val glow: Shadow?,
    val layers: List<Layer>,
)

/** A solid color (one entry) or a gradient. */
class Paint(val type: String, val angle: Float, val colors: IntArray, val stops: FloatArray? = null)

class Shadow(val blur: Float, val dx: Float, val dy: Float, val color: Int)

class Tap(val action: String, val target: String)

class Layer(
    val glow: Shadow?,
    val dash: FloatArray?,
    val until: Long,
    val type: String,
    val numbers: Map<String, Expr>,
    val strings: Map<String, String>,
    val fill: Paint?,
    val stroke: Paint?,
    val track: Paint?,
    val shadow: Shadow?,
    val text: List<Any>,
    val tap: Tap?,
    val children: List<Layer>,
)

object Parser {
    private const val MAX_BYTES = 64 * 1024
    private const val MAX_LAYERS = 200
    private const val MAX_DEPTH = 4
    private val TYPES = setOf("rect", "circle", "arc", "line", "path", "text", "bar", "group", "clock", "timer", "image", "svg", "wave", "polygon")
    private val LATER = setOf("web")
    private val NUMBERS = listOf(
        "x", "y", "w", "h", "x2", "y2", "start", "sweep", "strokeWidth", "fontSize", "weight",
        "value", "radius", "opacity", "rotate", "visible", "repeat", "maxLines", "letterSpacing", "italic", "grain",
        "gloss", "blur", "backdropBlur", "sides", "inner", "amplitude", "waves", "phase",
    )
    private val NAMES = setOf(
        "monthName", "dayName", "monthLong", "dayLong", "greeting", "nextAlarm", "nextEvent", "nextEventTime",
        "event2", "event2Time", "event3", "event3Time",
    )
    private val STRINGS = listOf("d", "cap", "font", "align", "format", "color", "src", "fit", "mode", "target", "code", "blend", "case")

    /** Theme color names usable instead of hex, with fallbacks for tests and old Android. */
    val DEFAULT_THEME = mapOf(
        "primary" to 0xFFB4C5FF, "onPrimary" to 0xFF1B2D60, "primaryContainer" to 0xFF334478,
        "onPrimaryContainer" to 0xFFDBE1FF, "secondary" to 0xFFC1C5DD, "tertiary" to 0xFFE3BADA,
        "surface" to 0xFF1B1B1F, "onSurface" to 0xFFE4E2E6, "muted" to 0xFFC6C6D0,
    ).mapValues { it.value.toInt() }

    val SETTINGS = listOf("main", "wifi", "bluetooth", "battery", "display", "sound", "storage")

    private var theme = DEFAULT_THEME

    @Synchronized
    fun parse(code: String, colors: Map<String, Int> = DEFAULT_THEME): Widget {
        theme = colors
        // AIs often add a code fence or a sentence around the JSON.
        val from = code.indexOf('{')
        val to = code.lastIndexOf('}')
        val json = if (from >= 0 && to > from) code.substring(from, to + 1) else code.trim()
        if (json.toByteArray().size > MAX_BYTES) throw FrondError("Code is larger than 64 KB.")
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw FrondError("Code is not valid JSON: ${e.message}")
        } catch (e: StackOverflowError) {
            throw FrondError("Code is nested too deeply.")
        }
        if (root.optInt("frond") != 1) throw FrondError("\"frond\" must be 1.")
        val size = root.optJSONObject("size")
        val bg = root.optJSONObject("background")
        val count = intArrayOf(0)
        return Widget(
            name = root.optString("name", "Widget").take(60),
            cols = (size?.optInt("cols", 2) ?: 2).coerceIn(1, 8),
            rows = (size?.optInt("rows", 2) ?: 2).coerceIn(1, 8),
            background = bg?.let { wrap("Background") { paint(it.opt("fill")) } },
            radius = bg?.optDouble("radius", 0.0)?.toFloat() ?: 0f,
            grain = bg?.optDouble("grain", 0.0)?.toFloat()?.coerceIn(0f, 1f) ?: 0f,
            glow = bg?.optJSONObject("innerGlow")?.let { wrap("Background") { shadow(it, "#66FFFFFF") } },
            layers = layers(root.optJSONArray("layers"), 1, count),
        )
    }

    private fun <T> wrap(where: String, block: () -> T): T = try {
        block()
    } catch (e: FrondError) {
        throw FrondError("$where: ${e.message}")
    }

    private fun layers(array: JSONArray?, depth: Int, count: IntArray): List<Layer> {
        if (array == null) return emptyList()
        return List(array.length()) { n ->
            val number = ++count[0]
            if (number > MAX_LAYERS) throw FrondError("More than $MAX_LAYERS layers.")
            val o = array.optJSONObject(n) ?: throw FrondError("Layer $number: not an object.")
            val type = o.optString("type")
            if (type in LATER) throw FrondError("Layer $number: \"$type\" is not supported yet. Use other layers.")
            if (type !in TYPES) throw FrondError("Layer $number: unknown type \"$type\".")
            if (type == "group" && depth > MAX_DEPTH) {
                throw FrondError("Layer $number: groups can only be $MAX_DEPTH deep.")
            }
            val children = if (type == "group") layers(o.optJSONArray("layers"), depth + 1, count) else emptyList()
            wrap("Layer $number ($type)") { layer(type, o, children) }
        }
    }

    private fun layer(type: String, o: JSONObject, children: List<Layer>): Layer {
        val numbers = NUMBERS.filter { o.has(it) }.associateWith { number(it, o.get(it)) }
        if (type == "svg") {
            val svg = o.optString("code")
            if (!svg.contains("<svg") || svg.length > 32 * 1024 || svg.contains("<!")) {
                throw FrondError("\"code\" must be an <svg> string under 32 KB without <! declarations.")
            }
        }
        if (type == "image" && o.optString("src").isEmpty()) throw FrondError("needs \"src\".")
        val dash = o.optJSONArray("dash")?.let { a ->
            if (a.length() !in 2..8 || a.length() % 2 != 0) throw FrondError("\"dash\" needs pairs of lengths.")
            FloatArray(a.length()) { a.optDouble(it, 0.0).toFloat().coerceIn(0.5f, 1000f) }
        }
        return Layer(
            dash = dash,
            until = if (type == "timer") date(o.optString("target")) else 0L,
            type = type,
            numbers = numbers,
            strings = STRINGS.filter { o.has(it) }.associateWith { o.optString(it) },
            fill = paint(o.opt("fill")),
            stroke = paint(o.opt("stroke")),
            track = paint(o.opt("track")),
            shadow = o.optJSONObject("shadow")?.let { shadow(it, "#66000000") },
            glow = o.optJSONObject("innerGlow")?.let { shadow(it, "#66FFFFFF") },
            text = if (type == "text") template(o.optString("text")) else emptyList(),
            tap = o.optJSONObject("tap")?.let { tap(it) },
            children = children,
        )
    }

    private fun shadow(o: JSONObject, fallback: String) = Shadow(
        o.optDouble("blur", 8.0).toFloat().coerceIn(0f, 100f),
        o.optDouble("dx", 0.0).toFloat(),
        o.optDouble("dy", 0.0).toFloat(),
        color(o.optString("color", fallback)),
    )

    private fun number(key: String, value: Any): Expr = when (value) {
        is Number -> value.toDouble().let { n -> Expr { n } }
        is Boolean -> (if (value) 1.0 else 0.0).let { n -> Expr { n } }
        is String -> wrap("\"$key\"") { Expr.parse(value) }
        else -> throw FrondError("\"$key\" must be a number or an expression.")
    }

    /** Splits "{battery}%" into literal strings, names (Placeholder) and expressions. */
    private fun template(text: String): List<Any> {
        val parts = mutableListOf<Any>()
        var last = 0
        for (m in Regex("\\{([^{}]*)\\}").findAll(text.take(500))) {
            parts += text.substring(last, m.range.first)
            val inner = m.groupValues[1].trim()
            parts += if (inner in NAMES) Placeholder(inner) else Expr.parse(inner)
            last = m.range.last + 1
        }
        parts += text.take(500).substring(last)
        return parts
    }

    private fun tap(o: JSONObject): Tap = when (val action = o.optString("action")) {
        "refresh", "open_alarms", "open_calendar" -> Tap(action, "")
        "open_settings" -> {
            val panel = o.optString("panel", "main")
            if (panel !in SETTINGS) throw FrondError("open_settings \"panel\" is one of ${SETTINGS.joinToString()}.")
            Tap(action, panel)
        }
        "open_app" -> Tap(action, o.optString("package").ifEmpty { throw FrondError("open_app needs \"package\".") })
        "open_url" -> {
            val url = o.optString("url")
            if (!url.startsWith("https://") && !url.startsWith("http://")) {
                throw FrondError("open_url needs an http or https \"url\".")
            }
            Tap(action, url)
        }
        else -> throw FrondError("unknown tap action \"$action\".")
    }

    private fun paint(value: Any?): Paint? = when (value) {
        null -> null
        // Resolved while drawing, from what is underneath.
        "auto", "auto_on_glass" -> Paint("auto", 0f, intArrayOf(-1))
        "auto_accent" -> Paint("accent", 0f, intArrayOf(-1))
        is String -> Paint("solid", 0f, intArrayOf(color(value)))
        is JSONObject -> {
            val type = value.optString("type", "linear")
            if (type !in setOf("linear", "radial", "sweep")) throw FrondError("unknown gradient \"$type\".")
            val colors = value.optJSONArray("colors")
            if (colors == null || colors.length() !in 2..16) throw FrondError("a gradient needs 2 to 16 colors.")
            val stops = value.optJSONArray("stops")?.let { a ->
                val list = FloatArray(a.length()) { a.optDouble(it, -1.0).toFloat() }
                val rising = list.indices.all { list[it] in 0f..1f && (it == 0 || list[it] >= list[it - 1]) }
                if (list.size != colors.length() || !rising) {
                    throw FrondError("\"stops\" needs one rising number from 0 to 1 per color.")
                }
                list
            }
            Paint(
                type,
                value.optDouble("angle", 0.0).toFloat(),
                IntArray(colors.length()) { color(colors.optString(it)) },
                stops,
            )
        }
        else -> throw FrondError("a paint must be a color or a gradient.")
    }

    private fun date(s: String): Long {
        for (pattern in listOf("yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd")) {
            val format = java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply { isLenient = false }
            val time = runCatching { format.parse(s) }.getOrNull()
            if (time != null) return time.time
        }
        throw FrondError("timer needs \"target\" like 2027-01-01 or 2027-01-01T18:30.")
    }

    fun color(s: String, colors: Map<String, Int> = theme): Int {
        if (s == "auto" || s == "auto_on_glass" || s == "auto_accent") return -1
        if (s.startsWith("@")) {
            return colors[s.substring(1)] ?: throw FrondError("unknown theme color \"$s\".")
        }
        val hex = s.removePrefix("#")
        val value = hex.toLongOrNull(16)
        if (!s.startsWith("#") || value == null || (hex.length != 6 && hex.length != 8)) {
            throw FrondError("bad color \"$s\", use #RRGGBB or #AARRGGBB.")
        }
        return (if (hex.length == 6) value or 0xFF000000L else value).toInt()
    }
}

data class Placeholder(val name: String)
