package khatavaani.data.cloud.api

import java.math.BigDecimal
import khatavaani.core.model.PartyResolution
import khatavaani.core.model.PartyType
import khatavaani.core.model.ResolutionStatus
import khatavaani.core.model.TransactionDirection
import khatavaani.core.model.VoiceAction
import khatavaani.core.model.VoiceBatchItemDraft
import khatavaani.core.model.VoiceParseResult
import khatavaani.core.model.VoicePartyDetailsDraft
import khatavaani.core.model.VoiceTransactionDraft
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class VoiceTransactionDto(
  val type: String? = null,
  val amount: String? = null,
) {
  fun toDraft(partyType: PartyType): VoiceTransactionDraft? {
    val rawType = type ?: return null
    val direction = TransactionDirection.fromApi(rawType)
    val paise = amount?.let {
      runCatching { BigDecimal(it).movePointRight(2).toLong() }.getOrNull()
    }
    return VoiceTransactionDraft(direction = direction, amountPaise = paise)
  }
}

@Serializable
data class VoicePartyDetailsDto(
  val name: String? = null,
  val phone: String? = null,
  @SerialName("clear_phone") val clearPhone: Boolean = false,
  @SerialName("aliases_text") val aliasesText: String? = null,
) {
  fun toDomain(): VoicePartyDetailsDraft = VoicePartyDetailsDraft(
    name = name,
    phone = phone,
    clearPhone = clearPhone,
    aliasesText = aliasesText,
  )
}

@Serializable
data class CustomerResolutionDto(
  val status: String = "not_found",
  val customer: PartyDto? = null,
  val candidates: List<PartyDto> = emptyList(),
) {
  fun toDomain(): PartyResolution = PartyResolution(
    status = ResolutionStatus.fromApi(status),
    party = customer?.toDomain(PartyType.CUSTOMER),
    candidates = candidates.map { it.toDomain(PartyType.CUSTOMER) },
  )
}

@Serializable
data class SupplierResolutionDto(
  val status: String = "not_found",
  val supplier: PartyDto? = null,
  val candidates: List<PartyDto> = emptyList(),
) {
  fun toDomain(): PartyResolution = PartyResolution(
    status = ResolutionStatus.fromApi(status),
    party = supplier?.toDomain(PartyType.SUPPLIER),
    candidates = candidates.map { it.toDomain(PartyType.SUPPLIER) },
  )
}

@Serializable
data class VoiceBatchItemDto(
  val action: String = "unknown",
  @SerialName("party_query") val partyQuery: String? = null,
  @SerialName("customer_transaction") val customerTransaction: VoiceTransactionDto? = null,
  @SerialName("supplier_transaction") val supplierTransaction: VoiceTransactionDto? = null,
  @SerialName("customer_resolution") val customerResolution: CustomerResolutionDto? = null,
  @SerialName("supplier_resolution") val supplierResolution: SupplierResolutionDto? = null,
) {
  fun toDomain(): VoiceBatchItemDraft {
    val parsedAction = VoiceAction.fromApi(action)
    val isSupplier = parsedAction == VoiceAction.SUPPLIER_TRANSACTION
    val partyType = if (isSupplier) PartyType.SUPPLIER else PartyType.CUSTOMER
    val tx = if (isSupplier) supplierTransaction?.toDraft(partyType) else customerTransaction?.toDraft(partyType)
    val res = if (isSupplier) {
      supplierResolution?.toDomain() ?: PartyResolution(ResolutionStatus.NOT_FOUND)
    } else {
      customerResolution?.toDomain() ?: PartyResolution(ResolutionStatus.NOT_FOUND)
    }
    return VoiceBatchItemDraft(
      action = parsedAction,
      partyQuery = partyQuery,
      partyType = partyType,
      direction = tx?.direction ?: TransactionDirection.creditFor(partyType),
      amountPaise = tx?.amountPaise,
      resolution = res,
    )
  }
}

