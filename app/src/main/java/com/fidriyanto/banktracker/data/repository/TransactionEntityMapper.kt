package com.fidriyanto.banktracker.data.repository

import com.fidriyanto.banktracker.data.db.TransactionEntity
import com.fidriyanto.banktracker.data.model.LedgerTab
import com.fidriyanto.banktracker.data.model.ParsedTransaction
import com.fidriyanto.banktracker.data.model.TransactionEntry
import com.fidriyanto.banktracker.data.model.TransactionStatus
import java.time.LocalDate
import com.fidriyanto.banktracker.domain.model.TransactionUiModel

internal fun TransactionEntity.toUiModel() = TransactionUiModel(
    id = id, item = item, category = category,
    amount = amount, dateIso = dateIso, wallet = wallet,
    txType = txType ?: "expense", status = status,
    subcategory = subcategory,
    toWallet = toWallet,
    toAmount = toAmount,
    budgetLineId = budgetLineId,
    installmentId = installmentId,
    splitGroupId = splitGroupId,
)

internal fun TransactionEntity.toEntry() = TransactionEntry(
    tab = tab, date = LocalDate.parse(dateIso), item = item, amount = amount, category = category,
    wallet = wallet, txType = txType, toWallet = toWallet, subcategory = subcategory, toAmount = toAmount,
    installmentId = installmentId,
    splitGroupId = splitGroupId,
    matchText = sourceText,
)

// ac: capture-description-default — a captured transaction waiting to be sent. [sourceText] keeps the text from before the default description.
internal fun ParsedTransaction.toPendingEntity(tab: LedgerTab) = TransactionEntity(
    item = item, amount = amount, category = category, dateIso = date.toString(), referenceNo = "", tab = tab,
    status = TransactionStatus.PENDING_SYNC, wallet = wallet, txType = txType, subcategory = subcategory, sourceText = sourceItem,
)
