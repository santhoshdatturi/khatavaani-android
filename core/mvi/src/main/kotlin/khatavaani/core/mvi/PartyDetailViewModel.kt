package khatavaani.core.mvi

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.model.TransactionDirection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class PartyDetailState(
  val party: Party? = null,
  val transactions: List<LedgerTransaction> = emptyList(),
  val isLoading: Boolean = false,
  val isSubmitting: Boolean = false,
  val isUploadingPhoto: Boolean = false,
  val uploadedPhotoFileId: String? = null,
  val uploadedPhotoPreviewUrl: String? = null,
  val photoCleared: Boolean = false,
  val error: AppError? = null,
  val toastMessage: String? = null,
) : UiState

sealed interface PartyDetailIntent : UiIntent {
  data class Load(val partyId: String, val partyType: PartyType) : PartyDetailIntent
  data class AddTransaction(
    val direction: TransactionDirection,
    val rawAmount: String,
    val note: String,
    val audioBytes: ByteArray? = null,
    val audioMimeType: String = "audio/mp4",
  ) : PartyDetailIntent
  data class UploadPartyPhoto(
    val bytes: ByteArray,
    val filename: String,
    val mimeType: String,
  ) : PartyDetailIntent
  data object ClearPartyPhoto : PartyDetailIntent
  data object ResetEditPhotoState : PartyDetailIntent
  data class UpdateParty(
    val name: String,
    val phone: String,
    val rawAliases: String,
  ) : PartyDetailIntent
  data object Refresh : PartyDetailIntent
  data object DismissError : PartyDetailIntent
  data object DismissToast : PartyDetailIntent
}

