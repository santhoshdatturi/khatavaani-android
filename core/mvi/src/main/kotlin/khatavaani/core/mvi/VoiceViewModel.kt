package khatavaani.core.mvi

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.domain.VoiceRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.model.ResolutionStatus
import khatavaani.core.model.TransactionDirection
import khatavaani.core.model.VoiceAction
import khatavaani.core.model.VoiceParseResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class BatchConfirmItem(
  val partyId: String,
  val partyType: PartyType,
  val direction: TransactionDirection,
  val rawAmount: String,
)

data class VoiceState(
  val isProcessing: Boolean = false,
  val isSubmitting: Boolean = false,
  val isUploadingPhoto: Boolean = false,
  val uploadedPhotoFileId: String? = null,
  val uploadedPhotoPreviewUrl: String? = null,
  val recordedAudioBytes: ByteArray? = null,
  val recordedAudioMimeType: String = "audio/mp4",
  val recordedDurationSeconds: Int = 0,
  val parseResult: VoiceParseResult? = null,
  val error: AppError? = null,
  val serverMessage: String? = null,
  val toastMessage: String? = null,
) : UiState

sealed interface VoiceIntent : UiIntent {
  data class SubmitAudio(
    val bytes: ByteArray,
    val mimeType: String,
    val durationSeconds: Int,
    val scopedPartyId: String? = null,
    val scopedPartyType: PartyType? = null,
  ) : VoiceIntent

  data class ConfirmSingleTransaction(
    val partyId: String,
    val partyType: PartyType,
    val direction: TransactionDirection,
    val rawAmount: String,
    val note: String? = null,
  ) : VoiceIntent

  data class ConfirmBatchTransactions(
    val items: List<BatchConfirmItem>,
  ) : VoiceIntent

  data class ConfirmCreateParty(
    val partyType: PartyType,
    val name: String,
    val phone: String,
    val rawAliases: String,
  ) : VoiceIntent

  data class UploadPartyPhoto(
    val bytes: ByteArray,
    val filename: String,
    val mimeType: String,
  ) : VoiceIntent

  data object ClearPartyPhoto : VoiceIntent
  data object DismissReview : VoiceIntent
  data object DismissError : VoiceIntent
  data object DismissToast : VoiceIntent
}

sealed interface VoiceEffect : UiEffect {
  data class NavigateToParty(val partyId: String, val partyType: PartyType) : VoiceEffect
}

