package com.fidriyanto.banktracker.domain.usecase

import com.fidriyanto.banktracker.data.model.LedgerTab
import com.fidriyanto.banktracker.data.repository.TransactionRepository
import com.fidriyanto.banktracker.domain.model.TransactionUiModel
import javax.inject.Inject

// ac: split-transaction — splits one transaction into parts. The original row is saved first with the
// amount that is left. If that save fails, nothing else changes. Each new part is stored on the device
// before it is sent, so a part that cannot be sent now is sent again later.
class SplitTransactionUseCase @Inject constructor(
    private val repository: TransactionRepository,
) {
    suspend operator fun invoke(
        original: TransactionUiModel,
        parts: List<SplitPart>,
        originalToCurrency: String?,
        tab: LedgerTab,
    ): Result<Unit> {
        val check = planSplit(original, parts, originalToCurrency, tab)
        val plan = check.plan ?: return Result.failure(IllegalArgumentException(check.error?.name))
        repository.editTransaction(original.id, plan.first).onFailure { return Result.failure(it) }
        plan.others.forEach { repository.insertManual(it) }
        return Result.success(Unit)
    }
}
