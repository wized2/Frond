package com.endroid.frond

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Three screens: saved widgets, paste code, preview. */
class MainActivity : Activity() {
    private enum class Screen { HOME, CREATE, PREVIEW }

    private var screen = Screen.HOME
    private var code = ""
    private var editing: String? = null
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var input: EditText? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (savedInstanceState != null) {
            screen = Screen.valueOf(savedInstanceState.getString("screen", Screen.HOME.name))
            code = savedInstanceState.getString("code", "")
            editing = savedInstanceState.getString("editing")
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            code = Store.get(this, widgetId).orEmpty()
            screen = Screen.CREATE
        }
        show(screen)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        keepInput()
        outState.putString("screen", screen.name)
        outState.putString("code", code)
        outState.putString("editing", editing)
    }

    override fun onResume() {
        super.onResume()
        FrondWidgetProvider.updateAll(this)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        keepInput()
        when (screen) {
            Screen.PREVIEW -> show(Screen.CREATE)
            Screen.CREATE -> show(Screen.HOME)
            Screen.HOME -> @Suppress("DEPRECATION") super.onBackPressed()
        }
    }

    private fun keepInput() {
        input?.let { code = it.text.toString() }
    }

    private fun show(next: Screen) {
        screen = next
        input = null
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }
        when (next) {
            Screen.HOME -> home(column)
            Screen.CREATE -> create(column)
            Screen.PREVIEW -> preview(column)
        }
        setContentView(
            ScrollView(this).apply {
                fitsSystemWindows = true
                background = DotGrid(context)
                addView(column)
            },
        )
    }

    private fun title(column: LinearLayout, text: Int) =
        column.addSpaced(label(getString(text), 30f, bold = true), 8)

    private fun home(column: LinearLayout) {
        column.addSpaced(label(getString(R.string.app_name), 22f, R.color.accent, true), 0)
        title(column, R.string.your_widgets)
        val saved = Library.all(this)
        if (saved.isEmpty()) {
            column.addSpaced(label(getString(R.string.empty_widgets), 16f, R.color.hint), 24)
        }
        val gap = dp(14)
        val cell = (resources.displayMetrics.widthPixels - dp(40) - gap) / 2
        saved.chunked(2).forEach { pair ->
            val row = LinearLayout(this)
            pair.forEachIndexed { n, (id, saved) ->
                val params = LinearLayout.LayoutParams(cell, ViewGroup.LayoutParams.WRAP_CONTENT)
                if (n > 0) params.leftMargin = gap
                row.addView(tile(id, saved, cell), params)
            }
            column.addSpaced(row)
        }
        column.addSpaced(
            pill(R.string.new_widget, true) {
                code = ""
                editing = null
                show(Screen.CREATE)
            },
            28,
        )
    }

    private fun tile(id: String, saved: String, size: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val art = ImageView(context).apply {
            background = rounded(R.color.surface)
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }
        var name = getString(R.string.broken_widget)
        try {
            val widget = Parser.parse(saved)
            name = widget.name
            art.setImageBitmap(Renderer.render(widget, Data.now(context), size, size, images()).bitmap)
        } catch (e: FrondError) {
            // Still listed, so it can be opened, fixed or deleted.
        }
        addView(art, size, size)
        addSpaced(label(name, 14f, R.color.hint), 6)
        setOnClickListener {
            code = saved
            editing = id
            show(Screen.PREVIEW)
        }
        setOnLongClickListener {
            confirmDelete(getString(R.string.delete_widget, name)) {
                Library.remove(context, id)
                show(Screen.HOME)
            }
            true
        }
    }

    private fun confirmDelete(message: String, delete: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton(R.string.delete) { _, _ -> delete() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun create(column: LinearLayout) {
        column.addSpaced(back(R.string.back, Screen.HOME), 0)
        title(column, if (editing == null) R.string.new_widget else R.string.edit_widget)
        column.addSpaced(
            card(
                label(getString(R.string.step_copy), bold = true),
                pill(R.string.copy_prompt) { copy(getString(R.string.prompt_url)) },
                pill(R.string.copy_full_prompt) { copy(fullPrompt()) },
                label(getString(R.string.step_describe), 14f, R.color.hint),
            ),
        )
        val field = EditText(this).apply {
            setHint(R.string.paste_hint)
            setText(code)
            setTextColor(getColor(R.color.text))
            setHintTextColor(getColor(R.color.hint))
            background = rounded(R.color.background, 10)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            minLines = 8
            maxLines = 14
            textSize = 13f
            typeface = Typeface.MONOSPACE
        }
        input = field
        column.addSpaced(card(label(getString(R.string.step_paste), bold = true), field))

        val names = Images.names(this)
        val pictures = mutableListOf<TextView>(label(getString(R.string.images), bold = true))
        names.forEach { name ->
            pictures += label(name, 15f, R.color.accent).apply {
                setPadding(0, dp(8), 0, dp(8))
                setOnClickListener { copy(name) }
                setOnLongClickListener {
                    confirmDelete(getString(R.string.delete_widget, name)) {
                        keepInput()
                        Images.remove(context, name)
                        FrondWidgetProvider.updateAll(context)
                        show(Screen.CREATE)
                    }
                    true
                }
            }
        }
        if (names.isNotEmpty()) pictures += label(getString(R.string.images_hint), 13f, R.color.hint)
        pictures += pill(R.string.add_image) { pickImage() }
        column.addSpaced(card(*pictures.toTypedArray()))

        column.addSpaced(
            pill(R.string.preview, true) {
                keepInput()
                show(Screen.PREVIEW)
            },
            24,
        )
    }

    private fun preview(column: LinearLayout) {
        column.addSpaced(back(R.string.edit_code, Screen.CREATE), 0)
        title(column, R.string.preview)
        val rendered = try {
            val widget = Parser.parse(code)
            val width = (resources.displayMetrics.widthPixels - dp(72)).coerceIn(1, 900)
            widget to Renderer.render(
                widget, Data.now(this), width, width * widget.rows / widget.cols, images(),
            )
        } catch (e: FrondError) {
            val message = e.message.orEmpty()
            column.addSpaced(card(label(message, 15f, R.color.error).apply { setTextIsSelectable(true) }))
            column.addSpaced(pill(R.string.copy_error, true) { copy(message) }, 24)
            return
        }
        val (widget, result) = rendered
        val art = ImageView(this).apply {
            adjustViewBounds = true
            setImageBitmap(result.bitmap)
            contentDescription = widget.name
        }
        column.addSpaced(card(art, label(widget.name, 14f, R.color.hint)))
        if (result.clocks.isNotEmpty()) {
            column.addSpaced(label(getString(R.string.clock_note), 13f, R.color.hint))
        }
        val placed = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
            widgetId in FrondWidgetProvider.ids(this)
        column.addSpaced(pill(if (placed) R.string.apply_widget else R.string.add_widget, true) { addWidget() }, 28)
        column.addSpaced(
            pill(R.string.save) {
                editing = Library.save(this, editing, code)
                toast(R.string.saved)
                show(Screen.HOME)
            },
        )
    }

    private fun images(): (String) -> android.graphics.Bitmap? = { Images.load(this, it) }

    private fun back(text: Int, to: Screen) = label(getString(text), 16f, R.color.accent).apply {
        minHeight = dp(44)
        gravity = Gravity.CENTER_VERTICAL
        setOnClickListener {
            keepInput()
            show(to)
        }
    }

    /** docs/PROMPT.md is packaged into the app, so it always matches this version's renderer. */
    private fun fullPrompt(): String {
        val prompt = assets.open("PROMPT.md").bufferedReader().use { it.readText() }
        val names = Images.names(this)
        if (names.isEmpty()) return prompt
        return prompt + "\n\nImages the user has added: " + names.joinToString()
    }

    private fun pickImage() {
        keepInput()
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("image/*")
        startActivityForResult(pick, PICK_IMAGE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val uri = data?.data
        if (requestCode != PICK_IMAGE || resultCode != RESULT_OK || uri == null) return
        if (Images.add(this, uri) == null) toast(R.string.image_failed)
        show(Screen.CREATE)
    }

    private fun toast(text: Int) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun copy(text: String) {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Frond", text))
        toast(R.string.copied)
    }

    private fun addWidget() {
        editing = Library.save(this, editing, code)
        val manager = AppWidgetManager.getInstance(this)
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && widgetId in FrondWidgetProvider.ids(this)) {
            Store.put(this, widgetId, code)
            FrondWidgetProvider.update(this, manager, widgetId)
            toast(R.string.updated)
            return
        }
        if (!manager.isRequestPinAppWidgetSupported) {
            AlertDialog.Builder(this).setMessage(R.string.pin_unsupported)
                .setPositiveButton(android.R.string.ok, null).show()
            return
        }
        getSharedPreferences("pending", MODE_PRIVATE).edit().putString("code", code).apply()
        // Mutable so the launcher can add the new widget's id; the intent is explicit.
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val done = PendingIntent.getBroadcast(this, 0, Intent(this, PinReceiver::class.java), flags)
        manager.requestPinAppWidget(ComponentName(this, FrondWidgetProvider::class.java), null, done)
    }

    private companion object {
        const val PICK_IMAGE = 1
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