@HiltViewModel
class VoiceViewModel @Inject constructor(
  private val voiceRepository: VoiceRepository,
  private val mediaRepository: MediaRepository,
  private val transactionRepository: TransactionRepository,
  private val customerRepository: CustomerRepository,
  private val supplierRepository: SupplierRepository,
  private val settingsRepository: SettingsRepository,
) : MVIViewModel<VoiceState, VoiceIntent, VoiceEffect>(VoiceState()) {

  val customersFlow: Flow<List<Party>> = customerRepository.observeCustomers("")
  val suppliersFlow: Flow<List<Party>> = supplierRepository.observeSuppliers("")

  override fun onIntent(intent: VoiceIntent) {
    when (intent) {
      is VoiceIntent.SubmitAudio -> submitAudio(intent)
      is VoiceIntent.ConfirmSingleTransaction -> confirmSingleTransaction(intent)
      is VoiceIntent.ConfirmBatchTransactions -> confirmBatchTransactions(intent)
      is VoiceIntent.ConfirmCreateParty -> confirmCreateParty(intent)
      is VoiceIntent.UploadPartyPhoto -> uploadPartyPhoto(intent)
      is VoiceIntent.ClearPartyPhoto -> setState {
        copy(uploadedPhotoFileId = null, uploadedPhotoPreviewUrl = null)
      }
      is VoiceIntent.DismissReview -> setState {
        copy(
          parseResult = null,
          recordedAudioBytes = null,
          recordedDurationSeconds = 0,
          uploadedPhotoFileId = null,
          uploadedPhotoPreviewUrl = null,
          isUploadingPhoto = false,
        )
      }
      is VoiceIntent.DismissError -> setState { copy(error = null, serverMessage = null) }
      is VoiceIntent.DismissToast -> setState { copy(toastMessage = null) }
    }
  }

  private fun submitAudio(intent: VoiceIntent.SubmitAudio) {
    if (intent.bytes.isEmpty()) {
      setState { copy(error = AppError.Validation("audio")) }
      return
    }
    viewModelScope.launch {
      setState {
        copy(
          isProcessing = true,
          recordedAudioBytes = intent.bytes,
          recordedAudioMimeType = intent.mimeType,
          recordedDurationSeconds = intent.durationSeconds,
          error = null,
          serverMessage = null,
        )
      }
      val languageCode = runCatching {
        settingsRepository.observePreferences().first().preferredLanguage.code
      }.getOrDefault("en")

      val result = if (intent.scopedPartyId != null && intent.scopedPartyType != null) {
        voiceRepository.parsePartyVoice(
          audioBytes = intent.bytes,
          mimeType = intent.mimeType,
          partyId = intent.scopedPartyId,
          partyType = intent.scopedPartyType,
          languageCode = languageCode,
        )
      } else {
        voiceRepository.parseGlobalVoice(
          audioBytes = intent.bytes,
          mimeType = intent.mimeType,
          languageCode = languageCode,
        )
      }

      when (result) {
        is AppResult.Success -> {
          val parsed = result.data
          when (parsed.action) {
            VoiceAction.UNKNOWN -> {
              setState {
                copy(
                  isProcessing = false,
                  recordedAudioBytes = null,
                  serverMessage = parsed.errorMessage ?: "Could not understand the command. Please speak clearly again.",
                )
              }
            }
            VoiceAction.CUSTOMER_TRANSACTION -> {
              val status = parsed.partyResolution?.status
              if (intent.scopedPartyId == null && status != ResolutionStatus.MATCHED && status != ResolutionStatus.AMBIGUOUS) {
                val msg = parsed.partyQuery?.takeIf { it.isNotBlank() }?.let {
                  "No matching customer found for \"$it\"."
                } ?: "Could not identify the customer. Please speak clearly again."
                setState { copy(isProcessing = false, recordedAudioBytes = null, serverMessage = msg) }
              } else {
                setState { copy(isProcessing = false, parseResult = parsed) }
              }
            }
            VoiceAction.SUPPLIER_TRANSACTION -> {
              val status = parsed.partyResolution?.status
              if (intent.scopedPartyId == null && status != ResolutionStatus.MATCHED && status != ResolutionStatus.AMBIGUOUS) {
                val msg = parsed.partyQuery?.takeIf { it.isNotBlank() }?.let {
                  "No matching supplier found for \"$it\"."
                } ?: "Could not identify the supplier. Please speak clearly again."
                setState { copy(isProcessing = false, recordedAudioBytes = null, serverMessage = msg) }
              } else {
                setState { copy(isProcessing = false, parseResult = parsed) }
              }
            }
            VoiceAction.BATCH -> {
              if (parsed.batchItems.isEmpty()) {
                setState {
                  copy(
                    isProcessing = false,
                    recordedAudioBytes = null,
                    serverMessage = parsed.errorMessage ?: "Could not understand any ledger entries. Please speak clearly again.",
                  )
                }
              } else {
                val hasAnyResolvable = parsed.batchItems.any { item ->
                  item.resolution.status == ResolutionStatus.MATCHED ||
                    item.resolution.status == ResolutionStatus.AMBIGUOUS
                }
                if (!hasAnyResolvable) {
                  val isSup = parsed.batchItems.any { it.action == VoiceAction.SUPPLIER_TRANSACTION }
                  val msg = if (isSup) {
                    "No matching suppliers found for the spoken entries."
                  } else {
                    "No matching customers found for the spoken entries."
                  }
                  setState { copy(isProcessing = false, recordedAudioBytes = null, serverMessage = msg) }
                } else {
                  setState { copy(isProcessing = false, parseResult = parsed) }
                }
              }
            }
            VoiceAction.SEARCH_CUSTOMER,
            VoiceAction.SEARCH_SUPPLIER,
            VoiceAction.SEARCH_PARTY, -> {
              val matched = parsed.partyResolution?.party
              val candidates = parsed.partyResolution?.candidates.orEmpty()
              if (matched != null) {
                setState { copy(isProcessing = false, recordedAudioBytes = null) }
                sendEffect(VoiceEffect.NavigateToParty(matched.id, matched.type))
              } else if (candidates.isEmpty()) {
                val targetLabel = when (parsed.action) {
                  VoiceAction.SEARCH_CUSTOMER -> "customer"
                  VoiceAction.SEARCH_SUPPLIER -> "supplier"
                  else -> "customer or supplier"
                }
                val msg = parsed.partyQuery?.takeIf { it.isNotBlank() }?.let {
                  "No matching $targetLabel found for \"$it\"."
                } ?: "No matching $targetLabel found."
                setState { copy(isProcessing = false, recordedAudioBytes = null, serverMessage = msg) }
              } else {
                setState {
                  copy(
                    isProcessing = false,
                    parseResult = parsed,
                  )
                }
              }
            }
            VoiceAction.PAYMENT_REQUEST -> {
              setState {
                copy(
                  isProcessing = false,
                  recordedAudioBytes = null,
                  serverMessage = "Payment reminders will be available in the next update.",
                )
              }
            }
            else -> {
              setState {
                copy(
                  isProcessing = false,
                  parseResult = parsed,
                )
              }
            }
          }
        }
        is AppResult.Failure -> {
          setState {
            copy(
              isProcessing = false,
              recordedAudioBytes = null,
              error = result.error,
            )
          }
        }
      }
    }
  }

  private fun confirmSingleTransaction(intent: VoiceIntent.ConfirmSingleTransaction) {
    val paise = parseRupeesToPaise(intent.rawAmount)
    if (paise == null || paise <= 0L) {
      setState { copy(error = AppError.Validation("amount")) }
      return
    }
    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      val audioFileId = uploadAudioIfPresent()
      val result = transactionRepository.addTransaction(
        NewTransactionInput(
          partyId = intent.partyId,
          partyType = intent.partyType,
          direction = intent.direction,
          amountPaise = paise,
          note = intent.note?.trim()?.ifEmpty { null },
          audioFileId = audioFileId,
          idempotencyKey = UUID.randomUUID().toString(),
        ),
      )
      when (result) {
        is AppResult.Success -> setState {
          copy(
            isSubmitting = false,
            parseResult = null,
            recordedAudioBytes = null,
            recordedDurationSeconds = 0,
            toastMessage = if (intent.direction.isCreditIncrease) "Credit recorded" else "Payment recorded",
          )
        }
        is AppResult.Failure -> setState { copy(isSubmitting = false, error = result.error) }
      }
    }
  }

  private fun confirmBatchTransactions(intent: VoiceIntent.ConfirmBatchTransactions) {
    val validated = intent.items.mapNotNull { item ->
      val paise = parseRupeesToPaise(item.rawAmount) ?: return@mapNotNull null
      if (paise <= 0L) return@mapNotNull null
      Triple(item, paise, UUID.randomUUID().toString())
    }
    if (validated.isEmpty() || validated.size != intent.items.size) {
      setState { copy(error = AppError.Validation("amount")) }
      return
    }
    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      val audioFileId = uploadAudioIfPresent()
      var failed: AppError? = null
      for ((item, paise, key) in validated) {
        val result = transactionRepository.addTransaction(
          NewTransactionInput(
            partyId = item.partyId,
            partyType = item.partyType,
            direction = item.direction,
            amountPaise = paise,
            audioFileId = audioFileId,
            idempotencyKey = key,
          ),
        )
        if (result is AppResult.Failure) {
          failed = result.error
          break
        }
      }
      if (failed == null) {
        setState {
          copy(
            isSubmitting = false,
            parseResult = null,
            recordedAudioBytes = null,
            recordedDurationSeconds = 0,
            toastMessage = "${validated.size} entries recorded",
          )
        }
      } else {
        setState { copy(isSubmitting = false, error = failed) }
      }
    }
  }

  private fun confirmCreateParty(intent: VoiceIntent.ConfirmCreateParty) {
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

    val input = NewPartyInput(
      type = intent.partyType,
      name = cleanedName,
      phone = intent.phone.trim().ifEmpty { null },
      aliases = aliases,
      photoFileId = state.value.uploadedPhotoFileId,
      photoUrl = state.value.uploadedPhotoPreviewUrl,
    )
    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      val result = when (intent.partyType) {
        PartyType.CUSTOMER -> customerRepository.createCustomer(input)
        PartyType.SUPPLIER -> supplierRepository.createSupplier(input)
      }
      when (result) {
        is AppResult.Success -> {
          setState {
            copy(
              isSubmitting = false,
              parseResult = null,
              recordedAudioBytes = null,
              recordedDurationSeconds = 0,
              uploadedPhotoFileId = null,
              uploadedPhotoPreviewUrl = null,
              toastMessage = "${result.data.name} added",
            )
          }
          sendEffect(VoiceEffect.NavigateToParty(result.data.id, result.data.type))
        }
        is AppResult.Failure -> setState { copy(isSubmitting = false, error = result.error) }
      }
    }
  }

  private fun uploadPartyPhoto(intent: VoiceIntent.UploadPartyPhoto) {
    viewModelScope.launch {
      setState { copy(isUploadingPhoto = true, error = null) }
      when (val result = mediaRepository.savePartyPhoto(intent.bytes, intent.filename, intent.mimeType)) {
        is AppResult.Success -> setState {
          copy(
            isUploadingPhoto = false,
            uploadedPhotoFileId = result.data.fileId,
            uploadedPhotoPreviewUrl = result.data.previewUrl,
          )
        }
        is AppResult.Failure -> setState { copy(isUploadingPhoto = false, error = result.error) }
      }
    }
  }

  private suspend fun uploadAudioIfPresent(): String? {
    val bytes = state.value.recordedAudioBytes ?: return null
    val mime = state.value.recordedAudioMimeType
    val result = mediaRepository.saveAudioNote(bytes, "voice-note.m4a", mime)
    return (result as? AppResult.Success)?.data?.fileId
  }

  private fun parseRupeesToPaise(raw: String): Long? {
    val cleaned = raw.trim().replace(",", "")
    if (cleaned.isEmpty()) return null
    return runCatching { BigDecimal(cleaned).movePointRight(2).longValueExact() }.getOrNull()
  }
}
