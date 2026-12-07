package khatavaani.core.mvi

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.PartyType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class HistoryState(
  val selectedFilter: PartyType? = null,
  val transactions: List<LedgerTransaction> = emptyList(),
  val isLoading: Boolean = false,
  val error: AppError? = null,
) : UiState

sealed interface HistoryIntent : UiIntent {
  data class SelectFilter(val partyType: PartyType?) : HistoryIntent
  data object Refresh : HistoryIntent
  data object DismissError : HistoryIntent
}

sealed interface HistoryEffect : UiEffect

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
  private val transactionRepository: TransactionRepository,
  private val mediaRepository: MediaRepository,
) : MVIViewModel<HistoryState, HistoryIntent, HistoryEffect>(HistoryState()) {

  private val filterFlow = MutableStateFlow<PartyType?>(null)

  init {
    filterFlow
      .flatMapLatest { filter ->
        transactionRepository.observeHistory(filter)
      }
      .onEach { list ->
        setState { copy(transactions = list, isLoading = false) }
      }
      .launchIn(viewModelScope)

    refresh(null)
  }

  override fun onIntent(intent: HistoryIntent) {
    when (intent) {
      is HistoryIntent.SelectFilter -> {
        filterFlow.value = intent.partyType
        setState { copy(selectedFilter = intent.partyType, error = null) }
        refresh(intent.partyType)
      }
      is HistoryIntent.Refresh -> refresh(state.value.selectedFilter)
      is HistoryIntent.DismissError -> setState { copy(error = null) }
    }
  }

  suspend fun resolveAudioUrl(fileId: String): AppResult<String> =
    mediaRepository.resolveAudioUrl(fileId)

  private fun refresh(filter: PartyType?) {
    viewModelScope.launch {
      setState { copy(isLoading = true) }
      when (val result = transactionRepository.refreshHistory(filter)) {
        is AppResult.Success -> setState { copy(isLoading = false) }
        is AppResult.Failure -> setState { copy(isLoading = false, error = result.error) }
      }
    }
  }
}
