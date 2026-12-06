package com.fidriyanto.banktracker.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.work.*
import com.fidriyanto.banktracker.MainActivity
import com.fidriyanto.banktracker.R
import com.fidriyanto.banktracker.data.db.AccountDao
import com.fidriyanto.banktracker.data.db.TransactionDao
import com.fidriyanto.banktracker.domain.model.formatMoney
import kotlinx.coroutines.flow.first
import com.fidriyanto.banktracker.service.SyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReviewNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
) {
    companion object {
        const val CHANNEL_ID = "transaction_review"
        const val EXTRA_TRANSACTION_ID = "transaction_id"
        const val REVIEW_TIMEOUT_MS = 3 * 60 * 1000L
    }

    init { createChannel() }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Transaction Review",
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Review auto-captured transactions" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    // The amount in the currency of the wallet it was captured for. A wallet with no account shows the bare number.
    private suspend fun amountText(wallet: String?, amount: Double): String {
        val currency = accountDao.observeAll().first().firstOrNull { it.id == wallet }?.currency
        return if (currency != null) formatMoney(currency, amount) else amount.toString().removeSuffix(".0")
    }

    suspend fun showReviewNotification(transactionId: Long) {
        val entity = transactionDao.getById(transactionId) ?: return

        val editIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_TRANSACTION_ID, transactionId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val editPi = PendingIntent.getActivity(
            context, transactionId.toInt(), editIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val amountStr = amountText(entity.wallet, entity.amount)
        // ac: transfer-uses-transfer-category — transfers carry the category "Transfer"
        val title = if (entity.category == "Transfer")
            "⚠ $amountStr · ${entity.category}" else "$amountStr · ${entity.category}"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("${entity.item} · Tap to edit")
            .setSubText("Auto-syncing in 3 min")
            .setContentIntent(editPi)
            .addAction(0, "Edit", editPi)
            .setAutoCancel(false)
            .setOngoing(true)
            .setTimeoutAfter(REVIEW_TIMEOUT_MS)
            .build()

        NotificationManagerCompat.from(context).notify(transactionId.toInt(), notification)

        val autoSync = OneTimeWorkRequestBuilder<SyncWorker>()
            .setInitialDelay(3, TimeUnit.MINUTES)
            .setInputData(workDataOf("transaction_id" to transactionId))
            .addTag("auto_sync_$transactionId")
            .build()
        WorkManager.getInstance(context).enqueue(autoSync)
    }

    // ac: captured-notification-actions — a Delete button, and an Edit button that replies with a new description.
    // [failed] says the last action did not work. Posting again with the same id replaces the notification.
    suspend fun showCapturedNotification(transactionId: Long, failed: Boolean = false) {
        val entity = transactionDao.getById(transactionId) ?: return
        val title = "${amountText(entity.wallet, entity.amount)} · ${entity.category}"

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_TRANSACTION_ID, transactionId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val tapPi = PendingIntent.getActivity(
            context, (transactionId + 1000000L).toInt(), tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val reply = RemoteInput.Builder(CapturedActionReceiver.KEY_REPLY).setLabel(context.getString(R.string.captured_edit_label)).build()
        val editAction = NotificationCompat.Action.Builder(0, context.getString(R.string.captured_edit_action), actionPi(transactionId, CapturedActionReceiver.ACTION_RENAME, 2_000_000L, mutable = true))
            .addRemoteInput(reply).build()
        val deleteAction = NotificationCompat.Action.Builder(0, context.getString(R.string.captured_delete_action), actionPi(transactionId, CapturedActionReceiver.ACTION_DELETE, 3_000_000L, mutable = false)).build()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(entity.item)
            .apply { if (failed) setSubText(context.getString(R.string.captured_action_failed)) }
            .setContentIntent(tapPi)
            .addAction(editAction)
            .addAction(deleteAction)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify((transactionId + 1000000L).toInt(), notification)
    }

    // A reply needs a mutable PendingIntent, so the system can add the typed text to the intent.
    private fun actionPi(transactionId: Long, action: String, offset: Long, mutable: Boolean): PendingIntent {
        val intent = Intent(context, CapturedActionReceiver::class.java).setAction(action).putExtra(EXTRA_TRANSACTION_ID, transactionId)
        val flag = if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, (transactionId + offset).toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or flag)
    }

    fun dismissCaptured(transactionId: Long) {
        NotificationManagerCompat.from(context).cancel((transactionId + 1000000L).toInt())
    }

    fun dismiss(transactionId: Long) {
        NotificationManagerCompat.from(context).cancel(transactionId.toInt())
        WorkManager.getInstance(context).cancelAllWorkByTag("auto_sync_$transactionId")
    }
}
