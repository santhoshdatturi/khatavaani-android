package khatavaani.core.model

enum class VoiceAction {
  CUSTOMER_TRANSACTION,
  SUPPLIER_TRANSACTION,
  CREATE_CUSTOMER,
  CREATE_SUPPLIER,
  CREATE_PARTY,
  SEARCH_CUSTOMER,
  SEARCH_SUPPLIER,
  SEARCH_PARTY,
  PAYMENT_REQUEST,
  BATCH,
  UNKNOWN;

  companion object {
    fun fromApi(raw: String): VoiceAction =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNKNOWN
  }
}

enum class ResolutionStatus {
  MATCHED,
  AMBIGUOUS,
  NOT_FOUND;

  companion object {
    fun fromApi(raw: String): ResolutionStatus =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOT_FOUND
  }
}

data class PartyResolution(
  val status: ResolutionStatus,
  val party: Party? = null,
  val candidates: List<Party> = emptyList(),
)

data class VoiceTransactionDraft(
  val direction: TransactionDirection,
  val amountPaise: Long?,
)

data class VoicePartyDetailsDraft(
  val name: String? = null,
  val phone: String? = null,
  val clearPhone: Boolean = false,
  val aliasesText: String? = null,
)

data class VoiceBatchItemDraft(
  val action: VoiceAction,
  val partyQuery: String? = null,
  val partyType: PartyType,
  val direction: TransactionDirection,
  val amountPaise: Long?,
  val resolution: PartyResolution,
)

data class VoiceParseResult(
  val action: VoiceAction,
  val partyQuery: String? = null,
  val partyType: PartyType? = null,
  val transaction: VoiceTransactionDraft? = null,
  val partyResolution: PartyResolution? = null,
  val partyDetails: VoicePartyDetailsDraft? = null,
  val batchItems: List<VoiceBatchItemDraft> = emptyList(),
  val errorMessage: String? = null,
)
