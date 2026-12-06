package com.fidriyanto.banktracker.data.repository

// ac: captured-notification-actions — the two things the notification of a captured transaction can do.
// [localId] is the id of the row on this phone, which the notification carries.
interface CapturedTransactionRepository {
    // Removes the transaction from the server when it is already there, then from the phone.
    suspend fun delete(localId: Long): Result<Unit>

    // Changes only the description. A transaction that is not sent yet is sent with the new description.
    suspend fun rename(localId: Long, item: String): Result<Unit>
}
