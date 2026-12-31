package com.endroid.frond

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

fun Context.dp(value: Int) = (value * resources.displayMetrics.density).toInt()

fun Context.rounded(color: Int, radius: Int = 20) = GradientDrawable().apply {
    setColor(getColor(color))
    cornerRadius = dp(radius).toFloat()
}

fun Context.label(text: CharSequence, size: Float = 15f, color: Int = R.color.text, bold: Boolean = false) =
    TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(getColor(color))
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

/** A pill button: green for the main action, quieter otherwise. */
fun Context.pill(text: Int, primary: Boolean = false, action: () -> Unit) = TextView(this).apply {
    setText(text)
    textSize = 16f
    typeface = Typeface.DEFAULT_BOLD
    gravity = Gravity.CENTER
    minHeight = dp(52)
    setPadding(dp(16), dp(8), dp(16), dp(8))
    setTextColor(getColor(if (primary) R.color.background else R.color.text))
    background = rounded(if (primary) R.color.accent else R.color.deep, 28)
    isClickable = true
    isFocusable = true
    setOnClickListener { action() }
}

fun ViewGroup.addSpaced(view: View, top: Int = 14, width: Int = ViewGroup.LayoutParams.MATCH_PARENT) {
    val params = LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)
    params.topMargin = context.dp(top)
    addView(view, params)
}

fun Context.card(vararg children: View) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    background = rounded(R.color.surface)
    setPadding(dp(18), dp(6), dp(18), dp(18))
    children.forEach { addSpaced(it, 12) }
}

/** The faint dot grid from the brand style. */
class DotGrid(context: Context) : Drawable() {
    private val paint = Paint()
    private val base = context.getColor(R.color.background)

    init {
        val step = context.dp(20)
        val tile = Bitmap.createBitmap(step, step, Bitmap.Config.ARGB_8888)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.dot) }
        Canvas(tile).drawCircle(step / 2f, step / 2f, context.dp(1).toFloat(), dot)
        paint.shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    override fun draw(canvas: Canvas) {
        canvas.drawColor(base)
        canvas.drawRect(bounds, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(filter: ColorFilter?) {
        paint.colorFilter = filter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}
