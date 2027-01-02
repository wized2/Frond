package com.endroid.frond

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.DynamicColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.textfield.TextInputLayout
import org.json.JSONArray
import com.google.android.material.R as M

/** Three screens: saved widgets and templates, paste code, preview. */
class MainActivity : AppCompatActivity() {
    private enum class Screen { HOME, CREATE, PREVIEW }

    private var screen = Screen.HOME
    private var code = ""
    private var editing: String? = null
    /** Typed code that isn't saved yet, so leaving the preview doesn't lose it. */
    private var draft = ""
    /** Home tab: 0 is the user's widgets, 1 is templates. */
    private var tab = -1
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var field: TextInputLayout? = null

    private val back = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = goBack()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, back)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (savedInstanceState != null) {
            screen = Screen.valueOf(savedInstanceState.getString("screen", Screen.HOME.name))
            code = savedInstanceState.getString("code", "")
            editing = savedInstanceState.getString("editing")
            draft = savedInstanceState.getString("draft", "")
            tab = savedInstanceState.getInt("tab", -1)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            code = Store.get(this, widgetId).orEmpty()
            screen = Screen.CREATE
        } else {
            receive(intent)
        }
        show(screen)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            code = Store.get(this, widgetId).orEmpty()
            editing = null
            screen = Screen.CREATE
        } else {
            receive(intent)
        }
        show(screen)
    }

    /** Code shared from another app goes straight to the preview. */
    private fun receive(intent: Intent) {
        if (intent.action != Intent.ACTION_SEND) return
        code = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        editing = null
        screen = Screen.PREVIEW
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        keepInput()
        outState.putString("screen", screen.name)
        outState.putString("code", code)
        outState.putString("editing", editing)
        outState.putString("draft", draft)
        outState.putInt("tab", tab)
    }

    override fun onResume() {
        super.onResume()
        FrondWidgetProvider.updateAll(this)
    }

    private fun goBack() {
        keepInput()
        if (screen == Screen.CREATE && editing == null) draft = code
        show(Screen.HOME)
    }

    private fun keepInput() {
        field?.editText?.let { code = it.text.toString() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun show(next: Screen) {
        screen = next
        field = null
        back.isEnabled = next != Screen.HOME

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(if (next == Screen.HOME) 96 else 24))
        }
        val bar = MaterialToolbar(this).apply {
            title = getString(
                when (next) {
                    Screen.HOME -> R.string.app_name
                    Screen.CREATE -> if (editing == null) R.string.new_widget else R.string.edit_widget
                    Screen.PREVIEW -> R.string.preview
                },
            )
            if (next != Screen.HOME) {
                setNavigationIcon(R.drawable.ic_back)
                navigationIcon?.setTint(themeColor(M.attr.colorOnSurface))
                setNavigationContentDescription(R.string.back)
                setNavigationOnClickListener { goBack() }
            }
        }
        if (next == Screen.HOME) {
            bar.subtitle = getString(R.string.tagline)
            bar.menu.add(R.string.import_widgets).setOnMenuItemClickListener {
                importWidgets()
                true
            }
            bar.menu.add(R.string.export_widgets).setOnMenuItemClickListener {
                exportWidgets()
                true
            }
            bar.menu.add(R.string.gallery).setOnMenuItemClickListener {
                browse(GALLERY_URL)
                true
            }
            bar.menu.add(R.string.star).setOnMenuItemClickListener {
                browse(REPO_URL)
                true
            }
        }
        when (next) {
            Screen.HOME -> home(column)
            Screen.CREATE -> create(column)
            Screen.PREVIEW -> preview(column)
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar)
            addView(ScrollView(context).apply { addView(column) }, ViewGroup.LayoutParams.MATCH_PARENT, 0)
            (getChildAt(1).layoutParams as LinearLayout.LayoutParams).weight = 1f
        }
        val root = FrameLayout(this).apply {
            fitsSystemWindows = true
            addView(page)
        }
        if (next == Screen.HOME) {
            val fab = ExtendedFloatingActionButton(this).apply {
                setText(R.string.new_widget)
                setIconResource(R.drawable.ic_add)
                setOnClickListener { open(draft, null, Screen.CREATE) }
            }
            val params = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END,
            )
            params.setMargins(dp(16), dp(16), dp(16), dp(16))
            root.addView(fab, params)
        }
        setContentView(root)
        column.alpha = 0f
        column.animate().alpha(1f).setDuration(180)
    }

    private fun browse(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    private fun open(next: String, id: String?, to: Screen) {
        code = next
        editing = id
        show(to)
    }

    private fun themeColor(attr: Int): Int {
        val value = android.util.TypedValue()
        theme.resolveAttribute(attr, value, true)
        return value.data
    }

    private fun LinearLayout.add(view: View, top: Int = 12) {
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.topMargin = dp(top)
        addView(view, params)
    }

    private fun text(value: CharSequence, appearance: Int) = TextView(this).apply {
        setTextAppearance(appearance)
        text = value
    }

    private fun card(vararg children: View) = MaterialCardView(this).apply {
        radius = dp(24).toFloat()
        strokeWidth = 0
        setCardBackgroundColor(themeColor(M.attr.colorSurfaceContainer))
        val inner = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(16))
        }
        children.forEach { inner.add(it) }
        addView(inner)
    }

    private fun button(layout: Int, label: Int, icon: Int, action: () -> Unit): MaterialButton {
        val button = layoutInflater.inflate(layout, null) as MaterialButton
        button.setText(label)
        button.setIconResource(icon)
        button.iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
        button.setOnClickListener { action() }
        return button
    }

    private fun home(column: LinearLayout) {
        val saved = Library.all(this)
        if (tab < 0) tab = if (saved.isEmpty()) 1 else 0
        val tabs = TabLayout(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            addTab(newTab().setText(R.string.your_widgets), tab == 0)
            addTab(newTab().setText(R.string.templates), tab == 1)
            addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(selected: TabLayout.Tab) {
                    tab = selected.position
                    // Rebuild after the tab has finished selecting.
                    post { show(Screen.HOME) }
                }
                override fun onTabUnselected(other: TabLayout.Tab) = Unit
                override fun onTabReselected(same: TabLayout.Tab) = Unit
            })
        }
        column.add(tabs, 0)
        if (tab == 1) {
            grid(column, Templates.all.map { null to it })
        } else if (saved.isEmpty()) {
            column.add(
                card(
                    text(getString(R.string.empty_widgets), M.style.TextAppearance_Material3_BodyLarge),
                    button(R.layout.button_tonal, R.string.browse_templates, R.drawable.ic_eye) {
                        tab = 1
                        show(Screen.HOME)
                    },
                ),
            )
        } else {
            grid(column, saved.map { it.first to it.second })
        }
    }

    /** Small widgets sit two to a row and wide ones get their own, each in its real shape. */
    private fun grid(column: LinearLayout, items: List<Pair<String?, String>>) {
        val gap = dp(12)
        val full = resources.displayMetrics.widthPixels - dp(32)
        val half = (full - gap) / 2
        var open: LinearLayout? = null
        var shown = 0
        items.forEach { (id, saved) ->
            val widget = runCatching { Parser.parse(saved, Theme.colors(this)) }.getOrNull()
            val wide = widget != null && widget.cols > widget.rows
            val view = tile(id, saved, widget, if (wide) full else half)
            val row = open
            if (wide) {
                column.add(view)
                enter(view, shown++)
            } else if (row == null) {
                val next = LinearLayout(this)
                next.addView(view, LinearLayout.LayoutParams(half, ViewGroup.LayoutParams.WRAP_CONTENT))
                column.add(next)
                enter(view, shown++)
                open = next
            } else {
                val params = LinearLayout.LayoutParams(half, ViewGroup.LayoutParams.WRAP_CONTENT)
                params.leftMargin = gap
                row.addView(view, params)
                enter(view, shown++)
                open = null
            }
        }
    }

    private fun enter(view: View, position: Int) {
        view.alpha = 0f
        view.translationY = dp(16).toFloat()
        view.animate().alpha(1f).translationY(0f).setStartDelay(minOf(position, 6) * 35L).setDuration(220)
    }

    /** A widget in the grid. Templates have no id. */
    private fun tile(id: String?, saved: String, widget: Widget?, width: Int): View {
        val art = ImageView(this).apply { adjustViewBounds = true }
        val name = widget?.name ?: getString(R.string.broken_widget)
        val inside = width - dp(24)
        if (widget != null) {
            // Capped so a long list stays light on memory; the view scales it to fit.
            val pixels = inside.coerceIn(1, 720)
            val height = (pixels * widget.rows / widget.cols).coerceAtLeast(1)
            art.setImageBitmap(Renderer.render(widget, Data.now(this), pixels, height, images(), true).bitmap)
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            addView(art, inside, ViewGroup.LayoutParams.WRAP_CONTENT)
            add(text(name, M.style.TextAppearance_Material3_LabelLarge).apply { maxLines = 1 }, 8)
        }
        return MaterialCardView(this).apply {
            radius = dp(24).toFloat()
            strokeWidth = 0
            setCardBackgroundColor(themeColor(M.attr.colorSurfaceContainer))
            addView(inner)
            contentDescription = name
            setOnClickListener { open(saved, id, Screen.PREVIEW) }
            if (id != null) {
                setOnLongClickListener {
                    actions(id, saved, name)
                    true
                }
            }
        }
    }

    /** The preview sits on a soft wallpaper-like backdrop, so see-through widgets look as they will. */
    private fun stage(art: View, name: String, size: String): View {
        val backdrop = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                themeColor(M.attr.colorPrimaryContainer),
                themeColor(M.attr.colorSurfaceContainerHighest),
                themeColor(M.attr.colorTertiaryContainer),
            ),
        )
        backdrop.cornerRadius = dp(28).toFloat()
        val area = FrameLayout(this).apply {
            background = backdrop
            setPadding(dp(16), dp(32), dp(16), dp(32))
            addView(
                art,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER,
                ),
            )
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            add(area, 0)
            add(text(name, M.style.TextAppearance_Material3_TitleLarge), 16)
            add(text(size, M.style.TextAppearance_Material3_BodyMedium), 2)
        }
    }

    private fun actions(id: String, saved: String, name: String) {
        val choices = arrayOf(getString(R.string.duplicate), getString(R.string.share), getString(R.string.delete))
        MaterialAlertDialogBuilder(this)
            .setTitle(name)
            .setItems(choices) { _, which ->
                when (which) {
                    0 -> open(saved, null, Screen.CREATE)
                    1 -> share(saved)
                    else -> confirmDelete(name) {
                        Library.remove(this, id)
                        show(Screen.HOME)
                    }
                }
            }
            .show()
    }

    private fun confirmDelete(name: String, delete: () -> Unit) {
        MaterialAlertDialogBuilder(this)
            .setIcon(R.drawable.ic_delete)
            .setMessage(getString(R.string.delete_widget, name))
            .setPositiveButton(R.string.delete) { _, _ -> delete() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun share(value: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, value)
        startActivity(Intent.createChooser(send, getString(R.string.share)))
    }

    private fun create(column: LinearLayout) {
        column.add(
            card(
                text(getString(R.string.step_copy), M.style.TextAppearance_Material3_TitleMedium),
                text(getString(R.string.step_describe), M.style.TextAppearance_Material3_BodyMedium),
                button(R.layout.button_tonal, R.string.copy_prompt, R.drawable.ic_copy) {
                    copy(getString(R.string.prompt_url))
                },
                button(R.layout.button_text, R.string.copy_full_prompt, R.drawable.ic_copy) { copy(fullPrompt()) },
            ),
            0,
        )
        // One tap from the AI app's "copy" to a preview.
        column.add(button(R.layout.button_filled, R.string.paste_preview, R.drawable.ic_paste) { paste() }, 16)

        val input = layoutInflater.inflate(R.layout.field_code, column, false) as TextInputLayout
        input.editText?.setText(code)
        field = input
        column.add(input, 16)
        column.add(
            button(R.layout.button_tonal, R.string.preview, R.drawable.ic_eye) {
                keepInput()
                if (editing == null) draft = code
                show(Screen.PREVIEW)
            },
            8,
        )

        Images.names(this).forEach { name ->
            column.add(
                button(R.layout.button_text, R.string.images, R.drawable.ic_image) { copy(name) }.apply {
                    text = name
                    setOnLongClickListener {
                        confirmDelete(name) {
                            keepInput()
                            Images.remove(context, name)
                            FrondWidgetProvider.updateAll(context)
                            show(Screen.CREATE)
                        }
                        true
                    }
                },
                0,
            )
        }
        column.add(button(R.layout.button_text, R.string.add_image, R.drawable.ic_image) { pickImage() }, 8)
    }

    private fun paste() {
        val clip = getSystemService(ClipboardManager::class.java).primaryClip
        val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        if (pasted.isNullOrBlank()) {
            toast(R.string.clipboard_empty)
            return
        }
        code = pasted
        if (editing == null) draft = code
        show(Screen.PREVIEW)
    }

    private fun preview(column: LinearLayout) {
        val art = ImageView(this).apply { adjustViewBounds = true }
        val name: String
        val size: String
        try {
            val widget = Parser.parse(code, Theme.colors(this))
            val width = (resources.displayMetrics.widthPixels - dp(64)).coerceIn(1, 900)
            val height = width * widget.rows / widget.cols
            art.setImageBitmap(Renderer.render(widget, Data.now(this), width, height, images(), true).bitmap)
            name = widget.name
            size = getString(R.string.widget_size, widget.cols, widget.rows)
            art.contentDescription = name
        } catch (e: FrondError) {
            val message = e.message.orEmpty()
            column.add(
                card(
                    text(message, M.style.TextAppearance_Material3_BodyLarge).apply {
                        setTextColor(themeColor(androidx.appcompat.R.attr.colorError))
                        setTextIsSelectable(true)
                    },
                ),
                0,
            )
            column.add(button(R.layout.button_filled, R.string.copy_error, R.drawable.ic_copy) { copy(message) }, 24)
            column.add(button(R.layout.button_text, R.string.edit, R.drawable.ic_edit) { show(Screen.CREATE) }, 8)
            return
        }
        column.add(stage(art, name, size), 0)
        if (needsCalendar()) {
            column.add(
                button(R.layout.button_tonal, R.string.allow_calendar, R.drawable.ic_eye) {
                    requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), CALENDAR)
                },
                12,
            )
        }

        val placed = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && widgetId in FrondWidgetProvider.ids(this)
        val label = if (placed) R.string.apply_widget else R.string.add_widget
        column.add(button(R.layout.button_filled, label, R.drawable.ic_add) { addWidget() }, 20)
        row(
            column,
            button(R.layout.button_tonal, R.string.customize, R.drawable.ic_edit) {
                Customize(this, code) {
                    code = it
                    if (editing == null) draft = it
                    show(Screen.PREVIEW)
                }.show()
            },
            button(R.layout.button_tonal, R.string.save, R.drawable.ic_save) {
                draft = ""
                editing = Library.save(this, editing, code)
                toast(R.string.saved)
                tab = 0
                show(Screen.HOME)
            },
        )
        row(
            column,
            button(R.layout.button_tonal, R.string.edit_code, R.drawable.ic_code) { show(Screen.CREATE) },
            button(R.layout.button_tonal, R.string.share_short, R.drawable.ic_share) { share(code) },
        )
    }

    private fun row(column: LinearLayout, first: View, second: View) {
        val row = LinearLayout(this)
        row.addView(first, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val params = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        params.leftMargin = dp(8)
        row.addView(second, params)
        column.add(row, 8)
    }

    private fun needsCalendar() =
        !Agenda.allowed(this) && Regex("\\{(nextEvent|event[23]|events)|\\bevents\\b *[<>=!]").containsMatchIn(code)

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode != CALENDAR) return
        FrondWidgetProvider.updateAll(this)
        show(screen)
    }

    private fun exportWidgets() {
        if (Library.all(this).isEmpty()) {
            toast(R.string.nothing_to_export)
            return
        }
        val create = Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/json")
            .putExtra(Intent.EXTRA_TITLE, "frond-widgets.json")
        @Suppress("DEPRECATION")
        startActivityForResult(create, EXPORT)
    }

    private fun importWidgets() {
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        @Suppress("DEPRECATION")
        startActivityForResult(pick, IMPORT)
    }

    private fun writeExport(uri: Uri) {
        val all = JSONArray(Library.all(this).map { it.second })
        val done = runCatching {
            contentResolver.openOutputStream(uri, "wt")!!.use { it.write(all.toString(2).toByteArray()) }
        }.isSuccess
        toast(if (done) R.string.exported else R.string.file_failed)
    }

    /** Takes an export file or a single widget. Anything that doesn't draw is skipped. */
    private fun readImport(uri: Uri) {
        val content = runCatching {
            contentResolver.openInputStream(uri)!!.use { stream ->
                val buffer = CharArray(2_000_000)
                val reader = stream.reader()
                var size = 0
                while (size < buffer.size) {
                    val read = reader.read(buffer, size, buffer.size - size)
                    if (read < 0) break
                    size += read
                }
                String(buffer, 0, size)
            }
        }.getOrNull()
        val codes = content?.let { value ->
            runCatching { JSONArray(value).let { a -> List(a.length()) { a.getString(it) } } }
                .getOrDefault(listOf(value))
        }.orEmpty()
        val good = codes.take(200).filter { runCatching { Parser.parse(it) }.isSuccess }
        good.forEach { Library.save(this, null, it) }
        if (good.isEmpty()) {
            toast(R.string.file_failed)
        } else {
            Toast.makeText(this, getString(R.string.imported, good.size), Toast.LENGTH_SHORT).show()
            tab = 0
            show(Screen.HOME)
        }
    }

    private fun images(): (String) -> Bitmap? = { Images.load(this, it) }

    /** The skill in docs/ is packaged into the app, so it always matches this version's renderer. */
    private fun fullPrompt(): String {
        val prompt = assets.open("frond-widget/SKILL.md").bufferedReader().use { it.readText() }
        val names = Images.names(this)
        if (names.isEmpty()) return prompt
        return prompt + "\n\nImages the user has added: " + names.joinToString()
    }

    private fun pickImage() {
        keepInput()
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("image/*")
        @Suppress("DEPRECATION")
        startActivityForResult(pick, PICK_IMAGE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) return
        when (requestCode) {
            EXPORT -> writeExport(uri)
            IMPORT -> readImport(uri)
            PICK_IMAGE -> {
                if (Images.add(this, uri) == null) toast(R.string.image_failed)
                show(Screen.CREATE)
            }
        }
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
            MaterialAlertDialogBuilder(this).setMessage(R.string.pin_unsupported)
                .setPositiveButton(android.R.string.ok, null).show()
            return
        }
        getSharedPreferences("pending", MODE_PRIVATE).edit().putString("code", code).apply()
        // Mutable so the launcher can add the new widget's id; the intent is explicit.
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val done = PendingIntent.getBroadcast(this, 0, Intent(this, PinReceiver::class.java), flags)
        manager.requestPinAppWidget(ComponentName(this, FrondWidgetProvider.providerFor(Parser.parse(code, Theme.colors(this)))), null, done)
    }

    private companion object {
        private const val REPO_URL = "https://github.com/wized2/Frond"
        private const val GALLERY_URL = "https://github.com/wized2/Frond/tree/beta/gallery"

        const val PICK_IMAGE = 1
        const val EXPORT = 2
        const val IMPORT = 3
        const val CALENDAR = 4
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
