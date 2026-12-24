package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.R
import com.example.data.FollowUpTask
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "ReminderActionReceiver"

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val taskId = intent.getStringExtra(NotificationHelper.EXTRA_TASK_ID) ?: return
        val uid = Firebase.auth.currentUser?.uid ?: return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
                val taskRef = db.collection("users").document(uid).collection("tasks").document(taskId)
                when (action) {
                    NotificationHelper.ACTION_MARK_DONE -> {
                        taskRef.update(
                            mapOf(
                                "completed" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        FollowUpScheduler.cancelTaskReminder(context.applicationContext, taskId)
                    }
                    NotificationHelper.ACTION_SNOOZE_1D -> {
                        val newDue = System.currentTimeMillis() + 86_400_000L
                        taskRef.update(
                            mapOf(
                                "dueAtEpochMs" to newDue,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        NotificationHelper.cancelTaskNotification(context.applicationContext, taskId)
                        FollowUpScheduler.scheduleTaskReminder(
                            context = context.applicationContext,
                            task = FollowUpTask(
                                id = taskId,
                                projectId = intent.getStringExtra(NotificationHelper.EXTRA_FOCUS_PROJECT_ID).orEmpty(),
                                investorId = intent.getStringExtra(NotificationHelper.EXTRA_FOCUS_INVESTOR_ID).orEmpty(),
                                investorName = intent.getStringExtra(NotificationHelper.EXTRA_INVESTOR_NAME).orEmpty(),
                                title = intent.getStringExtra(NotificationHelper.EXTRA_TASK_TITLE).orEmpty(),
                                dueAtEpochMs = newDue,
                                priority = intent.getStringExtra(NotificationHelper.EXTRA_PRIORITY).orEmpty().ifEmpty { "MEDIUM" }
                            ),
                            notificationsEnabled = true
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed notification action $action for $taskId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
