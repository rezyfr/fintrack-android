package com.fidriyanto.banktracker.domain.usecase

import com.fidriyanto.banktracker.data.repository.TransactionRepository
import com.fidriyanto.banktracker.domain.model.TransactionUiModel
import javax.inject.Inject

// ac: split-transaction-group — every transaction that shares a split group id, newest first
class GetSplitPartsUseCase @Inject constructor(
    private val repository: TransactionRepository,
) {
    suspend operator fun invoke(groupId: String): List<TransactionUiModel> =
        repository.fetch(month = null, wallet = null, txType = null, splitGroupId = groupId).getOrElse { emptyList() }
}
