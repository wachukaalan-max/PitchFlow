package com.example.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.FollowUpTask
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit

object FollowUpScheduler {
    private const val PERIODIC_SCAN_WORK = "pitchflow_unresponsive_scan"
    private fun taskWorkName(taskId: String) = "pitchflow_task_reminder_$taskId"

    fun scheduleTaskReminder(
        context: Context,
        task: FollowUpTask,
        notificationsEnabled: Boolean,
        respectQuietHours: Boolean = true
    ) {
        if (!notificationsEnabled || task.id.isBlank() || task.completed) {
            cancelTaskReminder(context, task.id)
            return
        }
        val now = System.currentTimeMillis()
        // Skip scheduling past tasks more than 12 hours old so we don't burst old alerts
        if (task.dueAtEpochMs < now - 12 * 3_600_000L) {
            cancelTaskReminder(context, task.id)
            return
        }
        val targetMs = if (respectQuietHours) {
            NotificationHelper.nextNonQuietTimeMs(task.dueAtEpochMs)
        } else {
            task.dueAtEpochMs
        }
        val delayMs = (targetMs - now).coerceAtLeast(10_000L)

        val ownerUid = Firebase.auth.currentUser?.uid.orEmpty()
        val input = Data.Builder()
            .putString(NotificationHelper.EXTRA_OWNER_UID, ownerUid)
            .putString(NotificationHelper.EXTRA_TASK_ID, task.id)
            .putString(NotificationHelper.EXTRA_TASK_TITLE, task.title)
            .putString(NotificationHelper.EXTRA_INVESTOR_NAME, task.investorName)
            .putString(NotificationHelper.EXTRA_FOCUS_INVESTOR_ID, task.investorId)
            .putString(NotificationHelper.EXTRA_FOCUS_PROJECT_ID, task.projectId)
            .putString(NotificationHelper.EXTRA_PRIORITY, task.priority)
            .build()

        val request = OneTimeWorkRequestBuilder<FollowUpReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag("followup_reminder")
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(taskWorkName(task.id), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelTaskReminder(context: Context, taskId: String) {
        if (taskId.isBlank()) return
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(taskWorkName(taskId))
        NotificationHelper.cancelTaskNotification(context.applicationContext, taskId)
    }

    fun syncPeriodicUnresponsiveScan(
        context: Context,
        enabled: Boolean,
        cadenceHours: Long = 12L
    ) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            wm.cancelUniqueWork(PERIODIC_SCAN_WORK)
            return
        }
        val safeHours = cadenceHours.coerceIn(6L, 24L)
        val request = PeriodicWorkRequestBuilder<UnresponsiveScanWorker>(safeHours, TimeUnit.HOURS)
            .setInitialDelay(15L, TimeUnit.MINUTES)
            .addTag("unresponsive_scan")
            .build()

        wm.enqueueUniquePeriodicWork(
            PERIODIC_SCAN_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun triggerImmediateUnresponsiveScan(context: Context) {
        val request = OneTimeWorkRequestBuilder<UnresponsiveScanWorker>()
            .addTag("unresponsive_scan_now")
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("pitchflow_unresponsive_scan_now", ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelAllForSignOut(context: Context) {
        val appCtx = context.applicationContext
        val wm = WorkManager.getInstance(appCtx)
        wm.cancelAllWorkByTag("followup_reminder")
        wm.cancelAllWorkByTag("unresponsive_scan")
        wm.cancelAllWorkByTag("unresponsive_scan_now")
        wm.cancelUniqueWork(PERIODIC_SCAN_WORK)
        NotificationHelper.cancelAll(appCtx)
    }
}
