package com.temoogin.nadi

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * ودجت آية اليوم: the same verse the home card shows, on the home screen itself. It
 * reads the verse from the mushaf already on the phone, so the widget works with the
 * radio off and costs nothing. Android refreshes it; opening the app refreshes it too,
 * so the verse turns over with the day without a background service.
 */
class AyahWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) manager.updateAppWidget(id, views(context))
    }

    private fun views(context: Context): RemoteViews {
        val view = RemoteViews(context.packageName, R.layout.widget_ayah)
        val today = DailyVerse.today(context)
        if (today == null) {
            view.setTextViewText(R.id.widgetAyahText, context.getString(R.string.study_empty))
            view.setTextViewText(R.id.widgetAyahRef, "")
            return view
        }
        val (text, verse) = today
        val name = Quran.index(context).firstOrNull { it.number == verse.surah }?.name ?: ""
        val digits = StringBuilder()
        for (c in verse.ayah.toString()) digits.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
        view.setTextViewText(R.id.widgetAyahText, text)
        view.setTextViewText(R.id.widgetAyahRef, context.getString(R.string.study_ref, name, digits.toString()))
        return view
    }

    companion object {
        /** Called from the app when it opens, so the widget follows the day. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, AyahWidgetProvider::class.java))
            if (ids == null || ids.isEmpty()) return
            val intent = Intent(context, AyahWidgetProvider::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            context.sendBroadcast(intent)
        }
    }
}
