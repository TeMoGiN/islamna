package com.temoogin.nadi

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/**
 * The prayer card on the home screen, in the two sizes he approved: ٤×٢ with the date,
 * the place, the coming prayer, its countdown, the prayer after it and the wird; and
 * ٤×١ with the coming prayer and the countdown alone.
 *
 * Every number comes from [WidgetData], the same read the app's own screens use, so the
 * card cannot say a minute the app does not say. It carries no control at all: silencing
 * an adhan stays a thing he does inside the app.
 */
class PrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        push(context, manager, ids)
        WidgetRefresh.schedule(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PrayerWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) push(context, manager, ids)
            WidgetRefresh.schedule(context)
        }
    }

    override fun onDisabled(context: Context) {
        WidgetRefresh.cancel(context)
    }

    companion object {

        const val ACTION_REFRESH = "com.temoogin.nadi.WIDGET_REFRESH"

        /**
         * The height from which the card has room for the ٤×٢ design. A ٤×٢ cell on his
         * launcher is about 110dp and a ٤×١ about 40dp, so the line sits between them.
         */
        private const val TWO_ROWS_DP = 80

        /** Redraw every card now, for when the place or the method changed under it. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PrayerWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) push(context, manager, ids)
        }

        fun push(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val state = WidgetData.read(context)
            for (id in ids) {
                // MIN_HEIGHT is the height in the other orientation, so the taller of the
                // two is the height the card is actually drawn at here.
                val height = runCatching {
                    val o = manager.getAppWidgetOptions(id)
                    maxOf(
                        o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0),
                        o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
                    )
                }.getOrDefault(0)
                manager.updateAppWidget(id, build(context, state, height))
            }
        }

        /** The short countdown the ٤×١ card uses: «بعد ١ س ١٨ د». */
        private fun shortCountdown(minutesLeft: Long): String {
            val minutes = minutesLeft.coerceAtLeast(0L).toInt()
            val h = minutes / 60
            val m = minutes % 60
            val hours = if (h > 0) TimeFormat.arabic(h) + " س " else ""
            return "بعد " + hours + TimeFormat.arabic(m) + " د"
        }

        /**
         * The old call carried a width as well. The two approved sizes need only the
         * height, so the width is accepted and ignored rather than left to break the
         * callers that still pass it.
         */
        fun build(
            context: Context,
            state: WidgetState,
            heightDp: Int,
            widthDp: Int
        ): RemoteViews = build(context, state, heightDp)

        fun build(
            context: Context,
            state: WidgetState,
            heightDp: Int = 400
        ): RemoteViews {
            val dark = state.dark
            val twoRows = heightDp <= 0 || heightDp >= TWO_ROWS_DP
            val ink = if (dark) 0xFFFBF4E3.toInt() else 0xFF2A2118.toInt()
            val dim = if (dark) 0xFFB9C4BC.toInt() else 0xFF6B6152.toInt()
            val gold = if (dark) 0xFFE9D49B.toInt() else 0xFF8A6A28.toInt()
            val card = if (dark) R.drawable.bg_widget_card_night else R.drawable.bg_widget_card_ornate

            val views = RemoteViews(
                context.packageName,
                if (twoRows) R.layout.widget_prayer_2x else R.layout.widget_prayer_1x
            )
            views.setInt(R.id.widgetRoot, "setBackgroundResource", card)

            if (!twoRows) {
                val line = if (state.hasCity) state.nextName + " · " + state.nextTime else ""
                views.setTextViewText(R.id.wOneLine, line)
                views.setTextColor(R.id.wOneLine, ink)
                views.setTextColor(R.id.wOneCountdown, gold)
                views.setTextViewText(
                    R.id.wOneCountdown,
                    if (state.hasCity) shortCountdown(state.minutesLeft) else ""
                )
            } else if (!state.hasCity) {
                views.setViewVisibility(R.id.wBody, View.GONE)
                views.setViewVisibility(R.id.wEmptyText, View.VISIBLE)
                views.setTextColor(R.id.wEmptyText, ink)
                views.setTextViewText(
                    R.id.wEmptyText,
                    context.getString(R.string.widget_no_city)
                )
            } else {
                views.setViewVisibility(R.id.wBody, View.VISIBLE)
                views.setViewVisibility(R.id.wEmptyText, View.GONE)
                views.setTextViewText(R.id.wHijri, state.hijri)
                views.setTextColor(R.id.wHijri, gold)
                views.setTextViewText(R.id.wCity, state.cityName)
                views.setTextColor(R.id.wCity, dim)
                views.setTextViewText(R.id.wNextName, state.nextName)
                views.setTextColor(R.id.wNextName, ink)
                views.setTextViewText(R.id.wNextTime, state.nextTime)
                views.setTextColor(R.id.wNextTime, ink)
                views.setTextViewText(
                    R.id.wLine,
                    "بعد " + state.countdown + " · " + state.followingName + " " + state.followingTime
                )
                views.setTextColor(R.id.wLine, dim)
                views.setInt(R.id.wDivider, "setBackgroundColor", gold)
                views.setTextColor(R.id.wWirdLabel, ink)
                views.setTextColor(R.id.wWird, dim)
                views.setTextViewText(
                    R.id.wWird,
                    if (state.wirdTarget > 0)
                        TimeFormat.arabic(state.wirdRead) + " من " +
                            TimeFormat.arabic(state.wirdTarget) + " صفحات"
                    else "لا ورد بعد"
                )
            }

            // Tapping anywhere on the card opens the app; it changes nothing by itself.
            val open = Intent(context, MainActivity::class.java)
            views.setOnClickPendingIntent(
                R.id.widgetRoot,
                PendingIntent.getActivity(
                    context, 0, open,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            return views
        }
    }
}

/**
 * One wake-up at a time, and only as often as the countdown needs it. The alarm is
 * booked again by the receiver after every update, so the cadence follows the time
 * of day instead of running at a fixed rate.
 */
object WidgetRefresh {

    private const val REQUEST = 7301

    fun schedule(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val state = WidgetData.read(context)
        val delay = WidgetData.refreshDelayMillis(state.minutesLeft, state.hasCity)
        val at = System.currentTimeMillis() + delay
        runCatching {
            if (delay <= 60_000L) {
                // inside the last ten minutes: the minute has to land on the minute
                manager.setWindow(AlarmManager.RTC, at, 20_000L, pending(context))
            } else {
                // farther out the system may batch this with everything else it wakes for
                manager.set(AlarmManager.RTC, at, pending(context))
            }
        }
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pending(context))
    }

    private fun pending(context: Context): PendingIntent {
        val intent = Intent(context, PrayerWidgetProvider::class.java)
            .setAction(PrayerWidgetProvider.ACTION_REFRESH)
        return PendingIntent.getBroadcast(
            context, REQUEST, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