sealed interface PartyDetailEffect : UiEffect

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PartyDetailViewModel @Inject constructor(
  private val transactionRepository: TransactionRepository,
  private val customerRepository: CustomerRepository,
  private val supplierRepository: SupplierRepository,
  private val mediaRepository: MediaRepository,
) : MVIViewModel<PartyDetailState, PartyDetailIntent, PartyDetailEffect>(PartyDetailState()) {

  private val targetFlow = MutableStateFlow<Pair<String, PartyType>?>(null)

  init {
    targetFlow
      .filterNotNull()
      .flatMapLatest { (partyId, partyType) ->
        combine(
          transactionRepository.observeParty(partyId, partyType),
          transactionRepository.observePartyTransactions(partyId, partyType),
        ) { party, txns -> party to txns }
      }
      .onEach { (party, txns) ->
        setState {
          copy(
            party = party,
            transactions = txns,
            isLoading = false,
          )
        }
      }
      .launchIn(viewModelScope)
  }

  override fun onIntent(intent: PartyDetailIntent) {
    when (intent) {
      is PartyDetailIntent.Load -> {
        val next = intent.partyId to intent.partyType
        if (targetFlow.value != next) {
          targetFlow.value = next
          refresh(intent.partyId, intent.partyType)
        }
      }
      is PartyDetailIntent.AddTransaction -> addTransaction(intent)
      is PartyDetailIntent.UploadPartyPhoto -> uploadPhoto(intent.bytes, intent.filename, intent.mimeType)
      is PartyDetailIntent.ClearPartyPhoto -> setState {
        copy(uploadedPhotoFileId = null, uploadedPhotoPreviewUrl = null, photoCleared = true)
      }
      is PartyDetailIntent.ResetEditPhotoState -> setState {
        copy(uploadedPhotoFileId = null, uploadedPhotoPreviewUrl = null, photoCleared = false, isUploadingPhoto = false)
      }
      is PartyDetailIntent.UpdateParty -> updateParty(intent)
      is PartyDetailIntent.Refresh -> {
        targetFlow.value?.let { (id, type) -> refresh(id, type) }
      }
      is PartyDetailIntent.DismissError -> setState { copy(error = null) }
      is PartyDetailIntent.DismissToast -> setState { copy(toastMessage = null) }
    }
  }

  private fun refresh(partyId: String, partyType: PartyType) {
    viewModelScope.launch {
      setState { copy(isLoading = true) }
      when (val result = transactionRepository.refreshPartyTransactions(partyId, partyType)) {
        is AppResult.Success -> setState { copy(isLoading = false) }
        is AppResult.Failure -> setState { copy(isLoading = false, error = result.error) }
      }
    }
  }

  private fun addTransaction(intent: PartyDetailIntent.AddTransaction) {
    val target = targetFlow.value ?: return
    val cleanedAmount = intent.rawAmount.trim().replace(",", "")
    val paise = parseRupeesToPaise(cleanedAmount)
    if (paise == null || paise <= 0L) {
      setState { copy(error = AppError.Validation("amount")) }
      return
    }

    val audioBytes = intent.audioBytes
    val trimmedNote = if (audioBytes != null && audioBytes.isNotEmpty()) {
      null
    } else {
      intent.note.trim().ifEmpty { null }
    }
    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      val audioFileId = if (audioBytes != null && audioBytes.isNotEmpty()) {
        when (val upload = mediaRepository.saveAudioNote(audioBytes, "voice-note.m4a", intent.audioMimeType)) {
          is AppResult.Success -> upload.data.fileId
          is AppResult.Failure -> {
            setState { copy(isSubmitting = false, error = upload.error) }
            return@launch
          }
        }
      } else {
        null
      }
      val result = transactionRepository.addTransaction(
        NewTransactionInput(
          partyId = target.first,
          partyType = target.second,
          direction = intent.direction,
          amountPaise = paise,
          note = trimmedNote,
          audioFileId = audioFileId,
          idempotencyKey = UUID.randomUUID().toString(),
        ),
      )
      when (result) {
        is AppResult.Success -> {
          val msg = if (intent.direction.isCreditIncrease) "Credit recorded" else "Payment recorded"
          setState { copy(isSubmitting = false, toastMessage = msg) }
        }
        is AppResult.Failure -> {
          setState { copy(isSubmitting = false, error = result.error) }
        }
      }
    }
  }

  private fun uploadPhoto(bytes: ByteArray, filename: String, mimeType: String) {
    viewModelScope.launch {
      setState { copy(isUploadingPhoto = true, error = null) }
      when (val result = mediaRepository.savePartyPhoto(bytes, filename, mimeType)) {
        is AppResult.Success -> setState {
          copy(
            isUploadingPhoto = false,
            uploadedPhotoFileId = result.data.fileId,
            uploadedPhotoPreviewUrl = result.data.previewUrl,
            photoCleared = false,
          )
        }
        is AppResult.Failure -> setState {
          copy(isUploadingPhoto = false, error = result.error)
        }
      }
    }
  }

  private fun updateParty(intent: PartyDetailIntent.UpdateParty) {
    val target = targetFlow.value ?: return
    val currentParty = state.value.party
    val cleanedName = intent.name.trim().replace(Regex("\\s+"), " ")
    if (cleanedName.isEmpty()) {
      setState { copy(error = AppError.Validation("partyName")) }
      return
    }
    val aliases = intent.rawAliases
      .split(',')
      .map { it.trim().replace(Regex("\\s+"), " ") }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }

    val resolvedPhotoFileId = when {
      state.value.uploadedPhotoFileId != null -> state.value.uploadedPhotoFileId
      state.value.photoCleared -> null
      else -> currentParty?.photoFileId
    }
    val resolvedPhotoUrl = when {
      state.value.uploadedPhotoPreviewUrl != null -> state.value.uploadedPhotoPreviewUrl
      state.value.photoCleared -> null
      else -> currentParty?.photoUrl
    }

    val input = NewPartyInput(
      type = target.second,
      name = cleanedName,
      phone = intent.phone.trim().ifEmpty { null },
      aliases = aliases,
      photoFileId = resolvedPhotoFileId,
      photoUrl = resolvedPhotoUrl,
    )

    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      val result = when (target.second) {
        PartyType.CUSTOMER -> customerRepository.updateCustomer(target.first, input)
        PartyType.SUPPLIER -> supplierRepository.updateSupplier(target.first, input)
      }
      when (result) {
        is AppResult.Success -> setState {
          copy(
            isSubmitting = false,
            uploadedPhotoFileId = null,
            uploadedPhotoPreviewUrl = null,
            photoCleared = false,
            toastMessage = "Details updated",
          )
        }
        is AppResult.Failure -> setState { copy(isSubmitting = false, error = result.error) }
      }
    }
  }

  suspend fun resolveAudioUrl(fileId: String): AppResult<String> =
    mediaRepository.resolveAudioUrl(fileId)

  private fun parseRupeesToPaise(raw: String): Long? {
    if (raw.isEmpty()) return null
    return runCatching {
      BigDecimal(raw).movePointRight(2).longValueExact()
    }.getOrNull()
  }
}
