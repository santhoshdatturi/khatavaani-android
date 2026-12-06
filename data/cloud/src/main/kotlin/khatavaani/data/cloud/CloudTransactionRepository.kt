package khatavaani.data.cloud

import java.io.IOException
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.data.cloud.api.CustomerTransactionCreateDto
import khatavaani.data.cloud.api.SupplierTransactionCreateDto
import khatavaani.data.cloud.api.TransactionsApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException

@Singleton
class CloudTransactionRepository @Inject constructor(
  private val api: TransactionsApi,
  @param:CloudData private val customerRepository: CustomerRepository,
  @param:CloudData private val supplierRepository: SupplierRepository,
) : TransactionRepository {

  private val partyTransactionsState =
    MutableStateFlow<Map<Pair<String, PartyType>, List<LedgerTransaction>>>(emptyMap())
  private val historyState = MutableStateFlow<List<LedgerTransaction>>(emptyList())

  override fun observeParty(partyId: String, partyType: PartyType): Flow<Party?> = when (partyType) {
    PartyType.CUSTOMER -> customerRepository.observeCustomers("").map { list ->
      list.firstOrNull { it.id == partyId }
    }
    PartyType.SUPPLIER -> supplierRepository.observeSuppliers("").map { list ->
      list.firstOrNull { it.id == partyId }
    }
  }

  override fun observePartyTransactions(
    partyId: String,
    partyType: PartyType,
  ): Flow<List<LedgerTransaction>> = partyTransactionsState.map { map ->
    map[partyId to partyType].orEmpty()
  }

  override fun observeHistory(partyType: PartyType?): Flow<List<LedgerTransaction>> =
    historyState.map { list ->
      if (partyType == null) list else list.filter { it.partyType == partyType }
    }

  override suspend fun refreshPartyTransactions(
    partyId: String,
    partyType: PartyType,
  ): AppResult<Unit> = try {
    val items = when (partyType) {
      PartyType.CUSTOMER -> api.listCustomerTransactions(partyId).map { it.toDomain() }
      PartyType.SUPPLIER -> api.listSupplierTransactions(partyId).map { it.toDomain() }
    }
    partyTransactionsState.value = partyTransactionsState.value + ((partyId to partyType) to items)
    AppResult.Success(Unit)
  } catch (e: HttpException) {
    AppResult.Failure(mapTransactionHttpError(e))
  } catch (e: IOException) {
    AppResult.Failure(AppError.NetworkUnavailable)
  } catch (e: Exception) {
    AppResult.Failure(AppError.Unknown)
  }

  override suspend fun refreshHistory(partyType: PartyType?): AppResult<Unit> = try {
    val kind = when (partyType) {
      PartyType.CUSTOMER -> "customer"
      PartyType.SUPPLIER -> "supplier"
      null -> null
    }
    val items = api.listHistory(partyKind = kind).map { it.toDomain() }
    if (partyType == null) {
      historyState.value = items
    } else {
      val others = historyState.value.filterNot { it.partyType == partyType }
      historyState.value = (items + others).sortedByDescending { it.createdAtMillis }
    }
    AppResult.Success(Unit)
  } catch (e: HttpException) {
    AppResult.Failure(mapTransactionHttpError(e))
  } catch (e: IOException) {
    AppResult.Failure(AppError.NetworkUnavailable)
  } catch (e: Exception) {
    AppResult.Failure(AppError.Unknown)
  }

  override suspend fun addTransaction(input: NewTransactionInput): AppResult<LedgerTransaction> {
    if (input.amountPaise <= 0L) {
      return AppResult.Failure(AppError.Validation("amount"))
    }
    val amountString = BigDecimal.valueOf(input.amountPaise, 2).toPlainString()
    val cleanedNote = input.note?.trim()?.ifEmpty { null }
    return try {
      val created = when (input.partyType) {
        PartyType.CUSTOMER -> api.createCustomerTransaction(
          CustomerTransactionCreateDto(
            customerId = input.partyId,
            type = input.direction.apiValue,
            amount = amountString,
            note = cleanedNote,
            audioFileId = input.audioFileId,
            idempotencyKey = input.idempotencyKey,
          ),
        ).toDomain()

        PartyType.SUPPLIER -> api.createSupplierTransaction(
          SupplierTransactionCreateDto(
            supplierId = input.partyId,
            type = input.direction.apiValue,
            amount = amountString,
            note = cleanedNote,
            audioFileId = input.audioFileId,
            idempotencyKey = input.idempotencyKey,
          ),
        ).toDomain()
      }

      val key = input.partyId to input.partyType
      val existing = partyTransactionsState.value[key].orEmpty()
      partyTransactionsState.value =
        partyTransactionsState.value + (key to (listOf(created) + existing.filterNot { it.id == created.id }))

      when (input.partyType) {
        PartyType.CUSTOMER -> customerRepository.refreshCustomers()
        PartyType.SUPPLIER -> supplierRepository.refreshSuppliers()
      }
      AppResult.Success(created)
    } catch (e: HttpException) {
      AppResult.Failure(mapTransactionHttpError(e))
    } catch (e: IOException) {
      AppResult.Failure(AppError.NetworkUnavailable)
    } catch (e: Exception) {
      AppResult.Failure(AppError.Unknown)
    }
  }

  private fun mapTransactionHttpError(exception: HttpException): AppError = when (exception.code()) {
    401, 403 -> AppError.Unauthorized
    422 -> AppError.Validation("amount")
    else -> AppError.Unknown
  }
}
