package com.fidriyanto.banktracker.domain.usecase

import com.fidriyanto.banktracker.data.model.LedgerTab
import com.fidriyanto.banktracker.data.model.TransactionEdit
import com.fidriyanto.banktracker.data.model.TransactionEntry
import com.fidriyanto.banktracker.domain.model.TransactionUiModel
import java.time.LocalDate
import java.util.UUID

// ac: split-transaction — one extra part the user adds. [toCurrency] is the currency of the transfer target.
data class SplitPart(
    val item: String,
    val amount: Double,
    val category: String,
    val subcategory: String?,
    val toWallet: String?,
    val toAmount: Double?,
    val toCurrency: String?,
)

enum class SplitError { NO_PART, AMOUNT, DESTINATION, NOTHING_LEFT, RECEIVED_LEFT }

// ac: split-transaction — [first] changes the original row to part 1. [others] are the new rows.
data class SplitPlan(val first: TransactionEdit, val others: List<TransactionEntry>)

data class SplitCheck(val plan: SplitPlan? = null, val error: SplitError? = null)

private fun round2(x: Double) = Math.round(x * 100.0) / 100.0

// ac: split-transaction-group — every part gets the group id of the original row. A row that is not in a
// group yet gets [newGroupId]. Splitting a part of a group keeps its group.
// ac: split-transaction — part 1 is the original row and keeps what is left after the other parts.
// The sent amount left over, including any fee, stays on part 1. For a transfer with a received
// amount, part 1 also keeps the received amount left over. Only parts that go to the same currency as
// the original target reduce it.
fun planSplit(
    original: TransactionUiModel,
    parts: List<SplitPart>,
    originalToCurrency: String?,
    tab: LedgerTab,
    newGroupId: String = UUID.randomUUID().toString(),
): SplitCheck {
    if (parts.isEmpty()) return SplitCheck(error = SplitError.NO_PART)
    if (parts.any { it.amount <= 0.0 }) return SplitCheck(error = SplitError.AMOUNT)
    val transfer = original.txType == "transfer"
    if (transfer && parts.any { it.toWallet == null }) return SplitCheck(error = SplitError.DESTINATION)
    val left = round2(original.amount - parts.sumOf { it.amount })
    if (left <= 0.0) return SplitCheck(error = SplitError.NOTHING_LEFT)
    val leftReceived = original.toAmount?.let { total ->
        round2(total - parts.filter { it.toCurrency == originalToCurrency }.sumOf { it.toAmount ?: 0.0 })
    }
    if (leftReceived != null && leftReceived <= 0.0) return SplitCheck(error = SplitError.RECEIVED_LEFT)
    val group = original.splitGroupId ?: newGroupId
    val first = TransactionEdit(
        amount = left, item = original.item, category = original.category, dateIso = original.dateIso,
        wallet = original.wallet, txType = original.txType, toWallet = original.toWallet,
        toAmount = leftReceived, subcategory = original.subcategory, splitGroupId = group,
    )
    val date = LocalDate.parse(original.dateIso.take(10))
    val others = parts.map {
        TransactionEntry(
            tab = tab, date = date, item = it.item, amount = it.amount, category = it.category,
            wallet = original.wallet, txType = original.txType, toWallet = if (transfer) it.toWallet else null,
            subcategory = it.subcategory, toAmount = if (transfer) it.toAmount else null,
            splitGroupId = group,
        )
    }
    return SplitCheck(plan = SplitPlan(first, others))
}
