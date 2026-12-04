package com.fidriyanto.banktracker.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fidriyanto.banktracker.data.model.LedgerTab
import com.fidriyanto.banktracker.domain.model.TransactionUiModel
import com.fidriyanto.banktracker.domain.usecase.SplitPart
import com.fidriyanto.banktracker.domain.usecase.SplitTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

// ac: split-transaction — saves a split and reports whether it worked. FeedViewModel is at its size limit, so this lives apart.
@HiltViewModel
class SplitViewModel @Inject constructor(
    private val split: SplitTransactionUseCase,
) : ViewModel() {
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
