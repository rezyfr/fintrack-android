package com.fidriyanto.banktracker.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidriyanto.banktracker.data.model.LedgerTab
import com.fidriyanto.banktracker.domain.model.TransactionUiModel
import com.fidriyanto.banktracker.domain.usecase.GetSplitPartsUseCase
import com.fidriyanto.banktracker.domain.usecase.SplitPart
import com.fidriyanto.banktracker.domain.usecase.SplitTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// ac: split-transaction — saves a split and reports whether it worked. FeedViewModel is at its size limit, so this lives apart.
// ac: split-transaction-group — also loads the parts that share a group id, for the Edit sheet.
@HiltViewModel
class SplitViewModel @Inject constructor(
    private val split: SplitTransactionUseCase,
    private val getParts: GetSplitPartsUseCase,
) : ViewModel() {
    private val _parts = MutableStateFlow<List<TransactionUiModel>>(emptyList())
    val parts: StateFlow<List<TransactionUiModel>> = _parts.asStateFlow()

    fun loadParts(groupId: String) {
        _parts.value = emptyList()
        viewModelScope.launch { _parts.value = getParts(groupId) }
    }

    fun save(
        original: TransactionUiModel,
        parts: List<SplitPart>,
        originalToCurrency: String?,
        tab: LedgerTab,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch { onResult(split(original, parts, originalToCurrency, tab).isSuccess) }
    }
}
