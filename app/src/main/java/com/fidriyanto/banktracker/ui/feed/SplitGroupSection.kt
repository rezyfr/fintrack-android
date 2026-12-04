package com.fidriyanto.banktracker.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fidriyanto.banktracker.R
import com.fidriyanto.banktracker.domain.model.TransactionUiModel
import com.fidriyanto.banktracker.domain.model.currencySymbol
import com.fidriyanto.banktracker.ui.common.AccountStore
import com.fidriyanto.banktracker.ui.theme.Space

// ac: split-transaction-group — the Edit sheet of a part of a split lists the other parts of the same split.
@Composable
fun SplitGroupSection(transaction: TransactionUiModel) {
    val groupId = transaction.splitGroupId ?: return
    val vm: SplitViewModel = hiltViewModel()
    LaunchedEffect(groupId) { vm.loadParts(groupId) }
    val parts by vm.parts.collectAsStateWithLifecycle()
    val others = parts.filter { it.id != transaction.id }
    if (others.isEmpty()) return
    val total = parts.sumOf { it.amount }
    val symbol = currencySymbol(AccountStore.currencyOf(transaction.wallet, ""))
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(stringResource(R.string.split_group_title, parts.size), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.split_group_total, symbol + String.format(java.util.Locale.US, "%,.2f", total)),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        others.forEach { part ->
            Row(Modifier.fillMaxWidth().padding(top = Space.xs), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(part.item, style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.weight(1f).padding(end = Space.md))
                Text(symbol + String.format(java.util.Locale.US, "%,.2f", part.amount), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
