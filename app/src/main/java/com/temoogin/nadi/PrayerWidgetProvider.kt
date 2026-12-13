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
        private val CORNER_DAY = intArrayOf(
            R.drawable.ic_corner_tl, R.drawable.ic_corner_tr,
            R.drawable.ic_corner_bl, R.drawable.ic_corner_br
        )
        private val CORNER_NIGHT = intArrayOf(
            R.drawable.ic_corner_tl_night, R.drawable.ic_corner_tr_night,
            R.drawable.ic_corner_bl_night, R.drawable.ic_corner_br_night
        )
        private val CORNER_IDS = intArrayOf(
            R.id.wCornerTopStart, R.id.wCornerTopEnd,
            R.id.wCornerBottomStart, R.id.wCornerBottomEnd
        )

        /**
         * Day or night for the whole card, decided by the theme he set inside the app
         * and by nothing else. Every colour the card wears is written out here or in
         * the card's own drawables: the launcher inflates the card, so anything left to
         * a @color token would follow the launcher's night mode instead of his choice.
         */
        /**
         * The largest size, up to [max], at which [text] stays on one line inside the
         * coming-prayer panel. With no width to go on it is simply [max].
         */
        /** The card splits by these weights: the column of five times, then the panel. */
        private const val TIMES_WEIGHT = 1f
        private const val PANEL_WEIGHT = 1.42f
        /** The panel's own horizontal inset: no line may touch its edge. */
        private const val PANEL_INSET_DP = 11f

        private fun oneLineSize(
            context: Context,
            text: String,
            max: Float,
            widthDp: Int
        ): Float {
            if (widthDp <= 0 || text.isEmpty()) return max
            val dm = context.resources.displayMetrics
            val panelPx = ((widthDp - 40f) * (PANEL_WEIGHT / (PANEL_WEIGHT + TIMES_WEIGHT)) - 2f * PANEL_INSET_DP - 4f) * dm.density
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            paint.textSize = max * dm.density
            val need = paint.measureText(text)
            if (need <= panelPx) return max
            return max * (panelPx / need)
        }

        private fun paint(views: RemoteViews, dark: Boolean) {
            val ink = if (dark) 0xFFFBF4E3.toInt() else 0xFF2A2118.toInt()
            val nameInk = if (dark) 0xFFE9D49B.toInt() else 0xFF8A6A28.toInt()
            views.setInt(
                R.id.widgetRoot, "setBackgroundResource",
                if (dark) R.drawable.bg_widget_card_night else R.drawable.bg_widget_card_ornate
            )
            views.setInt(
                R.id.wNextBlock, "setBackgroundResource",
                if (dark) R.drawable.bg_widget_next_panel_night
                else R.drawable.bg_widget_next_panel
            )
            // each corner has its own orientation, so the bracket hugs the corner
            // it belongs to instead of lying across it
            val corners = if (dark) CORNER_NIGHT else CORNER_DAY
            for (i in CORNER_IDS.indices) views.setImageViewResource(CORNER_IDS[i], corners[i])
            views.setImageViewResource(R.id.wWatermark, R.drawable.ic_crescent_watermark)
            views.setImageViewResource(
                R.id.wSkyIcon,
                if (dark) R.drawable.ic_widget_moon else R.drawable.ic_widget_sun
            )
            // The next-prayer half is the panel: paper type on it, the caption in the
            // pale gold, and the countdown the light green that reads on deep green.
            views.setTextColor(R.id.wLabel, 0xFFE9D49B.toInt())
            views.setTextColor(R.id.wNextName, 0xFFFBF4E3.toInt())
            views.setTextColor(R.id.wCountdownLabel, 0xFFE9D49B.toInt())
            // the countdown is the same cream as the coming prayer's name on the panel
            views.setTextColor(R.id.wCountdown, 0xFFFBF4E3.toInt())
            for (id in NAME_IDS) views.setTextColor(id, nameInk)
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
                val width = runCatching {
                    val o = manager.getAppWidgetOptions(id)
                    maxOf(
                        o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0),
                        o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
                    )
                }.getOrDefault(0)
                val height = runCatching {
                    val o = manager.getAppWidgetOptions(id)
                    maxOf(
                        o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0),
                        o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
                    )
                }.getOrDefault(0)
                manager.updateAppWidget(id, build(context, state, height, width))
            }
        }

        fun build(
            context: Context,
            state: WidgetState,
            heightDp: Int = 400,
            widthDp: Int = 0
        ): RemoteViews {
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
            // dp, not sp: the card is laid out by the launcher, and an sp size would
            // follow the phone's font scale, so the same card would come out smaller on
            // a phone set to a small font and the renders would stop matching the screen.
            fun size(id: Int, dp: Float) =
                views.setTextViewTextSize(id, android.util.TypedValue.COMPLEX_UNIT_DIP, dp)
            val words = context.getString(R.string.widget_countdown_words, state.nextName)
            size(R.id.wLabel, 20f * head)
            size(R.id.wNextName, 46f * head)
            // The countdown words are the longest line on the card. They grow with the
            // card until the next line would wrap, then they stop: a taller card is no
            // wider, so beyond that point the only thing more size buys is a second line.
            size(R.id.wCountdownLabel, oneLineSize(context, words, 19f * head, widthDp))
            // The countdown is one line, always. The panel's width follows from the
            // card's own width, so the size is measured against it and stepped down
            // only as far as the longest countdown needs.
            size(R.id.wCountdown, oneLineSize(context, state.countdown, 22f * head, widthDp))
            for (id in NAME_IDS) size(id, 19f * foot)
            for (id in TIME_IDS) size(id, 19f * foot)
            if (!state.hasCity) {
                views.setViewVisibility(R.id.wBody, View.GONE)
                views.setViewVisibility(R.id.wEmpty, View.VISIBLE)
                views.setTextViewText(R.id.wEmptyText, context.getString(R.string.widget_no_city))
            } else {
                views.setViewVisibility(R.id.wBody, View.VISIBLE)
                views.setViewVisibility(R.id.wEmpty, View.GONE)
                views.setTextViewText(R.id.wLabel, context.getString(R.string.next_prayer))
                views.setTextViewText(R.id.wNextName, state.nextName)
                views.setTextViewText(R.id.wCountdownLabel, words)
                views.setTextViewText(R.id.wCountdown, state.countdown)
                for (i in 0 until minOf(NAME_IDS.size, state.times.size)) {
                    views.setTextViewText(NAME_IDS[i], state.times[i].first)
                    views.setTextViewText(TIME_IDS[i], state.times[i].second)
                    // the two night prayers carry the crescent, the rest the sun
                    views.setImageViewResource(
                        ICON_IDS[i],
                        when {
                            i < 3 -> R.drawable.ic_widget_sun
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
                        nextIndex < 3 -> R.drawable.ic_widget_sun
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
                            !state.dark && !marked -> R.drawable.bg_widget_row_bar
                            !state.dark -> R.drawable.bg_widget_row_bar_next
                            !marked -> R.drawable.bg_widget_row_bar_night
                            else -> R.drawable.bg_widget_row_bar_next_night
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
