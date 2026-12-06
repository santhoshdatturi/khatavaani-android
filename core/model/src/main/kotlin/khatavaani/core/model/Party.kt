package khatavaani.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class PartyType {
  CUSTOMER,
  SUPPLIER,
}

@Serializable
data class Party(
  val id: String,
  val type: PartyType,
  val name: String,
  val phone: String? = null,
  val aliases: List<String> = emptyList(),
  val photoFileId: String? = null,
  val photoUrl: String? = null,
  val outstandingBalancePaise: Long = 0L,
  val isArchived: Boolean = false,
  val lastTxnAtMillis: Long = 0L,
)

data class NewPartyInput(
  val type: PartyType,
  val name: String,
  val phone: String? = null,
  val aliases: List<String> = emptyList(),
  val photoFileId: String? = null,
  val photoUrl: String? = null,
)

data class SavedPhoto(
  val fileId: String,
  val previewUrl: String,
)
