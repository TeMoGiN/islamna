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

        private val NAME_IDS = intArrayOf(
            R.id.wFajrName, R.id.wDhuhrName, R.id.wAsrName, R.id.wMaghribName, R.id.wIshaName
        )
        private val TIME_IDS = intArrayOf(
            R.id.wFajrTime, R.id.wDhuhrTime, R.id.wAsrTime, R.id.wMaghribTime, R.id.wIshaTime
        )
        private val COL_IDS = intArrayOf(
            R.id.wColFajr, R.id.wColDhuhr, R.id.wColAsr, R.id.wColMaghrib, R.id.wColIsha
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
            val rule = if (dark) 0xFFF2DFA8.toInt() else 0xFFE9D49B.toInt()
            views.setInt(
                R.id.widgetRoot, "setBackgroundResource",
                if (dark) R.drawable.bg_widget_card_night else R.drawable.bg_widget_card_day
            )
            views.setInt(R.id.wRule, "setBackgroundColor", rule)
            views.setImageViewResource(
                R.id.wSkyIcon,
                if (dark) R.drawable.ic_widget_moon else R.drawable.ic_widget_sky
            )
            views.setTextColor(R.id.wLabel, goldDeep)
            views.setTextColor(R.id.wNextName, ink)
            views.setTextColor(R.id.wNextTime, ink)
            views.setTextColor(R.id.wCountdownLabel, goldDeep)
            views.setTextColor(R.id.wCountdown, accent)
            for (id in NAME_IDS) views.setTextColor(id, goldDeep)
            for (id in TIME_IDS) views.setTextColor(id, ink)
            views.setTextColor(R.id.wEmptyText, ink)
        }

        fun push(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val state = WidgetData.read(context)
            for (id in ids) {
                // Each card is laid out for the height it actually has: on a short one
                // the caption goes and the countdown is set smaller, so nothing is
                // clipped in half and the times below keep their room.
                val height = runCatching {
                    manager.getAppWidgetOptions(id)
                        .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                }.getOrDefault(0)
                manager.updateAppWidget(id, build(context, state, height))
            }
        }

        fun build(context: Context, state: WidgetState, heightDp: Int = 400): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer)
            paint(views, state.dark)
            // Below this the card has room for the prayer, the remaining time and the
            // five times, and nothing else. The caption is what gives way first.
            val tight = heightDp in 1..220
            // On the shortest card the second line goes altogether and the remaining
            // time rides beside the prayer name, so there is no line left to clip.
            views.setViewVisibility(R.id.wLabel, if (tight) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.wCountdownRow, if (tight) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.wCountdownInline, if (tight) View.VISIBLE else View.GONE)
            views.setTextViewTextSize(
                R.id.wCountdown, android.util.TypedValue.COMPLEX_UNIT_SP,
                if (tight) 13f else 15f
            )
            views.setTextViewTextSize(
                R.id.wCountdownInline, android.util.TypedValue.COMPLEX_UNIT_SP,
                if (tight) 13f else 15f
            )
            views.setTextViewTextSize(
                R.id.wNextName, android.util.TypedValue.COMPLEX_UNIT_SP,
                if (tight) 22f else 26f
            )
            if (!state.hasCity) {
                views.setViewVisibility(R.id.wBody, View.GONE)
                views.setViewVisibility(R.id.wEmpty, View.VISIBLE)
                views.setTextViewText(R.id.wEmptyText, context.getString(R.string.widget_no_city))
            } else {
                views.setViewVisibility(R.id.wBody, View.VISIBLE)
                views.setViewVisibility(R.id.wEmpty, View.GONE)
                views.setTextViewText(R.id.wLabel, context.getString(R.string.next_prayer))
                views.setTextViewText(R.id.wNextName, state.nextName)
                views.setTextViewText(R.id.wNextTime, state.nextTime)
                views.setTextViewText(
                    R.id.wCountdownLabel,
                    context.getString(R.string.countdown_label_named, state.nextName)
                )
                views.setTextViewText(R.id.wCountdown, state.countdown)
                views.setTextViewText(R.id.wCountdownInline, state.countdown)
                for (i in 0 until minOf(NAME_IDS.size, state.times.size)) {
                    views.setTextViewText(NAME_IDS[i], state.times[i].first)
                    views.setTextViewText(TIME_IDS[i], state.times[i].second)
                }
                // The coming prayer is marked in the row; every other column is plain.
                val nextIndex = state.times.indexOfFirst { it.first == state.nextName }
                for (i in COL_IDS.indices) {
                    val bg = if (i != nextIndex) 0
                    else if (state.dark) R.drawable.bg_widget_marked_night
                    else R.drawable.bg_widget_marked_day
                    views.setInt(COL_IDS[i], "setBackgroundResource", bg)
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
