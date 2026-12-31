package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object NotificationHelper {
    const val CHANNEL_FOLLOW_UPS = "pitchflow_follow_up_reminders"
    const val CHANNEL_UNRESPONSIVE = "pitchflow_unresponsive_digest"

    const val EXTRA_OPEN_TAB = "open_tab"
    const val EXTRA_OPEN_STUDIO_SUBTAB = "open_studio_subtab"
    const val EXTRA_FOCUS_INVESTOR_ID = "focus_investor_id"
    const val EXTRA_FOCUS_PROJECT_ID = "focus_project_id"
    const val EXTRA_TASK_ID = "task_id"
    const val EXTRA_TASK_TITLE = "task_title"
    const val EXTRA_INVESTOR_NAME = "investor_name"
    const val EXTRA_PRIORITY = "task_priority"
    const val EXTRA_DUE_EPOCH_MS = "due_epoch_ms"
    const val EXTRA_OWNER_UID = "owner_uid"

    const val ACTION_MARK_DONE = "com.example.pitchflow.ACTION_MARK_DONE"
    const val ACTION_SNOOZE_1D = "com.example.pitchflow.ACTION_SNOOZE_1D"

    const val UNRESPONSIVE_DIGEST_ID = 9001

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val followUpChannel = NotificationChannel(
                CHANNEL_FOLLOW_UPS,
                context.getString(R.string.notif_channel_follow_ups),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_follow_ups_desc)
            }
            val unresponsiveChannel = NotificationChannel(
                CHANNEL_UNRESPONSIVE,
                context.getString(R.string.notif_channel_unresponsive),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_unresponsive_desc)
            }
            manager.createNotificationChannel(followUpChannel)
            manager.createNotificationChannel(unresponsiveChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    /** Default quiet hours window: 21:00 – 08:00 local time. */
    fun isWithinQuietHours(nowMs: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return hour >= 21 || hour < 8
    }

    /** Shifts a timestamp falling inside quiet hours forward to 08:05 AM local time. */
    fun nextNonQuietTimeMs(targetMs: Long): Long {
        if (!isWithinQuietHours(targetMs)) return targetMs
        val cal = Calendar.getInstance().apply { timeInMillis = targetMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        if (hour >= 21) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        cal.set(Calendar.HOUR_OF_DAY, 8)
        cal.set(Calendar.MINUTE, 5)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun notificationIdForTask(taskId: String): Int = 1000 + (taskId.hashCode() and 0x7FFFFF)

    fun showTaskReminder(
        context: Context,
        taskId: String,
        title: String,
        investorName: String,
        investorId: String,
        projectId: String,
        priority: String
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val notifId = notificationIdForTask(taskId)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (investorId.isNotBlank()) {
                putExtra(EXTRA_OPEN_TAB, "pipeline")
                putExtra(EXTRA_FOCUS_INVESTOR_ID, investorId)
                putExtra(EXTRA_FOCUS_PROJECT_ID, projectId)
            } else {
                putExtra(EXTRA_OPEN_TAB, "studio")
                putExtra(EXTRA_OPEN_STUDIO_SUBTAB, "tasks")
            }
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_MARK_DONE
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val donePending = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_1D
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, title)
            putExtra(EXTRA_INVESTOR_NAME, investorName)
            putExtra(EXTRA_FOCUS_INVESTOR_ID, investorId)
            putExtra(EXTRA_FOCUS_PROJECT_ID, projectId)
            putExtra(EXTRA_PRIORITY, priority)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val shortTitle = title.trim().let { if (it.length > 42) it.take(40) + "…" else it }
        val heading = when {
            investorName.isNotBlank() && priority.equals("HIGH", ignoreCase = true) -> "Urgent · $investorName"
            investorName.isNotBlank() -> "Follow up · $investorName"
            else -> "Task due"
        }
        val body = shortTitle.ifBlank { "Tap to open task" }
        val largeIcon = runCatching { BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher) }.getOrNull()

        val notif = NotificationCompat.Builder(context, CHANNEL_FOLLOW_UPS)
            .setSmallIcon(R.drawable.ic_stat_pitchflow)
            .setLargeIcon(largeIcon)
            .setContentTitle(heading)
            .setContentText(body)
            .setPriority(
                if (priority.equals("HIGH", ignoreCase = true)) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(0, "Done", donePending)
            .addAction(0, "Snooze 1d", snoozePending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notif)
        }.onFailure { return false }
        return true
    }

    fun showUnresponsiveDigest(
        context: Context,
        count: Int,
        previewLines: List<String>,
        singleInvestorId: String? = null,
        singleProjectId: String? = null
    ): Boolean {
        if (count <= 0) return false
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (singleInvestorId != null && !singleProjectId.isNullOrBlank()) {
                putExtra(EXTRA_OPEN_TAB, "pipeline")
                putExtra(EXTRA_FOCUS_INVESTOR_ID, singleInvestorId)
                putExtra(EXTRA_FOCUS_PROJECT_ID, singleProjectId)
            } else {
                putExtra(EXTRA_OPEN_TAB, "studio")
                putExtra(EXTRA_OPEN_STUDIO_SUBTAB, "tasks")
            }
        }
        val contentPending = PendingIntent.getActivity(
            context,
            UNRESPONSIVE_DIGEST_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (count == 1) "1 stalled deal" else "$count stalled deals"
        val shortText = previewLines.firstOrNull()?.take(48) ?: "Tap to follow up"
        val largeIcon = runCatching { BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher) }.getOrNull()

        val notif = NotificationCompat.Builder(context, CHANNEL_UNRESPONSIVE)
            .setSmallIcon(R.drawable.ic_stat_pitchflow)
            .setLargeIcon(largeIcon)
            .setContentTitle(title)
            .setContentText(shortText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(UNRESPONSIVE_DIGEST_ID, notif)
        }.onFailure { return false }
        return true
    }

    fun cancelTaskNotification(context: Context, taskId: String) {
        NotificationManagerCompat.from(context).cancel(notificationIdForTask(taskId))
    }

    fun cancelAll(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancelAll() }
    }
}
