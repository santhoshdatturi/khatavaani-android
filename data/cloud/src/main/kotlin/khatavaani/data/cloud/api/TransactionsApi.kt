package khatavaani.data.cloud.api

import java.math.BigDecimal
import java.time.Instant
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.PartyType
import khatavaani.core.model.TransactionDirection
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

@Serializable
data class CustomerTransactionCreateDto(
  @SerialName("customer_id") val customerId: String,
  val type: String,
  val amount: String,
  val note: String? = null,
  @SerialName("audio_file_id") val audioFileId: String? = null,
  @SerialName("idempotency_key") val idempotencyKey: String? = null,
)

@Serializable
data class SupplierTransactionCreateDto(
  @SerialName("supplier_id") val supplierId: String,
  val type: String,
  val amount: String,
  val note: String? = null,
  @SerialName("audio_file_id") val audioFileId: String? = null,
  @SerialName("idempotency_key") val idempotencyKey: String? = null,
)

@Serializable
data class CustomerTransactionDto(
  val id: String,
  @SerialName("customer_id") val customerId: String,
  val type: String,
  val amount: String,
  @SerialName("balance_after") val balanceAfter: String = "0.00",
  val note: String? = null,
  @SerialName("audio_file_id") val audioFileId: String? = null,
  @SerialName("created_at") val createdAt: String,
) {
  fun toDomain(): LedgerTransaction = LedgerTransaction(
    id = id,
    partyId = customerId,
    partyType = PartyType.CUSTOMER,
    direction = TransactionDirection.fromApi(type),
    amountPaise = parsePaise(amount),
    balanceAfterPaise = parsePaise(balanceAfter),
    note = note,
    audioFileId = audioFileId,
    createdAtMillis = parseIsoMillis(createdAt),
  )
}

@Serializable
data class SupplierTransactionDto(
  val id: String,
  @SerialName("supplier_id") val supplierId: String,
  val type: String,
  val amount: String,
  @SerialName("balance_after") val balanceAfter: String = "0.00",
  val note: String? = null,
  @SerialName("audio_file_id") val audioFileId: String? = null,
  @SerialName("created_at") val createdAt: String,
) {
  fun toDomain(): LedgerTransaction = LedgerTransaction(
    id = id,
    partyId = supplierId,
    partyType = PartyType.SUPPLIER,
    direction = TransactionDirection.fromApi(type),
    amountPaise = parsePaise(amount),
    balanceAfterPaise = parsePaise(balanceAfter),
    note = note,
    audioFileId = audioFileId,
    createdAtMillis = parseIsoMillis(createdAt),
  )
}

@Serializable
data class TransactionHistoryItemDto(
  val id: String,
  @SerialName("party_kind") val partyKind: String,
  @SerialName("party_id") val partyId: String,
  @SerialName("party_name") val partyName: String,
  @SerialName("party_photo_file_id") val partyPhotoFileId: String? = null,
  val type: String,
  val amount: String,
  val note: String? = null,
  @SerialName("created_at") val createdAt: String,
) {
  fun toDomain(): LedgerTransaction {
    val partyType = if (partyKind.equals("supplier", ignoreCase = true)) {
      PartyType.SUPPLIER
    } else {
      PartyType.CUSTOMER
    }
    return LedgerTransaction(
      id = id,
      partyId = partyId,
      partyType = partyType,
      partyName = partyName,
      partyPhotoUrl = partyPhotoFileId,
      direction = TransactionDirection.fromApi(type),
      amountPaise = parsePaise(amount),
      note = note,
      createdAtMillis = parseIsoMillis(createdAt),
    )
  }
}

private fun parsePaise(raw: String): Long =
  runCatching { BigDecimal(raw).movePointRight(2).toLong() }.getOrDefault(0L)

private fun parseIsoMillis(raw: String): Long =
  runCatching { Instant.parse(raw).toEpochMilli() }.getOrElse { System.currentTimeMillis() }

interface TransactionsApi {
  @GET("transactions/customer")
  suspend fun listCustomerTransactions(
    @Query("customer_id") customerId: String,
    @Query("limit") limit: Int = 50,
    @Query("offset") offset: Int = 0,
  ): List<CustomerTransactionDto>

  @POST("transactions/customer")
  suspend fun createCustomerTransaction(
    @Body payload: CustomerTransactionCreateDto,
  ): CustomerTransactionDto

  @GET("transactions/supplier")
  suspend fun listSupplierTransactions(
    @Query("supplier_id") supplierId: String,
    @Query("limit") limit: Int = 50,
    @Query("offset") offset: Int = 0,
  ): List<SupplierTransactionDto>

  @POST("transactions/supplier")
  suspend fun createSupplierTransaction(
    @Body payload: SupplierTransactionCreateDto,
  ): SupplierTransactionDto

  @GET("transactions")
  suspend fun listHistory(
    @Query("party_kind") partyKind: String? = null,
    @Query("limit") limit: Int = 50,
    @Query("offset") offset: Int = 0,
  ): List<TransactionHistoryItemDto>
}
