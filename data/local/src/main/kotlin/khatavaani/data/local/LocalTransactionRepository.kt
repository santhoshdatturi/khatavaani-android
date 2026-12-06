package khatavaani.data.local

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.data.local.db.PartyDao
import khatavaani.data.local.db.TransactionDao
import khatavaani.data.local.db.TransactionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class LocalTransactionRepository @Inject constructor(
  private val partyDao: PartyDao,
  private val transactionDao: TransactionDao,
) : TransactionRepository {

  override fun observeParty(partyId: String, partyType: PartyType): Flow<Party?> =
    partyDao.observePartyWithAliases(partyId).map { it?.toDomain() }

  override fun observePartyTransactions(partyId: String, partyType: PartyType): Flow<List<LedgerTransaction>> =
    transactionDao.observePartyTransactions(partyId).map { list ->
      list.map { it.toDomain() }
    }

  override fun observeHistory(partyType: PartyType?): Flow<List<LedgerTransaction>> =
    transactionDao.observeHistory(partyType?.name).map { rows ->
      rows.map { it.toDomain() }
    }

  override suspend fun refreshPartyTransactions(partyId: String, partyType: PartyType): AppResult<Unit> =
    AppResult.Success(Unit)

  override suspend fun refreshHistory(partyType: PartyType?): AppResult<Unit> =
    AppResult.Success(Unit)

  override suspend fun addTransaction(input: NewTransactionInput): AppResult<LedgerTransaction> {
    if (input.amountPaise <= 0L) {
      return AppResult.Failure(AppError.Validation("amount"))
    }
    val now = System.currentTimeMillis()
    val delta = if (input.direction.isCreditIncrease) input.amountPaise else -input.amountPaise

    return try {
      val saved = transactionDao.recordTransaction(partyDao) { currentBalance ->
        TransactionEntity(
          id = UUID.randomUUID().toString(),
          partyId = input.partyId,
          partyType = input.partyType.name,
          direction = input.direction.name,
          amountPaise = input.amountPaise,
          balanceAfterPaise = currentBalance + delta,
          note = input.note?.trim()?.ifEmpty { null },
          audioFileId = input.audioFileId,
          idempotencyKey = input.idempotencyKey,
          createdAtMillis = now,
        )
      } ?: return AppResult.Failure(AppError.Unknown)

      val party = partyDao.getPartyWithAliases(input.partyId)?.party
      AppResult.Success(
        saved.toDomain(
          partyName = party?.name.orEmpty(),
          partyPhotoUrl = party?.photoUrl,
        ),
      )
    } catch (e: Exception) {
      AppResult.Failure(AppError.StorageFailure)
    }
  }
}
