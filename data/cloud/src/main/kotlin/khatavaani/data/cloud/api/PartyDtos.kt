package khatavaani.data.cloud.api

import java.math.BigDecimal
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PartyDto(
  val id: String,
  val name: String,
  val phone: String? = null,
  val aliases: List<String> = emptyList(),
  @SerialName("photo_file_id") val photoFileId: String? = null,
  @SerialName("outstanding_balance") val outstandingBalance: String = "0.00",
  @SerialName("is_archived") val isArchived: Boolean = false,
) {
  fun toDomain(type: PartyType): Party {
    val paise = runCatching {
      BigDecimal(outstandingBalance).movePointRight(2).toLong()
    }.getOrDefault(0L)
    return Party(
      id = id,
      type = type,
      name = name,
      phone = phone,
      aliases = aliases,
      photoFileId = photoFileId,
      outstandingBalancePaise = paise,
      isArchived = isArchived,
    )
  }
}

@Serializable
data class PartyCreateDto(
  val name: String,
  val phone: String? = null,
  val aliases: List<String> = emptyList(),
  @SerialName("photo_file_id") val photoFileId: String? = null,
)

@Serializable
data class PartyUpdateDto(
  val name: String,
  val phone: String? = null,
  val aliases: List<String> = emptyList(),
  @SerialName("photo_file_id") val photoFileId: String? = null,
)

@Serializable
data class PartyAliasCreateDto(
  val alias: String,
)
