package com.endroid.frond

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.IOException

/** Widgets the user saved in the app, newest first. */
object Library {
    private fun prefs(context: Context) = context.getSharedPreferences("library", Context.MODE_PRIVATE)

    fun all(context: Context): List<Pair<String, String>> = prefs(context).all
        .mapNotNull { (id, code) -> (code as? String)?.let { id to it } }
        .sortedByDescending { it.first }

    fun get(context: Context, id: String): String? = prefs(context).getString(id, null)

    /** Saves the code and returns its id. Placed widgets that showed the old code follow the edit. */
    fun save(context: Context, id: String?, code: String): String {
        val key = id ?: all(context).firstOrNull { it.second == code }?.first
            ?: generateSequence(System.currentTimeMillis()) { it + 1 }.map { it.toString() }
                .first { get(context, it) == null }
        val old = get(context, key)
        prefs(context).edit().putString(key, code).apply()
        if (old != null && old != code) {
            FrondWidgetProvider.ids(context)
                .filter { Store.get(context, it) == old }
                .forEach { Store.put(context, it, code) }
            FrondWidgetProvider.updateAll(context)
        }
        return key
    }

    fun remove(context: Context, id: String) = prefs(context).edit().remove(id).apply()
}

/** Pictures the user added, referred to by name in "image" layers. Picking needs no permission. */
object Images {
    private const val MAX_SIDE = 1024

    private fun dir(context: Context) = File(context.filesDir, "images").apply { mkdirs() }

    fun names(context: Context): List<String> = dir(context).list().orEmpty().sorted()

    fun load(context: Context, name: String): Bitmap? {
        // Only names we created ourselves, so widget code can't reach other files.
        if (name !in names(context)) return null
        return BitmapFactory.decodeFile(File(dir(context), name).path)
    }

    fun remove(context: Context, name: String) {
        if (name in names(context)) File(dir(context), name).delete()
    }

    /** Copies a picked picture, scaled down to limit memory. Returns its name, or null. */
    fun add(context: Context, uri: Uri): String? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
        bitmap?.let {
            val name = generateSequence(1) { n -> n + 1 }.map { n -> "photo$n" }
                .first { n -> n !in names(context) }
            File(dir(context), name).outputStream().use { out -> it.compress(Bitmap.CompressFormat.PNG, 100, out) }
            name
        }
    } catch (e: IOException) {
        null
    } catch (e: SecurityException) {
        null
    }
}
