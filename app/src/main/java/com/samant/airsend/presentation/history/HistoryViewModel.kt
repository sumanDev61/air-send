package com.samant.airsend.presentation.history

import androidx.lifecycle.viewModelScope
import com.samant.airsend.data.local.db.TransferHistoryDao
import com.samant.airsend.domain.model.TransferHistory
import com.samant.airsend.presentation.base.BaseViewModel
import com.samant.airsend.presentation.base.MviEffect
import com.samant.airsend.presentation.base.MviIntent
import com.samant.airsend.presentation.base.MviState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryState(
    val history: List<TransferHistory> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val selectedDirection: com.samant.airsend.domain.model.TransferDirection? = null
) : MviState

sealed interface HistoryIntent : MviIntent {
    object LoadHistory : HistoryIntent
    data class SearchHistory(val query: String) : HistoryIntent
    data class FilterByDirection(val direction: com.samant.airsend.domain.model.TransferDirection?) : HistoryIntent
    data class DeleteHistoryItem(val id: Long) : HistoryIntent
    object ClearHistory : HistoryIntent
}

sealed interface HistoryEffect : MviEffect {
    data class ShowToast(val message: String) : HistoryEffect
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val transferHistoryDao: TransferHistoryDao
) : BaseViewModel<HistoryState, HistoryIntent, HistoryEffect>() {

    override fun createInitialState(): HistoryState = HistoryState()

    init {
        observeHistory()
    }

    override fun handleIntent(intent: HistoryIntent) {
        when (intent) {
            is HistoryIntent.LoadHistory -> loadHistory()
            is HistoryIntent.SearchHistory -> searchHistory(intent.query)
            is HistoryIntent.FilterByDirection -> filterByDirection(intent.direction)
            is HistoryIntent.DeleteHistoryItem -> deleteHistoryItem(intent.id)
            is HistoryIntent.ClearHistory -> clearHistory()
        }
    }

    private fun loadHistory() {
        // History is automatically observed via Flow
        setState { copy(isLoading = true) }
    }

    private fun searchHistory(query: String) {
        setState { copy(searchQuery = query) }
    }

    private fun filterByDirection(direction: com.samant.airsend.domain.model.TransferDirection?) {
        setState { copy(selectedDirection = direction) }
    }

    private fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            transferHistoryDao.deleteHistory(id)
            setEffect(HistoryEffect.ShowToast("History item deleted"))
        }
    }

    private fun clearHistory() {
        viewModelScope.launch {
            transferHistoryDao.clearAllHistory()
            setEffect(HistoryEffect.ShowToast("History cleared"))
        }
    }

    private fun observeHistory() {
        transferHistoryDao.getAllHistory()
            .onEach { entities ->
                val history = entities.map { it.toDomain() }
                setState { 
                    copy(
                        history = filterHistory(history),
                        isLoading = false
                    ) 
                }
            }
            .launchIn(viewModelScope)
    }

    private fun filterHistory(history: List<TransferHistory>): List<TransferHistory> {
        var filtered = history

        // Filter by search query
        val query = currentState.searchQuery
        if (query.isNotBlank()) {
            filtered = filtered.filter {
                it.fileName.contains(query, ignoreCase = true) ||
                it.deviceName.contains(query, ignoreCase = true)
            }
        }

        // Filter by direction
        currentState.selectedDirection?.let { direction ->
            filtered = filtered.filter { it.direction == direction }
        }

        return filtered
    }
}
