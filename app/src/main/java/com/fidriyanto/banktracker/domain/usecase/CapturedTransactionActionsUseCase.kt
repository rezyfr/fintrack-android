package com.fidriyanto.banktracker.domain.usecase

import com.fidriyanto.banktracker.data.repository.CapturedTransactionRepository
import javax.inject.Inject

// ac: captured-notification-actions — the Delete button and the Edit reply of a captured transaction's notification
class CapturedTransactionActionsUseCase @Inject constructor(
    private val repository: CapturedTransactionRepository,
) {
    suspend fun delete(localId: Long): Result<Unit> = repository.delete(localId)

    suspend fun rename(localId: Long, item: String): Result<Unit> = repository.rename(localId, item)
}
