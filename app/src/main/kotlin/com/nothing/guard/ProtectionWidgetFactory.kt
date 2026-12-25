package com.nothing.guard

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.nothing.guard.safezone.SafeZoneStore
import com.nothing.guard.safezone.Zone

class ProtectionWidgetFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    override fun onCreate() {}
    override fun onDataSetChanged() {}
    override fun onDestroy() {}
    override fun getCount(): Int = 2
    override fun getViewAt(position: Int): RemoteViews = createPage(context, position)
    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true

    companion object {
        fun createPage(context: Context, position: Int): RemoteViews {
            val factory = ProtectionWidgetFactory(context)
            val views = RemoteViews(context.packageName, R.layout.widget_protection_page)
            if (position == 0) factory.bindProtectionPage(views) else factory.bindSafeZonePage(views)
            return views
        }
    }

    fun bindProtectionPage(views: RemoteViews) {
        val state = ProtectionController.effective(context)
        // Use the exact six owner-controlled protection switches counted on Home.
        // Safe Zone effective overrides affect runtime behaviour, not the Home screen's x-of-6 setting count.
        val features = ProtectionController.protectionFeatureStates(context)
        // A Safe Zone home suspension is distinct from a feature being disabled.
        // Show PAUSED for these two features while retaining effective-state counts.
        val featureStatuses = listOf(
            if (state.pocketPausedByZone) "PAUSED" else if (state.pocket) "ACTIVE" else "OFF",
            if (state.chargingPausedByZone) "PAUSED" else if (state.charging) "ACTIVE" else "OFF"
        )
        views.setViewVisibility(R.id.widget_protected_icon, View.VISIBLE)
        views.setViewVisibility(R.id.widget_feature_rows, View.VISIBLE)
        views.setViewVisibility(R.id.widget_safe_zone_icon, View.GONE)
        views.setViewVisibility(R.id.widget_safe_zone_details, View.GONE)
        val activeCount = features.count { it }
        val overallStatus = when {
            activeCount == 0 -> "INACTIVE"
            activeCount < 3 -> "PARTIALLY ACTIVE"
            else -> "PROTECTED"
        }
        val statusIcon = when {
            activeCount == 0 -> R.drawable.ng_ic_widget_shield_inactive
            activeCount < 3 -> R.drawable.ng_ic_widget_shield_partial
            else -> R.drawable.ng_ic_widget_shield_check
        }
        views.setTextViewText(R.id.widget_heading, "PROTECTION CENTRE")
        views.setTextViewText(R.id.widget_primary, overallStatus)
        views.setInt(R.id.widget_primary, "setGravity", android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL)
        views.setTextViewTextSize(R.id.widget_primary, android.util.TypedValue.COMPLEX_UNIT_SP,
            if (overallStatus == "PARTIALLY ACTIVE") 13f else 16f)
        views.setImageViewResource(R.id.widget_protected_icon, statusIcon)
        views.setTextViewText(R.id.widget_subtitle, "$activeCount OF 6 FEATURES ACTIVE")
        val labels = listOf("SIM PROTECTION", "POCKET SNATCH", "CHARGING GUARD", "REMOTE SMS CONTROL", "DECOY POWER OFF", "INTRUDER SELFIE")
        val labelIds = listOf(R.id.widget_row_one_label, R.id.widget_row_two_label, R.id.widget_row_three_label, R.id.widget_row_four_label, R.id.widget_row_five_label, R.id.widget_row_six_label)
        val valueIds = listOf(R.id.widget_row_one_value, R.id.widget_row_two_value, R.id.widget_row_three_value, R.id.widget_row_four_value, R.id.widget_row_five_value, R.id.widget_row_six_value)
        labels.indices.forEach { i ->
            views.setTextViewText(labelIds[i], labels[i])
            val status = when (i) {
                1 -> featureStatuses[0]
                2 -> featureStatuses[1]
                else -> if (features[i]) "ACTIVE" else "OFF"
            }
            views.setTextViewText(valueIds[i], status)
            views.setTextColor(valueIds[i], if (status == "ACTIVE") Color.WHITE else Color.LTGRAY)
        }
    }

    fun bindSafeZonePage(views: RemoteViews) {
        val enabled = SafeZoneStore.isEnabled(context)
        val active = SafeZoneStore.isActive(context)
        val paused = SafeZoneStore.isPaused(context)
        val zone = SafeZoneStore.currentZone(context)
        val zoneName = when (zone) {
            Zone.HOME -> "HOME"
            Zone.AWAY -> "AWAY"
            Zone.UNKNOWN -> "UNKNOWN"
        }
        views.setViewVisibility(R.id.widget_protected_icon, View.GONE)
        views.setViewVisibility(R.id.widget_feature_rows, View.GONE)
        views.setViewVisibility(R.id.widget_safe_zone_icon, View.VISIBLE)
        views.setViewVisibility(R.id.widget_safe_zone_details, View.VISIBLE)
        views.setImageViewResource(R.id.widget_safe_zone_icon, R.drawable.ng_ic_safe_zone)
        val awayRules = SafeZoneStore.getRules(context)
        views.setTextViewText(R.id.widget_away_pocket, if (awayRules.armPocketWhenAway) "ON" else "OFF")
        views.setTextViewText(R.id.widget_away_charging, if (awayRules.armChargingWhenAway) "ON" else "OFF")
        views.setTextViewText(R.id.widget_away_sim, if (awayRules.armSimWhenAway) "ON" else "OFF")
        views.setTextViewText(R.id.widget_away_intruder, if (awayRules.armIntruderWhenAway) "ON" else "OFF")
        views.setTextViewText(R.id.widget_heading, "SAFE ZONE")
        views.setTextViewText(R.id.widget_primary, zoneName)
        views.setInt(R.id.widget_primary, "setGravity", android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL)
        views.setTextViewTextSize(R.id.widget_primary, android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
        views.setTextViewText(R.id.widget_subtitle, if (SafeZoneStore.automationOn(context)) "AUTOMATION ON" else "AUTOMATION OFF")
        views.setTextViewText(R.id.widget_zone_count, SafeZoneStore.zones(context).size.toString())
        views.setTextViewText(R.id.widget_zone_state, when {
            !enabled || !active -> "INACTIVE"
            paused -> "PAUSED"
            else -> "ACTIVE"
        })
        val zoneStatus = when { !enabled || !active -> "INACTIVE"; paused -> "PAUSED"; else -> "ACTIVE" }
        views.setTextColor(R.id.widget_zone_state, if (zoneStatus == "ACTIVE") Color.WHITE else Color.LTGRAY)
        listOf(R.id.widget_zone_count, R.id.widget_away_pocket, R.id.widget_away_charging, R.id.widget_away_sim, R.id.widget_away_intruder).forEach { id ->
            views.setTextColor(id, Color.WHITE)
        }
    }
}
