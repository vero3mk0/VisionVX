package com.visionvx.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.visionvx.app.MainActivity
import com.visionvx.app.R
import com.visionvx.app.ui.Routes

/** Home-screen shortcuts. Each button opens one screen in the app. The widget shows no game data. */
class VxWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildViews(context))
        }
    }

    companion object {
        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_vx)
            views.setOnClickPendingIntent(R.id.widget_root, openRoute(context, Routes.HOME, 1))
            views.setOnClickPendingIntent(R.id.widget_btn_sens, openRoute(context, Routes.SENSITIVITY, 2))
            views.setOnClickPendingIntent(R.id.widget_btn_perf, openRoute(context, Routes.PERFORMANCE, 3))
            views.setOnClickPendingIntent(R.id.widget_btn_overlay, openRoute(context, Routes.OVERLAY, 4))
            return views
        }

        private fun openRoute(context: Context, route: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_ROUTE, route)
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
