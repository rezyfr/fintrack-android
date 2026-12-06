package com.fidriyanto.banktracker.data.datasource

import com.fidriyanto.banktracker.data.model.TransactionEdit
import com.fidriyanto.banktracker.data.model.TransactionEntry

interface TransactionSyncDataSource {
    // ac: captured-notification-actions — the result is the id the row has on the server, or null when it is not known
    suspend fun sync(entry: TransactionEntry): Result<Long?>
    suspend fun delete(id: Long): Result<Unit>
    suspend fun update(id: Long, edit: TransactionEdit): Result<Unit>
    // ac: installment-link-edit — removes the installment link of a remote transaction
    suspend fun unlinkInstallment(id: Long): Result<Unit>
    // ac: batch-edit-transaction-category — one PATCH updates the category of every remote id at once
    suspend fun updateCategoryBatch(remoteIds: List<Long>, category: String): Result<Unit>
}
