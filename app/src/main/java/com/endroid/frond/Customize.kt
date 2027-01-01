package com.endroid.frond

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONArray
import org.json.JSONObject
import com.google.android.material.R as M

/** Change a widget's colors and words without going back to the AI. */
class Customize(private val context: Context, private var code: String, private val changed: (String) -> Unit) {
    private val colorToken = Regex("\"(#[0-9A-Fa-f]{8}|#[0-9A-Fa-f]{6}|@[A-Za-z]+|auto_accent|auto_on_glass|auto)\"")

    private val palette = listOf(
        "#FFFFFF", "#17171B", "#9E9EA7", "#F5455C", "#FF7A45", "#FFC857", "#7ED9A0", "#2EC4B6",
        "#4DA8FF", "#5B6CFF", "#9B6BFF", "#FF5FA2", "@primary", "@primaryContainer", "auto", "auto_accent",
    )

    private val sheet = BottomSheetDialog(context)

    fun show() {
        val column = column(24)
        column.addView(title("Colors"))
        val colors = colorToken.findAll(code).map { it.groupValues[1] }.distinct().take(24).toList()
        val row = LinearLayout(context)
        colors.forEach { color ->
            row.addView(swatch(color) { pickColor(color) })
        }
        column.addView(HorizontalScrollView(context).apply { addView(row) })

        val texts = texts()
        if (texts.isNotEmpty()) column.addView(title("Text"))
        texts.forEachIndexed { n, value ->
            column.addView(
                TextView(context).apply {
                    setTextAppearance(M.style.TextAppearance_Material3_BodyLarge)
                    text = value
                    setPadding(0, dp(12), 0, dp(12))
                    setOnClickListener { editText(n, value) }
                },
            )
        }
        sheet.setContentView(ScrollView(context).apply { addView(column) })
        sheet.show()
    }

    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()

    private fun column(pad: Int) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(pad), dp(pad / 2), dp(pad), dp(pad))
    }

    private fun title(value: String) = TextView(context).apply {
        setTextAppearance(M.style.TextAppearance_Material3_TitleMedium)
        text = value
        setPadding(0, dp(12), 0, dp(8))
    }

    private fun swatch(name: String, click: () -> Unit): View {
        val fill = if (name.startsWith("auto")) 0xFF808088.toInt() else Parser.color(name, Theme.colors(context))
        return TextView(context).apply {
            text = if (name.startsWith("auto")) "A" else ""
            gravity = android.view.Gravity.CENTER
            setTextColor(-1)
            contentDescription = name
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(fill)
                setStroke(dp(2), 0x66888888)
            }
            layoutParams = ViewGroup.MarginLayoutParams(dp(48), dp(48)).apply { setMargins(dp(4), dp(4), dp(8), dp(4)) }
            setOnClickListener { click() }
        }
    }

    private fun pickColor(old: String) {
        val column = column(24)
        val grid = GridLayout(context).apply { columnCount = 4 }
        val hex = EditText(context).apply {
            hint = "#RRGGBB"
            setText(old)
        }
        var dialog: androidx.appcompat.app.AlertDialog? = null
        fun apply(value: String) {
            update(code.replace("\"$old\"", "\"$value\""))
            dialog?.dismiss()
        }
        palette.forEach { color -> grid.addView(swatch(color) { apply(color) }) }
        column.addView(FrameLayout(context).apply { addView(grid) })
        column.addView(hex)
        dialog = MaterialAlertDialogBuilder(context)
            .setTitle("Replace color")
            .setView(column)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val value = hex.text.toString().trim()
                if (runCatching { Parser.color(value, Theme.colors(context)) }.isSuccess) apply(value)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun root() = JSONObject(code.substring(code.indexOf('{'), code.lastIndexOf('}') + 1))

    private fun textLayers(array: JSONArray?, found: MutableList<JSONObject>) {
        if (array == null) return
        for (n in 0 until array.length()) {
            val layer = array.optJSONObject(n) ?: continue
            if (layer.optString("type") == "text") found += layer
            textLayers(layer.optJSONArray("layers"), found)
        }
    }

    private fun texts(): List<String> =
        mutableListOf<JSONObject>().also { textLayers(root().optJSONArray("layers"), it) }.map { it.optString("text") }

    private fun editText(index: Int, old: String) {
        val input = EditText(context).apply { setText(old) }
        val column = column(24).apply { addView(input) }
        MaterialAlertDialogBuilder(context)
            .setTitle("Edit text")
            .setMessage("Words in {braces} show live data.")
            .setView(column)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val root = root()
                val layers = mutableListOf<JSONObject>()
                textLayers(root.optJSONArray("layers"), layers)
                layers[index].put("text", input.text.toString())
                update(root.toString(2))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /** Only keeps changes that still draw. */
    private fun update(next: String) {
        try {
            Parser.parse(next, Theme.colors(context))
        } catch (e: FrondError) {
            android.widget.Toast.makeText(context, e.message, android.widget.Toast.LENGTH_LONG).show()
            return
        }
        code = next
        sheet.dismiss()
        changed(next)
    }
}
