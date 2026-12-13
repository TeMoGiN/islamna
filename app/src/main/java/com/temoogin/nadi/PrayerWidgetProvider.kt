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
 * The prayer card on the home screen: display only. It shows the next prayer, its
 * time, the countdown and today's five times, and it carries no control at all —
 * silencing an adhan stays a thing he does inside the app.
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

        /** Redraw every card now, for when the place or the method changed under it. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PrayerWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) push(context, manager, ids)
        }

        private val NAME_IDS = intArrayOf(
            R.id.wFajrName, R.id.wDhuhrName, R.id.wAsrName, R.id.wMaghribName, R.id.wIshaName
        )
        private val TIME_IDS = intArrayOf(
            R.id.wFajrTime, R.id.wDhuhrTime, R.id.wAsrTime, R.id.wMaghribTime, R.id.wIshaTime
        )
        private val COL_IDS = intArrayOf(
            R.id.wColFajr, R.id.wColDhuhr, R.id.wColAsr, R.id.wColMaghrib, R.id.wColIsha
        )
        private val ICON_IDS = intArrayOf(
            R.id.wFajrIcon, R.id.wDhuhrIcon, R.id.wAsrIcon, R.id.wMaghribIcon, R.id.wIshaIcon
        )

        /**
         * Day or night for the whole card, decided by the same sky the app's own card
         * is painted with: light paper and a sun while the sun is up, dark paper and a
         * crescent after it sets. The colours are set here rather than left to the
         * night-qualified palette, so the card cannot end up stuck in one appearance
         * when the phone's own theme says otherwise.
         */
        private fun paint(views: RemoteViews, dark: Boolean) {
            val ink = if (dark) 0xFFE9E1CE.toInt() else 0xFF2A2118.toInt()
            val goldDeep = if (dark) 0xFFA9873C.toInt() else 0xFF8A6A28.toInt()
            val accent = if (dark) 0xFF6EE7A0.toInt() else 0xFF1B7F4B.toInt()
            val dim = if (dark) 0xFF9FB3A8.toInt() else 0xFF5E6F65.toInt()
            val rule = if (dark) 0xFFF2DFA8.toInt() else 0xFFE9D49B.toInt()
            views.setInt(
                R.id.widgetRoot, "setBackgroundResource",
                if (dark) R.drawable.bg_widget_card_night else R.drawable.bg_widget_card_ornate
            )
            views.setImageViewResource(
                R.id.wWatermark,
                R.drawable.ic_crescent_watermark
            )
            views.setImageViewResource(
                R.id.wSkyIcon,
                if (dark) R.drawable.ic_widget_moon else R.drawable.ic_widget_sky
            )
            // the next-prayer half is a green panel: its words are paper, and the
            // countdown is the pale green the panel carries
            val panelInk = if (dark) 0xFFE9E1CE.toInt() else 0xFFFBF4E3.toInt()
            views.setTextColor(R.id.wLabel, 0xFFE9D49B.toInt())
            views.setTextColor(R.id.wNextName, panelInk)
            views.setTextColor(R.id.wCountdownLabel, 0xFFE9D49B.toInt())
            views.setTextColor(R.id.wCountdown, if (dark) 0xFF6EE7A0.toInt() else 0xFF6EE7A0.toInt())
            for (id in NAME_IDS) views.setTextColor(id, goldDeep)
            for (id in TIME_IDS) views.setTextColor(id, ink)
            views.setTextColor(R.id.wEmptyText, ink)
        }

        fun push(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val state = WidgetData.read(context)
            for (id in ids) {
                // The height the card has now. MIN_HEIGHT is the height it has in the
                // other orientation, so taking it alone made a normal card look tiny and
                // collapsed it; the larger of the two is the one it is drawn at here.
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

        fun build(context: Context, state: WidgetState, heightDp: Int = 400): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer)
            paint(views, state.dark)
            views.setViewVisibility(R.id.wLabel, View.VISIBLE)
            views.setViewVisibility(R.id.wCountdownRow, View.VISIBLE)
            // The type fills the card it is given. The column of five is the limit on
            // itself: it has to hold five lines in the height the card has, so its
            // times move least. The next-prayer side takes the rest.
            val head = when {
                heightDp <= 0 -> 1f
                heightDp < 150 -> 0.85f
                heightDp < 200 -> 1f
                heightDp < 260 -> 1.1f
                else -> 1.22f
            }
            // The column is the narrow half, so its five rows are limited by the width
            // they are given, not by the height: a taller card is no wider, and growing
            // the type there only buys a clipped name. It keeps one size at every height.
            val foot = 0.8f
            fun size(id: Int, sp: Float) =
                views.setTextViewTextSize(id, android.util.TypedValue.COMPLEX_UNIT_SP, sp)
            size(R.id.wLabel, 13f * head)
            size(R.id.wNextName, 34f * head)
            // The countdown words are the longest line on the card. They grow with the
            // card until the next line would wrap, then they stop: a taller card is no
            // wider, so beyond that point the only thing more size buys is a second line.
            size(R.id.wCountdownLabel, minOf(15f * head, 12.5f))
            size(R.id.wCountdown, 17f * head)
            for (id in NAME_IDS) size(id, 18f * foot)
            for (id in TIME_IDS) size(id, 18f * foot)
            if (!state.hasCity) {
                views.setViewVisibility(R.id.wBody, View.GONE)
                views.setViewVisibility(R.id.wEmpty, View.VISIBLE)
                views.setTextViewText(R.id.wEmptyText, context.getString(R.string.widget_no_city))
            } else {
                views.setViewVisibility(R.id.wBody, View.VISIBLE)
                views.setViewVisibility(R.id.wEmpty, View.GONE)
                views.setTextViewText(R.id.wLabel, context.getString(R.string.next_prayer))
                views.setTextViewText(R.id.wNextName, state.nextName)
                views.setTextViewText(
                    R.id.wCountdownLabel,
                    context.getString(R.string.widget_countdown_words, state.nextName)
                )
                views.setTextViewText(R.id.wCountdown, state.countdown)
                for (i in 0 until minOf(NAME_IDS.size, state.times.size)) {
                    views.setTextViewText(NAME_IDS[i], state.times[i].first)
                    views.setTextViewText(TIME_IDS[i], state.times[i].second)
                    // the two night prayers carry the crescent, the rest the sun
                    views.setImageViewResource(
                        ICON_IDS[i],
                        when {
                            i < 3 -> R.drawable.ic_widget_sky
                            state.dark -> R.drawable.ic_widget_moon
                            else -> R.drawable.ic_widget_moon_gold
                        }
                    )
                }
                // The coming prayer is marked in the column; every other row is plain.
                val nextIndex = state.times.indexOfFirst { it.first == state.nextName }
                views.setImageViewResource(
                    R.id.wSkyIcon,
                    when {
                        nextIndex < 3 -> R.drawable.ic_widget_sky
                        state.dark -> R.drawable.ic_widget_moon
                        else -> R.drawable.ic_widget_moon_gold
                    }
                )
                val accent = if (state.dark) 0xFF6EE7A0.toInt() else 0xFF1B7F4B.toInt()
                for (i in COL_IDS.indices) {
                    val marked = i == nextIndex
                    views.setInt(
                        COL_IDS[i], "setBackgroundResource",
                        when {
                            !marked -> R.drawable.bg_widget_row_bar
                            else -> R.drawable.bg_widget_row_bar_next
                        }
                    )
                    if (marked) {
                        views.setTextColor(NAME_IDS[i], 0xFFFBF4E3.toInt())
                        views.setTextColor(TIME_IDS[i], 0xFFFBF4E3.toInt())
                    }
                }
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
