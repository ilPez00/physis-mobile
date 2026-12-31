package xyz.physis.mobile.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import xyz.physis.mobile.R

class PhysisWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_physis)
            views.setTextViewText(R.id.widget_status, "Connected")
            views.setTextViewText(R.id.widget_last_memory, "Tap to open Physis")
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
