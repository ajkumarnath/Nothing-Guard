package com.nothing.guard

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat

/**
 * Minimal 2x2 widget showing only the current overall Protection Centre shield.
 * It deliberately reuses the same six-feature effective-state calculation as the
 * existing Protection Centre widget.
 */
class ShieldOnlyWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_CONFIGURATION_CHANGED) {
            refreshAll(context)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ShieldOnlyWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { render(context, manager, it) }
        }

        private fun createStatusBitmap(context: Context, text: String, color: Int): Bitmap {
            val width = 720
            val height = 112
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val typeface = ResourcesCompat.getFont(context, R.font.ndot_55_caps)
                ?: Typeface.DEFAULT
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                this.typeface = typeface
                this.color = color
                textAlign = Paint.Align.CENTER
                textSize = 60f
                isFilterBitmap = true
            }

            // Keep the longest state label inside the widget's available width.
            val maxTextWidth = width - 32f
            val measuredWidth = paint.measureText(text)
            if (measuredWidth > maxTextWidth && measuredWidth > 0f) {
                paint.textSize *= maxTextWidth / measuredWidth
            }

            val baseline = (height - (paint.ascent() + paint.descent())) / 2f
            canvas.drawText(text, width / 2f, baseline, paint)
            return bitmap
        }

        private fun render(context: Context, manager: AppWidgetManager, widgetId: Int) {
            // Match the Home screen and 3x3 widget exactly: six owner-controlled switches.
            val protectionFeatures = ProtectionController.protectionFeatureStates(context)
            val activeCount = protectionFeatures.count { it }
            val icon = when {
                activeCount == 0 -> R.drawable.ng_ic_widget_shield_inactive
                activeCount < 3 -> R.drawable.ng_ic_widget_shield_partial
                else -> R.drawable.ng_ic_widget_shield_check
            }
            val status = when {
                activeCount == 0 -> "INACTIVE"
                activeCount < 3 -> "PARTIALLY ACTIVE"
                else -> "PROTECTED"
            }
            val night = (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            val views = RemoteViews(context.packageName, R.layout.widget_shield_only).apply {
                setImageViewResource(R.id.shield_only_icon, icon)
                setInt(R.id.shield_only_icon, "setColorFilter",
                    if (night) Color.WHITE else Color.rgb(24, 24, 24))
                // Render the status into a bitmap with the bundled NDot 55 font.
                // RemoteViews TextView font handling varies across launcher hosts, so
                // drawing the glyphs here guarantees the exact font is used by the widget.
                setImageViewBitmap(
                    R.id.shield_only_status,
                    createStatusBitmap(
                        context = context,
                        text = status,
                        color = if (night) Color.WHITE else Color.rgb(24, 24, 24)
                    )
                )
                setOnClickPendingIntent(
                    R.id.shield_only_root,
                    android.app.PendingIntent.getActivity(
                        context,
                        widgetId + 7200,
                        Intent(context, MainActivity::class.java).apply {
                            putExtra(ProtectionWidgetProvider.EXTRA_WIDGET_ROUTE, "home")
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            data = android.net.Uri.parse("nothingguard://widget/shield-only/$widgetId")
                        },
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
