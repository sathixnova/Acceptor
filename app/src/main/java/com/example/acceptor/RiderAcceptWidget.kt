package com.example.acceptor

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class RiderAcceptWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        // Refresh widget when app data changes
        if (intent.action == "com.example.acceptor.WIDGET_UPDATE") {
            refreshAllWidgets(context)
        }

        // Toggle Auto Accept on tap
        if (intent.action == "com.example.acceptor.WIDGET_TOGGLE") {
            val current = FareFilter.isServiceOn(context)
            FareFilter.setServiceOn(context, !current)
            refreshAllWidgets(context)
        }
    }

    companion object {

        /** Find all widget instances and refresh them */
        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, RiderAcceptWidget::class.java)
            )
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        /** Update a single widget with current data */
        fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)

            // ----- Auto Accept state -----
            val serviceOn = FareFilter.isServiceOn(context)
            views.setTextViewText(
                R.id.widget_accept_state,
                if (serviceOn) "ON" else "OFF"
            )
            views.setTextColor(
                R.id.widget_accept_state,
                if (serviceOn) 0xFF4CAF50.toInt() else 0xFFFF5252.toInt()
            )

            // ----- Today's earnings -----
            val todayRides = RideHistory.getTodayRides(context)
            val earnings = todayRides.sumOf { it.fare }
            val count = todayRides.size
            views.setTextViewText(
                R.id.widget_earnings_value,
                "₹$earnings · $count"
            )

            // ----- Tap on Auto Accept → toggle -----
            val toggleIntent = Intent(context, RiderAcceptWidget::class.java).apply {
                action = "com.example.acceptor.WIDGET_TOGGLE"
            }
            val togglePending = PendingIntent.getBroadcast(
                context,
                0,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_accept_label, togglePending)
            views.setOnClickPendingIntent(R.id.widget_accept_state, togglePending)

            // ----- Tap on earnings → open app -----
            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_earnings_label, openPending)
            views.setOnClickPendingIntent(R.id.widget_earnings_value, openPending)

            // ----- Push update -----
            manager.updateAppWidget(widgetId, views)
        }
    }
}