@Serializable
data class VoiceResponseDto(
  val action: String = "unknown",
  @SerialName("party_query") val partyQuery: String? = null,
  @SerialName("customer_transaction") val customerTransaction: VoiceTransactionDto? = null,
  @SerialName("supplier_transaction") val supplierTransaction: VoiceTransactionDto? = null,
  @SerialName("customer_resolution") val customerResolution: CustomerResolutionDto? = null,
  @SerialName("supplier_resolution") val supplierResolution: SupplierResolutionDto? = null,
  @SerialName("party_details") val partyDetails: VoicePartyDetailsDto? = null,
  @SerialName("batch_items") val batchItems: List<VoiceBatchItemDto> = emptyList(),
  @SerialName("error_message") val errorMessage: String? = null,
) {
  fun toDomain(): VoiceParseResult {
    val parsedAction = VoiceAction.fromApi(action)
    val isSupplier = parsedAction == VoiceAction.SUPPLIER_TRANSACTION ||
      parsedAction == VoiceAction.CREATE_SUPPLIER ||
      parsedAction == VoiceAction.SEARCH_SUPPLIER
    val partyType = when (parsedAction) {
      VoiceAction.SUPPLIER_TRANSACTION, VoiceAction.CREATE_SUPPLIER, VoiceAction.SEARCH_SUPPLIER -> PartyType.SUPPLIER
      VoiceAction.CUSTOMER_TRANSACTION, VoiceAction.CREATE_CUSTOMER, VoiceAction.SEARCH_CUSTOMER -> PartyType.CUSTOMER
      else -> null
    }
    val tx = when (parsedAction) {
      VoiceAction.CUSTOMER_TRANSACTION -> customerTransaction?.toDraft(PartyType.CUSTOMER)
      VoiceAction.SUPPLIER_TRANSACTION -> supplierTransaction?.toDraft(PartyType.SUPPLIER)
      else -> null
    }
    val res = when (parsedAction) {
      VoiceAction.SEARCH_PARTY -> {
        val combined = (customerResolution?.toDomain()?.candidates.orEmpty() +
          supplierResolution?.toDomain()?.candidates.orEmpty()).distinctBy { it.id }
        when {
          combined.size == 1 -> PartyResolution(ResolutionStatus.MATCHED, combined.first(), combined)
          combined.size > 1 -> PartyResolution(ResolutionStatus.AMBIGUOUS, null, combined)
          else -> PartyResolution(ResolutionStatus.NOT_FOUND)
        }
      }
      else -> if (isSupplier) supplierResolution?.toDomain() else customerResolution?.toDomain()
    }
    return VoiceParseResult(
      action = parsedAction,
      partyQuery = partyQuery,
      partyType = partyType,
      transaction = tx,
      partyResolution = res,
      partyDetails = partyDetails?.toDomain(),
      batchItems = batchItems.map { it.toDomain() },
      errorMessage = errorMessage,
    )
  }
}

@Serializable
data class VoiceSingleExtractionDto(
  val action: String = "unknown",
  val transaction: VoiceTransactionDto? = null,
  @SerialName("error_message") val errorMessage: String? = null,
) {
  fun toDomain(partyType: PartyType): VoiceParseResult = VoiceParseResult(
    action = VoiceAction.fromApi(action),
    partyType = partyType,
    transaction = transaction?.toDraft(partyType),
    errorMessage = errorMessage,
  )
}

@Serializable
data class VoicePartyExtractionDto(
  val action: String = "unknown",
  @SerialName("party_details") val partyDetails: VoicePartyDetailsDto? = null,
  @SerialName("error_message") val errorMessage: String? = null,
)

interface VoiceApi {
  @Multipart
  @POST("voice")
  suspend fun extractVoice(
    @Part audio: MultipartBody.Part,
  ): VoiceResponseDto

  @Multipart
  @POST("voice/customers/{customerId}")
  suspend fun extractCustomerVoice(
    @Path("customerId") customerId: String,
    @Part audio: MultipartBody.Part,
  ): VoiceSingleExtractionDto

  @Multipart
  @POST("voice/suppliers/{supplierId}")
  suspend fun extractSupplierVoice(
    @Path("supplierId") supplierId: String,
    @Part audio: MultipartBody.Part,
  ): VoiceSingleExtractionDto

  @Multipart
  @POST("voice/party")
  suspend fun extractPartyVoice(
    @Query("party_kind") partyKind: String,
    @Part audio: MultipartBody.Part,
    @Part("current_name") currentName: RequestBody? = null,
    @Part("current_phone") currentPhone: RequestBody? = null,
    @Part("current_aliases") currentAliases: RequestBody? = null,
  ): VoicePartyExtractionDto
}
