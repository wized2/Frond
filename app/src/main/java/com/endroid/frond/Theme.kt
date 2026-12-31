package com.endroid.frond

import android.content.Context
import android.content.res.Configuration
import android.os.Build

/** Material You colors from the wallpaper, so widgets can use "@primary" and friends. */
object Theme {
    fun colors(context: Context): Map<String, Int> {
        if (Build.VERSION.SDK_INT < 31) return Parser.DEFAULT_THEME
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        fun pick(dark: Int, light: Int) = context.getColor(if (night) dark else light)
        return mapOf(
            "primary" to pick(android.R.color.system_accent1_200, android.R.color.system_accent1_600),
            "onPrimary" to pick(android.R.color.system_accent1_800, android.R.color.system_accent1_0),
            "primaryContainer" to pick(android.R.color.system_accent1_700, android.R.color.system_accent1_100),
            "onPrimaryContainer" to pick(android.R.color.system_accent1_100, android.R.color.system_accent1_900),
            "secondary" to pick(android.R.color.system_accent2_200, android.R.color.system_accent2_600),
            "tertiary" to pick(android.R.color.system_accent3_200, android.R.color.system_accent3_600),
            "surface" to pick(android.R.color.system_neutral1_900, android.R.color.system_neutral1_50),
            "onSurface" to pick(android.R.color.system_neutral1_100, android.R.color.system_neutral1_900),
            "muted" to pick(android.R.color.system_neutral2_200, android.R.color.system_neutral2_700),
        )
    }
}
