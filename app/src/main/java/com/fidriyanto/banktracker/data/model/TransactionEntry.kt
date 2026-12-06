package com.fidriyanto.banktracker.data.model

import java.time.LocalDate

data class TransactionEntry(
    val tab: LedgerTab,
    val date: LocalDate,
    val item: String,
    val amount: Double,
    val category: String,
    val note: String? = null,
    val wallet: String? = null,
    val txType: String = "expense",
    val toWallet: String? = null,
    val subcategory: String? = null,
    val toAmount: Double? = null,
    // ac: installment-auto-link — the installment this card transaction pays a step of
    val installmentId: Long? = null,
    // ac: split-transaction-group — the parts of one split share this id
    val splitGroupId: String? = null,
    // ac: capture-description-default — the text an installment is matched on. Null means [item].
    val matchText: String? = null,
)
