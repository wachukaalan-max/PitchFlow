package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.AnalyticsEngine
import com.example.data.Investor
import com.example.data.PreferencesManager
import com.example.data.Project
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

private const val TAG = "ReminderWorkers"

class FollowUpReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(NotificationHelper.EXTRA_TASK_ID).orEmpty()
        val title = inputData.getString(NotificationHelper.EXTRA_TASK_TITLE).orEmpty()
        val investorName = inputData.getString(NotificationHelper.EXTRA_INVESTOR_NAME).orEmpty()
        val investorId = inputData.getString(NotificationHelper.EXTRA_FOCUS_INVESTOR_ID).orEmpty()
        val projectId = inputData.getString(NotificationHelper.EXTRA_FOCUS_PROJECT_ID).orEmpty()
        val priority = inputData.getString(NotificationHelper.EXTRA_PRIORITY).orEmpty().ifEmpty { "MEDIUM" }

        if (taskId.isBlank() || title.isBlank()) return Result.success()

        val ownerUid = inputData.getString(NotificationHelper.EXTRA_OWNER_UID).orEmpty()
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) return Result.success()
        if (ownerUid.isNotBlank() && ownerUid != uid) return Result.success()

        val prefs = PreferencesManager(applicationContext, uid).preferences.first()
        if (!prefs.notificationsEnabled) return Result.success()

        // Double-check completion state in Firestore if signed in so we don't nag done tasks
        if (uid.isNotBlank()) {
            runCatching {
                val db = FirebaseFirestore.getInstance(applicationContext.getString(R.string.firestore_database_id))
                val snap = db.collection("users").document(uid).collection("tasks").document(taskId).get().await()
                if (!snap.exists() || snap.getBoolean("completed") == true) {
                    return Result.success()
                }
            }.onFailure { Log.w(TAG, "Task check skipped: ${it.message}") }
        }

        if (prefs.quietHoursEnabled && NotificationHelper.isWithinQuietHours()) {
            // Postpone until 08:05 AM cleanly
            val next = com.example.data.FollowUpTask(
                id = taskId,
                projectId = projectId,
                investorId = investorId,
                investorName = investorName,
                title = title,
                dueAtEpochMs = NotificationHelper.nextNonQuietTimeMs(System.currentTimeMillis()),
                priority = priority
            )
            FollowUpScheduler.scheduleTaskReminder(applicationContext, next, notificationsEnabled = true, respectQuietHours = false)
            return Result.success()
        }

        NotificationHelper.showTaskReminder(
            context = applicationContext,
            taskId = taskId,
            title = title,
            investorName = investorName,
            investorId = investorId,
            projectId = projectId,
            priority = priority
        )
        return Result.success()
    }
}

class UnresponsiveScanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success()
        val prefs = PreferencesManager(applicationContext, uid).preferences.first()
        if (!prefs.notificationsEnabled) return Result.success()
        if (prefs.quietHoursEnabled && NotificationHelper.isWithinQuietHours()) return Result.success()

        return runCatching {
            val db = FirebaseFirestore.getInstance(applicationContext.getString(R.string.firestore_database_id))
            val projects = db.collection("users").document(uid).collection("projects").get().await()
                .toObjects(Project::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val investors = db.collection("users").document(uid).collection("investors").get().await()
                .toObjects(Investor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val unresponsive = AnalyticsEngine.findUnresponsiveInvestors(
                projects = projects,
                investors = investors,
                fallbackSlaDays = prefs.followUpReminderDays.toLong()
            )
            if (unresponsive.isNotEmpty()) {
                val preview = unresponsive.take(4).map { info ->
                    val name = info.investor.contactName.ifEmpty { info.investor.firmName }
                    "$name (${info.investor.firmName}) · ${info.daysSinceContact}d no reply"
                }
                val single = unresponsive.singleOrNull()
                NotificationHelper.showUnresponsiveDigest(
                    context = applicationContext,
                    count = unresponsive.size,
                    previewLines = preview,
                    singleInvestorId = single?.investor?.id,
                    singleProjectId = single?.investor?.projectId
                )
            }
            Result.success()
        }.getOrElse { err ->
            Log.e(TAG, "Unresponsive scan failed", err)
            Result.retry()
        }
    }
}
