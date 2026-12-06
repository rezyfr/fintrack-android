package com.fidriyanto.banktracker.data.model

import java.time.LocalDate

data class ParsedTransaction(
    val item: String,
    val amount: Double,
    val date: LocalDate,
    val referenceNo: String,
    val timestampMs: Long,
    val wallet: String,
    val category: String = "Other",
    val txType: String = "expense",
    val subcategory: String? = null,
    val rawFields: Map<String, String> = emptyMap(),
    // ac: capture-description-default — the text the duplicate check and the installment match read. A rule
    // can change [item], so this keeps the text from before the default description.
    val sourceItem: String = item,
)
