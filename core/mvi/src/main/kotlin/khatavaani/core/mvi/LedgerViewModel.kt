package khatavaani.core.mvi

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class LedgerState(
  val selectedType: PartyType = PartyType.CUSTOMER,
  val searchQuery: String = "",
  val parties: List<Party> = emptyList(),
  val isLoading: Boolean = false,
  val isSubmitting: Boolean = false,
  val isUploadingPhoto: Boolean = false,
  val uploadedPhotoFileId: String? = null,
  val uploadedPhotoPreviewUrl: String? = null,
  val error: AppError? = null,
  val toastMessage: String? = null,
) : UiState

sealed interface LedgerIntent : UiIntent {
  data class SelectPartyType(val type: PartyType) : LedgerIntent
  data class UpdateSearchQuery(val query: String) : LedgerIntent
  data class UploadPartyPhoto(
    val bytes: ByteArray,
    val filename: String,
    val mimeType: String,
  ) : LedgerIntent
  data object ClearPartyPhoto : LedgerIntent
  data class CreateParty(
    val name: String,
    val phone: String,
    val rawAliases: String,
  ) : LedgerIntent
  data class AddAlias(
    val partyId: String,
    val alias: String,
  ) : LedgerIntent
  data object Refresh : LedgerIntent
  data object DismissError : LedgerIntent
  data object DismissToast : LedgerIntent
}

sealed interface LedgerEffect : UiEffect

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LedgerViewModel @Inject constructor(
  private val customerRepository: CustomerRepository,
  private val supplierRepository: SupplierRepository,
  private val mediaRepository: MediaRepository,
) : MVIViewModel<LedgerState, LedgerIntent, LedgerEffect>(LedgerState()) {

  private val selectedTypeFlow = MutableStateFlow(PartyType.CUSTOMER)
  private val searchQueryFlow = MutableStateFlow("")

  init {
    combine(selectedTypeFlow, searchQueryFlow) { type, query -> type to query }
      .flatMapLatest { (type, query) ->
        when (type) {
          PartyType.CUSTOMER -> customerRepository.observeCustomers(query)
          PartyType.SUPPLIER -> supplierRepository.observeSuppliers(query)
        }
      }
      .onEach { list ->
        setState { copy(parties = list, isLoading = false) }
      }
      .launchIn(viewModelScope)

    refreshCurrentType(PartyType.CUSTOMER)
  }

  override fun onIntent(intent: LedgerIntent) {
    when (intent) {
      is LedgerIntent.SelectPartyType -> {
        selectedTypeFlow.value = intent.type
        setState { copy(selectedType = intent.type, error = null) }
        refreshCurrentType(intent.type)
      }
      is LedgerIntent.UpdateSearchQuery -> {
        searchQueryFlow.value = intent.query
        setState { copy(searchQuery = intent.query) }
      }
      is LedgerIntent.UploadPartyPhoto -> uploadPhoto(intent)
      is LedgerIntent.ClearPartyPhoto -> {
        setState { copy(uploadedPhotoFileId = null, uploadedPhotoPreviewUrl = null) }
      }
      is LedgerIntent.CreateParty -> createParty(intent)
      is LedgerIntent.AddAlias -> addAlias(intent)
      is LedgerIntent.Refresh -> refreshCurrentType(state.value.selectedType)
      is LedgerIntent.DismissError -> setState { copy(error = null) }
      is LedgerIntent.DismissToast -> setState { copy(toastMessage = null) }
    }
  }

  private fun uploadPhoto(intent: LedgerIntent.UploadPartyPhoto) {
    viewModelScope.launch {
      setState { copy(isUploadingPhoto = true, error = null) }
      when (val result = mediaRepository.savePartyPhoto(intent.bytes, intent.filename, intent.mimeType)) {
        is AppResult.Success -> {
          setState {
            copy(
              isUploadingPhoto = false,
              uploadedPhotoFileId = result.data.fileId,
              uploadedPhotoPreviewUrl = result.data.previewUrl,
              toastMessage = "Photo attached",
            )
          }
        }
        is AppResult.Failure -> {
          setState { copy(isUploadingPhoto = false, error = result.error) }
        }
      }
    }
  }

  private fun refreshCurrentType(type: PartyType) {
    viewModelScope.launch {
      setState { copy(isLoading = true) }
      val result = when (type) {
        PartyType.CUSTOMER -> customerRepository.refreshCustomers()
        PartyType.SUPPLIER -> supplierRepository.refreshSuppliers()
      }
      when (result) {
        is AppResult.Success -> setState { copy(isLoading = false) }
        is AppResult.Failure -> setState { copy(isLoading = false, error = result.error) }
      }
    }
  }

  private fun createParty(intent: LedgerIntent.CreateParty) {
    val trimmedName = intent.name.trim().replace(Regex("\\s+"), " ")
    if (trimmedName.isEmpty()) {
      setState { copy(error = AppError.Validation("partyName")) }
      return
    }
    val trimmedPhone = intent.phone.trim().ifEmpty { null }
    val aliases = intent.rawAliases
      .split(',')
      .map { it.trim().replace(Regex("\\s+"), " ") }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }

    val current = state.value
    val type = current.selectedType
    val input = NewPartyInput(
      type = type,
      name = trimmedName,
      phone = trimmedPhone,
      aliases = aliases,
      photoFileId = current.uploadedPhotoFileId,
      photoUrl = current.uploadedPhotoPreviewUrl,
    )
    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      val result = when (type) {
        PartyType.CUSTOMER -> customerRepository.createCustomer(input)
        PartyType.SUPPLIER -> supplierRepository.createSupplier(input)
      }
      when (result) {
        is AppResult.Success -> {
          val label = if (type == PartyType.CUSTOMER) "Customer added" else "Supplier added"
          setState {
            copy(
              isSubmitting = false,
              uploadedPhotoFileId = null,
              uploadedPhotoPreviewUrl = null,
              toastMessage = label,
            )
          }
        }
        is AppResult.Failure -> {
          setState { copy(isSubmitting = false, error = result.error) }
        }
      }
    }
  }

  private fun addAlias(intent: LedgerIntent.AddAlias) {
    val trimmedAlias = intent.alias.trim().replace(Regex("\\s+"), " ")
    if (trimmedAlias.isEmpty()) {
      setState { copy(error = AppError.Validation("alias")) }
      return
    }

    val type = state.value.selectedType
    viewModelScope.launch {
      setState { copy(isSubmitting = true, error = null) }
      val result = when (type) {
        PartyType.CUSTOMER -> customerRepository.addAlias(intent.partyId, trimmedAlias)
        PartyType.SUPPLIER -> supplierRepository.addAlias(intent.partyId, trimmedAlias)
      }
      when (result) {
        is AppResult.Success -> {
          setState { copy(isSubmitting = false, toastMessage = "Alias added") }
        }
        is AppResult.Failure -> {
          setState { copy(isSubmitting = false, error = result.error) }
        }
      }
    }
  }
}
