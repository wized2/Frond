package com.endroid.frond

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

        val pad = (16 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        input = EditText(this).apply {
            setHint(R.string.paste_hint)
            setTextColor(getColor(R.color.text))
            setHintTextColor(getColor(R.color.hint))
            minLines = 6
            maxLines = 12
            textSize = 13f
            typeface = android.graphics.Typeface.MONOSPACE
        }
        status = TextView(this).apply {
            setTextColor(getColor(R.color.text))
            setTextIsSelectable(true)
        }
        preview = ImageView(this).apply { adjustViewBounds = true }

        column.addView(button(R.string.copy_prompt) { copy(getString(R.string.prompt_url)) })
        column.addView(input)
        column.addView(button(R.string.preview) { showPreview() })
        column.addView(status)
        column.addView(preview, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        column.addView(button(R.string.add_widget) { addWidget() })
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(column)
        })
        if (savedInstanceState == null) input.setText(Store.get(this, widgetId).orEmpty())
    }

    override fun onResume() {
        super.onResume()
        FrondWidgetProvider.updateAll(this)
    }

    private fun button(label: Int, action: () -> Unit) = Button(this).apply {
        setText(label)
        setOnClickListener { action() }
    }

    private fun copy(text: String) {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Frond", text))
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    /** Returns the code if it draws, otherwise shows an error that can be pasted back to the AI. */
    private fun showPreview(): String? {
        val code = input.text.toString()
        return try {
            val widget = Parser.parse(code)
            val width = resources.displayMetrics.widthPixels.coerceAtMost(900)
            val rendered = Renderer.render(widget, Data.now(this), width, width * widget.rows / widget.cols)
            preview.setImageBitmap(rendered.bitmap)
            status.text = widget.name
            code
        } catch (e: FrondError) {
            preview.setImageDrawable(null)
            status.text = e.message
            null
        }
    }

    private fun addWidget() {
        val code = showPreview() ?: return
        val manager = AppWidgetManager.getInstance(this)
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && widgetId in FrondWidgetProvider.ids(this)) {
            Store.put(this, widgetId, code)
            FrondWidgetProvider.update(this, manager, widgetId)
            Toast.makeText(this, R.string.updated, Toast.LENGTH_SHORT).show()
            return
        }
        if (!manager.isRequestPinAppWidgetSupported) {
            status.setText(R.string.pin_unsupported)
            return
        }
        getSharedPreferences("pending", MODE_PRIVATE).edit().putString("code", code).apply()
        // Mutable so the launcher can add the new widget's id; the intent is explicit.
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val done = PendingIntent.getBroadcast(this, 0, Intent(this, PinReceiver::class.java), flags)
        manager.requestPinAppWidget(ComponentName(this, FrondWidgetProvider::class.java), null, done)
    }
}

/** Called by the launcher once the widget has been placed. */
class PinReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val code = context.getSharedPreferences("pending", Context.MODE_PRIVATE).getString("code", null)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || code == null) return
        Store.put(context, id, code)
        FrondWidgetProvider.update(context, AppWidgetManager.getInstance(context), id)
    }
}
