package com.endroid.frond

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.AlarmClock
import android.util.TypedValue
import android.widget.RemoteViews

/** Saved widget code, per placed widget. */
object Store {
    private fun prefs(context: Context) = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    fun get(context: Context, id: Int): String? = prefs(context).getString("$id", null)

    fun put(context: Context, id: Int, code: String) = prefs(context).edit().putString("$id", code).apply()

    fun remove(context: Context, id: Int) = prefs(context).edit().remove("$id").apply()
}

/**
 * Android limits when a widget can redraw: updatePeriodMillis is at least 30 minutes, battery
 * broadcasts can't be declared in the manifest, and periodic jobs run at most every 15 minutes.
 * Exact time needs a clock layer, which Android updates itself.
 */
open class FrondWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REFRESH, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED,
            -> updateAll(context)
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
        schedule(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, options: Bundle,
    ) = update(context, manager, id)

    override fun onDeleted(context: Context, ids: IntArray) = ids.forEach { Store.remove(context, it) }

    override fun onDisabled(context: Context) {
        // Another widget size may still be on screen.
        if (ids(context).isEmpty()) context.getSystemService(JobScheduler::class.java).cancel(JOB_ID)
    }

    companion object {
        private const val ACTION_REFRESH = "com.endroid.frond.REFRESH"
        private const val JOB_ID = 1
        const val THEME_JOB = 2

        fun ids(context: Context): IntArray {
            val manager = AppWidgetManager.getInstance(context)
            return listOf(
                FrondWidgetProvider::class.java, WideWidgetProvider::class.java, StripWidgetProvider::class.java,
            ).flatMap { manager.getAppWidgetIds(ComponentName(context, it)).asList() }.toIntArray()
        }

        /** Launchers take a pinned widget's size from its provider, so pick the closest one. */
        fun providerFor(widget: Widget): Class<out FrondWidgetProvider> = when {
            widget.cols < 3 -> FrondWidgetProvider::class.java
            widget.rows < 2 -> StripWidgetProvider::class.java
            else -> WideWidgetProvider::class.java
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            ids(context).forEach { update(context, manager, it) }
        }

        /** Redraws soon after the wallpaper colors change (Android 12+). */
        fun watchTheme(context: Context) {
            if (Build.VERSION.SDK_INT < 31) return
            val uri = Uri.parse("content://settings/secure/theme_customization_overlay_packages")
            context.getSystemService(JobScheduler::class.java).schedule(
                JobInfo.Builder(THEME_JOB, ComponentName(context, RefreshJob::class.java))
                    .addTriggerContentUri(JobInfo.TriggerContentUri(uri, 0))
                    .setTriggerContentMaxDelay(5000)
                    .build(),
            )
        }

        private fun schedule(context: Context) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            watchTheme(context)
            if (jobs.getPendingJob(JOB_ID) != null) return
            val service = ComponentName(context, RefreshJob::class.java)
            jobs.schedule(JobInfo.Builder(JOB_ID, service).setPeriodic(15 * 60 * 1000L).build())
        }

        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val views = try {
                Store.get(context, id)?.let {
                    build(context, manager, id, Parser.parse(it, Theme.colors(context)))
                }
                    ?: message(context, id, context.getString(R.string.widget_empty))
            } catch (e: FrondError) {
                message(context, id, e.message.orEmpty())
            }
            manager.updateAppWidget(id, views)
        }

        private fun message(context: Context, id: Int, text: String) =
            RemoteViews(context.packageName, R.layout.widget_message).apply {
                setTextViewText(R.id.message, text)
                val open = Intent(context, MainActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .setData(Uri.parse("frond://widget/$id"))
                setOnClickPendingIntent(R.id.message, activity(context, open))
            }

        private fun build(context: Context, manager: AppWidgetManager, id: Int, widget: Widget): RemoteViews {
            val options = manager.getAppWidgetOptions(id)
            fun px(dp: Float) = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.resources.displayMetrics,
            ).toInt()
            // Portrait size is min width x max height.
            val w = px(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widget.cols * 80).toFloat())
            val h = px(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, widget.rows * 80).toFloat())
            val rendered = Renderer.render(widget, Data.now(context), w, h, { Images.load(context, it) })
            // Zones are in bitmap pixels; stretch them if the bitmap was capped.
            val stretch = w.coerceAtLeast(1).toFloat() / rendered.bitmap.width

            val root = RemoteViews(context.packageName, R.layout.widget)
            root.setImageViewBitmap(R.id.art, rendered.bitmap)
            root.setContentDescription(R.id.art, widget.name)
            root.removeAllViews(R.id.overlay)

            fun place(zone: Zone, layout: Int, setup: RemoteViews.() -> Unit) {
                val views = RemoteViews(context.packageName, layout)
                val r = zone.rect
                views.setViewPadding(
                    R.id.zone,
                    (r.left * stretch).toInt().coerceAtLeast(0),
                    (r.top * stretch).toInt().coerceAtLeast(0),
                    (w - r.right * stretch).toInt().coerceAtLeast(0),
                    (h - r.bottom * stretch).toInt().coerceAtLeast(0),
                )
                views.setup()
                root.addView(R.id.overlay, views)
            }

            rendered.clocks.forEach { zone ->
                val layer = zone.layer
                val timer = layer.type == "timer"
                place(zone, if (timer) R.layout.zone_timer else R.layout.zone_clock) {
                    val view = if (timer) R.id.timer else R.id.clock
                    if (timer) {
                        val down = layer.strings["mode"] != "up"
                        val left = layer.until - System.currentTimeMillis()
                        // A finished countdown stays at zero instead of going negative.
                        val base = SystemClock.elapsedRealtime() + if (down) left.coerceAtLeast(0) else left
                        setChronometer(view, base, null, !down || left > 0)
                        setChronometerCountDown(view, down)
                    } else {
                        val format = layer.strings["format"] ?: "HH:mm"
                        setCharSequence(view, "setFormat12Hour", format)
                        setCharSequence(view, "setFormat24Hour", format)
                    }
                    val size = layer.numbers["fontSize"]?.eval(emptyMap())?.toFloat() ?: 32f
                    setTextViewTextSize(view, TypedValue.COMPLEX_UNIT_PX, size * zone.scale * stretch)
                    zone.color?.let { setTextColor(view, it) }
                }
            }
            rendered.taps.forEachIndexed { n, zone ->
                val tap = zone.layer.tap ?: return@forEachIndexed
                val pending = pending(context, id, n, tap) ?: return@forEachIndexed
                place(zone, R.layout.zone_tap) { setOnClickPendingIntent(R.id.tap, pending) }
            }
            return root
        }

        private fun settingsAction(panel: String) = when (panel) {
            "wifi" -> android.provider.Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
            "battery" -> Intent.ACTION_POWER_USAGE_SUMMARY
            "display" -> android.provider.Settings.ACTION_DISPLAY_SETTINGS
            "sound" -> android.provider.Settings.ACTION_SOUND_SETTINGS
            "storage" -> android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS
            else -> android.provider.Settings.ACTION_SETTINGS
        }

        private fun activity(context: Context, intent: Intent): PendingIntent =
            PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        private fun pending(context: Context, id: Int, n: Int, tap: Tap): PendingIntent? {
            // A unique data URI keeps PendingIntents for different zones apart.
            val key = Uri.parse("frond://tap/$id/$n")
            return when (tap.action) {
                "refresh" -> PendingIntent.getBroadcast(
                    context,
                    0,
                    Intent(context, FrondWidgetProvider::class.java).setAction(ACTION_REFRESH).setData(key),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                "open_alarms" -> activity(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))
                "open_calendar" -> activity(
                    context,
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR),
                )
                "open_settings" -> activity(context, Intent(settingsAction(tap.target)))
                "open_app" -> context.packageManager.getLaunchIntentForPackage(tap.target)
                    ?.let { activity(context, it) }
                else -> activity(context, Intent(Intent.ACTION_VIEW, Uri.parse(tap.target)))
            }
        }
    }
}

class WideWidgetProvider : FrondWidgetProvider()

class StripWidgetProvider : FrondWidgetProvider()

/** Redraws for battery and date changes. */
class RefreshJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        FrondWidgetProvider.updateAll(this)
        // A content trigger only fires once, so arm it again.
        if (params.jobId == FrondWidgetProvider.THEME_JOB && FrondWidgetProvider.ids(this).isNotEmpty()) {
            FrondWidgetProvider.watchTheme(this)
        }
        return false
    }

    override fun onStopJob(params: JobParameters) = false
}
