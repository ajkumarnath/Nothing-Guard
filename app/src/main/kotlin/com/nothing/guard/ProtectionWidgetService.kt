package com.nothing.guard

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.widget.RemoteViewsService

class ProtectionWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = ProtectionWidgetFactory(this)
}
