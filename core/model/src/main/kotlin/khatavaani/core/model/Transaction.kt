package khatavaani.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class TransactionDirection {
  CREDIT_GIVEN,
  PAYMENT_RECEIVED,
  CREDIT_RECEIVED,
  PAYMENT_MADE;

  val isCreditIncrease: Boolean
    get() = this == CREDIT_GIVEN || this == CREDIT_RECEIVED

  val apiValue: String
    get() = name.lowercase()

  companion object {
    fun fromApi(raw: String): TransactionDirection =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CREDIT_GIVEN

    fun creditFor(partyType: PartyType): TransactionDirection = when (partyType) {
      PartyType.CUSTOMER -> CREDIT_GIVEN
      PartyType.SUPPLIER -> CREDIT_RECEIVED
    }

    fun paymentFor(partyType: PartyType): TransactionDirection = when (partyType) {
      PartyType.CUSTOMER -> PAYMENT_RECEIVED
      PartyType.SUPPLIER -> PAYMENT_MADE
    }
  }
}

@Serializable
data class LedgerTransaction(
  val id: String,
  val partyId: String,
  val partyType: PartyType,
  val partyName: String = "",
  val partyPhotoUrl: String? = null,
  val direction: TransactionDirection,
  val amountPaise: Long,
  val balanceAfterPaise: Long = 0L,
  val note: String? = null,
  val audioFileId: String? = null,
  val createdAtMillis: Long,
)

data class NewTransactionInput(
  val partyId: String,
  val partyType: PartyType,
  val direction: TransactionDirection,
  val amountPaise: Long,
  val note: String? = null,
  val audioFileId: String? = null,
  val idempotencyKey: String,
)
