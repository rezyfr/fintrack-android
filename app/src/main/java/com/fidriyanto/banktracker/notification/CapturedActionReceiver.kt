package com.fidriyanto.banktracker.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.fidriyanto.banktracker.domain.usecase.CapturedTransactionActionsUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

// ac: captured-notification-actions — handles the Delete button and the Edit reply on the notification of a
// captured transaction. A reply notification keeps showing its spinner until it is posted again, so every
// outcome posts the notification again or removes it.
@AndroidEntryPoint
class CapturedActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_DELETE = "com.fidriyanto.banktracker.CAPTURED_DELETE"
        const val ACTION_RENAME = "com.fidriyanto.banktracker.CAPTURED_RENAME"
        const val KEY_REPLY = "captured_description"
    }

    @Inject lateinit var actions: CapturedTransactionActionsUseCase
    @Inject lateinit var notifications: ReviewNotificationManager

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReviewNotificationManager.EXTRA_TRANSACTION_ID, -1L)
        if (id < 0) return
        val reply = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_REPLY)?.toString()
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_DELETE -> actions.delete(id)
                        .onSuccess { notifications.dismissCaptured(id) }
                        .onFailure { notifications.showCapturedNotification(id, failed = true) }
                    ACTION_RENAME -> actions.rename(id, reply.orEmpty())
                        .onSuccess { notifications.showCapturedNotification(id) }
                        .onFailure { notifications.showCapturedNotification(id, failed = true) }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
