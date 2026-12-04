package com.fidriyanto.banktracker.ui.feed

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fidriyanto.banktracker.R
import com.fidriyanto.banktracker.data.model.ledgerTabFor
import com.fidriyanto.banktracker.domain.model.TransactionUiModel
import com.fidriyanto.banktracker.domain.model.currencySymbol
import com.fidriyanto.banktracker.domain.usecase.SplitError
import com.fidriyanto.banktracker.domain.usecase.SplitPart
import com.fidriyanto.banktracker.domain.usecase.planSplit
import com.fidriyanto.banktracker.ui.add.TransactionForm
import com.fidriyanto.banktracker.ui.add.TxFormError
import com.fidriyanto.banktracker.ui.add.TxFormValues
import com.fidriyanto.banktracker.ui.add.TxType
import com.fidriyanto.banktracker.ui.common.AccountStore
import com.fidriyanto.banktracker.ui.common.CurrencySettingsStore
import com.fidriyanto.banktracker.ui.common.subcategoriesFor
import com.fidriyanto.banktracker.ui.theme.AppShape
import com.fidriyanto.banktracker.ui.theme.Space
import java.time.LocalDate

private const val NEW_PART = -1

// ac: split-transaction — the content of the Edit sheet while the user splits a transaction. Part 1 is
// the original row and keeps what is left. Each extra part is a small form without type and date.
@Composable
fun SplitTransactionContent(
    transaction: TransactionUiModel,
    frequentByType: Map<String, List<String>>,
    onClose: () -> Unit,
    onDone: () -> Unit,
) {
    val vm: SplitViewModel = hiltViewModel()
    val wallet = AccountStore.all.firstOrNull { it.id == transaction.wallet } ?: AccountStore.all.first()
    val type = TxType.entries.firstOrNull { it.id == transaction.txType } ?: TxType.EXPENSE
    val toCurrency = AccountStore.all.firstOrNull { it.id == transaction.toWallet }?.currency
    val symbol = currencySymbol(wallet.currency)
    val blank = TxFormValues(
        wallet = wallet, txType = type, description = transaction.item, category = transaction.category,
        subcategory = transaction.subcategory,
        date = runCatching { LocalDate.parse(transaction.dateIso.take(10)) }.getOrDefault(LocalDate.now()),
    )
    var parts by remember { mutableStateOf(emptyList<TxFormValues>()) }
    var editing by remember { mutableStateOf<Int?>(null) }
    var draft by remember { mutableStateOf(blank) }
    var draftError by remember { mutableStateOf<TxFormError?>(null) }
    var saving by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    val open = editing
    if (open != null) {
        TransactionForm(
            title = stringResource(R.string.split_part_title, if (open == NEW_PART) parts.size + 2 else open + 2),
            values = draft,
            onChange = { draft = it; draftError = null },
            onClose = { editing = null },
            submitLabel = stringResource(if (open == NEW_PART) R.string.split_part_add else R.string.split_part_save),
            onSubmit = {
                draft.validate()?.let { draftError = it; return@TransactionForm }
                parts = if (open == NEW_PART) parts + draft else parts.toMutableList().also { it[open] = draft }
                editing = null
                errorRes = null
            },
            onDelete = if (open == NEW_PART) null else ({ parts = parts.filterIndexed { i, _ -> i != open }; editing = null }),
            validationError = draftError,
            walletOptions = listOf(wallet),
            frequentByType = frequentByType,
            splitMode = true,
        )
        return
    }

    val toPart = { f: TxFormValues ->
        SplitPart(
            item = f.description, amount = f.amount.toDoubleOrNull() ?: 0.0, category = f.category,
            subcategory = if (subcategoriesFor(f.category).isEmpty()) null else f.subcategory,
            toWallet = if (type == TxType.TRANSFER) f.toWallet?.id else null,
            toAmount = if (f.isCrossCurrencyTransfer) f.toAmount.toDoubleOrNull() else null,
            toCurrency = f.toWallet?.currency,
        )
    }
    val tab = ledgerTabFor(wallet.currency, CurrencySettingsStore.current.homeCode, isIncome = type == TxType.INCOME)
    val left = transaction.amount - parts.sumOf { it.amount.toDoubleOrNull() ?: 0.0 }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Space.xl, vertical = Space.md),
        verticalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.split_title), style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onClose) { Text(stringResource(R.string.tx_form_close)) }
        }
        Text(
            stringResource(R.string.split_total, symbol + formatSplitAmount(transaction.amount), transaction.item),
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = AppShape.xl, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = Space.lg)) {
                PartRow(stringResource(R.string.split_part_title, 1), transaction.item, symbol + formatSplitAmount(left), onClick = null)
                parts.forEachIndexed { i, f ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    val where = if (type == TxType.TRANSFER) f.toWallet?.displayName.orEmpty() else f.category
                    PartRow(
                        stringResource(R.string.split_part_title, i + 2), "${f.description} · $where",
                        symbol + formatSplitAmount(f.amount.toDoubleOrNull() ?: 0.0),
                    ) { draft = f; draftError = null; editing = i }
                }
            }
        }
        Text(stringResource(R.string.split_part_one_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(
            onClick = { draft = blank.copy(amount = ""); draftError = null; editing = NEW_PART },
            shape = AppShape.xxl, modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text(stringResource(R.string.split_add_part)) }
        errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        Button(
            onClick = {
                val sent = parts.map(toPart)
                val check = planSplit(transaction, sent, toCurrency, tab)
                errorRes = when (check.error) {
                    null -> null
                    SplitError.RECEIVED_LEFT -> R.string.split_error_received_left
                    else -> R.string.split_error_nothing_left
                }
                if (check.plan == null) return@Button
                saving = true
                vm.save(transaction, sent, toCurrency, tab) { ok ->
                    saving = false
                    if (ok) onDone() else errorRes = R.string.split_error_save
                }
            },
            enabled = parts.isNotEmpty() && !saving,
            shape = AppShape.xxl, modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text(stringResource(R.string.split_save), style = MaterialTheme.typography.titleLarge) }
    }
}

@Composable
private fun PartRow(label: String, detail: String, amount: String, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(vertical = Space.md),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = Space.md)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(detail, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
        }
        Text(amount, style = MaterialTheme.typography.titleMedium)
    }
}

private fun formatSplitAmount(amount: Double): String =
    if (amount % 1.0 == 0.0) String.format(java.util.Locale.US, "%,d", amount.toLong()) else String.format(java.util.Locale.US, "%,.2f", amount)
