package org.honeycomb.launcher

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.pm.LauncherApps
import android.os.Bundle

/** Android supplies and validates the pin token. A widget is added only after the user's explicit confirmation. */
class PinWidgetActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT < 26) { finish(); return }
        Api26PinWidget.handle(this)
    }
}

@androidx.annotation.RequiresApi(26)
private object Api26PinWidget {
    fun handle(activity: Activity) {
        val request = activity.getSystemService(LauncherApps::class.java)?.getPinItemRequest(activity.intent)
        val info = request?.getAppWidgetProviderInfo(activity)
        if (request == null || !request.isValid || info == null) { activity.finish(); return }
        AlertDialog.Builder(activity).setTitle("Add widget?").setMessage(info.loadLabel(activity.packageManager))
            .setNegativeButton("Cancel") { _, _ -> activity.finish() }
            .setOnCancelListener { activity.finish() }
            .setPositiveButton("Add") { _, _ ->
                val id = Widgets.host(activity).allocateAppWidgetId()
                val accepted = runCatching { request.accept(Bundle().apply { putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, id) }) }.getOrDefault(false)
                if (accepted) Widgets.add(activity, id) else Widgets.discard(activity, id)
                activity.finish()
            }.show()
    }
}
