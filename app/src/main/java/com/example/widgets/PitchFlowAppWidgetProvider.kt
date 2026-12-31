package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

data class WidgetSnapshotData(
    val raisedLabel: String = "$0",
    val goalPctLabel: String = "0% goal",
    val targetSubLabel: String = "Accumulated capital",
    val unreadInbox: Int = 0,
    val elite90Count: Int = 0,
    val perksCount: Int = 0
)

object PitchFlowWidgetUpdater {
    private const val PREFS_NAME = "pitchflow_widget_prefs"
    private const val KEY_RAISED = "raised_label"
    private const val KEY_GOAL_PCT = "goal_pct_label"
    private const val KEY_SUB = "target_sub_label"
    private const val KEY_UNREAD = "unread_inbox"
    private const val KEY_ELITE = "elite_90_count"
    private const val KEY_PERKS = "perks_count"

    fun saveAndRefresh(context: Context, data: WidgetSnapshotData) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_RAISED, data.raisedLabel)
            .putString(KEY_GOAL_PCT, data.goalPctLabel)
            .putString(KEY_SUB, data.targetSubLabel)
            .putInt(KEY_UNREAD, data.unreadInbox)
            .putInt(KEY_ELITE, data.elite90Count)
            .putInt(KEY_PERKS, data.perksCount)
            .apply()

        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PitchFlowAppWidgetProvider::class.java))
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    fun clearAndRefresh(context: Context) {
        saveAndRefresh(context.applicationContext, WidgetSnapshotData())
    }

    fun load(context: Context): WidgetSnapshotData {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetSnapshotData(
            raisedLabel = prefs.getString(KEY_RAISED, "$0") ?: "$0",
            goalPctLabel = prefs.getString(KEY_GOAL_PCT, "0% goal") ?: "0% goal",
            targetSubLabel = prefs.getString(KEY_SUB, "Accumulated capital") ?: "Accumulated capital",
            unreadInbox = prefs.getInt(KEY_UNREAD, 0),
            elite90Count = prefs.getInt(KEY_ELITE, 0),
            perksCount = prefs.getInt(KEY_PERKS, 0)
        )
    }

    fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val data = load(context)
        val views = RemoteViews(context.packageName, R.layout.widget_pitchflow).apply {
            setTextViewText(R.id.widget_raised_amount, data.raisedLabel)
            setTextViewText(R.id.widget_goal_pct, data.goalPctLabel)
            setTextViewText(R.id.widget_raised_sub, data.targetSubLabel)
            setTextViewText(R.id.widget_inbox_count, data.unreadInbox.toString())
            setTextViewText(R.id.widget_elite_count, data.elite90Count.toString())
            setTextViewText(R.id.widget_perks_count, data.perksCount.toString())

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                widgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setOnClickPendingIntent(R.id.widget_root, pending)
        }
        manager.updateAppWidget(widgetId, views)
    }
}

class PitchFlowAppWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            PitchFlowWidgetUpdater.updateWidget(context, appWidgetManager, id)
        }
    }
}
