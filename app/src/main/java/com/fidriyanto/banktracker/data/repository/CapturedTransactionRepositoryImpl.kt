package com.fidriyanto.banktracker.data.repository

import com.fidriyanto.banktracker.data.datasource.TransactionLocalDataSource
import com.fidriyanto.banktracker.data.datasource.TransactionSyncDataSource
import com.fidriyanto.banktracker.data.db.TransactionEntity
import com.fidriyanto.banktracker.data.model.TransactionEdit
import com.fidriyanto.banktracker.data.model.TransactionStatus
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CapturedTransactionRepositoryImpl @Inject constructor(
    private val local: TransactionLocalDataSource,
    private val sync: TransactionSyncDataSource,
) : CapturedTransactionRepository {
    // A row that was sent before the server id was kept has no way to reach the server row, so it is not changed.
    private fun TransactionEntity.unreachable() = remoteId == null && status == TransactionStatus.SYNCED

    override suspend fun delete(localId: Long): Result<Unit> {
        val row = local.getById(localId) ?: return Result.success(Unit)
        if (row.unreachable()) return Result.failure(IllegalStateException("The server id is not known"))
        row.remoteId?.let { id -> sync.delete(id).onFailure { return Result.failure(it) } }
        local.deleteById(localId)
        return Result.success(Unit)
    }

    override suspend fun rename(localId: Long, item: String): Result<Unit> {
        val row = local.getById(localId) ?: return Result.failure(IllegalStateException("Transaction not found"))
        if (item.isBlank()) return Result.failure(IllegalArgumentException("The description is empty"))
        if (row.unreachable()) return Result.failure(IllegalStateException("The server id is not known"))
        local.update(row.copy(item = item.trim()))
        val id = row.remoteId ?: return Result.success(Unit)
        return sync.update(id, row.toEdit(item.trim())).onFailure { local.update(row) }
    }

    private fun TransactionEntity.toEdit(item: String) = TransactionEdit(
        amount = amount, item = item, category = category, dateIso = dateIso, wallet = wallet, txType = txType,
        toWallet = toWallet, toAmount = toAmount, subcategory = subcategory, splitGroupId = splitGroupId,
    )
}
