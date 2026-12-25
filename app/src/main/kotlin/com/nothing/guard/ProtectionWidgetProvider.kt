package com.nothing.guard

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews

class ProtectionWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        when (intent.action) {
            ACTION_NEXT, ACTION_PREVIOUS -> if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val current = prefs.getInt("page_$id", 0)
                val next = when (intent.action) {
                    ACTION_NEXT -> 1
                    ACTION_PREVIOUS -> 0
                    else -> current
                }
                if (next != current) {
                    prefs.edit().putInt("page_$id", next).apply()
                    render(context, id, showIndicator = true)
                    val handler = Handler(Looper.getMainLooper())
                    handler.postDelayed({
                        // RemoteViews has no continuously running property animator.
                        // Apply small alpha steps so the indicator fades smoothly
                        // instead of disappearing in a single visibility change.
                        for (step in 1..INDICATOR_FADE_STEPS) {
                            handler.postDelayed({
                                val currentPage = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                    .getInt("page_$id", 0)
                                if (currentPage == next) {
                                    val alpha = 1f - (step.toFloat() / INDICATOR_FADE_STEPS)
                                    render(context, id, showIndicator = true, indicatorAlpha = alpha)
                                    if (step == INDICATOR_FADE_STEPS) {
                                        render(context, id, showIndicator = false)
                                    }
                                }
                            }, step * INDICATOR_FADE_STEP_MS)
                        }
                    }, INDICATOR_DURATION_MS)
                }
            }
        }
    }

    companion object {
        const val ACTION_NEXT = "com.nothing.guard.widget.NEXT_PAGE"
        const val ACTION_PREVIOUS = "com.nothing.guard.widget.PREVIOUS_PAGE"
        const val EXTRA_WIDGET_ROUTE = "com.nothing.guard.extra.WIDGET_ROUTE"
        private const val PREFS = "nothing_guard_widget_state"
        private const val INDICATOR_DURATION_MS = 3000L
        private const val INDICATOR_FADE_STEPS = 12
        private const val INDICATOR_FADE_STEP_MS = 100L

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ProtectionWidgetProvider::class.java))
            ids.forEach { render(context, it) }
            ShieldOnlyWidgetProvider.refreshAll(context)
        }

        private fun render(context: Context, id: Int, showIndicator: Boolean = false, indicatorAlpha: Float = 1f) {
            val manager = AppWidgetManager.getInstance(context)
            val page = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("page_$id", 0)
            val views = ProtectionWidgetFactory.createPage(context, page)
            views.setViewVisibility(R.id.widget_previous, if (page == 1) android.view.View.VISIBLE else android.view.View.GONE)
            views.setViewVisibility(R.id.widget_next, if (page == 0) android.view.View.VISIBLE else android.view.View.GONE)
            views.setImageViewResource(R.id.widget_dot_protection,
                if (page == 0) R.drawable.widget_dot_active else R.drawable.widget_dot_inactive)
            views.setImageViewResource(R.id.widget_dot_safe_zone,
                if (page == 1) R.drawable.widget_dot_active else R.drawable.widget_dot_inactive)
            views.setViewVisibility(R.id.widget_page_indicator,
                if (showIndicator) android.view.View.VISIBLE else android.view.View.GONE)
            views.setFloat(R.id.widget_page_indicator, "setAlpha", indicatorAlpha.coerceIn(0f, 1f))
            views.setOnClickPendingIntent(R.id.widget_previous, actionPendingIntent(context, id, ACTION_PREVIOUS, 1))
            views.setOnClickPendingIntent(R.id.widget_next, actionPendingIntent(context, id, ACTION_NEXT, 2))
            val route = if (page == 0) "home" else "settings_safe_zones"
            val openIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_WIDGET_ROUTE, route)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                data = android.net.Uri.parse("nothingguard://widget/open/$id/$page")
            }
            val openPending = PendingIntent.getActivity(context, id * 10 + page + 3, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_content, openPending)
            manager.updateAppWidget(id, views)
        }

        private fun actionPendingIntent(context: Context, id: Int, action: String, offset: Int): PendingIntent {
            val intent = Intent(context, ProtectionWidgetProvider::class.java).apply {
                this.action = action
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                data = android.net.Uri.parse("nothingguard://widget/$action/$id")
            }
            return PendingIntent.getBroadcast(context, id * 10 + offset, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
    }
}
